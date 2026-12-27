package com.bfsi.banking.common.security;

import io.jsonwebtoken.Claims;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

/**
 * Helper to extract authenticated user metadata from the JWT SecurityContext.
 */
public final class SecurityUtils {
    private SecurityUtils() {}

    public static String currentUserEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? String.valueOf(auth.getPrincipal()) : null;
    }

    public static Long currentCustomerId() {
        Claims claims = currentClaims();
        if (claims == null || claims.get("customerId") == null) {
            return null;
        }
        return ((Number) claims.get("customerId")).longValue();
    }

    public static Long currentUserId() {
        Claims claims = currentClaims();
        if (claims == null || claims.get("userId") == null) {
            return null;
        }
        return ((Number) claims.get("userId")).longValue();
    }

    public static boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(role));
    }

    public static boolean isAdminOrOfficer() {
        return hasRole(Role.ROLE_ADMIN.name()) || hasRole(Role.ROLE_LOAN_OFFICER.name());
    }

    private static Claims currentClaims() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getCredentials() instanceof Claims claims) {
            return claims;
        }
        return null;
    }
}
