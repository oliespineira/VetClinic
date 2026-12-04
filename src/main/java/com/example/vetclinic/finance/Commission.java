package com.example.vetclinic.finance;

import com.example.vetclinic.franchise.Location;
import com.example.vetclinic.medical.treatment.Treatment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class Commission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(unique = true, nullable = false)
    private Treatment treatment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Location location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CommissionRuleType ruleType;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal ruleValue;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal treatmentCost;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate paymentDate;

    protected Commission() {
    }

    Commission(Treatment treatment, Location location, CommissionRuleType ruleType, BigDecimal ruleValue,
               LocalDate paymentDate) {
        PaymentRule rule = ruleType.createRule(ruleValue);
        this.treatment = treatment;
        this.location = location;
        this.ruleType = ruleType;
        this.ruleValue = ruleValue.setScale(2);
        this.treatmentCost = Money.amount(treatment.getCost());
        this.amount = rule.calculate(treatmentCost);
        this.paymentDate = paymentDate;
    }

    public Long getId() { return id; }
    public Treatment getTreatment() { return treatment; }
    public Location getLocation() { return location; }
    public CommissionRuleType getRuleType() { return ruleType; }
    public BigDecimal getRuleValue() { return ruleValue; }
    public BigDecimal getTreatmentCost() { return treatmentCost; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
}
