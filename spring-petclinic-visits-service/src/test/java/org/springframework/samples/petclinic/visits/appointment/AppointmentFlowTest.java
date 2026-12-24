package org.springframework.samples.petclinic.visits.appointment;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AppointmentFlowTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    AppointmentRepository repository;

    @MockitoBean
    ClinicDirectory directory;

    private final LocalDate date = LocalDate.now(ZoneId.of("America/Chicago")).plusDays(1);

    @BeforeEach
    void clearAppointments() {
        repository.deleteAll();
    }

    @Test
    void bookingOccupiesOnlyItsSlotAndCancellationReleasesIt() throws Exception {
        slots(1).andExpect(jsonPath("$.length()").value(16))
            .andExpect(jsonPath("$[0].start").value("09:00"))
            .andExpect(jsonPath("$[15].end").value("17:00"));

        int firstId = bookedId(book(1, 7, date, "09:00"));
        slots(1).andExpect(jsonPath("$.length()").value(15))
            .andExpect(jsonPath("$[0].start").value("09:30"));
        slots(2).andExpect(jsonPath("$.length()").value(16));

        mvc.perform(delete("/appointments/{id}", firstId)).andExpect(status().isNoContent());
        int nextId = bookedId(book(1, 8, date, "09:00"));
        assertThat(nextId).isNotEqualTo(firstId);
        mvc.perform(delete("/appointments/{id}", firstId)).andExpect(status().isNoContent());
        slots(1).andExpect(jsonPath("$.length()").value(15));
    }

    @Test
    void concurrentBookingsForTheSameVetAndStartHaveOneWinner() throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Integer> first = concurrentBooking(7, ready, start);
        Callable<Integer> second = concurrentBooking(8, ready, start);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> firstStatus = executor.submit(first);
            Future<Integer> secondStatus = executor.submit(second);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            int[] statuses = {firstStatus.get(10, TimeUnit.SECONDS), secondStatus.get(10, TimeUnit.SECONDS)};
            assertThat(statuses)
                .containsExactlyInAnyOrder(201, 409);
            assertThat(repository.findAll()).singleElement()
                .satisfies(appointment -> assertThat(appointment.id()).isPositive());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void rejectsTimesOutsideTheSlotGridAndPastDates() throws Exception {
        book(1, 7, date, "09:15").andExpect(status().isBadRequest());
        book(1, 7, date, "17:00").andExpect(status().isBadRequest());
        book(1, 7, date.minusDays(2), "09:00").andExpect(status().isBadRequest());
        assertThat(repository.count()).isZero();
    }

    private Callable<Integer> concurrentBooking(int petId, CountDownLatch ready, CountDownLatch start) {
        return () -> {
            ready.countDown();
            assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
            return book(1, petId, date, "09:00").andReturn().getResponse().getStatus();
        };
    }

    private ResultActions slots(int vetId) throws Exception {
        return mvc.perform(get("/vets/{vetId}/slots", vetId).param("date", date.toString()))
            .andExpect(status().isOk());
    }

    private ResultActions book(int vetId, int petId, LocalDate date, String start) throws Exception {
        String body = """
            {"vetId": %d, "ownerId": 6, "petId": %d, "date": "%s", "start": "%s"}
            """.formatted(vetId, petId, date, start);
        return mvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int bookedId(ResultActions response) throws Exception {
        byte[] body = response.andExpect(status().isCreated())
            .andExpect(jsonPath("$.end").value("09:30"))
            .andReturn().getResponse().getContentAsByteArray();
        int id = json.readTree(body).path("id").asInt();
        assertThat(id).isPositive();
        return id;
    }
}
