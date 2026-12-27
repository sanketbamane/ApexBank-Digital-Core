package com.bfsi.banking.transaction.entity;

import com.bfsi.banking.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "payment_transactions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentTransaction extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_ref", nullable = false, unique = true, length = 40)
    private String transactionRef;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "source_account_number", nullable = false, length = 20)
    private String sourceAccountNumber;

    @Column(name = "destination_account_number", nullable = false, length = 25)
    private String destinationAccountNumber;

    @Column(name = "destination_ifsc", nullable = false, length = 15)
    private String destinationIfsc;

    @Column(name = "beneficiary_name", length = 120)
    private String beneficiaryName;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_rail", nullable = false, length = 15)
    private PaymentRail paymentRail;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.INITIATED;

    @Column(length = 250)
    private String remarks;

    @Column(length = 300)
    private String failureReason;

    @Builder.Default
    private int retryCount = 0;

    public enum PaymentRail {
        NEFT, RTGS, IMPS
    }

    public enum TransactionStatus {
        INITIATED, PROCESSING, SETTLED, FAILED, FLAGGED
    }
}
