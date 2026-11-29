package com.uniflow.backend.group.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.application.GroupService;
import com.uniflow.shared.dto.GroupMemberResponse;
import com.uniflow.shared.dto.GroupProgressResponse;
import com.uniflow.shared.dto.GroupRequest;
import com.uniflow.shared.dto.GroupResponse;
import com.uniflow.shared.dto.JoinGroupRequest;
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
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @PostMapping("/projects/{activityId}/groups")
    public GroupResponse createGroup(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId,
            @Valid @RequestBody GroupRequest request
    ) {
        return groupService.createGroup(principal, activityId, request);
    }

    @GetMapping("/projects/{activityId}/groups")
    public List<GroupResponse> listGroups(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return groupService.listGroups(principal, activityId);
    }

    @GetMapping("/groups/mine")
    public List<GroupResponse> myGroups(@AuthenticationPrincipal SecurityPrincipal principal) {
        return groupService.myGroups(principal);
    }

    @PostMapping("/groups/{groupId}/join")
    @PreAuthorize("hasRole('STUDENT')")
    public GroupResponse joinGroup(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId,
            @Valid @RequestBody JoinGroupRequest request
    ) {
        return groupService.joinGroup(principal, groupId, request);
    }

    @PostMapping("/groups/resolve-invite")
    @PreAuthorize("hasRole('STUDENT')")
    public GroupResponse resolveInvite(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @Valid @RequestBody JoinGroupRequest request
    ) {
        return groupService.resolveInviteCode(principal, request.inviteCode());
    }

    @GetMapping("/groups/{groupId}")
    public GroupResponse getGroup(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return groupService.getGroup(principal, groupId);
    }

    @GetMapping("/groups/{groupId}/members")
    public List<GroupMemberResponse> members(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return groupService.members(principal, groupId);
    }

    @PostMapping("/groups/{groupId}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public GroupResponse activateGroup(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return groupService.activateGroup(principal, groupId);
    }

    @PostMapping("/groups/{groupId}/leave")
    @PreAuthorize("hasRole('STUDENT')")
    public void leaveGroup(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        groupService.leaveGroup(principal, groupId);
    }

    @GetMapping("/groups/{groupId}/progress")
    public GroupProgressResponse progress(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return groupService.progress(principal, groupId);
    }
}
