package com.uniflow.shared.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record QuizRequest(
        @NotBlank String title,
        String difficulty,
        @Min(1) @Max(20) int questionCount
) {
}
