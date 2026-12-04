package com.example.vetclinic.finance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    Optional<Budget> findByClientIdAndClinicId(String clientId, Long clinicId);
}
