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
import com.uniflow.shared.dto.StudyPlanItem;
import com.uniflow.shared.dto.InactiveStudentResponse;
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
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CheckBox;
import javafx.scene.effect.BoxBlur;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.stage.Window;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.prefs.Preferences;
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
    private static final DateTimeFormatter SHORT_DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH).withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter LONG_DAY = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Preferences PREFS = Preferences.userNodeForPackage(UniFlowDesktopApp.class);

    private record PageInfo(String title, String subtitle, Runnable onShow, Runnable refresh) {
    }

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
    private AdminPages adminPages;
    private String fontFamily = "System";
    private final Map<String, Node> pages = new HashMap<>();
    private final Map<String, PageInfo> pageInfo = new HashMap<>();
    private final Map<String, ToggleButton> navButtons = new LinkedHashMap<>();
    private final List<String> navOrder = new ArrayList<>();
    private ToggleGroup navGroup = new ToggleGroup();
    private StackPane pageHost;
    private String currentPage;
    private Label pageTitle;
    private Label pageSubtitle;
    private TextField globalSearch;
    private Label bellBadge;
    private VBox toastHost;
    private Label focusValue;
    private Label focusText;

    private Label overdueBannerText;
    private HBox overdueBanner;
    private boolean overdueBannerDismissed;
    private GridPane dashboardBento;
    private GridPane teacherBento;
    private ClassOverviewResponse lastOverview;
    private List<SubmissionQueueItem> lastQueue;
    private VBox todayList;
    private VBox upcomingList;
    private VBox overdueList;
    private Label dashboardStatus;

    private Label unreadBadge;
    private String notificationMode = "All";
    private ListView<NotificationResponse> notificationTable;
    private Label notificationStatus;
    private int notificationPage;
    private int notificationTotalPages;

    private Spinner<Integer> hoursPerDay;
    private ComboBox<Integer> planDays;
    private ProgressBar scheduleCoverage;
    private VBox scheduleCollisions;
    private FlowPane scheduleDays;
    private boolean scheduleLoaded;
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
    private BorderPane activitiesPage;
    private VBox activityDrawer;
    private HBox activityBoard;
    private Label drawerCreated;
    private GridPane drawerProps;
    private VBox drawerProgress;
    private VBox drawerAttachments;
    private final Map<UUID, Node> activityCards = new HashMap<>();
    private UUID pendingActivityId;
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
    private Label readinessCaption;
    private ProgressBar readinessBar;
    private Label assistantAnswer;
    private UUID selectedMaterialVersionId;
    private UUID selectedQuizId;
    private UUID selectedCardId;
    private UUID selectedAttemptId;
    private List<QuizQuestionResponse> currentQuestions = new ArrayList<>();

    private ListView<GroupResponse> groupTable;
    private HBox taskBoard;
    private TaskResponse selectedTask;
    private List<TaskResponse> currentTasks = new ArrayList<>();
    private final Map<UUID, Node> taskCards = new HashMap<>();
    private ProgressBar groupProgressBar;
    private Label groupTitle;
    private StackPane groupAvatar;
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
        this.fontFamily = Ui.pickFont(List.of("Inter", "Lato", "Segoe UI", "Ubuntu", "Noto Sans",
                "Helvetica Neue", "DejaVu Sans"));
        installDialogTheme();
        stage.setTitle("UniFlow — Intelligent Academic Command Center");
        stage.setMinWidth(1100);
        stage.setMinHeight(720);
        showLoginView();
        stage.show();
    }

    private void showLoginView() {
        stopNotifications();

        StackPane hero = buildLoginHero();

        // Right: sign-in form
        Node mark = Ui.icon(Ui.Icon.ASTERISK, 30, "login-mark");
        Label title = Ui.label("Welcome back", "login-title");
        Label subtitle = Ui.label("Sign in to see your deadlines, group projects and exam prep - "
                + "everything for this semester in one place.", "login-subtitle");
        subtitle.setWrapText(true);

        String rememberedEmail = PREFS.get("login.email", "");
        TextField emailField = new TextField(rememberedEmail);
        emailField.setPromptText("you@school.edu");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Your password");
        TextField visiblePassword = new TextField();
        visiblePassword.setPromptText("Your password");
        visiblePassword.textProperty().bindBidirectional(passwordField.textProperty());
        visiblePassword.setVisible(false);
        visiblePassword.setManaged(false);
        Button reveal = Ui.iconButton(Ui.Icon.EYE, "Show password");
        reveal.getStyleClass().addAll("flat", "reveal");
        reveal.setFocusTraversable(false);
        reveal.setOnAction(e -> {
            boolean show = !visiblePassword.isVisible();
            visiblePassword.setVisible(show);
            visiblePassword.setManaged(show);
            passwordField.setVisible(!show);
            passwordField.setManaged(!show);
            reveal.setGraphic(Ui.icon(show ? Ui.Icon.EYE_OFF : Ui.Icon.EYE, 18));
            reveal.getTooltip().setText(show ? "Hide password" : "Show password");
            (show ? visiblePassword : passwordField).requestFocus();
            (show ? visiblePassword : passwordField).end();
        });
        StackPane passwordBox = new StackPane(passwordField, visiblePassword, reveal);
        StackPane.setAlignment(reveal, Pos.CENTER_RIGHT);
        StackPane.setMargin(reveal, new Insets(0, 4, 0, 0));
        passwordBox.getStyleClass().add("password-box");

        CheckBox remember = new CheckBox("Remember me");
        remember.setSelected(!rememberedEmail.isBlank());
        Hyperlink forgot = new Hyperlink("Forgot password?");
        forgot.getStyleClass().add("login-link");
        forgot.setOnAction(e -> showInfo("Forgot your password?",
                "Ask your school administrator to reset it from Administration → Users. "
                        + "You'll get a new temporary password right away."));
        HBox options = new HBox(remember, Ui.spacer(), forgot);
        options.setAlignment(Pos.CENTER_LEFT);

        Label statusLabel = Ui.label("", "status-line");
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setWrapText(true);
        setShown(statusLabel, false);
        statusLabel.textProperty().addListener((observable, oldValue, newValue) ->
                setShown(statusLabel, newValue != null && !newValue.isBlank()));

        Button loginButton = Ui.button("Sign in", null, "login-cta");
        loginButton.setDefaultButton(true);
        loginButton.setMaxWidth(Double.MAX_VALUE);


        emailField.setOnAction(e -> (visiblePassword.isVisible() ? visiblePassword : passwordField).requestFocus());


        loginButton.setOnAction(e -> {
            String email = emailField.getText().trim();
            String password = passwordField.getText();
            if (email.isBlank() || password.isBlank()) {
                setStatus(statusLabel, "Please enter your email and password", "error");
                return;
            }

            loginButton.setDisable(true);
            loginButton.setText("Signing in...");
            setStatus(statusLabel, "Authenticating...", null);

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
                            loginButton.setText("Sign in");
                            if (error != null) {
                                setStatus(statusLabel, "Login failed: " + describe(error), "error");
                                return;
                            }
                            this.currentUser = summary;
                            if (remember.isSelected()) {
                                PREFS.put("login.email", email);
                            } else {
                                PREFS.remove("login.email");
                            }
                            showMainView();
                        }));
            } catch (Exception exception) {
                loginButton.setDisable(false);
                loginButton.setText("Sign in");
                setStatus(statusLabel, "Error: " + exception.getMessage(), "error");
            }
        });

        VBox form = new VBox(8,
                Ui.label("Your email", "login-label"), emailField,
                new Region() {{ setMinHeight(8); }},
                Ui.label("Password", "login-label"), passwordBox,
                new Region() {{ setMinHeight(2); }},
                options);

        Hyperlink askAdmin = new Hyperlink("Ask your administrator");
        askAdmin.getStyleClass().add("login-link");
        askAdmin.setOnAction(e -> showInfo("Need an account?",
                "UniFlow accounts are created by your school. Ask your administrator to add you "
                        + "from Administration → Users; they'll share your email and a temporary password."));
        HBox foot = new HBox(4, Ui.label("Don't have an account?", "login-fine"), askAdmin);
        foot.setAlignment(Pos.CENTER);

        VBox formCard = new VBox(14, mark, new VBox(8, title, subtitle), new Region() {{ setMinHeight(4); }},
                form, loginButton, statusLabel, new Region() {{ setMinHeight(6); }}, foot);
        formCard.getStyleClass().add("login-form");
        formCard.setMaxWidth(380);
        formCard.setPrefWidth(380);
        formCard.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane formSide = new StackPane(formCard);
        formSide.setPadding(new Insets(24, 40, 24, 40));
        HBox.setHgrow(formSide, Priority.ALWAYS);

        HBox shell = new HBox(hero, formSide);
        shell.getStyleClass().add("login-shell");
        shell.setMaxSize(1080, 700);
        shell.setPrefSize(1080, 700);

        StackPane root = new StackPane(shell);
        root.getStyleClass().add("login-root");
        root.setPadding(new Insets(28));

        Scene scene = new Scene(root, 1180, 780);
        themeScene(scene);
        primaryStage.setScene(scene);
        Platform.runLater(() -> (rememberedEmail.isBlank() ? emailField : passwordField).requestFocus());
    }

    private void showMainView() {
        pages.clear();
        navGroup = new ToggleGroup();
        pageInfo.clear();
        navButtons.clear();
        navOrder.clear();
        pageHost = new StackPane();
        pageHost.getStyleClass().add("page-host");

        String first = currentUser.firstName() == null ? "" : currentUser.firstName();
        registerPage("Dashboard", greeting() + ", " + first,
                "Here is what needs your attention · " + LONG_DAY.format(LocalDate.now()),
                buildDashboardTab(), null, this::loadDashboard);
        registerPage("Activities", "Activities", "Courses, TDs, TPs, projects and exams",
                buildActivitiesTab(), null, () -> loadActivities(activityPage));
        registerPage("Calendar", "Calendar", "Every deadline, month by month",
                buildCalendarTab(), null, this::loadCalendar);
        registerPage("Scheduler", "Smart Scheduler", "A study plan built from your deadlines and capacity",
                buildSchedulerTab(), () -> {
                    if (!scheduleLoaded) {
                        loadSchedule();
                    }
                }, this::loadSchedule);
        registerPage("Groups", "Groups", "Project teams, task board and weighted progress",
                buildGroupsTab(), null, () -> {
                    loadGroups();
                    if (selectedGroupId != null) {
                        loadGroupDetailById(selectedGroupId);
                    }
                });
        registerPage("Exam Coach", "Exam Coach", "Materials, quizzes, spaced review and readiness",
                buildExamTab(), null, () -> {
                    if (examModuleFilter.getValue() != null) {
                        loadExamData(examModuleFilter.getValue().id());
                    }
                });
        if (hasTeacherRole()) {
            registerPage("Teacher", "Review Desk", "Class overview and submission review",
                    buildTeacherTab(), null, () -> {
                        if (teacherProjectFilter.getValue() != null) {
                            loadTeacherOverview(teacherProjectFilter.getValue().id());
                            loadReviewQueue(teacherProjectFilter.getValue().id());
                        }
                    });
            registerPage("Intelligence", "Group Intelligence", "Health, risk and verified contribution",
                    buildIntelligenceTab(), null, () -> {
                        if (intelligenceProjectFilter.getValue() != null) {
                            loadHeatmap(intelligenceProjectFilter.getValue().id());
                        }
                    });
        }
        if (isAdmin()) {
            adminPages = new AdminPages(this, currentUser.id());
            registerPage("Admin", "Administration", "School overview and quick actions",
                    adminPages.overview(), adminPages::loadOverview, adminPages::loadOverview);
            registerPage("Users", "Users", "Create accounts, disable access and reset passwords",
                    adminPages.users(), () -> adminPages.loadUsers(0), () -> adminPages.loadUsers(0));
            registerPage("Academic", "Academic structure", "Academic years, semesters and modules",
                    adminPages.academic(), adminPages::loadYears, adminPages::loadYears);
            registerPage("Enrollments", "Enrollments", "Who is enrolled in which module",
                    adminPages.enrollments(), adminPages::loadEnrollmentModules, adminPages::loadEnrollments);
            registerPage("Audit", "Audit log", "Every sensitive action, who did it and when",
                    adminPages.audit(), () -> adminPages.loadAudit(0), () -> adminPages.loadAudit(0));
        }
        registerPage("Notifications", "Notifications", "Updates from your courses and groups",
                buildNotificationsTab(), () -> loadNotifications(0), () -> loadNotifications(notificationPage));
        registerPage("Account", "Account", "Profile, session and keyboard shortcuts",
                buildAccountTab(), null, null);

        VBox workspace = new VBox(buildTopbar(), pageHost);
        workspace.getStyleClass().add("workspace");
        VBox.setVgrow(pageHost, Priority.ALWAYS);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(28);
        clip.setArcHeight(28);
        clip.widthProperty().bind(workspace.widthProperty());
        clip.heightProperty().bind(workspace.heightProperty());
        workspace.setClip(clip);

        BorderPane shell = new BorderPane();
        shell.setLeft(buildSidebar());
        shell.setCenter(workspace);
        BorderPane.setMargin(workspace, new Insets(10, 10, 10, 0));

        toastHost = new VBox(8);
        toastHost.setAlignment(Pos.BOTTOM_RIGHT);
        toastHost.setPickOnBounds(false);
        toastHost.setMouseTransparent(true);
        toastHost.setPadding(new Insets(24));

        StackPane root = new StackPane(shell, toastHost);
        root.getStyleClass().add("main-root");

        Scene scene = new Scene(root, 1360, 820);
        themeScene(scene);
        installShortcuts(scene);
        primaryStage.setScene(scene);

        navigate(isAdmin() ? "Admin" : hasTeacherRole() ? "Teacher" : "Dashboard");

        loadModules();
        loadDashboard();
        loadActivities(0);
        loadProjects();
        loadCalendar();
        loadUnreadCount();
        startNotifications();
    }

    private VBox buildDashboardTab() {
        overdueBannerText = Ui.label("", "banner-strong");
        Hyperlink reviewLink = new Hyperlink("Open activities");
        reviewLink.getStyleClass().add("link");
        reviewLink.setOnAction(e -> navigate("Activities"));
        Button closeBanner = Ui.iconButton(Ui.Icon.CLOSE, "Dismiss");
        closeBanner.getStyleClass().add("flat");
        overdueBanner = new HBox(10, Ui.icon(Ui.Icon.ALERT, 18), overdueBannerText,
                Ui.label("Catch up before new deadlines pile on."), reviewLink, Ui.spacer(), closeBanner);
        overdueBanner.setAlignment(Pos.CENTER_LEFT);
        overdueBanner.getStyleClass().addAll("banner", "warn");
        closeBanner.setOnAction(e -> {
            overdueBannerDismissed = true;
            setShown(overdueBanner, false);
        });
        setShown(overdueBanner, false);

        dashboardBento = bentoGrid(2);
        renderDashboardBento(null);

        todayList = new VBox(8);
        upcomingList = new VBox(8);
        overdueList = new VBox(8);
        dashboardStatus = Ui.label("Loading...", "muted");
        VBox todayCard = listTile("Today's plan", todayList, dashboardStatus);
        VBox upcomingCard = listTile("Upcoming deadlines", upcomingList);
        VBox overdueCard = listTile("Overdue", overdueList);
        HBox.setHgrow(upcomingCard, Priority.ALWAYS);
        HBox.setHgrow(overdueCard, Priority.ALWAYS);
        upcomingCard.setPrefWidth(400);
        overdueCard.setPrefWidth(400);
        HBox lists = new HBox(18, upcomingCard, overdueCard);

        VBox content = new VBox(18, overdueBanner, dashboardBento, todayCard, lists);
        content.getStyleClass().add("page-body");

        ScrollPane scroll = scrollPage(content);
        VBox root = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getStyleClass().addAll("page", "bento-page");
        return root;
    }

    private BorderPane buildActivitiesTab() {
        moduleFilter = new ComboBox<>();
        moduleFilter.setPromptText("All modules");
        moduleFilter.setPrefWidth(200);
        moduleFilter.setCellFactory(list -> moduleCell());
        moduleFilter.setButtonCell(moduleCell());
        moduleFilter.setOnAction(e -> loadActivities(0));

        typeFilter = new ComboBox<>(FXCollections.observableArrayList(
                "All types", "COURSE", "TD", "TP", "PROJECT", "EXAM"));
        typeFilter.setValue("All types");
        typeFilter.setOnAction(e -> loadActivities(0));

        statusFilter = new ComboBox<>(FXCollections.observableArrayList(isStudent()
                ? List.of("All statuses", "PUBLISHED")
                : List.of("All statuses", "DRAFT", "PUBLISHED", "CLOSED", "ARCHIVED")));
        statusFilter.setValue("All statuses");
        statusFilter.setOnAction(e -> loadActivities(0));

        searchField = new TextField();
        searchField.setPromptText("Search title or description");
        searchField.setOnAction(e -> loadActivities(0));
        HBox searchBox = new HBox(4, Ui.icon(Ui.Icon.SEARCH, 16), searchField);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("search-box");
        searchBox.setPrefWidth(250);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        fromPicker = new DatePicker();
        fromPicker.setPromptText("From");
        fromPicker.setPrefWidth(130);
        fromPicker.setOnAction(e -> loadActivities(0));
        toPicker = new DatePicker();
        toPicker.setPromptText("To");
        toPicker.setPrefWidth(130);
        toPicker.setOnAction(e -> loadActivities(0));

        Button reset = Ui.button("Reset", null, "ghost");
        reset.setOnAction(e -> {
            searchField.clear();
            typeFilter.setValue("All types");
            statusFilter.setValue("All statuses");
            fromPicker.setValue(null);
            toPicker.setValue(null);
            if (!moduleFilter.getItems().isEmpty()) {
                moduleFilter.getSelectionModel().selectFirst();
            }
            loadActivities(0);
        });

        FlowPane filters = new FlowPane(8, 8, searchBox, moduleFilter, typeFilter, statusFilter,
                fromPicker, toPicker, reset);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.getStyleClass().add("filter-bar");

        // View switcher (List / Board), remembered between sessions
        ToggleGroup viewGroup = new ToggleGroup();
        ToggleButton boardToggle = segment("Board", Ui.Icon.BOARD, viewGroup);
        ToggleButton listToggle = segment("List", Ui.Icon.LIST, viewGroup);
        HBox switcher = new HBox(2, boardToggle, listToggle);
        switcher.getStyleClass().add("segmented");
        switcher.setMaxWidth(Region.USE_PREF_SIZE);

        activityStatus = Ui.label("Loading activities...", "muted");
        HBox toolbar = new HBox(12, switcher, Ui.spacer(), activityStatus);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        activityTable = activityTable();
        activityTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> updateActivityDetail(newValue));

        activityBoard = new HBox(14);
        activityBoard.setPadding(new Insets(0, 0, 6, 0));
        ScrollPane boardScroll = new ScrollPane(activityBoard);
        boardScroll.setFitToHeight(true);
        boardScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        boardScroll.getStyleClass().add("scroll-pane");

        StackPane viewHost = new StackPane(activityTable);
        VBox.setVgrow(viewHost, Priority.ALWAYS);
        Runnable applyView = () -> {
            boolean board = boardToggle.isSelected();
            viewHost.getChildren().setAll(board ? boardScroll : activityTable);
            PREFS.put("activities.view", board ? "board" : "list");
        };
        viewGroup.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == null) {
                oldToggle.setSelected(true);
                return;
            }
            applyView.run();
        });
        ("list".equals(PREFS.get("activities.view", "board")) ? listToggle : boardToggle).setSelected(true);
        applyView.run();

        previousPageButton = Ui.iconButton(Ui.Icon.LEFT, "Previous page");
        previousPageButton.setOnAction(e -> loadActivities(Math.max(0, activityPage - 1)));
        nextPageButton = Ui.iconButton(Ui.Icon.RIGHT, "Next page");
        nextPageButton.setOnAction(e -> loadActivities(activityPage + 1));
        pageLabel = Ui.label("Page 1", "muted");
        HBox pager = new HBox(10, Ui.label("Tip: press Esc to close the details panel", "muted"), Ui.spacer(),
                previousPageButton, pageLabel, nextPageButton);
        pager.setAlignment(Pos.CENTER_LEFT);

        VBox main = new VBox(14, toolbar, filters, viewHost, pager);
        main.getStyleClass().add("page-body");

        activityDrawer = buildActivityDrawer();
        activitiesPage = new BorderPane(main);
        activitiesPage.getStyleClass().add("page");
        updateActivityDetail(null);
        return activitiesPage;
    }

    private HBox buildGroupsTab() {
        projectFilter = new ComboBox<>();
        projectFilter.setPromptText("Select a project");
        projectFilter.setMaxWidth(Double.MAX_VALUE);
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

        groupTable = new ListView<>();
        groupTable.setPlaceholder(Ui.emptyState(Ui.Icon.USERS, "No groups yet",
                isStudent() ? "Create a group or join one with a code." : "Groups appear once students form them."));
        groupTable.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(GroupResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label name = Ui.label(item.name(), "row-title");
                Label meta = Ui.label(item.memberCount() + (item.memberCount() == 1 ? " member" : " members"),
                        "row-meta");
                HBox row = new HBox(10, Ui.avatar(item.name(), 34), new VBox(2, name, meta), Ui.spacer(),
                        Ui.pill(item.status()));
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("row");
                setGraphic(row);
            }
        });
        groupTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadGroupDetail(newValue);
                    }
                });
        VBox.setVgrow(groupTable, Priority.ALWAYS);

        Button create = Ui.button("New group", Ui.Icon.PLUS, "primary");
        create.setOnAction(e -> createGroup());
        Button join = Ui.button("Join", Ui.Icon.LINK, "secondary");
        join.setOnAction(e -> joinGroup());
        Button activate = Ui.button("Activate", Ui.Icon.CHECK, "secondary");
        activate.setOnAction(e -> activateGroup());
        join.setVisible(isStudent());
        join.setManaged(isStudent());
        activate.setVisible(!isStudent());
        activate.setManaged(!isStudent());
        FlowPane actions = new FlowPane(8, 8, create, join, activate);

        groupStatus = Ui.label("Select a project", "muted");
        VBox left = new VBox(12, Ui.label("Project", "form-label"), projectFilter, actions,
                Ui.label("Groups", "form-label"), groupTable, groupStatus);
        left.getStyleClass().add("surface");
        left.setPrefWidth(300);
        left.setMinWidth(280);

        // Right: selected group header + task board
        groupTitle = Ui.label("Select a group", "card-title");
        groupProgressLabel = Ui.label("—", "stat-value");
        groupMembersLabel = Ui.label("—", "stat-value");
        groupProgressBar = new ProgressBar(0);
        groupProgressBar.getStyleClass().addAll("slim-progress", "big-progress");
        groupProgressBar.setMaxWidth(Double.MAX_VALUE);
        groupAvatar = new StackPane();

        VBox progressBox = new VBox(6, Ui.label("Weighted progress", "stat-label"), groupProgressLabel,
                groupProgressBar);
        HBox.setHgrow(progressBox, Priority.ALWAYS);
        VBox membersBox = new VBox(6, Ui.label("Members", "stat-label"), groupMembersLabel);
        membersBox.setMinWidth(110);
        HBox headerStats = new HBox(24, progressBox, membersBox);
        HBox headerTop = new HBox(12, groupAvatar, new VBox(2, groupTitle,
                Ui.label("Click a card to select it · double-click to update progress · right-click for more", "muted")));
        headerTop.setAlignment(Pos.CENTER_LEFT);
        VBox header = new VBox(16, headerTop, headerStats);
        header.getStyleClass().add("surface");

        Button addTask = Ui.button("Add task", Ui.Icon.PLUS, "primary");
        addTask.setOnAction(e -> addTask());
        Button updateTask = Ui.button("Update selected", Ui.Icon.TIMER, "secondary");
        updateTask.setOnAction(e -> updateSelectedTask());
        Button editTask = Ui.button("Edit", Ui.Icon.TAG, "secondary");
        editTask.setOnAction(e -> editSelectedTask());
        Button submitTask = Ui.button("Submit file", Ui.Icon.UPLOAD, "secondary");
        submitTask.setOnAction(e -> submitSelectedTask());
        setShown(submitTask, isStudent());
        Button deleteTask = Ui.button("Delete", Ui.Icon.CLOSE, "danger");
        deleteTask.setOnAction(e -> deleteSelectedTask());
        HBox boardHeader = new HBox(8, Ui.label("Task board", "card-title"), Ui.spacer(), updateTask, editTask,
                submitTask, deleteTask, addTask);
        boardHeader.setAlignment(Pos.CENTER_LEFT);

        taskBoard = new HBox(12);
        ScrollPane boardScroll = new ScrollPane(taskBoard);
        boardScroll.setFitToHeight(true);
        boardScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        boardScroll.getStyleClass().add("scroll-pane");
        VBox.setVgrow(boardScroll, Priority.ALWAYS);
        renderTaskBoard(List.of());

        VBox right = new VBox(14, header, boardHeader, boardScroll);
        HBox.setHgrow(right, Priority.ALWAYS);

        HBox root = new HBox(16, left, right);
        root.getStyleClass().addAll("page", "page-body");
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
                    UUID previous = selectedGroupId;
                    groupTable.setItems(FXCollections.observableArrayList(groups));
                    groupStatus.setText(groups.size() + (groups.size() == 1 ? " group" : " groups"));
                    if (groups.isEmpty()) {
                        selectedGroupId = null;
                        groupTitle.setText("No group selected");
                        groupAvatar.getChildren().clear();
                        renderTaskBoard(List.of());
                    } else {
                        GroupResponse keep = groups.stream()
                                .filter(group -> group.id().equals(previous))
                                .findFirst().orElse(groups.get(0));
                        groupTable.getSelectionModel().select(keep);
                    }
                },
                error -> groupStatus.setText("Could not load groups"));
    }

    private void loadGroupDetail(GroupResponse group) {
        selectedGroupId = group.id();
        groupTitle.setText(group.name());
        groupAvatar.getChildren().setAll(Ui.avatar(group.name(), 44));
        loadGroupDetailById(group.id());
    }

    private void loadGroupDetailById(UUID groupId) {
        long requestId = groupRequestSeq.incrementAndGet();
        sendAsync(() -> authRequest("/api/v1/groups/" + groupId + "/progress").GET().build(),
                new TypeReference<GroupProgressResponse>() {
                },
                progress -> {
                    if (requestId == groupRequestSeq.get()) {
                        double fraction = fraction(progress.studentProgress());
                        groupProgressLabel.setText(Math.round(fraction * 100) + "%");
                        groupProgressBar.setProgress(fraction);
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
                        renderTaskBoard(tasks);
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
        boolean active = "ACTIVE".equals(group.status());
        BigDecimal currentTotal = currentTasks.stream()
                .map(TaskResponse::weight)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal suggested = BigDecimal.valueOf(100).subtract(currentTotal).max(BigDecimal.ZERO);

        TextField title = new TextField();
        title.setPromptText("e.g. Backend API");
        TextArea description = new TextArea();
        description.setPromptText("What needs to be done? (optional)");
        description.setPrefRowCount(3);
        description.setWrapText(true);
        TextField weight = new TextField(suggested.stripTrailingZeros().toPlainString());
        Label weightHint = Ui.label("", "muted");
        weightHint.setWrapText(true);
        DatePicker due = new DatePicker();
        due.setPromptText("Optional");

        GridPane form = new GridPane();
        ColumnConstraints labelColumn = new ColumnConstraints(90);
        ColumnConstraints fieldColumn = new ColumnConstraints();
        fieldColumn.setHgrow(Priority.ALWAYS);
        form.getColumnConstraints().addAll(labelColumn, fieldColumn);
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, Ui.label("Title", "form-label"), title);
        form.addRow(1, Ui.label("Description", "form-label"), description);
        form.addRow(2, Ui.label("Weight", "form-label"), new VBox(4, weight, weightHint));
        form.addRow(3, Ui.label("Due date", "form-label"), due);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("New task");
        dialog.setHeaderText("Add a task to " + group.name());
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(500);
        ButtonType create = new ButtonType("Add task", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, create);
        Node createButton = dialog.getDialogPane().lookupButton(create);

        Runnable validate = () -> {
            BigDecimal value = parseDecimal(weight.getText());
            String problem = null;
            if (active && suggested.signum() <= 0) {
                problem = "This group is active and its task weights already total 100. "
                        + "The server only accepts new tasks while a group is still forming.";
            } else if (value == null || value.signum() <= 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
                problem = "Enter a weight greater than 0 and at most 100.";
            } else if (active && currentTotal.add(value).compareTo(BigDecimal.valueOf(100)) != 0) {
                problem = "This group is active, so weights must total exactly 100 (currently "
                        + currentTotal.stripTrailingZeros().toPlainString() + "). Use "
                        + suggested.stripTrailingZeros().toPlainString() + ".";
            } else if (currentTotal.add(value).compareTo(BigDecimal.valueOf(100)) > 0) {
                problem = "Weights would total " + currentTotal.add(value).stripTrailingZeros().toPlainString()
                        + "; the group needs exactly 100 before it can be activated.";
            }
            weightHint.setText(problem != null ? problem
                    : "Total after adding: " + currentTotal.add(value).stripTrailingZeros().toPlainString() + " / 100");
            weightHint.setStyle(problem != null ? "-fx-text-fill: #e11d48;" : "");
            createButton.setDisable(problem != null || title.getText().isBlank());
        };
        weight.textProperty().addListener((observable, oldValue, newValue) -> validate.run());
        title.textProperty().addListener((observable, oldValue, newValue) -> validate.run());
        validate.run();
        Platform.runLater(title::requestFocus);
        if (dialog.showAndWait().filter(create::equals).isEmpty()) {
            return;
        }

        Instant dueAt = due.getValue() == null ? null
                : due.getValue().atTime(23, 59).toInstant(ZoneOffset.UTC);
        String text = description.getText() == null || description.getText().isBlank()
                ? null : description.getText().trim();
        TaskRequest request = taskRequest(title.getText().trim(), parseDecimal(weight.getText()), "PENDING", 0, text, dueAt);
        sendAsync(() -> authRequest("/api/v1/groups/" + group.id() + "/tasks")
                        .POST(jsonBody(request)).build(),
                new TypeReference<TaskResponse>() {
                },
                task -> {
                    loadGroupDetailById(group.id());
                    groupStatus.setText("Task added");
                    toast("Task “" + task.title() + "” added", false);
                },
                this::showError);
    }

    private void updateSelectedTask() {
        TaskResponse task = selectedTask;
        if (task == null) {
            showError("Select a task on the board first.");
            return;
        }
        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList(
                "PENDING", "IN_PROGRESS", "COMPLETED", "SUBMITTED", "APPROVED"));
        status.setValue(task.status());
        status.setMaxWidth(Double.MAX_VALUE);
        status.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : Ui.humanize(item));
            }
        });
        status.setButtonCell(status.getCellFactory().call(null));
        Slider progress = new Slider(0, 100, task.progressPercent());
        progress.setMajorTickUnit(25);
        progress.setBlockIncrement(5);
        progress.setSnapToTicks(false);
        Label value = Ui.label(task.progressPercent() + "%", "strong");
        progress.valueProperty().addListener((observable, oldValue, newValue) ->
                value.setText(Math.round(newValue.doubleValue()) + "%"));
        status.valueProperty().addListener((observable, oldValue, newValue) -> {
            if ("COMPLETED".equals(newValue) || "APPROVED".equals(newValue)) {
                progress.setValue(100);
            }
        });
        HBox progressRow = new HBox(10, progress, value);
        progressRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(progress, Priority.ALWAYS);

        GridPane form = new GridPane();
        ColumnConstraints labelColumn = new ColumnConstraints(90);
        ColumnConstraints fieldColumn = new ColumnConstraints();
        fieldColumn.setHgrow(Priority.ALWAYS);
        form.getColumnConstraints().addAll(labelColumn, fieldColumn);
        form.setHgap(12);
        form.setVgap(12);
        form.addRow(0, Ui.label("Status", "form-label"), status);
        form.addRow(1, Ui.label("Progress", "form-label"), progressRow);
        GridPane.setHgrow(status, Priority.ALWAYS);
        GridPane.setHgrow(progressRow, Priority.ALWAYS);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Update task");
        dialog.setHeaderText(task.title());
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(420);
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, save);
        if (dialog.showAndWait().filter(save::equals).isEmpty()) {
            return;
        }

        TaskProgressRequest request = new TaskProgressRequest(
                status.getValue(), (int) Math.round(progress.getValue()), task.version());
        sendAsync(() -> authRequest("/api/v1/tasks/" + task.id() + "/progress")
                        .method("PATCH", jsonBody(request)).build(),
                new TypeReference<TaskResponse>() {
                },
                updated -> {
                    selectedTask = updated;
                    if (selectedGroupId != null) {
                        loadGroupDetailById(selectedGroupId);
                    }
                    toast("Task updated", false);
                },
                this::showError);
    }

    private TaskRequest taskRequest(String title, BigDecimal weight, String status, int progress,
                                    String description, Instant dueAt) {
        return new TaskRequest(title, description, null, status, progress, weight,
                BigDecimal.ONE, dueAt, false, null, null);
    }

    private VBox buildTeacherTab() {
        teacherProjectFilter = projectCombo();
        teacherProjectFilter.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        submissionDetailBox.getChildren().setAll(
                                Ui.label("Select a submission in the review queue.", "muted"));
                        updateReviewButtons(null);
                        lastOverview = null;
                        lastQueue = null;
                        renderTeacherBento();
                        loadTeacherOverview(newValue.id());
                        loadReviewQueue(newValue.id());
                    }
                });

        teacherGroupTable = new TableView<>();
        teacherGroupTable.setPlaceholder(Ui.emptyState(Ui.Icon.USERS, "No groups yet",
                "Groups appear here once students form them."));
        teacherGroupTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        teacherGroupTable.getColumns().add(column("Group", GroupOverviewResponse::name));
        teacherGroupTable.getColumns().add(progressColumn("Progress",
                group -> fraction(group.studentProgress())));
        teacherGroupTable.getColumns().add(column("Overdue", group -> String.valueOf(group.overdueTasks())));
        teacherGroupTable.getColumns().add(pillColumn("Risk", group -> group.atRisk() ? "AT_RISK" : "OK"));
        teacherGroupTable.setPrefHeight(260);

        reviewQueueTable = new TableView<>();
        reviewQueueTable.setPlaceholder(Ui.emptyState(Ui.Icon.CHECK_CIRCLE, "Review queue is empty",
                "New submissions will show up here."));
        reviewQueueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        reviewQueueTable.getColumns().add(column("Group", SubmissionQueueItem::groupName));
        reviewQueueTable.getColumns().add(column("Task", SubmissionQueueItem::taskTitle));
        reviewQueueTable.getColumns().add(pillColumn("Status", SubmissionQueueItem::status));
        reviewQueueTable.getColumns().add(column("Version", item -> "v" + item.versionNo()));
        reviewQueueTable.getColumns().add(column("Submitted", item -> item.submittedAt() == null ? "—"
                : Ui.relative(item.submittedAt())));
        reviewQueueTable.setPrefHeight(260);
        reviewQueueTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadSubmissionDetail(newValue.submissionId());
                    }
                });

        approveButton = Ui.button("Approve", Ui.Icon.CHECK, "primary");
        approveButton.setOnAction(e -> reviewSelected("APPROVE"));
        requestChangesButton = Ui.button("Request changes", Ui.Icon.MESSAGE, "danger");
        requestChangesButton.setOnAction(e -> reviewSelected("REQUEST_CHANGES"));
        underReviewButton = Ui.button("Mark under review", Ui.Icon.CLOCK, "secondary");
        underReviewButton.setOnAction(e -> reviewSelected("UNDER_REVIEW"));
        HBox actions = new HBox(8, underReviewButton, requestChangesButton, approveButton);

        submissionDetailBox = new VBox(8);
        teacherSummary = Ui.label("Select a project", "muted");

        HBox toolbar = new HBox(12, Ui.label("Project", "form-label"), teacherProjectFilter, Ui.spacer(), teacherSummary);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        teacherBento = bentoGrid(2);
        renderTeacherBento();

        VBox overviewCard = listTile("Class overview", new VBox(teacherGroupTable));
        VBox queueCard = listTile("Review queue", new VBox(reviewQueueTable));
        HBox.setHgrow(overviewCard, Priority.ALWAYS);
        HBox.setHgrow(queueCard, Priority.ALWAYS);
        overviewCard.setPrefWidth(420);
        queueCard.setPrefWidth(520);
        HBox tables = new HBox(18, overviewCard, queueCard);

        VBox submissionCard = listTile("Selected submission", submissionDetailBox, actions);
        submissionDetailBox.getChildren().add(Ui.label("Select a submission in the review queue.", "muted"));

        VBox content = new VBox(18, toolbar, teacherBento, tables, submissionCard);
        content.getStyleClass().add("page-body");
        ScrollPane scroll = scrollPage(content);
        VBox root = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getStyleClass().addAll("page", "bento-page");
        return root;
    }

    private VBox buildIntelligenceTab() {
        intelligenceProjectFilter = projectCombo();
        intelligenceProjectFilter.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadHeatmap(newValue.id());
                    }
                });

        heatmapTable = new TableView<>();
        heatmapTable.setPlaceholder(Ui.emptyState(Ui.Icon.PULSE, "No groups yet", "Select a project with groups."));
        heatmapTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        TableColumn<HeatmapRowResponse, String> groupName = column("Group", HeatmapRowResponse::groupName);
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
        TableColumn<HeatmapRowResponse, String> risk = pillColumn("Risk", HeatmapRowResponse::riskStatus);
        heatmapTable.getColumns().addAll(List.of(groupName, health, risk));
        heatmapTable.setPrefHeight(240);
        heatmapTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadGroupIntelligence(newValue.groupId());
                    }
                });

        contributionTable = new TableView<>();
        contributionTable.setPlaceholder(Ui.emptyState(Ui.Icon.USERS, "Select a group",
                "Pick a row in the heatmap to see member contribution."));
        contributionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        contributionTable.getColumns().add(column("Member", MemberContributionResponse::label));
        contributionTable.getColumns().add(progressColumn("Contribution",
                member -> fraction(member.contribution())));
        contributionTable.getColumns().add(column("Effort", member -> formatNumber(member.acceptedEffortShare())));
        contributionTable.getColumns().add(column("Deliverables", member -> formatNumber(member.deliverablesShare())));
        contributionTable.getColumns().add(column("Peer", member -> formatNumber(member.peerReviewShare())));
        contributionTable.getColumns().add(column("Teacher", member -> formatNumber(member.teacherEvaluationShare())));
        contributionTable.setPrefHeight(230);

        intelligenceDetailBox = new VBox(10);
        intelligenceDetailBox.getChildren().add(Ui.label("Select a group in the heatmap.", "muted"));
        intelligenceSummary = Ui.label("Select a project", "muted");

        HBox toolbar = new HBox(12, Ui.label("Project", "form-label"), intelligenceProjectFilter, Ui.spacer(),
                intelligenceSummary);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox heatmapCard = Ui.card("Class heatmap");
        heatmapCard.getChildren().add(heatmapTable);
        VBox contributionCard = Ui.card("Verified contribution");
        contributionCard.getChildren().add(contributionTable);
        VBox explanationCard = Ui.card("Health and risk");
        explanationCard.getChildren().add(intelligenceDetailBox);
        HBox.setHgrow(contributionCard, Priority.ALWAYS);
        contributionCard.setPrefWidth(560);
        explanationCard.setPrefWidth(360);
        explanationCard.setMinWidth(300);
        HBox lower = new HBox(14, contributionCard, explanationCard);

        VBox content = new VBox(16, toolbar, heatmapCard, lower);
        content.getStyleClass().add("page-body");
        VBox root = new VBox(scrollPage(content));
        VBox.setVgrow(root.getChildren().get(0), Priority.ALWAYS);
        root.getStyleClass().add("page");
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
                    intelligenceDetailBox.getChildren().setAll(Ui.label("Select a group in the heatmap.", "muted"));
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
                return new ReadOnlyStringWrapper(heatCell.status() + "|" + Math.round(fraction(heatCell.progress()) * 100));
            });
            column.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(null);
                    if (empty || item == null || !item.contains("|")) {
                        setGraphic(empty ? null : Ui.label("—", "muted"));
                        return;
                    }
                    String[] parts = item.split("\\|", 2);
                    HBox box = new HBox(6, Ui.pill(parts[0]), Ui.label(parts[1] + "%", "progress-value"));
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                }
            });
            heatmapTable.getColumns().add(column);
        }
    }

    private void loadGroupIntelligence(UUID groupId) {
        long requestId = intelligenceRequestSeq.incrementAndGet();
        intelligenceDetailBox.getChildren().setAll(Ui.label("Loading...", "muted"));
        sendAsync(() -> authRequest("/api/v1/groups/" + groupId + "/intelligence").GET().build(),
                new TypeReference<GroupIntelligenceResponse>() {
                },
                intelligence -> {
                    if (requestId != intelligenceRequestSeq.get()) {
                        return;
                    }
                    intelligenceDetailBox.getChildren().clear();
                    contributionTable.setItems(FXCollections.observableArrayList(
                            intelligence.contribution().members()));

                    HBox riskHeader = new HBox(8, Ui.label("Risk", "strong"), Ui.pill(intelligence.risk().status()),
                            Ui.spacer(), Ui.label(intelligence.risk().daysLate() + " days late", "muted"));
                    riskHeader.setAlignment(Pos.CENTER_LEFT);
                    Label riskDetail = Ui.label(intelligence.risk().explanation(), "text-2");
                    riskDetail.setWrapText(true);
                    VBox riskBox = new VBox(6, riskHeader, riskDetail);
                    riskBox.getStyleClass().add("description-box");

                    HBox healthHeader = new HBox(8, Ui.label("Health", "strong"),
                            Ui.pill(intelligence.health().severity()));
                    healthHeader.setAlignment(Pos.CENTER_LEFT);
                    Label healthDetail = Ui.label(intelligence.health().explanation(), "text-2");
                    healthDetail.setWrapText(true);
                    VBox healthBox = new VBox(6, healthHeader, healthDetail);
                    healthBox.getStyleClass().add("description-box");
                    for (var flag : intelligence.health().flags()) {
                        Label line = Ui.label(flag.detail(), "text-2");
                        line.setWrapText(true);
                        HBox flagRow = new HBox(8, Ui.pill(flag.code(), "amber"), line);
                        flagRow.setAlignment(Pos.TOP_LEFT);
                        healthBox.getChildren().add(flagRow);
                    }
                    intelligenceDetailBox.getChildren().addAll(riskBox, healthBox);
                    intelligenceSummary.setText("Weights · effort "
                            + formatNumber(intelligence.contribution().weights().acceptedEffort())
                            + " · deliverables " + formatNumber(intelligence.contribution().weights().deliverables())
                            + " · peer " + formatNumber(intelligence.contribution().weights().peerReview())
                            + " · teacher " + formatNumber(intelligence.contribution().weights().teacherEvaluation()));
                },
                error -> {
                    if (requestId == intelligenceRequestSeq.get()) {
                        intelligenceDetailBox.getChildren().setAll(Ui.label("Could not load: " + error, "muted"));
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
                    lastOverview = overview;
                    renderTeacherBento();
                    teacherSummary.setText("Updated " + TIME_FORMAT.format(java.time.LocalTime.now()));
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
                    SubmissionQueueItem previous = reviewQueueTable.getSelectionModel().getSelectedItem();
                    reviewQueueTable.setItems(FXCollections.observableArrayList(queue));
                    lastQueue = queue;
                    renderTeacherBento();
                    SubmissionQueueItem keep = previous == null ? null : queue.stream()
                            .filter(item -> item.submissionId().equals(previous.submissionId()))
                            .findFirst().orElse(null);
                    if (keep != null) {
                        reviewQueueTable.getSelectionModel().select(keep);
                    } else {
                        updateReviewButtons(null);
                    }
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
        SubmissionQueueItem selected = reviewQueueTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            HBox summary = new HBox(10, Ui.avatar(selected.groupName(), 34),
                    new VBox(2, Ui.label(selected.taskTitle(), "row-title"),
                            Ui.label(selected.groupName() + " · version " + selected.versionNo(), "row-meta")),
                    Ui.spacer(), Ui.pill(selected.status()));
            summary.setAlignment(Pos.CENTER_LEFT);
            submissionDetailBox.getChildren().add(summary);
        }
        FlowPane files = new FlowPane(8, 8);
        VBox feedback = new VBox(8);
        submissionDetailBox.getChildren().addAll(files, feedback);
        sendAsync(() -> authRequest("/api/v1/submissions/" + submissionId + "/versions").GET().build(),
                new TypeReference<List<SubmissionVersionResponse>>() {
                },
                versions -> {
                    if (requestId != submissionRequestSeq.get()) {
                        return;
                    }
                    for (SubmissionVersionResponse version : versions) {
                        Button download = Ui.button("v" + version.versionNo() + " · " + version.fileName()
                                + " · " + humanSize(version.sizeBytes()), Ui.Icon.DOWNLOAD, "secondary");
                        download.setOnAction(e -> downloadVersion(
                                submissionId, version.versionNo(), version.fileName()));
                        files.getChildren().add(download);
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
                                Label label = Ui.label(evaluation.feedback(), "text-2");
                                label.setWrapText(true);
                                VBox box = new VBox(4, Ui.label("Feedback", "strong"), label);
                                box.getStyleClass().add("description-box");
                                feedback.getChildren().add(box);
                            });
                },
                this::showError);
        updateReviewButtons(selected);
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
        examModuleFilter.setPrefWidth(280);
        examModuleFilter.setCellFactory(list -> moduleCell());
        examModuleFilter.setButtonCell(moduleCell());
        examModuleFilter.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadExamData(newValue.id());
                    }
                });

        materialTable = new TableView<>();
        materialTable.setPlaceholder(Ui.emptyState(Ui.Icon.FILE, "No materials yet",
                hasTeacherRole() ? "Upload a PDF to get started." : "Your teacher has not shared materials yet."));
        materialTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        materialTable.getColumns().add(column("Material", MaterialResponse::title));
        materialTable.getColumns().add(pillColumn("Type", MaterialResponse::type));
        materialTable.getColumns().add(column("Visibility", material -> Ui.humanize(material.visibility())));
        materialTable.getColumns().add(column("Version", material -> "v" + material.currentVersionNo()));
        materialTable.setPrefHeight(200);
        materialTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        loadMaterialVersions(newValue.id());
                    }
                });

        quizTable = new TableView<>();
        quizTable.setPlaceholder(Ui.emptyState(Ui.Icon.CHECK_CIRCLE, "No quizzes yet",
                "Quizzes are generated from course materials."));
        quizTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        quizTable.getColumns().add(column("Quiz", QuizResponse::title));
        quizTable.getColumns().add(pillColumn("Difficulty", QuizResponse::difficulty));
        quizTable.getColumns().add(column("Questions", quiz -> String.valueOf(quiz.questionCount())));
        quizTable.setPrefHeight(200);
        quizTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        selectedQuizId = newValue.id();
                    }
                });

        reviewCardTable = new TableView<>();
        reviewCardTable.setPlaceholder(Ui.emptyState(Ui.Icon.BOOK, "No cards due", "Spaced-review cards appear after quizzes."));
        reviewCardTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        reviewCardTable.getColumns().add(column("Concept", ReviewCardResponse::concept));
        reviewCardTable.getColumns().add(column("Reps", card -> String.valueOf(card.repetitions())));
        reviewCardTable.getColumns().add(column("Due", card -> card.dueAt() == null ? "—" : Ui.relative(card.dueAt())));
        reviewCardTable.setPrefHeight(200);
        reviewCardTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        selectedCardId = newValue.id();
                    }
                });

        weakTopicTable = new TableView<>();
        weakTopicTable.setPlaceholder(Ui.emptyState(Ui.Icon.TREND, "No weak topics", "Keep practising to see insights."));
        weakTopicTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        weakTopicTable.getColumns().add(column("Topic", WeakTopicResponse::concept));
        weakTopicTable.getColumns().add(progressColumn("Mastery", topic -> fraction(topic.mastery())));
        weakTopicTable.getColumns().add(column("Attempts", topic -> String.valueOf(topic.attempts())));
        weakTopicTable.setPrefHeight(200);

        Button uploadButton = Ui.button("Upload PDF", Ui.Icon.UPLOAD, "primary");
        uploadButton.setOnAction(e -> uploadMaterial());
        setShown(uploadButton, hasTeacherRole());
        Button generateButton = Ui.button("Generate quiz", Ui.Icon.SPARK, "secondary");
        generateButton.setOnAction(e -> generateQuiz());
        setShown(generateButton, hasTeacherRole());
        Button examStartButton = Ui.button("Start quiz", Ui.Icon.PLAY, "primary");
        examStartButton.setOnAction(e -> startQuiz());
        setShown(examStartButton, isStudent());
        Button reviewButton = Ui.button("Review card", Ui.Icon.BOOK, "secondary");
        reviewButton.setOnAction(e -> reviewSelectedCard());
        setShown(reviewButton, isStudent());
        Button askButton = Ui.button("Ask a question", Ui.Icon.MESSAGE, "secondary");
        askButton.setOnAction(e -> askMaterial());
        setShown(askButton, isStudent());

        examSummary = Ui.label("Select a module", "muted");
        HBox toolbar = new HBox(10, Ui.label("Module", "form-label"), examModuleFilter, examSummary, Ui.spacer(),
                uploadButton, generateButton, reviewButton, examStartButton);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // Readiness hero
        readinessLabel = Ui.label("—", "huge-number");
        readinessCaption = Ui.label("Pick a module to see your readiness", "muted");
        readinessBar = new ProgressBar(0);
        readinessBar.getStyleClass().addAll("slim-progress", "big-progress");
        readinessBar.setMaxWidth(Double.MAX_VALUE);
        examScoreLabel = Ui.label("No quiz attempt yet this session", "muted");
        VBox readinessCard = new VBox(8, Ui.label("EXAM READINESS", "section-label"), readinessLabel,
                readinessCaption, readinessBar, examScoreLabel);
        readinessCard.getChildren().get(0).setStyle("-fx-padding: 0;");
        readinessCard.getStyleClass().add("readiness-card");
        readinessCard.setPrefWidth(340);
        readinessCard.setMinWidth(300);

        // Grounded assistant
        assistantAnswer = Ui.label("Ask a question and get an answer grounded in the uploaded course material, "
                + "with the pages it came from.");
        assistantAnswer.setWrapText(true);
        HBox bubble = new HBox(10, Ui.iconTile(Ui.Icon.SPARK, "violet"), assistantAnswer);
        bubble.setAlignment(Pos.TOP_LEFT);
        bubble.getStyleClass().add("answer-bubble");
        HBox.setHgrow(assistantAnswer, Priority.ALWAYS);
        VBox assistantCard = Ui.card("Study assistant", askButton);
        assistantCard.getChildren().add(bubble);
        HBox.setHgrow(assistantCard, Priority.ALWAYS);
        assistantCard.setMaxWidth(Double.MAX_VALUE);

        HBox top = new HBox(14, readinessCard, assistantCard);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        grid.getColumnConstraints().addAll(half, half);
        VBox materials = Ui.card("Course materials");
        materials.getChildren().add(materialTable);
        VBox quizzes = Ui.card("Quizzes");
        quizzes.getChildren().add(quizTable);
        VBox review = Ui.card("Spaced review");
        review.getChildren().add(reviewCardTable);
        VBox weak = Ui.card("Weak topics");
        weak.getChildren().add(weakTopicTable);
        grid.add(materials, 0, 0);
        grid.add(quizzes, 1, 0);
        grid.add(review, 0, 1);
        grid.add(weak, 1, 1);

        VBox content = new VBox(16, toolbar, top, grid);
        content.getStyleClass().add("page-body");
        VBox root = new VBox(scrollPage(content));
        VBox.setVgrow(root.getChildren().get(0), Priority.ALWAYS);
        root.getStyleClass().add("page");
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
                        double value = fraction(readiness.score());
                        readinessLabel.setText(Math.round(value * 100) + "%");
                        readinessBar.setProgress(value);
                        readinessCaption.setText(Ui.humanize(readiness.label())
                                + (readiness.estimate() ? " · estimate" : "")
                                + (readiness.weakTopics().isEmpty() ? ""
                                : " · focus on " + String.join(", ", readiness.weakTopics().stream().limit(3).toList())));
                        readinessCaption.setWrapText(true);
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
        Button previous = Ui.iconButton(Ui.Icon.LEFT, "Previous month");
        previous.setOnAction(e -> {
            calendarMonth = calendarMonth.minusMonths(1);
            loadCalendar();
        });
        Button next = Ui.iconButton(Ui.Icon.RIGHT, "Next month");
        next.setOnAction(e -> {
            calendarMonth = calendarMonth.plusMonths(1);
            loadCalendar();
        });
        Button today = Ui.button("Today", null, "secondary");
        today.setOnAction(e -> {
            calendarMonth = YearMonth.now();
            loadCalendar();
        });
        calendarLabel = Ui.label("", "card-title");
        calendarLabel.setStyle("-fx-font-size: 18px;");
        calendarLabel.setMinWidth(170);
        Button export = Ui.button("Export .ics", Ui.Icon.DOWNLOAD, "primary");
        export.setOnAction(e -> exportCalendar());
        calendarStatus = Ui.label("", "muted");

        HBox legend = new HBox(12);
        legend.setAlignment(Pos.CENTER_LEFT);
        for (String type : List.of("COURSE", "TD", "TP", "PROJECT", "EXAM")) {
            Region dot = new Region();
            dot.getStyleClass().addAll("dot", "tone-" + Ui.toneFor(type));
            HBox item = new HBox(5, dot, Ui.label(Ui.humanize(type), "muted"));
            item.setAlignment(Pos.CENTER_LEFT);
            legend.getChildren().add(item);
        }

        HBox header = new HBox(10, previous, calendarLabel, next, today, Ui.spacer(), legend,
                new Region() {{ setMinWidth(8); }}, calendarStatus, export);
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
        headerRow.setMinHeight(26);
        headerRow.setPrefHeight(26);
        calendarGrid.getRowConstraints().add(headerRow);
        for (int i = 0; i < 6; i++) {
            RowConstraints row = new RowConstraints();
            row.setVgrow(Priority.ALWAYS);
            row.setMinHeight(84);
            calendarGrid.getRowConstraints().add(row);
        }

        VBox root = new VBox(14, header, calendarGrid);
        root.getStyleClass().addAll("page", "page-body");
        VBox.setVgrow(calendarGrid, Priority.ALWAYS);
        return root;
    }

    private VBox buildNotificationsTab() {
        ToggleGroup filter = new ToggleGroup();
        ToggleButton all = segment("All", null, filter);
        ToggleButton unread = segment("Unread", null, filter);
        all.setSelected(true);
        filter.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == null) {
                oldToggle.setSelected(true);
                return;
            }
            notificationMode = newToggle == unread ? "Unread" : "All";
            loadNotifications(0);
        });
        HBox switcher = new HBox(2, all, unread);
        switcher.getStyleClass().add("segmented");

        notificationTable = new ListView<>();
        notificationTable.setPlaceholder(Ui.emptyState(Ui.Icon.BELL, "You're all caught up",
                "New notifications will appear here in real time."));
        notificationTable.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(NotificationResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label title = Ui.label(item.title(), "row-title");
                Label body = Ui.label(item.body(), "row-body");
                body.setWrapText(true);
                Label meta = Ui.label(Ui.humanize(item.type()) + "  ·  " + Ui.relative(item.createdAt()), "row-meta");
                VBox text = new VBox(3, title, body, meta);
                HBox.setHgrow(text, Priority.ALWAYS);
                text.setMaxWidth(Double.MAX_VALUE);
                text.setMinWidth(0);
                HBox row = new HBox(12, Ui.iconTile(notificationIcon(item.type()), notificationTone(item.type())), text);
                if (!item.read()) {
                    Region dot = new Region();
                    dot.getStyleClass().add("unread-dot");
                    row.getChildren().add(dot);
                    row.getStyleClass().add("unread");
                }
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("row");
                row.setMaxWidth(Double.MAX_VALUE);
                row.prefWidthProperty().bind(list.widthProperty().subtract(24));
                setGraphic(row);
            }
        });
        notificationTable.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                markSelectedNotificationRead();
            }
        });
        VBox.setVgrow(notificationTable, Priority.ALWAYS);

        Button refresh = Ui.button("Refresh", Ui.Icon.REFRESH, "secondary");
        refresh.setOnAction(e -> loadNotifications(notificationPage));
        Button markRead = Ui.button("Mark as read", Ui.Icon.CHECK, "primary");
        markRead.setOnAction(e -> markSelectedNotificationRead());
        Button previous = Ui.iconButton(Ui.Icon.LEFT, "Previous page");
        previous.setOnAction(e -> loadNotifications(Math.max(0, notificationPage - 1)));
        Button next = Ui.iconButton(Ui.Icon.RIGHT, "Next page");
        next.setOnAction(e -> {
            if (notificationTotalPages == 0 || notificationPage + 1 < notificationTotalPages) {
                loadNotifications(notificationPage + 1);
            }
        });
        notificationStatus = Ui.label("", "muted");
        HBox actions = new HBox(10, switcher, Ui.spacer(), notificationStatus, previous, next, refresh, markRead);
        actions.setAlignment(Pos.CENTER_LEFT);

        Label hint = Ui.label("Tip: double-click a notification to mark it as read.", "muted");
        VBox root = new VBox(14, actions, notificationTable, hint);
        root.getStyleClass().addAll("page", "page-body");
        return root;
    }

    private VBox buildSchedulerTab() {
        hoursPerDay = new Spinner<>(1, 12, 4);
        hoursPerDay.setPrefWidth(80);
        hoursPerDay.setEditable(true);
        planDays = new ComboBox<>(FXCollections.observableArrayList(7, 14));
        planDays.setValue(7);
        planDays.setButtonCell(daysCell());
        planDays.setCellFactory(list -> daysCell());

        Button generate = Ui.button("Generate plan", Ui.Icon.SPARK, "primary");
        generate.setOnAction(e -> loadSchedule());

        scheduleSummary = Ui.label("—", "stat-value");
        scheduleStatus = Ui.label("", "muted");
        scheduleCoverage = new ProgressBar(0);
        scheduleCoverage.getStyleClass().addAll("slim-progress", "big-progress");
        scheduleCoverage.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(scheduleCoverage, Priority.ALWAYS);

        HBox controls = new HBox(10, Ui.label("Hours per day", "form-label"), hoursPerDay,
                Ui.label("Horizon", "form-label"), planDays, generate);
        controls.setAlignment(Pos.CENTER_LEFT);
        VBox coverage = new VBox(6, Ui.label("Planned vs. required", "stat-label"), scheduleSummary,
                scheduleCoverage, scheduleStatus);
        HBox.setHgrow(coverage, Priority.ALWAYS);
        HBox header = new HBox(24, coverage, controls);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("surface");

        scheduleCollisions = new VBox(8);
        scheduleDays = new FlowPane(12, 12);
        scheduleDays.getChildren().add(Ui.emptyState(Ui.Icon.CLOCK, "No plan yet", "Generate a plan to see your week."));

        VBox content = new VBox(16, header, scheduleCollisions, scheduleDays);
        content.getStyleClass().add("page-body");
        VBox root = new VBox(scrollPage(content));
        VBox.setVgrow(root.getChildren().get(0), Priority.ALWAYS);
        root.getStyleClass().add("page");
        return root;
    }

    <T> TableColumn<T, String> column(String name, java.util.function.Function<T, String> value) {
        TableColumn<T, String> result = new TableColumn<>(name);
        result.setCellValueFactory(data -> new ReadOnlyStringWrapper(value.apply(data.getValue())));
        return result;
    }

    private void selectTab(String title) {
        navigate(title);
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
        String text = count > 99 ? "99+" : String.valueOf(count);
        for (Label badge : new Label[]{unreadBadge, bellBadge}) {
            if (badge != null) {
                badge.setText(text);
                badge.setVisible(count > 0);
            }
        }
    }

    private void loadNotifications(int page) {
        long requestId = notificationRequestSeq.incrementAndGet();
        int safePage = Math.max(page, 0);
        String unreadOnly = "Unread".equals(notificationMode) ? "true" : "false";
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
                    notificationStatus.setText("Page " + (response.page() + 1) + " of "
                            + Math.max(1, response.totalPages()) + "  ·  " + response.totalElements() + " total");
                    loadUnreadCount();
                }),
                this::showError
        );
    }

    private void markSelectedNotificationRead() {
        NotificationResponse selected = notificationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            toast("Select a notification first", true);
            return;
        }
        if (selected.read()) {
            toast("Already read", false);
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
                    toast("Marked as read", false);
                    loadNotifications(notificationPage);
                }));
    }

    private void loadSchedule() {
        long requestId = scheduleRequestSeq.incrementAndGet();
        scheduleLoaded = true;
        int hours = hoursPerDay == null || hoursPerDay.getValue() == null ? 4 : hoursPerDay.getValue();
        int days = planDays == null || planDays.getValue() == null ? 7 : planDays.getValue();
        String baseQuery = "/api/v1/planner/schedule?hoursPerDay=" + hours + "&days=" + days;
        PlannerModule selectedModule = moduleFilter == null ? null : moduleFilter.getValue();
        String query = selectedModule == null || selectedModule.id() == null
                ? baseQuery
                : baseQuery + "&moduleId=" + encode(selectedModule.id().toString());
        scheduleStatus.setText("Building plan...");
        sendAsync(
                () -> authRequest(query).GET().build(),
                new TypeReference<StudyPlanResponse>() {
                },
                plan -> Platform.runLater(() -> {
                    if (requestId != scheduleRequestSeq.get() || currentTokens == null) {
                        return;
                    }
                    renderSchedule(plan);
                }),
                error -> {
                    scheduleStatus.setText("Could not build plan");
                    showError(error);
                }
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
        String fullName = currentUser.firstName() + " " + currentUser.lastName();
        HBox roles = new HBox(6);
        currentUser.roles().forEach(role -> roles.getChildren().add(Ui.pill(role, "violet")));
        VBox identity = new VBox(4, Ui.label(fullName, "page-title"), Ui.label(currentUser.email(), "muted"), roles);
        roles.setPadding(new Insets(4, 0, 0, 0));
        Button logout = Ui.button("Log out", Ui.Icon.LOGOUT, "danger");
        logout.setOnAction(e -> logout());
        HBox profile = new HBox(16, Ui.avatar(fullName, 64), identity, Ui.spacer(), logout);
        profile.setAlignment(Pos.CENTER_LEFT);
        profile.getStyleClass().add("surface");

        GridPane details = new GridPane();
        details.setHgap(18);
        details.setVgap(12);
        details.addRow(0, Ui.label("School", "prop-key"), Ui.label(String.valueOf(currentUser.schoolId()), "prop-value"));
        details.addRow(1, Ui.label("User ID", "prop-key"), Ui.label(String.valueOf(currentUser.id()), "prop-value"));
        details.addRow(2, Ui.label("Session", "prop-key"), Ui.pill("Active · auto-refresh", "green"));
        details.addRow(3, Ui.label("Live updates", "prop-key"), Ui.pill("WebSocket connected", "blue"));
        details.addRow(4, Ui.label("Server", "prop-key"), Ui.label(API_BASE, "prop-value"));
        VBox detailsCard = Ui.card("Session");
        detailsCard.getChildren().add(details);
        HBox.setHgrow(detailsCard, Priority.ALWAYS);
        detailsCard.setMaxWidth(Double.MAX_VALUE);

        GridPane shortcuts = new GridPane();
        shortcuts.setHgap(18);
        shortcuts.setVgap(10);
        String[][] keys = {
                {"Ctrl K", "Search activities"},
                {"Ctrl 1 – 9", "Jump to a page in the sidebar"},
                {"F5 / Ctrl R", "Refresh the current page"},
                {"Esc", "Close the activity details panel"},
                {"Double-click", "Update a task / mark a notification read"}};
        for (int i = 0; i < keys.length; i++) {
            shortcuts.addRow(i, Ui.label(keys[i][0], "kbd"), Ui.label(keys[i][1], "text-2"));
        }
        VBox shortcutsCard = Ui.card("Keyboard shortcuts");
        shortcutsCard.getChildren().add(shortcuts);
        HBox.setHgrow(shortcutsCard, Priority.ALWAYS);
        shortcutsCard.setMaxWidth(Double.MAX_VALUE);

        VBox root = new VBox(16, profile, new HBox(14, detailsCard, shortcutsCard));
        root.getStyleClass().addAll("page", "page-body");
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
        dashboardStatus.setText("Loading...");
        sendAsync(() -> authRequest("/api/v1/planner/dashboard").GET().build(),
                new TypeReference<PlannerDashboardResponse>() {
                },
                dashboard -> {
                    renderDashboardBento(dashboard);
                    fillWorkloadList(todayList, dashboard.todayPlan(), true, Ui.Icon.CHECK_CIRCLE,
                            "Nothing planned for today", "Enjoy the breathing room, or get ahead on upcoming work.");
                    fillWorkloadList(upcomingList, dashboard.upcoming(), false, Ui.Icon.CALENDAR,
                            "No upcoming deadlines", "New activities will appear here once published.");
                    fillWorkloadList(overdueList, dashboard.overdue(), false, Ui.Icon.CHECK,
                            "Nothing overdue", "You are fully caught up.");

                    int overdue = dashboard.overdue().size();
                    overdueBannerText.setText(overdue + (overdue == 1 ? " activity is overdue." : " activities are overdue."));
                    setShown(overdueBanner, overdue > 0 && !overdueBannerDismissed);

                    if (focusValue != null) {
                        focusValue.setText(formatNumber(dashboard.recommendedDailyHours()) + " h");
                        focusText.setText(dashboard.todayPlan().isEmpty()
                                ? "No study blocks planned today"
                                : "across " + dashboard.todayPlan().size()
                                + (dashboard.todayPlan().size() == 1 ? " activity" : " activities") + " today");
                    }
                    dashboardStatus.setText("Updated " + TIME_FORMAT.format(java.time.LocalTime.now()));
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
                    UUID keepSelected = pendingActivityId != null ? pendingActivityId
                            : selectedActivity == null ? null : selectedActivity.id();
                    pendingActivityId = null;
                    activityTable.setItems(FXCollections.observableArrayList(result.content()));
                    renderActivityBoard(result.content());
                    activityPage = result.page();
                    activityTotalPages = result.totalPages();
                    pageLabel.setText("Page " + (result.page() + 1) + " of " + Math.max(result.totalPages(), 1));
                    previousPageButton.setDisable(result.page() <= 0);
                    nextPageButton.setDisable(result.page() + 1 >= result.totalPages());
                    activityStatus.setText(result.totalElements()
                            + (result.totalElements() == 1 ? " activity" : " activities"));
                    ActivityResponse reselect = keepSelected == null ? null : result.content().stream()
                            .filter(activity -> keepSelected.equals(activity.id()))
                            .findFirst().orElse(null);
                    if (reselect != null) {
                        activityTable.getSelectionModel().select(reselect);
                    } else {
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
        highlightActivityCard(activity);
        if (activity == null) {
            activitiesPage.setRight(null);
            return;
        }

        drawerCreated.setText(activity.createdAt() == null ? "Activity details"
                : "Created on " + SHORT_DATE.format(activity.createdAt()));
        detailTitle.setText(activity.title());

        drawerProps.getChildren().clear();
        int row = 0;
        addProp(row++, Ui.Icon.TREND, "Status", Ui.pill(activity.status()));
        if (activity.completionStatus() != null) {
            addProp(row++, Ui.Icon.CHECK_CIRCLE, "My progress", Ui.pill(activity.completionStatus()));
        }
        addProp(row++, Ui.Icon.TAG, "Type", Ui.pill(activity.type()));
        addProp(row++, Ui.Icon.BOOK, "Module", Ui.label(activity.moduleCode() == null ? "—"
                : activity.moduleCode() + (activity.moduleName() == null ? "" : " · " + activity.moduleName()),
                "prop-value"));
        if (activity.dueAt() != null) {
            Label due = Ui.label(DATE_FORMAT.format(activity.dueAt()), "prop-value");
            Label relative = Ui.label(Ui.relative(activity.dueAt()), "muted");
            addProp(row++, Ui.Icon.CALENDAR, "Due date", new HBox(8, due, relative));
        }
        addProp(row++, Ui.Icon.TIMER, "Estimated", Ui.label(formatHours(activity.estimatedHours()), "prop-value"));
        if (activity.remainingHours() != null) {
            addProp(row++, Ui.Icon.CLOCK, "Remaining", Ui.label(formatHours(activity.remainingHours()), "prop-value"));
        }
        if (activity.weight() != null) {
            addProp(row++, Ui.Icon.LAYERS, "Weight", Ui.label(formatNumber(activity.weight()), "prop-value"));
        }
        if (activity.manualPriority() != null) {
            addProp(row++, Ui.Icon.FLAG, "Priority", Ui.label("P" + activity.manualPriority(), "prop-value"));
        }

        drawerProgress.getChildren().setAll(Ui.progress(
                "COMPLETED".equals(activity.completionStatus()) ? 1
                        : Ui.completion(activity.estimatedHours(), activity.remainingHours()), "Progress"));

        detailDescription.setText(activity.description() == null || activity.description().isBlank()
                ? "No description provided."
                : activity.description());

        drawerAttachments.getChildren().clear();
        if (!activity.attachments().isEmpty()) {
            drawerAttachments.getChildren().add(Ui.label("Attachments", "strong"));
            FlowPane files = new FlowPane(8, 8);
            activity.attachments().forEach(attachment -> {
                HBox file = new HBox(8, Ui.iconTile(Ui.Icon.FILE, "rose"),
                        new VBox(1, Ui.label(attachment.fileName(), "strong"),
                                Ui.label(attachment.contentType() == null ? "File" : attachment.contentType(), "muted")));
                file.setAlignment(Pos.CENTER_LEFT);
                file.getStyleClass().add("attachment");
                files.getChildren().add(file);
            });
            drawerAttachments.getChildren().add(files);
        }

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

        if (activitiesPage.getRight() == null) {
            activitiesPage.setRight(activityDrawer);
            activityDrawer.setTranslateX(40);
            activityDrawer.setOpacity(0);
            TranslateTransition slide = new TranslateTransition(javafx.util.Duration.millis(180), activityDrawer);
            slide.setToX(0);
            FadeTransition fade = new FadeTransition(javafx.util.Duration.millis(180), activityDrawer);
            fade.setToValue(1);
            new ParallelTransition(slide, fade).play();
        }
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
        ActivityResponse activity = selectedActivity;
        if ("close".equals(action) && !confirm("Close activity", "Close “" + activity.title() + "”?",
                "Students will no longer be able to work on it.", "Close activity")) {
            return;
        }
        if ("archive".equals(action) && !confirm("Archive activity", "Archive “" + activity.title() + "”?",
                "It will be hidden from students and planners.", "Archive")) {
            return;
        }
        String path = "/api/v1/activities/" + activity.id() + "/" + action;
        sendAsync(() -> authRequest(path).POST(HttpRequest.BodyPublishers.noBody()).build(),
                new TypeReference<ActivityResponse>() {
                },
                updated -> {
                    loadActivities(activityPage);
                    loadDashboard();
                    toast(activity.title() + " → " + Ui.humanize(updated.status()), false);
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
        String[] weekdays = {"MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"};
        for (int i = 0; i < weekdays.length; i++) {
            Label label = Ui.label(weekdays[i], "calendar-weekday");
            label.setMaxWidth(Double.MAX_VALUE);
            label.setAlignment(Pos.CENTER_LEFT);
            label.setPadding(new Insets(0, 0, 0, 8));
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

            Label dayNumber = Ui.label(String.valueOf(date.getDayOfMonth()), "calendar-date");
            cell.getChildren().add(dayNumber);

            List<CalendarEvent> dayEvents = eventsByDate.getOrDefault(date, List.of());
            dayEvents.stream().limit(3).forEach(event -> {
                Label eventLabel = Ui.label(event.title(), "calendar-event", "tone-" + Ui.toneFor(event.type()));
                eventLabel.setMaxWidth(Double.MAX_VALUE);
                eventLabel.setTooltip(new Tooltip(
                        (event.moduleCode() == null ? "Module" : event.moduleCode())
                                + " · " + Ui.humanize(event.type())
                                + "\n" + event.title()
                                + "\nDue " + DATE_FORMAT.format(event.dueAt())
                                + (event.completionStatus() == null ? "" : "\n" + Ui.humanize(event.completionStatus()))
                                + "\nClick to open"));
                eventLabel.setOnMouseClicked(e -> openActivity(event.activityId(), event.title()));
                cell.getChildren().add(eventLabel);
            });
            if (dayEvents.size() > 3) {
                Label more = Ui.label("+" + (dayEvents.size() - 3) + " more", "calendar-more");
                more.setTooltip(new Tooltip(dayEvents.stream().skip(3).map(CalendarEvent::title)
                        .collect(Collectors.joining("\n"))));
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

    private TableView<ActivityResponse> activityTable() {
        TableView<ActivityResponse> table = new TableView<>();
        table.setPlaceholder(Ui.emptyState(Ui.Icon.SEARCH, "No activities match these filters",
                "Try another module, type or date range."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        TableColumn<ActivityResponse, String> title = column("Activity", ActivityResponse::title);
        title.setPrefWidth(260);
        TableColumn<ActivityResponse, String> module = column("Module",
                activity -> activity.moduleCode() == null ? "—" : activity.moduleCode());
        TableColumn<ActivityResponse, String> type = pillColumn("Type", ActivityResponse::type);
        TableColumn<ActivityResponse, String> due = column("Due", activity -> formatInstant(activity.dueAt()));
        TableColumn<ActivityResponse, String> status = pillColumn("Status", ActivityResponse::status);
        TableColumn<ActivityResponse, String> remaining = column("Remaining",
                activity -> formatHours(activity.remainingHours()));
        TableColumn<ActivityResponse, Double> progress = progressColumn("Progress",
                activity -> "COMPLETED".equals(activity.completionStatus()) ? 1.0
                        : Ui.completion(activity.estimatedHours(), activity.remainingHours()));

        table.getColumns().addAll(List.of(title, module, type, due, status, remaining));
        table.getColumns().add(progress);
        return table;
    }

    private ListCell<PlannerModule> moduleCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(PlannerModule item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.id() == null ? "All modules" : item.code() + " — " + item.name());
            }
        };
    }

    HttpRequest.Builder authRequest(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(API_BASE + path))
                .header("Authorization", "Bearer " + currentTokens.accessToken())
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(10));
    }

    HttpRequest.BodyPublisher jsonBody(Object payload) {
        try {
            return HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize request", exception);
        }
    }

    <T> void sendAsync(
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

    CompletionStage<HttpResponse<String>> sendWithRetry(Supplier<HttpRequest> requestSupplier) {
        return sendWithRetry(requestSupplier, HttpResponse.BodyHandlers.ofString());
    }

    <T> CompletionStage<HttpResponse<T>> sendWithRetry(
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

    private boolean isAdmin() {
        return currentUser != null && currentUser.roles().contains("ADMIN");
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
        selectedTask = null;
        currentPage = null;
        scheduleLoaded = false;
        overdueBannerDismissed = false;
        groupRequestSeq.incrementAndGet();
        activityPage = 0;
        activityTotalPages = 0;
        activityRequestSeq.incrementAndGet();
        showLoginView();
    }

    String extractErrorMessage(HttpResponse<String> response) {
        try {
            ApiError error = objectMapper.readValue(response.body(), ApiError.class);
            if (error != null && error.code() != null && error.message() != null) {
                return error.code() + ": " + error.message();
            }
        } catch (Exception ignored) {
        }
        return "HTTP " + response.statusCode();
    }

    String describe(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("UniFlow");
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.setGraphic(Ui.iconTile(Ui.Icon.CHECK_CIRCLE, "green"));
        alert.showAndWait();
    }

    void showError(String message) {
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

    private String stylesheet() {
        return Objects.requireNonNull(getClass().getResource("/app.css")).toExternalForm();
    }

    /** Dialogs and alerts open in their own windows; give them the same stylesheet and font as the app. */
    private void installDialogTheme() {
        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            while (change.next()) {
                for (Window window : change.getAddedSubList()) {
                    if (window == primaryStage || !(window instanceof Stage)) {
                        continue;
                    }
                    themeScene(window.getScene());
                    window.sceneProperty().addListener((observable, oldScene, newScene) -> themeScene(newScene));
                }
            }
        });
    }

    private void themeScene(Scene scene) {
        if (scene == null) {
            return;
        }
        String css = stylesheet();
        if (!scene.getStylesheets().contains(css)) {
            scene.getStylesheets().add(css);
        }
        if (scene.getRoot() != null) {
            scene.getRoot().setStyle("-fx-font-family: '" + fontFamily + "';");
        }
    }


    /** Left login panel: soft drifting colour blobs under a blur, brand on top, the claim at the bottom. */
    private StackPane buildLoginHero() {
        Region base = new Region();
        base.getStyleClass().add("login-art-base");

        Pane blobs = new Pane();
        double[][] spots = {
                {300, 420, 230}, {110, 560, 190}, {400, 170, 170}, {70, 130, 150}, {330, 640, 170}, {200, 300, 120}};
        String[] colors = {"#7c6cff", "#c4b5fd", "#f0abfc", "#a5b4fc", "#5b4bf0", "#fbcfe8"};
        java.util.Random random = new java.util.Random(7);
        for (int i = 0; i < spots.length; i++) {
            Circle blob = new Circle(spots[i][0], spots[i][1], spots[i][2], Color.web(colors[i], 0.85));
            blobs.getChildren().add(blob);
            TranslateTransition drift = new TranslateTransition(javafx.util.Duration.seconds(9 + random.nextInt(6)), blob);
            drift.setByX(random.nextInt(120) - 60);
            drift.setByY(random.nextInt(120) - 60);
            drift.setAutoReverse(true);
            drift.setCycleCount(javafx.animation.Animation.INDEFINITE);
            drift.play();
        }
        blobs.setEffect(new BoxBlur(140, 140, 3));
        blobs.setManaged(false);
        blobs.setMouseTransparent(true);

        Region veil = new Region();
        veil.getStyleClass().add("login-art-veil");

        Node logo = Ui.icon(Ui.Icon.CAP, 22, "login-logo");
        Label brandName = Ui.label("UniFlow", "login-brand");
        HBox brand = new HBox(8, logo, brandName);
        brand.setAlignment(Pos.CENTER_LEFT);

        Label eyebrow = Ui.label("With UniFlow you can easily", "login-eyebrow");
        Label claim = Ui.label("Plan your semester, run group projects and walk into exams ready.", "login-claim");
        claim.setWrapText(true);
        VBox text = new VBox(10, brand, Ui.spacer(), eyebrow, claim);
        text.setPadding(new Insets(28, 30, 34, 30));

        StackPane art = new StackPane(base, blobs, veil, text);
        art.getStyleClass().add("login-art");
        art.setPrefWidth(460);
        art.setMinWidth(380);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        clip.widthProperty().bind(art.widthProperty());
        clip.heightProperty().bind(art.heightProperty());
        art.setClip(clip);
        return art;
    }

    private void setStatus(Label label, String text, String state) {
        label.setText(text);
        label.getStyleClass().removeAll("ok", "error");
        if (state != null) {
            label.getStyleClass().add(state);
        }
    }

    private void registerPage(String key, String title, String subtitle, Node content,
                              Runnable onShow, Runnable refresh) {
        pages.put(key, content);
        pageInfo.put(key, new PageInfo(title, subtitle, onShow, refresh));
    }

    private String greeting() {
        int hour = java.time.LocalTime.now().getHour();
        if (hour < 12) {
            return "Good morning";
        }
        return hour < 18 ? "Good afternoon" : "Good evening";
    }

    private VBox buildSidebar() {
        StackPane brandTile = new StackPane(Ui.icon(Ui.Icon.CAP, 20));
        brandTile.getStyleClass().add("brand-tile");
        VBox brandText = new VBox(0, Ui.label("UniFlow", "brand-name"),
                Ui.label("Academic command center", "brand-caption"));
        HBox brand = new HBox(10, brandTile, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand-row");

        VBox nav = new VBox(2);
        if (isAdmin()) {
            nav.getChildren().add(Ui.label("ADMINISTRATION", "section-label"));
            nav.getChildren().addAll(
                    navItem("Admin", "Overview", Ui.Icon.LAYERS),
                    navItem("Users", "Users", Ui.Icon.USER),
                    navItem("Academic", "Academic structure", Ui.Icon.BOOK),
                    navItem("Enrollments", "Enrollments", Ui.Icon.LINK),
                    navItem("Audit", "Audit log", Ui.Icon.FILE));
        }
        nav.getChildren().add(Ui.label("PLANNING", "section-label"));
        nav.getChildren().addAll(
                navItem("Dashboard", "Dashboard", Ui.Icon.HOME),
                navItem("Activities", "Activities", Ui.Icon.TASKS),
                navItem("Calendar", "Calendar", Ui.Icon.CALENDAR),
                navItem("Scheduler", "Scheduler", Ui.Icon.CLOCK));
        nav.getChildren().add(Ui.label("LEARNING", "section-label"));
        nav.getChildren().addAll(
                navItem("Groups", "Groups", Ui.Icon.USERS),
                navItem("Exam Coach", "Exam Coach", Ui.Icon.CAP));
        if (hasTeacherRole()) {
            nav.getChildren().add(Ui.label("TEACHING", "section-label"));
            nav.getChildren().addAll(
                    navItem("Teacher", "Review desk", Ui.Icon.REVIEW),
                    navItem("Intelligence", "Intelligence", Ui.Icon.PULSE));
        }
        nav.getChildren().add(Ui.label("GENERAL", "section-label"));

        unreadBadge = Ui.label("0", "nav-badge");
        unreadBadge.setVisible(false);
        unreadBadge.setMouseTransparent(true);
        StackPane notificationsItem = new StackPane(navItem("Notifications", "Notifications", Ui.Icon.BELL),
                unreadBadge);
        StackPane.setAlignment(unreadBadge, Pos.CENTER_RIGHT);
        StackPane.setMargin(unreadBadge, new Insets(0, 10, 0, 0));
        nav.getChildren().addAll(notificationsItem, navItem("Account", "Account", Ui.Icon.USER));

        ScrollPane navScroll = new ScrollPane(nav);
        navScroll.setFitToWidth(true);
        navScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        navScroll.getStyleClass().add("scroll-pane");
        VBox.setVgrow(navScroll, Priority.ALWAYS);

        // "Today's focus" card, fed by the planner dashboard
        focusValue = Ui.label("—", "focus-value");
        focusText = Ui.label("Recommended study time today", "focus-text");
        focusText.setWrapText(true);
        Button openPlan = new Button("Open study plan");
        openPlan.setOnAction(e -> navigate("Scheduler"));
        VBox focusCard = new VBox(4, Ui.label("TODAY'S FOCUS", "focus-eyebrow"), focusValue, focusText,
                new Region() {{ setMinHeight(6); }}, openPlan);
        focusCard.getStyleClass().add("focus-card");

        // User card
        String fullName = currentUser.firstName() + " " + currentUser.lastName();
        Label name = Ui.label(fullName, "user-name");
        Label email = Ui.label(currentUser.email(), "user-email");
        name.setMaxWidth(130);
        email.setMaxWidth(130);
        Button logout = Ui.iconButton(Ui.Icon.LOGOUT, "Log out");
        logout.getStyleClass().add("flat");
        logout.setOnAction(e -> logout());
        HBox userCard = new HBox(10, Ui.avatar(fullName, 34), new VBox(1, name, email), Ui.spacer(), logout);
        userCard.setAlignment(Pos.CENTER_LEFT);
        userCard.getStyleClass().add("user-card");

        setShown(focusCard, isStudent());
        VBox sidebar = new VBox(10, brand, navScroll, focusCard, userCard);
        sidebar.getStyleClass().add("sidebar");
        return sidebar;
    }

    private ToggleButton navItem(String key, String text, String icon) {
        ToggleButton button = new ToggleButton(text);
        button.setGraphic(Ui.icon(icon, 18));
        button.getStyleClass().add("nav-item");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setToggleGroup(navGroup);
        button.setOnAction(e -> navigate(key));
        navButtons.put(key, button);
        navOrder.add(key);
        return button;
    }

    private HBox buildTopbar() {
        pageTitle = Ui.label("", "page-title");
        pageSubtitle = Ui.label("", "page-subtitle");
        VBox titles = new VBox(2, pageTitle, pageSubtitle);

        globalSearch = new TextField();
        globalSearch.setPromptText("Search activities...");
        HBox.setHgrow(globalSearch, Priority.ALWAYS);
        globalSearch.setOnAction(e -> {
            String query = globalSearch.getText().trim();
            navigate("Activities");
            searchField.setText(query);
            loadActivities(0);
        });
        HBox searchBox = new HBox(4, Ui.icon(Ui.Icon.SEARCH, 16), globalSearch, Ui.label("Ctrl K", "kbd"));
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("search-box");

        Button refresh = Ui.iconButton(Ui.Icon.REFRESH, "Refresh this page (F5)");
        refresh.setOnAction(e -> refreshCurrentPage());

        Button bell = Ui.iconButton(Ui.Icon.BELL, "Notifications");
        bell.setOnAction(e -> navigate("Notifications"));
        bellBadge = Ui.label("0", "bell-badge");
        bellBadge.setVisible(false);
        bellBadge.setMouseTransparent(true);
        StackPane bellBox = new StackPane(bell, bellBadge);
        StackPane.setAlignment(bellBadge, Pos.TOP_RIGHT);
        StackPane.setMargin(bellBadge, new Insets(-5, -5, 0, 0));

        StackPane avatar = Ui.avatar(currentUser.firstName() + " " + currentUser.lastName(), 36);
        avatar.setCursor(javafx.scene.Cursor.HAND);
        avatar.setOnMouseClicked(e -> navigate("Account"));
        Tooltip.install(avatar, new Tooltip(currentUser.email()));

        HBox topbar = new HBox(10, titles, Ui.spacer(), searchBox, refresh, bellBox, avatar);
        topbar.setAlignment(Pos.CENTER_LEFT);
        topbar.getStyleClass().add("topbar");
        return topbar;
    }

    private void installShortcuts(Scene scene) {
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.K, KeyCombination.SHORTCUT_DOWN), () -> {
            globalSearch.requestFocus();
            globalSearch.selectAll();
        });
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F5), this::refreshCurrentPage);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.R, KeyCombination.SHORTCUT_DOWN),
                this::refreshCurrentPage);
        KeyCode[] digits = {KeyCode.DIGIT1, KeyCode.DIGIT2, KeyCode.DIGIT3, KeyCode.DIGIT4, KeyCode.DIGIT5,
                KeyCode.DIGIT6, KeyCode.DIGIT7, KeyCode.DIGIT8, KeyCode.DIGIT9};
        for (int i = 0; i < digits.length; i++) {
            int index = i;
            scene.getAccelerators().put(new KeyCodeCombination(digits[i], KeyCombination.SHORTCUT_DOWN), () -> {
                if (index < navOrder.size()) {
                    navigate(navOrder.get(index));
                }
            });
        }
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && selectedActivity != null && "Activities".equals(currentPage)) {
                activityTable.getSelectionModel().clearSelection();
                event.consume();
            }
        });
    }

    void navigate(String key) {
        Node page = pages.get(key);
        if (page == null) {
            return;
        }
        boolean changed = !key.equals(currentPage);
        currentPage = key;
        PageInfo info = pageInfo.get(key);
        pageTitle.setText(info.title());
        pageSubtitle.setText(info.subtitle());
        navButtons.forEach((name, button) -> button.setSelected(name.equals(key)));
        if (changed) {
            pageHost.getChildren().setAll(page);
            FadeTransition fade = new FadeTransition(javafx.util.Duration.millis(160), page);
            fade.setFromValue(0.35);
            fade.setToValue(1);
            fade.play();
        }
        if (info.onShow() != null) {
            info.onShow().run();
        }
    }

    private void refreshCurrentPage() {
        PageInfo info = currentPage == null ? null : pageInfo.get(currentPage);
        if (info != null && info.refresh() != null) {
            info.refresh().run();
            toast("Page refreshed", false);
        }
    }

    /** Short, non-blocking confirmation in the bottom-right corner. */
    void toast(String message, boolean error) {
        if (toastHost == null) {
            return;
        }
        HBox toast = new HBox(10, Ui.icon(error ? Ui.Icon.ALERT : Ui.Icon.CHECK_CIRCLE, 18), Ui.label(message));
        toast.setAlignment(Pos.CENTER_LEFT);
        toast.getStyleClass().add("toast");
        if (error) {
            toast.getStyleClass().add("error");
        }
        toast.setMaxWidth(Region.USE_PREF_SIZE);
        toast.setOpacity(0);
        toastHost.getChildren().add(toast);
        if (toastHost.getChildren().size() > 3) {
            toastHost.getChildren().remove(0);
        }
        FadeTransition in = new FadeTransition(javafx.util.Duration.millis(180), toast);
        in.setToValue(1);
        FadeTransition out = new FadeTransition(javafx.util.Duration.millis(400), toast);
        out.setToValue(0);
        out.setDelay(javafx.util.Duration.seconds(2.6));
        out.setOnFinished(e -> toastHost.getChildren().remove(toast));
        new SequentialTransition(in, out).play();
    }

    ScrollPane scrollPage(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private String typeIcon(String type) {
        if (type == null) {
            return Ui.Icon.TASKS;
        }
        return switch (type) {
            case "COURSE" -> Ui.Icon.BOOK;
            case "TD" -> Ui.Icon.TASKS;
            case "TP" -> Ui.Icon.LAYERS;
            case "PROJECT" -> Ui.Icon.USERS;
            case "EXAM" -> Ui.Icon.CAP;
            default -> Ui.Icon.FILE;
        };
    }

    /** Planner row: type tile, title, module + due date, remaining progress, suggested hours today. */
    private HBox workloadRow(WorkloadItem item, boolean showToday) {
        Label title = Ui.label(item.title(), "row-title");
        String module = item.moduleCode() == null ? "No module" : item.moduleCode();
        Label meta = Ui.label(module + "  ·  due " + Ui.relative(item.dueAt())
                + "  ·  " + formatHours(item.remainingHours()) + " left", "row-meta");
        VBox text = new VBox(3, title, meta);
        HBox.setHgrow(text, Priority.ALWAYS);

        ProgressBar bar = new ProgressBar(Ui.completion(item.estimatedHours(), item.remainingHours()));
        bar.getStyleClass().add("slim-progress");
        bar.setPrefWidth(90);

        HBox row = new HBox(12, Ui.iconTile(typeIcon(item.type()), Ui.toneFor(item.type())), text);
        if (showToday && item.suggestedHoursToday() != null && item.suggestedHoursToday().signum() > 0) {
            Label today = Ui.pill(formatHours(item.suggestedHoursToday()) + " today", "violet");
            row.getChildren().add(today);
        } else {
            row.getChildren().add(Ui.pill(item.type()));
        }
        row.getChildren().add(bar);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("row");
        row.setOnMouseClicked(e -> openActivity(item.activityId(), item.title()));
        Tooltip.install(row, new Tooltip("Open " + item.title()));
        return row;
    }

    private void fillWorkloadList(VBox list, List<WorkloadItem> items, boolean showToday,
                                  String emptyIcon, String emptyTitle, String emptyHint) {
        list.getChildren().clear();
        if (items.isEmpty()) {
            list.getChildren().add(Ui.emptyState(emptyIcon, emptyTitle, emptyHint));
            return;
        }
        items.forEach(item -> list.getChildren().add(workloadRow(item, showToday)));
    }

    /** Jump to an activity from anywhere (dashboard rows, calendar chips). */
    private void openActivity(UUID activityId, String title) {
        navigate("Activities");
        if (activityId != null) {
            for (ActivityResponse activity : activityTable.getItems()) {
                if (activityId.equals(activity.id())) {
                    activityTable.getSelectionModel().select(activity);
                    return;
                }
            }
        }
        pendingActivityId = activityId;
        searchField.setText(title == null ? "" : title);
        loadActivities(0);
    }

    ToggleButton segment(String text, String icon, ToggleGroup group) {
        ToggleButton button = new ToggleButton(text);
        if (icon != null) {
            button.setGraphic(Ui.icon(icon, 15));
        }
        button.getStyleClass().add("segment");
        button.setToggleGroup(group);
        return button;
    }

    private VBox buildActivityDrawer() {
        Button close = Ui.iconButton(Ui.Icon.CLOSE, "Close (Esc)");
        close.getStyleClass().add("flat");
        close.setOnAction(e -> activityTable.getSelectionModel().clearSelection());
        drawerCreated = Ui.label("", "muted");
        HBox header = new HBox(10, close, drawerCreated, Ui.spacer());
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("drawer-header");

        detailTitle = Ui.label("", "drawer-title");
        detailTitle.setWrapText(true);
        drawerProps = new GridPane();
        drawerProps.setHgap(18);
        drawerProps.setVgap(12);
        ColumnConstraints keyColumn = new ColumnConstraints(130);
        ColumnConstraints valueColumn = new ColumnConstraints();
        valueColumn.setHgrow(Priority.ALWAYS);
        drawerProps.getColumnConstraints().addAll(keyColumn, valueColumn);

        drawerProgress = new VBox();
        detailDescription = Ui.label("", "text-2");
        detailDescription.setWrapText(true);
        VBox description = new VBox(8, Ui.label("Description", "strong"), detailDescription);
        description.getStyleClass().add("description-box");

        drawerAttachments = new VBox(8);

        startButton = Ui.button("Update progress", Ui.Icon.TIMER, "primary");
        startButton.setOnAction(e -> updateCompletion("IN_PROGRESS"));
        completeButton = Ui.button("Mark completed", Ui.Icon.CHECK, "secondary");
        completeButton.setOnAction(e -> updateCompletion("COMPLETED"));
        publishButton = Ui.button("Publish", Ui.Icon.UPLOAD, "primary");
        publishButton.setOnAction(e -> teacherAction("publish"));
        closeButton = Ui.button("Close", Ui.Icon.FLAG, "secondary");
        closeButton.setOnAction(e -> teacherAction("close"));
        archiveButton = Ui.button("Archive", Ui.Icon.LAYERS, "danger");
        archiveButton.setOnAction(e -> teacherAction("archive"));
        FlowPane actions = new FlowPane(8, 8, startButton, completeButton, publishButton, closeButton, archiveButton);

        VBox body = new VBox(18, detailTitle, drawerProps, drawerProgress, description, drawerAttachments, actions);
        body.getStyleClass().add("drawer-body");
        ScrollPane scroll = scrollPage(body);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox drawer = new VBox(header, scroll);
        drawer.getStyleClass().add("drawer");
        return drawer;
    }

    private void addProp(int row, String icon, String key, Node value) {
        HBox keyBox = new HBox(8, Ui.icon(icon, 15), Ui.label(key, "prop-key"));
        keyBox.setAlignment(Pos.CENTER_LEFT);
        keyBox.getStyleClass().add("prop-key");
        drawerProps.add(keyBox, 0, row);
        drawerProps.add(value, 1, row);
    }

    private void highlightActivityCard(ActivityResponse activity) {
        activityCards.forEach((id, card) -> card.getStyleClass().remove("selected"));
        if (activity != null) {
            Node card = activityCards.get(activity.id());
            if (card != null) {
                card.getStyleClass().add("selected");
            }
        }
    }

    /** Kanban view of the current page: by completion for students, by lifecycle status for teachers. */
    private void renderActivityBoard(List<ActivityResponse> activities) {
        activityBoard.getChildren().clear();
        activityCards.clear();
        record Lane(String key, String title, String tone) {
        }
        List<Lane> lanes = isStudent()
                ? List.of(new Lane("NOT_STARTED", "Not started", "slate"),
                new Lane("IN_PROGRESS", "In progress", "amber"),
                new Lane("COMPLETED", "Completed", "green"))
                : List.of(new Lane("DRAFT", "Draft", "amber"),
                new Lane("PUBLISHED", "Published", "blue"),
                new Lane("CLOSED", "Closed", "slate"),
                new Lane("ARCHIVED", "Archived", "violet"));
        for (Lane lane : lanes) {
            List<ActivityResponse> items = activities.stream()
                    .filter(activity -> lane.key().equals(isStudent()
                            ? (activity.completionStatus() == null ? "NOT_STARTED" : activity.completionStatus())
                            : activity.status()))
                    .toList();
            VBox cards = new VBox(10);
            items.forEach(activity -> cards.getChildren().add(activityCard(activity)));
            if (items.isEmpty()) {
                Label empty = Ui.label("Nothing here", "muted");
                empty.setPadding(new Insets(18, 0, 18, 0));
                empty.setMaxWidth(Double.MAX_VALUE);
                empty.setAlignment(Pos.CENTER);
                cards.getChildren().add(empty);
            }
            activityBoard.getChildren().add(boardColumn(lane.title(), lane.tone(), items.size(), null, cards));
        }
        highlightActivityCard(selectedActivity);
    }

    private VBox boardColumn(String title, String tone, int count, Button addButton, VBox cards) {
        Region dot = new Region();
        dot.getStyleClass().addAll("dot", "tone-" + tone);
        HBox header = new HBox(8, dot, Ui.label(title, "board-column-title"), Ui.spacer(),
                Ui.label(String.valueOf(count), "count-badge"));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(2, 4, 2, 4));
        ScrollPane scroll = scrollPage(cards);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox column = new VBox(10, header);
        if (addButton != null) {
            column.getChildren().add(addButton);
        }
        column.getChildren().add(scroll);
        column.getStyleClass().add("board-column");
        return column;
    }

    private VBox activityCard(ActivityResponse activity) {
        Label module = Ui.label(activity.moduleCode() == null ? "" : activity.moduleCode(), "muted");
        HBox top = new HBox(8, Ui.pill(activity.type()), Ui.spacer(), module);
        top.setAlignment(Pos.CENTER_LEFT);

        Label title = Ui.label(activity.title(), "task-title");
        title.setWrapText(true);
        VBox card = new VBox(9, top, title);

        if (activity.description() != null && !activity.description().isBlank()) {
            String text = activity.description().strip();
            Label description = Ui.label(text.length() > 110 ? text.substring(0, 107) + "..." : text, "task-desc");
            description.setWrapText(true);
            card.getChildren().add(description);
        }
        double fraction = "COMPLETED".equals(activity.completionStatus()) ? 1
                : Ui.completion(activity.estimatedHours(), activity.remainingHours());
        card.getChildren().add(Ui.progress(fraction, "Progress"));

        HBox due = new HBox(6, Ui.icon(Ui.Icon.CALENDAR, 14),
                Ui.label(activity.dueAt() == null ? "No due date" : SHORT_DATE.format(activity.dueAt()), "muted"));
        due.setAlignment(Pos.CENTER_LEFT);
        boolean late = activity.dueAt() != null && activity.dueAt().isBefore(Instant.now())
                && !"COMPLETED".equals(activity.completionStatus());
        HBox footer = new HBox(8, due, Ui.spacer(), late ? Ui.pill("Overdue", "rose")
                : Ui.label(formatHours(activity.remainingHours() == null
                ? activity.estimatedHours() : activity.remainingHours()) + " left", "muted"));
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("task-footer");
        card.getChildren().add(footer);

        card.getStyleClass().add("task-card");
        card.setOnMouseClicked(e -> activityTable.getSelectionModel().select(activity));
        activityCards.put(activity.id(), card);
        return card;
    }

    <T> TableColumn<T, String> pillColumn(String name, java.util.function.Function<T, String> value) {
        TableColumn<T, String> column = column(name, value);
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : Ui.pill(item));
            }
        });
        return column;
    }

    private <T> TableColumn<T, Double> progressColumn(String name, java.util.function.Function<T, Double> value) {
        TableColumn<T, Double> column = new TableColumn<>(name);
        column.setCellValueFactory(data -> new javafx.beans.property.ReadOnlyObjectWrapper<>(
                value.apply(data.getValue())));
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                ProgressBar bar = new ProgressBar(item);
                bar.getStyleClass().add("slim-progress");
                if (item >= 1) {
                    bar.getStyleClass().add("complete");
                }
                bar.setPrefWidth(70);
                bar.setMinWidth(40);
                Label percent = Ui.label(Math.round(item * 100) + "%", "progress-value");
                percent.setMinWidth(Region.USE_PREF_SIZE);
                HBox box = new HBox(8, bar, percent);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });
        return column;
    }

    private void renderTaskBoard(List<TaskResponse> tasks) {
        currentTasks = new ArrayList<>(tasks);
        taskBoard.getChildren().clear();
        taskCards.clear();
        if (selectedTask != null && tasks.stream().noneMatch(task -> task.id().equals(selectedTask.id()))) {
            selectedTask = null;
        }
        String[][] lanes = {
                {"PENDING", "Pending", "slate"},
                {"IN_PROGRESS", "In progress", "amber"},
                {"COMPLETED", "Completed", "blue"},
                {"SUBMITTED", "Submitted", "violet"},
                {"APPROVED", "Approved", "green"}};
        for (String[] lane : lanes) {
            List<TaskResponse> items = tasks.stream().filter(task -> lane[0].equals(task.status())).toList();
            VBox cards = new VBox(10);
            items.forEach(task -> cards.getChildren().add(taskCard(task)));
            Button add = null;
            if ("PENDING".equals(lane[0])) {
                add = Ui.button("Add new task", Ui.Icon.PLUS, "add-card");
                add.setMaxWidth(Double.MAX_VALUE);
                add.setOnAction(e -> addTask());
            }
            if (items.isEmpty()) {
                Label empty = Ui.label("No tasks", "muted");
                empty.setMaxWidth(Double.MAX_VALUE);
                empty.setAlignment(Pos.CENTER);
                empty.setPadding(new Insets(14, 0, 14, 0));
                cards.getChildren().add(empty);
            }
            VBox column = boardColumn(lane[1], lane[2], items.size(), add, cards);
            column.setPrefWidth(240);
            column.setMinWidth(230);
            taskBoard.getChildren().add(column);
        }
    }

    private VBox taskCard(TaskResponse task) {
        Label title = Ui.label(task.title(), "task-title");
        title.setWrapText(true);
        VBox card = new VBox(8);
        HBox tags = new HBox(6, Ui.pill("Weight " + formatNumber(task.weight()), "slate"));
        if (task.milestone()) {
            tags.getChildren().add(Ui.pill("Milestone", "violet"));
        }
        if (task.blockedByTaskId() != null) {
            tags.getChildren().add(Ui.pill("Blocked", "rose"));
        }
        card.getChildren().addAll(tags, title);
        if (task.description() != null && !task.description().isBlank()) {
            Label description = Ui.label(task.description(), "task-desc");
            description.setWrapText(true);
            card.getChildren().add(description);
        }
        card.getChildren().add(Ui.progress(task.progressPercent() / 100.0, "Progress"));
        HBox due = new HBox(6, Ui.icon(Ui.Icon.CALENDAR, 14),
                Ui.label(task.dueAt() == null ? "No due date" : SHORT_DATE.format(task.dueAt()), "muted"));
        due.setAlignment(Pos.CENTER_LEFT);
        HBox footer = new HBox(8, due, Ui.spacer(), Ui.label(formatHours(task.estimatedHours()), "muted"));
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("task-footer");
        card.getChildren().add(footer);
        card.getStyleClass().add("task-card");
        if (selectedTask != null && selectedTask.id().equals(task.id())) {
            card.getStyleClass().add("selected");
            selectedTask = task;
        }
        Runnable select = () -> {
            selectedTask = task;
            taskCards.forEach((id, node) -> node.getStyleClass().remove("selected"));
            card.getStyleClass().add("selected");
        };
        card.setOnMouseClicked(e -> {
            select.run();
            if (e.getClickCount() == 2) {
                updateSelectedTask();
            }
        });
        MenuItem progressItem = new MenuItem("Update progress");
        progressItem.setOnAction(e -> updateSelectedTask());
        MenuItem editItem = new MenuItem("Edit");
        editItem.setOnAction(e -> editSelectedTask());
        MenuItem submitItem = new MenuItem("Submit file...");
        submitItem.setOnAction(e -> submitSelectedTask());
        submitItem.setVisible(isStudent());
        MenuItem deleteItem = new MenuItem("Delete");
        deleteItem.setOnAction(e -> deleteSelectedTask());
        ContextMenu menu = new ContextMenu(progressItem, editItem, submitItem, new SeparatorMenuItem(), deleteItem);
        card.setOnContextMenuRequested(e -> {
            select.run();
            menu.show(card, e.getScreenX(), e.getScreenY());
        });
        taskCards.put(task.id(), card);
        return card;
    }

    /** Accepts either a 0..1 ratio or a 0..100 percentage. */
    private static double fraction(BigDecimal value) {
        if (value == null) {
            return 0;
        }
        double raw = value.doubleValue();
        double ratio = raw > 1 ? raw / 100.0 : raw;
        return Math.max(0, Math.min(1, ratio));
    }

    private ComboBox<ActivityResponse> projectCombo() {
        ComboBox<ActivityResponse> combo = new ComboBox<>();
        combo.setPromptText("Select a project");
        combo.setPrefWidth(280);
        combo.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ActivityResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.title());
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(ActivityResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Select a project" : item.title());
            }
        });
        return combo;
    }

    private static String humanSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return Math.round(bytes / 102.4) / 10.0 + " KB";
        }
        return Math.round(bytes / (1024 * 102.4)) / 10.0 + " MB";
    }

    private String notificationIcon(String type) {
        String value = type == null ? "" : type.toUpperCase(Locale.ROOT);
        if (value.contains("DEADLINE") || value.contains("DUE")) {
            return Ui.Icon.CLOCK;
        }
        if (value.contains("SUBMISSION") || value.contains("REVIEW")) {
            return Ui.Icon.REVIEW;
        }
        if (value.contains("GROUP") || value.contains("TASK")) {
            return Ui.Icon.USERS;
        }
        if (value.contains("QUIZ") || value.contains("EXAM")) {
            return Ui.Icon.CAP;
        }
        if (value.contains("ACTIVITY")) {
            return Ui.Icon.TASKS;
        }
        return Ui.Icon.BELL;
    }

    private String notificationTone(String type) {
        String value = type == null ? "" : type.toUpperCase(Locale.ROOT);
        if (value.contains("DEADLINE") || value.contains("DUE") || value.contains("RISK")) {
            return "rose";
        }
        if (value.contains("SUBMISSION") || value.contains("REVIEW")) {
            return "blue";
        }
        if (value.contains("GROUP") || value.contains("TASK")) {
            return "teal";
        }
        if (value.contains("QUIZ") || value.contains("EXAM")) {
            return "amber";
        }
        return "violet";
    }

    private ListCell<Integer> daysCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item + " days");
            }
        };
    }

    private void renderSchedule(StudyPlanResponse plan) {
        scheduleSummary.setText(formatHours(plan.totalPlannedHours()) + " of " + formatHours(plan.totalRequiredHours()));
        double required = plan.totalRequiredHours() == null ? 0 : plan.totalRequiredHours().doubleValue();
        double planned = plan.totalPlannedHours() == null ? 0 : plan.totalPlannedHours().doubleValue();
        scheduleCoverage.setProgress(required <= 0 ? 1 : Math.min(1, planned / required));
        scheduleStatus.setText("Starting " + plan.startDate() + " · " + plan.daysRequested() + " days"
                + (moduleFilter != null && moduleFilter.getValue() != null && moduleFilter.getValue().id() != null
                ? " · module " + moduleFilter.getValue().code() : ""));

        scheduleCollisions.getChildren().clear();
        if (!plan.collisions().isEmpty()) {
            String collisions = plan.collisions().stream().map(this::describeCollision)
                    .collect(Collectors.joining(" · "));
            Label text = Ui.label(collisions);
            text.setWrapText(true);
            HBox.setHgrow(text, Priority.ALWAYS);
            HBox banner = new HBox(10, Ui.icon(Ui.Icon.ALERT, 18),
                    Ui.label(plan.collisions().size() + (plan.collisions().size() == 1 ? " item doesn't fit:" : " items don't fit:"), "banner-strong"), text);
            ((Label) banner.getChildren().get(1)).setMinWidth(Region.USE_PREF_SIZE);
            banner.setAlignment(Pos.CENTER_LEFT);
            banner.getStyleClass().addAll("banner", "warn");
            scheduleCollisions.getChildren().add(banner);
        }

        scheduleDays.getChildren().clear();
        if (plan.days().isEmpty()) {
            scheduleDays.getChildren().add(Ui.emptyState(Ui.Icon.CLOCK, "No study plan available",
                    "There is no remaining workload in this horizon."));
            return;
        }
        LocalDate today = LocalDate.now();
        for (StudyDay day : plan.days()) {
            Label dayName = Ui.label(day.date().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                    .toUpperCase(Locale.ROOT) + (day.date().equals(today) ? " · TODAY" : ""), "day-name");
            Label dayNumber = Ui.label(day.date().getDayOfMonth() + " "
                    + day.date().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH), "day-number");
            double capacity = day.capacityHours() == null ? 0 : day.capacityHours().doubleValue();
            double used = day.plannedHours() == null ? 0 : day.plannedHours().doubleValue();
            VBox load = Ui.progress(capacity <= 0 ? 0 : used / capacity,
                    formatHours(day.plannedHours()) + " / " + formatHours(day.capacityHours()));
            VBox items = new VBox(6);
            if (day.items().isEmpty()) {
                items.getChildren().add(Ui.label("Free day", "muted"));
            }
            for (StudyPlanItem item : day.items()) {
                Label title = Ui.label(item.title(), "strong");
                title.setWrapText(true);
                VBox chip = new VBox(2, title, Ui.label((item.moduleCode() == null ? "" : item.moduleCode() + " · ")
                        + formatHours(item.hours()), "muted"));
                chip.getStyleClass().add("chip");
                chip.setCursor(javafx.scene.Cursor.HAND);
                chip.setOnMouseClicked(e -> openActivity(item.activityId(), item.title()));
                items.getChildren().add(chip);
            }
            VBox card = new VBox(10, new VBox(2, dayName, dayNumber), load, items);
            card.getStyleClass().add("day-card");
            if (day.date().equals(today)) {
                card.setStyle("-fx-border-color: -uf-accent;");
            }
            scheduleDays.getChildren().add(card);
        }
    }

    GridPane bentoGrid(int rows) {
        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(18);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 3);
            column.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(column);
        }
        for (int i = 0; i < rows; i++) {
            RowConstraints row = new RowConstraints();
            row.setMinHeight(250);
            row.setVgrow(Priority.NEVER);
            grid.getRowConstraints().add(row);
        }
        return grid;
    }

    VBox listTile(String title, VBox list, Node... trailing) {
        HBox header = new HBox(8, Ui.label(title, "bento-title"), Ui.spacer());
        header.getChildren().addAll(trailing);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox tile = Bento.tile(null, null);
        tile.setSpacing(14);
        tile.getChildren().addAll(header, list);
        return tile;
    }

    private static double hours(BigDecimal value) {
        return value == null ? 0 : value.doubleValue();
    }

    private static String oneDecimal(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        return rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
    }

    private void renderDashboardBento(PlannerDashboardResponse dashboard) {
        dashboardBento.getChildren().clear();
        if (dashboard == null) {
            for (int i = 0; i < 6; i++) {
                VBox tile = Bento.tile(null, null);
                tile.getChildren().add(Ui.label("Loading...", "muted"));
                dashboardBento.add(tile, i % 3, i / 3);
            }
            return;
        }

        Map<UUID, WorkloadItem> unique = new java.util.LinkedHashMap<>();
        java.util.Set<UUID> overdueIds = new java.util.HashSet<>();
        dashboard.overdue().forEach(item -> {
            unique.putIfAbsent(item.activityId(), item);
            overdueIds.add(item.activityId());
        });
        dashboard.upcoming().forEach(item -> unique.putIfAbsent(item.activityId(), item));
        dashboard.todayPlan().forEach(item -> unique.putIfAbsent(item.activityId(), item));
        List<WorkloadItem> all = new ArrayList<>(unique.values());
        double remaining = all.stream().mapToDouble(item -> hours(item.remainingHours())).sum();
        double estimated = all.stream().mapToDouble(item -> hours(item.estimatedHours())).sum();

        // 1 · Remaining workload: one big number
        VBox workload = Bento.tile("Remaining workload", all.size() + (all.size() == 1 ? " open activity" : " open activities"));
        workload.getChildren().addAll(Ui.spacer(), Bento.hero(oneDecimal(remaining), "h"),
                Bento.trend(dashboard.highWorkload()
                        ? "Heavy load · " + formatNumber(dashboard.recommendedDailyHours()) + " h/day needed"
                        : formatNumber(dashboard.recommendedDailyHours()) + " h/day keeps you on track",
                        !dashboard.highWorkload()));

        // 2 · Next deadline: tag, module, title, status badge
        WorkloadItem next = dashboard.upcoming().stream()
                .filter(item -> item.dueAt() != null)
                .min(java.util.Comparator.comparing(WorkloadItem::dueAt))
                .orElse(dashboard.overdue().isEmpty() ? null : dashboard.overdue().get(0));
        VBox deadline = Bento.tile(null, null);
        if (next == null) {
            deadline.getChildren().addAll(Bento.tag("All clear", true), Ui.spacer(),
                    Ui.label("No deadlines ahead", "bento-big-title"),
                    Ui.label("New activities will show up here.", "bento-sub"));
        } else {
            boolean late = overdueIds.contains(next.activityId());
            Label title = Ui.label(next.title(), "bento-big-title");
            title.setWrapText(true);
            Label module = Ui.label("Next deadline · " + (next.moduleCode() == null ? "No module" : next.moduleCode()),
                    "bento-sub");
            HBox badge = late
                    ? Bento.badge(Ui.Icon.ALERT, "OVERDUE · " + Ui.relative(next.dueAt()).toUpperCase(Locale.ROOT), "rose")
                    : next.daysUntilDue() <= 2
                    ? Bento.badge(Ui.Icon.CLOCK, "DUE " + Ui.relative(next.dueAt()).toUpperCase(Locale.ROOT), "amber")
                    : Bento.badge(Ui.Icon.CALENDAR, "DUE " + SHORT_DATE.format(next.dueAt()).toUpperCase(Locale.ROOT), "violet");
            HBox top = new HBox(Bento.tag(Ui.humanize(next.type()), true), Ui.spacer(),
                    Ui.label(formatHours(next.remainingHours()) + " left", "bento-sub"));
            top.setAlignment(Pos.CENTER_LEFT);
            deadline.getChildren().addAll(top, new Region() {{ setMinHeight(14); }}, module, title, Ui.spacer(), badge);
            deadline.getStyleClass().add("clickable");
            WorkloadItem target = next;
            deadline.setOnMouseClicked(e -> openActivity(target.activityId(), target.title()));
            Tooltip.install(deadline, new Tooltip("Open " + next.title()));
        }

        // 3 · Done / on schedule rings
        double done = estimated <= 0 ? 0 : Math.max(0, 1 - remaining / estimated);
        double onSchedule = all.isEmpty() ? 1 : (all.size() - overdueIds.size()) / (double) all.size();
        HBox headline = new HBox(28,
                new VBox(0, Ui.label(Math.round(done * 100) + "%", "bento-stat"), Ui.label("Of open work done", "bento-stat-label")),
                new VBox(0, Ui.label(Math.round(onSchedule * 100) + "%", "bento-stat"), Ui.label("On schedule", "bento-stat-label")));
        VBox callout = new VBox(1, Bento.legend("#6d5ae6", "Hours done"),
                Ui.label(oneDecimal(estimated - remaining) + " / " + oneDecimal(estimated) + " h", "muted"));
        callout.getStyleClass().add("ring-callout");
        callout.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane ring = Bento.rings(150, List.of(new Bento.Ring(done, "#6d5ae6"),
                new Bento.Ring(onSchedule, "#22c55e")), null);
        StackPane ringArea = new StackPane(ring, callout);
        StackPane.setAlignment(callout, Pos.CENTER_RIGHT);
        ringArea.setPadding(new Insets(8, 0, 0, 0));
        VBox rings = Bento.tile(null, null);
        rings.setSpacing(10);
        rings.getChildren().addAll(headline, ringArea);

        // 4 · Hours due this week (bars per day, late bucket first)
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        double late = dashboard.overdue().stream().mapToDouble(item -> hours(item.remainingHours())).sum();
        double[] perDay = new double[7];
        for (WorkloadItem item : all) {
            if (overdueIds.contains(item.activityId()) || item.dueAt() == null) {
                continue;
            }
            long offset = java.time.temporal.ChronoUnit.DAYS.between(today,
                    item.dueAt().atZone(ZoneOffset.UTC).toLocalDate());
            if (offset >= 0 && offset < 7) {
                perDay[(int) offset] += hours(item.remainingHours());
            }
        }
        double week = java.util.Arrays.stream(perDay).sum();
        int peak = 0;
        for (int i = 1; i < 7; i++) {
            if (perDay[i] > perDay[peak]) {
                peak = i;
            }
        }
        List<Bento.Bar> bars = new ArrayList<>();
        if (late > 0) {
            bars.add(new Bento.Bar("Late", late, oneDecimal(late) + " h overdue", false, true));
        }
        for (int i = 0; i < 7; i++) {
            LocalDate day = today.plusDays(i);
            String label = i == 0 ? "Today" : day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            bars.add(new Bento.Bar(label, perDay[i], LONG_DAY.format(day) + " · " + oneDecimal(perDay[i]) + " h due",
                    perDay[peak] > 0 && i == peak, false));
        }
        VBox weekTile = Bento.tile("Due in the next 7 days", null);
        String weekText = oneDecimal(week);
        int dot = weekText.indexOf('.');
        HBox weekHero = Bento.hero(dot < 0 ? weekText : weekText.substring(0, dot),
                (dot < 0 ? "" : weekText.substring(dot)) + " h");
        weekHero.getChildren().get(0).getStyleClass().add("medium");
        weekTile.getChildren().addAll(weekHero, Ui.spacer(), Bento.bars(bars, 92));

        // 5 · Completion by module
        boolean singleModule = all.stream().map(WorkloadItem::moduleCode).distinct().count() < 2;
        Map<String, double[]> byModule = new java.util.LinkedHashMap<>();
        for (WorkloadItem item : all) {
            String key = singleModule ? Ui.humanize(item.type())
                    : item.moduleCode() == null ? "Other" : item.moduleCode();
            double[] totals = byModule.computeIfAbsent(key, k -> new double[2]);
            totals[0] += hours(item.estimatedHours());
            totals[1] += hours(item.remainingHours());
        }
        String[] colors = {"#6d5ae6", "#38a8e8", "#14b8a6", "#f59e0b", "#f43f5e"};
        VBox modulesTile = Bento.tile(singleModule ? "Progress by type" : "Progress by module",
                singleModule && !all.isEmpty() && all.get(0).moduleCode() != null
                        ? all.get(0).moduleCode() + " · open work" : "Open work");
        modulesTile.getChildren().add(Ui.spacer());
        int index = 0;
        for (Map.Entry<String, double[]> entry : byModule.entrySet()) {
            if (index == 4) {
                break;
            }
            double[] totals = entry.getValue();
            double fraction = totals[0] <= 0 ? 0 : 1 - totals[1] / totals[0];
            modulesTile.getChildren().add(Bento.progressRow(new Bento.Row(entry.getKey(), fraction, colors[index % colors.length])));
            index++;
        }
        if (byModule.isEmpty()) {
            modulesTile.getChildren().add(Ui.label("No open work", "bento-sub"));
        }

        // 6 · Share of the workload due this week (single orange ring)
        double weekShare = remaining <= 0 ? 0 : Math.min(1, (week + late) / remaining);
        VBox center = new VBox(0, Ui.label(oneDecimal(week + late) + " h", "ring-center-value"),
                Ui.label("due this week", "muted"));
        center.setAlignment(Pos.CENTER);
        StackPane loadRing = Bento.rings(150, List.of(new Bento.Ring(weekShare, "#f59e0b")), center);
        HBox legend = new HBox(16, Bento.legend("#f59e0b", "This week: " + oneDecimal(week + late) + " h"),
                Bento.legend("#e5e7eb", "Later: " + oneDecimal(Math.max(0, remaining - week - late)) + " h"));
        legend.setAlignment(Pos.CENTER);
        VBox loadTile = Bento.tile("Weekly pressure", null);
        loadTile.setAlignment(Pos.TOP_LEFT);
        StackPane ringBox = new StackPane(loadRing);
        VBox.setVgrow(ringBox, Priority.ALWAYS);
        loadTile.getChildren().addAll(ringBox, legend);

        dashboardBento.add(workload, 0, 0);
        dashboardBento.add(deadline, 1, 0);
        dashboardBento.add(rings, 2, 0);
        dashboardBento.add(weekTile, 0, 1);
        dashboardBento.add(modulesTile, 1, 1);
        dashboardBento.add(loadTile, 2, 1);
    }

    private void renderTeacherBento() {
        teacherBento.getChildren().clear();
        ClassOverviewResponse overview = lastOverview;
        List<SubmissionQueueItem> queue = lastQueue;
        String project = teacherProjectFilter.getValue() == null ? "No project" : teacherProjectFilter.getValue().title();

        // 1 · Groups: big number + risk trend
        VBox groupsTile = Bento.tile("Groups", project);
        if (overview == null) {
            groupsTile.getChildren().addAll(Ui.spacer(), Ui.label("Loading...", "muted"));
        } else {
            int atRisk = overview.atRisk().size();
            groupsTile.getChildren().addAll(Ui.spacer(), Bento.hero(String.valueOf(overview.groups().size()), null),
                    atRisk > 0 ? Bento.trend(atRisk + (atRisk == 1 ? " group at risk" : " groups at risk"), false)
                            : Bento.trend("Every group on track", true));
        }

        // 2 · Review queue: waiting groups as avatars + "review next"
        VBox queueTile = Bento.tile(null, null);
        if (queue == null) {
            queueTile.getChildren().addAll(Bento.tag("To review", true), Ui.spacer(), Ui.label("Loading...", "muted"));
        } else {
            List<SubmissionQueueItem> waiting = queue.stream()
                    .filter(item -> List.of("SUBMITTED", "RESUBMITTED", "UNDER_REVIEW").contains(item.status()))
                    .sorted(java.util.Comparator.comparing(SubmissionQueueItem::submittedAt,
                            java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
                    .toList();
            Label title = Ui.label(waiting.isEmpty() ? "Queue is clear"
                    : waiting.size() + (waiting.size() == 1 ? " submission waiting" : " submissions waiting"),
                    "bento-big-title");
            Button next = Ui.button("Review next", null, "bento-link");
            next.setDisable(waiting.isEmpty());
            next.setOnAction(e -> {
                SubmissionQueueItem first = waiting.get(0);
                reviewQueueTable.getItems().stream()
                        .filter(item -> item.submissionId().equals(first.submissionId()))
                        .findFirst()
                        .ifPresent(item -> {
                            reviewQueueTable.getSelectionModel().select(item);
                            reviewQueueTable.scrollTo(item);
                        });
            });
            HBox footer = new HBox(10, Bento.avatars(waiting.stream().map(SubmissionQueueItem::groupName)
                    .distinct().toList(), 4), Ui.spacer(), next);
            footer.setAlignment(Pos.CENTER_LEFT);
            HBox badge = waiting.isEmpty() || waiting.get(0).submittedAt() == null
                    ? Bento.badge(Ui.Icon.CHECK, "NOTHING PENDING", "green")
                    : Bento.badge(Ui.Icon.CLOCK, "OLDEST " + Ui.relative(waiting.get(0).submittedAt()).toUpperCase(Locale.ROOT), "amber");
            queueTile.getChildren().addAll(Bento.tag("Review queue", true), new Region() {{ setMinHeight(12); }},
                    Ui.label(queue.size() + " submissions in total", "bento-sub"), title, badge, Ui.spacer(), footer);
        }

        // 3 · Progress vs approved rings
        VBox ringsTile = Bento.tile(null, null);
        ringsTile.setSpacing(10);
        if (overview == null || overview.groups().isEmpty()) {
            ringsTile.getChildren().addAll(Ui.label("Class progress", "bento-title"), Ui.spacer(),
                    Ui.label(overview == null ? "Loading..." : "No groups yet", "muted"));
        } else {
            double progress = overview.groups().stream().mapToDouble(group -> fraction(group.studentProgress())).average().orElse(0);
            double approved = overview.groups().stream().mapToDouble(group -> fraction(group.approvedProgress())).average().orElse(0);
            HBox headline = new HBox(28,
                    new VBox(0, Ui.label(Math.round(progress * 100) + "%", "bento-stat"), Ui.label("Avg. progress", "bento-stat-label")),
                    new VBox(0, Ui.label(Math.round(approved * 100) + "%", "bento-stat"), Ui.label("Approved", "bento-stat-label")));
            VBox callout = new VBox(1, Bento.legend("#22c55e", "Approved"),
                    Ui.label("teacher-validated work", "muted"));
            callout.getStyleClass().add("ring-callout");
            callout.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            StackPane ringArea = new StackPane(Bento.rings(150, List.of(new Bento.Ring(progress, "#6d5ae6"),
                    new Bento.Ring(approved, "#22c55e")), null), callout);
            StackPane.setAlignment(callout, Pos.CENTER_RIGHT);
            ringsTile.getChildren().addAll(headline, ringArea);
        }

        // 4 · Progress by group (bars, spans two columns)
        VBox barsTile = Bento.tile("Progress by group", null);
        if (overview == null || overview.groups().isEmpty()) {
            barsTile.getChildren().addAll(Ui.spacer(), Ui.label(overview == null ? "Loading..." : "No groups yet", "muted"));
        } else {
            double average = overview.groups().stream().mapToDouble(group -> fraction(group.studentProgress())).average().orElse(0);
            GroupOverviewResponse best = overview.groups().stream()
                    .max(java.util.Comparator.comparingDouble(group -> fraction(group.studentProgress()))).orElseThrow();
            List<Bento.Bar> bars = overview.groups().stream().map(group -> {
                String[] words = group.name().trim().split("\\s+");
                String label = words[words.length - 1];
                return new Bento.Bar(label.length() > 6 ? label.substring(0, 6) : label,
                        fraction(group.studentProgress()) * 100,
                        group.name() + " · " + Math.round(fraction(group.studentProgress()) * 100) + "%"
                                + (group.atRisk() ? " · at risk" : "") + " · " + group.overdueTasks() + " overdue tasks",
                        group == best, group.atRisk());
            }).toList();
            HBox hero = Bento.hero(String.valueOf(Math.round(average * 100)), "% class average");
            hero.getChildren().get(0).getStyleClass().add("medium");
            HBox legend = new HBox(16, Bento.legend("#6d5ae6", "Leading group"), Bento.legend("#fecdd3", "At risk"),
                    Bento.legend("#dcd8f6", "On track"));
            HBox top = new HBox(hero, Ui.spacer(), legend);
            top.setAlignment(Pos.CENTER_LEFT);
            barsTile.getChildren().addAll(top, Ui.spacer(), Bento.bars(bars, 100));
        }

        // 5 · Inactive students ring
        VBox inactiveTile = Bento.tile("Inactive students", null);
        if (overview == null) {
            inactiveTile.getChildren().addAll(Ui.spacer(), Ui.label("Loading...", "muted"));
        } else {
            int inactive = overview.inactiveStudents().size();
            int students = overview.groups().stream().mapToInt(GroupOverviewResponse::memberCount).sum();
            long maxDays = overview.inactiveStudents().stream().mapToLong(InactiveStudentResponse::daysInactive).max().orElse(0);
            double share = students <= 0 ? 0 : Math.min(1, inactive / (double) Math.max(students, inactive));
            VBox center = new VBox(0, Ui.label(String.valueOf(inactive), "ring-center-value"), Ui.label("inactive", "muted"));
            center.setAlignment(Pos.CENTER);
            StackPane ringBox = new StackPane(Bento.rings(140, List.of(new Bento.Ring(share, "#f59e0b")), center));
            VBox.setVgrow(ringBox, Priority.ALWAYS);
            HBox legend = new HBox(14, Bento.legend("#f59e0b", "Idle: " + inactive),
                    Bento.legend("#e5e7eb", "Active: " + Math.max(0, students - inactive)));
            legend.setAlignment(Pos.CENTER);
            inactiveTile.getChildren().addAll(Ui.label(inactive == 0 ? "Everyone is active"
                    : maxDays >= 999 ? "No recorded activity yet" : "Longest idle: " + maxDays + " days",
                    "bento-sub"), ringBox, legend);
        }

        teacherBento.add(groupsTile, 0, 0);
        teacherBento.add(queueTile, 1, 0);
        teacherBento.add(ringsTile, 2, 0);
        teacherBento.add(barsTile, 0, 1, 2, 1);
        teacherBento.add(inactiveTile, 2, 1);
    }

    private static BigDecimal parseDecimal(String text) {
        try {
            return text == null || text.isBlank() ? null : new BigDecimal(text.trim().replace(',', '.'));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private TaskResponse requireSelectedTask() {
        if (selectedTask == null) {
            toast("Select a task on the board first", true);
        }
        return selectedTask;
    }

    private void editSelectedTask() {
        TaskResponse task = requireSelectedTask();
        if (task == null) {
            return;
        }
        TextField title = new TextField(task.title());
        TextArea description = new TextArea(task.description() == null ? "" : task.description());
        description.setPrefRowCount(3);
        description.setWrapText(true);
        TextField weight = new TextField(formatNumber(task.weight()));
        TextField estimate = new TextField(task.estimatedHours() == null ? "" : formatNumber(task.estimatedHours()));
        DatePicker due = new DatePicker(task.dueAt() == null ? null : task.dueAt().atZone(ZoneOffset.UTC).toLocalDate());
        Label hint = Ui.label("In an active group, changing one weight alone breaks the 100 total; "
                + "edit titles, dates and estimates freely.", "muted");
        hint.setWrapText(true);

        GridPane form = new GridPane();
        ColumnConstraints labelColumn = new ColumnConstraints(90);
        ColumnConstraints fieldColumn = new ColumnConstraints();
        fieldColumn.setHgrow(Priority.ALWAYS);
        form.getColumnConstraints().addAll(labelColumn, fieldColumn);
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, Ui.label("Title", "form-label"), title);
        form.addRow(1, Ui.label("Description", "form-label"), description);
        form.addRow(2, Ui.label("Weight", "form-label"), weight);
        form.addRow(3, Ui.label("Estimate (h)", "form-label"), estimate);
        form.addRow(4, Ui.label("Due date", "form-label"), due);
        form.add(hint, 1, 5);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit task");
        dialog.setHeaderText("Edit “" + task.title() + "”");
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(500);
        ButtonType save = new ButtonType("Save changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, save);
        dialog.getDialogPane().lookupButton(save).disableProperty().bind(title.textProperty().isEmpty());
        if (dialog.showAndWait().filter(save::equals).isEmpty()) {
            return;
        }
        BigDecimal newWeight = parseDecimal(weight.getText());
        BigDecimal newEstimate = estimate.getText().isBlank() ? task.estimatedHours() : parseDecimal(estimate.getText());
        if (newWeight == null || newEstimate == null) {
            showError("Weight and estimate must be numbers.");
            return;
        }
        Instant dueAt = due.getValue() == null ? null : due.getValue().atTime(23, 59).toInstant(ZoneOffset.UTC);
        TaskRequest request = new TaskRequest(title.getText().trim(),
                description.getText().isBlank() ? null : description.getText().trim(),
                task.assigneeMemberId(), task.status(), task.progressPercent(), newWeight, newEstimate,
                dueAt, task.milestone(), task.blockedByTaskId(), task.version());
        sendAsync(() -> authRequest("/api/v1/tasks/" + task.id()).PUT(jsonBody(request)).build(),
                new TypeReference<TaskResponse>() {
                },
                updated -> {
                    selectedTask = updated;
                    if (selectedGroupId != null) {
                        loadGroupDetailById(selectedGroupId);
                    }
                    toast("Task saved", false);
                },
                this::showError);
    }

    private void deleteSelectedTask() {
        TaskResponse task = requireSelectedTask();
        if (task == null) {
            return;
        }
        GroupResponse group = groupTable.getSelectionModel().getSelectedItem();
        if (group != null && "ACTIVE".equals(group.status()) && task.weight() != null && task.weight().signum() > 0) {
            showInfo("Task can't be deleted", "“" + task.title() + "” carries " + formatNumber(task.weight())
                    + "% of the weight, and an active group's weights must always total 100. "
                    + "Only tasks of groups that are still forming can be removed.");
            return;
        }
        if (!confirm("Delete task", "Delete “" + task.title() + "”?",
                "This permanently removes the task and cannot be undone."
                        + (task.weight() != null && task.weight().signum() > 0
                        ? "\nIn an active group, only tasks with weight 0 can be deleted without rebalancing." : ""),
                "Delete")) {
            return;
        }
        sendWithRetry(() -> authRequest("/api/v1/tasks/" + task.id()).DELETE().build())
                .whenComplete((response, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        showError(describe(error));
                        return;
                    }
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        showError(extractErrorMessage(response));
                        return;
                    }
                    selectedTask = null;
                    if (selectedGroupId != null) {
                        loadGroupDetailById(selectedGroupId);
                    }
                    toast("Task deleted", false);
                }));
    }

    private void submitSelectedTask() {
        TaskResponse task = requireSelectedTask();
        if (task == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Submit a deliverable for " + task.title());
        File file = chooser.showOpenDialog(primaryStage);
        if (file == null) {
            return;
        }
        TextInputDialog notesDialog = new TextInputDialog();
        notesDialog.setTitle("Submit deliverable");
        notesDialog.setHeaderText("Notes for the reviewer (optional)");
        Optional<String> notes = notesDialog.showAndWait();
        if (notes.isEmpty()) {
            return;
        }
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(file.toPath());
        } catch (IOException exception) {
            showError("Could not read file: " + exception.getMessage());
            return;
        }
        String contentType;
        try {
            contentType = Optional.ofNullable(Files.probeContentType(file.toPath())).orElse("application/octet-stream");
        } catch (IOException exception) {
            contentType = "application/octet-stream";
        }
        String type = contentType;
        Map<String, String> fields = notes.get().isBlank() ? Map.of() : Map.of("notes", notes.get().trim());
        sendAsync(() -> multipartRequest("/api/v1/tasks/" + task.id() + "/submissions", file.getName(), type, bytes, fields),
                new TypeReference<Map<String, Object>>() {
                },
                submission -> {
                    toast("Submitted " + file.getName(), false);
                    if (selectedGroupId != null) {
                        loadGroupDetailById(selectedGroupId);
                    }
                },
                this::showError);
    }

    private HttpRequest multipartRequest(String path, String fileName, String contentType, byte[] bytes,
                                         Map<String, String> fields) {
        String boundary = "----UniFlowBoundary" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        try {
            for (Map.Entry<String, String> field : fields.entrySet()) {
                body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + field.getKey()
                        + "\"\r\n\r\n" + field.getValue() + "\r\n").getBytes(StandardCharsets.UTF_8));
            }
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\""
                    + fileName.replace("\"", "") + "\"\r\nContent-Type: " + contentType + "\r\n\r\n")
                    .getBytes(StandardCharsets.UTF_8));
            body.write(bytes);
            body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not build upload request", exception);
        }
        return HttpRequest.newBuilder(URI.create(API_BASE + path))
                .header("Authorization", "Bearer " + currentTokens.accessToken())
                .setHeader("Content-Type", "multipart/form-data; boundary=" + boundary)
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build();
    }

    /** OK/Cancel confirmation; returns true only when the user confirms. */
    boolean confirm(String title, String header, String content, String confirmText) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        ButtonType ok = new ButtonType(confirmText, ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(ButtonType.CANCEL, ok);
        alert.setGraphic(Ui.iconTile(Ui.Icon.ALERT, "rose"));
        return alert.showAndWait().filter(ok::equals).isPresent();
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
