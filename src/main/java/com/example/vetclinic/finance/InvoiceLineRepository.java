package com.example.vetclinic.finance;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceLineRepository extends JpaRepository<InvoiceLine, Long> {
    boolean existsByTreatment_Id(Long treatmentId);
}
