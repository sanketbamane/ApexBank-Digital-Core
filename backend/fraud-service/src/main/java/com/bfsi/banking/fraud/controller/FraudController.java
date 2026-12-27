package com.bfsi.banking.fraud.controller;

import com.bfsi.banking.common.dto.ApiResponse;
import com.bfsi.banking.common.dto.PageResponse;
import com.bfsi.banking.fraud.entity.FraudAlert;
import com.bfsi.banking.fraud.service.FraudDetectionService;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/fraud")
@RequiredArgsConstructor
public class FraudController {

    private final FraudDetectionService fraudService;

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<PageResponse<FraudAlert>>> listAlerts(
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(ApiResponse.ok(
                fraudService.listAlerts(riskLevel, status, search, page, size, sortBy, sortDir)));
    }

    @PatchMapping("/alerts/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<FraudAlert>> resolveAlert(
            @PathVariable Long id,
            @RequestBody ResolveAlertRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Fraud alert updated",
                fraudService.resolveAlert(id, req.getStatus(), req.getRemarks())));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'LOAN_OFFICER')")
    public ResponseEntity<ApiResponse<FraudDetectionService.FraudStatsResponse>> stats() {
        return ResponseEntity.ok(ApiResponse.ok(fraudService.getStats()));
    }

    @Data
    public static class ResolveAlertRequest {
        @NotBlank
        private String status;
        private String remarks;
    }
}
