package com.uniflow.shared.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateModuleRequest(
        @NotBlank(message = "code must not be blank")
        String code,

        @NotBlank(message = "name must not be blank")
        String name,

        String description,

        @Min(value = 0, message = "credits must be at least 0")
        @Max(value = 30, message = "credits must be at most 30")
        int credits,

        @NotNull(message = "teacherId must not be null")
        UUID teacherId
) {
}
