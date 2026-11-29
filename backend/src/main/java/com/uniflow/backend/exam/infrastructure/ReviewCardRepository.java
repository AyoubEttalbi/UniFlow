package com.uniflow.backend.exam.infrastructure;

import com.uniflow.backend.exam.domain.ReviewCard;
import com.uniflow.backend.exam.domain.ReviewSourceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewCardRepository extends JpaRepository<ReviewCard, UUID> {

    List<ReviewCard> findAllByStudentIdAndModuleIdAndDueAtBeforeOrderByDueAtAsc(
            UUID studentId, UUID moduleId, Instant now);

    List<ReviewCard> findAllByStudentIdAndModuleId(UUID studentId, UUID moduleId);

    Optional<ReviewCard> findByStudentIdAndSourceTypeAndSourceId(
            UUID studentId, ReviewSourceType sourceType, UUID sourceId);

    List<ReviewCard> findAllByStudentIdAndLastReviewedAtAfter(UUID studentId, Instant since);
}
