package com.bfsi.banking.customer.service;

import com.bfsi.banking.common.exception.BusinessRuleException;
import com.bfsi.banking.common.exception.UnauthorizedException;
import com.bfsi.banking.common.security.JwtTokenProvider;
import com.bfsi.banking.common.security.Role;
import com.bfsi.banking.common.security.SecurityUtils;
import com.bfsi.banking.customer.dto.AuthDtos;
import com.bfsi.banking.customer.entity.CustomerProfile;
import com.bfsi.banking.customer.entity.UserAccount;
import com.bfsi.banking.customer.repository.CustomerProfileRepository;
import com.bfsi.banking.customer.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final CustomerProfileRepository customerProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(request.getEmail())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!user.isActive() || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        CustomerProfile profile = customerProfileRepository.findByUserId(user.getId()).orElse(null);
        Long customerId = profile != null ? profile.getId() : null;
        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole().name(), customerId);

        log.info("User logged in: {} with role {}", user.getEmail(), user.getRole());
        return AuthDtos.AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .customerId(customerId)
                .email(user.getEmail())
                .fullName(profile != null ? profile.getFullName() : user.getRole().name())
                .role(user.getRole().name())
                .kycStatus(profile != null ? profile.getKycStatus().name() : "VERIFIED")
                .onboardingStatus(profile != null ? profile.getOnboardingStatus().name() : "APPROVED")
                .build();
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        if (userAccountRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new BusinessRuleException("EMAIL_EXISTS", "An account with this email already exists");
        }

        UserAccount user = userAccountRepository.save(UserAccount.builder()
                .email(request.getEmail().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(Role.ROLE_CUSTOMER)
                .active(true)
                .build());

        String cif = "CIF" + ThreadLocalRandom.current().nextInt(10000000, 99999999);
        CustomerProfile profile = customerProfileRepository.save(CustomerProfile.builder()
                .userId(user.getId())
                .cifNumber(cif)
                .fullName(request.getFullName())
                .email(user.getEmail())
                .phone(request.getPhone())
                .dateOfBirth(request.getDateOfBirth())
                .panNumber(request.getPanNumber())
                .address(request.getAddress())
                .employmentType(request.getEmploymentType())
                .annualIncome(request.getAnnualIncome())
                .creditScore(720)
                .kycStatus(CustomerProfile.KycStatus.PENDING)
                .onboardingStatus(CustomerProfile.OnboardingStatus.PENDING_APPROVAL)
                .build());

        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole().name(), profile.getId());
        log.info("Registered new customer {} with CIF {}", user.getEmail(), cif);

        return AuthDtos.AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .customerId(profile.getId())
                .email(user.getEmail())
                .fullName(profile.getFullName())
                .role(user.getRole().name())
                .kycStatus(profile.getKycStatus().name())
                .onboardingStatus(profile.getOnboardingStatus().name())
                .build();
    }

    public AuthDtos.AuthResponse currentUser() {
        String email = SecurityUtils.currentUserEmail();
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException("User session not found"));
        CustomerProfile profile = customerProfileRepository.findByUserId(user.getId()).orElse(null);

        return AuthDtos.AuthResponse.builder()
                .userId(user.getId())
                .customerId(profile != null ? profile.getId() : null)
                .email(user.getEmail())
                .fullName(profile != null ? profile.getFullName() : user.getRole().name())
                .role(user.getRole().name())
                .kycStatus(profile != null ? profile.getKycStatus().name() : "VERIFIED")
                .onboardingStatus(profile != null ? profile.getOnboardingStatus().name() : "APPROVED")
                .build();
    }
}
