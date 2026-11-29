package com.uniflow.backend.group.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.activity.application.ProjectCatalog;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.domain.GroupMember;
import com.uniflow.backend.group.domain.ProjectGroup;
import com.uniflow.backend.group.infrastructure.GroupMemberRepository;
import com.uniflow.backend.group.infrastructure.ProjectGroupRepository;
import com.uniflow.backend.group.infrastructure.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class GroupAccessService {

    private final ProjectCatalog projectCatalog;
    private final AcademicCatalog academicCatalog;
    private final ProjectGroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final TaskRepository taskRepository;

    public GroupAccessService(
            ProjectCatalog projectCatalog,
            AcademicCatalog academicCatalog,
            ProjectGroupRepository groupRepository,
            GroupMemberRepository memberRepository,
            TaskRepository taskRepository
    ) {
        this.projectCatalog = projectCatalog;
        this.academicCatalog = academicCatalog;
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.taskRepository = taskRepository;
    }

    public ProjectCatalog.ProjectInfo requireProject(SecurityPrincipal principal, UUID activityId) {
        ProjectCatalog.ProjectInfo project = projectCatalog.findProject(principal.schoolId(), activityId)
                .orElseThrow(() -> ApiException.notFound("PROJECT_NOT_FOUND", "Project activity not found"));
        if (!"PUBLISHED".equals(project.status())) {
            throw ApiException.badRequest("PROJECT_NOT_AVAILABLE", "Only published projects accept groups");
        }
        if (!canViewProject(principal, project)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this project");
        }
        return project;
    }

    public boolean canManageProject(SecurityPrincipal principal, ProjectCatalog.ProjectInfo project) {
        if (!project.schoolId().equals(principal.schoolId())) {
            return false;
        }
        if (principal.hasRole("ADMIN")) {
            return true;
        }
        return principal.hasRole("TEACHER") && academicCatalog.findModule(project.schoolId(), project.moduleId())
                .map(module -> module.teacherId().equals(principal.userId()))
                .orElse(false);
    }

    public boolean canViewProject(SecurityPrincipal principal, ProjectCatalog.ProjectInfo project) {
        if (!project.schoolId().equals(principal.schoolId())) {
            return false;
        }
        if (canManageProject(principal, project)) {
            return true;
        }
        return principal.hasRole("STUDENT") && academicCatalog.isStudentEnrolled(project.moduleId(), principal.userId());
    }

    public void requireManageProject(SecurityPrincipal principal, ProjectCatalog.ProjectInfo project) {
        if (!canManageProject(principal, project)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot manage this project");
        }
    }

    public ProjectGroup requireGroup(UUID groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> ApiException.notFound("GROUP_NOT_FOUND", "Group not found"));
    }

    public ProjectCatalog.ProjectInfo requireGroupProject(SecurityPrincipal principal, ProjectGroup group) {
        if (!group.getSchoolId().equals(principal.schoolId())) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this group");
        }
        ProjectCatalog.ProjectInfo project = projectCatalog.findProject(principal.schoolId(), group.getActivityId())
                .orElseThrow(() -> ApiException.notFound("PROJECT_NOT_FOUND", "Project activity not found"));
        if (!"PUBLISHED".equals(project.status())) {
            throw ApiException.badRequest("PROJECT_NOT_AVAILABLE", "Only published projects accept groups");
        }
        return project;
    }

    public ProjectCatalog.ProjectInfo requireViewGroup(SecurityPrincipal principal, ProjectGroup group) {
        ProjectCatalog.ProjectInfo project = requireGroupProject(principal, group);
        if (!canViewProject(principal, project)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this group");
        }
        if (principal.hasRole("STUDENT")) {
            requireActiveMember(principal, group.getId());
        }
        return project;
    }

    public void requireViewGroupById(SecurityPrincipal principal, UUID groupId) {
        requireViewGroup(principal, requireGroup(groupId));
    }

    public void requireManageGroup(SecurityPrincipal principal, ProjectGroup group) {
        ProjectCatalog.ProjectInfo project = requireGroupProject(principal, group);
        requireManageProject(principal, project);
    }

    public GroupMember requireActiveMember(SecurityPrincipal principal, UUID groupId) {
        return memberRepository.findByGroupIdAndStudentIdAndLeftAtIsNull(groupId, principal.userId())
                .orElseThrow(() -> ApiException.forbidden("ACCESS_DENIED", "You are not a member of this group"));
    }

    public void requireLeader(SecurityPrincipal principal, UUID groupId) {
        GroupMember member = requireActiveMember(principal, groupId);
        if (!member.isLeader()) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only the group leader can do this");
        }
    }

    public Optional<GroupMember> findActiveMember(UUID groupId, UUID studentId) {
        return memberRepository.findByGroupIdAndStudentIdAndLeftAtIsNull(groupId, studentId);
    }

    public UUID requireActiveMemberId(UUID groupId, UUID studentId) {
        return findActiveMember(groupId, studentId)
                .orElseThrow(() -> ApiException.badRequest("INVALID_MEMBER", "Student is not an active group member"))
                .getId();
    }

    public UUID requireStudentIdForMember(UUID groupId, UUID memberId) {
        UUID studentId = findStudentIdForMember(groupId, memberId);
        if (studentId == null) {
            throw ApiException.badRequest("INVALID_MEMBER", "Member is not active in this group");
        }
        return studentId;
    }

    public UUID findStudentIdForMember(UUID groupId, UUID memberId) {
        if (memberId == null) {
            return null;
        }
        return memberRepository.findByIdAndGroupId(memberId, groupId)
                .filter(member -> member.getLeftAt() == null)
                .map(GroupMember::getStudentId)
                .orElse(null);
    }

    public UUID requireSchoolIdForGroup(UUID groupId) {
        return requireGroup(groupId).getSchoolId();
    }

    public UUID requireTaskInGroup(UUID groupId, UUID taskId) {
        if (taskId == null) {
            return null;
        }
        return taskRepository.findByIdAndGroupId(taskId, groupId)
                .orElseThrow(() -> ApiException.badRequest("INVALID_TASK", "Task is not in this group"))
                .getId();
    }

    public UUID requireMemberIdInGroup(UUID groupId, UUID memberId) {
        return memberRepository.findByIdAndGroupId(memberId, groupId)
                .filter(member -> member.getLeftAt() == null)
                .orElseThrow(() -> ApiException.badRequest("INVALID_MEMBER", "Member is not active in this group"))
                .getId();
    }

    public boolean isActiveMember(UUID groupId, UUID studentId) {
        return findActiveMember(groupId, studentId).isPresent();
    }

    public List<MemberLabel> memberLabels(UUID groupId) {
        List<GroupMember> members = new ArrayList<>(memberRepository
                .findAllByGroupIdInAndLeftAtIsNull(List.of(groupId)));
        members.sort(Comparator.comparing(GroupMember::getJoinedAt)
                .thenComparing(member -> member.getId().toString()));
        List<MemberLabel> labels = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            labels.add(new MemberLabel(members.get(i).getId(), "Member " + (char) ('A' + i)));
        }
        return List.copyOf(labels);
    }

    public record MemberLabel(UUID memberId, String label) {
    }
}
