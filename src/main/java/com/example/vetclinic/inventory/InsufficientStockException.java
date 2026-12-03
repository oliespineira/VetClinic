package com.example.vetclinic.inventory;

import com.example.vetclinic.common.exception.BusinessRuleException;

/** Not enough usable (unexpired) units of a product at a location. Returns 400. */
public class InsufficientStockException extends BusinessRuleException {

    public InsufficientStockException(String message) {
        super(message);
    }
}