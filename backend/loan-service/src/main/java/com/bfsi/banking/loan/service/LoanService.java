package com.bfsi.banking.loan.service;

import com.bfsi.banking.common.dto.PageResponse;
import com.bfsi.banking.common.event.KafkaTopics;
import com.bfsi.banking.common.event.LoanStatusEvent;
import com.bfsi.banking.common.exception.BusinessRuleException;
import com.bfsi.banking.common.exception.ResourceNotFoundException;
import com.bfsi.banking.common.exception.UnauthorizedException;
import com.bfsi.banking.common.security.SecurityUtils;
import com.bfsi.banking.loan.dto.LoanDtos;
import com.bfsi.banking.loan.entity.LoanApplication;
import com.bfsi.banking.loan.entity.LoanRepaymentSchedule;
import com.bfsi.banking.loan.repository.LoanApplicationRepository;
import com.bfsi.banking.loan.repository.LoanRepaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanApplicationRepository loanRepository;
    private final LoanRepaymentRepository repaymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public LoanDtos.EligibilityResponse evaluateEligibility(LoanDtos.EligibilityRequest req) {
        BigDecimal rate = determineInterestRate(req.getLoanType(), req.getCreditScore());
        BigDecimal monthlyIncome = req.getAnnualIncome().divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        BigDecimal existingDebt = req.getExistingMonthlyDebt() != null ? req.getExistingMonthlyDebt() : BigDecimal.ZERO;

        // BFSI FOIR (Fixed Obligation to Income Ratio) cap at 55%
        BigDecimal maxAffordableEmi = monthlyIncome.multiply(new BigDecimal("0.55")).subtract(existingDebt);
        if (maxAffordableEmi.compareTo(BigDecimal.ZERO) < 0) {
            maxAffordableEmi = BigDecimal.ZERO;
        }

        BigDecimal emi = calculateEmi(req.getRequestedAmount(), rate, req.getTenureMonths());
        BigDecimal maxEligiblePrincipal = calculateMaxPrincipalFromEmi(maxAffordableEmi, rate, req.getTenureMonths());

        String riskBand;
        String status;
        String remarks;
        boolean eligible;

        if (req.getCreditScore() < 600 || maxAffordableEmi.compareTo(BigDecimal.valueOf(1000)) < 0) {
            riskBand = "HIGH_RISK";
            status = "INELIGIBLE";
            eligible = false;
            remarks = "Credit score below 600 or Debt-to-Income ratio exceeds 55% threshold.";
        } else if (req.getRequestedAmount().compareTo(maxEligiblePrincipal) <= 0) {
            riskBand = req.getCreditScore() >= 750 ? "PRIME" : "STANDARD";
            status = "ELIGIBLE";
            eligible = true;
            remarks = "Meets credit score and income eligibility criteria.";
        } else {
            riskBand = "STANDARD";
            status = "PARTIAL";
            eligible = true;
            remarks = "Requested amount exceeds FOIR cap; eligible up to " + maxEligiblePrincipal;
        }

        BigDecimal totalPayable = emi.multiply(BigDecimal.valueOf(req.getTenureMonths())).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalInterest = totalPayable.subtract(req.getRequestedAmount()).max(BigDecimal.ZERO);

        return LoanDtos.EligibilityResponse.builder()
                .eligible(eligible)
                .eligibilityStatus(status)
                .maxEligibleAmount(maxEligiblePrincipal)
                .recommendedInterestRate(rate)
                .estimatedEmi(emi)
                .totalPayable(totalPayable)
                .totalInterest(totalInterest)
                .creditRiskBand(riskBand)
                .remarks(remarks)
                .build();
    }

    @Transactional
    public LoanApplication applyForLoan(LoanDtos.LoanApplyRequest req) {
        Long customerId = SecurityUtils.isAdminOrOfficer() && req.getCustomerId() != null
                ? req.getCustomerId()
                : SecurityUtils.currentCustomerId();
        if (customerId == null) {
            throw new BusinessRuleException("CUSTOMER_REQUIRED", "Customer ID is required");
        }

        LoanDtos.EligibilityRequest eligReq = new LoanDtos.EligibilityRequest();
        eligReq.setLoanType(req.getLoanType());
        eligReq.setRequestedAmount(req.getRequestedAmount());
        eligReq.setTenureMonths(req.getTenureMonths());
        eligReq.setCreditScore(req.getCreditScore());
        eligReq.setAnnualIncome(req.getAnnualIncome());
        eligReq.setExistingMonthlyDebt(req.getExistingMonthlyDebt());

        LoanDtos.EligibilityResponse elig = evaluateEligibility(eligReq);

        String loanNum = "LN-" + req.getLoanType().name().substring(0, 2) + "-"
                + ThreadLocalRandom.current().nextInt(100000, 999999);

        LoanApplication loan = loanRepository.save(LoanApplication.builder()
                .loanNumber(loanNum)
                .customerId(customerId)
                .loanType(req.getLoanType())
                .requestedAmount(req.getRequestedAmount())
                .tenureMonths(req.getTenureMonths())
                .interestRate(elig.getRecommendedInterestRate())
                .emiAmount(elig.getEstimatedEmi())
                .creditScore(req.getCreditScore())
                .annualIncome(req.getAnnualIncome())
                .existingMonthlyDebt(req.getExistingMonthlyDebt() != null ? req.getExistingMonthlyDebt() : BigDecimal.ZERO)
                .eligibilityMaxAmount(elig.getMaxEligibleAmount())
                .eligibilityStatus(elig.getEligibilityStatus())
                .status(LoanApplication.LoanStatus.UNDER_REVIEW)
                .remarks(elig.getRemarks())
                .build());

        publishLoanEvent(loan);
        log.info("Loan application {} submitted by customer {}", loanNum, customerId);
        return loan;
    }

    public PageResponse<LoanApplication> listLoans(Long customerId, String loanType, String status,
                                                   int page, int size, String sortBy, String sortDir) {
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Long filterCustomer = SecurityUtils.isAdminOrOfficer() ? customerId : SecurityUtils.currentCustomerId();
        LoanApplication.LoanType typeFilter = (loanType == null || loanType.isBlank() || "ALL".equalsIgnoreCase(loanType))
                ? null : LoanApplication.LoanType.valueOf(loanType.toUpperCase());
        LoanApplication.LoanStatus statusFilter = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status))
                ? null : LoanApplication.LoanStatus.valueOf(status.toUpperCase());

        Page<LoanApplication> result = loanRepository.searchLoans(
                filterCustomer, typeFilter, statusFilter, PageRequest.of(page, size, sort));

        return PageResponse.<LoanApplication>builder()
                .content(result.getContent())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .last(result.isLast())
                .build();
    }

    public LoanApplication getLoan(Long id) {
        LoanApplication loan = findOrThrow(id);
        enforceLoanAccess(loan);
        return loan;
    }

    @Transactional
    public LoanApplication decideLoan(Long id, LoanDtos.LoanDecisionRequest req) {
        LoanApplication loan = findOrThrow(id);
        if (loan.getStatus() == LoanApplication.LoanStatus.APPROVED
                || loan.getStatus() == LoanApplication.LoanStatus.CLOSED) {
            throw new BusinessRuleException("INVALID_TRANSITION", "Loan is already finalized");
        }

        LoanApplication.LoanStatus decision = LoanApplication.LoanStatus.valueOf(req.getStatus().toUpperCase());
        if (decision != LoanApplication.LoanStatus.APPROVED && decision != LoanApplication.LoanStatus.REJECTED) {
            throw new BusinessRuleException("INVALID_DECISION", "Decision must be APPROVED or REJECTED");
        }

        loan.setStatus(decision);
        loan.setRemarks(req.getRemarks());

        if (decision == LoanApplication.LoanStatus.APPROVED) {
            BigDecimal approvedAmt = req.getApprovedAmount() != null ? req.getApprovedAmount() : loan.getRequestedAmount();
            loan.setApprovedAmount(approvedAmt);
            BigDecimal finalEmi = calculateEmi(approvedAmt, loan.getInterestRate(), loan.getTenureMonths());
            loan.setEmiAmount(finalEmi);
            loanRepository.save(loan);
            generateRepaymentSchedule(loan, approvedAmt, finalEmi);
        } else {
            loanRepository.save(loan);
        }

        publishLoanEvent(loan);
        log.info("Loan {} decided as {} by {}", loan.getLoanNumber(), decision, SecurityUtils.currentUserEmail());
        return loan;
    }

    public List<LoanRepaymentSchedule> getRepayments(Long loanId) {
        LoanApplication loan = findOrThrow(loanId);
        enforceLoanAccess(loan);
        return repaymentRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId);
    }

    @Transactional
    public LoanRepaymentSchedule payInstallment(Long loanId, Long installmentId) {
        LoanApplication loan = findOrThrow(loanId);
        enforceLoanAccess(loan);

        LoanRepaymentSchedule installment = repaymentRepository.findById(installmentId)
                .orElseThrow(() -> new ResourceNotFoundException("LoanInstallment", installmentId));
        if (!installment.getLoanId().equals(loanId)) {
            throw new BusinessRuleException("INSTALLMENT_MISMATCH", "Installment does not belong to this loan");
        }
        if ("PAID".equals(installment.getStatus())) {
            throw new BusinessRuleException("ALREADY_PAID", "Installment is already paid");
        }

        installment.setStatus("PAID");
        installment.setPaidDate(LocalDate.now());
        repaymentRepository.save(installment);

        if (repaymentRepository.countByLoanIdAndStatusNot(loanId, "PAID") == 0) {
            loan.setStatus(LoanApplication.LoanStatus.CLOSED);
            loanRepository.save(loan);
            publishLoanEvent(loan);
        }
        return installment;
    }

    public LoanDtos.LoanStatsResponse getStats() {
        BigDecimal totalPortfolio = loanRepository.findAll().stream()
                .filter(l -> l.getStatus() == LoanApplication.LoanStatus.APPROVED
                        || l.getStatus() == LoanApplication.LoanStatus.DISBURSED)
                .map(l -> l.getApprovedAmount() != null ? l.getApprovedAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return LoanDtos.LoanStatsResponse.builder()
                .totalApplications(loanRepository.count())
                .underReviewCount(loanRepository.countByStatus(LoanApplication.LoanStatus.UNDER_REVIEW))
                .approvedCount(loanRepository.countByStatus(LoanApplication.LoanStatus.APPROVED))
                .rejectedCount(loanRepository.countByStatus(LoanApplication.LoanStatus.REJECTED))
                .closedCount(loanRepository.countByStatus(LoanApplication.LoanStatus.CLOSED))
                .totalApprovedPortfolio(totalPortfolio)
                .build();
    }

    public BigDecimal calculateEmi(BigDecimal principal, BigDecimal annualRatePercent, int tenureMonths) {
        if (annualRatePercent.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(BigDecimal.valueOf(tenureMonths), 2, RoundingMode.HALF_UP);
        }
        double monthlyRate = annualRatePercent.doubleValue() / 12.0 / 100.0;
        double factor = Math.pow(1 + monthlyRate, tenureMonths);
        double emi = (principal.doubleValue() * monthlyRate * factor) / (factor - 1);
        return BigDecimal.valueOf(emi).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateMaxPrincipalFromEmi(BigDecimal maxEmi, BigDecimal annualRatePercent, int tenureMonths) {
        if (maxEmi.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        double monthlyRate = annualRatePercent.doubleValue() / 12.0 / 100.0;
        double factor = Math.pow(1 + monthlyRate, tenureMonths);
        double principal = maxEmi.doubleValue() * (factor - 1) / (monthlyRate * factor);
        return BigDecimal.valueOf(principal).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal determineInterestRate(LoanApplication.LoanType type, int creditScore) {
        BigDecimal base = switch (type) {
            case HOME -> new BigDecimal("8.50");
            case BUSINESS -> new BigDecimal("11.25");
            case PERSONAL -> new BigDecimal("12.50");
        };
        if (creditScore >= 780) {
            return base.subtract(new BigDecimal("0.75"));
        } else if (creditScore < 680) {
            return base.add(new BigDecimal("1.50"));
        }
        return base;
    }

    private void generateRepaymentSchedule(LoanApplication loan, BigDecimal principal, BigDecimal emi) {
        List<LoanRepaymentSchedule> schedules = new ArrayList<>();
        BigDecimal balance = principal;
        BigDecimal monthlyRate = loan.getInterestRate()
                .divide(BigDecimal.valueOf(1200), 8, RoundingMode.HALF_UP);
        LocalDate start = LocalDate.now().plusMonths(1);

        for (int i = 1; i <= loan.getTenureMonths(); i++) {
            BigDecimal interest = balance.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP);
            BigDecimal principalComp = (i == loan.getTenureMonths()) ? balance : emi.subtract(interest);
            if (principalComp.compareTo(balance) > 0) {
                principalComp = balance;
            }
            balance = balance.subtract(principalComp).max(BigDecimal.ZERO);

            schedules.add(LoanRepaymentSchedule.builder()
                    .loanId(loan.getId())
                    .installmentNumber(i)
                    .dueDate(start.plusMonths(i - 1L))
                    .emiAmount(emi)
                    .principalComponent(principalComp)
                    .interestComponent(interest)
                    .remainingBalance(balance)
                    .status("PENDING")
                    .build());
        }
        repaymentRepository.saveAll(schedules);
    }

    private void publishLoanEvent(LoanApplication loan) {
        try {
            kafkaTemplate.send(KafkaTopics.LOAN_STATUS_CHANGED, loan.getLoanNumber(), LoanStatusEvent.builder()
                    .loanNumber(loan.getLoanNumber())
                    .customerId(loan.getCustomerId())
                    .loanType(loan.getLoanType().name())
                    .principalAmount(loan.getApprovedAmount() != null ? loan.getApprovedAmount() : loan.getRequestedAmount())
                    .status(loan.getStatus().name())
                    .updatedAt(Instant.now())
                    .build());
        } catch (Exception ex) {
            log.warn("Could not publish loan event to Kafka (non-fatal): {}", ex.getMessage());
        }
    }

    private LoanApplication findOrThrow(Long id) {
        return loanRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("LoanApplication", id));
    }

    private void enforceLoanAccess(LoanApplication loan) {
        if (SecurityUtils.isAdminOrOfficer()) {
            return;
        }
        Long currentCustomerId = SecurityUtils.currentCustomerId();
        if (currentCustomerId == null || !currentCustomerId.equals(loan.getCustomerId())) {
            throw new UnauthorizedException("Access denied to loan " + loan.getLoanNumber());
        }
    }
}
