package com.bfsi.banking.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Kafka event emitted by Fraud Detection Service when risk score exceeds threshold.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudAlertEvent {
    private String alertId;
    private String transactionRef;
    private Long customerId;
    private String sourceAccountNumber;
    private BigDecimal amount;
    private String paymentRail;
    private int riskScore;
    private String riskLevel; // LOW, MEDIUM, HIGH, CRITICAL
    private String triggeredRules;
    private Instant detectedAt;
}
