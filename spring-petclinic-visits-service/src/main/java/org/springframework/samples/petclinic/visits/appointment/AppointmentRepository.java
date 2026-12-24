package org.springframework.samples.petclinic.visits.appointment;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

interface AppointmentRepository extends JpaRepository<Appointment, Integer> {

    @Query("""
        select appointment.startsAt from Appointment appointment
        where appointment.vetId = :vetId
          and appointment.startsAt >= :from
          and appointment.startsAt < :until
        """)
    List<LocalDateTime> findBookedStarts(int vetId, LocalDateTime from, LocalDateTime until);

    @Modifying
    @Transactional
    @Query("delete from Appointment appointment where appointment.id = :id")
    void cancel(int id);
}
