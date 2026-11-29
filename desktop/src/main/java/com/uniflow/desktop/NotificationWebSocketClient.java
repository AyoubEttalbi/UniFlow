package com.uniflow.desktop;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.shared.dto.NotificationEvent;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Clock;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public final class NotificationWebSocketClient {

    private static final long HEARTBEAT_SECONDS = 25;
    private static final long STALE_SECONDS = 90;

    private final String wsUri;
    private final ObjectMapper objectMapper;
    private final Consumer<NotificationEvent> onEvent;
    private final Runnable onConnected;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofSeconds(5))
            .build();
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "uniflow-notification-ws");
        thread.setDaemon(true);
        return thread;
    });
    private final Clock clock = Clock.systemUTC();
    private final AtomicReference<String> accessToken = new AtomicReference<>();
    private final AtomicReference<WebSocket> socket = new AtomicReference<>();
    private final AtomicReference<Listener> currentListener = new AtomicReference<>();
    private final AtomicLong reconnectSeconds = new AtomicLong(1);
    private final AtomicLong generation = new AtomicLong();
    private final AtomicBoolean connecting = new AtomicBoolean();
    private final AtomicBoolean stopped = new AtomicBoolean();
    private volatile long lastPongAt = clock.millis();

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
        connect();
        executor.scheduleAtFixedRate(this::heartbeat, HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS);
    }

    public void updateToken(String token) {
        this.accessToken.set(token);
        Listener listener = currentListener.get();
        if (listener != null) {
            listener.suppressReconnect.set(true);
        }
        WebSocket current = socket.getAndSet(null);
        if (current != null) {
            current.abort();
        }
        generation.incrementAndGet();
        if (!stopped.get()) {
            connect();
        }
    }

    public void stop() {
        stopped.set(true);
        generation.incrementAndGet();
        WebSocket current = socket.getAndSet(null);
        Listener listener = currentListener.get();
        if (listener != null) {
            listener.suppressReconnect.set(true);
        }
        if (current != null) {
            current.abort();
        }
        executor.shutdownNow();
    }

    private void connect() {
        if (stopped.get() || !connecting.compareAndSet(false, true)) {
            return;
        }
        String token = accessToken.get();
        long connectGeneration = generation.get();
        if (token == null || token.isBlank()) {
            connecting.set(false);
            scheduleReconnect();
            return;
        }
        Listener listener = new Listener(connectGeneration);
        currentListener.set(listener);
        try {
            httpClient.newWebSocketBuilder()
                    .header("Authorization", "Bearer " + token)
                    .connectTimeout(java.time.Duration.ofSeconds(5))
                    .buildAsync(URI.create(wsUri), listener)
                    .whenComplete((webSocket, error) -> {
                        connecting.set(false);
                        if (stopped.get() || connectGeneration != generation.get()) {
                            if (webSocket != null) {
                                webSocket.abort();
                            }
                            return;
                        }
                        if (error != null || webSocket == null) {
                            scheduleReconnect();
                            return;
                        }
                        lastPongAt = clock.millis();
                        socket.set(webSocket);
                        reconnectSeconds.set(1);
                        if (currentTokensPresent()) {
                            onConnected.run();
                        }
                    });
        } catch (RuntimeException exception) {
            connecting.set(false);
            scheduleReconnect();
        }
    }

    private boolean currentTokensPresent() {
        return accessToken.get() != null && !stopped.get();
    }

    private void heartbeat() {
        try {
            if (stopped.get()) {
                return;
            }
            if (clock.millis() - lastPongAt > STALE_SECONDS * 1000) {
                WebSocket stale = socket.getAndSet(null);
                if (stale != null) {
                    stale.abort();
                }
                scheduleReconnect();
                return;
            }
            WebSocket current = socket.get();
            if (current == null) {
                return;
            }
            current.sendPing(ByteBuffer.wrap(new byte[]{1})).whenComplete((ignored, error) -> {
                if (error != null) {
                    socket.compareAndSet(current, null);
                    current.abort();
                    scheduleReconnect();
                }
            });
        } catch (RuntimeException exception) {
            WebSocket current = socket.getAndSet(null);
            if (current != null) {
                current.abort();
            }
            scheduleReconnect();
        }
    }

    private void scheduleReconnect() {
        if (stopped.get()) {
            return;
        }
        long delay = reconnectSeconds.getAndUpdate(value -> Math.min(value * 2, 30));
        try {
            executor.schedule(this::connect, delay, TimeUnit.SECONDS);
        } catch (RejectedExecutionException ignored) {
        }
    }

    private final class Listener implements WebSocket.Listener {

        private final long listenerGeneration;
        private final AtomicBoolean suppressReconnect = new AtomicBoolean();
        private final StringBuilder text = new StringBuilder();

        private Listener(long listenerGeneration) {
            this.listenerGeneration = listenerGeneration;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            lastPongAt = clock.millis();
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            text.append(data);
            if (last) {
                String frame = text.toString();
                text.setLength(0);
                try {
                    var tree = objectMapper.readTree(frame);
                    String type = tree.path("type").asText("");
                    if ("PONG".equals(type)) {
                        lastPongAt = clock.millis();
                    } else {
                        NotificationEvent event = objectMapper.treeToValue(tree, NotificationEvent.class);
                        if (currentTokensPresent()) {
                            onEvent.accept(event);
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            webSocket.request(1);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletionStage<?> onPong(WebSocket webSocket, ByteBuffer message) {
            lastPongAt = clock.millis();
            webSocket.request(1);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            handleClose(webSocket);
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            handleClose(webSocket);
            return CompletableFuture.completedFuture(null);
        }

        private void handleClose(WebSocket webSocket) {
            if (suppressReconnect.get() || stopped.get() || listenerGeneration != generation.get()) {
                return;
            }
            if (socket.compareAndSet(webSocket, null) && !connecting.get()) {
                scheduleReconnect();
            }
        }
    }
}
