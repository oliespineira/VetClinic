package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.common.exception.BusinessRuleException;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A patient. All kinds are stored in one table; animal_kind says which subclass a row is. */
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "animal_kind")
public abstract class Animal {

    @Id
    private String id;

    private String name;
    private LocalDate dateOfBirth;
    private LocalDate registrationDate;
    private BigDecimal weightKg;

    @ManyToOne(optional = false)
    private Client owner;

    protected Animal() {
    }

    protected Animal(String id, String name, Client owner, LocalDate dateOfBirth) {
        if (id == null || id.isBlank()) {
            throw new BusinessRuleException("Animal ID is required");
        }
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Animal name is required");
        }
        if (owner == null) {
            throw new BusinessRuleException("An animal must have an owner");
        }
        if (dateOfBirth != null && dateOfBirth.isAfter(LocalDate.now())) {
            throw new BusinessRuleException("Date of birth cannot be in the future");
        }
        this.id = id;
        this.name = name;
        this.owner = owner;
        this.dateOfBirth = dateOfBirth;
        this.registrationDate = LocalDate.now();
        owner.addAnimal(this);
    }

    /** Each subclass answers with its own species (polymorphism). */
    public abstract Species getSpecies();

    public void updateWeight(BigDecimal kg) {
        if (kg == null || kg.signum() <= 0) {
            throw new BusinessRuleException("Weight must be greater than zero");
        }
        this.weightKg = kg;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public LocalDate getRegistrationDate() { return registrationDate; }
    public BigDecimal getWeightKg() { return weightKg; }
    public Client getOwner() { return owner; }
}