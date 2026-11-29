package com.uniflow.backend.activity;

import com.uniflow.backend.activity.application.IcsExporter;
import com.uniflow.shared.dto.CalendarEvent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class IcsExporterTest {

    private final IcsExporter exporter = new IcsExporter();

    @Test
    void exportsUtcEventsWithCrLfAndEscapedText() {
        CalendarEvent event = new CalendarEvent(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "Network TD; finish, review",
                "TD",
                "NET",
                "Networks",
                null,
                Instant.parse("2026-12-15T10:00:00Z"),
                "PUBLISHED",
                null,
                new BigDecimal("2.00")
        );

        String calendar = exporter.export(List.of(event), Instant.parse("2026-12-01T08:00:00Z"));

        assertThat(calendar).startsWith("BEGIN:VCALENDAR\r\n");
        assertThat(calendar).contains("DTSTART:20261215T100000Z\r\n");
        assertThat(calendar).contains("DTEND:20261215T110000Z\r\n");
        assertThat(calendar).contains("SUMMARY:Network TD\\; finish\\, review\r\n");
        assertThat(calendar).endsWith("END:VCALENDAR\r\n");
        assertThat(calendar.replace("\r\n", "")).doesNotContain("\n");
    }

    @Test
    void skipsEventsWithoutDeadline() {
        CalendarEvent event = new CalendarEvent(
                UUID.randomUUID(),
                "Reading",
                "COURSE",
                "JAVA",
                "Java",
                null,
                null,
                "PUBLISHED",
                null,
                new BigDecimal("3.00")
        );

        String calendar = exporter.export(List.of(event), Instant.parse("2026-12-01T08:00:00Z"));

        assertThat(calendar).doesNotContain("BEGIN:VEVENT");
        assertThat(calendar).contains("BEGIN:VCALENDAR");
    }

    @Test
    void foldsLongLinesToSeventyFiveOctets() {
        String longTitle = "A very long activity title ".repeat(8);
        CalendarEvent event = new CalendarEvent(
                UUID.randomUUID(),
                longTitle,
                "PROJECT",
                "JAVA",
                "Java",
                null,
                Instant.parse("2026-12-15T10:00:00Z"),
                "PUBLISHED",
                null,
                new BigDecimal("12.00")
        );

        String calendar = exporter.export(List.of(event), Instant.parse("2026-12-01T08:00:00Z"));

        for (String line : calendar.split("\r\n")) {
            assertThat(line.getBytes(StandardCharsets.UTF_8).length).isLessThanOrEqualTo(75);
        }
    }
    @Test
    void foldsMultibyteTextByOctetsAndSurvivesUnfolding() {
        String longTitle = "安全 ".repeat(60);
        CalendarEvent event = new CalendarEvent(
                UUID.randomUUID(),
                longTitle,
                "PROJECT",
                "JAVA",
                "Java",
                null,
                Instant.parse("2026-12-15T10:00:00Z"),
                "PUBLISHED",
                null,
                new BigDecimal("12.00")
        );

        String calendar = exporter.export(List.of(event), Instant.parse("2026-12-01T08:00:00Z"));
        List<String> lines = List.of(calendar.split("\r\n"));

        assertThat(lines).allSatisfy(line ->
                assertThat(line.getBytes(StandardCharsets.UTF_8).length).isLessThanOrEqualTo(75));

        String summary = lines.stream()
                .dropWhile(line -> !line.startsWith("SUMMARY:"))
                .findFirst()
                .orElseThrow();
        StringBuilder unfolded = new StringBuilder(summary.substring("SUMMARY:".length()));
        int i = lines.indexOf(summary) + 1;
        while (i < lines.size() && lines.get(i).startsWith(" ")) {
            unfolded.append(lines.get(i).substring(1));
            i++;
        }
        assertThat(unfolded.toString()).isEqualTo(longTitle);
    }

}
