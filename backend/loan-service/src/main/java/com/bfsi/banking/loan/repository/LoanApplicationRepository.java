package com.bfsi.banking.loan.repository;

import com.bfsi.banking.loan.entity.LoanApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    long countByStatus(LoanApplication.LoanStatus status);

    @Query("""
           SELECT l FROM LoanApplication l
           WHERE (:customerId IS NULL OR l.customerId = :customerId)
             AND (:loanType IS NULL OR l.loanType = :loanType)
             AND (:status IS NULL OR l.status = :status)
           """)
    Page<LoanApplication> searchLoans(@Param("customerId") Long customerId,
                                      @Param("loanType") LoanApplication.LoanType loanType,
                                      @Param("status") LoanApplication.LoanStatus status,
                                      Pageable pageable);
}
