package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.common.exception.NotFoundException;
import com.example.vetclinic.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnimalServiceTest {

    private AnimalRepository animalRepository;
    private ClientService clientService;
    private AnimalService service;
    private Client owner;

    @BeforeEach
    void setUp() {
        animalRepository = mock(AnimalRepository.class);
        clientService = mock(ClientService.class);
        service = new AnimalService(animalRepository, clientService);
        owner = new Client("OWN-0001", "Ana García", "ana@example.com", null);
        when(clientService.get("OWN-0001")).thenReturn(owner);
        when(animalRepository.save(any(Animal.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void register_createsTheRightSubclassWithTheNextId() {
        when(animalRepository.findTopByOrderByIdDesc())
                .thenReturn(Optional.of(new Cat("PET-0007", "Milo", owner)));

        Animal dog = service.register("OWN-0001", AnimalKind.DOG, "Rex", null,
                "Beagle", null, null, null, "724000000000001");

        assertInstanceOf(Dog.class, dog);
        assertEquals("PET-0008", dog.getId());
        assertEquals(Species.DOG, dog.getSpecies());
        assertEquals("724000000000001", ((Dog) dog).getMicrochipNumber());
        assertTrue(owner.getAnimals().contains(dog));
    }

    @Test
    void register_throwsWhenClientDoesNotExist() {
        when(clientService.get("OWN-9999")).thenThrow(new ResourceNotFoundException("Client", "OWN-9999"));

        assertThrows(NotFoundException.class, () -> service.register("OWN-9999", AnimalKind.CAT,
                "Milo", null, null, null, null, null, null));
        verify(animalRepository, never()).save(any());
    }

    @Test
    void register_rejectsFarmAnimalWithoutEarTag() {
        when(animalRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());

        assertThrows(BusinessRuleException.class, () -> service.register("OWN-0001", AnimalKind.FARM,
                "Bella", null, null, null, Species.CATTLE, " ", null));
    }

    @Test
    void register_rejectsFarmAnimalWithoutLivestockTypeAsBadRequest() {
        when(animalRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());

        // Used to be a NullPointerException (500); it must be a normal 400 with a clear message.
        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> service.register("OWN-0001",
                AnimalKind.FARM, "Bella", null, null, null, null, "ES-0123", null));
        assertEquals(400, e.getStatus().value());
        verify(animalRepository, never()).save(any());
    }

    @Test
    void register_rejectsMicrochipOnFarmAnimal() {
        when(animalRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());

        assertThrows(BusinessRuleException.class, () -> service.register("OWN-0001", AnimalKind.FARM,
                "Bella", null, null, null, Species.CATTLE, "ES0123", "724000000000001"));
    }

    @Test
    void microchip_mustHaveFifteenDigits() {
        Dog rex = new Dog("PET-0001", "Rex", owner);

        assertThrows(BusinessRuleException.class, () -> rex.registerMicrochip("12345"));
    }

    @Test
    void updateWeight_rejectsZeroOrNegative() {
        when(animalRepository.findById("PET-0001")).thenReturn(Optional.of(new Dog("PET-0001", "Rex", owner)));

        assertThrows(BusinessRuleException.class, () -> service.updateWeight("PET-0001", BigDecimal.ZERO));
    }

    @Test
    void farmAnimal_isNotSafeToSellDuringWithdrawalPeriod() {
        FarmAnimal cow = new FarmAnimal("PET-0002", "Bella", owner, null, Species.CATTLE, "ES0123");
        LocalDate treated = LocalDate.of(2026, 12, 1);

        cow.applyWithdrawalPeriod(treated, 10);

        assertFalse(cow.isSafeToSell(LocalDate.of(2026, 12, 11)));
        assertTrue(cow.isSafeToSell(LocalDate.of(2026, 12, 12)));
    }

    @Test
    void farmAnimal_keepsTheLongerWithdrawalPeriod() {
        FarmAnimal cow = new FarmAnimal("PET-0002", "Bella", owner, null, Species.CATTLE, "ES0123");
        LocalDate treated = LocalDate.of(2026, 12, 1);

        cow.applyWithdrawalPeriod(treated, 28);
        cow.applyWithdrawalPeriod(treated.plusDays(2), 5);

        assertEquals(LocalDate.of(2026, 12, 29), cow.getWithdrawalEndDate());
    }
}