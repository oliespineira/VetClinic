package com.example.vetclinic.finance;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.id = :id")
    Optional<Invoice> findForPayment(Long id);

    boolean existsByClientIdAndReference(String clientId, UUID reference);

    List<Invoice> findByClientIdAndLocationIdOrderByIdDesc(String clientId, Long locationId);
    List<Invoice> findByClientIdAndLocationClinicIdOrderByIdDesc(String clientId, Long clinicId);
    List<Invoice> findByLocationClinicId(Long clinicId);
    List<Invoice> findByLocationClinicIdAndIssueDateBetween(Long clinicId, LocalDate start, LocalDate end);
}
