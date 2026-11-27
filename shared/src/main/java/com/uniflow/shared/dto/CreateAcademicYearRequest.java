package com.uniflow.shared.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateAcademicYearRequest(
        @NotBlank(message = "label must not be blank")
        String label,

        @NotNull(message = "startsOn must not be null")
        LocalDate startsOn,

        @NotNull(message = "endsOn must not be null")
        LocalDate endsOn,

        boolean isCurrent
) {
}
