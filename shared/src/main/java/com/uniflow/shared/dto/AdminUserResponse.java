package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** A user as seen by a school administrator. */
public record AdminUserResponse(
        UUID id,
        String email,
        String firstName,
        String lastName,
        Set<String> roles,
        String status,
        Instant lastLoginAt,
        Instant createdAt
) {
    public AdminUserResponse {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }
}
