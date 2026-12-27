package com.bfsi.banking.fraud.repository;

import com.bfsi.banking.fraud.entity.FraudAlert;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {
    long countByStatus(FraudAlert.AlertStatus status);
    long countByRiskLevel(FraudAlert.RiskLevel riskLevel);

    @Query("""
           SELECT f FROM FraudAlert f
           WHERE (:riskLevel IS NULL OR f.riskLevel = :riskLevel)
             AND (:status IS NULL OR f.status = :status)
             AND (LOWER(f.alertCode) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(f.transactionRef) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(f.sourceAccountNumber) LIKE LOWER(CONCAT('%', :search, '%')))
           """)
    Page<FraudAlert> searchAlerts(@Param("riskLevel") FraudAlert.RiskLevel riskLevel,
                                  @Param("status") FraudAlert.AlertStatus status,
                                  @Param("search") String search,
                                  Pageable pageable);
}
