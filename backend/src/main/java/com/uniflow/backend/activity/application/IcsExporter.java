package com.uniflow.backend.activity.application;

import com.uniflow.shared.dto.CalendarEvent;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class IcsExporter {

    private static final DateTimeFormatter ICS_DATE =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final String CRLF = "\r\n";

    public String export(List<CalendarEvent> events, Instant generatedAt) {
        StringBuilder calendar = new StringBuilder();
        appendLine(calendar, "BEGIN:VCALENDAR");
        appendLine(calendar, "VERSION:2.0");
        appendLine(calendar, "PRODID:-//UniFlow//Academic Planner//EN");
        appendLine(calendar, "CALSCALE:GREGORIAN");
        appendLine(calendar, "METHOD:PUBLISH");
        appendLine(calendar, "X-WR-CALNAME:UniFlow Deadlines");

        for (CalendarEvent event : events) {
            if (event.dueAt() == null) {
                continue;
            }
            appendLine(calendar, "BEGIN:VEVENT");
            appendLine(calendar, "UID:" + event.activityId() + "@uniflow");
            appendLine(calendar, "DTSTAMP:" + ICS_DATE.format(generatedAt));
            appendLine(calendar, "DTSTART:" + ICS_DATE.format(event.dueAt()));
            appendLine(calendar, "DTEND:" + ICS_DATE.format(event.dueAt().plusSeconds(3600)));
            appendLine(calendar, "SUMMARY:" + escape(event.title()));
            appendLine(calendar, "DESCRIPTION:" + escape(description(event)));
            appendLine(calendar, "CATEGORIES:" + escape(event.type()));
            appendLine(calendar, "STATUS:CONFIRMED");
            appendLine(calendar, "X-UNIFLOW-MODULE:" + escape(event.moduleCode()));
            appendLine(calendar, "END:VEVENT");
        }

        appendLine(calendar, "END:VCALENDAR");
        return calendar.toString();
    }

    private String description(CalendarEvent event) {
        return event.moduleCode() + " " + event.moduleName() + " (" + event.type() + ")";
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace("\r", "\\n");
    }

    private void appendLine(StringBuilder target, String line) {
        List<String> folded = fold(line);
        for (int i = 0; i < folded.size(); i++) {
            if (i > 0) {
                target.append(' ');
            }
            target.append(folded.get(i)).append(CRLF);
        }
    }

    private List<String> fold(String line) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int currentBytes = 0;
        for (int index = 0; index < line.length(); ) {
            int codePoint = line.codePointAt(index);
            String character = new String(Character.toChars(codePoint));
            int characterBytes = character.getBytes(StandardCharsets.UTF_8).length;
            int limit = lines.isEmpty() ? 75 : 74;
            if (currentBytes + characterBytes > limit) {
                lines.add(current.toString());
                current.setLength(0);
                currentBytes = 0;
            }
            current.append(character);
            currentBytes += characterBytes;
            index += Character.charCount(codePoint);
        }
        lines.add(current.toString());
        return lines;
    }
}
