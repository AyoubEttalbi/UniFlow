package com.uniflow.backend.academic.infrastructure;

import com.uniflow.backend.academic.domain.Enrollment;
import com.uniflow.backend.academic.domain.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    List<Enrollment> findAllByModuleIdAndStatus(UUID moduleId, EnrollmentStatus status);
    List<Enrollment> findAllByStudentIdAndStatus(UUID studentId, EnrollmentStatus status);
    Optional<Enrollment> findByModuleIdAndStudentId(UUID moduleId, UUID studentId);
    boolean existsByModuleIdAndStudentIdAndStatus(UUID moduleId, UUID studentId, EnrollmentStatus status);
}
