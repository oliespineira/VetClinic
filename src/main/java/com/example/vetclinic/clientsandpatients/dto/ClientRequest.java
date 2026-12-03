package com.example.vetclinic.clientsandpatients.dto;

import jakarta.validation.constraints.Email;

/** Body for registering a client or changing contact details (name is ignored on update). */
public record ClientRequest(
        String name,
        @Email String email,
        String phone) {
}