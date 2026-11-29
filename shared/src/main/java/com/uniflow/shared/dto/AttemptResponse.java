package com.uniflow.shared.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AttemptResponse(
        UUID id,
        UUID quizId,
        String status,
        Instant startedAt,
        List<QuizQuestionResponse> questions
) {
    public AttemptResponse {
        questions = questions == null ? List.of() : List.copyOf(questions);
    }
}
