package com.uniflow.backend.notification.application;

import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.port.AuditPort;
import com.uniflow.backend.common.security.RequestContext;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.notification.domain.NotificationPreference;
import com.uniflow.backend.notification.infrastructure.NotificationPreferenceRepository;
import com.uniflow.shared.dto.NotificationPreferenceRequest;
import com.uniflow.shared.dto.NotificationPreferenceResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository repository;
    private final Clock clock;
    private final AuditPort auditPort;

    public NotificationPreferenceService(NotificationPreferenceRepository repository,
                                         Clock clock,
                                         AuditPort auditPort) {
        this.repository = repository;
        this.clock = clock;
        this.auditPort = auditPort;
    }

    @Transactional
    public NotificationPreference getOrCreate(UUID userId) {
        return repository.findById(userId).orElseGet(() -> {
            try {
                return repository.saveAndFlush(new NotificationPreference(userId, clock.instant()));
            } catch (DataIntegrityViolationException concurrentCreation) {
                return repository.findById(userId)
                        .orElseThrow(() -> concurrentCreation);
            }
        });
    }

    @Transactional
    public NotificationPreferenceResponse get(SecurityPrincipal principal) {
        return toResponse(getOrCreate(principal.userId()));
    }

    @Transactional
    public NotificationPreferenceResponse update(SecurityPrincipal principal,
                                                 NotificationPreferenceRequest request) {
        NotificationPreference preference = getOrCreate(principal.userId());
        String timezone = parseTimezone(request.timezone());
        LocalTime start = parseTime(request.quietHoursStart());
        LocalTime end = parseTime(request.quietHoursEnd());
        if ((start == null) != (end == null)) {
            throw ApiException.badRequest("INVALID_QUIET_HOURS", "Quiet hours must be both set or both empty");
        }
        if (start != null && start.equals(end)) {
            throw ApiException.badRequest("INVALID_QUIET_HOURS", "Quiet hours must cover a non-empty interval");
        }
        String[] mutedTypes = request.mutedTypes().stream()
                .map(value -> value.trim().toUpperCase(Locale.ROOT))
                .filter(value -> !value.isBlank())
                .distinct()
                .limit(40)
                .toArray(String[]::new);
        for (String type : mutedTypes) {
            if (type.length() > 40) {
                throw ApiException.badRequest("INVALID_MUTED_TYPE", "Notification type is too long");
            }
        }
        preference.update(timezone, start, end, request.emailEnabled(), mutedTypes, clock.instant());
        repository.saveAndFlush(preference);
        auditPort.record(principal.schoolId(), principal.userId(), "NOTIFICATION_PREFERENCES_UPDATED",
                "USER", principal.userId(), RequestContext.clientIp(), RequestContext.userAgent(), null);
        return toResponse(preference);
    }

    private NotificationPreferenceResponse toResponse(NotificationPreference preference) {
        return new NotificationPreferenceResponse(
                preference.getTimezone(),
                preference.getQuietHoursStart() == null ? null : preference.getQuietHoursStart().toString(),
                preference.getQuietHoursEnd() == null ? null : preference.getQuietHoursEnd().toString(),
                preference.isEmailEnabled(),
                Arrays.asList(preference.getMutedTypes()),
                preference.getUpdatedAt()
        );
    }

    private String parseTimezone(String value) {
        if (value == null || value.isBlank()) {
            return "UTC";
        }
        try {
            return ZoneId.of(value.trim()).getId();
        } catch (RuntimeException exception) {
            throw ApiException.badRequest("INVALID_TIMEZONE", "Unknown timezone");
        }
    }

    private LocalTime parseTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(value.trim());
        } catch (RuntimeException exception) {
            throw ApiException.badRequest("INVALID_QUIET_HOURS", "Quiet hours must use HH:mm format");
        }
    }
}
