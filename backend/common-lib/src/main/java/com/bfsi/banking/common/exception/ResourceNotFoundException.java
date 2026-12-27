package com.bfsi.banking.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BankingException {
    public ResourceNotFoundException(String resource, Object id) {
        super("RESOURCE_NOT_FOUND", String.format("%s not found with identifier: %s", resource, id), HttpStatus.NOT_FOUND);
    }
}
