package com.uniflow.backend.academic.infrastructure;

import com.uniflow.backend.academic.domain.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, UUID> {
    List<AcademicYear> findAllBySchoolIdOrderByStartsOnDesc(UUID schoolId);
    Optional<AcademicYear> findBySchoolIdAndLabel(UUID schoolId, String label);
    Optional<AcademicYear> findBySchoolIdAndIsCurrentTrue(UUID schoolId);
}
