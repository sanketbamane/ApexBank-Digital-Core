package com.bfsi.banking.account.repository;

import com.bfsi.banking.account.entity.AccountLedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountLedgerRepository extends JpaRepository<AccountLedgerEntry, Long> {

    @Query("""
           SELECT e FROM AccountLedgerEntry e
           WHERE e.accountNumber = :accountNumber
             AND (:entryType IS NULL OR e.entryType = :entryType)
             AND (LOWER(e.transactionRef) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(e.description) LIKE LOWER(CONCAT('%', :search, '%')))
           """)
    Page<AccountLedgerEntry> searchLedger(@Param("accountNumber") String accountNumber,
                                          @Param("entryType") String entryType,
                                          @Param("search") String search,
                                          Pageable pageable);
}
