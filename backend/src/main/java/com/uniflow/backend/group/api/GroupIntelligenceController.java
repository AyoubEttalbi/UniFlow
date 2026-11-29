package com.uniflow.backend.group.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.application.GroupIntelligenceService;
import com.uniflow.shared.dto.ContributionResponse;
import com.uniflow.shared.dto.GroupHealthResponse;
import com.uniflow.shared.dto.GroupIntelligenceResponse;
import com.uniflow.shared.dto.GroupRiskResponse;
import com.uniflow.shared.dto.HeatmapResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class GroupIntelligenceController {

    private final GroupIntelligenceService intelligenceService;

    public GroupIntelligenceController(GroupIntelligenceService intelligenceService) {
        this.intelligenceService = intelligenceService;
    }

    @GetMapping("/groups/{groupId}/intelligence")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public GroupIntelligenceResponse intelligence(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return intelligenceService.intelligence(principal, groupId);
    }

    @GetMapping("/groups/{groupId}/contribution")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ContributionResponse contribution(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return intelligenceService.contribution(principal, groupId);
    }

    @GetMapping("/groups/{groupId}/health")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public GroupHealthResponse health(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return intelligenceService.health(principal, groupId);
    }

    @GetMapping("/groups/{groupId}/risk")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public GroupRiskResponse risk(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return intelligenceService.risk(principal, groupId);
    }

    @GetMapping("/projects/{activityId}/heatmap")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public HeatmapResponse heatmap(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return intelligenceService.heatmap(principal, activityId);
    }
}
