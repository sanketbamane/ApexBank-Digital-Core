package com.bfsi.banking.loan.repository;

import com.bfsi.banking.loan.entity.LoanRepaymentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanRepaymentRepository extends JpaRepository<LoanRepaymentSchedule, Long> {
    List<LoanRepaymentSchedule> findByLoanIdOrderByInstallmentNumberAsc(Long loanId);
    long countByLoanIdAndStatusNot(Long loanId, String status);
}
