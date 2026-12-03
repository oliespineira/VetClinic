package com.example.vetclinic.clientsandpatients.dto;

import com.example.vetclinic.clientsandpatients.Client;

import java.time.LocalDate;

public record ClientResponse(String id, String name, String email, String phone,
                             LocalDate registrationDate, int numberOfAnimals) {

    public static ClientResponse from(Client c) {
        return new ClientResponse(c.getId(), c.getName(), c.getEmail(), c.getPhone(),
                c.getRegistrationDate(), c.getAnimals().size());
    }
}