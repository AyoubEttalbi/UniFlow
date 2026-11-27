package com.uniflow.backend.academic.application;

import com.uniflow.backend.academic.domain.AcademicYear;
import com.uniflow.backend.academic.domain.Module;
import com.uniflow.backend.academic.domain.Semester;
import com.uniflow.backend.academic.infrastructure.AcademicYearRepository;
import com.uniflow.backend.academic.infrastructure.ModuleRepository;
import com.uniflow.backend.academic.infrastructure.SemesterRepository;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.identity.application.UserLookupService;
import com.uniflow.shared.dto.CreateModuleRequest;
import com.uniflow.shared.dto.ModuleResponse;
import com.uniflow.shared.dto.UserSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ModuleService {

    private final ModuleRepository moduleRepository;
    private final SemesterRepository semesterRepository;
    private final AcademicYearRepository academicYearRepository;
    private final UserLookupService userLookupService;

    public ModuleService(
            ModuleRepository moduleRepository,
            SemesterRepository semesterRepository,
            AcademicYearRepository academicYearRepository,
            UserLookupService userLookupService
    ) {
        this.moduleRepository = moduleRepository;
        this.semesterRepository = semesterRepository;
        this.academicYearRepository = academicYearRepository;
        this.userLookupService = userLookupService;
    }

    @Transactional
    public ModuleResponse createModule(UUID schoolId, UUID semesterId, CreateModuleRequest request) {
        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> ApiException.notFound("SEMESTER_NOT_FOUND", "Semester not found"));

        AcademicYear academicYear = academicYearRepository.findById(semester.getAcademicYearId())
                .filter(year -> year.getSchoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("SEMESTER_NOT_FOUND", "Semester not found in your school"));

        UserSummary teacher = userLookupService.findUserById(request.teacherId())
                .filter(u -> u.schoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.badRequest("INVALID_TEACHER", "Teacher not found in your school"));

        if (!teacher.roles().contains("TEACHER")) {
            throw ApiException.badRequest("INVALID_TEACHER", "Assigned user is not a teacher");
        }

        if (moduleRepository.findBySemesterIdAndCode(semesterId, request.code()).isPresent()) {
            throw ApiException.conflict("DUPLICATE_MODULE_CODE", "Module code already exists in this semester");
        }

        Module module = new Module(
                schoolId,
                semester.getId(),
                request.code(),
                request.name(),
                request.description(),
                (short) request.credits(),
                request.teacherId()
        );
        module = moduleRepository.save(module);
        return toModuleResponse(module);
    }

    @Transactional(readOnly = true)
    public ModuleResponse getModule(UUID schoolId, UUID moduleId) {
        Module module = moduleRepository.findById(moduleId)
                .filter(m -> m.getSchoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found"));
        return toModuleResponse(module);
    }

    @Transactional(readOnly = true)
    public List<ModuleResponse> listModulesBySemester(UUID schoolId, UUID semesterId) {
        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> ApiException.notFound("SEMESTER_NOT_FOUND", "Semester not found"));

        academicYearRepository.findById(semester.getAcademicYearId())
                .filter(year -> year.getSchoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("SEMESTER_NOT_FOUND", "Semester not found in your school"));

        return moduleRepository.findAllBySemesterIdOrderByCodeAsc(semesterId).stream()
                .filter(m -> m.getSchoolId().equals(schoolId))
                .map(this::toModuleResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ModuleResponse> listModulesForTeacher(UUID schoolId, UUID teacherId) {
        return moduleRepository.findAllByTeacherIdOrderByCodeAsc(teacherId).stream()
                .filter(m -> m.getSchoolId().equals(schoolId))
                .map(this::toModuleResponse)
                .toList();
    }

    private ModuleResponse toModuleResponse(Module module) {
        String teacherName = userLookupService.findUserById(module.getTeacherId())
                .map(u -> u.firstName() + " " + u.lastName())
                .orElse("Unknown Teacher");

        return new ModuleResponse(
                module.getId(),
                module.getSchoolId(),
                module.getSemesterId(),
                module.getCode(),
                module.getName(),
                module.getDescription(),
                module.getCredits(),
                module.getTeacherId(),
                teacherName,
                module.getStatus().name()
        );
    }
}
