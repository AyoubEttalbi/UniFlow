package com.uniflow.backend.evaluation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "evaluations")
public class Evaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "submission_id")
    private UUID submissionId;

    @Column(name = "group_id")
    private UUID groupId;

    @Column(name = "member_id")
    private UUID memberId;

    @Column(name = "evaluator_id", nullable = false)
    private UUID evaluatorId;

    @Column(precision = 5, scale = 2)
    private BigDecimal score;

    @Column(name = "max_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxScore = BigDecimal.valueOf(100);

    @Column(columnDefinition = "text")
    private String feedback;

    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt = Instant.now();

    protected Evaluation() {
    }

    public Evaluation(UUID submissionId, UUID groupId, UUID memberId, UUID evaluatorId,
                      BigDecimal score, BigDecimal maxScore, String feedback, Instant evaluatedAt) {
        this.submissionId = submissionId;
        this.groupId = groupId;
        this.memberId = memberId;
        this.evaluatorId = evaluatorId;
        this.score = score;
        this.maxScore = maxScore == null ? BigDecimal.valueOf(100) : maxScore;
        this.feedback = feedback;
        this.evaluatedAt = evaluatedAt == null ? Instant.now() : evaluatedAt;
    }

    public void update(BigDecimal score, BigDecimal maxScore, String feedback, Instant evaluatedAt) {
        this.score = score;
        this.maxScore = maxScore == null ? BigDecimal.valueOf(100) : maxScore;
        this.feedback = feedback;
        this.evaluatedAt = evaluatedAt == null ? Instant.now() : evaluatedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSubmissionId() {
        return submissionId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public UUID getEvaluatorId() {
        return evaluatorId;
    }

    public BigDecimal getScore() {
        return score;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public String getFeedback() {
        return feedback;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }
}
