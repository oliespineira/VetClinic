package com.example.vetclinic.finance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"invoice_id", "request_reference"}))
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Invoice invoice;

    @Column(name = "request_reference", nullable = false)
    private UUID reference;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod method;

    @Column(nullable = false)
    private LocalDate paymentDate;

    protected Payment() {
    }

    Payment(Invoice invoice, UUID reference, BigDecimal amount, PaymentMethod method, LocalDate paymentDate) {
        this.invoice = invoice;
        this.reference = reference;
        this.amount = amount;
        this.method = method;
        this.paymentDate = paymentDate;
    }

    public Long getId() { return id; }
    public UUID getReference() { return reference; }
    public BigDecimal getAmount() { return amount; }
    public PaymentMethod getMethod() { return method; }
    public LocalDate getPaymentDate() { return paymentDate; }
}
