package com.bfsi.banking.customer;

import com.bfsi.banking.common.exception.BusinessRuleException;
import com.bfsi.banking.common.security.JwtTokenProvider;
import com.bfsi.banking.customer.dto.AuthDtos;
import com.bfsi.banking.customer.entity.CustomerProfile;
import com.bfsi.banking.customer.entity.UserAccount;
import com.bfsi.banking.customer.repository.CustomerProfileRepository;
import com.bfsi.banking.customer.repository.UserAccountRepository;
import com.bfsi.banking.customer.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserAccountRepository userRepo;
    @Mock
    private CustomerProfileRepository profileRepo;

    private AuthService authService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        JwtTokenProvider jwtProvider = new JwtTokenProvider(
                "BfsiEnterpriseBankingSuperSecretKeyForJwtSigning2026!", 3600000);
        authService = new AuthService(userRepo, profileRepo, passwordEncoder, jwtProvider);
    }

    @Test
    void registerShouldCreateCustomerAndReturnJwt() {
        AuthDtos.RegisterRequest req = new AuthDtos.RegisterRequest();
        req.setFullName("Aarav Mehta");
        req.setEmail("aarav@example.com");
        req.setPassword("Secure@123");
        req.setPhone("+919876543210");
        req.setAnnualIncome(new BigDecimal("1200000"));

        when(userRepo.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(userRepo.save(any(UserAccount.class))).thenAnswer(inv -> {
            UserAccount u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(profileRepo.save(any(CustomerProfile.class))).thenAnswer(inv -> {
            CustomerProfile p = inv.getArgument(0);
            p.setId(20L);
            return p;
        });

        AuthDtos.AuthResponse res = authService.register(req);

        assertThat(res.getToken()).isNotBlank();
        assertThat(res.getCustomerId()).isEqualTo(20L);
        assertThat(res.getRole()).isEqualTo("ROLE_CUSTOMER");
    }

    @Test
    void registerShouldRejectDuplicateEmail() {
        AuthDtos.RegisterRequest req = new AuthDtos.RegisterRequest();
        req.setEmail("dup@example.com");
        when(userRepo.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already exists");
    }
}
