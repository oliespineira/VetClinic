package com.example.vetclinic.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

/** A delivery: which product, where, its batch number, expiry date and how many units. */
public record BatchRequest(
        @NotNull Long productId,
        @NotNull Long locationId,
        @NotBlank String batchNumber,
        @NotNull LocalDate expiryDate,
        @Positive int quantity) {
}