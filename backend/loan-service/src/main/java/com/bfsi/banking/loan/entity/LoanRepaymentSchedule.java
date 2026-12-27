package com.bfsi.banking.loan.entity;

import com.bfsi.banking.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "loan_repayment_schedules")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanRepaymentSchedule extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "loan_id", nullable = false)
    private Long loanId;

    @Column(nullable = false)
    private Integer installmentNumber;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal emiAmount;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal principalComponent;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal interestComponent;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal remainingBalance;

    @Column(nullable = false, length = 15)
    @Builder.Default
    private String status = "PENDING"; // PENDING, PAID, OVERDUE

    private LocalDate paidDate;
}
