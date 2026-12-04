package com.example.vetclinic.clientsandpatients;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Client c where c.id = :id")
    Optional<Client> findForBilling(String id);

    List<Client> findByNameContainingIgnoreCaseOrderByNameAsc(String name);

    /** The client with the highest ID, used to generate the next one. */
    Optional<Client> findTopByOrderByIdDesc();
}