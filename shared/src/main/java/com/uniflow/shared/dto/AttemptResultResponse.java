package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AttemptResultResponse(
        UUID attemptId,
        BigDecimal score,
        BigDecimal maxScore,
        List<AnswerResultResponse> answers
) {
    public AttemptResultResponse {
        answers = answers == null ? List.of() : List.copyOf(answers);
    }
}
