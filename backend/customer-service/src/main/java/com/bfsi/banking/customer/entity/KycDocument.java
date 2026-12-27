package com.bfsi.banking.customer.entity;

import com.bfsi.banking.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "kyc_documents")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KycDocument extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(nullable = false, length = 30)
    private String documentType; // PAN, AADHAAR, PASSPORT, INCOME_PROOF

    @Column(nullable = false, length = 60)
    private String documentNumber;

    @Column(nullable = false, length = 200)
    private String fileName;

    @Column(length = 100)
    private String contentType;

    private long fileSize;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String verificationStatus = "PENDING"; // PENDING, VERIFIED, REJECTED

    private String remarks;
}
