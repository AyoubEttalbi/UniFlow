package com.uniflow.backend.resource.domain;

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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "materials")
public class Material {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "school_id", nullable = false)
    private UUID schoolId;

    @Column(name = "module_id", nullable = false)
    private UUID moduleId;

    @Column(name = "activity_id")
    private UUID activityId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MaterialType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MaterialVisibility visibility;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MaterialStatus status;

    @Column(name = "uploaded_by", nullable = false)
    private UUID uploadedBy;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "current_version_no", nullable = false)
    private int currentVersionNo;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Material() {
    }

    public Material(UUID schoolId, UUID moduleId, UUID activityId, String title, String description,
                    MaterialType type, MaterialVisibility visibility, MaterialStatus status,
                    UUID uploadedBy, Instant now) {
        this.schoolId = schoolId;
        this.moduleId = moduleId;
        this.activityId = activityId;
        this.title = title;
        this.description = description;
        this.type = type;
        this.visibility = visibility;
        this.status = status;
        this.uploadedBy = uploadedBy;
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

    public void publish(UUID approverId, Instant now) {
        this.status = MaterialStatus.PUBLISHED;
        this.approvedBy = approverId;
        this.updatedAt = now;
    }

    public void addVersion(int versionNo) {
        this.currentVersionNo = versionNo;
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

    public UUID getActivityId() {
        return activityId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public MaterialType getType() {
        return type;
    }

    public MaterialVisibility getVisibility() {
        return visibility;
    }

    public MaterialStatus getStatus() {
        return status;
    }

    public UUID getUploadedBy() {
        return uploadedBy;
    }

    public UUID getApprovedBy() {
        return approvedBy;
    }

    public int getCurrentVersionNo() {
        return currentVersionNo;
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
}
