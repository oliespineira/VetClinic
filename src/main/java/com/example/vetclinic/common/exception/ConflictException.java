package com.example.vetclinic.common.exception;

import org.springframework.http.HttpStatus;

/** The request clashes with the current state, for example a locked record or a double booking (HTTP 409). */
public class ConflictException extends VetClinicException {

    public ConflictException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
