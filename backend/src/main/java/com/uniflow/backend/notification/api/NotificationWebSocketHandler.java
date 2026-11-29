package com.uniflow.backend.notification.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.common.port.NotificationPushPort;
import com.uniflow.shared.dto.NotificationEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class NotificationWebSocketHandler extends TextWebSocketHandler implements NotificationPushPort {

    private static final long STALE_SESSION_MS = 90_000;

    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Map<UUID, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();
    private final Map<String, Long> lastPong = new ConcurrentHashMap<>();

    @Value("${app.notification.websocket-heartbeat-ms:25000}")
    private long heartbeatMs;

    public NotificationWebSocketHandler(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        UUID userId = (UUID) session.getAttributes().get("userId");
        if (userId == null) {
            close(session);
            return;
        }
        sessions.computeIfAbsent(userId, ignored -> ConcurrentHashMap.newKeySet()).add(session);
        lastPong.put(session.getId(), clock.millis());
    }

    @Override
    public void handleMessage(WebSocketSession session, WebSocketMessage<?> message) {
        lastPong.put(session.getId(), clock.millis());
        try {
            synchronized (session) {
                if (message instanceof TextMessage) {
                    session.sendMessage(new TextMessage("{\"type\":\"PONG\"}"));
                }
            }
        } catch (IOException | RuntimeException exception) {
            remove(session);
        }
    }

    @Override
    protected void handlePongMessage(WebSocketSession session, org.springframework.web.socket.PongMessage message) {
        lastPong.put(session.getId(), clock.millis());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        remove(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        remove(session);
    }

    @Override
    public void push(UUID userId, NotificationEvent event) {
        Set<WebSocketSession> userSessions = sessions.get(userId);
        if (userSessions == null || userSessions.isEmpty()) {
            return;
        }
        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Could not serialize notification event", exception);
        }
        for (WebSocketSession session : userSessions) {
            try {
                synchronized (session) {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage(payload));
                    }
                }
            } catch (IOException | RuntimeException exception) {
                remove(session);
            }
        }
    }

    @Scheduled(fixedDelayString = "${app.notification.websocket-heartbeat-ms:25000}")
    public void heartbeat() {
        Instant now = clock.instant();
        for (Set<WebSocketSession> userSessions : sessions.values()) {
            for (WebSocketSession session : userSessions) {
                long seen = lastPong.getOrDefault(session.getId(), now.toEpochMilli());
                if (now.toEpochMilli() - seen > STALE_SESSION_MS) {
                    close(session);
                    continue;
                }
                try {
                    synchronized (session) {
                        if (session.isOpen()) {
                            session.sendMessage(new PingMessage(ByteBuffer.wrap(new byte[]{1})));
                        }
                    }
                } catch (IOException | RuntimeException exception) {
                    remove(session);
                }
            }
        }
    }

    private void remove(WebSocketSession session) {
        UUID userId = (UUID) session.getAttributes().get("userId");
        if (userId != null) {
            sessions.computeIfPresent(userId, (ignored, userSessions) -> {
                userSessions.remove(session);
                return userSessions.isEmpty() ? null : userSessions;
            });
        }
        lastPong.remove(session.getId());
    }

    private void close(WebSocketSession session) {
        try {
            session.close(CloseStatus.POLICY_VIOLATION);
        } catch (IOException ignored) {
        }
        remove(session);
    }
}
