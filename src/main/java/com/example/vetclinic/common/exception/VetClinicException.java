package com.example.vetclinic.common.exception;

import org.springframework.http.HttpStatus;

public abstract class VetClinicException extends RuntimeException {

    protected VetClinicException(String message) {
        super(message);
    }

    public abstract HttpStatus getStatus();
}
