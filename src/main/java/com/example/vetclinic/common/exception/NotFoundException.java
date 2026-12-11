package com.example.vetclinic.common.exception;

import org.springframework.http.HttpStatus;

/** The requested record does not exist (HTTP 404). */
public class NotFoundException extends VetClinicException {

    public NotFoundException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
