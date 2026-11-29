package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record InactiveStudentResponse(UUID studentId, Instant lastActivityAt, long daysInactive) {
}
