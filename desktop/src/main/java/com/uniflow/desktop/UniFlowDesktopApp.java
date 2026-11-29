package com.uniflow.desktop;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.uniflow.shared.dto.ActivityResponse;
import com.uniflow.shared.dto.ApiError;
import com.uniflow.shared.dto.AnswerRequest;
import com.uniflow.shared.dto.AnswerResultResponse;
import com.uniflow.shared.dto.AttemptResponse;
import com.uniflow.shared.dto.AttemptResultResponse;
import com.uniflow.shared.dto.CalendarEvent;
import com.uniflow.shared.dto.CardReviewRequest;
import com.uniflow.shared.dto.ClassOverviewResponse;
import com.uniflow.shared.dto.EvaluationResponse;
import com.uniflow.shared.dto.GroundedAnswerRequest;
import com.uniflow.shared.dto.GroundedAnswerResponse;
import com.uniflow.shared.dto.GroupIntelligenceResponse;
import com.uniflow.shared.dto.GroupOverviewResponse;
import com.uniflow.shared.dto.GroupProgressResponse;
import com.uniflow.shared.dto.GroupRequest;
import com.uniflow.shared.dto.GroupResponse;
import com.uniflow.shared.dto.HeatmapResponse;
import com.uniflow.shared.dto.HeatmapRowResponse;
import com.uniflow.shared.dto.JoinGroupRequest;
import com.uniflow.shared.dto.MemberContributionResponse;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.MaterialResponse;
import com.uniflow.shared.dto.MaterialVersionResponse;
import com.uniflow.shared.dto.NotificationEvent;
import com.uniflow.shared.dto.NotificationResponse;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.PlannerDashboardResponse;
import com.uniflow.shared.dto.PlannerModule;
import com.uniflow.shared.dto.QuizQuestionResponse;
import com.uniflow.shared.dto.QuizRequest;
import com.uniflow.shared.dto.QuizResponse;
import com.uniflow.shared.dto.ReadinessResponse;
import com.uniflow.shared.dto.ReviewCardResponse;
import com.uniflow.shared.dto.ReviewRequest;
import com.uniflow.shared.dto.SubmissionQueueItem;
import com.uniflow.shared.dto.SubmissionVersionResponse;
import com.uniflow.shared.dto.RefreshRequest;
import com.uniflow.shared.dto.StudyDay;
import com.uniflow.shared.dto.StudyPlanCollision;
import com.uniflow.shared.dto.StudyPlanResponse;
import com.uniflow.shared.dto.TokenResponse;
import com.uniflow.shared.dto.UnreadCountResponse;
import com.uniflow.shared.dto.TaskProgressRequest;
import com.uniflow.shared.dto.TaskRequest;
import com.uniflow.shared.dto.TaskResponse;
import com.uniflow.shared.dto.UpdateCompletionRequest;
import com.uniflow.shared.dto.UserSummary;
import com.uniflow.shared.dto.WeakTopicResponse;
import com.uniflow.shared.dto.WorkloadItem;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.CompletionException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class UniFlowDesktopApp extends Application {

    private static final String API_BASE = System.getProperty("uniflow.api.base", "http://localhost:8090");
    private static final int PAGE_SIZE = 10;
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm").withZone(ZoneOffset.UTC);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    private final List<PlannerModule> modules = new ArrayList<>();

    private Stage primaryStage;
    private volatile TokenResponse currentTokens;
    private final Object refreshLock = new Object();
    private final AtomicBoolean errorShowing = new AtomicBoolean();
    private final AtomicLong activityRequestSeq = new AtomicLong();
    private final AtomicLong groupRequestSeq = new AtomicLong();
    private final AtomicLong submissionRequestSeq = new AtomicLong();
    private final AtomicLong overviewRequestSeq = new AtomicLong();
    private final AtomicLong reviewQueueRequestSeq = new AtomicLong();
    private final AtomicLong intelligenceRequestSeq = new AtomicLong();
    private final AtomicLong examRequestSeq = new AtomicLong();
    private final AtomicLong examVersionRequestSeq = new AtomicLong();
    private final AtomicLong notificationRequestSeq = new AtomicLong();
    private final AtomicLong unreadRequestSeq = new AtomicLong();
    private final AtomicLong scheduleRequestSeq = new AtomicLong();
    private volatile NotificationWebSocketClient notificationSocket;
    private volatile boolean sessionExpired;
    private UserSummary currentUser;
    private TabPane tabs;

    private Label totalHoursValue;
    private Label dailyHoursValue;
    private Label highWorkloadValue;
    private Label farthestDeadlineValue;
    private TableView<WorkloadItem> todayTable;
    private TableView<WorkloadItem> upcomingTable;
    private TableView<WorkloadItem> overdueTable;
    private Label dashboardStatus;

    private Label unreadBadge;
    private ComboBox<String> notificationFilter;
    private TableView<NotificationResponse> notificationTable;
    private Label notificationStatus;
    private int notificationPage;
    private int notificationTotalPages;

    private TableView<StudyDay> scheduleTable;
    private Label scheduleStatus;
    private Label scheduleSummary;

    private ComboBox<PlannerModule> moduleFilter;
    private ComboBox<String> typeFilter;
    private ComboBox<String> statusFilter;
    private TextField searchField;
    private DatePicker fromPicker;
    private DatePicker toPicker;
    private TableView<ActivityResponse> activityTable;
    private Label activityStatus;
    private Label pageLabel;
    private Button previousPageButton;
    private Button nextPageButton;
    private Label detailTitle;
    private Label detailMeta;
    private Label detailDescription;
    private Button startButton;
    private Button completeButton;
    private Button publishButton;
    private Button closeButton;
    private Button archiveButton;
    private ActivityResponse selectedActivity;
    private int activityPage;
    private int activityTotalPages;

    private ComboBox<ActivityResponse> projectFilter;
    private ComboBox<ActivityResponse> teacherProjectFilter;
    private TableView<GroupOverviewResponse> teacherGroupTable;
    private TableView<SubmissionQueueItem> reviewQueueTable;
    private Label teacherSummary;
    private Button approveButton;
    private Button requestChangesButton;
    private Button underReviewButton;
    private VBox submissionDetailBox;

    private ComboBox<ActivityResponse> intelligenceProjectFilter;
    private TableView<HeatmapRowResponse> heatmapTable;
    private TableView<MemberContributionResponse> contributionTable;
    private VBox intelligenceDetailBox;
    private Label intelligenceSummary;

    private ComboBox<PlannerModule> examModuleFilter;
    private TableView<MaterialResponse> materialTable;
    private TableView<QuizResponse> quizTable;
    private TableView<ReviewCardResponse> reviewCardTable;
    private TableView<WeakTopicResponse> weakTopicTable;
    private Label examSummary;
    private Label examScoreLabel;
    private Label readinessLabel;
    private Label assistantAnswer;
    private UUID selectedMaterialVersionId;
    private UUID selectedQuizId;
    private UUID selectedCardId;
    private UUID selectedAttemptId;
    private List<QuizQuestionResponse> currentQuestions = new ArrayList<>();

    private TableView<GroupResponse> groupTable;
    private TableView<TaskResponse> groupTaskTable;
    private Label groupStatus;
    private Label groupProgressLabel;
    private Label groupMembersLabel;
    private UUID selectedGroupId;
    private List<ActivityResponse> projectActivities = new ArrayList<>();

    private YearMonth calendarMonth = YearMonth.now();
    private GridPane calendarGrid;
    private Label calendarLabel;
    private Label calendarStatus;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle("UniFlow — Intelligent Academic Command Center");
        stage.setMinWidth(1000);
        stage.setMinHeight(700);
        showLoginView();
        stage.show();
    }

    private void showLoginView() {
        stopNotifications();
        Label title = new Label("UniFlow");
        title.getStyleClass().add("title");

        Label subtitle = new Label("Intelligent Academic Command Center");
        subtitle.getStyleClass().add("subtitle");

        Label emailLabel = new Label("Email");
        emailLabel.getStyleClass().add("form-label");
        TextField emailField = new TextField();
        emailField.setPromptText("Enter your academic email");

        Label passwordLabel = new Label("Password");
        passwordLabel.getStyleClass().add("form-label");
        PasswordField passwordField = new PasswordField();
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
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_BASE + "/api/v1/ping"))
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();
            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(response -> response.statusCode() == 200
                            ? "Backend is ONLINE (" + response.statusCode() + ")"
                            : extractErrorMessage(response))
                    .whenComplete((message, error) -> Platform.runLater(() -> {
                        pingButton.setDisable(false);
                        statusLabel.setText(error != null ? describe(error) : message);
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
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(API_BASE + "/api/v1/auth/login"))
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(6))
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();

                httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                        .thenCompose(response -> {
                            if (response.statusCode() != 200) {
                                throw new ApiCallException(extractErrorMessage(response));
                            }
                            try {
                                TokenResponse tokens = objectMapper.readValue(response.body(), TokenResponse.class);
                                this.currentTokens = tokens;
                                HttpRequest meRequest = HttpRequest.newBuilder()
                                        .uri(URI.create(API_BASE + "/api/v1/me"))
                                        .header("Authorization", "Bearer " + tokens.accessToken())
                                        .timeout(Duration.ofSeconds(5))
                                        .GET()
                                        .build();
                                return httpClient.sendAsync(meRequest, HttpResponse.BodyHandlers.ofString());
                            } catch (Exception exception) {
                                throw new ApiCallException("Failed to parse token response");
                            }
                        })
                        .thenApply(meResponse -> {
                            if (meResponse.statusCode() != 200) {
                                throw new ApiCallException(extractErrorMessage(meResponse));
                            }
                            try {
                                return objectMapper.readValue(meResponse.body(), UserSummary.class);
                            } catch (Exception exception) {
                                throw new ApiCallException("Failed to parse user profile");
                            }
                        })
                        .whenComplete((summary, error) -> Platform.runLater(() -> {
                            loginButton.setDisable(false);
                            if (error != null) {
                                statusLabel.setText("Login failed: " + describe(error));
                                return;
                            }
                            this.currentUser = summary;
                            showMainView();
                        }));
            } catch (Exception exception) {
                loginButton.setDisable(false);
                statusLabel.setText("Error: " + exception.getMessage());
            }
        });

        VBox root = new VBox(20, title, subtitle, formCard);
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("root-pane");

        Scene scene = new Scene(root, 640, 520);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/app.css")).toExternalForm());
        primaryStage.setScene(scene);
    }

    private void showMainView() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("main-root");
        root.setTop(buildHeader());

        tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        if (hasTeacherRole()) {
            tabs.getTabs().add(new Tab("Teacher", buildTeacherTab()));
            tabs.getTabs().add(new Tab("Intelligence", buildIntelligenceTab()));
        }
        tabs.getTabs().addAll(
                new Tab("Dashboard", buildDashboardTab()),
                new Tab("Activities", buildActivitiesTab()),
                new Tab("Groups", buildGroupsTab()),
                new Tab("Calendar", buildCalendarTab()),
                new Tab("Exam Coach", buildExamTab()),
                new Tab("Notifications", buildNotificationsTab()),
                new Tab("Scheduler", buildSchedulerTab()),
                new Tab("Account", buildAccountTab())
        );
        root.setCenter(tabs);

        Scene scene = new Scene(root, 1280, 720);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/app.css")).toExternalForm());
        primaryStage.setScene(scene);

        loadModules();
        loadDashboard();
        loadActivities(0);
        loadProjects();
        loadCalendar();
        loadUnreadCount();
        startNotifications();
    }

    private HBox buildHeader() {
        Label brand = new Label("UniFlow");
        brand.getStyleClass().add("app-title");
        Label subtitle = new Label("Intelligent Academic Command Center");
        subtitle.getStyleClass().add("subtitle");
        VBox brandBox = new VBox(2, brand, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label user = new Label(currentUser.firstName() + " " + currentUser.lastName()
                + " · " + String.join(", ", currentUser.roles()));
        user.getStyleClass().add("app-user");

        Button notificationButton = new Button("Notifications");
        notificationButton.getStyleClass().add("secondary");
        notificationButton.setOnAction(e -> selectTab("Notifications"));
        unreadBadge = new Label("0");
        unreadBadge.getStyleClass().add("unread-badge");
        HBox notificationBox = new HBox(6, notificationButton, unreadBadge);
        notificationBox.setAlignment(Pos.CENTER_LEFT);

        Button logout = new Button("Log out");
        logout.getStyleClass().add("secondary");
        logout.setOnAction(e -> logout());

        HBox header = new HBox(12, brandBox, spacer, notificationBox, user, logout);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("app-header");
        return header;
    }

    private VBox buildDashboardTab() {
        totalHoursValue = metricValue();
        dailyHoursValue = metricValue();
        highWorkloadValue = metricValue();
        farthestDeadlineValue = metricValue();

        HBox metrics = new HBox(14,
                metricCard("Remaining hours", totalHoursValue),
                metricCard("Recommended today", dailyHoursValue),
                metricCard("High workload", highWorkloadValue),
                metricCard("Farthest deadline", farthestDeadlineValue)
        );
        metrics.setAlignment(Pos.CENTER_LEFT);

        todayTable = workloadTable("No activities planned for today");
        upcomingTable = workloadTable("No upcoming deadlines");
        overdueTable = workloadTable("Nothing overdue");

        VBox upcomingBox = section("Upcoming deadlines", upcomingTable);
        VBox overdueBox = section("Overdue", overdueTable);
        HBox lists = new HBox(14, upcomingBox, overdueBox);
        HBox.setHgrow(upcomingBox, Priority.ALWAYS);
        HBox.setHgrow(overdueBox, Priority.ALWAYS);

        dashboardStatus = new Label("Loading dashboard...");
        dashboardStatus.getStyleClass().add("details");
        Button refresh = new Button("Refresh");
        refresh.getStyleClass().add("secondary");
        refresh.setOnAction(e -> loadDashboard());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox toolbar = new HBox(10, new Label("Planner"), spacer, dashboardStatus, refresh);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        Label plannerLabel = (Label) toolbar.getChildren().get(0);
        plannerLabel.getStyleClass().add("section-title");

        VBox content = new VBox(16, toolbar, metrics, section("Today's plan", todayTable), lists);
        content.setPadding(new Insets(18));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");

        VBox root = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return root;
    }

    private VBox buildActivitiesTab() {
        moduleFilter = new ComboBox<>();
        moduleFilter.setPromptText("All modules");
        moduleFilter.setPrefWidth(220);
        moduleFilter.setCellFactory(list -> moduleCell());
        moduleFilter.setButtonCell(moduleCell());

        typeFilter = new ComboBox<>(FXCollections.observableArrayList(
                "All types", "COURSE", "TD", "TP", "PROJECT", "EXAM"));
        typeFilter.setValue("All types");

        statusFilter = new ComboBox<>(FXCollections.observableArrayList(isStudent()
                ? List.of("All statuses", "PUBLISHED")
                : List.of("All statuses", "DRAFT", "PUBLISHED", "CLOSED", "ARCHIVED")));
        statusFilter.setValue("All statuses");

        searchField = new TextField();
        searchField.setPromptText("Search title or description");
        searchField.setPrefWidth(240);
        searchField.setOnAction(e -> loadActivities(0));

        fromPicker = new DatePicker();
        fromPicker.setPromptText("From date");
        toPicker = new DatePicker();
        toPicker.setPromptText("To date");

        Button search = new Button("Search");
        search.getStyleClass().add("primary");
        search.setOnAction(e -> loadActivities(0));

        HBox filters = new HBox(10, moduleFilter, typeFilter, statusFilter, fromPicker, toPicker, searchField, search);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.getStyleClass().add("filter-bar");

        activityTable = activityTable();
        activityTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> updateActivityDetail(newValue));

        detailTitle = new Label("Select an activity");
        detailTitle.getStyleClass().add("detail-title");
        detailMeta = new Label();
        detailMeta.getStyleClass().add("detail-meta");
        detailDescription = new Label();
        detailDescription.setWrapText(true);
        detailDescription.getStyleClass().add("details");

        startButton = new Button("Update progress");
        startButton.getStyleClass().add("primary");
        startButton.setOnAction(e -> updateCompletion("IN_PROGRESS"));
        completeButton = new Button("Mark completed");
        completeButton.getStyleClass().add("secondary");
        completeButton.setOnAction(e -> updateCompletion("COMPLETED"));
        publishButton = new Button("Publish");
        publishButton.getStyleClass().add("primary");
        publishButton.setOnAction(e -> teacherAction("publish"));
        closeButton = new Button("Close");
        closeButton.getStyleClass().add("secondary");
        closeButton.setOnAction(e -> teacherAction("close"));
        archiveButton = new Button("Archive");
        archiveButton.getStyleClass().add("secondary");
        archiveButton.setOnAction(e -> teacherAction("archive"));

        HBox detailActions = new HBox(8, startButton, completeButton, publishButton, closeButton, archiveButton);
        VBox detail = new VBox(8, detailTitle, detailMeta, detailDescription, detailActions);
        detail.getStyleClass().add("detail-card");

        previousPageButton = new Button("Previous");
        previousPageButton.getStyleClass().add("secondary");
        previousPageButton.setOnAction(e -> loadActivities(Math.max(0, activityPage - 1)));
        nextPageButton = new Button("Next");
        nextPageButton.getStyleClass().add("secondary");
        nextPageButton.setOnAction(e -> loadActivities(activityPage + 1));
        pageLabel = new Label("Page 1");
        pageLabel.getStyleClass().add("details");
        HBox pager = new HBox(10, previousPageButton, pageLabel, nextPageButton);
        pager.setAlignment(Pos.CENTER_RIGHT);

        activityStatus = new Label("Loading activities...");
        activityStatus.getStyleClass().add("details");

        updateActivityDetail(null);

        VBox root = new VBox(12, filters, activityTable, detail, pager, activityStatus);
        root.setPadding(new Insets(18));
        VBox.setVgrow(activityTable, Priority.ALWAYS);
        return root;
    }

    private VBox buildGroupsTab() {
        projectFilter = new ComboBox<>();
        projectFilter.setPromptText("Select a project");
        projectFilter.setPrefWidth(260);
        projectFilter.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ActivityResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.title());
            }
        });
        projectFilter.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(ActivityResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Select a project" : item.title());
            }
        });
        projectFilter.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> loadGroups());

        groupTable = new TableView<>();
        groupTable.setPlaceholder(new Label("No groups yet"));
        groupTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<GroupResponse, String> groupName = new TableColumn<>("Group");
        groupName.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().name()));
        TableColumn<GroupResponse, String> groupState = new TableColumn<>("Status");
        groupState.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().status()));
        TableColumn<GroupResponse, String> groupCount = new TableColumn<>("Members");
        groupCount.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                String.valueOf(cell.getValue().memberCount())));
        groupTable.getColumns().addAll(groupName, groupState, groupCount);
        groupTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadGroupDetail(newValue);
                    }
                });

        Button create = new Button("Create group");
        create.getStyleClass().add("primary");
        create.setOnAction(e -> createGroup());
        Button join = new Button("Join by code");
        join.getStyleClass().add("secondary");
        join.setOnAction(e -> joinGroup());
        Button activate = new Button("Activate");
        activate.getStyleClass().add("secondary");
        activate.setOnAction(e -> activateGroup());
        Button refresh = new Button("Refresh");
        refresh.getStyleClass().add("secondary");
        refresh.setOnAction(e -> {
            loadGroups();
            if (selectedGroupId != null) {
                loadGroupDetailById(selectedGroupId);
            }
        });
        join.setVisible(isStudent());
        join.setManaged(isStudent());
        activate.setVisible(!isStudent());
        activate.setManaged(!isStudent());
        HBox actions = new HBox(8, create, join, activate, refresh);

        groupStatus = new Label("Select a project");
        groupStatus.getStyleClass().add("details");
        groupProgressLabel = metricValue();
        groupMembersLabel = metricValue();
        HBox metrics = new HBox(14,
                metricCard("Weighted progress", groupProgressLabel),
                metricCard("Members", groupMembersLabel));

        groupTaskTable = new TableView<>();
        groupTaskTable.setPlaceholder(new Label("No tasks yet"));
        groupTaskTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<TaskResponse, String> taskTitle = new TableColumn<>("Task");
        taskTitle.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().title()));
        TableColumn<TaskResponse, String> taskState = new TableColumn<>("Status");
        taskState.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().status()));
        TableColumn<TaskResponse, String> taskProgress = new TableColumn<>("Progress");
        taskProgress.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().progressPercent() + "%"));
        TableColumn<TaskResponse, String> taskWeight = new TableColumn<>("Weight");
        taskWeight.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatHours(cell.getValue().weight())));
        groupTaskTable.getColumns().addAll(taskTitle, taskState, taskProgress, taskWeight);
        groupTaskTable.setPrefHeight(240);

        Button addTask = new Button("Add task");
        addTask.getStyleClass().add("primary");
        addTask.setOnAction(e -> addTask());
        Button updateTask = new Button("Update selected task");
        updateTask.getStyleClass().add("secondary");
        updateTask.setOnAction(e -> updateSelectedTask());
        HBox taskActions = new HBox(8, addTask, updateTask);

        Label taskBoardLabel = new Label("Task board");
        taskBoardLabel.getStyleClass().add("section-title");
        VBox root = new VBox(12, projectFilter, actions, groupTable, metrics,
                taskBoardLabel, taskActions, groupTaskTable, groupStatus);
        root.setPadding(new Insets(18));
        VBox.setVgrow(groupTable, Priority.ALWAYS);
        VBox.setVgrow(groupTaskTable, Priority.ALWAYS);
        return root;
    }

    private void loadProjects() {
        sendAsync(() -> authRequest("/api/v1/activities?type=PROJECT&status=PUBLISHED&size=100")
                        .GET().build(),
                new TypeReference<PageResponse<ActivityResponse>>() {
                },
                result -> {
                    projectActivities = new ArrayList<>(result.content());
                    if (projectFilter != null) {
                        projectFilter.getItems().setAll(projectActivities);
                        if (teacherProjectFilter != null) {
                            teacherProjectFilter.getItems().setAll(projectActivities);
                            if (!projectActivities.isEmpty()) {
                                teacherProjectFilter.getSelectionModel().selectFirst();
                            }
                        }
                        if (intelligenceProjectFilter != null) {
                            intelligenceProjectFilter.getItems().setAll(projectActivities);
                            if (!projectActivities.isEmpty()) {
                                intelligenceProjectFilter.getSelectionModel().selectFirst();
                            }
                        }
                        if (!projectActivities.isEmpty()) {
                            projectFilter.getSelectionModel().selectFirst();
                        }
                    }
                },
                error -> {
                    if (groupStatus != null) {
                        groupStatus.setText("Could not load projects");
                    }
                });
    }

    private void loadGroups() {
        if (projectFilter == null || projectFilter.getValue() == null) {
            groupStatus.setText("Select a project to see its groups");
            return;
        }
        UUID projectId = projectFilter.getValue().id();
        groupStatus.setText("Loading groups...");
        sendAsync(() -> authRequest("/api/v1/projects/" + projectId + "/groups").GET().build(),
                new TypeReference<List<GroupResponse>>() {
                },
                groups -> {
                    groupTable.setItems(FXCollections.observableArrayList(groups));
                    groupStatus.setText(groups.size() + " groups");
                    if (groups.isEmpty()) {
                        selectedGroupId = null;
                        groupTaskTable.setItems(FXCollections.observableArrayList());
                    } else {
                        groupTable.getSelectionModel().selectFirst();
                    }
                },
                error -> groupStatus.setText("Could not load groups"));
    }

    private void loadGroupDetail(GroupResponse group) {
        selectedGroupId = group.id();
        loadGroupDetailById(group.id());
    }

    private void loadGroupDetailById(UUID groupId) {
        long requestId = groupRequestSeq.incrementAndGet();
        sendAsync(() -> authRequest("/api/v1/groups/" + groupId + "/progress").GET().build(),
                new TypeReference<GroupProgressResponse>() {
                },
                progress -> {
                    if (requestId == groupRequestSeq.get()) {
                        groupProgressLabel.setText(formatNumber(progress.studentProgress()));
                    }
                },
                this::showError);

        sendAsync(() -> authRequest("/api/v1/groups/" + groupId + "/members").GET().build(),
                new TypeReference<List<com.uniflow.shared.dto.GroupMemberResponse>>() {
                },
                members -> {
                    if (requestId == groupRequestSeq.get()) {
                        groupMembersLabel.setText(String.valueOf(members.size()));
                    }
                },
                this::showError);

        sendAsync(() -> authRequest("/api/v1/groups/" + groupId + "/tasks").GET().build(),
                new TypeReference<List<TaskResponse>>() {
                },
                tasks -> {
                    if (requestId == groupRequestSeq.get()) {
                        groupTaskTable.setItems(FXCollections.observableArrayList(tasks));
                    }
                },
                this::showError);
    }

    private void createGroup() {
        if (projectFilter == null || projectFilter.getValue() == null) {
            showError("Select a project first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog("Group " + (groupTable.getItems().size() + 1));
        dialog.setTitle("Create group");
        dialog.setHeaderText("Group name");
        Optional<String> name = dialog.showAndWait();
        if (name.isEmpty() || name.get().isBlank()) {
            return;
        }
        sendAsync(() -> authRequest("/api/v1/projects/" + projectFilter.getValue().id() + "/groups")
                        .POST(jsonBody(new GroupRequest(name.get().trim(), null))).build(),
                new TypeReference<GroupResponse>() {
                },
                group -> {
                    loadGroups();
                    showInfo("Group created", "Invite code: " + group.inviteCode());
                },
                this::showError);
    }

    private void joinGroup() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Join group");
        dialog.setHeaderText("Enter the invite code shared by the group leader");
        Optional<String> code = dialog.showAndWait();
        if (code.isEmpty() || code.get().isBlank()) {
            return;
        }
        JoinGroupRequest request = new JoinGroupRequest(code.get().trim());
        sendAsync(() -> authRequest("/api/v1/groups/resolve-invite")
                        .POST(jsonBody(request)).build(),
                new TypeReference<GroupResponse>() {
                },
                resolved -> sendAsync(() -> authRequest("/api/v1/groups/" + resolved.id() + "/join")
                                .POST(jsonBody(request)).build(),
                        new TypeReference<GroupResponse>() {
                        },
                        joined -> loadGroups(),
                        this::showError),
                this::showError);
    }

    private void activateGroup() {
        GroupResponse group = groupTable.getSelectionModel().getSelectedItem();
        if (group == null) {
            showError("Select a group first.");
            return;
        }
        sendAsync(() -> authRequest("/api/v1/groups/" + group.id() + "/activate")
                        .POST(HttpRequest.BodyPublishers.noBody()).build(),
                new TypeReference<GroupResponse>() {
                },
                activated -> loadGroups(),
                this::showError);
    }

    private void addTask() {
        GroupResponse group = groupTable.getSelectionModel().getSelectedItem();
        if (group == null) {
            showError("Select a group first.");
            return;
        }
        TextInputDialog titleDialog = new TextInputDialog("Backend");
        titleDialog.setTitle("New task");
        titleDialog.setHeaderText("Task title");
        Optional<String> title = titleDialog.showAndWait();
        if (title.isEmpty() || title.get().isBlank()) {
            return;
        }
        TextInputDialog weightDialog = new TextInputDialog("25");
        weightDialog.setTitle("New task");
        weightDialog.setHeaderText("Weight (all tasks must sum to 100)");
        Optional<String> weight = weightDialog.showAndWait();
        if (weight.isEmpty()) {
            return;
        }
        BigDecimal parsedWeight;
        try {
            parsedWeight = new BigDecimal(weight.get().trim());
        } catch (NumberFormatException exception) {
            showError("Enter a valid numeric weight.");
            return;
        }
        TaskRequest request = taskRequest(title.get().trim(), parsedWeight,
                "PENDING", 0, null, null);
        sendAsync(() -> authRequest("/api/v1/groups/" + group.id() + "/tasks")
                        .POST(jsonBody(request)).build(),
                new TypeReference<TaskResponse>() {
                },
                task -> {
                    loadGroupDetailById(group.id());
                    groupStatus.setText("Task added");
                },
                this::showError);
    }

    private void updateSelectedTask() {
        TaskResponse task = groupTaskTable.getSelectionModel().getSelectedItem();
        if (task == null) {
            showError("Select a task first.");
            return;
        }
        TextInputDialog statusDialog = new TextInputDialog(task.status());
        statusDialog.setTitle("Update task");
        statusDialog.setHeaderText("Status (PENDING, IN_PROGRESS, COMPLETED, SUBMITTED, APPROVED)");
        Optional<String> status = statusDialog.showAndWait();
        if (status.isEmpty()) {
            return;
        }
        TextInputDialog progressDialog = new TextInputDialog(String.valueOf(task.progressPercent()));
        progressDialog.setTitle("Update task");
        progressDialog.setHeaderText("Progress percent");
        Optional<String> progress = progressDialog.showAndWait();
        if (progress.isEmpty()) {
            return;
        }
        int parsedProgress;
        try {
            parsedProgress = Integer.parseInt(progress.get().trim());
        } catch (NumberFormatException exception) {
            showError("Enter a valid progress percentage.");
            return;
        }
        TaskProgressRequest request = new TaskProgressRequest(
                status.get().trim().toUpperCase(), parsedProgress, task.version());
        sendAsync(() -> authRequest("/api/v1/tasks/" + task.id() + "/progress")
                        .method("PATCH", jsonBody(request)).build(),
                new TypeReference<TaskResponse>() {
                },
                updated -> {
                    if (selectedGroupId != null) {
                        loadGroupDetailById(selectedGroupId);
                    }
                },
                this::showError);
    }

    private TaskRequest taskRequest(String title, BigDecimal weight, String status, int progress,
                                    String description, Instant dueAt) {
        return new TaskRequest(title, description, null, status, progress, weight,
                BigDecimal.ONE, dueAt, false, null, null);
    }

    private VBox buildTeacherTab() {
        teacherProjectFilter = new ComboBox<>();
        teacherProjectFilter.setPromptText("Select a project");
        teacherProjectFilter.setPrefWidth(260);
        teacherProjectFilter.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ActivityResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.title());
            }
        });
        teacherProjectFilter.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(ActivityResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.title());
            }
        });
        teacherProjectFilter.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        submissionDetailBox.getChildren().clear();
                        updateReviewButtons(null);
                        loadTeacherOverview(newValue.id());
                        loadReviewQueue(newValue.id());
                    }
                });

        teacherGroupTable = new TableView<>();
        teacherGroupTable.setPlaceholder(new Label("No groups yet"));
        teacherGroupTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<GroupOverviewResponse, String> groupName = new TableColumn<>("Group");
        groupName.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().name()));
        TableColumn<GroupOverviewResponse, String> progress = new TableColumn<>("Progress");
        progress.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatNumber(cell.getValue().studentProgress())));
        TableColumn<GroupOverviewResponse, String> risk = new TableColumn<>("At risk");
        risk.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().atRisk() ? "YES" : "no"));
        teacherGroupTable.getColumns().addAll(groupName, progress, risk);
        teacherGroupTable.setPrefHeight(200);

        reviewQueueTable = new TableView<>();
        reviewQueueTable.setPlaceholder(new Label("No submissions yet"));
        reviewQueueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<SubmissionQueueItem, String> queueGroup = new TableColumn<>("Group");
        queueGroup.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().groupName()));
        TableColumn<SubmissionQueueItem, String> queueTask = new TableColumn<>("Task");
        queueTask.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().taskTitle()));
        TableColumn<SubmissionQueueItem, String> queueStatus = new TableColumn<>("Status");
        queueStatus.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().status()));
        TableColumn<SubmissionQueueItem, String> queueVersion = new TableColumn<>("Version");
        queueVersion.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                String.valueOf(cell.getValue().versionNo())));
        reviewQueueTable.getColumns().addAll(queueGroup, queueTask, queueStatus, queueVersion);
        reviewQueueTable.setPrefHeight(200);
        reviewQueueTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadSubmissionDetail(newValue.submissionId());
                    }
                });

        approveButton = new Button("Approve");
        approveButton.getStyleClass().add("primary");
        approveButton.setOnAction(e -> reviewSelected("APPROVE"));
        requestChangesButton = new Button("Request changes");
        requestChangesButton.getStyleClass().add("secondary");
        requestChangesButton.setOnAction(e -> reviewSelected("REQUEST_CHANGES"));
        underReviewButton = new Button("Mark under review");
        underReviewButton.getStyleClass().add("secondary");
        underReviewButton.setOnAction(e -> reviewSelected("UNDER_REVIEW"));
        HBox actions = new HBox(8, approveButton, requestChangesButton, underReviewButton);

        submissionDetailBox = new VBox(6);
        submissionDetailBox.getStyleClass().add("detail-card");
        teacherSummary = new Label("Select a project");
        teacherSummary.getStyleClass().add("details");

        Label groupsLabel = new Label("Class overview");
        groupsLabel.getStyleClass().add("section-title");
        Label queueLabel = new Label("Review queue");
        queueLabel.getStyleClass().add("section-title");
        VBox content = new VBox(12, teacherProjectFilter, groupsLabel, teacherGroupTable,
                queueLabel, reviewQueueTable, actions, submissionDetailBox, teacherSummary);
        content.setPadding(new Insets(18));
        VBox.setVgrow(reviewQueueTable, Priority.ALWAYS);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        VBox root = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return root;
    }

    private VBox buildIntelligenceTab() {
        intelligenceProjectFilter = new ComboBox<>();
        intelligenceProjectFilter.setPromptText("Select a project");
        intelligenceProjectFilter.setPrefWidth(260);
        intelligenceProjectFilter.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ActivityResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.title());
            }
        });
        intelligenceProjectFilter.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(ActivityResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.title());
            }
        });
        intelligenceProjectFilter.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadHeatmap(newValue.id());
                    }
                });

        heatmapTable = new TableView<>();
        heatmapTable.setPlaceholder(new Label("No groups yet"));
        heatmapTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<HeatmapRowResponse, String> groupName = new TableColumn<>("Group");
        groupName.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().groupName()));
        TableColumn<HeatmapRowResponse, String> health = new TableColumn<>("Health");
        health.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().healthSeverity()));
        health.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item);
                getStyleClass().removeAll("heatmap-cell-ok", "heatmap-cell-watch", "heatmap-cell-alert");
                if (!empty && item != null) {
                    getStyleClass().add(switch (item) {
                        case "OK" -> "heatmap-cell-ok";
                        case "WATCH", "AT_RISK" -> "heatmap-cell-watch";
                        default -> "heatmap-cell-alert";
                    });
                }
            }
        });
        TableColumn<HeatmapRowResponse, String> risk = new TableColumn<>("Risk");
        risk.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().riskStatus()));
        heatmapTable.getColumns().addAll(groupName, health, risk);
        heatmapTable.setPrefHeight(220);
        heatmapTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadGroupIntelligence(newValue.groupId());
                    }
                });

        contributionTable = new TableView<>();
        contributionTable.setPlaceholder(new Label("Select a group"));
        contributionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<MemberContributionResponse, String> member = new TableColumn<>("Member");
        member.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().label()));
        TableColumn<MemberContributionResponse, String> contribution = new TableColumn<>("Contribution");
        contribution.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatNumber(cell.getValue().contribution())));
        TableColumn<MemberContributionResponse, String> effort = new TableColumn<>("Effort");
        effort.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatNumber(cell.getValue().acceptedEffortShare())));
        TableColumn<MemberContributionResponse, String> deliverables = new TableColumn<>("Deliverables");
        deliverables.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatNumber(cell.getValue().deliverablesShare())));
        TableColumn<MemberContributionResponse, String> peer = new TableColumn<>("Peer");
        peer.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatNumber(cell.getValue().peerReviewShare())));
        TableColumn<MemberContributionResponse, String> teacher = new TableColumn<>("Teacher");
        teacher.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatNumber(cell.getValue().teacherEvaluationShare())));
        contributionTable.getColumns().addAll(member, contribution, effort, deliverables, peer, teacher);
        contributionTable.setPrefHeight(180);

        intelligenceDetailBox = new VBox(6);
        intelligenceDetailBox.getStyleClass().add("detail-card");
        intelligenceSummary = new Label("Select a project");
        intelligenceSummary.getStyleClass().add("details");

        Label heatmapLabel = new Label("Class heatmap");
        heatmapLabel.getStyleClass().add("section-title");
        Label contributionLabel = new Label("Verified contribution");
        contributionLabel.getStyleClass().add("section-title");
        Label explanationLabel = new Label("Health and risk explanation");
        explanationLabel.getStyleClass().add("section-title");
        VBox content = new VBox(12, intelligenceProjectFilter, heatmapLabel, heatmapTable,
                contributionLabel, contributionTable, explanationLabel, intelligenceDetailBox, intelligenceSummary);
        content.setPadding(new Insets(18));
        VBox.setVgrow(heatmapTable, Priority.ALWAYS);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        VBox root = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return root;
    }

    private void loadHeatmap(UUID projectId) {
        long requestId = intelligenceRequestSeq.incrementAndGet();
        intelligenceSummary.setText("Loading group intelligence...");
        sendAsync(() -> authRequest("/api/v1/projects/" + projectId + "/heatmap").GET().build(),
                new TypeReference<HeatmapResponse>() {
                },
                heatmap -> {
                    if (requestId != intelligenceRequestSeq.get()) {
                        return;
                    }
                    updateHeatmapColumns(heatmap.milestones());
                    heatmapTable.setItems(FXCollections.observableArrayList(heatmap.groups()));
                    contributionTable.setItems(FXCollections.<MemberContributionResponse>observableArrayList());
                    intelligenceDetailBox.getChildren().clear();
                    intelligenceSummary.setText(heatmap.groups().size() + " groups · "
                            + heatmap.milestones().size() + " milestones");
                },
                error -> {
                    if (requestId == intelligenceRequestSeq.get()) {
                        intelligenceSummary.setText("Could not load heatmap: " + error);
                    }
                });
    }

    private void updateHeatmapColumns(List<String> milestones) {
        heatmapTable.getColumns().removeIf(column -> column.getId() != null
                && column.getId().startsWith("milestone-"));
        for (int i = 0; i < milestones.size(); i++) {
            int index = i;
            TableColumn<HeatmapRowResponse, String> column = new TableColumn<>(milestones.get(i));
            column.setId("milestone-" + i);
            column.setCellValueFactory(cell -> {
                var cells = cell.getValue().cells();
                if (index >= cells.size()) {
                    return new ReadOnlyStringWrapper("—");
                }
                var heatCell = cells.get(index);
                return new ReadOnlyStringWrapper(heatCell.status() + " " + formatNumber(heatCell.progress()));
            });
            heatmapTable.getColumns().add(column);
        }
    }

    private void loadGroupIntelligence(UUID groupId) {
        long requestId = intelligenceRequestSeq.incrementAndGet();
        intelligenceDetailBox.getChildren().clear();
        sendAsync(() -> authRequest("/api/v1/groups/" + groupId + "/intelligence").GET().build(),
                new TypeReference<GroupIntelligenceResponse>() {
                },
                intelligence -> {
                    if (requestId != intelligenceRequestSeq.get()) {
                        return;
                    }
                    contributionTable.setItems(FXCollections.observableArrayList(
                            intelligence.contribution().members()));
                    Label risk = new Label("Risk: " + intelligence.risk().status()
                            + " · " + intelligence.risk().daysLate() + " days late");
                    risk.getStyleClass().add(intelligence.risk().status().equals("BEHIND")
                            ? "metric-alert" : "metric-value");
                    Label riskDetail = new Label(intelligence.risk().explanation());
                    riskDetail.setWrapText(true);
                    Label health = new Label("Health: " + intelligence.health().severity());
                    health.getStyleClass().add("section-title");
                    Label healthDetail = new Label(intelligence.health().explanation());
                    healthDetail.setWrapText(true);
                    intelligenceDetailBox.getChildren().addAll(risk, riskDetail, health, healthDetail);
                    for (var flag : intelligence.health().flags()) {
                        Label line = new Label(flag.code() + " — " + flag.detail());
                        line.setWrapText(true);
                        intelligenceDetailBox.getChildren().add(line);
                    }
                    intelligenceSummary.setText("Contribution weights: effort "
                            + formatNumber(intelligence.contribution().weights().acceptedEffort())
                            + ", deliverables " + formatNumber(intelligence.contribution().weights().deliverables())
                            + ", peer " + formatNumber(intelligence.contribution().weights().peerReview())
                            + ", teacher " + formatNumber(intelligence.contribution().weights().teacherEvaluation()));
                },
                error -> {
                    if (requestId == intelligenceRequestSeq.get()) {
                        intelligenceSummary.setText("Could not load group intelligence: " + error);
                    }
                });
    }

    private void loadTeacherOverview(UUID projectId) {
        long requestId = overviewRequestSeq.incrementAndGet();
        teacherSummary.setText("Loading class overview...");
        sendAsync(() -> authRequest("/api/v1/projects/" + projectId + "/class-overview").GET().build(),
                new TypeReference<ClassOverviewResponse>() {
                },
                overview -> {
                    if (requestId != overviewRequestSeq.get()) {
                        return;
                    }
                    teacherGroupTable.setItems(FXCollections.observableArrayList(overview.groups()));
                    long atRisk = overview.atRisk().size();
                    long inactive = overview.inactiveStudents().size();
                    teacherSummary.setText(overview.groups().size() + " groups · " + atRisk
                            + " at risk · " + inactive + " inactive students");
                },
                error -> {
                    if (requestId == overviewRequestSeq.get()) {
                        teacherSummary.setText("Could not load class overview");
                    }
                });
    }

    private void loadReviewQueue(UUID projectId) {
        long requestId = reviewQueueRequestSeq.incrementAndGet();
        sendAsync(() -> authRequest("/api/v1/projects/" + projectId + "/submissions").GET().build(),
                new TypeReference<List<SubmissionQueueItem>>() {
                },
                queue -> {
                    if (requestId != reviewQueueRequestSeq.get()) {
                        return;
                    }
                    reviewQueueTable.setItems(FXCollections.observableArrayList(queue));
                    updateReviewButtons(null);
                },
                error -> {
                    if (requestId == reviewQueueRequestSeq.get()) {
                        showError(error);
                    }
                });
    }

    private void loadSubmissionDetail(UUID submissionId) {
        long requestId = submissionRequestSeq.incrementAndGet();
        submissionDetailBox.getChildren().clear();
        sendAsync(() -> authRequest("/api/v1/submissions/" + submissionId + "/versions").GET().build(),
                new TypeReference<List<SubmissionVersionResponse>>() {
                },
                versions -> {
                    if (requestId != submissionRequestSeq.get()) {
                        return;
                    }
                    for (SubmissionVersionResponse version : versions) {
                        Button download = new Button("v" + version.versionNo() + " — " + version.fileName()
                                + " (" + version.sizeBytes() + " bytes)");
                        download.getStyleClass().add("secondary");
                        download.setOnAction(e -> downloadVersion(
                                submissionId, version.versionNo(), version.fileName()));
                        submissionDetailBox.getChildren().add(download);
                    }
                },
                this::showError);

        sendAsync(() -> authRequest("/api/v1/submissions/" + submissionId + "/history").GET().build(),
                new TypeReference<List<EvaluationResponse>>() {
                },
                history -> {
                    if (requestId != submissionRequestSeq.get()) {
                        return;
                    }
                    history.stream()
                            .filter(evaluation -> evaluation.feedback() != null)
                            .forEach(evaluation -> {
                                Label label = new Label("Feedback: " + evaluation.feedback());
                                label.setWrapText(true);
                                submissionDetailBox.getChildren().add(label);
                            });
                },
                this::showError);
        updateReviewButtons(reviewQueueTable.getSelectionModel().getSelectedItem());
    }

    private void updateReviewButtons(SubmissionQueueItem item) {
        boolean reviewable = item != null && java.util.List.of("SUBMITTED", "RESUBMITTED", "UNDER_REVIEW")
                .contains(item.status());
        approveButton.setDisable(!reviewable);
        requestChangesButton.setDisable(!reviewable);
        boolean canMarkUnderReview = item != null && java.util.List.of("SUBMITTED", "RESUBMITTED")
                .contains(item.status());
        underReviewButton.setDisable(!canMarkUnderReview);
    }

    private void downloadVersion(UUID submissionId, int versionNo, String fileName) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save submitted file");
        chooser.setInitialFileName(fileName);
        File file = chooser.showSaveDialog(primaryStage);
        if (file == null) {
            return;
        }
        sendWithRetry(() -> authRequest("/api/v1/submissions/" + submissionId
                        + "/versions/" + versionNo + "/download").GET().build(),
                java.net.http.HttpResponse.BodyHandlers.ofByteArray())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        throw new ApiCallException("HTTP " + response.statusCode());
                    }
                    return response.body();
                })
                .whenComplete((bytes, error) -> {
                    if (error != null) {
                        Platform.runLater(() -> showError(describe(error)));
                        return;
                    }
                    try {
                        Files.write(file.toPath(), bytes);
                    } catch (IOException exception) {
                        Platform.runLater(() -> showError("Could not save file: " + exception.getMessage()));
                    }
                });
    }

    private void reviewSelected(String decision) {
        SubmissionQueueItem item = reviewQueueTable.getSelectionModel().getSelectedItem();
        if (item == null) {
            showError("Select a submission first.");
            return;
        }
        TextInputDialog feedbackDialog = new TextInputDialog();
        feedbackDialog.setTitle("Review submission");
        feedbackDialog.setHeaderText("Feedback for " + item.taskTitle());
        Optional<String> feedback = feedbackDialog.showAndWait();
        if (feedback.isEmpty()) {
            return;
        }
        BigDecimal score = null;
        BigDecimal maxScore = null;
        if (decision.equals("APPROVE")) {
            TextInputDialog scoreDialog = new TextInputDialog("20");
            scoreDialog.setTitle("Review submission");
            scoreDialog.setHeaderText("Score (leave empty for no grade)");
            Optional<String> scoreText = scoreDialog.showAndWait();
            if (scoreText.isPresent() && !scoreText.get().isBlank()) {
                try {
                    score = new BigDecimal(scoreText.get().trim());
                    maxScore = BigDecimal.valueOf(20);
                } catch (NumberFormatException exception) {
                    showError("Enter a valid numeric score.");
                    return;
                }
            }
        }
        ReviewRequest request = new ReviewRequest(decision, feedback.get().trim(), score, maxScore);
        sendAsync(() -> authRequest("/api/v1/submissions/" + item.submissionId() + "/review")
                        .POST(jsonBody(request)).build(),
                new TypeReference<com.uniflow.shared.dto.SubmissionResponse>() {
                },
                updated -> {
                    if (teacherProjectFilter.getValue() != null) {
                        loadReviewQueue(teacherProjectFilter.getValue().id());
                        loadTeacherOverview(teacherProjectFilter.getValue().id());
                    }
                    loadSubmissionDetail(item.submissionId());
                },
                this::showError);
    }

    private VBox buildExamTab() {
        examModuleFilter = new ComboBox<>();
        examModuleFilter.setPromptText("Select a module");
        examModuleFilter.setPrefWidth(260);
        examModuleFilter.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(PlannerModule item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.code() + " — " + item.name());
            }
        });
        examModuleFilter.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(PlannerModule item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.code() + " — " + item.name());
            }
        });
        examModuleFilter.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadExamData(newValue.id());
                    }
                });

        materialTable = new TableView<>();
        materialTable.setPlaceholder(new Label("No materials yet"));
        materialTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<MaterialResponse, String> materialTitle = new TableColumn<>("Material");
        materialTitle.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().title()));
        TableColumn<MaterialResponse, String> materialType = new TableColumn<>("Type");
        materialType.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().type()));
        TableColumn<MaterialResponse, String> materialVisibility = new TableColumn<>("Visibility");
        materialVisibility.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().visibility()));
        TableColumn<MaterialResponse, String> materialVersions = new TableColumn<>("Versions");
        materialVersions.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                String.valueOf(cell.getValue().currentVersionNo())));
        materialTable.getColumns().addAll(materialTitle, materialType, materialVisibility, materialVersions);
        materialTable.setPrefHeight(150);
        materialTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadMaterialVersions(newValue.id());
                    }
                });

        quizTable = new TableView<>();
        quizTable.setPlaceholder(new Label("No quizzes yet"));
        quizTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<QuizResponse, String> quizTitle = new TableColumn<>("Quiz");
        quizTitle.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().title()));
        TableColumn<QuizResponse, String> quizDifficulty = new TableColumn<>("Difficulty");
        quizDifficulty.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().difficulty()));
        TableColumn<QuizResponse, String> quizCount = new TableColumn<>("Questions");
        quizCount.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                String.valueOf(cell.getValue().questionCount())));
        quizTable.getColumns().addAll(quizTitle, quizDifficulty, quizCount);
        quizTable.setPrefHeight(150);
        quizTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        selectedQuizId = newValue.id();
                    }
                });

        reviewCardTable = new TableView<>();
        reviewCardTable.setPlaceholder(new Label("No review cards due"));
        reviewCardTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<ReviewCardResponse, String> cardConcept = new TableColumn<>("Concept");
        cardConcept.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().concept()));
        TableColumn<ReviewCardResponse, String> cardReps = new TableColumn<>("Reps");
        cardReps.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                String.valueOf(cell.getValue().repetitions())));
        TableColumn<ReviewCardResponse, String> cardDue = new TableColumn<>("Due");
        cardDue.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatInstant(cell.getValue().dueAt())));
        reviewCardTable.getColumns().addAll(cardConcept, cardReps, cardDue);
        reviewCardTable.setPrefHeight(140);
        reviewCardTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        selectedCardId = newValue.id();
                    }
                });

        weakTopicTable = new TableView<>();
        weakTopicTable.setPlaceholder(new Label("No weak topics recorded"));
        weakTopicTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<WeakTopicResponse, String> topic = new TableColumn<>("Topic");
        topic.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().concept()));
        TableColumn<WeakTopicResponse, String> topicMastery = new TableColumn<>("Mastery");
        topicMastery.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatNumber(cell.getValue().mastery())));
        TableColumn<WeakTopicResponse, String> topicAttempts = new TableColumn<>("Attempts");
        topicAttempts.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                String.valueOf(cell.getValue().attempts())));
        weakTopicTable.getColumns().addAll(topic, topicMastery, topicAttempts);
        weakTopicTable.setPrefHeight(140);

        Button uploadButton = new Button("Upload PDF");
        uploadButton.getStyleClass().add("primary");
        uploadButton.setOnAction(e -> uploadMaterial());
        uploadButton.setVisible(hasTeacherRole());
        uploadButton.setManaged(hasTeacherRole());
        Button generateButton = new Button("Generate quiz");
        generateButton.getStyleClass().add("secondary");
        generateButton.setOnAction(e -> generateQuiz());
        generateButton.setVisible(hasTeacherRole());
        generateButton.setManaged(hasTeacherRole());
        Button examStartButton = new Button("Start / answer quiz");
        examStartButton.getStyleClass().add("secondary");
        examStartButton.setOnAction(e -> startQuiz());
        examStartButton.setVisible(isStudent());
        examStartButton.setManaged(isStudent());
        Button askButton = new Button("Ask material");
        askButton.getStyleClass().add("secondary");
        askButton.setOnAction(e -> askMaterial());
        askButton.setVisible(isStudent());
        askButton.setManaged(isStudent());
        Button reviewButton = new Button("Review card");
        reviewButton.getStyleClass().add("secondary");
        reviewButton.setOnAction(e -> reviewSelectedCard());
        reviewButton.setVisible(isStudent());
        reviewButton.setManaged(isStudent());
        HBox actions = new HBox(8, uploadButton, generateButton, examStartButton, askButton, reviewButton);

        examSummary = new Label("Select a module");
        examSummary.getStyleClass().add("details");
        readinessLabel = new Label("Readiness: —");
        examScoreLabel = new Label("Score: —");
        readinessLabel.getStyleClass().add("metric-value");
        assistantAnswer = new Label("Ask a question grounded in the uploaded material.");
        assistantAnswer.setWrapText(true);

        Label materialsLabel = new Label("Course materials");
        materialsLabel.getStyleClass().add("section-title");
        Label quizzesLabel = new Label("Quizzes");
        quizzesLabel.getStyleClass().add("section-title");
        Label reviewLabel = new Label("Review queue");
        reviewLabel.getStyleClass().add("section-title");
        Label weakLabel = new Label("Weak topics");
        weakLabel.getStyleClass().add("section-title");
        VBox content = new VBox(12, examModuleFilter, actions, readinessLabel, examScoreLabel, examSummary,
                materialsLabel, materialTable, quizzesLabel, quizTable,
                reviewLabel, reviewCardTable, weakLabel, weakTopicTable, assistantAnswer);
        content.setPadding(new Insets(18));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        VBox root = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return root;
    }

    private void loadExamData(UUID moduleId) {
        long requestId = examRequestSeq.incrementAndGet();
        selectedMaterialVersionId = null;
        selectedQuizId = null;
        selectedCardId = null;
        selectedAttemptId = null;
        currentQuestions.clear();
        materialTable.getSelectionModel().clearSelection();
        quizTable.getSelectionModel().clearSelection();
        reviewCardTable.getSelectionModel().clearSelection();
        examSummary.setText("Loading Exam Coach...");
        loadMaterials(moduleId, requestId);
        loadQuizzes(moduleId, requestId);
        if (isStudent()) {
            loadReadiness(moduleId, requestId);
            loadReviewCards(moduleId, requestId);
            loadWeakTopics(moduleId, requestId);
        }
    }

    private void loadMaterials(UUID moduleId, long requestId) {
        sendAsync(() -> authRequest("/api/v1/modules/" + moduleId + "/materials").GET().build(),
                new TypeReference<List<MaterialResponse>>() {
                },
                materials -> {
                    if (requestId == examRequestSeq.get()) {
                        materialTable.setItems(FXCollections.observableArrayList(materials));
                        examSummary.setText(materials.size() + " materials");
                    }
                },
                error -> guardExamError(requestId, "Could not load materials: " + error));
    }

    private void loadMaterialVersions(UUID materialId) {
        long requestId = examVersionRequestSeq.incrementAndGet();
        sendAsync(() -> authRequest("/api/v1/materials/" + materialId + "/versions").GET().build(),
                new TypeReference<List<MaterialVersionResponse>>() {
                },
                versions -> {
                    if (requestId != examVersionRequestSeq.get()) {
                        return;
                    }
                    selectedMaterialVersionId = versions.isEmpty() ? null : versions.get(0).id();
                },
                error -> {
                    if (requestId == examVersionRequestSeq.get()) {
                        guardExamError(examRequestSeq.get(), "Could not load versions: " + error);
                    }
                });
    }

    private void loadQuizzes(UUID moduleId, long requestId) {
        sendAsync(() -> authRequest("/api/v1/modules/" + moduleId + "/quizzes").GET().build(),
                new TypeReference<List<QuizResponse>>() {
                },
                quizzes -> {
                    if (requestId == examRequestSeq.get()) {
                        quizTable.setItems(FXCollections.observableArrayList(quizzes));
                    }
                },
                error -> guardExamError(requestId, "Could not load quizzes: " + error));
    }

    private void loadReadiness(UUID moduleId, long requestId) {
        sendAsync(() -> authRequest("/api/v1/modules/" + moduleId + "/readiness").GET().build(),
                new TypeReference<ReadinessResponse>() {
                },
                readiness -> {
                    if (requestId == examRequestSeq.get()) {
                        readinessLabel.setText("Readiness: " + formatNumber(readiness.score())
                                + " (" + readiness.label() + (readiness.estimate() ? ", estimate" : "") + ")");
                    }
                },
                error -> guardExamError(requestId, "Readiness: " + error));
    }

    private void loadReviewCards(UUID moduleId, long requestId) {
        sendAsync(() -> authRequest("/api/v1/modules/" + moduleId + "/review-cards").GET().build(),
                new TypeReference<List<ReviewCardResponse>>() {
                },
                cards -> {
                    if (requestId == examRequestSeq.get()) {
                        reviewCardTable.setItems(FXCollections.observableArrayList(cards));
                    }
                },
                error -> guardExamError(requestId, "Could not load review cards: " + error));
    }

    private void loadWeakTopics(UUID moduleId, long requestId) {
        sendAsync(() -> authRequest("/api/v1/modules/" + moduleId + "/weak-topics").GET().build(),
                new TypeReference<List<WeakTopicResponse>>() {
                },
                topics -> {
                    if (requestId == examRequestSeq.get()) {
                        weakTopicTable.setItems(FXCollections.observableArrayList(topics));
                    }
                },
                error -> guardExamError(requestId, "Could not load weak topics: " + error));
    }

    private void guardExamError(long requestId, String message) {
        if (requestId == examRequestSeq.get()) {
            examSummary.setText(message);
        }
    }

    private void uploadMaterial() {
        if (examModuleFilter.getValue() == null) {
            showError("Select a module first.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Upload course PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
        File file = chooser.showOpenDialog(primaryStage);
        if (file == null) {
            return;
        }
        UUID moduleId = examModuleFilter.getValue().id();
        long requestId = examRequestSeq.incrementAndGet();
        CompletableFuture.supplyAsync(() -> {
            try {
                return Files.readAllBytes(file.toPath());
            } catch (IOException exception) {
                throw new CompletionException(exception);
            }
        }).thenAccept(bytes -> Platform.runLater(() -> sendAsync(
                () -> buildUploadRequest(moduleId, file, bytes),
                new TypeReference<MaterialResponse>() {
                },
                material -> {
                    if (requestId == examRequestSeq.get()) {
                        examSummary.setText("Uploaded " + material.title());
                        loadExamData(moduleId);
                    }
                },
                error -> guardExamError(requestId, "Upload failed: " + error))));
    }

    private HttpRequest buildUploadRequest(UUID moduleId, File file, byte[] bytes) {
        String boundary = "----UniFlowBoundary" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        try {
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\""
                    + file.getName() + "\"\r\nContent-Type: application/pdf\r\n\r\n")
                    .getBytes(StandardCharsets.UTF_8));
            body.write(bytes);
            body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not build upload request", exception);
        }
        return HttpRequest.newBuilder(URI.create(API_BASE + "/api/v1/modules/" + moduleId + "/materials"))
                .header("Authorization", "Bearer " + currentTokens.accessToken())
                .setHeader("Content-Type", "multipart/form-data; boundary=" + boundary)
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build();
    }

    private void generateQuiz() {
        if (selectedMaterialVersionId == null || examModuleFilter.getValue() == null) {
            showError("Select a material first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog("Quiz");
        dialog.setHeaderText("Quiz title");
        Optional<String> title = dialog.showAndWait();
        if (title.isEmpty() || title.get().isBlank()) {
            return;
        }
        long requestId = examRequestSeq.incrementAndGet();
        QuizRequest request = new QuizRequest(title.get().trim(), "MEDIUM", 8);
        sendAsync(() -> authRequest("/api/v1/material-versions/" + selectedMaterialVersionId + "/quizzes")
                        .POST(jsonBody(request)).build(),
                new TypeReference<QuizResponse>() {
                },
                quiz -> {
                    if (requestId == examRequestSeq.get()) {
                        examSummary.setText("Generated " + quiz.title());
                        loadExamData(examModuleFilter.getValue().id());
                    }
                },
                error -> guardExamError(requestId, "Generation failed: " + error));
    }

    private void startQuiz() {
        if (selectedQuizId == null) {
            showError("Select a quiz first.");
            return;
        }
        long requestId = examRequestSeq.incrementAndGet();
        sendAsync(() -> authRequest("/api/v1/quizzes/" + selectedQuizId + "/attempts")
                        .POST(HttpRequest.BodyPublishers.noBody()).build(),
                new TypeReference<AttemptResponse>() {
                },
                attempt -> {
                    if (requestId != examRequestSeq.get()) {
                        return;
                    }
                    selectedAttemptId = attempt.id();
                    currentQuestions = new ArrayList<>(attempt.questions());
                    showAnswerDialog(currentQuestions).ifPresent(this::submitAnswers);
                },
                error -> guardExamError(requestId, "Could not start quiz: " + error));
    }

    private Optional<List<AnswerRequest>> showAnswerDialog(List<QuizQuestionResponse> questions) {
        Dialog<List<AnswerRequest>> dialog = new Dialog<>();
        dialog.setHeaderText("Answer " + questions.size() + " questions");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.APPLY);
        VBox fields = new VBox(8);
        List<Supplier<String>> answers = new ArrayList<>();
        for (QuizQuestionResponse question : questions) {
            Label label = new Label(question.position() + ". " + question.prompt());
            label.setWrapText(true);
            if ("MCQ".equals(question.type()) || "TRUE_FALSE".equals(question.type())) {
                List<String> options = "TRUE_FALSE".equals(question.type())
                        ? List.of("true", "false")
                        : question.options();
                ComboBox<String> choice = new ComboBox<>(FXCollections.observableArrayList(options));
                choice.setPrefWidth(420);
                fields.getChildren().addAll(label, choice);
                answers.add(() -> choice.getValue());
            } else {
                TextField input = new TextField();
                input.setPrefWidth(420);
                fields.getChildren().addAll(label, input);
                answers.add(() -> input.getText());
            }
        }
        ScrollPane pane = new ScrollPane(fields);
        pane.setFitToWidth(true);
        pane.setPrefHeight(360);
        dialog.getDialogPane().setContent(pane);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.APPLY) {
                return null;
            }
            List<AnswerRequest> result = new ArrayList<>();
            for (int i = 0; i < questions.size(); i++) {
                String response = answers.get(i).get();
                result.add(new AnswerRequest(questions.get(i).id(), response == null ? "" : response.trim()));
            }
            return result;
        });
        return dialog.showAndWait();
    }

    private void submitAnswers(List<AnswerRequest> answers) {
        if (selectedAttemptId == null) {
            showError("Start a quiz first.");
            return;
        }
        long requestId = examRequestSeq.incrementAndGet();
        sendAsync(() -> authRequest("/api/v1/attempts/" + selectedAttemptId + "/answers")
                        .POST(jsonBody(answers)).build(),
                new TypeReference<AttemptResultResponse>() {
                },
                result -> {
                    if (requestId == examRequestSeq.get()) {
                        examScoreLabel.setText("Score " + formatNumber(result.score()) + " / "
                                + formatNumber(result.maxScore()) + " · "
                                + result.answers().stream().filter(AnswerResultResponse::correct).count()
                                + " correct");
                        if (examModuleFilter.getValue() != null) {
                            loadExamData(examModuleFilter.getValue().id());
                        }
                    }
                },
                error -> guardExamError(requestId, "Could not submit answers: " + error));
    }

    private void askMaterial() {
        if (selectedMaterialVersionId == null) {
            showError("Select a material first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setHeaderText("Question about this material");
        Optional<String> question = dialog.showAndWait();
        if (question.isEmpty() || question.get().isBlank()) {
            return;
        }
        long requestId = examRequestSeq.incrementAndGet();
        GroundedAnswerRequest request = new GroundedAnswerRequest(question.get().trim());
        sendAsync(() -> authRequest("/api/v1/material-versions/" + selectedMaterialVersionId + "/ask")
                        .POST(jsonBody(request)).build(),
                new TypeReference<GroundedAnswerResponse>() {
                },
                answer -> {
                    if (requestId == examRequestSeq.get()) {
                        assistantAnswer.setText(answer.answer()
                                + (answer.citedPages().isEmpty() ? "" : " [pages " + answer.citedPages() + "]"));
                    }
                },
                error -> guardExamError(requestId, "Assistant failed: " + error));
    }

    private void reviewSelectedCard() {
        if (selectedCardId == null) {
            showError("Select a review card first.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog("5");
        dialog.setHeaderText("Quality 0-5 (5 = easy)");
        Optional<String> quality = dialog.showAndWait();
        if (quality.isEmpty()) {
            return;
        }
        int value;
        try {
            value = Integer.parseInt(quality.get().trim());
        } catch (NumberFormatException exception) {
            showError("Enter a number from 0 to 5.");
            return;
        }
        if (value < 0 || value > 5) {
            showError("Quality must be between 0 and 5.");
            return;
        }
        long requestId = examRequestSeq.incrementAndGet();
        CardReviewRequest request = new CardReviewRequest(value);
        sendAsync(() -> authRequest("/api/v1/review-cards/" + selectedCardId + "/review")
                        .POST(jsonBody(request)).build(),
                new TypeReference<ReviewCardResponse>() {
                },
                card -> {
                    if (requestId == examRequestSeq.get() && examModuleFilter.getValue() != null) {
                        loadExamData(examModuleFilter.getValue().id());
                    }
                },
                error -> guardExamError(requestId, "Review failed: " + error));
    }

    private VBox buildCalendarTab() {
        Button previous = new Button("‹");
        previous.getStyleClass().add("secondary");
        previous.setOnAction(e -> {
            calendarMonth = calendarMonth.minusMonths(1);
            loadCalendar();
        });
        Button next = new Button("›");
        next.getStyleClass().add("secondary");
        next.setOnAction(e -> {
            calendarMonth = calendarMonth.plusMonths(1);
            loadCalendar();
        });
        calendarLabel = new Label();
        calendarLabel.getStyleClass().add("section-title");
        Button export = new Button("Export .ics");
        export.getStyleClass().add("primary");
        export.setOnAction(e -> exportCalendar());
        calendarStatus = new Label();
        calendarStatus.getStyleClass().add("details");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, previous, calendarLabel, next, spacer, calendarStatus, export);
        header.setAlignment(Pos.CENTER_LEFT);

        calendarGrid = new GridPane();
        calendarGrid.getStyleClass().add("calendar-grid");
        calendarGrid.setHgap(6);
        calendarGrid.setVgap(6);
        for (int i = 0; i < 7; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 7);
            column.setHgrow(Priority.ALWAYS);
            calendarGrid.getColumnConstraints().add(column);
        }
        RowConstraints headerRow = new RowConstraints();
        headerRow.setMinHeight(30);
        headerRow.setPrefHeight(30);
        calendarGrid.getRowConstraints().add(headerRow);
        for (int i = 0; i < 6; i++) {
            RowConstraints row = new RowConstraints();
            row.setVgrow(Priority.ALWAYS);
            row.setPercentHeight(100.0 / 6);
            calendarGrid.getRowConstraints().add(row);
        }

        VBox root = new VBox(12, header, calendarGrid);
        root.setPadding(new Insets(18));
        VBox.setVgrow(calendarGrid, Priority.ALWAYS);
        return root;
    }

    private VBox buildNotificationsTab() {
        Label title = new Label("Notifications");
        title.getStyleClass().add("section-title");

        notificationFilter = new ComboBox<>(FXCollections.observableArrayList("All", "Unread"));
        notificationFilter.setValue("All");
        notificationFilter.setOnAction(e -> loadNotifications(0));
        notificationTable = new TableView<>();
        notificationTable.setPlaceholder(new Label("No notifications yet"));
        notificationTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        notificationTable.getColumns().add(column("Type", NotificationResponse::type));
        notificationTable.getColumns().add(column("Title", NotificationResponse::title));
        notificationTable.getColumns().add(column("Message", NotificationResponse::body));
        notificationTable.getColumns().add(column("Received", notification -> formatInstant(notification.createdAt())));
        notificationTable.getColumns().add(column("Read", notification -> notification.read() ? "Yes" : "No"));

        Button refresh = new Button("Refresh");
        refresh.getStyleClass().add("secondary");
        refresh.setOnAction(e -> loadNotifications(notificationPage));
        Button markRead = new Button("Mark selected as read");
        markRead.getStyleClass().add("primary");
        markRead.setOnAction(e -> markSelectedNotificationRead());
        Button previous = new Button("Previous");
        previous.setOnAction(e -> loadNotifications(Math.max(0, notificationPage - 1)));
        Button next = new Button("Next");
        next.setOnAction(e -> {
            if (notificationTotalPages == 0 || notificationPage + 1 < notificationTotalPages) {
                loadNotifications(notificationPage + 1);
            }
        });
        notificationStatus = metricValue();
        HBox pager = new HBox(8, previous, notificationStatus, next);
        pager.setAlignment(Pos.CENTER_LEFT);
        HBox actions = new HBox(10, refresh, markRead, pager);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(12, title, notificationFilter, actions, notificationTable);
        VBox.setVgrow(notificationTable, Priority.ALWAYS);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        VBox root = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return root;
    }

    private VBox buildSchedulerTab() {
        Label title = new Label("Smart Scheduler");
        title.getStyleClass().add("section-title");

        scheduleTable = new TableView<>();
        scheduleTable.setPlaceholder(new Label("No study plan available"));
        scheduleTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        scheduleTable.getColumns().add(column("Date", day -> day.date().toString()));
        scheduleTable.getColumns().add(column("Capacity", day -> formatHours(day.capacityHours())));
        scheduleTable.getColumns().add(column("Planned", day -> formatHours(day.plannedHours())));
        scheduleTable.getColumns().add(column("Items", day -> day.items().stream()
                .map(item -> item.title() + " (" + formatHours(item.hours()) + ")")
                .collect(Collectors.joining("; "))));
        scheduleSummary = metricValue();
        scheduleStatus = metricValue();

        Button refresh = new Button("Generate plan");
        refresh.getStyleClass().add("primary");
        refresh.setOnAction(e -> loadSchedule());
        HBox actions = new HBox(10, refresh, scheduleSummary);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(12, title, actions, scheduleTable, scheduleStatus);
        VBox.setVgrow(scheduleTable, Priority.ALWAYS);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        VBox root = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return root;
    }

    private <T> TableColumn<T, String> column(String name, java.util.function.Function<T, String> value) {
        TableColumn<T, String> result = new TableColumn<>(name);
        result.setCellValueFactory(data -> new ReadOnlyStringWrapper(value.apply(data.getValue())));
        return result;
    }

    private void selectTab(String title) {
        if (tabs == null) {
            return;
        }
        tabs.getTabs().stream()
                .filter(tab -> title.equals(tab.getText()))
                .findFirst()
                .ifPresent(tab -> tabs.getSelectionModel().select(tab));
    }

    private void loadUnreadCount() {
        long requestId = unreadRequestSeq.incrementAndGet();
        sendAsync(
                () -> authRequest("/api/v1/notifications/unread-count").GET().build(),
                new TypeReference<UnreadCountResponse>() {
                },
                count -> Platform.runLater(() -> {
                    if (requestId == unreadRequestSeq.get() && currentTokens != null) {
                        updateUnreadBadge(count.unread());
                    }
                }),
                this::showError
        );
    }

    private void updateUnreadBadge(long count) {
        if (unreadBadge == null) {
            return;
        }
        unreadBadge.setText(count > 99 ? "99+" : String.valueOf(count));
        unreadBadge.setVisible(count > 0);
        unreadBadge.setManaged(count > 0);
    }

    private void loadNotifications(int page) {
        long requestId = notificationRequestSeq.incrementAndGet();
        int safePage = Math.max(page, 0);
        String unreadOnly = notificationFilter != null && "Unread".equals(notificationFilter.getValue())
                ? "true"
                : "false";
        sendAsync(
                () -> authRequest("/api/v1/notifications?unreadOnly=" + unreadOnly
                        + "&page=" + safePage + "&size=" + PAGE_SIZE).GET().build(),
                new TypeReference<PageResponse<NotificationResponse>>() {
                },
                response -> Platform.runLater(() -> {
                    if (requestId != notificationRequestSeq.get()) {
                        return;
                    }
                    notificationPage = response.page();
                    notificationTotalPages = response.totalPages();
                    if (currentTokens == null) {
                        return;
                    }
                    notificationTable.setItems(FXCollections.observableArrayList(response.content()));
                    notificationStatus.setText("Page " + (response.page() + 1) + " / "
                            + Math.max(1, response.totalPages()) + " · " + response.totalElements() + " total");
                    loadUnreadCount();
                }),
                this::showError
        );
    }

    private void markSelectedNotificationRead() {
        NotificationResponse selected = notificationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a notification first.");
            return;
        }
        sendWithRetry(() -> authRequest("/api/v1/notifications/" + selected.id() + "/read")
                .POST(HttpRequest.BodyPublishers.noBody()).build())
                .whenComplete((response, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        showError(describe(error));
                        return;
                    }
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        showError(extractErrorMessage(response));
                        return;
                    }
                    loadNotifications(notificationPage);
                }));
    }

    private void loadSchedule() {
        long requestId = scheduleRequestSeq.incrementAndGet();
        String baseQuery = "/api/v1/planner/schedule?hoursPerDay=4&days=7";
        PlannerModule selectedModule = moduleFilter == null ? null : moduleFilter.getValue();
        String query = selectedModule == null
                ? baseQuery
                : baseQuery + "&moduleId=" + encode(selectedModule.id().toString());
        sendAsync(
                () -> authRequest(query).GET().build(),
                new TypeReference<StudyPlanResponse>() {
                },
                plan -> Platform.runLater(() -> {
                    if (requestId != scheduleRequestSeq.get() || currentTokens == null) {
                        return;
                    }
                    scheduleTable.setItems(FXCollections.observableArrayList(plan.days()));
                    StringBuilder summary = new StringBuilder("Planned ")
                            .append(formatHours(plan.totalPlannedHours())).append(" of ")
                            .append(formatHours(plan.totalRequiredHours()));
                    if (!plan.collisions().isEmpty()) {
                        String collisions = plan.collisions().stream()
                                .map(this::describeCollision)
                                .collect(Collectors.joining("; "));
                        summary.append(" · Collisions: ").append(collisions);
                    }
                    scheduleSummary.setText(summary.toString());
                    scheduleStatus.setText("Plan for " + plan.startDate() + " · " + plan.daysRequested() + " days");
                }),
                this::showError
        );
    }

    private String describeCollision(StudyPlanCollision collision) {
        return collision.title() + " (" + collision.reason() + ", "
                + formatHours(collision.unplannedHours()) + " unplanned)";
    }

    private void startNotifications() {
        stopNotifications();
        if (currentTokens == null) {
            return;
        }
        notificationSocket = new NotificationWebSocketClient(
                API_BASE,
                currentTokens.accessToken(),
                objectMapper,
                event -> Platform.runLater(() -> {
                    if (currentTokens == null || sessionExpired) {
                        return;
                    }
                    updateUnreadBadge(Long.MAX_VALUE);
                    loadUnreadCount();
                    loadNotifications(0);
                }),
                () -> Platform.runLater(() -> {
                    if (currentTokens != null && !sessionExpired) {
                        loadUnreadCount();
                    }
                })
        );
        notificationSocket.start();
    }

    private void stopNotifications() {
        NotificationWebSocketClient client = notificationSocket;
        notificationSocket = null;
        if (client != null) {
            client.stop();
        }
    }

    private VBox buildAccountTab() {
        Label title = new Label("Account");
        title.getStyleClass().add("section-title");

        VBox card = new VBox(8,
                new Label("Name: " + currentUser.firstName() + " " + currentUser.lastName()),
                new Label("Email: " + currentUser.email()),
                new Label("School: " + currentUser.schoolId()),
                new Label("Roles: " + String.join(", ", currentUser.roles())),
                new Label("Access token: active (auto-refresh enabled)")
        );
        card.getStyleClass().add("detail-card");

        Button logout = new Button("Log out");
        logout.getStyleClass().add("secondary");
        logout.setOnAction(e -> logout());

        VBox root = new VBox(16, title, card, logout);
        root.setPadding(new Insets(18));
        return root;
    }

    private void loadModules() {
        sendAsync(() -> authRequest("/api/v1/planner/modules").GET().build(),
                new TypeReference<List<PlannerModule>>() {
                },
                list -> {
                    modules.clear();
                    modules.addAll(list);
                        if (moduleFilter != null) {
                            moduleFilter.getItems().clear();
                            moduleFilter.getItems().add(new PlannerModule(null, "ALL", "All modules"));
                            moduleFilter.getItems().addAll(list);
                            moduleFilter.getSelectionModel().selectFirst();
                        }
                        if (examModuleFilter != null) {
                            examModuleFilter.getItems().setAll(list);
                            if (!list.isEmpty()) {
                                examModuleFilter.getSelectionModel().selectFirst();
                            }
                        }
                },
                this::showError);
    }

    private void loadDashboard() {
        dashboardStatus.setText("Loading dashboard...");
        sendAsync(() -> authRequest("/api/v1/planner/dashboard").GET().build(),
                new TypeReference<PlannerDashboardResponse>() {
                },
                dashboard -> {
                    totalHoursValue.setText(formatNumber(dashboard.totalRemainingHours()));
                    dailyHoursValue.setText(formatNumber(dashboard.recommendedDailyHours()) + " h");
                    highWorkloadValue.setText(dashboard.highWorkload() ? "Yes" : "No");
                    highWorkloadValue.getStyleClass().remove("metric-alert");
                    if (dashboard.highWorkload()) {
                        highWorkloadValue.getStyleClass().add("metric-alert");
                    }
                    farthestDeadlineValue.setText(dashboard.farthestDeadlineDays() + " days");
                    todayTable.setItems(FXCollections.observableArrayList(dashboard.todayPlan()));
                    upcomingTable.setItems(FXCollections.observableArrayList(dashboard.upcoming()));
                    overdueTable.setItems(FXCollections.observableArrayList(dashboard.overdue()));
                    dashboardStatus.setText("Updated " + DATE_FORMAT.format(Instant.now()));
                },
                error -> {
                    dashboardStatus.setText("Could not load dashboard");
                    showError(error);
                });
    }

    private void loadActivities(int page) {
        activityPage = Math.max(page, 0);
        long requestId = activityRequestSeq.incrementAndGet();
        StringBuilder path = new StringBuilder("/api/v1/activities?page=")
                .append(activityPage)
                .append("&size=")
                .append(PAGE_SIZE);

        PlannerModule module = moduleFilter == null ? null : moduleFilter.getValue();
        if (module != null && module.id() != null) {
            path.append("&moduleId=").append(module.id());
        }
        if (typeFilter != null && typeFilter.getValue() != null && !"All types".equals(typeFilter.getValue())) {
            path.append("&type=").append(encode(typeFilter.getValue()));
        }
        if (statusFilter != null && statusFilter.getValue() != null && !"All statuses".equals(statusFilter.getValue())) {
            path.append("&status=").append(encode(statusFilter.getValue()));
        }
        if (searchField != null && !searchField.getText().isBlank()) {
            path.append("&q=").append(encode(searchField.getText().trim()));
        }
        if (fromPicker != null && fromPicker.getValue() != null) {
            path.append("&from=").append(encode(fromPicker.getValue()
                    .atStartOfDay(ZoneOffset.UTC).toInstant().toString()));
        }
        if (toPicker != null && toPicker.getValue() != null) {
            path.append("&to=").append(encode(toPicker.getValue().plusDays(1)
                    .atStartOfDay(ZoneOffset.UTC).toInstant().toString()));
        }

        activityStatus.setText("Loading activities...");
        sendAsync(() -> authRequest(path.toString()).GET().build(),
                new TypeReference<PageResponse<ActivityResponse>>() {
                },
                result -> {
                    if (requestId != activityRequestSeq.get()) {
                        return;
                    }
                    activityTable.setItems(FXCollections.observableArrayList(result.content()));
                    activityPage = result.page();
                    activityTotalPages = result.totalPages();
                    pageLabel.setText("Page " + (result.page() + 1) + " of " + Math.max(result.totalPages(), 1));
                    previousPageButton.setDisable(result.page() <= 0);
                    nextPageButton.setDisable(result.page() + 1 >= result.totalPages());
                    activityStatus.setText(result.totalElements() + " activities");
                    if (result.content().isEmpty()) {
                        updateActivityDetail(null);
                    }
                },
                error -> {
                    if (requestId != activityRequestSeq.get()) {
                        return;
                    }
                    activityStatus.setText("Could not load activities");
                    showError(error);
                });
    }

    private void updateActivityDetail(ActivityResponse activity) {
        selectedActivity = activity;
        boolean hasActivity = activity != null;
        if (!hasActivity) {
            detailTitle.setText("Select an activity");
            detailMeta.setText("");
            detailDescription.setText("");
            startButton.setVisible(false);
            completeButton.setVisible(false);
            publishButton.setVisible(false);
            closeButton.setVisible(false);
            archiveButton.setVisible(false);
            startButton.setManaged(false);
            completeButton.setManaged(false);
            publishButton.setManaged(false);
            closeButton.setManaged(false);
            archiveButton.setManaged(false);
            return;
        }

        detailTitle.setText(activity.title());
        StringBuilder meta = new StringBuilder();
        meta.append(activity.moduleCode() == null ? "Module" : activity.moduleCode())
                .append(" · ")
                .append(activity.type())
                .append(" · ")
                .append(activity.status());
        if (activity.dueAt() != null) {
            meta.append(" · due ").append(DATE_FORMAT.format(activity.dueAt()));
        }
        meta.append(" · ").append(formatHours(activity.estimatedHours())).append(" estimated");
        if (activity.remainingHours() != null) {
            meta.append(" · ").append(formatHours(activity.remainingHours())).append(" remaining");
        }
        detailMeta.setText(meta.toString());
        detailDescription.setText(activity.description() == null || activity.description().isBlank()
                ? "No description"
                : activity.description());

        boolean student = isStudent();
        boolean published = "PUBLISHED".equals(activity.status());
        boolean project = "PROJECT".equals(activity.type());
        boolean completed = "COMPLETED".equals(activity.completionStatus());

        startButton.setVisible(student && published && !project);
        startButton.setManaged(startButton.isVisible());
        startButton.setDisable(completed);
        startButton.setText(completed ? "Completed" : "Update progress");

        completeButton.setVisible(student && published && !project);
        completeButton.setManaged(completeButton.isVisible());
        completeButton.setDisable(completed);

        publishButton.setVisible(!student && "DRAFT".equals(activity.status()));
        publishButton.setManaged(publishButton.isVisible());

        closeButton.setVisible(!student && published);
        closeButton.setManaged(closeButton.isVisible());

        archiveButton.setVisible(!student && (published || "CLOSED".equals(activity.status())));
        archiveButton.setManaged(archiveButton.isVisible());
    }

    private void updateCompletion(String status) {
        if (selectedActivity == null) {
            return;
        }
        ActivityResponse activity = selectedActivity;
        BigDecimal remaining = activity.remainingHours();
        if ("IN_PROGRESS".equals(status)) {
            String defaultValue = remaining == null
                    ? activity.estimatedHours().toPlainString()
                    : remaining.toPlainString();
            TextInputDialog dialog = new TextInputDialog(defaultValue);
            dialog.setTitle("Update progress");
            dialog.setHeaderText("Remaining hours for " + activity.title());
            dialog.setContentText("Hours left:");
            Optional<String> result = dialog.showAndWait();
            if (result.isEmpty()) {
                return;
            }
            try {
                remaining = new BigDecimal(result.get().trim());
            } catch (NumberFormatException exception) {
                showError("Enter a valid number of hours.");
                return;
            }
            if (remaining.signum() < 0) {
                showError("Hours cannot be negative.");
                return;
            }
        } else {
            remaining = null;
        }

        UpdateCompletionRequest request = new UpdateCompletionRequest(status, remaining);
        String path = "/api/v1/activities/" + activity.id() + "/completion";
        sendAsync(() -> authRequest(path).PUT(jsonBody(request)).build(),
                new TypeReference<ActivityResponse>() {
                },
                updated -> {
                    loadActivities(activityPage);
                    loadDashboard();
                },
                this::showError);
    }

    private void teacherAction(String action) {
        if (selectedActivity == null) {
            return;
        }
        String path = "/api/v1/activities/" + selectedActivity.id() + "/" + action;
        sendAsync(() -> authRequest(path).POST(HttpRequest.BodyPublishers.noBody()).build(),
                new TypeReference<ActivityResponse>() {
                },
                updated -> {
                    loadActivities(activityPage);
                    loadDashboard();
                },
                this::showError);
    }

    private void loadCalendar() {
        LocalDate first = calendarMonth.atDay(1);
        LocalDate last = calendarMonth.atEndOfMonth();
        Instant from = first.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = last.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        calendarStatus.setText("Loading calendar...");
        String path = "/api/v1/planner/calendar?from=" + encode(from.toString()) + "&to=" + encode(to.toString());
        sendAsync(() -> authRequest(path).GET().build(),
                new TypeReference<List<CalendarEvent>>() {
                },
                events -> {
                    renderCalendar(events);
                    calendarStatus.setText(events.size() + " deadlines");
                },
                error -> {
                    calendarStatus.setText("Could not load calendar");
                    showError(error);
                });
    }

    private void renderCalendar(List<CalendarEvent> events) {
        calendarGrid.getChildren().clear();
        String[] weekdays = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        for (int i = 0; i < weekdays.length; i++) {
            Label label = new Label(weekdays[i]);
            label.getStyleClass().add("calendar-weekday");
            label.setMaxWidth(Double.MAX_VALUE);
            label.setAlignment(Pos.CENTER);
            calendarGrid.add(label, i, 0);
        }

        Map<LocalDate, List<CalendarEvent>> eventsByDate = events.stream()
                .filter(event -> event.dueAt() != null)
                .collect(Collectors.groupingBy(event ->
                        event.dueAt().atZone(ZoneOffset.UTC).toLocalDate()));

        LocalDate firstOfMonth = calendarMonth.atDay(1);
        LocalDate gridStart = firstOfMonth.minusDays(firstOfMonth.getDayOfWeek().getValue() - 1L);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        for (int i = 0; i < 42; i++) {
            LocalDate date = gridStart.plusDays(i);
            VBox cell = new VBox(4);
            cell.getStyleClass().add("calendar-cell");
            if (date.getMonth() != calendarMonth.getMonth()) {
                cell.getStyleClass().add("calendar-cell-outside");
            }
            if (date.equals(today)) {
                cell.getStyleClass().add("calendar-cell-today");
            }

            Label dayNumber = new Label(String.valueOf(date.getDayOfMonth()));
            dayNumber.getStyleClass().add("calendar-date");
            cell.getChildren().add(dayNumber);

            List<CalendarEvent> dayEvents = eventsByDate.getOrDefault(date, List.of());
            dayEvents.stream().limit(3).forEach(event -> {
                Label eventLabel = new Label(event.title());
                eventLabel.getStyleClass().add("calendar-event");
                eventLabel.setMaxWidth(Double.MAX_VALUE);
                eventLabel.setTooltip(new Tooltip(
                        (event.moduleCode() == null ? "Module" : event.moduleCode())
                                + " · " + event.type()
                                + "\n" + event.title()
                                + "\nDue " + DATE_FORMAT.format(event.dueAt())));
                cell.getChildren().add(eventLabel);
            });
            if (dayEvents.size() > 3) {
                Label more = new Label("+" + (dayEvents.size() - 3) + " more");
                more.getStyleClass().add("calendar-more");
                cell.getChildren().add(more);
            }

            cell.setMaxWidth(Double.MAX_VALUE);
            cell.setMaxHeight(Double.MAX_VALUE);
            GridPane.setHgrow(cell, Priority.ALWAYS);
            GridPane.setVgrow(cell, Priority.ALWAYS);
            calendarGrid.add(cell, i % 7, 1 + i / 7);
        }

        calendarLabel.setText(calendarMonth.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                + " " + calendarMonth.getYear());
    }

    private void exportCalendar() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export UniFlow calendar");
        chooser.setInitialFileName("uniflow-calendar.ics");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("iCalendar", "*.ics"));
        File file = chooser.showSaveDialog(primaryStage);
        if (file == null) {
            return;
        }

        LocalDate first = calendarMonth.atDay(1);
        LocalDate last = calendarMonth.atEndOfMonth();
        Instant from = first.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = last.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        String path = "/api/v1/planner/calendar.ics?from=" + encode(from.toString())
                + "&to=" + encode(to.toString());

        sendWithRetry(() -> authRequest(path).GET().build())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        throw new ApiCallException(extractErrorMessage(response));
                    }
                    return response.body();
                })
                .whenComplete((body, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        showError(describe(error));
                        return;
                    }
                    try {
                        Files.writeString(file.toPath(), body, StandardCharsets.UTF_8);
                        calendarStatus.setText("Exported " + file.getName());
                    } catch (IOException exception) {
                        showError("Could not write file: " + exception.getMessage());
                    }
                }));
    }

    private TableView<WorkloadItem> workloadTable(String emptyText) {
        TableView<WorkloadItem> table = new TableView<>();
        table.setPlaceholder(new Label(emptyText));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(220);

        TableColumn<WorkloadItem, String> title = new TableColumn<>("Activity");
        title.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().title()));

        TableColumn<WorkloadItem, String> module = new TableColumn<>("Module");
        module.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().moduleCode() == null ? "—" : cell.getValue().moduleCode()));

        TableColumn<WorkloadItem, String> due = new TableColumn<>("Due");
        due.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatInstant(cell.getValue().dueAt())));

        TableColumn<WorkloadItem, String> remaining = new TableColumn<>("Remaining");
        remaining.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatHours(cell.getValue().remainingHours())));

        TableColumn<WorkloadItem, String> suggested = new TableColumn<>("Today");
        suggested.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatHours(cell.getValue().suggestedHoursToday())));

        table.getColumns().addAll(title, module, due, remaining, suggested);
        return table;
    }

    private TableView<ActivityResponse> activityTable() {
        TableView<ActivityResponse> table = new TableView<>();
        table.setPlaceholder(new Label("No activities match these filters"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<ActivityResponse, String> title = new TableColumn<>("Activity");
        title.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().title()));

        TableColumn<ActivityResponse, String> module = new TableColumn<>("Module");
        module.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().moduleCode() == null ? "—" : cell.getValue().moduleCode()));

        TableColumn<ActivityResponse, String> type = new TableColumn<>("Type");
        type.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().type()));

        TableColumn<ActivityResponse, String> due = new TableColumn<>("Due");
        due.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatInstant(cell.getValue().dueAt())));

        TableColumn<ActivityResponse, String> status = new TableColumn<>("Status");
        status.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().status()));

        TableColumn<ActivityResponse, String> remaining = new TableColumn<>("Remaining");
        remaining.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                formatHours(cell.getValue().remainingHours())));

        TableColumn<ActivityResponse, String> progress = new TableColumn<>("Progress");
        progress.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                cell.getValue().completionStatus() == null ? "—" : cell.getValue().completionStatus()));

        table.getColumns().addAll(title, module, type, due, status, remaining, progress);
        return table;
    }

    private VBox section(String title, javafx.scene.Node content) {
        Label label = new Label(title);
        label.getStyleClass().add("section-title");
        VBox box = new VBox(8, label, content);
        VBox.setVgrow(content, Priority.ALWAYS);
        return box;
    }

    private VBox metricCard(String label, Label value) {
        Label caption = new Label(label);
        caption.getStyleClass().add("metric-label");
        VBox card = new VBox(4, value, caption);
        card.getStyleClass().add("metric-card");
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private Label metricValue() {
        Label label = new Label("—");
        label.getStyleClass().add("metric-value");
        return label;
    }

    private ListCell<PlannerModule> moduleCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(PlannerModule item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.code() + " — " + item.name());
            }
        };
    }

    private HttpRequest.Builder authRequest(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(API_BASE + path))
                .header("Authorization", "Bearer " + currentTokens.accessToken())
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(10));
    }

    private HttpRequest.BodyPublisher jsonBody(Object payload) {
        try {
            return HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize request", exception);
        }
    }

    private <T> void sendAsync(
            Supplier<HttpRequest> requestSupplier,
            TypeReference<T> type,
            Consumer<T> onSuccess,
            Consumer<String> onError
    ) {
        sendWithRetry(requestSupplier)
                .thenApply(response -> {
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        throw new ApiCallException(extractErrorMessage(response));
                    }
                    try {
                        return objectMapper.readValue(response.body(), type);
                    } catch (Exception exception) {
                        throw new ApiCallException("Could not parse response: " + exception.getMessage());
                    }
                })
                .whenComplete((value, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        onError.accept(describe(error));
                    } else {
                        onSuccess.accept(value);
                    }
                }));
    }

    private CompletionStage<HttpResponse<String>> sendWithRetry(Supplier<HttpRequest> requestSupplier) {
        return sendWithRetry(requestSupplier, HttpResponse.BodyHandlers.ofString());
    }

    private <T> CompletionStage<HttpResponse<T>> sendWithRetry(
            Supplier<HttpRequest> requestSupplier, HttpResponse.BodyHandler<T> bodyHandler) {
        return httpClient.sendAsync(requestSupplier.get(), bodyHandler)
                .thenCompose(response -> {
                    if (response.statusCode() != 401 || currentTokens == null
                            || currentTokens.refreshToken() == null) {
                        return CompletableFuture.completedFuture(response);
                    }
                    try {
                        refreshTokens();
                    } catch (Exception exception) {
                        return CompletableFuture.completedFuture(response);
                    }
                    return httpClient.sendAsync(requestSupplier.get(), bodyHandler);
                });
    }

    private TokenResponse refreshTokens() {
        synchronized (refreshLock) {
            TokenResponse current = currentTokens;
            if (current == null || current.refreshToken() == null) {
                throw new ApiCallException("Not authenticated");
            }
            String oldRefreshToken = current.refreshToken();
            try {
                String payload = objectMapper.writeValueAsString(new RefreshRequest(oldRefreshToken));
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(API_BASE + "/api/v1/auth/refresh"))
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(6))
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    currentTokens = null;
                    currentUser = null;
                    sessionExpired = true;
                    throw new ApiCallException("Session expired: " + extractErrorMessage(response));
                }
                TokenResponse refreshed = objectMapper.readValue(response.body(), TokenResponse.class);
                if (currentTokens != null && !oldRefreshToken.equals(currentTokens.refreshToken())) {
                    return currentTokens;
                }
                if (current == null || !oldRefreshToken.equals(current.refreshToken())) {
                    return currentTokens;
                }
                currentTokens = refreshed;
                NotificationWebSocketClient client = notificationSocket;
                if (client != null) {
                    client.updateToken(refreshed.accessToken());
                }
                return refreshed;
            } catch (ApiCallException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new ApiCallException("Could not refresh session: " + exception.getMessage());
            }
        }
    }

    private boolean hasTeacherRole() {
        return currentUser != null && currentUser.roles().stream()
                .anyMatch(role -> role.equals("TEACHER") || role.equals("ADMIN"));
    }

    private boolean isStudent() {
        return currentUser != null && currentUser.roles().contains("STUDENT");
    }

    private void logout() {
        stopNotifications();
        if (unreadBadge != null) {
            updateUnreadBadge(0);
        }
        notificationRequestSeq.incrementAndGet();
        unreadRequestSeq.incrementAndGet();
        scheduleRequestSeq.incrementAndGet();
        notificationPage = 0;
        notificationTotalPages = 0;
        if (notificationTable != null) {
            notificationTable.getItems().clear();
        }
        if (currentTokens != null && currentTokens.refreshToken() != null) {
            try {
                String payload = objectMapper.writeValueAsString(new RefreshRequest(currentTokens.refreshToken()));
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(API_BASE + "/api/v1/auth/logout"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();
                httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding());
            } catch (Exception ignored) {
            }
        }
        currentTokens = null;
        currentUser = null;
        sessionExpired = false;
        modules.clear();
        selectedActivity = null;
        selectedGroupId = null;
        groupRequestSeq.incrementAndGet();
        activityPage = 0;
        activityTotalPages = 0;
        activityRequestSeq.incrementAndGet();
        showLoginView();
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

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("UniFlow");
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String message) {
        boolean expired = sessionExpired;
        if ((currentTokens == null && !expired) || !errorShowing.compareAndSet(false, true)) {
            return;
        }
        try {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("UniFlow");
            alert.setHeaderText(expired ? "Session expired" : "Request failed");
            alert.setContentText(expired ? "Please log in again." : message);
            alert.showAndWait();
        } finally {
            sessionExpired = false;
            errorShowing.set(false);
        }
        if (expired) {
            showLoginView();
        }
    }

    private String formatInstant(Instant value) {
        return value == null ? "—" : DATE_FORMAT.format(value);
    }

    private String formatHours(BigDecimal value) {
        return value == null ? "—" : value.stripTrailingZeros().toPlainString() + " h";
    }

    private String formatNumber(BigDecimal value) {
        return value == null ? "—" : value.stripTrailingZeros().toPlainString();
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public static void main(String[] args) {
        launch(args);
    }

    private static final class ApiCallException extends RuntimeException {
        private ApiCallException(String message) {
            super(message);
        }
    }
}
