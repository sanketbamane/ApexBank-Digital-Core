package com.bfsi.banking.fraud;

import com.bfsi.banking.common.event.TransactionEvent;
import com.bfsi.banking.fraud.entity.FraudAlert;
import com.bfsi.banking.fraud.repository.FraudAlertRepository;
import com.bfsi.banking.fraud.service.FraudDetectionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class FraudDetectionServiceTest {

    @Mock
    private FraudAlertRepository alertRepository;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private FraudDetectionService fraudService;

    @Test
    void highTicketImpsShouldScoreHighRisk() {
        TransactionEvent event = TransactionEvent.builder()
                .transactionRef("IMPS-TEST01")
                .customerId(1L)
                .sourceAccountNumber("100100000099")
                .amount(new BigDecimal("400000.00"))
                .paymentRail("IMPS")
                .eventTimestamp(Instant.now())
                .build();

        FraudDetectionService.RiskAssessment assessment = fraudService.scoreTransaction(event);

        assertThat(assessment.getRiskScore()).isGreaterThanOrEqualTo(60);
        assertThat(assessment.getRiskLevel()).isIn(FraudAlert.RiskLevel.HIGH, FraudAlert.RiskLevel.CRITICAL);
        assertThat(assessment.getRules()).isNotEmpty();
    }
}
