package com.uniflow.shared.dto;

import java.time.LocalDate;
import java.util.UUID;

public record SemesterResponse(
        UUID id,
        UUID academicYearId,
        int number,
        LocalDate startsOn,
        LocalDate endsOn,
        boolean isCurrent
) {
}
