package com.uniflow.backend.academic.application;

import com.uniflow.backend.academic.domain.EnrollmentStatus;
import com.uniflow.backend.academic.domain.Module;
import com.uniflow.backend.academic.infrastructure.EnrollmentRepository;
import com.uniflow.backend.academic.infrastructure.ModuleRepository;
import com.uniflow.backend.academic.infrastructure.SchoolRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DefaultAcademicCatalog implements AcademicCatalog {

    private final ModuleRepository moduleRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SchoolRepository schoolRepository;

    public DefaultAcademicCatalog(ModuleRepository moduleRepository, EnrollmentRepository enrollmentRepository,
                                  SchoolRepository schoolRepository) {
        this.moduleRepository = moduleRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.schoolRepository = schoolRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ModuleInfo> findModule(UUID schoolId, UUID moduleId) {
        return moduleRepository.findById(moduleId)
                .filter(module -> module.getSchoolId().equals(schoolId))
                .map(this::toModuleInfo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModuleInfo> findModules(UUID schoolId, Collection<UUID> moduleIds) {
        if (moduleIds == null || moduleIds.isEmpty()) {
            return List.of();
        }
        return moduleRepository.findAllById(moduleIds).stream()
                .filter(module -> module.getSchoolId().equals(schoolId))
                .sorted(Comparator.comparing(Module::getCode))
                .map(this::toModuleInfo)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModuleInfo> findModulesForStudent(UUID schoolId, UUID studentId) {
        List<UUID> moduleIds = enrollmentRepository
                .findAllByStudentIdAndStatus(studentId, EnrollmentStatus.ACTIVE).stream()
                .map(enrollment -> enrollment.getModuleId())
                .toList();
        return findModules(schoolId, moduleIds);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModuleInfo> findModulesForTeacher(UUID schoolId, UUID teacherId) {
        return moduleRepository.findAllByTeacherIdOrderByCodeAsc(teacherId).stream()
                .filter(module -> module.getSchoolId().equals(schoolId))
                .map(this::toModuleInfo)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModuleInfo> findModulesForSchool(UUID schoolId) {
        return moduleRepository.findAllBySchoolIdOrderByCodeAsc(schoolId).stream()
                .map(this::toModuleInfo)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findAllSchoolIds() {
        return schoolRepository.findAll().stream()
                .map(com.uniflow.backend.academic.domain.School::getId)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findActiveStudentIds(UUID moduleId) {
        return enrollmentRepository.findAllByModuleIdAndStatus(moduleId, EnrollmentStatus.ACTIVE).stream()
                .map(enrollment -> enrollment.getStudentId())
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isStudentEnrolled(UUID moduleId, UUID studentId) {
        return enrollmentRepository.existsByModuleIdAndStudentIdAndStatus(
                moduleId,
                studentId,
                EnrollmentStatus.ACTIVE
        );
    }

    private ModuleInfo toModuleInfo(Module module) {
        return new ModuleInfo(
                module.getId(),
                module.getSchoolId(),
                module.getSemesterId(),
                module.getCode(),
                module.getName(),
                module.getTeacherId()
        );
    }
}
