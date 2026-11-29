package com.uniflow.backend.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "notification_preferences")
public class NotificationPreference {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false, length = 64)
    private String timezone = "UTC";

    @Column(name = "quiet_hours_start")
    private LocalTime quietHoursStart;

    @Column(name = "quiet_hours_end")
    private LocalTime quietHoursEnd;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "muted_types", columnDefinition = "text[]", nullable = false)
    private String[] mutedTypes = new String[0];

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected NotificationPreference() {
    }

    public NotificationPreference(UUID userId, Instant updatedAt) {
        this.userId = userId;
        this.updatedAt = updatedAt;
    }

    public void update(String timezone, LocalTime quietHoursStart, LocalTime quietHoursEnd,
                       boolean emailEnabled, String[] mutedTypes, Instant updatedAt) {
        this.timezone = timezone;
        this.quietHoursStart = quietHoursStart;
        this.quietHoursEnd = quietHoursEnd;
        this.emailEnabled = emailEnabled;
        this.mutedTypes = mutedTypes == null ? new String[0] : mutedTypes;
        this.updatedAt = updatedAt;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getTimezone() {
        return timezone;
    }

    public LocalTime getQuietHoursStart() {
        return quietHoursStart;
    }

    public LocalTime getQuietHoursEnd() {
        return quietHoursEnd;
    }

    public boolean isEmailEnabled() {
        return emailEnabled;
    }

    public String[] getMutedTypes() {
        return Arrays.copyOf(mutedTypes, mutedTypes.length);
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NotificationPreference that)) return false;
        return Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId);
    }
}
