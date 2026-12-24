package org.springframework.samples.petclinic.visits.appointment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AppointmentResource {

    private final AppointmentService appointments;

    AppointmentResource(AppointmentService appointments) {
        this.appointments = appointments;
    }

    @GetMapping("/vets/{vetId}/slots")
    List<AppointmentService.Slot> slots(@PathVariable @Positive int vetId,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return appointments.availableSlots(vetId, date);
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    AppointmentService.Booking book(@Valid @RequestBody BookingRequest request) {
        return appointments.book(request.vetId(), request.ownerId(), request.petId(), request.date(), request.start());
    }

    @DeleteMapping("/appointments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@PathVariable @Positive int id) {
        appointments.cancel(id);
    }

    record BookingRequest(@Positive int vetId, @Positive int ownerId, @Positive int petId,
                          @NotNull LocalDate date, @NotNull LocalTime start) {
    }
}
