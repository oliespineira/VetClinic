package com.example.vetclinic.finance;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class BillingRequests {
    private BillingRequests() {
    }

    public record Issue(@NotBlank String clientId, @NotNull UUID reference,
                        List<@NotNull @Positive Long> treatmentIds,
                        List<@NotNull @Valid ProductSale> products) {
        public Issue {
            treatmentIds = treatmentIds == null ? List.of() : treatmentIds;
            products = products == null ? List.of() : products;
        }
    }

    public record ProductSale(@NotNull @Positive Long productId, @Positive int quantity) {
    }

    public record RecordPayment(@NotNull UUID reference, @NotNull @Positive BigDecimal amount,
                                @NotNull PaymentMethod method) {
    }
}
