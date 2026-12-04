package com.example.vetclinic.medical.treatment;

/**
 * What the treatment slice needs from inventory. Defined here, on the side that
 * uses it, so treatments do not depend on how inventory is built (dependency
 * inversion). Implemented by InventoryService in the inventory package.
 */
public interface StockService {

    /** Takes {@code quantity} units of a product from a location's stock. */
    void consume(Long productId, Long locationId, int quantity);

    /** Whether the product can only be given out by a vet. */
    boolean requiresPrescription(Long productId);
}
