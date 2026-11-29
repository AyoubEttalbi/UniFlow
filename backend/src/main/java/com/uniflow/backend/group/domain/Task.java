package com.uniflow.backend.group.domain;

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
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "tasks")
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "assignee_member_id")
    private UUID assigneeMemberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TaskStatus status = TaskStatus.PENDING;

    @Column(name = "progress_percent", nullable = false)
    private short progressPercent;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weight = BigDecimal.ZERO;

    @Column(name = "estimated_hours", nullable = false, precision = 6, scale = 2)
    private BigDecimal estimatedHours = BigDecimal.ZERO;

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "is_milestone", nullable = false)
    private boolean milestone;

    @Column(name = "blocked_by_task_id")
    private UUID blockedByTaskId;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Task() {
    }

    public Task(UUID groupId, String title, String description, BigDecimal weight,
                BigDecimal estimatedHours, Instant dueAt, boolean milestone,
                UUID blockedByTaskId, UUID createdBy) {
        this.groupId = groupId;
        this.title = title;
        this.description = description;
        this.weight = weight == null ? BigDecimal.ZERO : weight;
        this.estimatedHours = estimatedHours == null ? BigDecimal.ZERO : estimatedHours;
        this.dueAt = dueAt;
        this.milestone = milestone;
        this.blockedByTaskId = blockedByTaskId;
        this.createdBy = createdBy;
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

    public void update(String title, String description, UUID assigneeMemberId, TaskStatus status,
                       int progressPercent, BigDecimal weight, BigDecimal estimatedHours,
                       Instant dueAt, boolean milestone, UUID blockedByTaskId, Instant now) {
        this.title = title;
        this.description = description;
        this.assigneeMemberId = assigneeMemberId;
        this.status = status;
        this.progressPercent = (short) progressPercent;
        this.weight = weight == null ? BigDecimal.ZERO : weight;
        this.estimatedHours = estimatedHours == null ? BigDecimal.ZERO : estimatedHours;
        this.dueAt = dueAt;
        this.milestone = milestone;
        this.blockedByTaskId = blockedByTaskId;
        if (status == TaskStatus.COMPLETED || status == TaskStatus.SUBMITTED || status == TaskStatus.APPROVED) {
            if (completedAt == null) {
                completedAt = now;
            }
            this.progressPercent = 100;
        } else {
            completedAt = null;
        }
        if (status == TaskStatus.SUBMITTED || status == TaskStatus.APPROVED) {
            if (submittedAt == null) {
                submittedAt = now;
            }
        }
        if (status == TaskStatus.APPROVED) {
            if (approvedAt == null) {
                approvedAt = now;
            }
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public UUID getAssigneeMemberId() {
        return assigneeMemberId;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public short getProgressPercent() {
        return progressPercent;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public BigDecimal getEstimatedHours() {
        return estimatedHours;
    }

    public Instant getDueAt() {
        return dueAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public boolean isMilestone() {
        return milestone;
    }

    public UUID getBlockedByTaskId() {
        return blockedByTaskId;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Task task)) return false;
        return Objects.equals(id, task.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
