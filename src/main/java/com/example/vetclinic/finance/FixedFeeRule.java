package com.example.vetclinic.finance;

import com.example.vetclinic.common.exception.BusinessRuleException;

import java.math.BigDecimal;

public class FixedFeeRule implements PaymentRule {
    private final BigDecimal fee;

    public FixedFeeRule(BigDecimal fee) {
        try {
            this.fee = Money.amount(fee);
        } catch (BusinessRuleException ex) {
            throw new InvalidPaymentRuleException(ex.getMessage());
        }
    }

    @Override
    public BigDecimal calculate(BigDecimal treatmentCost) {
        return fee;
    }
}
