package com.example.vetclinic.clientsandpatients.dto;

import com.example.vetclinic.clientsandpatients.Animal;
import com.example.vetclinic.clientsandpatients.CompanionAnimal;
import com.example.vetclinic.clientsandpatients.FarmAnimal;
import com.example.vetclinic.clientsandpatients.Species;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AnimalResponse(String id, String name, Species species, String ownerId,
                             LocalDate dateOfBirth, BigDecimal weightKg,
                             String microchipNumber, String earTagNumber,
                             LocalDate withdrawalEndDate) {

    public static AnimalResponse from(Animal a) {
        String microchip = a instanceof CompanionAnimal pet ? pet.getMicrochipNumber() : null;
        String earTag = a instanceof FarmAnimal farm ? farm.getEarTagNumber() : null;
        LocalDate withdrawal = a instanceof FarmAnimal farm ? farm.getWithdrawalEndDate() : null;
        return new AnimalResponse(a.getId(), a.getName(), a.getSpecies(), a.getOwner().getId(),
                a.getDateOfBirth(), a.getWeightKg(), microchip, earTag, withdrawal);
    }
}