package com.example.vetclinic.finance;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentRuleTest {
    @Test
    void calculatesPercentageAndRoundsToCents() {
        PaymentRule rule = new PercentageRule(new BigDecimal("12.50"));
        assertThat(rule.calculate(new BigDecimal("199.99"))).isEqualByComparingTo("25.00");
        assertThat(rule.calculate(new BigDecimal("10.04"))).isEqualByComparingTo("1.26");
    }

    @Test
    void fixedFeeUsesTheSameAmountForDifferentTreatments() {
        PaymentRule rule = new FixedFeeRule(new BigDecimal("32.25"));
        assertThat(rule.calculate(new BigDecimal("50.00"))).isEqualByComparingTo("32.25");
        assertThat(rule.calculate(new BigDecimal("300.00"))).isEqualByComparingTo("32.25");
    }

    @Test
    void rejectsInvalidRules() {
        assertThatThrownBy(() -> new PercentageRule(new BigDecimal("101")))
                .isInstanceOf(InvalidPaymentRuleException.class);
        assertThatThrownBy(() -> new FixedFeeRule(new BigDecimal("-0.01")))
                .isInstanceOf(InvalidPaymentRuleException.class);
    }
}
