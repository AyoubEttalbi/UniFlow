package com.uniflow.backend.notification.domain;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public final class QuietHoursPolicy {

    private QuietHoursPolicy() {
    }

    public static Instant releaseAt(Instant at, String timezone, LocalTime start, LocalTime end) {
        if (start == null || end == null || start.equals(end)) {
            return null;
        }
        ZoneId zone;
        try {
            zone = ZoneId.of(timezone == null || timezone.isBlank() ? "UTC" : timezone);
        } catch (RuntimeException exception) {
            zone = ZoneId.of("UTC");
        }
        ZonedDateTime local = at.atZone(zone);
        LocalTime now = local.toLocalTime();
        if (start.isBefore(end)) {
            if (!now.isBefore(start) && now.isBefore(end)) {
                return local.toLocalDate().atTime(end).atZone(zone).toInstant();
            }
            return null;
        }
        if (!now.isBefore(start)) {
            return local.toLocalDate().plusDays(1).atTime(end).atZone(zone).toInstant();
        }
        if (now.isBefore(end)) {
            return local.toLocalDate().atTime(end).atZone(zone).toInstant();
        }
        return null;
    }
}
