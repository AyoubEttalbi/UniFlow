package com.uniflow.desktop;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.shared.dto.NotificationEvent;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public final class NotificationWebSocketClient {

    private static final long HEARTBEAT_SECONDS = 25;

    private final String wsUri;
    private final ObjectMapper objectMapper;
    private final Consumer<NotificationEvent> onEvent;
    private final Runnable onConnected;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "uniflow-notification-ws");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicReference<String> accessToken = new AtomicReference<>();
    private final AtomicReference<WebSocket> socket = new AtomicReference<>();
    private final AtomicLong reconnectSeconds = new AtomicLong(1);
    private final AtomicBoolean stopped = new AtomicBoolean();

    public NotificationWebSocketClient(String apiBase, String accessToken, ObjectMapper objectMapper,
                                       Consumer<NotificationEvent> onEvent, Runnable onConnected) {
        String normalized = apiBase == null ? "http://localhost:8090" : apiBase;
        this.wsUri = normalized.replaceFirst("^http://", "ws://").replaceFirst("^https://", "wss://")
                + "/ws/notifications";
        this.accessToken.set(accessToken);
        this.objectMapper = objectMapper;
        this.onEvent = onEvent;
        this.onConnected = onConnected;
    }

    public void start() {
        stopped.set(false);
        executor.execute(this::connect);
        executor.scheduleAtFixedRate(this::heartbeat, HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS);
    }

    public void updateToken(String token) {
        this.accessToken.set(token);
        WebSocket current = socket.getAndSet(null);
        if (current != null) {
            current.abort();
        }
        if (!stopped.get()) {
            executor.execute(this::connect);
        }
    }

    public void stop() {
        stopped.set(true);
        WebSocket current = socket.getAndSet(null);
        if (current != null) {
            current.sendClose(WebSocket.NORMAL_CLOSURE, "logout");
        }
        executor.shutdownNow();
    }

    private void connect() {
        if (stopped.get()) {
            return;
        }
        String token = accessToken.get();
        if (token == null || token.isBlank()) {
            scheduleReconnect();
            return;
        }
        try {
            httpClient.newWebSocketBuilder()
                    .header("Authorization", "Bearer " + token)
                    .connectTimeout(Duration.ofSeconds(5))
                    .buildAsync(URI.create(wsUri), new Listener())
                    .whenComplete((webSocket, error) -> {
                        if (error != null || webSocket == null) {
                            scheduleReconnect();
                        } else {
                            socket.set(webSocket);
                            reconnectSeconds.set(1);
                            onConnected.run();
                        }
                    });
        } catch (RuntimeException exception) {
            scheduleReconnect();
        }
    }

    private void heartbeat() {
        WebSocket current = socket.get();
        if (current == null || stopped.get()) {
            return;
        }
        current.sendPing(ByteBuffer.wrap(new byte[]{1})).whenComplete((ignored, error) -> {
            if (error != null) {
                current.abort();
                scheduleReconnect();
            }
        });
    }

    private void scheduleReconnect() {
        if (stopped.get()) {
            return;
        }
        long delay = reconnectSeconds.getAndUpdate(value -> Math.min(value * 2, 30));
        executor.schedule(this::connect, delay, TimeUnit.SECONDS);
    }

    private final class Listener implements WebSocket.Listener {

        private final StringBuilder text = new StringBuilder();

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            text.append(data);
            if (last) {
                String frame = text.toString();
                text.setLength(0);
                if (!frame.isBlank() && !frame.contains("\"type\":\"PONG\"")) {
                    try {
                        NotificationEvent event = objectMapper.readValue(frame, NotificationEvent.class);
                        onEvent.accept(event);
                    } catch (Exception ignored) {
                    }
                }
            }
            webSocket.request(1);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            socket.compareAndSet(webSocket, null);
            scheduleReconnect();
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            socket.compareAndSet(webSocket, null);
            scheduleReconnect();
            return CompletableFuture.completedFuture(null);
        }
    }
}
