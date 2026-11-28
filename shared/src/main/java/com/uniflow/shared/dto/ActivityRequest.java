package com.uniflow.shared.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public record ActivityRequest(
        @NotBlank
        @Pattern(regexp = "COURSE|TD|TP|PROJECT|EXAM", message = "must be one of COURSE, TD, TP, PROJECT, EXAM")
        String type,
        @NotBlank
        @Size(max = 200)
        String title,
        @Size(max = 20000)
        String description,
        Instant startsAt,
        Instant dueAt,
        @DecimalMin("0.0")
        @DecimalMax("999.99")
        @Digits(integer = 3, fraction = 2)
        BigDecimal estimatedHours,
        @DecimalMin("0.0")
        @DecimalMax("100.0")
        @Digits(integer = 3, fraction = 2)
        BigDecimal weight,
        @Min(1)
        @Max(5)
        Integer manualPriority,
        Boolean allowStudentGroups,
        @Min(1)
        @Max(100)
        Integer maxGroupSize
) {
}
