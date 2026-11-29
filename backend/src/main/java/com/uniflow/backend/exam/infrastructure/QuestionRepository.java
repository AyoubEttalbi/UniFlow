package com.uniflow.backend.exam.infrastructure;

import com.uniflow.backend.exam.domain.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface QuestionRepository extends JpaRepository<Question, UUID> {

    List<Question> findAllByQuizIdOrderByPositionAsc(UUID quizId);

    List<Question> findAllByQuizIdInOrderByPositionAsc(Collection<UUID> quizIds);
}
