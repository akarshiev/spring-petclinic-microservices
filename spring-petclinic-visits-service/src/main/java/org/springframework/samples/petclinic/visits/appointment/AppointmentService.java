package org.springframework.samples.petclinic.visits.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
class AppointmentService {

    private static final LocalTime OPENING = LocalTime.of(9, 0);
    private static final LocalTime CLOSING = LocalTime.of(17, 0);
    private static final int SLOT_MINUTES = 30;

    private final AppointmentRepository repository;
    private final ClinicDirectory directory;
    private final ZoneId clinicZone;

    AppointmentService(AppointmentRepository repository, ClinicDirectory directory,
                       @Value("${petclinic.appointments.zone:America/Chicago}") String clinicZone) {
        this.repository = repository;
        this.directory = directory;
        this.clinicZone = ZoneId.of(clinicZone);
    }

    List<Slot> availableSlots(int vetId, LocalDate date) {
        directory.requireVet(vetId);
        LocalDateTime now = LocalDateTime.now(clinicZone);
        if (date.isBefore(now.toLocalDate())) {
            return List.of();
        }

        Set<LocalDateTime> booked = new HashSet<>(
            repository.findBookedStarts(vetId, date.atStartOfDay(), date.plusDays(1).atStartOfDay())
        );
        List<Slot> available = new ArrayList<>();
        for (LocalTime start = OPENING; start.isBefore(CLOSING); start = start.plusMinutes(SLOT_MINUTES)) {
            LocalDateTime startsAt = date.atTime(start);
            if (startsAt.isAfter(now) && !booked.contains(startsAt)) {
                available.add(new Slot(start, start.plusMinutes(SLOT_MINUTES)));
            }
        }
        return available;
    }

    record Slot(@JsonFormat(pattern = "HH:mm") LocalTime start,
                @JsonFormat(pattern = "HH:mm") LocalTime end) {
    }
}
