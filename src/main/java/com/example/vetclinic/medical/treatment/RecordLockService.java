package com.example.vetclinic.medical.treatment;

import com.example.vetclinic.audit.AuditService;
import com.example.vetclinic.clientsandpatients.Animal;
import com.example.vetclinic.clientsandpatients.AnimalRepository;
import com.example.vetclinic.common.exception.NotFoundException;
import com.example.vetclinic.franchise.Employee;
import com.example.vetclinic.franchise.EmployeeRepository;
import com.example.vetclinic.franchise.StaffRole;
import com.example.vetclinic.medical.treatment.exception.RecordLockedException;
import com.example.vetclinic.medical.treatment.exception.UnauthorizedActionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Makes sure only one employee edits an animal's medical file at a time.
 *
 * Every change to the clinical file (opening a visit, giving a vaccine or medicine,
 * planning, completing or cancelling a surgery) goes through TreatmentService, which
 * calls lockForEditing first. So the rule holds for the web pages and the REST API
 * alike, not only in the UI.
 *
 * Read-only policy: while the file is locked, everyone else can still open and read
 * it; only their changes are refused. Reading cannot overwrite anything, and the front
 * desk or another vet may need the history (allergies, last vaccine) right away.
 *
 * Release: the holder presses "Finish editing", the clinic manager frees a lock left
 * behind, or the lock simply expires after the timeout (15 minutes by default) and the
 * next writer takes it over.
 */
@Service
@Transactional
public class RecordLockService {

    private final RecordLockRepository lockRepository;
    private final AnimalRepository animalRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditService auditService;
    private final Clock clock;
    private final Duration timeout;

    public RecordLockService(RecordLockRepository lockRepository, AnimalRepository animalRepository,
                             EmployeeRepository employeeRepository, AuditService auditService, Clock clock,
                             @Value("${vetclinic.record-lock.minutes:15}") long timeoutMinutes) {
        if (timeoutMinutes <= 0) {
            throw new IllegalArgumentException("The record lock timeout must be at least one minute");
        }
        this.lockRepository = lockRepository;
        this.animalRepository = animalRepository;
        this.employeeRepository = employeeRepository;
        this.auditService = auditService;
        this.clock = clock;
        this.timeout = Duration.ofMinutes(timeoutMinutes);
    }

    /** A vet asks to edit the file ("Start editing" on the patient page, or POST on the API). */
    public RecordLock startEditing(Long actorId, String animalId) {
        Employee actor = findEmployee(actorId);
        if (!actor.canTreatAnimals()) {
            throw new UnauthorizedActionException(
                    actor.getName() + " (" + actor.getRole() + ") cannot edit medical files");
        }
        Animal animal = animalRepository.findById(animalId)
                .orElseThrow(() -> new NotFoundException("Animal not found: " + animalId));
        return lockForEditing(actor, animal);
    }

    /**
     * Called before every change to the file. Takes the lock if it is free or has
     * expired, extends it if the actor already holds it, and refuses if anyone else
     * holds it. Runs inside the caller's transaction, so a change that fails later
     * does not leave a lock behind.
     */
    public RecordLock lockForEditing(Employee actor, Animal animal) {
        LocalDateTime now = LocalDateTime.now(clock);
        RecordLock lock = lockRepository.findByAnimalId(animal.getId()).orElse(null);
        if (lock == null) {
            lock = new RecordLock(animal, actor, now, timeout);
        } else if (lock.isHeldBy(actor)) {
            lock.extend(now, timeout);
        } else if (lock.isExpired(now)) {
            lock.takeOver(actor, now, timeout);
        } else {
            throw new RecordLockedException(animal.getName(), lock.getLockedBy().getName(), lock.getExpiresAt());
        }
        try {
            return lockRepository.saveAndFlush(lock);
        } catch (DataIntegrityViolationException | ObjectOptimisticLockingFailureException lostTheRace) {
            // Someone else created or took over this lock a moment before us; the
            // database refused our copy (unique animal_id / @Version check).
            throw new RecordLockedException(animal.getName());
        }
    }

    /**
     * "Finish editing". The holder can always release; anyone can clear an expired lock;
     * the clinic manager can free a lock someone forgot (and that is audited).
     */
    public void release(Long actorId, String animalId) {
        Employee actor = findEmployee(actorId);
        Optional<RecordLock> found = lockRepository.findByAnimalId(animalId);
        if (found.isEmpty()) {
            return;   // already free
        }
        RecordLock lock = found.get();
        if (lock.isHeldBy(actor) || lock.isExpired(LocalDateTime.now(clock))) {
            lockRepository.delete(lock);
        } else if (actor.getRole() == StaffRole.CLINIC_MANAGER) {
            auditService.record(actor, "RecordLock", lock.getId(), "lockedBy",
                    lock.getLockedBy().getName(), "released by manager");
            lockRepository.delete(lock);
        } else {
            throw new UnauthorizedActionException("Only " + lock.getLockedBy().getName()
                    + " or the clinic manager can release the lock on " + lock.getAnimal().getName() + "'s record");
        }
    }

    /** The lock that is in force right now, if any. An expired lock counts as free. */
    @Transactional(readOnly = true)
    public Optional<RecordLock> activeLock(String animalId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return lockRepository.findByAnimalId(animalId).filter(lock -> !lock.isExpired(now));
    }

    public Duration getTimeout() {
        return timeout;
    }

    private Employee findEmployee(Long employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new NotFoundException("Employee not found: " + employeeId));
    }
}
