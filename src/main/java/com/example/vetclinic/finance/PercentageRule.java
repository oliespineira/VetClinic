package com.example.vetclinic.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PercentageRule implements PaymentRule {
    private static final BigDecimal MAX_PERCENT = new BigDecimal("100");
    private final BigDecimal percent;

    public PercentageRule(BigDecimal percent) {
        if (percent == null || percent.signum() < 0 || percent.compareTo(MAX_PERCENT) > 0
                || percent.stripTrailingZeros().scale() > 2) {
            throw new InvalidPaymentRuleException("The commission percentage must be between 0 and 100 with at most two decimal places");
        }
        this.percent = percent;
    }

    @Override
    public BigDecimal calculate(BigDecimal treatmentCost) {
        return treatmentCost.multiply(percent).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }
}
