package com.uniflow.backend.evaluation.infrastructure;

import com.uniflow.backend.evaluation.domain.Grade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GradeRepository extends JpaRepository<Grade, UUID> {

    Optional<Grade> findByModuleIdAndStudentIdAndActivityId(UUID moduleId, UUID studentId, UUID activityId);

    Optional<Grade> findByModuleIdAndStudentIdAndActivityIdIsNull(UUID moduleId, UUID studentId);

    List<Grade> findAllByStudentIdOrderByCreatedAtDesc(UUID studentId);

    List<Grade> findAllByModuleIdOrderByCreatedAtDesc(UUID moduleId);
}
