package com.example.vetclinic.inventory;

import com.example.vetclinic.common.exception.ConflictException;

/** Someone else changed the same batch at the same moment. Returns 409; the user can retry. */
public class StockConflictException extends ConflictException {

    public StockConflictException(String message) {
        super(message);
    }
}