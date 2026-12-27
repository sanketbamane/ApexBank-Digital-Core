package com.bfsi.banking.customer.controller;

import com.bfsi.banking.common.dto.ApiResponse;
import com.bfsi.banking.common.dto.PageResponse;
import com.bfsi.banking.customer.dto.CustomerDtos;
import com.bfsi.banking.customer.entity.KycDocument;
import com.bfsi.banking.customer.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<PageResponse<CustomerDtos.CustomerDetailResponse>>> listCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String kycStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(ApiResponse.ok(
                customerService.listCustomers(search, kycStatus, page, size, sortBy, sortDir)));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerStatsResponse>> getStats() {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getStats()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerDetailResponse>> getCustomer(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getCustomer(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerDetailResponse>> updateProfile(
            @PathVariable Long id,
            @Valid @RequestBody CustomerDtos.UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", customerService.updateProfile(id, request)));
    }

    @PostMapping(value = "/{id}/kyc-documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<KycDocument>> uploadKyc(
            @PathVariable Long id,
            @RequestParam String documentType,
            @RequestParam String documentNumber,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.ok("KYC document uploaded",
                customerService.uploadKycDocument(id, documentType, documentNumber, file)));
    }

    @PatchMapping("/{id}/kyc-verify")
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerDetailResponse>> verifyKyc(
            @PathVariable Long id,
            @Valid @RequestBody CustomerDtos.ApprovalDecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("KYC status updated", customerService.verifyKyc(id, request)));
    }

    @PatchMapping("/{id}/onboarding")
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerDetailResponse>> decideOnboarding(
            @PathVariable Long id,
            @Valid @RequestBody CustomerDtos.ApprovalDecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Onboarding status updated", customerService.decideOnboarding(id, request)));
    }
}
