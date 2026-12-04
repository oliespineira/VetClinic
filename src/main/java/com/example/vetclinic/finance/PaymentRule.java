package com.example.vetclinic.finance;

import java.math.BigDecimal;

public interface PaymentRule {
    BigDecimal calculate(BigDecimal treatmentCost);
}
