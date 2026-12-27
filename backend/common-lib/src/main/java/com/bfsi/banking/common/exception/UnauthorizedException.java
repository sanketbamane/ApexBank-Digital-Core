package com.bfsi.banking.common.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends BankingException {
    public UnauthorizedException(String message) {
        super("UNAUTHORIZED", message, HttpStatus.UNAUTHORIZED);
    }
}
