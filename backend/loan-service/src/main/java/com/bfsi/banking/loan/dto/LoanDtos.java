package com.bfsi.banking.loan.dto;

import com.bfsi.banking.loan.entity.LoanApplication;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

public class LoanDtos {

    @Data
    public static class LoanApplyRequest {
        private Long customerId;

        @NotNull(message = "Loan type is required")
        private LoanApplication.LoanType loanType;

        @NotNull(message = "Requested amount is required")
        @DecimalMin(value = "10000.00", message = "Minimum loan amount is 10,000")
        private BigDecimal requestedAmount;

        @NotNull(message = "Tenure is required")
        @Min(value = 6, message = "Minimum tenure is 6 months")
        @Max(value = 360, message = "Maximum tenure is 360 months")
        private Integer tenureMonths;

        @NotNull(message = "Credit score is required")
        @Min(value = 300)
        @Max(value = 900)
        private Integer creditScore;

        @NotNull(message = "Annual income is required")
        @DecimalMin(value = "100000.00", message = "Minimum annual income is 100,000")
        private BigDecimal annualIncome;

        @DecimalMin(value = "0.00")
        private BigDecimal existingMonthlyDebt = BigDecimal.ZERO;
    }

    @Data
    public static class EligibilityRequest {
        @NotNull
        private LoanApplication.LoanType loanType;
        @NotNull
        @DecimalMin("10000.00")
        private BigDecimal requestedAmount;
        @NotNull
        @Min(6) @Max(360)
        private Integer tenureMonths;
        @NotNull
        @Min(300) @Max(900)
        private Integer creditScore;
        @NotNull
        @DecimalMin("100000.00")
        private BigDecimal annualIncome;
        private BigDecimal existingMonthlyDebt = BigDecimal.ZERO;
    }

    @Data
    @Builder
    public static class EligibilityResponse {
        private boolean eligible;
        private String eligibilityStatus;
        private BigDecimal maxEligibleAmount;
        private BigDecimal recommendedInterestRate;
        private BigDecimal estimatedEmi;
        private BigDecimal totalPayable;
        private BigDecimal totalInterest;
        private String creditRiskBand;
        private String remarks;
    }

    @Data
    public static class LoanDecisionRequest {
        @NotBlank(message = "Status is required (APPROVED or REJECTED)")
        private String status;
        private BigDecimal approvedAmount;
        private String remarks;
    }

    @Data
    @Builder
    public static class LoanStatsResponse {
        private long totalApplications;
        private long underReviewCount;
        private long approvedCount;
        private long rejectedCount;
        private long closedCount;
        private BigDecimal totalApprovedPortfolio;
    }
}
