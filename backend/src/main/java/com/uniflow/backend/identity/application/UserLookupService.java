package com.uniflow.backend.identity.application;

import com.uniflow.shared.dto.UserSummary;

import java.util.Optional;
import java.util.UUID;

public interface UserLookupService {
    Optional<UserSummary> findUserById(UUID userId);
    boolean hasRole(UUID userId, String roleCode);
}
