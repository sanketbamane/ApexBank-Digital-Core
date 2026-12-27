package com.bfsi.banking.account.controller;

import com.bfsi.banking.account.dto.AccountDtos;
import com.bfsi.banking.account.entity.AccountLedgerEntry;
import com.bfsi.banking.account.entity.BankAccount;
import com.bfsi.banking.account.service.AccountService;
import com.bfsi.banking.common.dto.ApiResponse;
import com.bfsi.banking.common.dto.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<ApiResponse<BankAccount>> createAccount(
            @Valid @RequestBody AccountDtos.CreateAccountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account opened successfully", accountService.createAccount(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<BankAccount>>> listAccounts(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String accountType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(ApiResponse.ok(
                accountService.listAccounts(customerId, accountType, page, size, sortBy, sortDir)));
    }

    @GetMapping("/{accountNumber}")
    public ResponseEntity<ApiResponse<BankAccount>> getAccount(@PathVariable String accountNumber) {
        return ResponseEntity.ok(ApiResponse.ok(accountService.getAccount(accountNumber)));
    }

    @PostMapping("/transfer")
    public ResponseEntity<ApiResponse<AccountDtos.TransferReceiptResponse>> transferFunds(
            @Valid @RequestBody AccountDtos.FundTransferRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Fund transfer completed", accountService.transferFunds(request)));
    }

    @GetMapping("/{accountNumber}/ledger")
    public ResponseEntity<ApiResponse<PageResponse<AccountLedgerEntry>>> getLedger(
            @PathVariable String accountNumber,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(ApiResponse.ok(
                accountService.getLedger(accountNumber, entryType, search, page, size, sortBy, sortDir)));
    }
}
