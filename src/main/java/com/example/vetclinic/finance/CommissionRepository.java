package com.example.vetclinic.finance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface CommissionRepository extends JpaRepository<Commission, Long> {
    boolean existsByTreatmentId(Long treatmentId);

    List<Commission> findByLocationClinicIdAndPaymentDateBetween(Long clinicId, LocalDate start, LocalDate end);
}
