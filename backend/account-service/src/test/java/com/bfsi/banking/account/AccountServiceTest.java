package com.bfsi.banking.account;

import com.bfsi.banking.account.dto.AccountDtos;
import com.bfsi.banking.account.entity.BankAccount;
import com.bfsi.banking.account.repository.AccountLedgerRepository;
import com.bfsi.banking.account.repository.BankAccountRepository;
import com.bfsi.banking.account.service.AccountService;
import com.bfsi.banking.common.exception.BusinessRuleException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private BankAccountRepository accountRepository;
    @Mock
    private AccountLedgerRepository ledgerRepository;

    @InjectMocks
    private AccountService accountService;

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void transferFundsShouldDebitSourceAndCreditDestination() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@apexbank.com", null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

        BankAccount src = BankAccount.builder()
                .accountNumber("100100000001")
                .customerId(1L)
                .accountType(BankAccount.AccountType.SAVINGS)
                .balance(new BigDecimal("100000.00"))
                .status(BankAccount.AccountStatus.ACTIVE)
                .build();
        BankAccount dst = BankAccount.builder()
                .accountNumber("100100000002")
                .customerId(2L)
                .accountType(BankAccount.AccountType.SAVINGS)
                .balance(new BigDecimal("25000.00"))
                .status(BankAccount.AccountStatus.ACTIVE)
                .build();

        when(accountRepository.findByAccountNumber("100100000001")).thenReturn(Optional.of(src));
        when(accountRepository.findByAccountNumber("100100000002")).thenReturn(Optional.of(dst));
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AccountDtos.FundTransferRequest req = new AccountDtos.FundTransferRequest();
        req.setSourceAccountNumber("100100000001");
        req.setDestinationAccountNumber("100100000002");
        req.setAmount(new BigDecimal("15000.00"));
        req.setRemarks("Test transfer");

        AccountDtos.TransferReceiptResponse receipt = accountService.transferFunds(req);

        assertThat(receipt.getStatus()).isEqualTo("SETTLED");
        assertThat(src.getBalance()).isEqualByComparingTo("85000.00");
        assertThat(dst.getBalance()).isEqualByComparingTo("40000.00");
    }

    @Test
    void transferShouldFailWhenInsufficientFunds() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@apexbank.com", null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

        BankAccount src = BankAccount.builder()
                .accountNumber("100100000001")
                .balance(new BigDecimal("500.00"))
                .status(BankAccount.AccountStatus.ACTIVE)
                .build();
        BankAccount dst = BankAccount.builder()
                .accountNumber("100100000002")
                .balance(new BigDecimal("1000.00"))
                .status(BankAccount.AccountStatus.ACTIVE)
                .build();

        when(accountRepository.findByAccountNumber("100100000001")).thenReturn(Optional.of(src));
        when(accountRepository.findByAccountNumber("100100000002")).thenReturn(Optional.of(dst));

        AccountDtos.FundTransferRequest req = new AccountDtos.FundTransferRequest();
        req.setSourceAccountNumber("100100000001");
        req.setDestinationAccountNumber("100100000002");
        req.setAmount(new BigDecimal("5000.00"));

        assertThatThrownBy(() -> accountService.transferFunds(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Insufficient balance");
    }
}
