package com.uniflow.shared.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record CardReviewRequest(@Min(0) @Max(5) int quality) {
}
