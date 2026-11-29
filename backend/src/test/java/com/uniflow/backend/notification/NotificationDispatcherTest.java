package com.uniflow.backend.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.common.port.DeadlineSource;
import com.uniflow.backend.common.port.NotificationPushPort;
import com.uniflow.backend.notification.application.DeadlineNotificationJob;
import com.uniflow.backend.notification.application.NotificationDispatcher;
import com.uniflow.backend.notification.application.NotificationPreferenceService;
import com.uniflow.backend.notification.domain.Notification;
import com.uniflow.backend.notification.domain.NotificationPreference;
import com.uniflow.backend.notification.infrastructure.NotificationRepository;
import com.uniflow.shared.dto.NotificationEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationDispatcherTest {

    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");
    private final UUID userId = UUID.randomUUID();
    private final UUID schoolId = UUID.randomUUID();
    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final NotificationPreferenceService preferenceService = mock(NotificationPreferenceService.class);
    private final NotificationPushPort pushPort = mock(NotificationPushPort.class);
    private final NotificationDispatcher dispatcher = new NotificationDispatcher(
            repository, preferenceService, pushPort, new ObjectMapper(),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void persistsAndPushesWhenDeliveryIsImmediate() {
        when(preferenceService.getOrCreate(userId)).thenReturn(preference(null, null, new String[0]));
        when(repository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        dispatcher.dispatch(schoolId, userId, null, "DEADLINE_SOON", "Deadline soon", "Due",
                Map.of("activityId", UUID.randomUUID()), "deadline-1", NOW);
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getDeliverAt()).isEqualTo(NOW);
        verify(pushPort).push(org.mockito.ArgumentMatchers.eq(userId), any(NotificationEvent.class));
    }

    @Test
    void skipsMutedTypesAndDuplicates() {
        when(preferenceService.getOrCreate(userId)).thenReturn(preference(null, null, new String[]{"DEADLINE_SOON"}));
        dispatcher.dispatch(schoolId, userId, null, "DEADLINE_SOON", "Deadline", "Due",
                Map.of(), "deadline-1", NOW);
        verify(repository, never()).saveAndFlush(any());

        when(preferenceService.getOrCreate(userId)).thenReturn(preference(null, null, new String[0]));
        when(repository.existsByUserIdAndTypeAndDedupKey(userId, "DEADLINE_SOON", "deadline-1")).thenReturn(true);
        dispatcher.dispatch(schoolId, userId, null, "DEADLINE_SOON", "Deadline", "Due",
                Map.of(), "deadline-1", NOW);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void quietHoursDeferPersistenceWithoutPushing() {
        Instant at = Instant.parse("2026-11-29T23:00:00Z");
        when(preferenceService.getOrCreate(userId)).thenReturn(
                preference(LocalTime.of(22, 0), LocalTime.of(6, 0), new String[0]));
        when(repository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        NotificationDispatcher lateDispatcher = new NotificationDispatcher(
                repository, preferenceService, pushPort, new ObjectMapper(),
                Clock.fixed(at, ZoneOffset.UTC));
        lateDispatcher.dispatch(schoolId, userId, null, "DEADLINE_SOON", "Deadline", "Due",
                Map.of(), "deadline-2", at);
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getDeliverAt()).isEqualTo(Instant.parse("2026-11-30T06:00:00Z"));
        verify(pushPort, never()).push(any(), any());
    }

    @Test
    void duplicateRaceIsTreatedAsNoOp() {
        when(preferenceService.getOrCreate(userId)).thenReturn(preference(null, null, new String[0]));
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));
        dispatcher.dispatch(schoolId, userId, null, "DEADLINE_SOON", "Deadline", "Due",
                Map.of(), "deadline-dup", NOW);
        verify(pushPort, never()).push(any(), any());
    }

    @Test
    void releaseJobPushesDeferredNotificationOnce() {
        Notification deferred = new Notification(schoolId, userId, null, "DEADLINE_SOON",
                "Deadline", "Due", "{\"activityId\":\"a\"}", "deferred", NOW,
                NOW.plusSeconds(3600), null);
        when(repository.findDueUnpushed(any(), any(Pageable.class))).thenReturn(List.of(deferred));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        DeadlineNotificationJob job = new DeadlineNotificationJob(
                mock(DeadlineSource.class), dispatcher, repository, Clock.fixed(NOW.plusSeconds(7200), ZoneOffset.UTC));
        job.releaseDeferred();
        verify(pushPort).push(org.mockito.ArgumentMatchers.eq(userId), any(NotificationEvent.class));
        assertThat(deferred.getPushedAt()).isEqualTo(NOW);
    }

    private NotificationPreference preference(LocalTime start, LocalTime end, String[] mutedTypes) {
        NotificationPreference preference = new NotificationPreference(userId, NOW);
        preference.update("UTC", start, end, false, mutedTypes, NOW);
        return preference;
    }
}
