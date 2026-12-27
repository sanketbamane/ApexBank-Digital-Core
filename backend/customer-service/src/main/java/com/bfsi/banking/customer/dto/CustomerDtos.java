package com.bfsi.banking.customer.dto;

import com.bfsi.banking.customer.entity.CustomerProfile;
import com.bfsi.banking.customer.entity.KycDocument;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class CustomerDtos {

    @Data
    public static class UpdateProfileRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;
        @NotBlank(message = "Phone is required")
        private String phone;
        private LocalDate dateOfBirth;
        private String panNumber;
        private String aadhaarLast4;
        private String address;
        private String employmentType;
        private BigDecimal annualIncome;
    }

    @Data
    public static class ApprovalDecisionRequest {
        @NotBlank(message = "Decision status is required")
        private String status; // VERIFIED/REJECTED for KYC, APPROVED/REJECTED for Onboarding
        private String remarks;
    }

    @Data
    @Builder
    public static class CustomerDetailResponse {
        private Long id;
        private Long userId;
        private String cifNumber;
        private String fullName;
        private String email;
        private String phone;
        private LocalDate dateOfBirth;
        private String panNumber;
        private String aadhaarLast4;
        private String address;
        private String employmentType;
        private BigDecimal annualIncome;
        private Integer creditScore;
        private CustomerProfile.KycStatus kycStatus;
        private CustomerProfile.OnboardingStatus onboardingStatus;
        private String reviewRemarks;
        private Instant createdAt;
        private List<KycDocument> kycDocuments;
    }

    @Data
    @Builder
    public static class CustomerStatsResponse {
        private long totalCustomers;
        private long kycVerifiedCount;
        private long kycPendingCount;
        private long onboardingPendingCount;
        private long onboardingApprovedCount;
    }
}
