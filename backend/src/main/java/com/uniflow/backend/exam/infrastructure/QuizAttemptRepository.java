package com.uniflow.backend.exam.infrastructure;

import com.uniflow.backend.exam.domain.QuizAttempt;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, UUID> {

    List<QuizAttempt> findAllByStudentIdAndQuizIdOrderByStartedAtDesc(UUID studentId, UUID quizId);

    List<QuizAttempt> findAllByStudentIdOrderByStartedAtDesc(UUID studentId);

    List<QuizAttempt> findAllByStudentIdAndStartedAtAfter(UUID studentId, Instant since);

    Optional<QuizAttempt> findFirstByIdAndStudentId(UUID id, UUID studentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from QuizAttempt t where t.id = :id and t.studentId = :studentId")
    Optional<QuizAttempt> findByIdAndStudentIdForUpdate(@Param("id") UUID id,
                                                        @Param("studentId") UUID studentId);

    @Query("select t from QuizAttempt t, Quiz q where t.quizId = q.id "
            + "and t.studentId = :studentId and q.moduleId = :moduleId and t.startedAt >= :since")
    List<QuizAttempt> findRecentByStudentAndModule(@Param("studentId") UUID studentId,
                                                   @Param("moduleId") UUID moduleId,
                                                   @Param("since") Instant since);
}
