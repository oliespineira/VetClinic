package com.example.vetclinic.finance;

import com.example.vetclinic.common.exception.BusinessRuleException;

public class InvalidPaymentRuleException extends BusinessRuleException {
    public InvalidPaymentRuleException(String message) {
        super(message);
    }
}
