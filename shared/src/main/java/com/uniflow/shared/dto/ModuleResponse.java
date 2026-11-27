package com.uniflow.shared.dto;

import java.util.UUID;

public record ModuleResponse(
        UUID id,
        UUID schoolId,
        UUID semesterId,
        String code,
        String name,
        String description,
        int credits,
        UUID teacherId,
        String teacherName,
        String status
) {
}
