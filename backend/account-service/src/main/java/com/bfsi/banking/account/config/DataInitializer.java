package com.bfsi.banking.account.config;

import com.bfsi.banking.account.entity.AccountLedgerEntry;
import com.bfsi.banking.account.entity.BankAccount;
import com.bfsi.banking.account.repository.AccountLedgerRepository;
import com.bfsi.banking.account.repository.BankAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final BankAccountRepository accountRepository;
    private final AccountLedgerRepository ledgerRepository;

    @Override
    public void run(String... args) {
        if (accountRepository.count() > 0) {
            return;
        }

        accountRepository.save(BankAccount.builder()
                .accountNumber("100100000001")
                .customerId(1L)
                .accountType(BankAccount.AccountType.SAVINGS)
                .balance(new BigDecimal("250000.00"))
                .status(BankAccount.AccountStatus.ACTIVE)
                .build());

        accountRepository.save(BankAccount.builder()
                .accountNumber("200100000001")
                .customerId(1L)
                .accountType(BankAccount.AccountType.CURRENT)
                .balance(new BigDecimal("1200000.00"))
                .status(BankAccount.AccountStatus.ACTIVE)
                .dailyTransferLimit(new BigDecimal("2500000.00"))
                .build());

        accountRepository.save(BankAccount.builder()
                .accountNumber("100100000002")
                .customerId(2L)
                .accountType(BankAccount.AccountType.SAVINGS)
                .balance(new BigDecimal("95000.00"))
                .status(BankAccount.AccountStatus.ACTIVE)
                .build());

        ledgerRepository.save(AccountLedgerEntry.builder()
                .accountNumber("100100000001")
                .transactionRef("SEED-001")
                .entryType("CREDIT")
                .amount(new BigDecimal("250000.00"))
                .balanceAfter(new BigDecimal("250000.00"))
                .description("Salary & Opening Balance")
                .paymentRail("NEFT")
                .build());

        ledgerRepository.save(AccountLedgerEntry.builder()
                .accountNumber("200100000001")
                .transactionRef("SEED-002")
                .entryType("CREDIT")
                .amount(new BigDecimal("1200000.00"))
                .balanceAfter(new BigDecimal("1200000.00"))
                .description("Business Operating Capital")
                .paymentRail("RTGS")
                .build());

        log.info("Seeded default BFSI bank accounts and ledger entries");
    }
}
