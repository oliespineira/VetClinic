package com.example.vetclinic.clientsandpatients.dto;

import com.example.vetclinic.clientsandpatients.AnimalKind;
import com.example.vetclinic.clientsandpatients.Species;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;

/**
 * Body for registering an animal. Which optional fields are needed depends on the kind:
 * breed for dogs and cats, speciesName for exotics, livestockType and earTagNumber for farm animals.
 */
public record AnimalRequest(
        @NotNull AnimalKind kind,
        @NotBlank String name,
        @PastOrPresent LocalDate dateOfBirth,
        String breed,
        String speciesName,
        Species livestockType,
        String earTagNumber,
        String microchipNumber) {
}