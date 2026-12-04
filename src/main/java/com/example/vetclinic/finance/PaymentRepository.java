package com.example.vetclinic.finance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByInvoiceLocationClinicIdAndPaymentDateBetween(Long clinicId, LocalDate start, LocalDate end);
}
