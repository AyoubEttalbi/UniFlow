package com.uniflow.backend.exam.domain;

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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quizzes")
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "school_id", nullable = false)
    private UUID schoolId;

    @Column(name = "module_id", nullable = false)
    private UUID moduleId;

    @Column(name = "material_version_id")
    private UUID materialVersionId;

    @Column(name = "activity_id")
    private UUID activityId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private QuizDifficulty difficulty;

    @Column(name = "generated_by", nullable = false, length = 8)
    private String generatedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private QuizStatus status;

    @Column(name = "time_limit_minutes")
    private Integer timeLimitMinutes;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Quiz() {
    }

    public Quiz(UUID schoolId, UUID moduleId, UUID materialVersionId, String title, String description,
                QuizDifficulty difficulty, String generatedBy, QuizStatus status, UUID createdBy, Instant now) {
        this.schoolId = schoolId;
        this.moduleId = moduleId;
        this.materialVersionId = materialVersionId;
        this.title = title;
        this.description = description;
        this.difficulty = difficulty;
        this.generatedBy = generatedBy;
        this.status = status;
        this.createdBy = createdBy;
        this.createdAt = now;
        this.updatedAt = now;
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

    public UUID getId() {
        return id;
    }

    public UUID getSchoolId() {
        return schoolId;
    }

    public UUID getModuleId() {
        return moduleId;
    }

    public UUID getMaterialVersionId() {
        return materialVersionId;
    }

    public UUID getActivityId() {
        return activityId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public QuizDifficulty getDifficulty() {
        return difficulty;
    }

    public String getGeneratedBy() {
        return generatedBy;
    }

    public QuizStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
