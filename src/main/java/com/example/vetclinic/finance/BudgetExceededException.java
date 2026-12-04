package com.example.vetclinic.finance;

import com.example.vetclinic.common.exception.BusinessRuleException;

import java.math.BigDecimal;

public class BudgetExceededException extends BusinessRuleException {
    BudgetExceededException(BigDecimal total, BigDecimal limit) {
        super("Invoice total of €" + total + " exceeds the approved budget of €" + limit);
    }
}
