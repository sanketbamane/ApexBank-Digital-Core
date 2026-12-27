package com.bfsi.banking.account.service;

import com.bfsi.banking.account.dto.AccountDtos;
import com.bfsi.banking.account.entity.AccountLedgerEntry;
import com.bfsi.banking.account.entity.BankAccount;
import com.bfsi.banking.account.repository.AccountLedgerRepository;
import com.bfsi.banking.account.repository.BankAccountRepository;
import com.bfsi.banking.common.dto.PageResponse;
import com.bfsi.banking.common.event.KafkaTopics;
import com.bfsi.banking.common.event.TransactionEvent;
import com.bfsi.banking.common.exception.BusinessRuleException;
import com.bfsi.banking.common.exception.ResourceNotFoundException;
import com.bfsi.banking.common.exception.UnauthorizedException;
import com.bfsi.banking.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService {

    private final BankAccountRepository accountRepository;
    private final AccountLedgerRepository ledgerRepository;

    @Transactional
    public BankAccount createAccount(AccountDtos.CreateAccountRequest request) {
        Long customerId = SecurityUtils.isAdminOrOfficer() && request.getCustomerId() != null
                ? request.getCustomerId()
                : SecurityUtils.currentCustomerId();
        if (customerId == null) {
            throw new BusinessRuleException("CUSTOMER_REQUIRED", "Customer ID is required to open an account");
        }

        String prefix = request.getAccountType() == BankAccount.AccountType.SAVINGS ? "1001" : "2001";
        String accNum = prefix + ThreadLocalRandom.current().nextInt(10000000, 99999999);

        BankAccount account = accountRepository.save(BankAccount.builder()
                .accountNumber(accNum)
                .customerId(customerId)
                .accountType(request.getAccountType())
                .balance(request.getInitialDeposit())
                .status(BankAccount.AccountStatus.ACTIVE)
                .build());

        if (request.getInitialDeposit().compareTo(BigDecimal.ZERO) > 0) {
            ledgerRepository.save(AccountLedgerEntry.builder()
                    .accountNumber(accNum)
                    .transactionRef("OPEN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                    .entryType("CREDIT")
                    .amount(request.getInitialDeposit())
                    .balanceAfter(account.getBalance())
                    .description("Initial account opening deposit")
                    .paymentRail("INTERNAL")
                    .build());
        }

        log.info("Created {} account {} for customer {}", request.getAccountType(), accNum, customerId);
        return account;
    }

    public PageResponse<BankAccount> listAccounts(Long customerId, String accountType, int page, int size, String sortBy, String sortDir) {
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        PageRequest pageable = PageRequest.of(page, size, sort);

        Page<BankAccount> result;
        if (!SecurityUtils.isAdminOrOfficer()) {
            result = accountRepository.findByCustomerId(SecurityUtils.currentCustomerId(), pageable);
        } else if (customerId != null) {
            result = accountRepository.findByCustomerId(customerId, pageable);
        } else if (accountType != null && !accountType.isBlank() && !"ALL".equalsIgnoreCase(accountType)) {
            result = accountRepository.findByAccountType(BankAccount.AccountType.valueOf(accountType.toUpperCase()), pageable);
        } else {
            result = accountRepository.findAll(pageable);
        }

        return PageResponse.<BankAccount>builder()
                .content(result.getContent())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .last(result.isLast())
                .build();
    }

    public BankAccount getAccount(String accountNumber) {
        BankAccount account = findByNumberOrThrow(accountNumber);
        enforceAccountOwnership(account);
        return account;
    }

    @Transactional
    public AccountDtos.TransferReceiptResponse transferFunds(AccountDtos.FundTransferRequest req) {
        if (req.getSourceAccountNumber().equals(req.getDestinationAccountNumber())) {
            throw new BusinessRuleException("SAME_ACCOUNT", "Source and destination accounts must differ");
        }

        BankAccount source = findByNumberOrThrow(req.getSourceAccountNumber());
        enforceAccountOwnership(source);
        BankAccount dest = findByNumberOrThrow(req.getDestinationAccountNumber());

        validateActiveAndSufficient(source, req.getAmount());
        if (dest.getStatus() != BankAccount.AccountStatus.ACTIVE) {
            throw new BusinessRuleException("DEST_ACCOUNT_INACTIVE", "Destination account is not active");
        }

        source.setBalance(source.getBalance().subtract(req.getAmount()));
        dest.setBalance(dest.getBalance().add(req.getAmount()));
        accountRepository.save(source);
        accountRepository.save(dest);

        String txRef = "TRF-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
        String desc = req.getRemarks() != null && !req.getRemarks().isBlank() ? req.getRemarks() : "Internal Fund Transfer";

        ledgerRepository.save(AccountLedgerEntry.builder()
                .accountNumber(source.getAccountNumber())
                .transactionRef(txRef)
                .entryType("DEBIT")
                .amount(req.getAmount())
                .balanceAfter(source.getBalance())
                .description(desc)
                .counterpartyAccount(dest.getAccountNumber())
                .paymentRail("INTERNAL")
                .build());

        ledgerRepository.save(AccountLedgerEntry.builder()
                .accountNumber(dest.getAccountNumber())
                .transactionRef(txRef)
                .entryType("CREDIT")
                .amount(req.getAmount())
                .balanceAfter(dest.getBalance())
                .description(desc)
                .counterpartyAccount(source.getAccountNumber())
                .paymentRail("INTERNAL")
                .build());

        log.info("Transferred {} from {} to {} [{}]", req.getAmount(), source.getAccountNumber(), dest.getAccountNumber(), txRef);
        return AccountDtos.TransferReceiptResponse.builder()
                .transactionRef(txRef)
                .sourceAccountNumber(source.getAccountNumber())
                .destinationAccountNumber(dest.getAccountNumber())
                .amount(req.getAmount())
                .sourceBalanceAfter(source.getBalance())
                .status("SETTLED")
                .remarks(desc)
                .build();
    }

    public PageResponse<AccountLedgerEntry> getLedger(String accountNumber, String entryType, String search,
                                                      int page, int size, String sortBy, String sortDir) {
        BankAccount account = findByNumberOrThrow(accountNumber);
        enforceAccountOwnership(account);

        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        String typeFilter = (entryType == null || entryType.isBlank() || "ALL".equalsIgnoreCase(entryType))
                ? null : entryType.toUpperCase();
        String searchFilter = (search == null || search.isBlank()) ? "" : search.trim();

        Page<AccountLedgerEntry> result = ledgerRepository.searchLedger(
                accountNumber, typeFilter, searchFilter, PageRequest.of(page, size, sort));

        return PageResponse.<AccountLedgerEntry>builder()
                .content(result.getContent())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .last(result.isLast())
                .build();
    }

    @KafkaListener(topics = KafkaTopics.TRANSACTION_SETTLED, groupId = "account-service-group")
    @Transactional
    public void onTransactionSettled(TransactionEvent event) {
        log.info("AccountService received settled transaction event: {}", event.getTransactionRef());
        accountRepository.findByAccountNumber(event.getSourceAccountNumber()).ifPresent(source -> {
            if (source.getBalance().compareTo(event.getAmount()) >= 0) {
                source.setBalance(source.getBalance().subtract(event.getAmount()));
                accountRepository.save(source);
                ledgerRepository.save(AccountLedgerEntry.builder()
                        .accountNumber(source.getAccountNumber())
                        .transactionRef(event.getTransactionRef())
                        .entryType("DEBIT")
                        .amount(event.getAmount())
                        .balanceAfter(source.getBalance())
                        .description(event.getPaymentRail() + " transfer to " + event.getDestinationAccountNumber())
                        .counterpartyAccount(event.getDestinationAccountNumber())
                        .paymentRail(event.getPaymentRail())
                        .build());
            }
        });

        accountRepository.findByAccountNumber(event.getDestinationAccountNumber()).ifPresent(dest -> {
            dest.setBalance(dest.getBalance().add(event.getAmount()));
            accountRepository.save(dest);
            ledgerRepository.save(AccountLedgerEntry.builder()
                    .accountNumber(dest.getAccountNumber())
                    .transactionRef(event.getTransactionRef())
                    .entryType("CREDIT")
                    .amount(event.getAmount())
                    .balanceAfter(dest.getBalance())
                    .description(event.getPaymentRail() + " receipt from " + event.getSourceAccountNumber())
                    .counterpartyAccount(event.getSourceAccountNumber())
                    .paymentRail(event.getPaymentRail())
                    .build());
        });
    }

    private BankAccount findByNumberOrThrow(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("BankAccount", accountNumber));
    }

    private void enforceAccountOwnership(BankAccount account) {
        if (SecurityUtils.isAdminOrOfficer()) {
            return;
        }
        Long currentCustomerId = SecurityUtils.currentCustomerId();
        if (currentCustomerId == null || !currentCustomerId.equals(account.getCustomerId())) {
            throw new UnauthorizedException("You do not have access to account " + account.getAccountNumber());
        }
    }

    private void validateActiveAndSufficient(BankAccount source, BigDecimal amount) {
        if (source.getStatus() != BankAccount.AccountStatus.ACTIVE) {
            throw new BusinessRuleException("ACCOUNT_INACTIVE", "Source account is not active");
        }
        if (source.getBalance().compareTo(amount) < 0) {
            throw new BusinessRuleException("INSUFFICIENT_FUNDS", "Insufficient balance for this transfer");
        }
        if (amount.compareTo(source.getDailyTransferLimit()) > 0) {
            throw new BusinessRuleException("LIMIT_EXCEEDED", "Transfer exceeds daily limit of " + source.getDailyTransferLimit());
        }
    }
}
