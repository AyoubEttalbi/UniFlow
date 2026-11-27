package com.uniflow.desktop;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.uniflow.shared.dto.ApiError;
import com.uniflow.shared.dto.PingResponse;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

public class UniFlowDesktopApp extends Application {

    private static final String API_BASE = System.getProperty("uniflow.api.base", "http://localhost:8090");

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    private final Label statusLabel = new Label("NOT CHECKED");
    private final Label detailsLabel = new Label("Backend: " + API_BASE);

    @Override
    public void start(Stage stage) {
        Label title = new Label("UniFlow");
        title.getStyleClass().add("title");

        Label subtitle = new Label("Intelligent Academic Command Center");
        subtitle.getStyleClass().add("subtitle");

        statusLabel.getStyleClass().add("status");
        detailsLabel.getStyleClass().add("details");

        Button checkButton = new Button("Check backend");
        checkButton.getStyleClass().add("primary");
        checkButton.setOnAction(event -> checkBackend(checkButton));

        VBox root = new VBox(14, title, subtitle, statusLabel, detailsLabel, checkButton);
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("root-pane");

        Scene scene = new Scene(root, 620, 400);
        scene.getStylesheets().add(
                Objects.requireNonNull(getClass().getResource("/app.css")).toExternalForm());

        stage.setTitle("UniFlow");
        stage.setScene(scene);
        stage.setMinWidth(520);
        stage.setMinHeight(340);
        stage.show();
    }

    private void checkBackend(Button button) {
        button.setDisable(true);
        statusLabel.setText("CHECKING...");
        statusLabel.getStyleClass().removeAll("ok", "error");
        detailsLabel.setText("Backend: " + API_BASE);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_BASE + "/api/v1/ping"))
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json")
                .GET()
                .build();

        httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        throw new IllegalStateException(extractErrorMessage(response));
                    }
                    try {
                        return objectMapper.readValue(response.body(), PingResponse.class);
                    } catch (Exception exception) {
                        throw new IllegalStateException("Invalid response payload", exception);
                    }
                })
                .whenComplete((ping, error) -> Platform.runLater(() -> {
                    button.setDisable(false);
                    if (error != null) {
                        statusLabel.setText("OFFLINE");
                        statusLabel.getStyleClass().add("error");
                        detailsLabel.setText(describe(error));
                        return;
                    }
                    statusLabel.setText("ONLINE");
                    statusLabel.getStyleClass().add("ok");
                    detailsLabel.setText(ping.service() + " | " + ping.status() + " | " + ping.timestamp());
                }));
    }

    private String extractErrorMessage(HttpResponse<String> response) {
        try {
            ApiError error = objectMapper.readValue(response.body(), ApiError.class);
            if (error != null && error.code() != null && error.message() != null) {
                return error.code() + ": " + error.message();
            }
        } catch (Exception ignored) {
            // Fall back to raw HTTP status when payload is not an ApiError envelope.
        }
        return "HTTP " + response.statusCode();
    }

    private String describe(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
