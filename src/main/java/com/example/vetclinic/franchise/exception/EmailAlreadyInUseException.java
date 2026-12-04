package com.example.vetclinic.franchise.exception;

import com.example.vetclinic.common.exception.ConflictException;

/** The email is the login username, so two employees cannot share it (409). */
public class EmailAlreadyInUseException extends ConflictException {

    public EmailAlreadyInUseException(String email) {
        super("An employee with the email " + email + " already exists");
    }
}
