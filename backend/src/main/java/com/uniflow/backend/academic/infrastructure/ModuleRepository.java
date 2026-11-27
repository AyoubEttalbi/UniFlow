package com.uniflow.backend.academic.infrastructure;

import com.uniflow.backend.academic.domain.Module;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ModuleRepository extends JpaRepository<Module, UUID> {
    List<Module> findAllBySemesterIdOrderByCodeAsc(UUID semesterId);
    List<Module> findAllByTeacherIdOrderByCodeAsc(UUID teacherId);
    List<Module> findAllBySchoolIdOrderByCodeAsc(UUID schoolId);
    Optional<Module> findBySemesterIdAndCode(UUID semesterId, String code);
}
