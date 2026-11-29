package com.uniflow.backend.evaluation.infrastructure;

import com.uniflow.backend.evaluation.domain.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EvaluationRepository extends JpaRepository<Evaluation, UUID> {

    List<Evaluation> findAllBySubmissionIdOrderByEvaluatedAtAsc(UUID submissionId);

    List<Evaluation> findAllByGroupIdOrderByEvaluatedAtDesc(UUID groupId);

    List<Evaluation> findAllByMemberIdOrderByEvaluatedAtDesc(UUID memberId);

    Optional<Evaluation> findFirstByGroupIdAndMemberIdAndEvaluatorIdOrderByEvaluatedAtDesc(
            UUID groupId, UUID memberId, UUID evaluatorId);
}
