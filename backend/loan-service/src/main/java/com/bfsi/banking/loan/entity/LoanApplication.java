package com.bfsi.banking.loan.entity;

import com.bfsi.banking.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "loan_applications")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplication extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "loan_number", nullable = false, unique = true, length = 25)
    private String loanNumber;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanType loanType;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal requestedAmount;

    @Column(precision = 18, scale = 2)
    private BigDecimal approvedAmount;

    @Column(nullable = false)
    private Integer tenureMonths;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal interestRate;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal emiAmount;

    @Column(nullable = false)
    private Integer creditScore;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal annualIncome;

    @Column(nullable = false, precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal existingMonthlyDebt = BigDecimal.ZERO;

    @Column(precision = 18, scale = 2)
    private BigDecimal eligibilityMaxAmount;

    @Column(length = 20)
    private String eligibilityStatus; // ELIGIBLE, PARTIAL, INELIGIBLE

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private LoanStatus status = LoanStatus.UNDER_REVIEW;

    private String remarks;

    public enum LoanType {
        PERSONAL, HOME, BUSINESS
    }

    public enum LoanStatus {
        APPLIED, UNDER_REVIEW, APPROVED, REJECTED, DISBURSED, CLOSED
    }
}
