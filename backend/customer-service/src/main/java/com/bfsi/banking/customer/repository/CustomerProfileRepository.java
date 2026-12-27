package com.bfsi.banking.customer.repository;

import com.bfsi.banking.customer.entity.CustomerProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {
    Optional<CustomerProfile> findByUserId(Long userId);
    Optional<CustomerProfile> findByEmailIgnoreCase(String email);
    long countByKycStatus(CustomerProfile.KycStatus kycStatus);
    long countByOnboardingStatus(CustomerProfile.OnboardingStatus onboardingStatus);

    @Query("""
           SELECT c FROM CustomerProfile c
           WHERE (LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(c.cifNumber) LIKE LOWER(CONCAT('%', :search, '%')))
             AND (:kycStatus IS NULL OR c.kycStatus = :kycStatus)
           """)
    Page<CustomerProfile> searchCustomers(@Param("search") String search,
                                          @Param("kycStatus") CustomerProfile.KycStatus kycStatus,
                                          Pageable pageable);
}
