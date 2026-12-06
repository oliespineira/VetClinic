package com.example.vetclinic.clientsandpatients;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sample data for the clients-and-patients slice, loaded at startup: one invented
 * owner with two pets, a dog and a cat (OWN-0001 Jane Doe / PET-0001 Rex and
 * PET-0002 Milo), because one owner with several pets is the case the clinic must
 * handle. The demo, the user guide and the integration tests use these ids. Does
 * nothing if animals already exist, so restarting with a saved database never adds
 * duplicates.
 */
@Component
public class ClientsAndPatientsDataLoader implements CommandLineRunner {

    private final ClientRepository clientRepository;
    private final AnimalRepository animalRepository;

    public ClientsAndPatientsDataLoader(ClientRepository clientRepository, AnimalRepository animalRepository) {
        this.clientRepository = clientRepository;
        this.animalRepository = animalRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (animalRepository.count() > 0) {
            return;
        }
        Client owner = clientRepository.save(
                new Client("OWN-0001", "Jane Doe", "jane.doe@example.com", "+34 600 000 000"));
        animalRepository.save(new Dog("PET-0001", "Rex", owner));
        animalRepository.save(new Cat("PET-0002", "Milo", owner));
    }
}
