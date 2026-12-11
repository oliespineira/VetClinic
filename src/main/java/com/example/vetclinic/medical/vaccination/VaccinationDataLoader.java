package com.example.vetclinic.medical.vaccination;

import com.example.vetclinic.clientsandpatients.Species;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sample vaccination protocols for dogs and cats, loaded at startup so a patient can be
 * put on a schedule straight away. Invented demo values, not veterinary advice. Does
 * nothing if protocols already exist, so a saved database never gets duplicates.
 */
@Component
public class VaccinationDataLoader implements CommandLineRunner {

    private final VaccinationProtocolRepository protocolRepository;
    private final VaccinationService vaccinationService;

    public VaccinationDataLoader(VaccinationProtocolRepository protocolRepository,
                                 VaccinationService vaccinationService) {
        this.protocolRepository = protocolRepository;
        this.vaccinationService = vaccinationService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (protocolRepository.count() > 0) {
            return;
        }
        // name, species, initial doses, weeks between them, booster every N months
        vaccinationService.createProtocol("Rabies", Species.DOG, 1, 0, 12);
        vaccinationService.createProtocol("DHPP", Species.DOG, 3, 3, 12);
        vaccinationService.createProtocol("Rabies", Species.CAT, 1, 0, 12);
        vaccinationService.createProtocol("FVRCP", Species.CAT, 2, 3, 12);
    }
}
