package com.bfsi.banking.transaction.config;

import com.bfsi.banking.transaction.entity.PaymentTransaction;
import com.bfsi.banking.transaction.repository.PaymentTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final PaymentTransactionRepository txRepository;

    @Override
    public void run(String... args) {
        if (txRepository.count() > 0) {
            return;
        }

        txRepository.save(PaymentTransaction.builder()
                .transactionRef("IMPS-90812345AA")
                .customerId(1L)
                .sourceAccountNumber("100100000001")
                .destinationAccountNumber("100100000002")
                .destinationIfsc("APEX0001001")
                .beneficiaryName("Priya Nair")
                .paymentRail(PaymentTransaction.PaymentRail.IMPS)
                .amount(new BigDecimal("45000.00"))
                .status(PaymentTransaction.TransactionStatus.SETTLED)
                .remarks("Vendor consulting payout")
                .build());

        txRepository.save(PaymentTransaction.builder()
                .transactionRef("RTGS-77412399BB")
                .customerId(1L)
                .sourceAccountNumber("200100000001")
                .destinationAccountNumber("554433221100")
                .destinationIfsc("HDFC0000240")
                .beneficiaryName("Apex Infra Suppliers")
                .paymentRail(PaymentTransaction.PaymentRail.RTGS)
                .amount(new BigDecimal("650000.00"))
                .status(PaymentTransaction.TransactionStatus.SETTLED)
                .remarks("Q4 Equipment Settlement")
                .build());

        txRepository.save(PaymentTransaction.builder()
                .transactionRef("NEFT-11223344CC")
                .customerId(2L)
                .sourceAccountNumber("100100000002")
                .destinationAccountNumber("889900110000")
                .destinationIfsc("ICIC0000104")
                .beneficiaryName("Metro Logistics")
                .paymentRail(PaymentTransaction.PaymentRail.NEFT)
                .amount(new BigDecimal("18500.00"))
                .status(PaymentTransaction.TransactionStatus.FAILED)
                .failureReason("Beneficiary bank clearing timeout (NPCI/RBI gateway)")
                .retryCount(1)
                .remarks("Invoice #INV-409")
                .build());

        log.info("Seeded default BFSI payment transactions");
    }
}
