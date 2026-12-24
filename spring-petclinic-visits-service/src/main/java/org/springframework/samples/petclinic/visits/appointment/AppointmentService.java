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
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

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

    Booking book(int vetId, int ownerId, int petId, LocalDate date, LocalTime start) {
        if (start.isBefore(OPENING) || !start.isBefore(CLOSING)
                || start.getMinute() % SLOT_MINUTES != 0 || start.getSecond() != 0 || start.getNano() != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start must match a 30-minute clinic slot");
        }

        LocalDateTime startsAt = date.atTime(start);
        directory.requireVet(vetId);
        directory.requireOwnedPet(ownerId, petId);
        if (!startsAt.isAfter(LocalDateTime.now(clinicZone))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The slot has already started");
        }

        try {
            Appointment appointment = repository.saveAndFlush(new Appointment(vetId, ownerId, petId, startsAt));
            return new Booking(appointment.id(), vetId, ownerId, petId, date, start, start.plusMinutes(SLOT_MINUTES));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The slot is already booked", exception);
            }
            throw exception;
        }
    }

    void cancel(int id) {
        repository.cancel(id);
    }

    record Slot(@JsonFormat(pattern = "HH:mm") LocalTime start,
                @JsonFormat(pattern = "HH:mm") LocalTime end) {
    }

    record Booking(int id, int vetId, int ownerId, int petId, LocalDate date,
                   @JsonFormat(pattern = "HH:mm") LocalTime start,
                   @JsonFormat(pattern = "HH:mm") LocalTime end) {
    }
}
