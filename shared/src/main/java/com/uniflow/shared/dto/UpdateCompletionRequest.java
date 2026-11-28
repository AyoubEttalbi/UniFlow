package com.uniflow.shared.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record UpdateCompletionRequest(
        @NotBlank
        @Pattern(regexp = "NOT_STARTED|IN_PROGRESS|COMPLETED", message = "must be one of NOT_STARTED, IN_PROGRESS, COMPLETED")
        String status,
        @DecimalMin("0.0")
        @DecimalMax("999.99")
        @Digits(integer = 3, fraction = 2)
        BigDecimal remainingHours
) {
}
