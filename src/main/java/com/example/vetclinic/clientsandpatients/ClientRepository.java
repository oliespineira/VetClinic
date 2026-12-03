package com.example.vetclinic.clientsandpatients;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, String> {

    List<Client> findByNameContainingIgnoreCaseOrderByNameAsc(String name);

    /** The client with the highest ID, used to generate the next one. */
    Optional<Client> findTopByOrderByIdDesc();
}