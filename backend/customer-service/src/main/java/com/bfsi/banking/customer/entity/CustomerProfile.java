package com.bfsi.banking.customer.entity;

import com.bfsi.banking.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "customer_profiles")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerProfile extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "cif_number", nullable = false, unique = true, length = 20)
    private String cifNumber;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, length = 20)
    private String phone;

    private LocalDate dateOfBirth;

    @Column(length = 12)
    private String panNumber;

    @Column(length = 4)
    private String aadhaarLast4;

    @Column(length = 300)
    private String address;

    @Column(length = 50)
    private String employmentType;

    @Column(precision = 15, scale = 2)
    private BigDecimal annualIncome;

    @Builder.Default
    private Integer creditScore = 700;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private KycStatus kycStatus = KycStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private OnboardingStatus onboardingStatus = OnboardingStatus.PENDING_APPROVAL;

    private String reviewRemarks;

    public enum KycStatus {
        PENDING, SUBMITTED, VERIFIED, REJECTED
    }

    public enum OnboardingStatus {
        PENDING_APPROVAL, APPROVED, REJECTED
    }
}
