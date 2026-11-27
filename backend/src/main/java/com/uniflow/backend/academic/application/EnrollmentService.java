package com.uniflow.backend.academic.application;

import com.uniflow.backend.academic.domain.Enrollment;
import com.uniflow.backend.academic.domain.EnrollmentStatus;
import com.uniflow.backend.academic.domain.Module;
import com.uniflow.backend.academic.infrastructure.EnrollmentRepository;
import com.uniflow.backend.academic.infrastructure.ModuleRepository;
import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.identity.application.UserLookupService;
import com.uniflow.shared.dto.EnrollmentResponse;
import com.uniflow.shared.dto.UserSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final ModuleRepository moduleRepository;
    private final UserLookupService userLookupService;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            ModuleRepository moduleRepository,
            UserLookupService userLookupService
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.moduleRepository = moduleRepository;
        this.userLookupService = userLookupService;
    }

    @Transactional
    public EnrollmentResponse enrollStudent(
            UUID schoolId,
            UUID moduleId,
            UUID studentId,
            UUID callerId,
            boolean isAdmin
    ) {
        Module module = moduleRepository.findById(moduleId)
                .filter(m -> m.getSchoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found in your school"));

        if (!isAdmin && !module.getTeacherId().equals(callerId)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You can only manage enrollments for modules you teach");
        }

        UserSummary student = userLookupService.findUserById(studentId)
                .filter(u -> u.schoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.badRequest("INVALID_STUDENT", "Student not found in your school"));

        if (!student.roles().contains("STUDENT")) {
            throw ApiException.badRequest("INVALID_STUDENT", "User is not a student");
        }

        Enrollment enrollment = enrollmentRepository.findByModuleIdAndStudentId(moduleId, studentId)
                .map(existing -> {
                    if (existing.getStatus() == EnrollmentStatus.ACTIVE) {
                        throw ApiException.conflict("ALREADY_ENROLLED", "Student is already enrolled in this module");
                    }
                    existing.setStatus(EnrollmentStatus.ACTIVE);
                    existing.setDroppedAt(null);
                    return existing;
                })
                .orElseGet(() -> new Enrollment(module.getId(), studentId));

        enrollment = enrollmentRepository.save(enrollment);
        return toEnrollmentResponse(enrollment);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> listEnrollments(
            UUID schoolId,
            UUID moduleId,
            UUID callerId,
            boolean isAdmin
    ) {
        Module module = moduleRepository.findById(moduleId)
                .filter(m -> m.getSchoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found in your school"));

        if (!isAdmin && !module.getTeacherId().equals(callerId)) {
            throw ApiException.forbidden("ACCESS_DENIED", "You can only view enrollments for modules you teach");
        }

        return enrollmentRepository.findAllByModuleIdAndStatus(module.getId(), EnrollmentStatus.ACTIVE).stream()
                .map(this::toEnrollmentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> listStudentEnrollments(UUID schoolId, UUID studentId) {
        UserSummary student = userLookupService.findUserById(studentId)
                .filter(u -> u.schoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student not found in your school"));

        return enrollmentRepository.findAllByStudentIdAndStatus(student.id(), EnrollmentStatus.ACTIVE).stream()
                .map(this::toEnrollmentResponse)
                .toList();
    }

    @Transactional
    public void dropEnrollment(
            UUID schoolId,
            UUID moduleId,
            UUID studentId,
            UUID callerId,
            boolean isAdmin
    ) {
        Module module = moduleRepository.findById(moduleId)
                .filter(m -> m.getSchoolId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("MODULE_NOT_FOUND", "Module not found in your school"));

        boolean isSelf = callerId.equals(studentId);
        boolean isTeacher = module.getTeacherId().equals(callerId);

        if (!isAdmin && !isSelf && !isTeacher) {
            throw ApiException.forbidden("ACCESS_DENIED", "You are not authorized to drop this enrollment");
        }

        Enrollment enrollment = enrollmentRepository.findByModuleIdAndStudentId(module.getId(), studentId)
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .orElseThrow(() -> ApiException.notFound("ENROLLMENT_NOT_FOUND", "Active enrollment not found"));

        enrollment.setStatus(EnrollmentStatus.DROPPED);
        enrollmentRepository.save(enrollment);
    }

    private EnrollmentResponse toEnrollmentResponse(Enrollment enrollment) {
        Optional<UserSummary> student = userLookupService.findUserById(enrollment.getStudentId());
        String email = student.map(UserSummary::email).orElse("unknown");
        String name = student.map(u -> u.firstName() + " " + u.lastName()).orElse("Unknown Student");

        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getModuleId(),
                enrollment.getStudentId(),
                email,
                name,
                enrollment.getStatus().name(),
                enrollment.getEnrolledAt()
        );
    }
}
