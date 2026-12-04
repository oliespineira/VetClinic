package com.example.vetclinic.finance;

import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.franchise.Location;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class Estimate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Location location;

    @Column(nullable = false)
    private LocalDate issueDate;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(precision = 14, scale = 2)
    private BigDecimal budgetAtIssue;

    protected Estimate() {
    }

    Estimate(Client client, Location location, LocalDate issueDate, String description,
             BigDecimal amount, BigDecimal budgetAtIssue) {
        this.client = client;
        this.location = location;
        this.issueDate = issueDate;
        this.description = description;
        this.amount = Money.amount(amount);
        this.budgetAtIssue = budgetAtIssue;
    }

    public boolean isOverBudget() {
        return budgetAtIssue != null && amount.compareTo(budgetAtIssue) > 0;
    }

    public Long getId() { return id; }
    public Client getClient() { return client; }
    public Location getLocation() { return location; }
    public LocalDate getIssueDate() { return issueDate; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBudgetAtIssue() { return budgetAtIssue; }
}
