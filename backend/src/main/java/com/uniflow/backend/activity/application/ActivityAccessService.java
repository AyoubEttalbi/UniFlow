package com.uniflow.backend.activity.application;

import com.uniflow.backend.academic.application.AcademicCatalog;
import com.uniflow.backend.academic.application.ModuleInfo;
import com.uniflow.backend.activity.domain.Activity;
import com.uniflow.backend.activity.domain.ActivityStatus;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ActivityAccessService {

    private final AcademicCatalog academicCatalog;

    public ActivityAccessService(AcademicCatalog academicCatalog) {
        this.academicCatalog = academicCatalog;
    }

    public AccessScope resolve(SecurityPrincipal principal) {
        UUID schoolId = principal.schoolId();
        if (principal.hasRole("ADMIN")) {
            List<ModuleInfo> modules = academicCatalog.findModulesForSchool(schoolId);
            return new AccessScope(true, false, false, ids(modules), modules);
        }
        if (principal.hasRole("TEACHER")) {
            List<ModuleInfo> modules = academicCatalog.findModulesForTeacher(schoolId, principal.userId());
            return new AccessScope(false, true, false, ids(modules), modules);
        }
        List<ModuleInfo> modules = academicCatalog.findModulesForStudent(schoolId, principal.userId());
        return new AccessScope(false, false, true, ids(modules), modules);
    }

    public boolean canManage(Activity activity, SecurityPrincipal principal) {
        if (!activity.getSchoolId().equals(principal.schoolId())) {
            return false;
        }
        if (principal.hasRole("ADMIN")) {
            return true;
        }
        if (!principal.hasRole("TEACHER")) {
            return false;
        }
        return academicCatalog.findModule(activity.getSchoolId(), activity.getModuleId())
                .map(module -> module.teacherId().equals(principal.userId()))
                .orElse(false);
    }

    public boolean canView(Activity activity, SecurityPrincipal principal) {
        if (!activity.getSchoolId().equals(principal.schoolId())) {
            return false;
        }
        if (principal.hasRole("ADMIN")) {
            return true;
        }
        if (principal.hasRole("TEACHER")) {
            return canManage(activity, principal);
        }
        return activity.getStatus() == ActivityStatus.PUBLISHED
                && academicCatalog.isStudentEnrolled(activity.getModuleId(), principal.userId());
    }

    public void requireManage(Activity activity, SecurityPrincipal principal) {
        if (!canManage(activity, principal)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You can only manage activities in modules you teach");
        }
    }

    public void requireView(Activity activity, SecurityPrincipal principal) {
        if (!canView(activity, principal)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You cannot access this activity");
        }
    }

    private Set<UUID> ids(List<ModuleInfo> modules) {
        return modules.stream().map(ModuleInfo::id).collect(Collectors.toUnmodifiableSet());
    }

    public record AccessScope(
            boolean admin,
            boolean teacher,
            boolean student,
            Set<UUID> moduleIds,
            List<ModuleInfo> modules
    ) {
        public AccessScope {
            moduleIds = moduleIds == null ? Set.of() : Set.copyOf(moduleIds);
            modules = modules == null ? List.of() : List.copyOf(modules);
        }

        public boolean restricted() {
            return !admin;
        }
    }
}
