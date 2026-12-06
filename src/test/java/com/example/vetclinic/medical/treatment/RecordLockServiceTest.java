package com.example.vetclinic.medical.treatment;

import com.example.vetclinic.audit.AuditService;
import com.example.vetclinic.clientsandpatients.Animal;
import com.example.vetclinic.clientsandpatients.AnimalRepository;
import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.clientsandpatients.Dog;
import com.example.vetclinic.franchise.ClinicManager;
import com.example.vetclinic.franchise.EmployeeRepository;
import com.example.vetclinic.franchise.Receptionist;
import com.example.vetclinic.franchise.VetGeneral;
import com.example.vetclinic.franchise.VetSurgeon;
import com.example.vetclinic.medical.treatment.exception.RecordLockedException;
import com.example.vetclinic.medical.treatment.exception.UnauthorizedActionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The edit lock on a patient's medical file (guide, Appendix G): Dr Smith takes Rex's
 * file at 10:30, so it is locked until 10:45 unless she releases it first.
 */
@ExtendWith(MockitoExtension.class)
class RecordLockServiceTest {

    private static final Duration FIFTEEN_MINUTES = Duration.ofMinutes(15);

    @Mock private RecordLockRepository lockRepository;
    @Mock private AnimalRepository animalRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private AuditService auditService;

    private Animal rex;
    private VetGeneral drSmith;
    private VetSurgeon drWilson;

    @BeforeEach
    void setUp() {
        rex = new Dog("PET-0001", "Rex", new Client("OWN-0001", "Jane Doe", "jane@example.com", null));
        drSmith = new VetGeneral(1L, "Dr Smith", "smith@clinic.com");
        drWilson = new VetSurgeon(2L, "Dr Wilson", "wilson@clinic.com");
    }

    private static LocalDateTime at(int hour, int minute) {
        return LocalDateTime.of(2026, 12, 1, hour, minute);
    }

    /** The service as it would run at that time of day. */
    private RecordLockService serviceAt(LocalDateTime now) {
        Clock clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        return new RecordLockService(lockRepository, animalRepository, employeeRepository, auditService, clock, 15);
    }

    /** Dr Smith opened Rex's file at 10:30. */
    private RecordLock givenSmithHoldsRexFrom1030() {
        RecordLock lock = new RecordLock(rex, drSmith, at(10, 30), FIFTEEN_MINUTES);
        when(lockRepository.findByAnimalId("PET-0001")).thenReturn(Optional.of(lock));
        return lock;
    }

