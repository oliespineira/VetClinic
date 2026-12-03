package com.example.vetclinic.inventory;

import com.example.vetclinic.common.exception.BusinessRuleException;
import com.example.vetclinic.franchise.Location;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;

import java.time.LocalDate;

/**
 * One delivery of a product at one location: same batch number, same expiry date.
 * Vaccinations record the batch used, and expired batches must never be used.
 */
@Entity
public class Batch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Product product;

    @ManyToOne(optional = false)
    private Location location;

    private String batchNumber;

    private LocalDate expiryDate;

    private int quantity;

    /**
     * Optimistic locking: Hibernate adds "AND version = ?" to every update.
     * If two vets take the last dose at the same time, the second update
     * finds no row and fails, so stock can never go below zero.
     */
    @Version
    private Long version;

    protected Batch() {
    }

    public Batch(Product product, Location location, String batchNumber, LocalDate expiryDate, int quantity) {
        if (product == null || location == null) {
            throw new BusinessRuleException("A batch needs a product and a location");
        }
        if (batchNumber == null || batchNumber.isBlank()) {
            throw new BusinessRuleException("Batch number is required");
        }
        if (expiryDate == null) {
            throw new BusinessRuleException("Expiry date is required");
        }
        if (quantity <= 0) {
            throw new BusinessRuleException("A new batch must contain at least one unit");
        }
        this.product = product;
        this.location = location;
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.quantity = quantity;
    }

    /** A batch can be used up to and including its expiry date. */
    public boolean isExpired(LocalDate today) {
        return today.isAfter(expiryDate);
    }

    /** Removes units from this batch. Never lets the quantity go below zero. */
    public void take(int amount) {
        if (amount <= 0) {
            throw new BusinessRuleException("Amount to take must be positive");
        }
        if (amount > quantity) {
            throw new InsufficientStockException(
                    "Batch " + batchNumber + " has only " + quantity + " unit(s) left");
        }
        quantity -= amount;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public Location getLocation() { return location; }
    public String getBatchNumber() { return batchNumber; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public int getQuantity() { return quantity; }
    public Long getVersion() { return version; }
}