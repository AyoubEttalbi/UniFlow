package com.uniflow.desktop;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.uniflow.shared.dto.ApiError;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.PingResponse;
import com.uniflow.shared.dto.RefreshRequest;
import com.uniflow.shared.dto.TokenResponse;
import com.uniflow.shared.dto.UserSummary;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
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

    private Stage primaryStage;
    private TokenResponse currentTokens;
    private UserSummary currentUser;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle("UniFlow — Intelligent Academic Command Center");
        stage.setMinWidth(640);
        stage.setMinHeight(520);
        showLoginView();
        stage.show();
    }

    private void showLoginView() {
        Label title = new Label("UniFlow");
        title.getStyleClass().add("title");

        Label subtitle = new Label("Intelligent Academic Command Center");
        subtitle.getStyleClass().add("subtitle");

        Label emailLabel = new Label("Email");
        emailLabel.getStyleClass().add("form-label");
        TextField emailField = new TextField("admin@uniflow.edu");
        emailField.setPromptText("Enter your academic email");

        Label passwordLabel = new Label("Password");
        passwordLabel.getStyleClass().add("form-label");
        PasswordField passwordField = new PasswordField();
        passwordField.setText("Admin1234!");
        passwordField.setPromptText("Enter your password");

        Label statusLabel = new Label("Ready to connect to " + API_BASE);
        statusLabel.getStyleClass().add("details");

        Button loginButton = new Button("Log in");
        loginButton.getStyleClass().add("primary");

        Button pingButton = new Button("Check Backend");
        pingButton.getStyleClass().add("secondary");

        HBox actions = new HBox(12, loginButton, pingButton);
        actions.setAlignment(Pos.CENTER);

        VBox formCard = new VBox(10, emailLabel, emailField, passwordLabel, passwordField, actions, statusLabel);
        formCard.getStyleClass().add("card");
        formCard.setMaxWidth(420);

        pingButton.setOnAction(e -> {
            pingButton.setDisable(true);
            statusLabel.setText("Pinging backend...");
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(API_BASE + "/api/v1/ping"))
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();
            httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                    .thenApply(resp -> {
                        if (resp.statusCode() == 200) {
                            return "Backend is ONLINE (" + resp.statusCode() + ")";
                        }
                        return extractErrorMessage(resp);
                    })
                    .whenComplete((msg, err) -> Platform.runLater(() -> {
                        pingButton.setDisable(false);
                        statusLabel.setText(err != null ? describe(err) : msg);
                    }));
        });

        loginButton.setOnAction(e -> {
            String email = emailField.getText().trim();
            String password = passwordField.getText();
            if (email.isBlank() || password.isBlank()) {
                statusLabel.setText("Please enter email and password");
                return;
            }

            loginButton.setDisable(true);
            statusLabel.setText("Authenticating...");

            try {
                String payload = objectMapper.writeValueAsString(new LoginRequest(email, password));
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(API_BASE + "/api/v1/auth/login"))
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(6))
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();

                httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                        .thenCompose(resp -> {
                            if (resp.statusCode() != 200) {
                                throw new IllegalStateException(extractErrorMessage(resp));
                            }
                            try {
                                TokenResponse tokens = objectMapper.readValue(resp.body(), TokenResponse.class);
                                this.currentTokens = tokens;

                                // Fetch current user info
                                HttpRequest meReq = HttpRequest.newBuilder()
                                        .uri(URI.create(API_BASE + "/api/v1/me"))
                                        .header("Authorization", "Bearer " + tokens.accessToken())
                                        .timeout(Duration.ofSeconds(5))
                                        .GET()
                                        .build();
                                return httpClient.sendAsync(meReq, HttpResponse.BodyHandlers.ofString());
                            } catch (Exception ex) {
                                throw new IllegalStateException("Failed to parse token response", ex);
                            }
                        })
                        .thenApply(meResp -> {
                            if (meResp.statusCode() != 200) {
                                throw new IllegalStateException(extractErrorMessage(meResp));
                            }
                            try {
                                return objectMapper.readValue(meResp.body(), UserSummary.class);
                            } catch (Exception ex) {
                                throw new IllegalStateException("Failed to parse user profile", ex);
                            }
                        })
                        .whenComplete((summary, error) -> Platform.runLater(() -> {
                            loginButton.setDisable(false);
                            if (error != null) {
                                statusLabel.setText("Login failed: " + describe(error));
                                return;
                            }
                            this.currentUser = summary;
                            showDashboardView();
                        }));
            } catch (Exception ex) {
                loginButton.setDisable(false);
                statusLabel.setText("Error: " + ex.getMessage());
            }
        });

        VBox root = new VBox(20, title, subtitle, formCard);
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("root-pane");

        Scene scene = new Scene(root, 640, 520);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/app.css")).toExternalForm());
        primaryStage.setScene(scene);
    }

    private void showDashboardView() {
        Label welcome = new Label("Welcome back, " + currentUser.firstName() + " " + currentUser.lastName());
        welcome.getStyleClass().add("title");

        Label email = new Label(currentUser.email() + " | School: " + currentUser.schoolId());
        email.getStyleClass().add("subtitle");

        HBox rolePills = new HBox(8);
        rolePills.setAlignment(Pos.CENTER);
        for (String role : currentUser.roles()) {
            Label pill = new Label(role);
            pill.getStyleClass().add("role-pill");
            rolePills.getChildren().add(pill);
        }

        Label tokenInfo = new Label("Access Token: active (" + currentTokens.expiresInSeconds() + "s duration)");
        tokenInfo.getStyleClass().add("details");

        Button logoutButton = new Button("Log out");
        logoutButton.getStyleClass().add("secondary");
        logoutButton.setOnAction(e -> {
            if (currentTokens != null && currentTokens.refreshToken() != null) {
                try {
                    String payload = objectMapper.writeValueAsString(new RefreshRequest(currentTokens.refreshToken()));
                    HttpRequest req = HttpRequest.newBuilder()
                            .uri(URI.create(API_BASE + "/api/v1/auth/logout"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(payload))
                            .build();
                    httpClient.sendAsync(req, HttpResponse.BodyHandlers.discarding());
                } catch (Exception ignored) {
                }
            }
            this.currentTokens = null;
            this.currentUser = null;
            showLoginView();
        });

        VBox card = new VBox(16, welcome, email, rolePills, tokenInfo, logoutButton);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("card");
        card.setMaxWidth(520);

        VBox root = new VBox(card);
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("root-pane");

        Scene scene = new Scene(root, 640, 520);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/app.css")).toExternalForm());
        primaryStage.setScene(scene);
    }

    private String extractErrorMessage(HttpResponse<String> response) {
        try {
            ApiError error = objectMapper.readValue(response.body(), ApiError.class);
            if (error != null && error.code() != null && error.message() != null) {
                return error.code() + ": " + error.message();
            }
        } catch (Exception ignored) {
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
