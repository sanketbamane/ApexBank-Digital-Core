package com.bfsi.banking.loan.config;

import com.bfsi.banking.loan.entity.LoanApplication;
import com.bfsi.banking.loan.repository.LoanApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final LoanApplicationRepository loanRepository;

    @Override
    public void run(String... args) {
        if (loanRepository.count() > 0) {
            return;
        }

        loanRepository.save(LoanApplication.builder()
                .loanNumber("LN-HO-845120")
                .customerId(1L)
                .loanType(LoanApplication.LoanType.HOME)
                .requestedAmount(new BigDecimal("4500000.00"))
                .approvedAmount(new BigDecimal("4500000.00"))
                .tenureMonths(240)
                .interestRate(new BigDecimal("7.75"))
                .emiAmount(new BigDecimal("36942.10"))
                .creditScore(780)
                .annualIncome(new BigDecimal("1800000.00"))
                .existingMonthlyDebt(BigDecimal.ZERO)
                .eligibilityMaxAmount(new BigDecimal("9800000.00"))
                .eligibilityStatus("ELIGIBLE")
                .status(LoanApplication.LoanStatus.APPROVED)
                .remarks("Prime credit profile approved")
                .build());

        loanRepository.save(LoanApplication.builder()
                .loanNumber("LN-BU-912340")
                .customerId(2L)
                .loanType(LoanApplication.LoanType.BUSINESS)
                .requestedAmount(new BigDecimal("1500000.00"))
                .tenureMonths(60)
                .interestRate(new BigDecimal("11.25"))
                .emiAmount(new BigDecimal("32801.05"))
                .creditScore(745)
                .annualIncome(new BigDecimal("2400000.00"))
                .existingMonthlyDebt(new BigDecimal("15000.00"))
                .eligibilityMaxAmount(new BigDecimal("3800000.00"))
                .eligibilityStatus("ELIGIBLE")
                .status(LoanApplication.LoanStatus.UNDER_REVIEW)
                .remarks("Pending Loan Officer final verification")
                .build());

        log.info("Seeded default BFSI loan applications");
    }
}