    private void givenSavesSucceed() {
        when(lockRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    // ------------------------------------------------------------- locking

    @Test
    void lockForEditing_onAFreeRecord_locksItForFifteenMinutes() {
        when(lockRepository.findByAnimalId("PET-0001")).thenReturn(Optional.empty());
        givenSavesSucceed();

        RecordLock lock = serviceAt(at(10, 30)).lockForEditing(drSmith, rex);

        assertThat(lock.getLockedBy()).isSameAs(drSmith);
        assertThat(lock.getLockedAt()).isEqualTo(at(10, 30));
        assertThat(lock.getExpiresAt()).isEqualTo(at(10, 45));
    }

    @Test
    void lockForEditing_whileAnotherVetHoldsIt_isRejectedAsConflict() {
        givenSmithHoldsRexFrom1030();

        RecordLockedException e = assertThrows(RecordLockedException.class,
                () -> serviceAt(at(10, 35)).lockForEditing(drWilson, rex));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(e.getMessage())
                .contains("Rex's record is currently being edited by Dr Smith")
                .contains("until 10:45")
                .contains("Please wait until the record becomes available");
        verify(lockRepository, never()).saveAndFlush(any());
    }

    @Test
    void lockForEditing_oneSecondBeforeExpiry_isStillLocked() {
        givenSmithHoldsRexFrom1030();

        assertThrows(RecordLockedException.class,
                () -> serviceAt(at(10, 44).plusSeconds(59)).lockForEditing(drWilson, rex));
    }

    @Test
    void lockForEditing_afterTheLockExpired_letsTheNextVetTakeItOver() {
        givenSmithHoldsRexFrom1030();
        givenSavesSucceed();

        RecordLock lock = serviceAt(at(10, 45)).lockForEditing(drWilson, rex);

        assertThat(lock.getLockedBy()).isSameAs(drWilson);
        assertThat(lock.getLockedAt()).isEqualTo(at(10, 45));
        assertThat(lock.getExpiresAt()).isEqualTo(at(11, 0));
    }

    @Test
    void lockForEditing_byTheHolder_extendsTheLockFromNow() {
        givenSmithHoldsRexFrom1030();
        givenSavesSucceed();

        RecordLock lock = serviceAt(at(10, 40)).lockForEditing(drSmith, rex);

        assertThat(lock.getLockedAt()).isEqualTo(at(10, 30));   // still the same editing session
        assertThat(lock.getExpiresAt()).isEqualTo(at(10, 55));
    }

    @Test
    void lockForEditing_whenTheDatabaseRefusesASecondLock_isRejectedAsConflict() {
        // Two vets pressed the button at the same moment: the unique key on animal_id refuses the second row.
        when(lockRepository.findByAnimalId("PET-0001")).thenReturn(Optional.empty());
        when(lockRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uk_record_lock_animal"));

        RecordLockedException e = assertThrows(RecordLockedException.class,
                () -> serviceAt(at(10, 30)).lockForEditing(drWilson, rex));

        assertThat(e.getMessage()).contains("being edited by another specialist");
    }

    @Test
    void startEditing_byReceptionist_isRejectedAsForbidden() {
        Receptionist ana = new Receptionist(3L, "Ana Lopez", "ana@clinic.com");
        when(employeeRepository.findById(3L)).thenReturn(Optional.of(ana));

        UnauthorizedActionException e = assertThrows(UnauthorizedActionException.class,
                () -> serviceAt(at(10, 30)).startEditing(3L, "PET-0001"));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        verifyNoInteractions(lockRepository);
    }

    // ------------------------------------------------------------ releasing

    @Test
    void release_byTheHolder_freesTheRecord() {
        RecordLock lock = givenSmithHoldsRexFrom1030();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(drSmith));

        serviceAt(at(10, 35)).release(1L, "PET-0001");

        verify(lockRepository).delete(lock);
        verifyNoInteractions(auditService);
    }

    @Test
    void release_byAnotherVet_isRejectedAndTheLockStays() {
        givenSmithHoldsRexFrom1030();
        when(employeeRepository.findById(2L)).thenReturn(Optional.of(drWilson));

        UnauthorizedActionException e = assertThrows(UnauthorizedActionException.class,
                () -> serviceAt(at(10, 35)).release(2L, "PET-0001"));

        assertThat(e.getMessage()).contains("Only Dr Smith or the clinic manager");
        verify(lockRepository, never()).delete(any());
    }

    @Test
    void release_byClinicManager_freesSomeoneElsesLockAndIsAudited() {
        RecordLock lock = givenSmithHoldsRexFrom1030();
        ClinicManager marta = new ClinicManager(4L, "Marta Gil", "manager@clinic.com", null);
        when(employeeRepository.findById(4L)).thenReturn(Optional.of(marta));

        serviceAt(at(10, 35)).release(4L, "PET-0001");

        verify(lockRepository).delete(lock);
        verify(auditService).record(eq(marta), eq("RecordLock"), any(), eq("lockedBy"), eq("Dr Smith"), anyString());
    }

    @Test
    void release_whenNothingIsLocked_doesNothing() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(drSmith));
        when(lockRepository.findByAnimalId("PET-0001")).thenReturn(Optional.empty());

        serviceAt(at(10, 35)).release(1L, "PET-0001");

        verify(lockRepository, never()).delete(any());
    }

    // -------------------------------------------------------------- reading

    @Test
    void activeLock_showsTheLockUntilItExpires() {
        givenSmithHoldsRexFrom1030();

        assertThat(serviceAt(at(10, 44)).activeLock("PET-0001")).isPresent();
        assertThat(serviceAt(at(10, 45)).activeLock("PET-0001")).isEmpty();
    }

    @Test
    void timeoutOfZeroMinutes_isRefused() {
        Clock clock = Clock.systemUTC();

        assertThrows(IllegalArgumentException.class, () -> new RecordLockService(
                lockRepository, animalRepository, employeeRepository, auditService, clock, 0));
    }
}
