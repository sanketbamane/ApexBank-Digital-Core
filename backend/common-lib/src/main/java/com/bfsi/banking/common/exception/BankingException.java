package com.bfsi.banking.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base runtime exception for BFSI domain errors.
 */
@Getter
public class BankingException extends RuntimeException {
    private final String errorCode;
    private final HttpStatus status;

    public BankingException(String errorCode, String message, HttpStatus status) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }
}
