package com.example.vetclinic.finance;

import java.math.BigDecimal;

public enum CommissionRuleType {
    PERCENTAGE,
    FIXED_FEE;

    PaymentRule createRule(BigDecimal value) {
        return switch (this) {
            case PERCENTAGE -> new PercentageRule(value);
            case FIXED_FEE -> new FixedFeeRule(value);
        };
    }
}
