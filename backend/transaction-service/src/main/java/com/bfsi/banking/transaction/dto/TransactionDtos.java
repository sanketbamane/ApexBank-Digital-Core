package com.bfsi.banking.transaction.dto;

import com.bfsi.banking.transaction.entity.PaymentTransaction;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

public class TransactionDtos {

    @Data
    public static class InitiateTransactionRequest {
        private Long customerId;

        @NotBlank(message = "Source account number is required")
        private String sourceAccountNumber;

        @NotBlank(message = "Destination account number is required")
        private String destinationAccountNumber;

        @NotBlank(message = "Destination IFSC is required")
        @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$", message = "Invalid IFSC code format (e.g. APEX0001001)")
        private String destinationIfsc;

        @NotBlank(message = "Beneficiary name is required")
        private String beneficiaryName;

        @NotNull(message = "Payment rail is required (NEFT, RTGS, IMPS)")
        private PaymentTransaction.PaymentRail paymentRail;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Minimum transaction amount is 1.00")
        private BigDecimal amount;

        private String remarks;
    }

    @Data
    @Builder
    public static class TransactionStatsResponse {
        private long totalTransactions;
        private long settledCount;
        private long failedCount;
        private long processingCount;
        private BigDecimal totalSettledVolume;
        private Map<String, Long> volumeByRail;
    }
}
