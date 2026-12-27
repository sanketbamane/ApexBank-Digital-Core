package com.bfsi.banking.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Kafka event emitted when a loan application changes status.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanStatusEvent {
    private String loanNumber;
    private Long customerId;
    private String loanType;
    private BigDecimal principalAmount;
    private String status;
    private Instant updatedAt;
}
