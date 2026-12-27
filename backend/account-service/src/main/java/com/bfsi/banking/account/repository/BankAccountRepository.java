package com.bfsi.banking.account.repository;

import com.bfsi.banking.account.entity.BankAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {
    Optional<BankAccount> findByAccountNumber(String accountNumber);
    Page<BankAccount> findByCustomerId(Long customerId, Pageable pageable);
    Page<BankAccount> findByAccountType(BankAccount.AccountType accountType, Pageable pageable);
}
