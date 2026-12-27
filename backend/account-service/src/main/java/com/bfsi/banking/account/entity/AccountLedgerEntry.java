package com.bfsi.banking.account.entity;

import com.bfsi.banking.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "account_ledger_entries")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountLedgerEntry extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_number", nullable = false, length = 20)
    private String accountNumber;

    @Column(name = "transaction_ref", nullable = false, length = 40)
    private String transactionRef;

    @Column(name = "entry_type", nullable = false, length = 10)
    private String entryType; // CREDIT or DEBIT

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, precision = 18, scale = 2)
    private BigDecimal balanceAfter;

    @Column(length = 250)
    private String description;

    @Column(name = "counterparty_account", length = 30)
    private String counterpartyAccount;

    @Column(name = "payment_rail", length = 20)
    private String paymentRail; // INTERNAL, NEFT, RTGS, IMPS
}
