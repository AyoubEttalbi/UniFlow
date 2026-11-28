package com.uniflow.backend.academic.application;

import java.util.UUID;

public record ModuleInfo(
        UUID id,
        UUID schoolId,
        UUID semesterId,
        String code,
        String name,
        UUID teacherId
) {
}
