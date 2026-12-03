package com.example.vetclinic.clientsandpatients;

import com.example.vetclinic.common.exception.BusinessRuleException;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A client of the clinic: the owner of one or more animals. */
@Entity
public class Client {

    @Id
    private String id;

    private String name;
    private String email;
    private String phone;
    private LocalDate registrationDate;

    /** The foreign key lives in the animal table (Animal.owner). */
    @OneToMany(mappedBy = "owner")
    private List<Animal> animals = new ArrayList<>();

    protected Client() {
    }

    public Client(String id, String name, String email, String phone) {
        this(id, name, email, phone, LocalDate.now());
    }

    public Client(String id, String name, String email, String phone, LocalDate registrationDate) {
        if (id == null || id.isBlank()) {
            throw new BusinessRuleException("Client ID is required");
        }
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Client name is required");
        }
        if (registrationDate == null) {
            throw new BusinessRuleException("Registration date is required");
        }
        this.id = id;
        this.name = name;
        this.registrationDate = registrationDate;
        setContactDetails(email, phone);
    }

    public void updateContactDetails(String email, String phone) {
        setContactDetails(email, phone);
    }

    /** Package-private: only Animal (same package) calls it. */
    void addAnimal(Animal animal) {
        if (animal != null && !animals.contains(animal)) {
            animals.add(animal);
        }
    }

    private void setContactDetails(String email, String phone) {
        boolean hasEmail = email != null && !email.isBlank();
        boolean hasPhone = phone != null && !phone.isBlank();
        if (!hasEmail && !hasPhone) {
            throw new BusinessRuleException("A client needs an email or a phone number");
        }
        if (hasEmail && !email.contains("@")) {
            throw new BusinessRuleException("Client email is not valid: " + email);
        }
        this.email = hasEmail ? email : null;
        this.phone = hasPhone ? phone : null;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public LocalDate getRegistrationDate() { return registrationDate; }
    public List<Animal> getAnimals() { return Collections.unmodifiableList(animals); }
}