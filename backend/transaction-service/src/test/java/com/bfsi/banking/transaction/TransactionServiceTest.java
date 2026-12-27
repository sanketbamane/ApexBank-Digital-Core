package com.bfsi.banking.transaction;

import com.bfsi.banking.common.exception.BusinessRuleException;
import com.bfsi.banking.transaction.dto.TransactionDtos;
import com.bfsi.banking.transaction.entity.PaymentTransaction;
import com.bfsi.banking.transaction.repository.PaymentTransactionRepository;
import com.bfsi.banking.transaction.service.TransactionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private PaymentTransactionRepository txRepository;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private TransactionService transactionService;

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rtgsShouldRejectAmountBelowTwoLakhs() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@apexbank.com", null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

        TransactionDtos.InitiateTransactionRequest req = new TransactionDtos.InitiateTransactionRequest();
        req.setCustomerId(1L);
        req.setSourceAccountNumber("100100000001");
        req.setDestinationAccountNumber("200100000002");
        req.setDestinationIfsc("HDFC0000240");
        req.setBeneficiaryName("Vendor");
        req.setPaymentRail(PaymentTransaction.PaymentRail.RTGS);
        req.setAmount(new BigDecimal("150000.00"));

        assertThatThrownBy(() -> transactionService.initiateTransaction(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("RTGS requires a minimum");
    }

    @Test
    void impsShouldRejectAmountAboveFiveLakhs() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@apexbank.com", null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

        TransactionDtos.InitiateTransactionRequest req = new TransactionDtos.InitiateTransactionRequest();
        req.setCustomerId(1L);
        req.setSourceAccountNumber("100100000001");
        req.setDestinationAccountNumber("200100000002");
        req.setDestinationIfsc("HDFC0000240");
        req.setBeneficiaryName("Vendor");
        req.setPaymentRail(PaymentTransaction.PaymentRail.IMPS);
        req.setAmount(new BigDecimal("600000.00"));

        assertThatThrownBy(() -> transactionService.initiateTransaction(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("IMPS maximum");
    }
}
