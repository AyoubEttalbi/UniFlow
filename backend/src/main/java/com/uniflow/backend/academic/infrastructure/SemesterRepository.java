package com.uniflow.backend.academic.infrastructure;

import com.uniflow.backend.academic.domain.Semester;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SemesterRepository extends JpaRepository<Semester, UUID> {
    List<Semester> findAllByAcademicYearIdOrderByNumberAsc(UUID academicYearId);
    Optional<Semester> findByAcademicYearIdAndNumber(UUID academicYearId, short number);
}
