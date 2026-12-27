package com.bfsi.banking.transaction.controller;

import com.bfsi.banking.common.dto.ApiResponse;
import com.bfsi.banking.common.dto.PageResponse;
import com.bfsi.banking.transaction.dto.TransactionDtos;
import com.bfsi.banking.transaction.entity.PaymentTransaction;
import com.bfsi.banking.transaction.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<ApiResponse<PaymentTransaction>> initiate(
            @Valid @RequestBody TransactionDtos.InitiateTransactionRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok("Transaction accepted for processing", transactionService.initiateTransaction(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<PaymentTransaction>>> list(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String rail,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(ApiResponse.ok(
                transactionService.listTransactions(customerId, rail, status, search, page, size, sortBy, sortDir)));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<TransactionDtos.TransactionStatsResponse>> stats() {
        return ResponseEntity.ok(ApiResponse.ok(transactionService.getStats()));
    }

    @GetMapping("/{transactionRef}")
    public ResponseEntity<ApiResponse<PaymentTransaction>> getByRef(@PathVariable String transactionRef) {
        return ResponseEntity.ok(ApiResponse.ok(transactionService.getByRef(transactionRef)));
    }

    @PostMapping("/{transactionRef}/retry")
    public ResponseEntity<ApiResponse<PaymentTransaction>> retry(@PathVariable String transactionRef) {
        return ResponseEntity.ok(ApiResponse.ok("Transaction queued for retry",
                transactionService.retryTransaction(transactionRef)));
    }
}
