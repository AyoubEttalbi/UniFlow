package com.uniflow.shared.dto;

import java.time.LocalDate;
import java.util.UUID;

public record AcademicYearResponse(
        UUID id,
        UUID schoolId,
        String label,
        LocalDate startsOn,
        LocalDate endsOn,
        boolean isCurrent
) {
}
