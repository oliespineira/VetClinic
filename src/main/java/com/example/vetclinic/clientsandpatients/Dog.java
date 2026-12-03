package com.example.vetclinic.clientsandpatients;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;

@Entity
@DiscriminatorValue("DOG")
public class Dog extends CompanionAnimal {

    private String breed;

    protected Dog() {
    }

    public Dog(String id, String name, Client owner) {
        this(id, name, owner, null, null);
    }

    public Dog(String id, String name, Client owner, LocalDate dateOfBirth, String breed) {
        super(id, name, owner, dateOfBirth);
        this.breed = breed;
    }

    @Override
    public Species getSpecies() {
        return Species.DOG;
    }

    public String getBreed() { return breed; }
}