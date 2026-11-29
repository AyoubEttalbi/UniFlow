package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record GroupMemberResponse(UUID id, UUID studentId, String role, Instant joinedAt) {
}
