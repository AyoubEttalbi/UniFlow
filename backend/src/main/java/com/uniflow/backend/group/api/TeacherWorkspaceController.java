package com.uniflow.backend.group.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.application.TeacherWorkspaceService;
import com.uniflow.shared.dto.AnnouncementRequest;
import com.uniflow.shared.dto.ClassOverviewResponse;
import com.uniflow.shared.dto.GroupOverviewResponse;
import com.uniflow.shared.dto.InactiveStudentResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class TeacherWorkspaceController {

    private final TeacherWorkspaceService workspaceService;

    public TeacherWorkspaceController(TeacherWorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @GetMapping("/projects/{activityId}/class-overview")
    public ClassOverviewResponse classOverview(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId,
            @RequestParam(value = "inactivityDays", defaultValue = "7") int inactivityDays
    ) {
        return workspaceService.classOverview(principal, activityId, inactivityDays);
    }

    @GetMapping("/projects/{activityId}/at-risk")
    public List<GroupOverviewResponse> atRisk(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return workspaceService.atRisk(principal, activityId);
    }

    @GetMapping("/projects/{activityId}/ranking")
    public List<GroupOverviewResponse> ranking(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return workspaceService.ranking(principal, activityId);
    }

    @GetMapping("/projects/{activityId}/inactive")
    public List<InactiveStudentResponse> inactive(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId,
            @RequestParam(value = "days", defaultValue = "7") int days
    ) {
        return workspaceService.inactiveStudents(principal, activityId, days);
    }

    @PostMapping("/modules/{moduleId}/announcements")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public void announce(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId,
            @Valid @RequestBody AnnouncementRequest request
    ) {
        workspaceService.announce(principal, moduleId, request);
    }
}
