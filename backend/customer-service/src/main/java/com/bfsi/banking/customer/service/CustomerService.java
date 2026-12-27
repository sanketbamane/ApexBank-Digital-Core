package com.bfsi.banking.customer.service;

import com.bfsi.banking.common.dto.PageResponse;
import com.bfsi.banking.common.exception.BusinessRuleException;
import com.bfsi.banking.common.exception.ResourceNotFoundException;
import com.bfsi.banking.common.exception.UnauthorizedException;
import com.bfsi.banking.common.security.SecurityUtils;
import com.bfsi.banking.customer.dto.CustomerDtos;
import com.bfsi.banking.customer.entity.CustomerProfile;
import com.bfsi.banking.customer.entity.KycDocument;
import com.bfsi.banking.customer.repository.CustomerProfileRepository;
import com.bfsi.banking.customer.repository.KycDocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerProfileRepository customerRepository;
    private final KycDocumentRepository kycDocumentRepository;

    public PageResponse<CustomerDtos.CustomerDetailResponse> listCustomers(
            String search, String kycStatus, int page, int size, String sortBy, String sortDir) {
        Sort sort = "desc".equalsIgnoreCase(sortDir)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        CustomerProfile.KycStatus statusFilter = null;
        if (kycStatus != null && !kycStatus.isBlank() && !"ALL".equalsIgnoreCase(kycStatus)) {
            statusFilter = CustomerProfile.KycStatus.valueOf(kycStatus.toUpperCase());
        }
        Page<CustomerProfile> result = customerRepository.searchCustomers(
                search == null || search.isBlank() ? "" : search.trim(),
                statusFilter,
                PageRequest.of(page, size, sort)
        );
        return PageResponse.<CustomerDtos.CustomerDetailResponse>builder()
                .content(result.getContent().stream().map(c -> toDetail(c, List.of())).toList())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .last(result.isLast())
                .build();
    }

    public CustomerDtos.CustomerDetailResponse getCustomer(Long id) {
        enforceAccess(id);
        CustomerProfile profile = findOrThrow(id);
        List<KycDocument> docs = kycDocumentRepository.findByCustomerIdOrderByCreatedAtDesc(id);
        return toDetail(profile, docs);
    }

    @Transactional
    public CustomerDtos.CustomerDetailResponse updateProfile(Long id, CustomerDtos.UpdateProfileRequest req) {
        enforceAccess(id);
        CustomerProfile profile = findOrThrow(id);
        profile.setFullName(req.getFullName());
        profile.setPhone(req.getPhone());
        profile.setDateOfBirth(req.getDateOfBirth());
        profile.setPanNumber(req.getPanNumber());
        profile.setAadhaarLast4(req.getAadhaarLast4());
        profile.setAddress(req.getAddress());
        profile.setEmploymentType(req.getEmploymentType());
        profile.setAnnualIncome(req.getAnnualIncome());
        customerRepository.save(profile);
        return toDetail(profile, kycDocumentRepository.findByCustomerIdOrderByCreatedAtDesc(id));
    }

    @Transactional
    public KycDocument uploadKycDocument(Long customerId, String documentType, String documentNumber, MultipartFile file) {
        enforceAccess(customerId);
        CustomerProfile profile = findOrThrow(customerId);

        KycDocument doc = kycDocumentRepository.save(KycDocument.builder()
                .customerId(customerId)
                .documentType(documentType.toUpperCase())
                .documentNumber(documentNumber)
                .fileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.pdf")
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .verificationStatus("PENDING")
                .build());

        if (profile.getKycStatus() == CustomerProfile.KycStatus.PENDING
                || profile.getKycStatus() == CustomerProfile.KycStatus.REJECTED) {
            profile.setKycStatus(CustomerProfile.KycStatus.SUBMITTED);
            customerRepository.save(profile);
        }
        log.info("KYC document {} uploaded for customer {}", documentType, customerId);
        return doc;
    }

    @Transactional
    public CustomerDtos.CustomerDetailResponse verifyKyc(Long customerId, CustomerDtos.ApprovalDecisionRequest req) {
        CustomerProfile profile = findOrThrow(customerId);
        CustomerProfile.KycStatus targetStatus = CustomerProfile.KycStatus.valueOf(req.getStatus().toUpperCase());
        if (targetStatus != CustomerProfile.KycStatus.VERIFIED && targetStatus != CustomerProfile.KycStatus.REJECTED) {
            throw new BusinessRuleException("INVALID_KYC_STATUS", "KYC decision must be VERIFIED or REJECTED");
        }
        profile.setKycStatus(targetStatus);
        profile.setReviewRemarks(req.getRemarks());
        customerRepository.save(profile);

        List<KycDocument> docs = kycDocumentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        docs.forEach(d -> {
            d.setVerificationStatus(targetStatus.name());
            d.setRemarks(req.getRemarks());
        });
        kycDocumentRepository.saveAll(docs);

        log.info("KYC {} for customer {} by {}", targetStatus, customerId, SecurityUtils.currentUserEmail());
        return toDetail(profile, docs);
    }

    @Transactional
    public CustomerDtos.CustomerDetailResponse decideOnboarding(Long customerId, CustomerDtos.ApprovalDecisionRequest req) {
        CustomerProfile profile = findOrThrow(customerId);
        CustomerProfile.OnboardingStatus decision = CustomerProfile.OnboardingStatus.valueOf(req.getStatus().toUpperCase());
        if (decision == CustomerProfile.OnboardingStatus.APPROVED
                && profile.getKycStatus() != CustomerProfile.KycStatus.VERIFIED) {
            throw new BusinessRuleException("KYC_REQUIRED", "Customer KYC must be VERIFIED before onboarding approval");
        }
        profile.setOnboardingStatus(decision);
        profile.setReviewRemarks(req.getRemarks());
        customerRepository.save(profile);
        log.info("Onboarding {} for customer {}", decision, customerId);
        return toDetail(profile, kycDocumentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId));
    }

    public CustomerDtos.CustomerStatsResponse getStats() {
        return CustomerDtos.CustomerStatsResponse.builder()
                .totalCustomers(customerRepository.count())
                .kycVerifiedCount(customerRepository.countByKycStatus(CustomerProfile.KycStatus.VERIFIED))
                .kycPendingCount(customerRepository.countByKycStatus(CustomerProfile.KycStatus.PENDING)
                        + customerRepository.countByKycStatus(CustomerProfile.KycStatus.SUBMITTED))
                .onboardingPendingCount(customerRepository.countByOnboardingStatus(CustomerProfile.OnboardingStatus.PENDING_APPROVAL))
                .onboardingApprovedCount(customerRepository.countByOnboardingStatus(CustomerProfile.OnboardingStatus.APPROVED))
                .build();
    }

    private CustomerProfile findOrThrow(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    private void enforceAccess(Long targetCustomerId) {
        if (SecurityUtils.isAdminOrOfficer()) {
            return;
        }
        Long currentCustomerId = SecurityUtils.currentCustomerId();
        if (currentCustomerId == null || !currentCustomerId.equals(targetCustomerId)) {
            throw new UnauthorizedException("You can only access your own customer profile");
        }
    }

    private CustomerDtos.CustomerDetailResponse toDetail(CustomerProfile c, List<KycDocument> docs) {
        return CustomerDtos.CustomerDetailResponse.builder()
                .id(c.getId())
                .userId(c.getUserId())
                .cifNumber(c.getCifNumber())
                .fullName(c.getFullName())
                .email(c.getEmail())
                .phone(c.getPhone())
                .dateOfBirth(c.getDateOfBirth())
                .panNumber(c.getPanNumber())
                .aadhaarLast4(c.getAadhaarLast4())
                .address(c.getAddress())
                .employmentType(c.getEmploymentType())
                .annualIncome(c.getAnnualIncome())
                .creditScore(c.getCreditScore())
                .kycStatus(c.getKycStatus())
                .onboardingStatus(c.getOnboardingStatus())
                .reviewRemarks(c.getReviewRemarks())
                .createdAt(c.getCreatedAt())
                .kycDocuments(docs)
                .build();
    }
}
