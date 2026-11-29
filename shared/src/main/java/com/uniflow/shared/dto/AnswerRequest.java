package com.uniflow.shared.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AnswerRequest(@NotNull UUID questionId, String response) {
}
