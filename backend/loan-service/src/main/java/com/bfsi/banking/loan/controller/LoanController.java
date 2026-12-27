package com.bfsi.banking.loan.controller;

import com.bfsi.banking.common.dto.ApiResponse;
import com.bfsi.banking.common.dto.PageResponse;
import com.bfsi.banking.loan.dto.LoanDtos;
import com.bfsi.banking.loan.entity.LoanApplication;
import com.bfsi.banking.loan.entity.LoanRepaymentSchedule;
import com.bfsi.banking.loan.service.LoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    @PostMapping("/eligibility-preview")
    public ResponseEntity<ApiResponse<LoanDtos.EligibilityResponse>> previewEligibility(
            @Valid @RequestBody LoanDtos.EligibilityRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(loanService.evaluateEligibility(request)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<LoanApplication>> applyForLoan(
            @Valid @RequestBody LoanDtos.LoanApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Loan application submitted", loanService.applyForLoan(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<LoanApplication>>> listLoans(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String loanType,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(ApiResponse.ok(
                loanService.listLoans(customerId, loanType, status, page, size, sortBy, sortDir)));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<LoanDtos.LoanStatsResponse>> getStats() {
        return ResponseEntity.ok(ApiResponse.ok(loanService.getStats()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LoanApplication>> getLoan(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(loanService.getLoan(id)));
    }

    @PatchMapping("/{id}/decision")
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<LoanApplication>> decideLoan(
            @PathVariable Long id,
            @Valid @RequestBody LoanDtos.LoanDecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Loan decision recorded", loanService.decideLoan(id, request)));
    }

    @GetMapping("/{id}/repayments")
    public ResponseEntity<ApiResponse<List<LoanRepaymentSchedule>>> getRepayments(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(loanService.getRepayments(id)));
    }

    @PostMapping("/{id}/repayments/{installmentId}/pay")
    public ResponseEntity<ApiResponse<LoanRepaymentSchedule>> payInstallment(
            @PathVariable Long id,
            @PathVariable Long installmentId) {
        return ResponseEntity.ok(ApiResponse.ok("EMI payment recorded", loanService.payInstallment(id, installmentId)));
    }
}
