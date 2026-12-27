package com.bfsi.banking.customer.repository;

import com.bfsi.banking.customer.entity.KycDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KycDocumentRepository extends JpaRepository<KycDocument, Long> {
    List<KycDocument> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
