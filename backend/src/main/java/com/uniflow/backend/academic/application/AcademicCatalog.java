package com.uniflow.backend.academic.application;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface AcademicCatalog {

    Optional<ModuleInfo> findModule(UUID schoolId, UUID moduleId);

    List<ModuleInfo> findModules(UUID schoolId, Collection<UUID> moduleIds);

    List<ModuleInfo> findModulesForStudent(UUID schoolId, UUID studentId);

    List<ModuleInfo> findModulesForTeacher(UUID schoolId, UUID teacherId);

    List<ModuleInfo> findModulesForSchool(UUID schoolId);

    List<UUID> findAllSchoolIds();

    Set<UUID> findActiveStudentIds(UUID moduleId);

    boolean isStudentEnrolled(UUID moduleId, UUID studentId);
}
