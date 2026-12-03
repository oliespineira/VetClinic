package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Business rules for animals (the patients). */
@Service
@Transactional
public class AnimalService {

    static final String PREFIX = "PET";

    private final AnimalRepository animalRepository;
    private final ClientService clientService;

    public AnimalService(AnimalRepository animalRepository, ClientService clientService) {
        this.animalRepository = animalRepository;
        this.clientService = clientService;
    }

    /**
     * Registers a new animal for an existing client. The kind decides which
     * subclass is created (a small factory), and each subclass checks its own fields.
     */
    public Animal register(String ownerId, AnimalKind kind, String name, LocalDate dateOfBirth,
                           String breed, String speciesName, Species livestockType,
                           String earTagNumber, String microchipNumber) {
        Client owner = clientService.get(ownerId);
        if (kind == null) {
            throw new BusinessRuleException("The kind of animal is required");
        }
        String id = IdGenerator.next(PREFIX,
                animalRepository.findTopByOrderByIdDesc().map(Animal::getId));

        Animal animal = switch (kind) {
            case DOG -> new Dog(id, name, owner, dateOfBirth, breed);
            case CAT -> new Cat(id, name, owner, dateOfBirth, breed);
            case EXOTIC -> new Exotic(id, name, owner, dateOfBirth, speciesName);
            case FARM -> new FarmAnimal(id, name, owner, dateOfBirth, livestockType, earTagNumber);
        };

        if (microchipNumber != null && !microchipNumber.isBlank()) {
            if (!(animal instanceof CompanionAnimal pet)) {
                throw new BusinessRuleException("Farm animals use an ear tag, not a microchip");
            }
            pet.registerMicrochip(microchipNumber);
        }
        return animalRepository.save(animal);
    }

    @Transactional(readOnly = true)
    public Animal get(String id) {
        return animalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Animal", id));
    }

    @Transactional(readOnly = true)
    public List<Animal> getAnimalsOfClient(String clientId) {
        clientService.get(clientId);
        return animalRepository.findByOwnerIdOrderByNameAsc(clientId);
    }

    public Animal updateWeight(String animalId, BigDecimal kg) {
        Animal animal = get(animalId);
        animal.updateWeight(kg);
        return animal;
    }

    /** For treatments: starts a withdrawal period on a farm animal. Pets have none, so they are skipped. */
    public void applyWithdrawalPeriod(String animalId, LocalDate treatedOn, int days) {
        if (get(animalId) instanceof FarmAnimal farmAnimal) {
            farmAnimal.applyWithdrawalPeriod(treatedOn, days);
        }
    }
}