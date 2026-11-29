package com.uniflow.backend.exam.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.exam.application.CourseAssistantService;
import com.uniflow.backend.exam.application.ReadinessService;
import com.uniflow.shared.dto.GroundedAnswerRequest;
import com.uniflow.shared.dto.GroundedAnswerResponse;
import com.uniflow.shared.dto.ReadinessResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ExamCoachController {

    private final ReadinessService readinessService;
    private final CourseAssistantService courseAssistantService;

    public ExamCoachController(ReadinessService readinessService,
                               CourseAssistantService courseAssistantService) {
        this.readinessService = readinessService;
        this.courseAssistantService = courseAssistantService;
    }

    @GetMapping("/modules/{moduleId}/readiness")
    @PreAuthorize("hasRole('STUDENT')")
    public ReadinessResponse readiness(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId
    ) {
        return readinessService.readiness(principal, moduleId);
    }

    @PostMapping("/material-versions/{versionId}/ask")
    @PreAuthorize("hasRole('STUDENT')")
    public GroundedAnswerResponse ask(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID versionId,
            @Valid @RequestBody GroundedAnswerRequest request
    ) {
        return courseAssistantService.ask(principal, versionId, request);
    }
}
