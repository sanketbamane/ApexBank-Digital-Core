package com.bfsi.banking.transaction.service;

import com.bfsi.banking.common.dto.PageResponse;
import com.bfsi.banking.common.event.KafkaTopics;
import com.bfsi.banking.common.event.TransactionEvent;
import com.bfsi.banking.common.exception.BusinessRuleException;
import com.bfsi.banking.common.exception.ResourceNotFoundException;
import com.bfsi.banking.common.exception.UnauthorizedException;
import com.bfsi.banking.common.security.SecurityUtils;
import com.bfsi.banking.transaction.dto.TransactionDtos;
import com.bfsi.banking.transaction.entity.PaymentTransaction;
import com.bfsi.banking.transaction.repository.PaymentTransactionRepository;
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
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private static final BigDecimal RTGS_MIN = new BigDecimal("200000.00");
    private static final BigDecimal IMPS_MAX = new BigDecimal("500000.00");
    private static final int MAX_RETRIES = 3;

    private final PaymentTransactionRepository txRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional
    public PaymentTransaction initiateTransaction(TransactionDtos.InitiateTransactionRequest req) {
        validateRailRules(req);

        Long customerId = SecurityUtils.isAdminOrOfficer() && req.getCustomerId() != null
                ? req.getCustomerId()
                : SecurityUtils.currentCustomerId();
        if (customerId == null) {
            throw new BusinessRuleException("CUSTOMER_REQUIRED", "Customer ID is required");
        }

        String ref = req.getPaymentRail().name() + "-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
        PaymentTransaction tx = txRepository.save(PaymentTransaction.builder()
                .transactionRef(ref)
                .customerId(customerId)
                .sourceAccountNumber(req.getSourceAccountNumber())
                .destinationAccountNumber(req.getDestinationAccountNumber())
                .destinationIfsc(req.getDestinationIfsc().toUpperCase())
                .beneficiaryName(req.getBeneficiaryName())
                .paymentRail(req.getPaymentRail())
                .amount(req.getAmount())
                .status(PaymentTransaction.TransactionStatus.INITIATED)
                .remarks(req.getRemarks())
                .build());

        publishEvent(KafkaTopics.TRANSACTION_INITIATED, toEvent(tx));
        log.info("Initiated {} transaction {} for amount {}", req.getPaymentRail(), ref, req.getAmount());
        return tx;
    }

    @KafkaListener(topics = KafkaTopics.TRANSACTION_INITIATED, groupId = "transaction-processor-group")
    @Transactional
    public void processAsyncTransaction(TransactionEvent event) {
        txRepository.findByTransactionRef(event.getTransactionRef()).ifPresent(tx -> {
            try {
                tx.setStatus(PaymentTransaction.TransactionStatus.PROCESSING);
                txRepository.save(tx);

                // Simulate clearing house validation (e.g. destination account ending in 0000 simulates failure)
                if (tx.getDestinationAccountNumber().endsWith("0000")) {
                    throw new IllegalStateException("Beneficiary bank clearing timeout (NPCI/RBI gateway)");
                }

                tx.setStatus(PaymentTransaction.TransactionStatus.SETTLED);
                tx.setFailureReason(null);
                txRepository.save(tx);

                publishEvent(KafkaTopics.TRANSACTION_SETTLED, toEvent(tx));
                log.info("Transaction {} settled successfully via {}", tx.getTransactionRef(), tx.getPaymentRail());
            } catch (Exception ex) {
                handleFailure(tx, ex.getMessage());
            }
        });
    }

    @Transactional
    public PaymentTransaction retryTransaction(String transactionRef) {
        PaymentTransaction tx = txRepository.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", transactionRef));
        enforceAccess(tx);

        if (tx.getStatus() != PaymentTransaction.TransactionStatus.FAILED) {
            throw new BusinessRuleException("NOT_FAILED", "Only FAILED transactions can be retried");
        }
        if (tx.getRetryCount() >= MAX_RETRIES) {
            throw new BusinessRuleException("MAX_RETRIES_REACHED", "Maximum retry attempts (" + MAX_RETRIES + ") exceeded");
        }

        tx.setRetryCount(tx.getRetryCount() + 1);
        tx.setStatus(PaymentTransaction.TransactionStatus.INITIATED);
        tx.setFailureReason(null);
        txRepository.save(tx);

        publishEvent(KafkaTopics.TRANSACTION_INITIATED, toEvent(tx));
        log.info("Retrying transaction {} (attempt {})", transactionRef, tx.getRetryCount());
        return tx;
    }

    public PageResponse<PaymentTransaction> listTransactions(
            Long customerId, String rail, String status, String search,
            int page, int size, String sortBy, String sortDir) {
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Long filterCustomer = SecurityUtils.isAdminOrOfficer() ? customerId : SecurityUtils.currentCustomerId();

        PaymentTransaction.PaymentRail railFilter = (rail == null || rail.isBlank() || "ALL".equalsIgnoreCase(rail))
                ? null : PaymentTransaction.PaymentRail.valueOf(rail.toUpperCase());
        PaymentTransaction.TransactionStatus statusFilter = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status))
                ? null : PaymentTransaction.TransactionStatus.valueOf(status.toUpperCase());
        String searchFilter = (search == null || search.isBlank()) ? "" : search.trim();

        Page<PaymentTransaction> result = txRepository.searchTransactions(
                filterCustomer, railFilter, statusFilter, searchFilter, PageRequest.of(page, size, sort));

        return PageResponse.<PaymentTransaction>builder()
                .content(result.getContent())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .last(result.isLast())
                .build();
    }

    public PaymentTransaction getByRef(String ref) {
        PaymentTransaction tx = txRepository.findByTransactionRef(ref)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", ref));
        enforceAccess(tx);
        return tx;
    }

    public TransactionDtos.TransactionStatsResponse getStats() {
        BigDecimal settledVol = txRepository.findAll().stream()
                .filter(t -> t.getStatus() == PaymentTransaction.TransactionStatus.SETTLED)
                .map(PaymentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return TransactionDtos.TransactionStatsResponse.builder()
                .totalTransactions(txRepository.count())
                .settledCount(txRepository.countByStatus(PaymentTransaction.TransactionStatus.SETTLED))
                .failedCount(txRepository.countByStatus(PaymentTransaction.TransactionStatus.FAILED))
                .processingCount(txRepository.countByStatus(PaymentTransaction.TransactionStatus.INITIATED)
                        + txRepository.countByStatus(PaymentTransaction.TransactionStatus.PROCESSING))
                .totalSettledVolume(settledVol)
                .volumeByRail(Map.of(
                        "NEFT", txRepository.countByPaymentRail(PaymentTransaction.PaymentRail.NEFT),
                        "RTGS", txRepository.countByPaymentRail(PaymentTransaction.PaymentRail.RTGS),
                        "IMPS", txRepository.countByPaymentRail(PaymentTransaction.PaymentRail.IMPS)
                ))
                .build();
    }

    private void validateRailRules(TransactionDtos.InitiateTransactionRequest req) {
        if (req.getSourceAccountNumber().equals(req.getDestinationAccountNumber())) {
            throw new BusinessRuleException("SAME_ACCOUNT", "Source and destination accounts must be different");
        }
        if (req.getPaymentRail() == PaymentTransaction.PaymentRail.RTGS && req.getAmount().compareTo(RTGS_MIN) < 0) {
            throw new BusinessRuleException("RTGS_MINIMUM_AMOUNT", "RTGS requires a minimum transfer amount of ₹200,000");
        }
        if (req.getPaymentRail() == PaymentTransaction.PaymentRail.IMPS && req.getAmount().compareTo(IMPS_MAX) > 0) {
            throw new BusinessRuleException("IMPS_MAXIMUM_AMOUNT", "IMPS maximum per-transaction limit is ₹500,000");
        }
    }

    private void handleFailure(PaymentTransaction tx, String reason) {
        tx.setStatus(PaymentTransaction.TransactionStatus.FAILED);
        tx.setFailureReason(reason);
        txRepository.save(tx);

        TransactionEvent failedEvent = toEvent(tx);
        publishEvent(KafkaTopics.TRANSACTION_FAILED, failedEvent);
        if (tx.getRetryCount() >= MAX_RETRIES) {
            publishEvent(KafkaTopics.TRANSACTION_DLQ, failedEvent);
        }
        log.error("Transaction {} failed: {}", tx.getTransactionRef(), reason);
    }

    private void publishEvent(String topic, TransactionEvent event) {
        try {
            kafkaTemplate.send(topic, event.getTransactionRef(), event);
        } catch (Exception ex) {
            log.warn("Kafka publish to {} failed (non-fatal): {}", topic, ex.getMessage());
        }
    }

    private TransactionEvent toEvent(PaymentTransaction tx) {
        return TransactionEvent.builder()
                .transactionRef(tx.getTransactionRef())
                .customerId(tx.getCustomerId())
                .sourceAccountNumber(tx.getSourceAccountNumber())
                .destinationAccountNumber(tx.getDestinationAccountNumber())
                .destinationIfsc(tx.getDestinationIfsc())
                .paymentRail(tx.getPaymentRail().name())
                .amount(tx.getAmount())
                .currency(tx.getCurrency())
                .status(tx.getStatus().name())
                .failureReason(tx.getFailureReason())
                .retryCount(tx.getRetryCount())
                .eventTimestamp(Instant.now())
                .build();
    }

    private void enforceAccess(PaymentTransaction tx) {
        if (SecurityUtils.isAdminOrOfficer()) {
            return;
        }
        Long currentCustomerId = SecurityUtils.currentCustomerId();
        if (currentCustomerId == null || !currentCustomerId.equals(tx.getCustomerId())) {
            throw new UnauthorizedException("Access denied to transaction " + tx.getTransactionRef());
        }
    }
}
