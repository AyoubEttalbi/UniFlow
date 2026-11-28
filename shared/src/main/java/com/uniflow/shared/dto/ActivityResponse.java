package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ActivityResponse(
        UUID id,
        UUID schoolId,
        UUID moduleId,
        String moduleCode,
        String moduleName,
        String type,
        String title,
        String description,
        Instant startsAt,
        Instant dueAt,
        BigDecimal estimatedHours,
        BigDecimal weight,
        Integer manualPriority,
        String status,
        boolean allowStudentGroups,
        Integer maxGroupSize,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt,
        String completionStatus,
        BigDecimal remainingHours,
        List<AttachmentResponse> attachments
) {
    public ActivityResponse {
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
    }
}
