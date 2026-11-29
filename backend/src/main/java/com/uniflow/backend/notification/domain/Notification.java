package com.uniflow.backend.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "school_id", nullable = false)
    private UUID schoolId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "activity_id")
    private UUID activityId;

    @Column(nullable = false, length = 40)
    private String type;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb")
    private String payload;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "dedup_key", length = 200)
    private String dedupKey;

    @Column(name = "deliver_at", nullable = false)
    private Instant deliverAt;

    @Column(name = "pushed_at")
    private Instant pushedAt;

    protected Notification() {
    }

    public Notification(UUID schoolId, UUID userId, String type, String title, String body, Instant createdAt) {
        this(schoolId, userId, null, type, title, body, null, createdAt, null);
    }

    public Notification(
            UUID schoolId,
            UUID userId,
            UUID activityId,
            String type,
            String title,
            String body,
            String payload,
            Instant createdAt,
            Instant expiresAt
    ) {
        this(schoolId, userId, activityId, type, title, body, payload, null, createdAt, createdAt, expiresAt);
    }

    public Notification(
            UUID schoolId,
            UUID userId,
            UUID activityId,
            String type,
            String title,
            String body,
            String payload,
            String dedupKey,
            Instant createdAt,
            Instant deliverAt,
            Instant expiresAt
    ) {
        this.schoolId = schoolId;
        this.userId = userId;
        this.activityId = activityId;
        this.type = type;
        this.title = title;
        this.body = body;
        this.payload = payload;
        this.dedupKey = dedupKey;
        this.createdAt = createdAt;
        this.deliverAt = deliverAt == null ? createdAt : deliverAt;
        this.expiresAt = expiresAt;
    }

    public void markRead(Instant readAt) {
        if (this.readAt == null) {
            this.readAt = readAt;
        }
    }

    public void markPushed(Instant pushedAt) {
        if (this.pushedAt == null) {
            this.pushedAt = pushedAt;
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getSchoolId() {
        return schoolId;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getActivityId() {
        return activityId;
    }

    public String getPayload() {
        return payload;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public Instant getReadAt() {
        return readAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public String getDedupKey() {
        return dedupKey;
    }

    public Instant getDeliverAt() {
        return deliverAt;
    }

    public Instant getPushedAt() {
        return pushedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Notification that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
