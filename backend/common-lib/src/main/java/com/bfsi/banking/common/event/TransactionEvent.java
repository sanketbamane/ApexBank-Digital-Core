package com.bfsi.banking.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Kafka event emitted during NEFT/RTGS/IMPS/Internal transaction lifecycle.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionEvent {
    private String transactionRef;
    private Long customerId;
    private String sourceAccountNumber;
    private String destinationAccountNumber;
    private String destinationIfsc;
    private String paymentRail; // NEFT, RTGS, IMPS, INTERNAL
    private BigDecimal amount;
    private String currency;
    private String status; // INITIATED, PROCESSING, SETTLED, FAILED, FLAGGED
    private String failureReason;
    private int retryCount;
    private Instant eventTimestamp;
}
