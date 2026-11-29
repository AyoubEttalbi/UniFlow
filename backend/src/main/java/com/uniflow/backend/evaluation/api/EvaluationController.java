package com.uniflow.backend.evaluation.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.evaluation.application.EvaluationService;
import com.uniflow.shared.dto.GradeRequest;
import com.uniflow.shared.dto.GradeResponse;
import com.uniflow.shared.dto.MemberEvaluationRequest;
import com.uniflow.shared.dto.PeerReviewRequest;
import com.uniflow.shared.dto.PeerReviewResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @PostMapping("/modules/{moduleId}/grades")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public GradeResponse saveGrade(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId,
            @Valid @RequestBody GradeRequest request
    ) {
        return evaluationService.saveGrade(principal, moduleId, request);
    }

    @GetMapping("/modules/{moduleId}/grades")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<GradeResponse> grades(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId
    ) {
        return evaluationService.grades(principal, moduleId);
    }

    @PostMapping("/groups/{groupId}/peer-reviews")
    public PeerReviewResponse addPeerReview(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId,
            @Valid @RequestBody PeerReviewRequest request
    ) {
        return evaluationService.addPeerReview(principal, groupId, request);
    }

    @GetMapping("/groups/{groupId}/peer-reviews")
    public List<PeerReviewResponse> peerReviews(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return evaluationService.peerReviews(principal, groupId);
    }

    @PostMapping("/groups/{groupId}/member-evaluations")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public void recordMemberEvaluation(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId,
            @Valid @RequestBody MemberEvaluationRequest request
    ) {
        evaluationService.recordMemberEvaluation(principal, groupId, request);
    }
}
