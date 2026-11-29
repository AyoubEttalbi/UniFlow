package com.uniflow.backend.exam.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.exam.domain.ReviewCard;
import com.uniflow.backend.exam.domain.Sm2Scheduler;
import com.uniflow.backend.exam.domain.StudyActivityType;
import com.uniflow.backend.exam.domain.StudySession;
import com.uniflow.backend.exam.infrastructure.ReviewCardRepository;
import com.uniflow.backend.exam.infrastructure.StudySessionRepository;
import com.uniflow.shared.dto.ReviewCardResponse;
import com.uniflow.shared.dto.CardReviewRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ReviewService {

    private final ReviewCardRepository reviewCardRepository;
    private final StudySessionRepository studySessionRepository;
    private final AcademicCatalog academicCatalog;
    private final Clock clock;

    public ReviewService(ReviewCardRepository reviewCardRepository,
                         StudySessionRepository studySessionRepository,
                         AcademicCatalog academicCatalog,
                         Clock clock) {
        this.reviewCardRepository = reviewCardRepository;
        this.studySessionRepository = studySessionRepository;
        this.academicCatalog = academicCatalog;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ReviewCardResponse> dueCards(SecurityPrincipal principal, UUID moduleId, int limit) {
        requireStudent(principal, moduleId);
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        return reviewCardRepository
                .findAllByStudentIdAndModuleIdAndDueAtBeforeOrderByDueAtAsc(
                        principal.userId(), moduleId, clock.instant())
                .stream().limit(safeLimit).map(this::toResponse).toList();
    }

    @Transactional
    public ReviewCardResponse review(SecurityPrincipal principal, UUID cardId, CardReviewRequest request) {
        ReviewCard card = reviewCardRepository.findById(cardId)
                .orElseThrow(() -> ApiException.notFound("CARD_NOT_FOUND", "Review card not found"));
        if (!card.getStudentId().equals(principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot review this card");
        }
        requireStudent(principal, card.getModuleId());
        Instant now = clock.instant();
        Sm2Scheduler.Result result = new Sm2Scheduler().review(
                card.getEaseFactor(), card.getIntervalDays(), card.getRepetitions(), card.getLapses(),
                request.quality(), now);
        card.apply(result.easeFactor(), result.intervalDays(), result.repetitions(), result.lapses(),
                result.dueAt(), result.lastReviewedAt());
        reviewCardRepository.saveAndFlush(card);
        studySessionRepository.save(new StudySession(
                principal.userId(), card.getModuleId(), StudyActivityType.FLASHCARD, card.getSourceId(),
                now.minusSeconds(60), now, 1));
        return toResponse(card);
    }

    private void requireStudent(SecurityPrincipal principal, UUID moduleId) {
        var module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!module.schoolId().equals(principal.schoolId()) || !principal.hasRole("STUDENT")
                || !academicCatalog.isStudentEnrolled(moduleId, principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You are not enrolled in this module");
        }
    }

    private ReviewCardResponse toResponse(ReviewCard card) {
        return new ReviewCardResponse(card.getId(), card.getSourceId(), card.getConcept(), card.getEaseFactor(),
                card.getIntervalDays(), card.getRepetitions(), card.getDueAt());
    }
}
