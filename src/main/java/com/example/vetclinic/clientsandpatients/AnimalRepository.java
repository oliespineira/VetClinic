package com.example.vetclinic.clientsandpatients;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Database access for animals. Public because appointments, vaccination and treatments look animals up. */
public interface AnimalRepository extends JpaRepository<Animal, String> {

    List<Animal> findByOwnerIdOrderByNameAsc(String ownerId);

    /** Animals registered on or after a date, for the dashboard. */
    long countByRegistrationDateGreaterThanEqual(LocalDate date);

    /** The animal with the highest ID, used to generate the next one. */
    Optional<Animal> findTopByOrderByIdDesc();
}