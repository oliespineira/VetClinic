package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.common.exception.BusinessRuleException;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;

/** Rabbits, birds, reptiles and other pets that are not dogs or cats. */
@Entity
@DiscriminatorValue("EXOTIC")
public class Exotic extends CompanionAnimal {

    private String speciesName;

    protected Exotic() {
    }

    public Exotic(String id, String name, Client owner, LocalDate dateOfBirth, String speciesName) {
        super(id, name, owner, dateOfBirth);
        if (speciesName == null || speciesName.isBlank()) {
            throw new BusinessRuleException("An exotic animal needs its species name");
        }
        this.speciesName = speciesName;
    }

    @Override
    public Species getSpecies() {
        return Species.EXOTIC;
    }

    public String getSpeciesName() { return speciesName; }
}