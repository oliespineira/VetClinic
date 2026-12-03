package com.example.vetclinic.inventory;

import com.example.vetclinic.common.exception.BusinessRuleException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.math.BigDecimal;

/**
 * Something the clinic keeps in stock: a vaccine, a medication or an
 * over-the-counter (OTC) product. The units themselves are in Batches.
 */
@Entity
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Enumerated(EnumType.STRING)
    private ProductType type;

    private BigDecimal unitPrice;

    /** Only a vet may give it out. */
    private boolean prescriptionRequired;

    /** For farm animals: days their milk or meat cannot be sold after this product. */
    private int withdrawalDays;

    /** Below this many usable units at a location, the stock counts as low. */
    private int minimumStock;

    protected Product() {
    }

    public Product(String name, ProductType type, BigDecimal unitPrice,
                   boolean prescriptionRequired, int withdrawalDays, int minimumStock) {
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("Product name is required");
        }
        if (type == null) {
            throw new BusinessRuleException("Product type is required");
        }
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new BusinessRuleException("Unit price cannot be negative");
        }
        if (withdrawalDays < 0 || minimumStock < 0) {
            throw new BusinessRuleException("Withdrawal days and minimum stock cannot be negative");
        }
        this.name = name;
        this.type = type;
        this.unitPrice = unitPrice;
        this.prescriptionRequired = prescriptionRequired;
        this.withdrawalDays = withdrawalDays;
        this.minimumStock = minimumStock;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public ProductType getType() { return type; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public boolean isPrescriptionRequired() { return prescriptionRequired; }
    public int getWithdrawalDays() { return withdrawalDays; }
    public int getMinimumStock() { return minimumStock; }
}