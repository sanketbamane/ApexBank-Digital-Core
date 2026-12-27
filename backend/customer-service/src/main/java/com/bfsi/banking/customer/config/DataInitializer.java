package com.bfsi.banking.customer.config;

import com.bfsi.banking.common.security.Role;
import com.bfsi.banking.customer.entity.CustomerProfile;
import com.bfsi.banking.customer.entity.UserAccount;
import com.bfsi.banking.customer.repository.CustomerProfileRepository;
import com.bfsi.banking.customer.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Seeds realistic BFSI demo users & customers on startup if empty.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserAccountRepository userRepo;
    private final CustomerProfileRepository customerRepo;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepo.count() > 0) {
            return;
        }

        userRepo.save(UserAccount.builder()
                .email("admin@apexbank.com")
                .passwordHash(passwordEncoder.encode("Admin@123"))
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build());

        userRepo.save(UserAccount.builder()
                .email("officer@apexbank.com")
                .passwordHash(passwordEncoder.encode("Officer@123"))
                .role(Role.ROLE_LOAN_OFFICER)
                .active(true)
                .build());

        UserAccount cust1 = userRepo.save(UserAccount.builder()
                .email("rahul.sharma@example.com")
                .passwordHash(passwordEncoder.encode("Customer@123"))
                .role(Role.ROLE_CUSTOMER)
                .active(true)
                .build());

        customerRepo.save(CustomerProfile.builder()
                .userId(cust1.getId())
                .cifNumber("CIF10045891")
                .fullName("Rahul Sharma")
                .email(cust1.getEmail())
                .phone("+91-9876543210")
                .dateOfBirth(LocalDate.of(1992, 5, 14))
                .panNumber("ABCPS1234K")
                .aadhaarLast4("4821")
                .address("14 MG Road, Bengaluru, Karnataka 560001")
                .employmentType("SALARIED")
                .annualIncome(new BigDecimal("1800000"))
                .creditScore(780)
                .kycStatus(CustomerProfile.KycStatus.VERIFIED)
                .onboardingStatus(CustomerProfile.OnboardingStatus.APPROVED)
                .reviewRemarks("KYC verified via PAN & Aadhaar")
                .build());

        UserAccount cust2 = userRepo.save(UserAccount.builder()
                .email("priya.nair@example.com")
                .passwordHash(passwordEncoder.encode("Customer@123"))
                .role(Role.ROLE_CUSTOMER)
                .active(true)
                .build());

        customerRepo.save(CustomerProfile.builder()
                .userId(cust2.getId())
                .cifNumber("CIF10045892")
                .fullName("Priya Nair")
                .email(cust2.getEmail())
                .phone("+91-9820112233")
                .dateOfBirth(LocalDate.of(1995, 11, 22))
                .panNumber("DEFNP5678M")
                .aadhaarLast4("9910")
                .address("22 Marine Drive, Mumbai, Maharashtra 400020")
                .employmentType("SELF_EMPLOYED")
                .annualIncome(new BigDecimal("2400000"))
                .creditScore(745)
                .kycStatus(CustomerProfile.KycStatus.SUBMITTED)
                .onboardingStatus(CustomerProfile.OnboardingStatus.PENDING_APPROVAL)
                .build());

        log.info("Seeded default BFSI users and customer profiles");
    }
}
