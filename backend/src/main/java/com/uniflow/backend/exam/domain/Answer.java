package com.uniflow.backend.exam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "answers")
public class Answer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "attempt_id", nullable = false)
    private UUID attemptId;

    @Column(name = "question_id", nullable = false)
    private UUID questionId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String response;

    @Column(name = "is_correct")
    private Boolean correct;

    @Column(name = "points_awarded", precision = 4, scale = 2)
    private BigDecimal pointsAwarded;

    @Column(columnDefinition = "text")
    private String feedback;

    @Column(name = "answered_at", nullable = false)
    private Instant answeredAt = Instant.now();

    protected Answer() {
    }

    public Answer(UUID attemptId, UUID questionId, String response, boolean correct,
                  BigDecimal pointsAwarded, String feedback, Instant now) {
        this.attemptId = attemptId;
        this.questionId = questionId;
        this.response = response;
        this.correct = correct;
        this.pointsAwarded = pointsAwarded;
        this.feedback = feedback;
        this.answeredAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAttemptId() {
        return attemptId;
    }

    public UUID getQuestionId() {
        return questionId;
    }

    public String getResponse() {
        return response;
    }

    public Boolean getCorrect() {
        return correct;
    }

    public BigDecimal getPointsAwarded() {
        return pointsAwarded;
    }

    public String getFeedback() {
        return feedback;
    }

    public Instant getAnsweredAt() {
        return answeredAt;
    }
}
