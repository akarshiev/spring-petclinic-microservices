package org.springframework.samples.petclinic.visits.appointment;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "appointments")
class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "vet_id", nullable = false)
    private int vetId;

    @Column(name = "owner_id", nullable = false)
    private int ownerId;

    @Column(name = "pet_id", nullable = false)
    private int petId;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    protected Appointment() {
    }

    Appointment(int vetId, int ownerId, int petId, LocalDateTime startsAt) {
        this.vetId = vetId;
        this.ownerId = ownerId;
        this.petId = petId;
        this.startsAt = startsAt;
    }

    int id() {
        return id;
    }
}
