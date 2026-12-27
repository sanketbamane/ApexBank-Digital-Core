package com.bfsi.banking.customer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

public class AuthDtos {

    @Data
    public static class LoginRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @NotBlank(message = "Password is required")
        private String password;
    }

    @Data
    public static class RegisterRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        private String password;

        @NotBlank(message = "Phone number is required")
        private String phone;

        private LocalDate dateOfBirth;
        private String panNumber;
        private String address;
        private String employmentType;
        private BigDecimal annualIncome;
    }

    @Data
    @lombok.Builder
    public static class AuthResponse {
        private String token;
        private Long userId;
        private Long customerId;
        private String email;
        private String fullName;
        private String role;
        private String kycStatus;
        private String onboardingStatus;
    }
}
