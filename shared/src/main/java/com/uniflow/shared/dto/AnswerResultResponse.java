package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AnswerResultResponse(
        UUID questionId,
        boolean correct,
        BigDecimal pointsAwarded,
        String feedback,
        Integer sourcePage,
        String concept
) {
}
