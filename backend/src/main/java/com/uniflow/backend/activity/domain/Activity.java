package com.uniflow.backend.activity.domain;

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
@Table(name = "activities")
public class Activity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "school_id", nullable = false)
    private UUID schoolId;

    @Column(name = "module_id", nullable = false)
    private UUID moduleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ActivityType type;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(name = "estimated_hours", nullable = false, precision = 5, scale = 2)
    private BigDecimal estimatedHours = BigDecimal.ZERO;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weight = BigDecimal.ZERO;

    @Column(name = "manual_priority")
    private Short manualPriority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ActivityStatus status = ActivityStatus.DRAFT;

    @Column(name = "allow_student_groups", nullable = false)
    private boolean allowStudentGroups = true;

    @Column(name = "max_group_size")
    private Short maxGroupSize;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Version
    @Column(nullable = false)
    private long version;

    protected Activity() {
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

    public Activity(
            UUID schoolId,
            UUID moduleId,
            ActivityType type,
            String title,
            String description,
            Instant startsAt,
            Instant dueAt,
            BigDecimal estimatedHours,
            BigDecimal weight,
            Short manualPriority,
            boolean allowStudentGroups,
            Short maxGroupSize,
            UUID createdBy
    ) {
        this.schoolId = schoolId;
        this.moduleId = moduleId;
        this.type = type;
        this.title = title;
        this.description = description;
        this.startsAt = startsAt;
        this.dueAt = dueAt;
        this.estimatedHours = estimatedHours == null ? BigDecimal.ZERO : estimatedHours;
        this.weight = weight == null ? BigDecimal.ZERO : weight;
        this.manualPriority = manualPriority;
        this.allowStudentGroups = allowStudentGroups;
        this.maxGroupSize = maxGroupSize;
        this.createdBy = createdBy;
    }

    public void update(
            ActivityType type,
            String title,
            String description,
            Instant startsAt,
            Instant dueAt,
            BigDecimal estimatedHours,
            BigDecimal weight,
            Short manualPriority,
            boolean allowStudentGroups,
            Short maxGroupSize,
            Instant updatedAt
    ) {
        this.type = type;
        this.title = title;
        this.description = description;
        this.startsAt = startsAt;
        this.dueAt = dueAt;
        this.estimatedHours = estimatedHours == null ? BigDecimal.ZERO : estimatedHours;
        this.weight = weight == null ? BigDecimal.ZERO : weight;
        this.manualPriority = manualPriority;
        this.allowStudentGroups = allowStudentGroups;
        this.maxGroupSize = maxGroupSize;
        this.updatedAt = updatedAt;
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

    public ActivityType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getDueAt() {
        return dueAt;
    }

    public BigDecimal getEstimatedHours() {
        return estimatedHours;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public Short getManualPriority() {
        return manualPriority;
    }

    public ActivityStatus getStatus() {
        return status;
    }

    public void setStatus(ActivityStatus status) {
        this.status = status;
    }

    public boolean isAllowStudentGroups() {
        return allowStudentGroups;
    }

    public Short getMaxGroupSize() {
        return maxGroupSize;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public long getVersion() {
        return version;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Activity activity)) return false;
        return Objects.equals(id, activity.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
