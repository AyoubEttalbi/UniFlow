package com.uniflow.shared.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateSemesterRequest(
        @Min(value = 1, message = "number must be at least 1")
        @Max(value = 6, message = "number must be at most 6")
        int number,

        @NotNull(message = "startsOn must not be null")
        LocalDate startsOn,

        @NotNull(message = "endsOn must not be null")
        LocalDate endsOn,

        boolean isCurrent
) {
}
