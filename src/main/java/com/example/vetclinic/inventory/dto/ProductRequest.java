package com.example.vetclinic.inventory.dto;

import com.example.vetclinic.inventory.ProductType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank String name,
        @NotNull ProductType type,
        @NotNull @PositiveOrZero BigDecimal unitPrice,
        boolean prescriptionRequired,
        @PositiveOrZero int withdrawalDays,
        @PositiveOrZero int minimumStock) {
}