package com.uniflow.backend.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<SecurityPrincipal> currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SecurityPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }

    public static SecurityPrincipal requirePrincipal() {
        return currentPrincipal()
                .orElseThrow(() -> new IllegalStateException("Authenticated principal is required"));
    }

    public static UUID requireSchoolId() {
        return requirePrincipal().schoolId();
    }

    public static UUID requireUserId() {
        return requirePrincipal().userId();
    }
}
