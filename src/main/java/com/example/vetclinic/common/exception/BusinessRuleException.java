package com.example.vetclinic.common.exception;

import org.springframework.http.HttpStatus;

/** A business rule was broken, for example a surgery completed without consent (HTTP 400). */
public class BusinessRuleException extends VetClinicException {

    public BusinessRuleException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
