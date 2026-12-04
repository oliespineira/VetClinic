package com.example.vetclinic.finance;

import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.franchise.Location;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"location_id", "request_reference"}))
public class Expense {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Location location;

    @Column(name = "request_reference", nullable = false)
    private UUID reference;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate expenseDate;

    protected Expense() {
    }

    Expense(Location location, UUID reference, String description, BigDecimal amount, LocalDate expenseDate) {
        this.amount = Money.amount(amount);
        if (this.amount.signum() == 0) {
            throw new BusinessRuleException("Expense must be greater than zero");
        }
        this.location = location;
        this.reference = reference;
        this.description = description;
        this.expenseDate = expenseDate;
    }

    public Long getId() { return id; }
    public Location getLocation() { return location; }
    public UUID getReference() { return reference; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getExpenseDate() { return expenseDate; }
}
