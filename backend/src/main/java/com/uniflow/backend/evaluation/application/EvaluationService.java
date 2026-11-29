package com.uniflow.backend.evaluation.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.event.PeerReviewReceivedEvent;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.evaluation.domain.Grade;
import com.uniflow.backend.evaluation.domain.GradeSource;
import com.uniflow.backend.evaluation.domain.PeerReview;
import com.uniflow.backend.evaluation.infrastructure.EvaluationRepository;
import com.uniflow.backend.evaluation.infrastructure.GradeRepository;
import com.uniflow.backend.evaluation.infrastructure.PeerReviewRepository;
import com.uniflow.backend.group.application.EvaluationPort;
import com.uniflow.backend.group.application.GroupAccessService;
import com.uniflow.shared.dto.GradeRequest;
import com.uniflow.shared.dto.GradeResponse;
import com.uniflow.shared.dto.MemberEvaluationRequest;
import com.uniflow.shared.dto.PeerReviewRequest;
import com.uniflow.shared.dto.PeerReviewResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class EvaluationService implements EvaluationPort {

    private final GradeRepository gradeRepository;
    private final PeerReviewRepository peerReviewRepository;
    private final EvaluationRepository evaluationRepository;
    private final AcademicCatalog academicCatalog;
    private final GroupAccessService groupAccessService;
    private final com.uniflow.backend.activity.application.ProjectCatalog projectCatalog;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public EvaluationService(
            GradeRepository gradeRepository,
            PeerReviewRepository peerReviewRepository,
            EvaluationRepository evaluationRepository,
            AcademicCatalog academicCatalog,
            GroupAccessService groupAccessService,
            com.uniflow.backend.activity.application.ProjectCatalog projectCatalog,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.gradeRepository = gradeRepository;
        this.peerReviewRepository = peerReviewRepository;
        this.evaluationRepository = evaluationRepository;
        this.academicCatalog = academicCatalog;
        this.groupAccessService = groupAccessService;
        this.projectCatalog = projectCatalog;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public GradeResponse saveGrade(SecurityPrincipal principal, UUID moduleId, GradeRequest request) {
        requireModuleManager(principal, moduleId);
        if (request.studentId() == null || !academicCatalog.isStudentEnrolled(moduleId, request.studentId())) {
            throw ApiException.badRequest("INVALID_STUDENT", "Student is not enrolled in this module");
        }
        BigDecimal score = request.score();
        BigDecimal maxScore = request.maxScore() == null ? BigDecimal.valueOf(20) : request.maxScore();
        if (score == null || score.signum() < 0 || maxScore.signum() <= 0 || score.compareTo(maxScore) > 0) {
            throw ApiException.badRequest("INVALID_GRADE", "Score must be between 0 and maxScore");
        }
        GradeSource source = parseSource(request.source());
        if (request.activityId() != null) {
            boolean belongs = projectCatalog.findProjects(principal.schoolId(), java.util.List.of(request.activityId()))
                    .stream().anyMatch(project -> project.moduleId().equals(moduleId));
            if (!belongs) {
                throw ApiException.badRequest("INVALID_ACTIVITY", "Activity does not belong to this module");
            }
        }
        Instant publishedAt = Boolean.TRUE.equals(request.publish()) ? clock.instant() : null;

        Grade grade = request.activityId() == null
                ? gradeRepository.findByModuleIdAndStudentIdAndActivityIdIsNull(moduleId, request.studentId()).orElse(null)
                : gradeRepository.findByModuleIdAndStudentIdAndActivityId(moduleId, request.studentId(), request.activityId()).orElse(null);
        if (grade == null) {
            grade = new Grade(moduleId, request.studentId(), request.activityId(), score, maxScore, source);
        } else {
            grade.update(score, maxScore, source, publishedAt != null ? publishedAt : grade.getPublishedAt());
        }
        grade = gradeRepository.saveAndFlush(grade);
        return toGradeResponse(grade);
    }

    @Transactional(readOnly = true)
    public List<GradeResponse> grades(SecurityPrincipal principal, UUID moduleId) {
        requireModuleManager(principal, moduleId);
        return gradeRepository.findAllByModuleIdOrderByCreatedAtDesc(moduleId).stream()
                .map(this::toGradeResponse)
                .toList();
    }

    @Transactional
    public PeerReviewResponse addPeerReview(SecurityPrincipal principal, UUID groupId, PeerReviewRequest request) {
        verifyGroupAccess(principal, groupId);
        UUID reviewerId = groupAccessService.requireActiveMemberId(groupId, principal.userId());
        UUID revieweeId = groupAccessService.requireMemberIdInGroup(groupId, request.revieweeMemberId());
        if (reviewerId.equals(revieweeId)) {
            throw ApiException.badRequest("INVALID_REVIEW", "A member cannot review themselves");
        }
        if (peerReviewRepository.existsByGroupIdAndReviewerMemberIdAndRevieweeMemberId(groupId, reviewerId, revieweeId)) {
            throw ApiException.conflict("REVIEW_ALREADY_EXISTS", "This peer review already exists");
        }
        BigDecimal score = request.score();
        if (score == null || score.signum() < 0 || score.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw ApiException.badRequest("INVALID_SCORE", "Peer review score must be between 0 and 100");
        }
        UUID taskId = groupAccessService.requireTaskInGroup(groupId, request.taskId());
        Instant now = clock.instant();
        PeerReview review = peerReviewRepository.saveAndFlush(new PeerReview(
                groupId, reviewerId, revieweeId, taskId, score, request.comment(), now));
        UUID schoolId = taskId == null
                ? principal.schoolId()
                : projectCatalog.findProject(principal.schoolId(), taskId)
                        .map(project -> project.schoolId())
                        .orElse(principal.schoolId());
        UUID recipientUserId = groupAccessService.requireStudentIdForMember(groupId, revieweeId);
        eventPublisher.publishEvent(new PeerReviewReceivedEvent(
                schoolId, groupId, taskId, principal.userId(), recipientUserId, request.comment(), now));
        return toPeerReviewResponse(review, principal, labels(groupId));
    }

    @Transactional
    public void recordMemberEvaluation(SecurityPrincipal principal, UUID groupId, MemberEvaluationRequest request) {
        groupAccessService.requireManageGroup(principal, groupAccessService.requireGroup(groupId));
        UUID memberId = groupAccessService.requireMemberIdInGroup(groupId, request.memberId());
        BigDecimal score = request.score();
        BigDecimal maxScore = request.maxScore() == null ? BigDecimal.valueOf(100) : request.maxScore();
        if (score == null || score.signum() < 0 || maxScore.signum() <= 0 || score.compareTo(maxScore) > 0) {
            throw ApiException.badRequest("INVALID_EVALUATION", "Score must be between 0 and maxScore");
        }
        var existing = evaluationRepository
                .findFirstByGroupIdAndMemberIdAndEvaluatorIdOrderByEvaluatedAtDesc(
                        groupId, memberId, principal.userId())
                .orElse(null);
        if (existing == null) {
            evaluationRepository.saveAndFlush(new com.uniflow.backend.evaluation.domain.Evaluation(
                    null, groupId, memberId, principal.userId(), score, maxScore, request.feedback(), clock.instant()));
        } else {
            existing.update(score, maxScore, request.feedback(), clock.instant());
            evaluationRepository.saveAndFlush(existing);
        }
    }

    @Transactional(readOnly = true)
    public List<PeerReviewResponse> peerReviews(SecurityPrincipal principal, UUID groupId) {
        verifyGroupAccess(principal, groupId);
        Map<UUID, String> labels = labels(groupId);
        return peerReviewRepository.findAllByGroupIdOrderByCreatedAtDesc(groupId).stream()
                .map(review -> toPeerReviewResponse(review, principal, labels))
                .toList();
    }

    private void verifyGroupAccess(SecurityPrincipal principal, UUID groupId) {
        groupAccessService.requireViewGroupById(principal, groupId);
    }

    @Override
    public void recordSubmissionReview(UUID submissionId, UUID groupId, UUID evaluatorId,
                                       BigDecimal score, BigDecimal maxScore, String feedback, Instant now) {
        evaluationRepository.saveAndFlush(new com.uniflow.backend.evaluation.domain.Evaluation(
                submissionId, groupId, null, evaluatorId, score, maxScore, feedback, now));
    }

    @Override
    public List<com.uniflow.shared.dto.EvaluationResponse> history(UUID submissionId) {
        return evaluationRepository.findAllBySubmissionIdOrderByEvaluatedAtAsc(submissionId).stream()
                .map(this::toEvaluationResponse)
                .toList();
    }

    @Override
    public List<PeerScore> peerScores(UUID groupId) {
        return peerReviewRepository.findAllByGroupIdOrderByCreatedAtDesc(groupId).stream()
                .map(review -> new PeerScore(review.getReviewerMemberId(), review.getRevieweeMemberId(), review.getScore()))
                .toList();
    }

    @Override
    public List<TeacherScore> teacherScores(UUID groupId, Map<UUID, UUID> submissionToMember) {
        Map<UUID, UUID> mapping = submissionToMember == null ? Map.of() : submissionToMember;
        Map<UUID, BigDecimal> directByMember = new LinkedHashMap<>();
        Map<UUID, BigDecimal> latestBySubmission = new LinkedHashMap<>();
        for (com.uniflow.backend.evaluation.domain.Evaluation evaluation
                : evaluationRepository.findAllByGroupIdOrderByEvaluatedAtDesc(groupId)) {
            BigDecimal normalized = normalize(evaluation.getScore(), evaluation.getMaxScore());
            if (normalized == null) {
                continue;
            }
            if (evaluation.getMemberId() != null) {
                directByMember.putIfAbsent(evaluation.getMemberId(), normalized);
            } else if (evaluation.getSubmissionId() != null && mapping.containsKey(evaluation.getSubmissionId())) {
                latestBySubmission.putIfAbsent(evaluation.getSubmissionId(), normalized);
            }
        }

        Map<UUID, List<BigDecimal>> submissionScoresByMember = new LinkedHashMap<>();
        for (Map.Entry<UUID, BigDecimal> entry : latestBySubmission.entrySet()) {
            UUID memberId = mapping.get(entry.getKey());
            if (directByMember.containsKey(memberId)) {
                continue;
            }
            submissionScoresByMember.computeIfAbsent(memberId, ignored -> new java.util.ArrayList<>())
                    .add(entry.getValue());
        }

        List<TeacherScore> result = new java.util.ArrayList<>();
        directByMember.forEach((memberId, score) -> result.add(
                new TeacherScore(memberId, score, BigDecimal.valueOf(100))));
        submissionScoresByMember.forEach((memberId, scores) -> result.add(new TeacherScore(
                memberId,
                scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(scores.size()), 8, java.math.RoundingMode.HALF_UP),
                BigDecimal.valueOf(100))));
        return result;
    }

    private BigDecimal normalize(BigDecimal score, BigDecimal maxScore) {
        if (score == null || maxScore == null || maxScore.signum() <= 0) {
            return null;
        }
        return score.multiply(BigDecimal.valueOf(100))
                .divide(maxScore, 8, java.math.RoundingMode.HALF_UP);
    }

    private Map<UUID, String> labels(UUID groupId) {
        Map<UUID, String> result = new LinkedHashMap<>();
        for (GroupAccessService.MemberLabel label : groupAccessService.memberLabels(groupId)) {
            result.put(label.memberId(), label.label());
        }
        return result;
    }

    private com.uniflow.shared.dto.EvaluationResponse toEvaluationResponse(
            com.uniflow.backend.evaluation.domain.Evaluation evaluation) {
        return new com.uniflow.shared.dto.EvaluationResponse(
                evaluation.getId(), evaluation.getSubmissionId(), evaluation.getGroupId(), evaluation.getMemberId(),
                evaluation.getEvaluatorId(), evaluation.getScore(), evaluation.getMaxScore(),
                evaluation.getFeedback(), evaluation.getEvaluatedAt());
    }

    private void requireModuleManager(SecurityPrincipal principal, UUID moduleId) {
        var module = academicCatalog.findModule(principal.schoolId(), moduleId)
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        if (!principal.hasRole("ADMIN") && !module.teacherId().equals(principal.userId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot manage this module");
        }
    }

    private GradeSource parseSource(String source) {
        if (source == null || source.isBlank()) {
            return GradeSource.TEACHER;
        }
        try {
            return GradeSource.valueOf(source.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("INVALID_GRADE_SOURCE", "Unknown grade source");
        }
    }

    private GradeResponse toGradeResponse(Grade grade) {
        return new GradeResponse(
                grade.getId(), grade.getModuleId(), grade.getStudentId(), grade.getActivityId(),
                grade.getScore(), grade.getMaxScore(), grade.getSource().name(), grade.getPublishedAt());
    }

    private PeerReviewResponse toPeerReviewResponse(
            PeerReview review, SecurityPrincipal principal, Map<UUID, String> labels) {
        boolean anonymize = principal != null && principal.hasRole("STUDENT");
        UUID reviewerId = anonymize ? null : review.getReviewerMemberId();
        UUID revieweeId = anonymize ? null : review.getRevieweeMemberId();
        return new PeerReviewResponse(
                review.getId(), review.getGroupId(), reviewerId, revieweeId,
                labels.get(review.getReviewerMemberId()), labels.get(review.getRevieweeMemberId()),
                review.getTaskId(), review.getScore(), review.getComment(), review.getCreatedAt());
    }
}
