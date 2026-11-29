package com.uniflow.backend.notification;

import com.uniflow.backend.notification.domain.QuietHoursPolicy;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class QuietHoursPolicyTest {

    @Test
    void overnightWindowDefersUntilEndAndReleasesOutside() {
        Instant at = Instant.parse("2026-11-29T23:00:00Z");
        Instant released = QuietHoursPolicy.releaseAt(at, "UTC", LocalTime.of(22, 0), LocalTime.of(6, 0));
        assertThat(released).isEqualTo(Instant.parse("2026-11-30T06:00:00Z"));
        assertThat(QuietHoursPolicy.releaseAt(Instant.parse("2026-11-29T12:00:00Z"),
                "UTC", LocalTime.of(22, 0), LocalTime.of(6, 0))).isNull();
    }

    @Test
    void sameDayWindowUsesInclusiveStartAndExclusiveEnd() {
        assertThat(QuietHoursPolicy.releaseAt(Instant.parse("2026-11-29T10:00:00Z"),
                "UTC", LocalTime.of(9, 0), LocalTime.of(12, 0)))
                .isEqualTo(Instant.parse("2026-11-29T12:00:00Z"));
        assertThat(QuietHoursPolicy.releaseAt(Instant.parse("2026-11-29T12:00:00Z"),
                "UTC", LocalTime.of(9, 0), LocalTime.of(12, 0))).isNull();
        assertThat(QuietHoursPolicy.releaseAt(Instant.parse("2026-11-29T08:59:00Z"),
                "UTC", LocalTime.of(9, 0), LocalTime.of(12, 0))).isNull();
    }

    @Test
    void invalidAndBlankTimezonesFallBackToUtc() {
        assertThat(QuietHoursPolicy.releaseAt(Instant.parse("2026-11-29T23:00:00Z"),
                "Not/AZone", LocalTime.of(22, 0), LocalTime.of(6, 0)))
                .isEqualTo(Instant.parse("2026-11-30T06:00:00Z"));
        assertThat(QuietHoursPolicy.releaseAt(Instant.parse("2026-11-29T23:00:00Z"),
                "", LocalTime.of(22, 0), LocalTime.of(6, 0)))
                .isEqualTo(Instant.parse("2026-11-30T06:00:00Z"));
    }

    @Test
    void overnightWindowBeforeEndUsesSameDayEnd() {
        Instant at = Instant.parse("2026-11-29T02:00:00Z");
        assertThat(QuietHoursPolicy.releaseAt(at, "UTC", LocalTime.of(22, 0), LocalTime.of(6, 0)))
                .isEqualTo(Instant.parse("2026-11-29T06:00:00Z"));
    }

    @Test
    void equalOrMissingBoundsNeverDefer() {
        assertThat(QuietHoursPolicy.releaseAt(Instant.parse("2026-11-29T23:00:00Z"),
                "UTC", LocalTime.of(22, 0), LocalTime.of(22, 0))).isNull();
        assertThat(QuietHoursPolicy.releaseAt(Instant.parse("2026-11-29T23:00:00Z"),
                "UTC", null, LocalTime.of(6, 0))).isNull();
    }
}
