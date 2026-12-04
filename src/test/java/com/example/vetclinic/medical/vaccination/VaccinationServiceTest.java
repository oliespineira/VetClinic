package com.example.vetclinic.medical.vaccination;

import com.example.vetclinic.clientsandpatients.Animal;
import com.example.vetclinic.clientsandpatients.AnimalRepository;
import com.example.vetclinic.clientsandpatients.Cat;
import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.clientsandpatients.Dog;
import com.example.vetclinic.clientsandpatients.Species;
import com.example.vetclinic.common.exception.NotFoundException;
import com.example.vetclinic.medical.vaccination.exception.InvalidVaccinationScheduleException;
import com.example.vetclinic.medical.vaccination.exception.VaccinationScheduleNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VaccinationServiceTest {

    private static final LocalDate DUE = LocalDate.of(2026, 12, 9);

    @Mock private VaccinationProtocolRepository protocolRepository;
    @Mock private VaccinationScheduleRepository scheduleRepository;
    @Mock private AnimalRepository animalRepository;

    @InjectMocks private VaccinationService vaccinationService;

    private Animal rex;
    private VaccinationProtocol dogRabies;
    private VaccinationProtocol dogDhpp;

    @BeforeEach
    void setUp() {
        rex = new Dog("PET-0001", "Rex", new Client("OWN-0001", "Jane Doe", "jane@example.com", "0123"));
        dogRabies = protocol(1L, "Rabies", Species.DOG, 1, 0);
        dogDhpp = protocol(2L, "DHPP", Species.DOG, 3, 3);
    }

    /** A protocol as if it had been saved, with the id the database would give it. */
    private static VaccinationProtocol protocol(long id, String name, Species species, int doses, int weeksBetween) {
        VaccinationProtocol protocol = new VaccinationProtocol(name, species, doses, weeksBetween, 12);
        ReflectionTestUtils.setField(protocol, "id", id);
        return protocol;
    }

    @Test
    void createSchedule_putsTheAnimalOnTheProtocolWithTheFirstDueDate() {
        when(animalRepository.findById("PET-0001")).thenReturn(Optional.of(rex));
        when(protocolRepository.findById(1L)).thenReturn(Optional.of(dogRabies));
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        VaccinationSchedule schedule = vaccinationService.createSchedule("PET-0001", 1L, DUE);

        assertThat(schedule.getAnimal()).isSameAs(rex);
        assertThat(schedule.getProtocol()).isSameAs(dogRabies);
        assertThat(schedule.getDosesGiven()).isZero();
        assertThat(schedule.getNextDue()).isEqualTo(DUE);
    }

    @Test
    void createSchedule_withAProtocolForAnotherSpecies_isRejected() {
        Animal milo = new Cat("PET-0002", "Milo", rex.getOwner());
        when(animalRepository.findById("PET-0002")).thenReturn(Optional.of(milo));
        when(protocolRepository.findById(1L)).thenReturn(Optional.of(dogRabies));

        InvalidVaccinationScheduleException e = assertThrows(InvalidVaccinationScheduleException.class,
                () -> vaccinationService.createSchedule("PET-0002", 1L, DUE));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(e.getMessage()).contains("DOG").contains("Milo");
        verify(scheduleRepository, never()).save(any());
    }

    @Test
    void createSchedule_twiceForTheSameProtocol_isRejected() {
        when(animalRepository.findById("PET-0001")).thenReturn(Optional.of(rex));
        when(protocolRepository.findById(1L)).thenReturn(Optional.of(dogRabies));
        when(scheduleRepository.existsByAnimalIdAndProtocolId("PET-0001", 1L)).thenReturn(true);

        assertThrows(InvalidVaccinationScheduleException.class,
                () -> vaccinationService.createSchedule("PET-0001", 1L, DUE));
        verify(scheduleRepository, never()).save(any());
    }

    @Test
    void createRequiredSchedules_skipsProtocolsTheAnimalIsAlreadyOn() {
        when(animalRepository.findById("PET-0001")).thenReturn(Optional.of(rex));
        when(protocolRepository.findBySpecies(Species.DOG)).thenReturn(List.of(dogRabies, dogDhpp));
        when(scheduleRepository.existsByAnimalIdAndProtocolId("PET-0001", 1L)).thenReturn(true);
        when(scheduleRepository.existsByAnimalIdAndProtocolId("PET-0001", 2L)).thenReturn(false);
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<VaccinationSchedule> created = vaccinationService.createRequiredSchedules("PET-0001", DUE);

        assertThat(created).extracting(s -> s.getProtocol().getVaccineName()).containsExactly("DHPP");
        verify(scheduleRepository, times(1)).save(any());
    }

    @Test
    void recordDose_movesTheNextDueDateToTheBooster() {
        VaccinationSchedule schedule = new VaccinationSchedule(rex, dogRabies, DUE);
        when(scheduleRepository.findById(5L)).thenReturn(Optional.of(schedule));
        when(scheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        VaccinationSchedule updated = vaccinationService.recordDose(5L, DUE);

        assertThat(updated.getDosesGiven()).isEqualTo(1);
        assertThat(updated.getLastDoseDate()).isEqualTo(DUE);
        assertThat(updated.getNextDue()).isEqualTo(DUE.plusMonths(12));
    }

    @Test
    void unknownScheduleOrAnimal_isNotFound() {
        when(scheduleRepository.findById(99L)).thenReturn(Optional.empty());
        when(animalRepository.findById("PET-9999")).thenReturn(Optional.empty());

        VaccinationScheduleNotFoundException e = assertThrows(VaccinationScheduleNotFoundException.class,
                () -> vaccinationService.recordDose(99L, DUE));
        assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThrows(NotFoundException.class, () -> vaccinationService.createSchedule("PET-9999", 1L, DUE));
    }

    @Test
    void protocolWithoutDosesOrBooster_isRejected() {
        assertThrows(InvalidVaccinationScheduleException.class,
                () -> new VaccinationProtocol("Rabies", Species.DOG, 0, 0, 12));
        assertThrows(InvalidVaccinationScheduleException.class,
                () -> new VaccinationProtocol("Rabies", Species.DOG, 1, 0, 0));
        assertThrows(InvalidVaccinationScheduleException.class,
                () -> new VaccinationProtocol("DHPP", Species.DOG, 3, 0, 12));
    }
}
