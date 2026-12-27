package com.bfsi.banking.common.exception;

import org.springframework.http.HttpStatus;

public class BusinessRuleException extends BankingException {
    public BusinessRuleException(String errorCode, String message) {
        super(errorCode, message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
