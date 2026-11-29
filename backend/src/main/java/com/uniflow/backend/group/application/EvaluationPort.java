package com.uniflow.backend.group.application;

import com.uniflow.shared.dto.EvaluationResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface EvaluationPort {

    void recordSubmissionReview(UUID submissionId, UUID groupId, UUID evaluatorId,
                                BigDecimal score, BigDecimal maxScore, String feedback, Instant now);

    List<EvaluationResponse> history(UUID submissionId);

    List<PeerScore> peerScores(UUID groupId);

    List<TeacherScore> teacherScores(UUID groupId, Map<UUID, UUID> submissionToMember);

    record PeerScore(UUID reviewerMemberId, UUID revieweeMemberId, BigDecimal score) {
    }

    record TeacherScore(UUID memberId, BigDecimal score, BigDecimal maxScore) {
    }
}
