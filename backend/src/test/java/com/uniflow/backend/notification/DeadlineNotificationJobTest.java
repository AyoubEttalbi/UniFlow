package com.uniflow.backend.notification;

import com.uniflow.backend.common.port.DeadlineSource;
import com.uniflow.backend.notification.application.DeadlineNotificationJob;
import com.uniflow.backend.notification.application.NotificationDispatcher;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeadlineNotificationJobTest {

    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");

    @Test
    void scanUsesRoundedHoursAndDueDateScopedDedupKey() {
        DeadlineSource source = mock(DeadlineSource.class);
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        UUID activityId = UUID.randomUUID();
        UUID schoolId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        Instant dueAt = NOW.plus(Duration.ofMinutes(90));
        when(source.findUpcoming(any(), any())).thenReturn(List.of(new DeadlineSource.DeadlineCandidate(
                activityId, schoolId, UUID.randomUUID(), "CS", "EXAM", "Midterm", dueAt, List.of(studentId))));
        DeadlineNotificationJob job = new DeadlineNotificationJob(
                source, dispatcher, mock(NotificationRepository.class), Clock.fixed(NOW, ZoneOffset.UTC));
        ReflectionTestUtils.setField(job, "horizonHours", 48L);

        job.scan();

        ArgumentCaptor<String> title = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> dedupKey = ArgumentCaptor.forClass(String.class);
        verify(dispatcher).dispatch(eq(schoolId), eq(studentId), eq(activityId), eq("DEADLINE_SOON"),
                title.capture(), anyString(), any(Map.class), dedupKey.capture(), eq(NOW));
        assertThat(title.getValue()).startsWith("Deadline in 2h");
        assertThat(dedupKey.getValue()).contains(dueAt.toString());
    }

    @Test
    void closedJobSkipsScanning() {
        DeadlineSource source = mock(DeadlineSource.class);
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        DeadlineNotificationJob job = new DeadlineNotificationJob(
                source, dispatcher, mock(NotificationRepository.class), Clock.fixed(NOW, ZoneOffset.UTC));
        job.stop();
        job.scan();
        verify(source, org.mockito.Mockito.never()).findUpcoming(any(), any());
    }
}
