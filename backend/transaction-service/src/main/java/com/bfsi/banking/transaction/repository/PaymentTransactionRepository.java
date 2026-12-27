package com.bfsi.banking.transaction.repository;

import com.bfsi.banking.transaction.entity.PaymentTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByTransactionRef(String transactionRef);
    long countByStatus(PaymentTransaction.TransactionStatus status);
    long countByPaymentRail(PaymentTransaction.PaymentRail paymentRail);

    @Query("""
           SELECT t FROM PaymentTransaction t
           WHERE (:customerId IS NULL OR t.customerId = :customerId)
             AND (:rail IS NULL OR t.paymentRail = :rail)
             AND (:status IS NULL OR t.status = :status)
             AND (LOWER(t.transactionRef) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(t.sourceAccountNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(t.destinationAccountNumber) LIKE LOWER(CONCAT('%', :search, '%')))
           """)
    Page<PaymentTransaction> searchTransactions(
            @Param("customerId") Long customerId,
            @Param("rail") PaymentTransaction.PaymentRail rail,
            @Param("status") PaymentTransaction.TransactionStatus status,
            @Param("search") String search,
            Pageable pageable);
}
