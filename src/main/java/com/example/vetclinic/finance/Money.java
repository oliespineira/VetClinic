package com.example.vetclinic.finance;

import com.example.vetclinic.common.exception.BusinessRuleException;

import java.math.BigDecimal;

final class Money {
    static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal LIMIT = new BigDecimal("1000000000000");

    private Money() {
    }

    static BigDecimal amount(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.compareTo(LIMIT) >= 0
                || value.stripTrailingZeros().scale() > 2) {
            throw new BusinessRuleException("Enter a non-negative euro amount with at most two decimal places");
        }
        return value.setScale(2);
    }
}
