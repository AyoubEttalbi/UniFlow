package com.uniflow.shared.dto;

import java.util.Set;
import java.util.UUID;

public record UserSummary(
        UUID id,
        UUID schoolId,
        String email,
        String firstName,
        String lastName,
        Set<String> roles
) {
    public UserSummary {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }
}
