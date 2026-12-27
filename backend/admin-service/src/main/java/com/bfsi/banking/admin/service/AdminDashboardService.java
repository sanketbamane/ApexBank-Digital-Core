package com.bfsi.banking.admin.service;

import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final RestClient restClient;

    @Value("${services.customer-url:http://localhost:8081}")
    private String customerServiceUrl;

    @Value("${services.loan-url:http://localhost:8083}")
    private String loanServiceUrl;

    @Value("${services.transaction-url:http://localhost:8084}")
    private String transactionServiceUrl;

    @Value("${services.fraud-url:http://localhost:8085}")
    private String fraudServiceUrl;

    public DashboardSummary getDashboardSummary(String authHeader) {
        return DashboardSummary.builder()
                .customerStats(fetchStats(customerServiceUrl + "/api/v1/customers/stats", authHeader))
                .loanStats(fetchStats(loanServiceUrl + "/api/v1/loans/stats", authHeader))
                .transactionStats(fetchStats(transactionServiceUrl + "/api/v1/transactions/stats", authHeader))
                .fraudStats(fetchStats(fraudServiceUrl + "/api/v1/fraud/stats", authHeader))
                .build();
    }

    private Map<String, Object> fetchStats(String url, String authHeader) {
        try {
            Map<String, Object> body = restClient.get()
                    .uri(url)
                    .header(HttpHeaders.AUTHORIZATION, authHeader)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (body != null && body.get("data") instanceof Map<?, ?> dataMap) {
                @SuppressWarnings("unchecked")
                Map<String, Object> typed = (Map<String, Object>) dataMap;
                return typed;
            }
        } catch (Exception ex) {
            log.warn("Failed to fetch stats from {}: {}", url, ex.getMessage());
        }
        return Collections.emptyMap();
    }

    @Data
    @Builder
    public static class DashboardSummary {
        private Map<String, Object> customerStats;
        private Map<String, Object> loanStats;
        private Map<String, Object> transactionStats;
        private Map<String, Object> fraudStats;
    }
}
