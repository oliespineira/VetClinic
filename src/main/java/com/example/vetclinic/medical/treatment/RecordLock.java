package com.example.vetclinic.medical.treatment;

import com.example.vetclinic.clientsandpatients.Animal;
import com.example.vetclinic.franchise.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * The edit lock on one animal's medical file: who holds it, since when and until when.
 *
 * There is at most one row per animal. The unique constraint on animal_id means the
 * database itself refuses a second lock, even if two vets press the button at the same
 * moment. The @Version field does the same for two people taking over one expired lock.
 * A lock nobody releases simply expires; the next writer takes it over.
 */
@Entity
@Table(name = "record_lock",
        uniqueConstraints = @UniqueConstraint(name = "uk_record_lock_animal", columnNames = "animal_id"))
public class RecordLock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "animal_id", nullable = false)
    private Animal animal;

    @ManyToOne(optional = false)
    private Employee lockedBy;

    @Column(nullable = false)
    private LocalDateTime lockedAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Version
    private long version;

    protected RecordLock() {
    }

    RecordLock(Animal animal, Employee lockedBy, LocalDateTime now, Duration timeout) {
        this.animal = animal;
        takeOver(lockedBy, now, timeout);
    }

    /** The lock times out at expiresAt: from that minute on, anyone may take it. */
    public boolean isExpired(LocalDateTime now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isHeldBy(Employee employee) {
        return lockedBy.getId().equals(employee.getId());
    }

    /** The holder keeps working: the timeout starts again from now. */
    void extend(LocalDateTime now, Duration timeout) {
        this.expiresAt = now.plus(timeout);
    }

    /** A new holder (the lock was free or had expired). */
    void takeOver(Employee newHolder, LocalDateTime now, Duration timeout) {
        this.lockedBy = newHolder;
        this.lockedAt = now;
        this.expiresAt = now.plus(timeout);
    }

    public Long getId() { return id; }
    public Animal getAnimal() { return animal; }
    public Employee getLockedBy() { return lockedBy; }
    public LocalDateTime getLockedAt() { return lockedAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
}
