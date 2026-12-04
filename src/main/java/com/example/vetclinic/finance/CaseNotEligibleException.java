package com.example.vetclinic.finance;

import com.example.vetclinic.common.exception.BusinessRuleException;

public class CaseNotEligibleException extends BusinessRuleException {
    public CaseNotEligibleException(String message) {
        super(message);
    }
}
