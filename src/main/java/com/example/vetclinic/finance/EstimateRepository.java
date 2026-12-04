package com.example.vetclinic.finance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EstimateRepository extends JpaRepository<Estimate, Long> {
    List<Estimate> findByClientIdAndLocationIdOrderByIdDesc(String clientId, Long locationId);

    List<Estimate> findByClientIdAndLocationClinicIdOrderByIdDesc(String clientId, Long clinicId);
}
