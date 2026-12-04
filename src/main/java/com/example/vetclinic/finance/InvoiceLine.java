package com.example.vetclinic.finance;

import com.example.vetclinic.inventory.Product;
import com.example.vetclinic.medical.treatment.Treatment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;

@Entity
public class InvoiceLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(unique = true)
    private Treatment treatment;

    @ManyToOne(fetch = FetchType.LAZY)
    private Product product;

    @Column(nullable = false, length = 512)
    private String description;

    private int quantity;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;

    protected InvoiceLine() {
    }

    InvoiceLine(Invoice invoice, Treatment treatment) {
        this(invoice, treatment, null, treatment.getDescription(), 1, treatment.getCost());
    }

    InvoiceLine(Invoice invoice, Product product, int quantity) {
        this(invoice, null, product, product.getName(), quantity, product.getUnitPrice());
    }

    private InvoiceLine(Invoice invoice, Treatment treatment, Product product,
                        String description, int quantity, BigDecimal unitPrice) {
        this.invoice = invoice;
        this.treatment = treatment;
        this.product = product;
        this.description = description;
        this.quantity = quantity;
        this.unitPrice = Money.amount(unitPrice);
    }

    public BigDecimal getTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getTreatmentId() { return treatment == null ? null : treatment.getId(); }
    public Long getProductId() { return product == null ? null : product.getId(); }
    public String getDescription() { return description; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
}
