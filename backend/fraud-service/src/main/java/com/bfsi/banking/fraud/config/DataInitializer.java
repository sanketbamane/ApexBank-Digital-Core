package com.bfsi.banking.fraud.config;

import com.bfsi.banking.fraud.entity.FraudAlert;
import com.bfsi.banking.fraud.repository.FraudAlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final FraudAlertRepository alertRepository;

    @Override
    public void run(String... args) {
        if (alertRepository.count() > 0) {
            return;
        }

        alertRepository.save(FraudAlert.builder()
                .alertCode("FRD-90214A")
                .transactionRef("RTGS-77412399BB")
                .customerId(1L)
                .sourceAccountNumber("200100000001")
                .amount(new BigDecimal("650000.00"))
                .paymentRail("RTGS")
                .riskScore(65)
                .riskLevel(FraudAlert.RiskLevel.HIGH)
                .triggeredRules("HIGH_VALUE_TXN (>= ₹500,000); ROUND_AMOUNT_STRUCTURING")
                .status(FraudAlert.AlertStatus.OPEN)
                .build());

        alertRepository.save(FraudAlert.builder()
                .alertCode("FRD-90215B")
                .transactionRef("IMPS-44120088XY")
                .customerId(2L)
                .sourceAccountNumber("100100000002")
                .amount(new BigDecimal("420000.00"))
                .paymentRail("IMPS")
                .riskScore(82)
                .riskLevel(FraudAlert.RiskLevel.CRITICAL)
                .triggeredRules("ELEVATED_VALUE_TXN (>= ₹200,000); HIGH_TICKET_INSTANT_RAIL (IMPS >= ₹300,000); VELOCITY_SPIKE (3 txns in 10m)")
                .status(FraudAlert.AlertStatus.OPEN)
                .build());

        log.info("Seeded default BFSI fraud alerts");
    }
}
