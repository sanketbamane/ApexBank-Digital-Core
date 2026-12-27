package com.bfsi.banking.loan;

import com.bfsi.banking.loan.dto.LoanDtos;
import com.bfsi.banking.loan.entity.LoanApplication;
import com.bfsi.banking.loan.repository.LoanApplicationRepository;
import com.bfsi.banking.loan.repository.LoanRepaymentRepository;
import com.bfsi.banking.loan.service.LoanService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock
    private LoanApplicationRepository loanRepository;
    @Mock
    private LoanRepaymentRepository repaymentRepository;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private LoanService loanService;

    @Test
    void calculateEmiShouldReturnAccurateMonthlyInstallment() {
        BigDecimal emi = loanService.calculateEmi(
                new BigDecimal("1000000"), new BigDecimal("12.00"), 12);
        // Standard EMI for 10,00,000 at 12% p.a. for 12 months is ~88,848.79
        assertThat(emi).isBetween(new BigDecimal("88840.00"), new BigDecimal("88855.00"));
    }

    @Test
    void evaluateEligibilityShouldRejectLowCreditScore() {
        LoanDtos.EligibilityRequest req = new LoanDtos.EligibilityRequest();
        req.setLoanType(LoanApplication.LoanType.PERSONAL);
        req.setRequestedAmount(new BigDecimal("500000"));
        req.setTenureMonths(36);
        req.setCreditScore(540);
        req.setAnnualIncome(new BigDecimal("1200000"));

        LoanDtos.EligibilityResponse res = loanService.evaluateEligibility(req);

        assertThat(res.isEligible()).isFalse();
        assertThat(res.getEligibilityStatus()).isEqualTo("INELIGIBLE");
        assertThat(res.getCreditRiskBand()).isEqualTo("HIGH_RISK");
    }
}
