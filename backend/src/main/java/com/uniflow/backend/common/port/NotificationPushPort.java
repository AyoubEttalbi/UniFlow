package com.uniflow.backend.common.port;

import com.uniflow.shared.dto.NotificationEvent;

import java.util.UUID;

public interface NotificationPushPort {
    void push(UUID userId, NotificationEvent event);
}
