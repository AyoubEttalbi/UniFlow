package com.uniflow.backend.group.application;

import com.uniflow.shared.dto.EvaluationResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface EvaluationPort {

    void recordSubmissionReview(UUID submissionId, UUID groupId, UUID evaluatorId,
                                BigDecimal score, BigDecimal maxScore, String feedback, Instant now);

    List<EvaluationResponse> history(UUID submissionId);
}
