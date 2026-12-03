package com.example.vetclinic.clientsandpatients;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;

@Entity
@DiscriminatorValue("CAT")
public class Cat extends CompanionAnimal {

    private String breed;

    protected Cat() {
    }

    public Cat(String id, String name, Client owner) {
        this(id, name, owner, null, null);
    }

    public Cat(String id, String name, Client owner, LocalDate dateOfBirth, String breed) {
        super(id, name, owner, dateOfBirth);
        this.breed = breed;
    }

    @Override
    public Species getSpecies() {
        return Species.CAT;
    }

    public String getBreed() { return breed; }
}