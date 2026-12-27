package com.bfsi.banking.account.dto;

import com.bfsi.banking.account.entity.BankAccount;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

public class AccountDtos {

    @Data
    public static class CreateAccountRequest {
        private Long customerId;

        @NotNull(message = "Account type is required")
        private BankAccount.AccountType accountType;

        @NotNull(message = "Initial deposit is required")
        @DecimalMin(value = "0.00", message = "Initial deposit cannot be negative")
        private BigDecimal initialDeposit;
    }

    @Data
    public static class FundTransferRequest {
        @NotBlank(message = "Source account is required")
        private String sourceAccountNumber;

        @NotBlank(message = "Destination account is required")
        private String destinationAccountNumber;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Minimum transfer amount is 1.00")
        private BigDecimal amount;

        private String remarks;
    }

    @Data
    @Builder
    public static class TransferReceiptResponse {
        private String transactionRef;
        private String sourceAccountNumber;
        private String destinationAccountNumber;
        private BigDecimal amount;
        private BigDecimal sourceBalanceAfter;
        private String status;
        private String remarks;
    }
}
