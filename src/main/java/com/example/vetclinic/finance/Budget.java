package com.example.vetclinic.finance;

import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.franchise.Clinic;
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

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"client_id", "clinic_id"}))
public class Budget {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Clinic clinic;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal spendingLimit;

    protected Budget() {
    }

    Budget(Client client, Clinic clinic, BigDecimal spendingLimit) {
        this.client = client;
        this.clinic = clinic;
        changeLimit(spendingLimit);
    }

    void changeLimit(BigDecimal spendingLimit) {
        this.spendingLimit = Money.amount(spendingLimit);
    }

    public Long getId() { return id; }
    public BigDecimal getSpendingLimit() { return spendingLimit; }
}
