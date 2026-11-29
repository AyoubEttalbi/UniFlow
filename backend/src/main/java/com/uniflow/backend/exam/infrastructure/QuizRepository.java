package com.uniflow.backend.exam.infrastructure;

import com.uniflow.backend.exam.domain.Quiz;
import com.uniflow.backend.exam.domain.QuizStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuizRepository extends JpaRepository<Quiz, UUID> {

    List<Quiz> findAllByModuleIdAndStatusOrderByCreatedAtDesc(UUID moduleId, QuizStatus status);
}
