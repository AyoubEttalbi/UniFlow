package com.uniflow.backend.exam.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.exam.domain.AttemptStatus;
import com.uniflow.backend.exam.domain.ConceptMastery;
import com.uniflow.backend.exam.domain.QuizAttempt;
import com.uniflow.backend.exam.domain.ReadinessCalculator;
import com.uniflow.backend.exam.infrastructure.AnswerRepository;
import com.uniflow.backend.exam.infrastructure.ConceptMasteryRepository;
import com.uniflow.backend.exam.infrastructure.QuizAttemptRepository;
import com.uniflow.backend.exam.infrastructure.ReviewCardRepository;
import com.uniflow.backend.exam.infrastructure.StudySessionRepository;
import com.uniflow.shared.dto.ReadinessResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

@Service
public class ReadinessService {

    private static final BigDecimal WEAK_TOPIC_THRESHOLD = new BigDecimal("70");
    private static final int REVISION_TARGET = 20;

    private final AcademicCatalog academicCatalog;
    private final QuizAttemptRepository attemptRepository;
    private final AnswerRepository answerRepository;
    private final ConceptMasteryRepository masteryRepository;
    private final ReviewCardRepository reviewCardRepository;
    private final StudySessionRepository studySessionRepository;
    private final ReadinessCalculator calculator;
    private final Clock clock;

    public ReadinessService(
            AcademicCatalog academicCatalog,
            QuizAttemptRepository attemptRepository,
            AnswerRepository answerRepository,
            ConceptMasteryRepository masteryRepository,
            ReviewCardRepository reviewCardRepository,
            StudySessionRepository studySessionRepository,
            ReadinessCalculator calculator,
            Clock clock
    ) {
        this.academicCatalog = academicCatalog;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.masteryRepository = masteryRepository;
        this.reviewCardRepository = reviewCardRepository;
        this.studySessionRepository = studySessionRepository;
        this.calculator = calculator;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ReadinessResponse readiness(SecurityPrincipal principal, UUID moduleId) {
        var module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!module.schoolId().equals(principal.schoolId()) || !principal.hasRole("STUDENT")
                || !academicCatalog.isStudentEnrolled(moduleId, principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You are not enrolled in this module");
        }
        Instant now = clock.instant();
        List<QuizAttempt> attempts = attemptRepository.findRecentByStudentAndModule(
                principal.userId(), moduleId, now.minus(Duration.ofDays(30)));
        BigDecimal quizPerformance = quizPerformance(attempts);
        List<ConceptMastery> mastery = masteryRepository.findAllByStudentIdAndModuleIdOrderByMasteryAsc(
                principal.userId(), moduleId);
        BigDecimal topicCoverage = topicCoverage(mastery);
        BigDecimal recency = recency(principal.userId(), moduleId, attempts, mastery, now);
        BigDecimal exerciseCompletion = exerciseCompletion(principal.userId(), moduleId);
        BigDecimal revisionActivity = revisionActivity(principal.userId(), moduleId, now);
        BigDecimal score = calculator.calculate(quizPerformance, topicCoverage, recency,
                exerciseCompletion, revisionActivity);
        List<String> weakTopics = mastery.stream()
                .filter(entry -> entry.getMastery().compareTo(WEAK_TOPIC_THRESHOLD) < 0)
                .limit(5)
                .map(ConceptMastery::getConcept)
                .toList();
        return new ReadinessResponse(score, label(score), quizPerformance, topicCoverage, recency,
                exerciseCompletion, revisionActivity, weakTopics, true);
    }

    private BigDecimal quizPerformance(List<QuizAttempt> attempts) {
        List<BigDecimal> scores = attempts.stream()
                .filter(attempt -> attempt.getStatus() == AttemptStatus.SUBMITTED)
                .filter(attempt -> attempt.getScore() != null && attempt.getMaxScore() != null)
                .filter(attempt -> attempt.getMaxScore().signum() > 0)
                .map(attempt -> attempt.getScore().multiply(BigDecimal.valueOf(100))
                        .divide(attempt.getMaxScore(), 4, RoundingMode.HALF_UP))
                .toList();
        if (scores.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal topicCoverage(List<ConceptMastery> mastery) {
        if (mastery.isEmpty()) {
            return BigDecimal.ZERO;
        }
        long covered = mastery.stream()
                .filter(entry -> entry.getMastery().compareTo(WEAK_TOPIC_THRESHOLD) >= 0)
                .count();
        return BigDecimal.valueOf(covered).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(mastery.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal recency(UUID studentId, UUID moduleId, List<QuizAttempt> attempts,
                               List<ConceptMastery> mastery, Instant now) {
        Optional<Instant> lastAttempt = attempts.stream().map(QuizAttempt::getStartedAt).max(Instant::compareTo);
        Optional<Instant> lastMastery = mastery.stream().map(ConceptMastery::getLastEvaluatedAt)
                .filter(java.util.Objects::nonNull).max(Instant::compareTo);
        Optional<Instant> lastStudy = studySessionRepository
                .findAllByStudentIdAndModuleIdAndStartedAtAfter(studentId, moduleId, now.minus(Duration.ofDays(30)))
                .stream().map(session -> session.getEndedAt() == null ? session.getStartedAt() : session.getEndedAt())
                .max(Instant::compareTo);
        Optional<Instant> latest = lastAttempt;
        if (lastMastery.isPresent() && (latest.isEmpty() || lastMastery.get().isAfter(latest.get()))) {
            latest = lastMastery;
        }
        if (lastStudy.isPresent() && (latest.isEmpty() || lastStudy.get().isAfter(latest.get()))) {
            latest = lastStudy;
        }
        if (latest.isEmpty()) {
            return BigDecimal.ZERO;
        }
        long days = Math.max(0, Duration.between(latest.get(), now).toDays());
        double decayed = 100 * Math.exp(-days / 14.0);
        return BigDecimal.valueOf(decayed).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal exerciseCompletion(UUID studentId, UUID moduleId) {
        List<Boolean> results = answerRepository.findExerciseCorrectness(studentId, moduleId);
        if (results.isEmpty()) {
            return BigDecimal.ZERO;
        }
        long correct = results.stream().filter(Boolean.TRUE::equals).count();
        return BigDecimal.valueOf(correct).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(results.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal revisionActivity(UUID studentId, UUID moduleId, Instant now) {
        int reviews = reviewCardRepository
                .findAllByStudentIdAndModuleIdAndLastReviewedAtAfter(
                        studentId, moduleId, now.minus(Duration.ofDays(7)))
                .size();
        return BigDecimal.valueOf(Math.min(reviews, REVISION_TARGET))
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(REVISION_TARGET), 2, RoundingMode.HALF_UP);
    }

    private String label(BigDecimal score) {
        if (score.compareTo(BigDecimal.valueOf(80)) >= 0) {
            return "EXCELLENT";
        }
        if (score.compareTo(BigDecimal.valueOf(60)) >= 0) {
            return "GOOD";
        }
        if (score.compareTo(BigDecimal.valueOf(40)) >= 0) {
            return "FAIR";
        }
        return "NEEDS_WORK";
    }
}
