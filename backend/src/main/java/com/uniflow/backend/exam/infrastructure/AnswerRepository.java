package com.uniflow.backend.exam.infrastructure;

import com.uniflow.backend.exam.domain.Answer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AnswerRepository extends JpaRepository<Answer, UUID> {

    List<Answer> findAllByAttemptId(UUID attemptId);

    List<Answer> findAllByAttemptIdIn(Collection<UUID> attemptIds);

    @Query("select a.correct from Answer a, Question q, Quiz z "
            + "where a.questionId = q.id and q.quizId = z.id "
            + "and a.attemptId in (select t.id from QuizAttempt t where t.studentId = :studentId) "
            + "and z.moduleId = :moduleId and q.type = 'EXERCISE'")
    List<Boolean> findExerciseCorrectness(@Param("studentId") UUID studentId,
                                          @Param("moduleId") UUID moduleId);
}
