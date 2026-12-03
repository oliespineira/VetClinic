package com.example.vetclinic.inventory.dto;

import com.example.vetclinic.inventory.Batch;

import java.time.LocalDate;

public record BatchResponse(Long id, Long productId, String productName, Long locationId,
                            String batchNumber, LocalDate expiryDate, int quantity) {

    public static BatchResponse from(Batch b) {
        return new BatchResponse(b.getId(), b.getProduct().getId(), b.getProduct().getName(),
                b.getLocation().getId(), b.getBatchNumber(), b.getExpiryDate(), b.getQuantity());
    }
}