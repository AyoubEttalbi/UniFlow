package com.uniflow.backend.exam.infrastructure;

import com.uniflow.backend.exam.domain.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface StudySessionRepository extends JpaRepository<StudySession, UUID> {

    List<StudySession> findAllByStudentIdAndModuleIdAndStartedAtAfter(
            UUID studentId, UUID moduleId, Instant since);
}
