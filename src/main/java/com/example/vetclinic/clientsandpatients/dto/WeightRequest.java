package com.example.vetclinic.clientsandpatients.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record WeightRequest(@NotNull @Positive BigDecimal weightKg) {
}