package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.common.exception.BusinessRuleException;
import jakarta.persistence.Entity;

import java.time.LocalDate;

/** A pet. Pets are identified by a 15-digit microchip. */
@Entity
public abstract class CompanionAnimal extends Animal {

    private String microchipNumber;

    protected CompanionAnimal() {
    }

    protected CompanionAnimal(String id, String name, Client owner, LocalDate dateOfBirth) {
        super(id, name, owner, dateOfBirth);
    }

    public void registerMicrochip(String number) {
        if (number == null || !number.matches("\\d{15}")) {
            throw new BusinessRuleException("A microchip number must have exactly 15 digits");
        }
        this.microchipNumber = number;
    }

    public String getMicrochipNumber() { return microchipNumber; }
}