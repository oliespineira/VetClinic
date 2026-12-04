package com.example.vetclinic.finance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByLocationClinicIdAndExpenseDateBetween(Long clinicId, LocalDate start, LocalDate end);
}
