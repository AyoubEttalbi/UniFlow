package com.uniflow.backend.evaluation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "grades")
public class Grade {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "module_id", nullable = false)
    private UUID moduleId;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "activity_id")
    private UUID activityId;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal score;

    @Column(name = "max_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxScore = BigDecimal.valueOf(20);

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private GradeSource source = GradeSource.TEACHER;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Grade() {
    }

    public Grade(UUID moduleId, UUID studentId, UUID activityId, BigDecimal score,
                 BigDecimal maxScore, GradeSource source) {
        this.moduleId = moduleId;
        this.studentId = studentId;
        this.activityId = activityId;
        this.score = score;
        this.maxScore = maxScore == null ? BigDecimal.valueOf(20) : maxScore;
        this.source = source == null ? GradeSource.TEACHER : source;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void update(BigDecimal score, BigDecimal maxScore, GradeSource source, Instant publishedAt) {
        this.score = score;
        this.maxScore = maxScore;
        this.source = source;
        this.publishedAt = publishedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getModuleId() {
        return moduleId;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public UUID getActivityId() {
        return activityId;
    }

    public BigDecimal getScore() {
        return score;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public GradeSource getSource() {
        return source;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
