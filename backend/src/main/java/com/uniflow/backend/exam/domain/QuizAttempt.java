package com.uniflow.backend.exam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quiz_attempts")
public class QuizAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "quiz_id", nullable = false)
    private UUID quizId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AttemptStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(precision = 5, scale = 2)
    private BigDecimal score;

    @Column(name = "max_score", precision = 5, scale = 2)
    private BigDecimal maxScore;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    protected QuizAttempt() {
    }

    public QuizAttempt(UUID quizId, UUID studentId, Instant now) {
        this.quizId = quizId;
        this.studentId = studentId;
        this.status = AttemptStatus.IN_PROGRESS;
        this.startedAt = now;
    }

    public void submit(BigDecimal score, BigDecimal maxScore, Instant now) {
        this.status = AttemptStatus.SUBMITTED;
        this.score = score;
        this.maxScore = maxScore;
        this.submittedAt = now;
        this.durationSeconds = (int) Math.max(0, Duration.between(startedAt, now).getSeconds());
    }

    public UUID getId() {
        return id;
    }

    public UUID getQuizId() {
        return quizId;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public AttemptStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public BigDecimal getScore() {
        return score;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }
}
