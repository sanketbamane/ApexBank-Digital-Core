package com.bfsi.banking.fraud.service;

import com.bfsi.banking.common.dto.PageResponse;
import com.bfsi.banking.common.event.FraudAlertEvent;
import com.bfsi.banking.common.event.KafkaTopics;
import com.bfsi.banking.common.event.TransactionEvent;
import com.bfsi.banking.common.exception.ResourceNotFoundException;
import com.bfsi.banking.fraud.entity.FraudAlert;
import com.bfsi.banking.fraud.repository.FraudAlertRepository;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Slf4j
@Service
@RequiredArgsConstructor
public class FraudDetectionService {

    private final FraudAlertRepository alertRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Map<String, Deque<Instant>> accountVelocityTracker = new ConcurrentHashMap<>();

    @KafkaListener(topics = KafkaTopics.TRANSACTION_INITIATED, groupId = "fraud-detection-group")
    @Transactional
    public void evaluateTransaction(TransactionEvent event) {
        RiskAssessment assessment = scoreTransaction(event);
        if (assessment.getRiskScore() >= 50) {
            String alertCode = "FRD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            FraudAlert alert = alertRepository.save(FraudAlert.builder()
                    .alertCode(alertCode)
                    .transactionRef(event.getTransactionRef())
                    .customerId(event.getCustomerId())
                    .sourceAccountNumber(event.getSourceAccountNumber())
                    .amount(event.getAmount())
                    .paymentRail(event.getPaymentRail())
                    .riskScore(assessment.getRiskScore())
                    .riskLevel(assessment.getRiskLevel())
                    .triggeredRules(String.join("; ", assessment.getRules()))
                    .status(FraudAlert.AlertStatus.OPEN)
                    .build());

            try {
                kafkaTemplate.send(KafkaTopics.FRAUD_ALERT_CREATED, alertCode, FraudAlertEvent.builder()
                        .alertId(alertCode)
                        .transactionRef(event.getTransactionRef())
                        .customerId(event.getCustomerId())
                        .sourceAccountNumber(event.getSourceAccountNumber())
                        .amount(event.getAmount())
                        .paymentRail(event.getPaymentRail())
                        .riskScore(assessment.getRiskScore())
                        .riskLevel(assessment.getRiskLevel().name())
                        .triggeredRules(alert.getTriggeredRules())
                        .detectedAt(Instant.now())
                        .build());
            } catch (Exception ex) {
                log.warn("Failed to emit fraud alert event (non-fatal): {}", ex.getMessage());
            }
            log.warn("Fraud Alert {} raised for {} (score={})", alertCode, event.getTransactionRef(), assessment.getRiskScore());
        }
    }

    public RiskAssessment scoreTransaction(TransactionEvent event) {
        int score = 0;
        List<String> rules = new ArrayList<>();

        BigDecimal amount = event.getAmount();
        if (amount.compareTo(new BigDecimal("500000")) >= 0) {
            score += 45;
            rules.add("HIGH_VALUE_TXN (>= ₹500,000)");
        } else if (amount.compareTo(new BigDecimal("200000")) >= 0) {
            score += 25;
            rules.add("ELEVATED_VALUE_TXN (>= ₹200,000)");
        }

        if ("IMPS".equalsIgnoreCase(event.getPaymentRail()) && amount.compareTo(new BigDecimal("300000")) >= 0) {
            score += 25;
            rules.add("HIGH_TICKET_INSTANT_RAIL (IMPS >= ₹300,000)");
        }

        // Velocity check: >= 3 transactions from same account in 10 minutes
        Deque<Instant> history = accountVelocityTracker.computeIfAbsent(
                event.getSourceAccountNumber(), k -> new ConcurrentLinkedDeque<>());
        Instant now = Instant.now();
        Instant cutoff = now.minus(10, ChronoUnit.MINUTES);
        while (!history.isEmpty() && history.peekFirst().isBefore(cutoff)) {
            history.pollFirst();
        }
        history.addLast(now);
        if (history.size() >= 3) {
            score += 35;
            rules.add("VELOCITY_SPIKE (" + history.size() + " txns in 10m)");
        }

        if (amount.remainder(new BigDecimal("10000")).compareTo(BigDecimal.ZERO) == 0
                && amount.compareTo(new BigDecimal("100000")) >= 0) {
            score += 10;
            rules.add("ROUND_AMOUNT_STRUCTURING");
        }

        score = Math.min(score, 100);
        FraudAlert.RiskLevel level = score >= 80 ? FraudAlert.RiskLevel.CRITICAL
                : score >= 60 ? FraudAlert.RiskLevel.HIGH
                : score >= 35 ? FraudAlert.RiskLevel.MEDIUM
                : FraudAlert.RiskLevel.LOW;

        return RiskAssessment.builder()
                .riskScore(score)
                .riskLevel(level)
                .rules(rules)
                .build();
    }

    public PageResponse<FraudAlert> listAlerts(String riskLevel, String status, String search,
                                               int page, int size, String sortBy, String sortDir) {
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        FraudAlert.RiskLevel levelFilter = (riskLevel == null || riskLevel.isBlank() || "ALL".equalsIgnoreCase(riskLevel))
                ? null : FraudAlert.RiskLevel.valueOf(riskLevel.toUpperCase());
        FraudAlert.AlertStatus statusFilter = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status))
                ? null : FraudAlert.AlertStatus.valueOf(status.toUpperCase());
        String searchFilter = (search == null || search.isBlank()) ? "" : search.trim();

        Page<FraudAlert> result = alertRepository.searchAlerts(
                levelFilter, statusFilter, searchFilter, PageRequest.of(page, size, sort));

        return PageResponse.<FraudAlert>builder()
                .content(result.getContent())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .last(result.isLast())
                .build();
    }

    @Transactional
    public FraudAlert resolveAlert(Long id, String status, String remarks) {
        FraudAlert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FraudAlert", id));
        alert.setStatus(FraudAlert.AlertStatus.valueOf(status.toUpperCase()));
        alert.setResolutionRemarks(remarks);
        return alertRepository.save(alert);
    }

    public FraudStatsResponse getStats() {
        return FraudStatsResponse.builder()
                .totalAlerts(alertRepository.count())
                .openAlerts(alertRepository.countByStatus(FraudAlert.AlertStatus.OPEN))
                .criticalAlerts(alertRepository.countByRiskLevel(FraudAlert.RiskLevel.CRITICAL))
                .highRiskAlerts(alertRepository.countByRiskLevel(FraudAlert.RiskLevel.HIGH))
                .confirmedFraudCount(alertRepository.countByStatus(FraudAlert.AlertStatus.CONFIRMED_FRAUD))
                .build();
    }

    @Data
    @Builder
    public static class RiskAssessment {
        private int riskScore;
        private FraudAlert.RiskLevel riskLevel;
        private List<String> rules;
    }

    @Data
    @Builder
    public static class FraudStatsResponse {
        private long totalAlerts;
        private long openAlerts;
        private long criticalAlerts;
        private long highRiskAlerts;
        private long confirmedFraudCount;
    }
}
