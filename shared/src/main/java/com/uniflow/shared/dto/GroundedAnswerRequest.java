package com.uniflow.shared.dto;

import jakarta.validation.constraints.NotBlank;

public record GroundedAnswerRequest(@NotBlank String question) {
}
