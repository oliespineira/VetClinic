package com.example.vetclinic.finance;

import com.example.vetclinic.clientsandpatients.Client;
import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.common.exception.ConflictException;
import com.example.vetclinic.franchise.Location;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"client_id", "request_reference"}))
public class Invoice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Location location;

    @Column(name = "request_reference", nullable = false)
    private UUID reference;

    @Column(nullable = false)
    private LocalDate issueDate;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    @OrderBy("id ASC")
    private List<InvoiceLine> lines = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    @OrderBy("id ASC")
    private List<Payment> payments = new ArrayList<>();

    protected Invoice() {
    }

    Invoice(Client client, Location location, UUID reference, LocalDate issueDate) {
        this.client = client;
        this.location = location;
        this.reference = reference;
        this.issueDate = issueDate;
    }

    void addLine(InvoiceLine line) {
        lines.add(line);
    }

    void recordPayment(UUID reference, BigDecimal amount, PaymentMethod method, LocalDate date) {
        for (Payment payment : payments) {
            if (payment.getReference().equals(reference)) {
                throw new ConflictException("This payment reference is already on the invoice");
            }
        }
        amount = Money.amount(amount);
        if (amount.signum() == 0) {
            throw new BusinessRuleException("Payment must be greater than zero");
        }
        if (amount.compareTo(getOutstanding()) > 0) {
            throw new BusinessRuleException("Payment exceeds the outstanding balance");
        }
        payments.add(new Payment(this, reference, amount, method, date));
    }

    public BigDecimal getTotal() {
        BigDecimal total = Money.ZERO;
        for (InvoiceLine line : lines) {
            total = total.add(line.getTotal());
        }
        return total;
    }

    public BigDecimal getPaid() {
        BigDecimal paid = Money.ZERO;
        for (Payment payment : payments) {
            paid = paid.add(payment.getAmount());
        }
        return paid;
    }

    public BigDecimal getOutstanding() {
        return getTotal().subtract(getPaid());
    }

    public InvoiceStatus getStatus() {
        if (getOutstanding().signum() == 0) {
            return InvoiceStatus.PAID;
        }
        return payments.isEmpty() ? InvoiceStatus.UNPAID : InvoiceStatus.PARTIALLY_PAID;
    }

    public Long getId() { return id; }
    public Client getClient() { return client; }
    public Location getLocation() { return location; }
    public UUID getReference() { return reference; }
    public LocalDate getIssueDate() { return issueDate; }
    public List<InvoiceLine> getLines() { return List.copyOf(lines); }
    public List<Payment> getPayments() { return List.copyOf(payments); }
}
