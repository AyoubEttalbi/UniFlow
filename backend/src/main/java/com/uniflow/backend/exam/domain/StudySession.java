package com.uniflow.backend.exam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "study_sessions")
public class StudySession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "module_id", nullable = false)
    private UUID moduleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 16)
    private StudyActivityType activityType;

    @Column(name = "source_id")
    private UUID sourceId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(nullable = false)
    private int minutes;

    protected StudySession() {
    }

    public StudySession(UUID studentId, UUID moduleId, StudyActivityType activityType, UUID sourceId,
                        Instant startedAt, Instant endedAt, int minutes) {
        this.studentId = studentId;
        this.moduleId = moduleId;
        this.activityType = activityType;
        this.sourceId = sourceId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.minutes = minutes;
    }

    public UUID getId() {
        return id;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public UUID getModuleId() {
        return moduleId;
    }

    public StudyActivityType getActivityType() {
        return activityType;
    }

    public UUID getSourceId() {
        return sourceId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public int getMinutes() {
        return minutes;
    }
}
