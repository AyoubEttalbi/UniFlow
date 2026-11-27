package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.UUID;

public record EnrollmentResponse(
        UUID id,
        UUID moduleId,
        UUID studentId,
        String studentEmail,
        String studentName,
        String status,
        Instant enrolledAt
) {
}
