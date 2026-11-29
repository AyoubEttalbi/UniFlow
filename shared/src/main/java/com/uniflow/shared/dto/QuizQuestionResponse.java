package com.uniflow.shared.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record QuizQuestionResponse(
        UUID id,
        String type,
        String prompt,
        List<String> options,
        BigDecimal points,
        Integer sourcePage,
        String concept,
        int position
) {
    public QuizQuestionResponse {
        options = options == null ? List.of() : List.copyOf(options);
    }
}
