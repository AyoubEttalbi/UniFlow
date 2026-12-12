package com.uniflow.desktop;

import com.fasterxml.jackson.core.type.TypeReference;
import com.uniflow.shared.dto.AcademicYearResponse;
import com.uniflow.shared.dto.AdminUserResponse;
import com.uniflow.shared.dto.AuditLogResponse;
import com.uniflow.shared.dto.CreateAcademicYearRequest;
import com.uniflow.shared.dto.CreateModuleRequest;
import com.uniflow.shared.dto.CreateSemesterRequest;
import com.uniflow.shared.dto.CreateUserRequest;
import com.uniflow.shared.dto.EnrollStudentRequest;
import com.uniflow.shared.dto.EnrollmentResponse;
import com.uniflow.shared.dto.ModuleResponse;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.SemesterResponse;
import com.uniflow.shared.dto.UpdateUserRequest;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.http.HttpRequest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * The administrator area: overview, users, academic structure, enrollments and the audit log.
 * It reuses the app's request helpers, so token refresh and error handling behave like every other page.
 */
final class AdminPages {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_TIME =
            DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm", Locale.ENGLISH).withZone(ZoneOffset.UTC);
    private static final int USERS_PAGE_SIZE = 15;
    private static final int AUDIT_PAGE_SIZE = 25;

    private final UniFlowDesktopApp app;
    private final UUID selfId;
    private final Map<UUID, String> userNames = new HashMap<>();

    // overview
    private GridPane overviewGrid;
    private VBox recentActivity;

    // users
    private TableView<AdminUserResponse> usersTable;
    private TextField userSearch;
    private String userRole = "";
    private ComboBox<String> userStatus;
    private Label usersCount;
    private Label usersPageLabel;
    private Button usersPrev;
    private Button usersNext;
    private Button toggleStatusButton;
    private Button resetPasswordButton;
    private int usersPage;
    private int usersTotalPages;
    private final java.util.concurrent.atomic.AtomicLong usersRequest = new java.util.concurrent.atomic.AtomicLong();

    // academic structure
    private ListView<AcademicYearResponse> yearList;
    private ListView<SemesterResponse> semesterList;
    private TableView<ModuleResponse> moduleTable;
    private Button newSemesterButton;
    private Button newModuleButton;
    private Label modulesTitle;

    // enrollments
    private ComboBox<ModuleOption> enrollmentModule;
    private TableView<EnrollmentResponse> enrollmentTable;
    private TextField enrollmentFilter;
    private Label enrollmentCount;
    private List<EnrollmentResponse> enrollments = new ArrayList<>();

    // audit
    private TableView<AuditLogResponse> auditTable;
    private TextField auditFilter;
    private Label auditPageLabel;
    private Button auditPrev;
    private Button auditNext;
    private int auditPage;
    private int auditTotalPages;
    private List<AuditLogResponse> auditRows = new ArrayList<>();

    record ModuleOption(ModuleResponse module, String context) {
    }

    AdminPages(UniFlowDesktopApp app, UUID selfId) {
        this.app = app;
        this.selfId = selfId;
    }

    // ───────────────────────────── shared helpers ─────────────────────────────

    private <T> void get(String path, TypeReference<T> type, Consumer<T> onSuccess) {
        app.sendAsync(() -> app.authRequest(path).GET().build(), type, onSuccess, app::showError);
    }

    private <T> void post(String path, Object body, TypeReference<T> type, Consumer<T> onSuccess) {
        app.sendAsync(() -> app.authRequest(path).POST(app.jsonBody(body)).build(), type, onSuccess, app::showError);
    }

    /** Loads every user of the school (paged), refreshing the id → name map used by other pages. */
    private void loadAllUsers(Consumer<List<AdminUserResponse>> done) {
        loadUsersPage("", "", 0, new ArrayList<>(), done);
    }

    private void loadUsersPage(String role, String extra, int page, List<AdminUserResponse> acc,
                               Consumer<List<AdminUserResponse>> done) {
        get("/api/v1/users?size=100&page=" + page + (role.isEmpty() ? "" : "&role=" + role) + extra,
                new TypeReference<PageResponse<AdminUserResponse>>() {
                },
                result -> {
                    acc.addAll(result.content());
                    result.content().forEach(user -> userNames.put(user.id(), fullName(user)));
                    if (page + 1 < result.totalPages() && page < 50) {
                        loadUsersPage(role, extra, page + 1, acc, done);
                    } else {
                        done.accept(acc);
                    }
                });
    }

    private static String fullName(AdminUserResponse user) {
        return (user.firstName() + " " + user.lastName()).trim();
    }

    private String nameOf(UUID id) {
        if (id == null) {
            return "System";
        }
        return userNames.getOrDefault(id, "User " + id.toString().substring(0, 8));
    }

    private static String primaryRole(AdminUserResponse user) {
        for (String role : List.of("ADMIN", "TEACHER", "STUDENT")) {
            if (user.roles().contains(role)) {
                return role;
            }
        }
        return user.roles().isEmpty() ? "—" : user.roles().iterator().next();
    }

    private static String roleTone(String role) {
        return switch (role) {
            case "ADMIN" -> "rose";
            case "TEACHER" -> "violet";
            case "STUDENT" -> "blue";
            default -> "slate";
        };
    }

    private static String statusTone(String status) {
        return switch (status == null ? "" : status) {
            case "ACTIVE" -> "green";
            case "SUSPENDED" -> "rose";
            default -> "amber";
        };
    }

    private static String actionTone(String action) {
        String value = action == null ? "" : action.toUpperCase(Locale.ROOT);
        if (value.contains("DELETE") || value.contains("REMOV") || value.contains("SUSPEND") || value.contains("DROP")
                || value.contains("ARCHIV") || value.contains("REJECT")) {
            return "rose";
        }
        if (value.contains("CREATE") || value.contains("ENROLL") || value.contains("APPROV") || value.contains("PUBLISH")) {
            return "green";
        }
        if (value.contains("LOGIN")) {
            return "blue";
        }
        if (value.contains("UPDATE") || value.contains("CHANGE") || value.contains("RESET")) {
            return "amber";
        }
        return "violet";
    }

    private static String generatePassword() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            password.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return password.append("!7").toString();
    }

    private static <T> TableColumn<T, T> personColumn(String name, java.util.function.Function<T, String> label,
                                                      java.util.function.Function<T, String> subtitle) {
        TableColumn<T, T> column = new TableColumn<>(name);
        column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                VBox text = new VBox(1, Ui.label(label.apply(item), "strong"));
                if (subtitle != null) {
                    text.getChildren().add(Ui.label(subtitle.apply(item), "muted"));
                }
                text.setAlignment(Pos.CENTER_LEFT);
                HBox box = new HBox(10, Ui.avatar(label.apply(item), 30), text);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });
        column.setPrefWidth(200);
        return column;
    }

    private static <T> TableColumn<T, String> tonedPill(String name, java.util.function.Function<T, String> value,
                                                        java.util.function.Function<String, String> tone) {
        TableColumn<T, String> column = new TableColumn<>(name);
        column.setCellValueFactory(data -> new javafx.beans.property.ReadOnlyStringWrapper(value.apply(data.getValue())));
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : Ui.pill(Ui.humanize(item), tone.apply(item)));
            }
        });
        return column;
    }

    private static <S, T> TableColumn<S, T> width(TableColumn<S, T> column, double width) {
        column.setPrefWidth(width);
        return column;
    }

    private static void keepWidth(Node node) {
        if (node instanceof Region region) {
            region.setMinWidth(Region.USE_PREF_SIZE);
        }
    }

    private static GridPane form() {
        GridPane form = new GridPane();
        ColumnConstraints labels = new ColumnConstraints(110);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        form.getColumnConstraints().addAll(labels, fields);
        form.setHgap(12);
        form.setVgap(10);
        return form;
    }

    private static Dialog<ButtonType> dialog(String title, String header, Node content, ButtonType confirm) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(520);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, confirm);
        return dialog;
    }

    private VBox page(Node... children) {
        VBox content = new VBox(18, children);
        content.getStyleClass().add("page-body");
        ScrollPane scroll = app.scrollPage(content);
        VBox root = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        root.getStyleClass().addAll("page", "bento-page");
        return root;
    }

    // ───────────────────────────── overview ─────────────────────────────

    Node overview() {
        overviewGrid = app.bentoGrid(1);
        recentActivity = new VBox(8);
        recentActivity.getChildren().add(Ui.label("Loading...", "muted"));

        Button newUser = Ui.button("New user", Ui.Icon.PLUS, "primary");
        newUser.setOnAction(e -> createUser());
        Button newModule = Ui.button("Academic structure", Ui.Icon.BOOK, "secondary");
        newModule.setOnAction(e -> app.navigate("Academic"));
        Button enroll = Ui.button("Enroll students", Ui.Icon.LINK, "secondary");
        enroll.setOnAction(e -> app.navigate("Enrollments"));
        Button audit = Ui.button("Audit log", Ui.Icon.REVIEW, "secondary");
        audit.setOnAction(e -> app.navigate("Audit"));
        javafx.scene.layout.FlowPane actions = new javafx.scene.layout.FlowPane(10, 10, newUser, newModule, enroll, audit);
        VBox actionsTile = app.listTile("Quick actions", new VBox(actions));

        Button allActivity = Ui.button("View all", null, "bento-link");
        allActivity.setOnAction(e -> app.navigate("Audit"));
        VBox activityTile = app.listTile("Recent activity", recentActivity, allActivity);
        return page(overviewGrid, actionsTile, activityTile);
    }

    void loadOverview() {
        loadAllUsers(users -> {
            renderOverview(users);
            loadRecentActivity();
        });
    }

    private void renderOverview(List<AdminUserResponse> users) {
        overviewGrid.getChildren().clear();
        List<AdminUserResponse> students = users.stream().filter(u -> "STUDENT".equals(primaryRole(u))).toList();
        List<AdminUserResponse> teachers = users.stream().filter(u -> "TEACHER".equals(primaryRole(u))).toList();
        long inactive = users.stream().filter(u -> !"ACTIVE".equals(u.status())).count();

        VBox studentsTile = Bento.tile("Students", "Accounts in this school");
        long activeStudents = students.stream().filter(u -> "ACTIVE".equals(u.status())).count();
        studentsTile.getChildren().addAll(Ui.spacer(), Bento.hero(String.valueOf(students.size()), null),
                Bento.trend(activeStudents + " active", activeStudents == students.size()));

        VBox teachersTile = Bento.tile("Teachers", teachers.size() + (teachers.size() == 1 ? " teacher" : " teachers"));
        HBox avatars = Bento.avatars(teachers.stream().map(AdminPages::fullName).toList(), 5);
        Button manage = Ui.button("Manage", null, "bento-link");
        manage.setOnAction(e -> {
            app.navigate("Users");
        });
        HBox teacherFooter = new HBox(10, avatars, Ui.spacer(), manage);
        teacherFooter.setAlignment(Pos.CENTER_LEFT);
        teachersTile.getChildren().addAll(Ui.spacer(), Bento.hero(String.valueOf(teachers.size()), null), teacherFooter);

        VBox accountsTile = Bento.tile("Account health", null);
        double activeShare = users.isEmpty() ? 1 : (users.size() - inactive) / (double) users.size();
        VBox center = new VBox(0, Ui.label(Math.round(activeShare * 100) + "%", "ring-center-value"),
                Ui.label("active", "muted"));
        center.setAlignment(Pos.CENTER);
        StackPane ring = new StackPane(Bento.rings(130, List.of(new Bento.Ring(activeShare, "#22c55e")), center));
        VBox.setVgrow(ring, Priority.ALWAYS);
        HBox legend = new HBox(14, Bento.legend("#22c55e", "Active: " + (users.size() - inactive)),
                Bento.legend("#e5e7eb", "Disabled: " + inactive));
        legend.setAlignment(Pos.CENTER);
        accountsTile.getChildren().addAll(ring, legend);

        overviewGrid.add(studentsTile, 0, 0);
        overviewGrid.add(teachersTile, 1, 0);
        overviewGrid.add(accountsTile, 2, 0);
    }

    private void loadRecentActivity() {
        get("/api/v1/audit-logs?page=0&size=8", new TypeReference<PageResponse<AuditLogResponse>>() {
        }, result -> {
            recentActivity.getChildren().clear();
            if (result.content().isEmpty()) {
                recentActivity.getChildren().add(Ui.emptyState(Ui.Icon.REVIEW, "No activity yet", "Actions will be listed here."));
            }
            for (AuditLogResponse log : result.content()) {
                String actor = nameOf(log.actorId());
                Label title = Ui.label(actor, "row-title");
                Label meta = Ui.label(Ui.humanize(log.entityType()) + " · " + Ui.relative(log.createdAt()), "row-meta");
                HBox row = new HBox(12, Ui.avatar(actor, 34), new VBox(2, title, meta), Ui.spacer(),
                        Ui.pill(Ui.humanize(log.action()), actionTone(log.action())));
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("row");
                row.setOnMouseClicked(e -> app.navigate("Audit"));
                recentActivity.getChildren().add(row);
            }
        });
    }

    // ───────────────────────────── users ─────────────────────────────

    Node users() {
        userSearch = new TextField();
        userSearch.setPromptText("Search name or email");
        HBox.setHgrow(userSearch, Priority.ALWAYS);
        javafx.animation.PauseTransition debounce = new javafx.animation.PauseTransition(javafx.util.Duration.millis(300));
        debounce.setOnFinished(e -> loadUsers(0));
        userSearch.textProperty().addListener((observable, oldValue, newValue) -> debounce.playFromStart());
        HBox searchBox = new HBox(4, Ui.icon(Ui.Icon.SEARCH, 16), userSearch);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("search-box");
        searchBox.setPrefWidth(260);

        ToggleGroup roles = new ToggleGroup();
        HBox roleSwitch = new HBox(2);
        roleSwitch.getStyleClass().add("segmented");
        for (String[] option : new String[][]{{"", "All"}, {"STUDENT", "Students"}, {"TEACHER", "Teachers"}, {"ADMIN", "Admins"}}) {
            ToggleButton button = app.segment(option[1], null, roles);
            button.setUserData(option[0]);
            roleSwitch.getChildren().add(button);
            if (option[0].isEmpty()) {
                button.setSelected(true);
            }
        }
        roles.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == null) {
                oldToggle.setSelected(true);
                return;
            }
            userRole = (String) newToggle.getUserData();
            loadUsers(0);
        });

        userStatus = new ComboBox<>(FXCollections.observableArrayList("All statuses", "ACTIVE", "INACTIVE", "SUSPENDED"));
        userStatus.setValue("All statuses");
        userStatus.setOnAction(e -> loadUsers(0));

        Button newUser = Ui.button("New user", Ui.Icon.PLUS, "primary");
        newUser.setOnAction(e -> createUser());
        usersCount = Ui.label("", "muted");
        HBox toolbar = new HBox(10, searchBox, roleSwitch, userStatus, Ui.spacer(), usersCount, newUser);
        toolbar.getChildren().forEach(AdminPages::keepWidth);
        searchBox.setMinWidth(160);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        usersTable = new TableView<>();
        usersTable.setPlaceholder(Ui.emptyState(Ui.Icon.USERS, "No users match", "Try another search or role."));
        usersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        usersTable.getColumns().add(personColumn("Name", AdminPages::fullName, null));
        usersTable.getColumns().add(width(app.column("Email", AdminUserResponse::email), 250));
        usersTable.getColumns().add(tonedPill("Role", AdminPages::primaryRole, AdminPages::roleTone));
        usersTable.getColumns().add(tonedPill("Status", AdminUserResponse::status, AdminPages::statusTone));
        usersTable.getColumns().add(app.column("Last login",
                user -> user.lastLoginAt() == null ? "Never" : Ui.relative(user.lastLoginAt())));
        usersTable.getColumns().add(app.column("Created",
                user -> user.createdAt() == null ? "—" : DAY.format(user.createdAt().atZone(ZoneOffset.UTC))));
        usersTable.setPrefHeight(470);
        usersTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> updateUserActions());
        usersTable.setRowFactory(table -> {
            javafx.scene.control.TableRow<AdminUserResponse> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    resetPassword();
                }
            });
            return row;
        });

        resetPasswordButton = Ui.button("Reset password", Ui.Icon.KEY, "secondary");
        resetPasswordButton.setOnAction(e -> resetPassword());
        toggleStatusButton = Ui.button("Disable", Ui.Icon.CLOSE, "danger");
        toggleStatusButton.setOnAction(e -> toggleStatus());
        usersPrev = Ui.iconButton(Ui.Icon.LEFT, "Previous page");
        usersPrev.setOnAction(e -> loadUsers(Math.max(0, usersPage - 1)));
        usersNext = Ui.iconButton(Ui.Icon.RIGHT, "Next page");
        usersNext.setOnAction(e -> loadUsers(usersPage + 1));
        usersPageLabel = Ui.label("", "muted");
        HBox footer = new HBox(10, resetPasswordButton, toggleStatusButton, Ui.spacer(), usersPrev, usersPageLabel, usersNext);
        footer.setAlignment(Pos.CENTER_LEFT);
        updateUserActions();

        VBox tile = app.listTile("People", new VBox(14, toolbar, usersTable, footer));
        return page(tile);
    }

    void loadUsers(int page) {
        long request = usersRequest.incrementAndGet();
        String status = userStatus == null || "All statuses".equals(userStatus.getValue()) ? "" : userStatus.getValue();
        String query = userSearch == null ? "" : userSearch.getText().trim();
        String path = "/api/v1/users?size=" + USERS_PAGE_SIZE + "&page=" + Math.max(page, 0)
                + (userRole.isEmpty() ? "" : "&role=" + userRole)
                + (status.isEmpty() ? "" : "&status=" + status)
                + (query.isEmpty() ? "" : "&q=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8));
        usersCount.setText("Loading...");
        get(path, new TypeReference<PageResponse<AdminUserResponse>>() {
        }, result -> {
            if (request != usersRequest.get()) {
                return;
            }
            UUID selected = usersTable.getSelectionModel().getSelectedItem() == null ? null
                    : usersTable.getSelectionModel().getSelectedItem().id();
            usersTable.setItems(FXCollections.observableArrayList(result.content()));
            result.content().forEach(user -> userNames.put(user.id(), fullName(user)));
            usersPage = result.page();
            usersTotalPages = result.totalPages();
            usersCount.setText(result.totalElements() + (result.totalElements() == 1 ? " user" : " users"));
            usersPageLabel.setText("Page " + (result.page() + 1) + " of " + Math.max(1, result.totalPages()));
            usersPrev.setDisable(result.page() <= 0);
            usersNext.setDisable(result.page() + 1 >= result.totalPages());
            result.content().stream().filter(user -> user.id().equals(selected)).findFirst()
                    .ifPresent(user -> usersTable.getSelectionModel().select(user));
            updateUserActions();
        });
    }

    private void updateUserActions() {
        AdminUserResponse user = usersTable == null ? null : usersTable.getSelectionModel().getSelectedItem();
        boolean self = user != null && user.id().equals(selfId);
        resetPasswordButton.setDisable(user == null);
        toggleStatusButton.setDisable(user == null || self);
        boolean active = user == null || "ACTIVE".equals(user.status());
        toggleStatusButton.setText(active ? "Disable" : "Enable");
        toggleStatusButton.getStyleClass().removeAll("danger", "secondary");
        toggleStatusButton.getStyleClass().add(active ? "danger" : "secondary");
        toggleStatusButton.setGraphic(Ui.icon(active ? Ui.Icon.CLOSE : Ui.Icon.CHECK, 16));
    }

    void createUser() {
        TextField first = new TextField();
        first.setPromptText("First name");
        TextField last = new TextField();
        last.setPromptText("Last name");
        TextField email = new TextField();
        email.setPromptText("name@school.edu");
        ComboBox<String> role = new ComboBox<>(FXCollections.observableArrayList("STUDENT", "TEACHER", "ADMIN"));
        role.setValue("STUDENT");
        role.setMaxWidth(Double.MAX_VALUE);
        role.setButtonCell(humanCell());
        role.setCellFactory(list -> humanCell());
        TextField password = new TextField(generatePassword());
        Button regenerate = Ui.button("Generate", Ui.Icon.REFRESH, "secondary");
        regenerate.setOnAction(e -> password.setText(generatePassword()));
        HBox passwordRow = new HBox(8, password, regenerate);
        HBox.setHgrow(password, Priority.ALWAYS);
        Label hint = Ui.label("", "muted");
        hint.setWrapText(true);

        GridPane form = form();
        form.addRow(0, Ui.label("First name", "form-label"), first);
        form.addRow(1, Ui.label("Last name", "form-label"), last);
        form.addRow(2, Ui.label("Email", "form-label"), email);
        form.addRow(3, Ui.label("Role", "form-label"), role);
        form.addRow(4, Ui.label("Password", "form-label"), passwordRow);
        form.add(hint, 1, 5);

        ButtonType create = new ButtonType("Create user", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = dialog("New user", "Create an account", form, create);
        Node createButton = dialog.getDialogPane().lookupButton(create);
        Runnable validate = () -> {
            String problem = null;
            if (first.getText().isBlank() || last.getText().isBlank()) {
                problem = "First and last name are required.";
            } else if (!email.getText().trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                problem = "Enter a valid email address.";
            } else if (password.getText().length() < 8) {
                problem = "The password needs at least 8 characters.";
            }
            hint.setText(problem != null ? problem : "Share this temporary password with the user; they can sign in right away.");
            hint.setStyle(problem != null ? "-fx-text-fill: #e11d48;" : "");
            createButton.setDisable(problem != null);
        };
        for (TextField field : List.of(first, last, email, password)) {
            field.textProperty().addListener((observable, oldValue, newValue) -> validate.run());
        }
        validate.run();
        Platform.runLater(first::requestFocus);
        if (dialog.showAndWait().filter(create::equals).isEmpty()) {
            return;
        }
        CreateUserRequest request = new CreateUserRequest(email.getText().trim(), first.getText().trim(),
                last.getText().trim(), role.getValue(), password.getText());
        post("/api/v1/users", request, new TypeReference<AdminUserResponse>() {
        }, created -> {
            userNames.put(created.id(), fullName(created));
            app.toast(fullName(created) + " created", false);
            app.showInfo("User created", fullName(created) + " (" + Ui.humanize(primaryRole(created)) + ")\n"
                    + "Email: " + created.email() + "\nTemporary password: " + request.password());
            if (usersTable != null) {
                loadUsers(0);
            }
            if (overviewGrid != null) {
                loadOverview();
            }
        });
    }

    private static ListCell<String> humanCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : Ui.humanize(item));
            }
        };
    }

    private void resetPassword() {
        AdminUserResponse user = usersTable.getSelectionModel().getSelectedItem();
        if (user == null) {
            return;
        }
        TextField password = new TextField(generatePassword());
        Button regenerate = Ui.button("Generate", Ui.Icon.REFRESH, "secondary");
        regenerate.setOnAction(e -> password.setText(generatePassword()));
        HBox row = new HBox(8, password, regenerate);
        HBox.setHgrow(password, Priority.ALWAYS);
        Label hint = Ui.label("They will be signed out everywhere and must use the new password.", "muted");
        hint.setWrapText(true);
        GridPane form = form();
        form.addRow(0, Ui.label("New password", "form-label"), row);
        form.add(hint, 1, 1);
        ButtonType reset = new ButtonType("Reset password", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = dialog("Reset password", "Reset password for " + fullName(user), form, reset);
        dialog.getDialogPane().lookupButton(reset).disableProperty().bind(password.textProperty().length().lessThan(8));
        if (dialog.showAndWait().filter(reset::equals).isEmpty()) {
            return;
        }
        String newPassword = password.getText();
        patchUser(user, new UpdateUserRequest(null, newPassword), updated -> app.showInfo("Password reset",
                "New password for " + updated.email() + ":\n" + newPassword));
    }

    private void toggleStatus() {
        AdminUserResponse user = usersTable.getSelectionModel().getSelectedItem();
        if (user == null) {
            return;
        }
        boolean active = "ACTIVE".equals(user.status());
        if (active && !app.confirm("Disable account", "Disable " + fullName(user) + "?",
                "They will be signed out and won't be able to log in until you enable the account again.",
                "Disable")) {
            return;
        }
        patchUser(user, new UpdateUserRequest(active ? "SUSPENDED" : "ACTIVE", null),
                updated -> app.toast(fullName(updated) + (active ? " disabled" : " enabled"), false));
    }

    private void patchUser(AdminUserResponse user, UpdateUserRequest request, Consumer<AdminUserResponse> done) {
        app.sendAsync(() -> app.authRequest("/api/v1/users/" + user.id()).method("PATCH", app.jsonBody(request)).build(),
                new TypeReference<AdminUserResponse>() {
                },
                updated -> {
                    done.accept(updated);
                    loadUsers(usersPage);
                },
                app::showError);
    }

    // ───────────────────────────── academic structure ─────────────────────────────

    Node academic() {
        yearList = new ListView<>();
        yearList.setPlaceholder(Ui.emptyState(Ui.Icon.CALENDAR, "No academic years", "Create the first one."));
        yearList.setCellFactory(list -> rowCell(year -> year.label(),
                year -> DAY.format(year.startsOn()) + " → " + DAY.format(year.endsOn()),
                year -> year.isCurrent()));
        yearList.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            newSemesterButton.setDisable(newValue == null);
            semesterList.getItems().clear();
            moduleTable.getItems().clear();
            newModuleButton.setDisable(true);
            if (newValue != null) {
                loadSemesters(newValue.id(), null);
            }
        });
        VBox.setVgrow(yearList, Priority.ALWAYS);
        Button newYear = Ui.iconButton(Ui.Icon.PLUS, "New academic year");
        newYear.setOnAction(e -> createYear());

        semesterList = new ListView<>();
        semesterList.setPlaceholder(Ui.emptyState(Ui.Icon.LAYERS, "No semesters", "Select a year, then add semesters."));
        semesterList.setCellFactory(list -> rowCell(semester -> "Semester " + semester.number(),
                semester -> DAY.format(semester.startsOn()) + " → " + DAY.format(semester.endsOn()),
                SemesterResponse::isCurrent));
        semesterList.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            newModuleButton.setDisable(newValue == null);
            moduleTable.getItems().clear();
            if (newValue != null) {
                modulesTitle.setText("Modules · Semester " + newValue.number());
                loadModules(newValue.id());
            }
        });
        VBox.setVgrow(semesterList, Priority.ALWAYS);
        newSemesterButton = Ui.iconButton(Ui.Icon.PLUS, "New semester");
        newSemesterButton.setDisable(true);
        newSemesterButton.setOnAction(e -> createSemester());

        moduleTable = new TableView<>();
        moduleTable.setPlaceholder(Ui.emptyState(Ui.Icon.BOOK, "No modules", "Select a semester, then add modules."));
        moduleTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        moduleTable.getColumns().add(width(app.column("Code", ModuleResponse::code), 100));
        moduleTable.getColumns().add(width(app.column("Module", ModuleResponse::name), 190));
        moduleTable.getColumns().add(width(app.column("Credits", module -> String.valueOf(module.credits())), 70));
        moduleTable.getColumns().add(personColumn("Teacher",
                module -> module.teacherName() == null ? nameOf(module.teacherId()) : module.teacherName(), null));
        moduleTable.getColumns().add(app.pillColumn("Status", ModuleResponse::status));
        VBox.setVgrow(moduleTable, Priority.ALWAYS);
        newModuleButton = Ui.button("New module", Ui.Icon.PLUS, "primary");
        newModuleButton.setDisable(true);
        newModuleButton.setOnAction(e -> createModule());
        modulesTitle = Ui.label("Modules", "bento-title");

        VBox years = column("Years", yearList, newYear);
        years.setPrefWidth(240);
        years.setMinWidth(220);
        VBox semesters = column("Semesters", semesterList, newSemesterButton);
        semesters.setPrefWidth(240);
        semesters.setMinWidth(220);
        HBox moduleHeader = new HBox(8, modulesTitle, Ui.spacer(), newModuleButton);
        moduleHeader.setAlignment(Pos.CENTER_LEFT);
        VBox modules = Bento.tile(null, null);
        modules.setSpacing(14);
        modules.getChildren().addAll(moduleHeader, moduleTable);
        HBox.setHgrow(modules, Priority.ALWAYS);

        HBox body = new HBox(18, years, semesters, modules);
        body.setPrefHeight(620);
        VBox root = new VBox(body);
        root.getStyleClass().addAll("page", "bento-page", "page-body");
        VBox.setVgrow(body, Priority.ALWAYS);
        return root;
    }

    private VBox column(String title, Node list, Button action) {
        HBox header = new HBox(8, Ui.label(title, "bento-title"), Ui.spacer(), action);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox tile = Bento.tile(null, null);
        tile.setSpacing(14);
        tile.getChildren().addAll(header, list);
        return tile;
    }

    private static <T> ListCell<T> rowCell(java.util.function.Function<T, String> title,
                                           java.util.function.Function<T, String> meta,
                                           java.util.function.Predicate<T> current) {
        return new ListCell<>() {
            {
                setPrefWidth(0);
            }

            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                HBox row = new HBox(10, new VBox(2, Ui.label(title.apply(item), "row-title"),
                        Ui.label(meta.apply(item), "row-meta")), Ui.spacer());
                if (current.test(item)) {
                    row.getChildren().add(Ui.pill("Current", "green"));
                }
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("row");
                setGraphic(row);
            }
        };
    }

    void loadYears() {
        UUID keep = yearList.getSelectionModel().getSelectedItem() == null ? null
                : yearList.getSelectionModel().getSelectedItem().id();
        get("/api/v1/academic-years", new TypeReference<List<AcademicYearResponse>>() {
        }, years -> {
            List<AcademicYearResponse> sorted = years.stream()
                    .sorted(Comparator.comparing(AcademicYearResponse::startsOn).reversed()).toList();
            yearList.setItems(FXCollections.observableArrayList(sorted));
            AcademicYearResponse select = sorted.stream().filter(y -> y.id().equals(keep)).findFirst()
                    .orElse(sorted.stream().filter(AcademicYearResponse::isCurrent).findFirst()
                            .orElse(sorted.isEmpty() ? null : sorted.get(0)));
            if (select != null) {
                yearList.getSelectionModel().select(select);
            }
        });
        loadAllUsers(users -> moduleTable.refresh());
    }

    private void loadSemesters(UUID yearId, UUID selectId) {
        get("/api/v1/academic-years/" + yearId + "/semesters", new TypeReference<List<SemesterResponse>>() {
        }, semesters -> {
            List<SemesterResponse> sorted = semesters.stream().sorted(Comparator.comparingInt(SemesterResponse::number)).toList();
            semesterList.setItems(FXCollections.observableArrayList(sorted));
            sorted.stream().filter(s -> s.id().equals(selectId)).findFirst()
                    .or(() -> sorted.stream().filter(SemesterResponse::isCurrent).findFirst())
                    .or(() -> sorted.stream().findFirst())
                    .ifPresent(s -> semesterList.getSelectionModel().select(s));
        });
    }

    private void loadModules(UUID semesterId) {
        get("/api/v1/semesters/" + semesterId + "/modules", new TypeReference<List<ModuleResponse>>() {
        }, modules -> moduleTable.setItems(FXCollections.observableArrayList(
                modules.stream().sorted(Comparator.comparing(ModuleResponse::code)).toList())));
    }

    private void createYear() {
        int startYear = LocalDate.now().getMonthValue() >= 8 ? LocalDate.now().getYear() : LocalDate.now().getYear() - 1;
        TextField label = new TextField(startYear + "-" + (startYear + 1));
        DatePicker starts = new DatePicker(LocalDate.of(startYear, 9, 1));
        DatePicker ends = new DatePicker(LocalDate.of(startYear + 1, 6, 30));
        CheckBox current = new CheckBox("This is the current academic year");
        GridPane form = form();
        form.addRow(0, Ui.label("Label", "form-label"), label);
        form.addRow(1, Ui.label("Starts on", "form-label"), starts);
        form.addRow(2, Ui.label("Ends on", "form-label"), ends);
        form.add(current, 1, 3);
        ButtonType create = new ButtonType("Create year", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = dialog("New academic year", "Create an academic year", form, create);
        dialog.getDialogPane().lookupButton(create).disableProperty().bind(label.textProperty().isEmpty()
                .or(starts.valueProperty().isNull()).or(ends.valueProperty().isNull()));
        if (dialog.showAndWait().filter(create::equals).isEmpty()) {
            return;
        }
        if (!ends.getValue().isAfter(starts.getValue())) {
            app.showError("The end date must be after the start date.");
            return;
        }
        post("/api/v1/academic-years", new CreateAcademicYearRequest(label.getText().trim(), starts.getValue(),
                ends.getValue(), current.isSelected()), new TypeReference<AcademicYearResponse>() {
        }, created -> {
            app.toast("Academic year " + created.label() + " created", false);
            yearList.getSelectionModel().clearSelection();
            loadYearsSelecting(created.id());
        });
    }

    private void loadYearsSelecting(UUID yearId) {
        get("/api/v1/academic-years", new TypeReference<List<AcademicYearResponse>>() {
        }, years -> {
            List<AcademicYearResponse> sorted = years.stream()
                    .sorted(Comparator.comparing(AcademicYearResponse::startsOn).reversed()).toList();
            yearList.setItems(FXCollections.observableArrayList(sorted));
            sorted.stream().filter(y -> y.id().equals(yearId)).findFirst()
                    .ifPresent(y -> yearList.getSelectionModel().select(y));
        });
    }

    private void createSemester() {
        AcademicYearResponse year = yearList.getSelectionModel().getSelectedItem();
        if (year == null) {
            return;
        }
        int nextNumber = semesterList.getItems().stream().mapToInt(SemesterResponse::number).max().orElse(0) + 1;
        Spinner<Integer> number = new Spinner<>(1, 6, Math.min(nextNumber, 6));
        number.setPrefWidth(90);
        DatePicker starts = new DatePicker(year.startsOn());
        DatePicker ends = new DatePicker(year.endsOn());
        CheckBox current = new CheckBox("This is the current semester");
        GridPane form = form();
        form.addRow(0, Ui.label("Number", "form-label"), number);
        form.addRow(1, Ui.label("Starts on", "form-label"), starts);
        form.addRow(2, Ui.label("Ends on", "form-label"), ends);
        form.add(current, 1, 3);
        ButtonType create = new ButtonType("Create semester", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = dialog("New semester", "Add a semester to " + year.label(), form, create);
        dialog.getDialogPane().lookupButton(create).disableProperty().bind(
                starts.valueProperty().isNull().or(ends.valueProperty().isNull()));
        if (dialog.showAndWait().filter(create::equals).isEmpty()) {
            return;
        }
        post("/api/v1/academic-years/" + year.id() + "/semesters", new CreateSemesterRequest(number.getValue(),
                starts.getValue(), ends.getValue(), current.isSelected()), new TypeReference<SemesterResponse>() {
        }, created -> {
            app.toast("Semester " + created.number() + " created", false);
            loadSemesters(year.id(), created.id());
        });
    }

    private void createModule() {
        SemesterResponse semester = semesterList.getSelectionModel().getSelectedItem();
        if (semester == null) {
            return;
        }
        TextField code = new TextField();
        code.setPromptText("e.g. INF501");
        TextField name = new TextField();
        name.setPromptText("e.g. Software Architecture");
        TextArea description = new TextArea();
        description.setPromptText("Optional");
        description.setPrefRowCount(2);
        description.setWrapText(true);
        Spinner<Integer> credits = new Spinner<>(0, 30, 6);
        credits.setPrefWidth(90);
        ComboBox<AdminUserResponse> teacher = new ComboBox<>();
        teacher.setPromptText("Loading teachers...");
        teacher.setMaxWidth(Double.MAX_VALUE);
        javafx.util.Callback<ListView<AdminUserResponse>, ListCell<AdminUserResponse>> cells = list -> new ListCell<>() {
            @Override
            protected void updateItem(AdminUserResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : fullName(item) + "  ·  " + item.email());
            }
        };
        teacher.setCellFactory(cells);
        teacher.setButtonCell(cells.call(null));
        loadUsersPage("TEACHER", "&status=ACTIVE", 0, new ArrayList<>(), teachers -> {
            teacher.setItems(FXCollections.observableArrayList(teachers));
            teacher.setPromptText(teachers.isEmpty() ? "No active teachers — create one in Users" : "Choose a teacher");
        });

        GridPane form = form();
        form.addRow(0, Ui.label("Code", "form-label"), code);
        form.addRow(1, Ui.label("Name", "form-label"), name);
        form.addRow(2, Ui.label("Description", "form-label"), description);
        form.addRow(3, Ui.label("Credits", "form-label"), credits);
        form.addRow(4, Ui.label("Teacher", "form-label"), teacher);
        ButtonType create = new ButtonType("Create module", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = dialog("New module", "Add a module to semester " + semester.number(), form, create);
        dialog.getDialogPane().lookupButton(create).disableProperty().bind(code.textProperty().isEmpty()
                .or(name.textProperty().isEmpty()).or(teacher.valueProperty().isNull()));
        Platform.runLater(code::requestFocus);
        if (dialog.showAndWait().filter(create::equals).isEmpty()) {
            return;
        }
        CreateModuleRequest request = new CreateModuleRequest(code.getText().trim().toUpperCase(Locale.ROOT),
                name.getText().trim(), description.getText().isBlank() ? null : description.getText().trim(),
                credits.getValue(), teacher.getValue().id());
        post("/api/v1/semesters/" + semester.id() + "/modules", request, new TypeReference<ModuleResponse>() {
        }, created -> {
            app.toast("Module " + created.code() + " created", false);
            loadModules(semester.id());
            if (enrollmentModule != null) {
                loadEnrollmentModules();
            }
        });
    }

    // ───────────────────────────── enrollments ─────────────────────────────

    Node enrollments() {
        enrollmentModule = new ComboBox<>();
        enrollmentModule.setPromptText("Choose a module");
        enrollmentModule.setPrefWidth(330);
        enrollmentModule.setMinWidth(220);
        javafx.util.Callback<ListView<ModuleOption>, ListCell<ModuleOption>> cells = list -> new ListCell<>() {
            @Override
            protected void updateItem(ModuleOption item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null
                        : item.module().code() + " — " + item.module().name() + "   ·   " + item.context());
            }
        };
        enrollmentModule.setCellFactory(cells);
        enrollmentModule.setButtonCell(cells.call(null));
        enrollmentModule.valueProperty().addListener((observable, oldValue, newValue) -> loadEnrollments());

        enrollmentFilter = new TextField();
        enrollmentFilter.setPromptText("Filter students");
        enrollmentFilter.textProperty().addListener((observable, oldValue, newValue) -> applyEnrollmentFilter());
        HBox filterBox = new HBox(4, Ui.icon(Ui.Icon.SEARCH, 16), enrollmentFilter);
        filterBox.setAlignment(Pos.CENTER_LEFT);
        filterBox.getStyleClass().add("search-box");
        filterBox.setPrefWidth(200);
        filterBox.setMinWidth(140);

        enrollmentCount = Ui.label("", "muted");
        Button add = Ui.button("Add students", Ui.Icon.PLUS, "primary");
        add.setOnAction(e -> addStudents());
        add.disableProperty().bind(enrollmentModule.valueProperty().isNull());
        Button remove = Ui.button("Remove", Ui.Icon.CLOSE, "danger");
        remove.setOnAction(e -> removeEnrollment());

        HBox toolbar = new HBox(10, Ui.label("Module", "form-label"), enrollmentModule, filterBox, Ui.spacer(),
                enrollmentCount, remove, add);
        toolbar.getChildren().forEach(AdminPages::keepWidth);
        enrollmentModule.setMinWidth(220);
        filterBox.setMinWidth(140);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        enrollmentTable = new TableView<>();
        enrollmentTable.setPlaceholder(Ui.emptyState(Ui.Icon.USERS, "No students enrolled",
                "Choose a module, then add students."));
        enrollmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        enrollmentTable.getColumns().add(personColumn("Student", EnrollmentResponse::studentName, null));
        enrollmentTable.getColumns().add(width(app.column("Email", EnrollmentResponse::studentEmail), 260));
        enrollmentTable.getColumns().add(tonedPill("Status", EnrollmentResponse::status,
                status -> "ACTIVE".equals(status) ? "green" : "DROPPED".equals(status) ? "rose" : "blue"));
        enrollmentTable.getColumns().add(app.column("Enrolled",
                enrollment -> enrollment.enrolledAt() == null ? "—" : DAY_TIME.format(enrollment.enrolledAt())));
        enrollmentTable.setPrefHeight(500);
        remove.disableProperty().bind(enrollmentTable.getSelectionModel().selectedItemProperty().isNull());

        VBox tile = app.listTile("Enrollments", new VBox(14, toolbar, enrollmentTable));
        return page(tile);
    }

    /** Walks years → semesters → modules so the picker shows every module with its year and semester. */
    void loadEnrollmentModules() {
        ModuleOption previous = enrollmentModule.getValue();
        get("/api/v1/academic-years", new TypeReference<List<AcademicYearResponse>>() {
        }, years -> {
            Map<UUID, ModuleOption> options = new LinkedHashMap<>();
            AtomicInteger pending = new AtomicInteger(years.size());
            if (years.isEmpty()) {
                enrollmentModule.setItems(FXCollections.observableArrayList());
            }
            for (AcademicYearResponse year : years) {
                get("/api/v1/academic-years/" + year.id() + "/semesters", new TypeReference<List<SemesterResponse>>() {
                }, semesters -> {
                    pending.addAndGet(semesters.size());
                    for (SemesterResponse semester : semesters) {
                        get("/api/v1/semesters/" + semester.id() + "/modules", new TypeReference<List<ModuleResponse>>() {
                        }, modules -> {
                            modules.forEach(module -> options.put(module.id(),
                                    new ModuleOption(module, year.label() + " · S" + semester.number())));
                            if (pending.decrementAndGet() == 0) {
                                publishModuleOptions(options, previous);
                            }
                        });
                    }
                    if (pending.decrementAndGet() == 0) {
                        publishModuleOptions(options, previous);
                    }
                });
            }
        });
    }

    private void publishModuleOptions(Map<UUID, ModuleOption> options, ModuleOption previous) {
        List<ModuleOption> sorted = options.values().stream()
                .sorted(Comparator.comparing((ModuleOption o) -> o.module().code())).toList();
        enrollmentModule.setItems(FXCollections.observableArrayList(sorted));
        sorted.stream().filter(o -> previous != null && o.module().id().equals(previous.module().id())).findFirst()
                .or(() -> sorted.stream().findFirst())
                .ifPresent(enrollmentModule::setValue);
    }

    void loadEnrollments() {
        ModuleOption option = enrollmentModule.getValue();
        if (option == null) {
            enrollments = new ArrayList<>();
            applyEnrollmentFilter();
            return;
        }
        enrollmentCount.setText("Loading...");
        get("/api/v1/modules/" + option.module().id() + "/enrollments", new TypeReference<List<EnrollmentResponse>>() {
        }, list -> {
            if (enrollmentModule.getValue() != option) {
                return;
            }
            enrollments = list.stream()
                    .sorted(Comparator.comparing((EnrollmentResponse e) -> !"ACTIVE".equals(e.status()))
                            .thenComparing(e -> e.studentName() == null ? "" : e.studentName()))
                    .collect(Collectors.toCollection(ArrayList::new));
            applyEnrollmentFilter();
        });
    }

    private void applyEnrollmentFilter() {
        String text = enrollmentFilter == null ? "" : enrollmentFilter.getText().trim().toLowerCase(Locale.ROOT);
        List<EnrollmentResponse> shown = enrollments.stream()
                .filter(e -> text.isEmpty()
                        || (e.studentName() != null && e.studentName().toLowerCase(Locale.ROOT).contains(text))
                        || (e.studentEmail() != null && e.studentEmail().toLowerCase(Locale.ROOT).contains(text)))
                .toList();
        enrollmentTable.setItems(FXCollections.observableArrayList(shown));
        long active = enrollments.stream().filter(e -> "ACTIVE".equals(e.status())).count();
        enrollmentCount.setText(active + " active" + (enrollments.size() > active
                ? " · " + (enrollments.size() - active) + " dropped" : ""));
    }

    private void addStudents() {
        ModuleOption option = enrollmentModule.getValue();
        if (option == null) {
            return;
        }
        Set<UUID> alreadyEnrolled = enrollments.stream().filter(e -> "ACTIVE".equals(e.status()))
                .map(EnrollmentResponse::studentId).collect(Collectors.toSet());
        Set<UUID> chosen = new HashSet<>();
        TextField search = new TextField();
        search.setPromptText("Search students by name or email");
        ListView<AdminUserResponse> list = new ListView<>();
        list.setPrefHeight(320);
        list.setPlaceholder(Ui.label("No matching students", "muted"));
        Label selection = Ui.label("0 selected", "muted");
        ButtonType enroll = new ButtonType("Enroll", ButtonBar.ButtonData.OK_DONE);
        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(AdminUserResponse item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                CheckBox box = new CheckBox();
                box.setSelected(chosen.contains(item.id()));
                box.selectedProperty().addListener((observable, oldValue, selected) -> {
                    if (selected) {
                        chosen.add(item.id());
                    } else {
                        chosen.remove(item.id());
                    }
                    selection.setText(chosen.size() + " selected");
                });
                HBox row = new HBox(10, box, Ui.avatar(fullName(item), 28),
                        new VBox(1, Ui.label(fullName(item), "strong"), Ui.label(item.email(), "muted")));
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(4, 6, 4, 6));
                row.setOnMouseClicked(e -> {
                    if (e.getTarget() != box) {
                        box.setSelected(!box.isSelected());
                    }
                });
                setGraphic(row);
            }
        });
        java.util.concurrent.atomic.AtomicLong searchSeq = new java.util.concurrent.atomic.AtomicLong();
        Runnable runSearch = () -> {
            long seq = searchSeq.incrementAndGet();
            String q = search.getText().trim();
            get("/api/v1/users?role=STUDENT&status=ACTIVE&size=100"
                            + (q.isEmpty() ? "" : "&q=" + java.net.URLEncoder.encode(q, java.nio.charset.StandardCharsets.UTF_8)),
                    new TypeReference<PageResponse<AdminUserResponse>>() {
                    }, result -> {
                        if (seq == searchSeq.get()) {
                            list.setItems(FXCollections.observableArrayList(result.content().stream()
                                    .filter(user -> !alreadyEnrolled.contains(user.id())).toList()));
                        }
                    });
        };
        javafx.animation.PauseTransition debounce = new javafx.animation.PauseTransition(javafx.util.Duration.millis(250));
        debounce.setOnFinished(e -> runSearch.run());
        search.textProperty().addListener((observable, oldValue, newValue) -> debounce.playFromStart());
        runSearch.run();

        Button selectAll = Ui.button("Select all shown", null, "ghost");
        selectAll.setOnAction(e -> {
            list.getItems().forEach(user -> chosen.add(user.id()));
            selection.setText(chosen.size() + " selected");
            list.refresh();
        });
        HBox footer = new HBox(10, selection, Ui.spacer(), selectAll);
        footer.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(10, search, list, footer);
        content.setPrefWidth(480);
        Dialog<ButtonType> dialog = dialog("Enroll students", "Enroll students in " + option.module().code(), content, enroll);
        Platform.runLater(search::requestFocus);
        if (dialog.showAndWait().filter(enroll::equals).isEmpty() || chosen.isEmpty()) {
            return;
        }
        AtomicInteger remaining = new AtomicInteger(chosen.size());
        AtomicInteger failures = new AtomicInteger();
        for (UUID studentId : chosen) {
            app.sendAsync(() -> app.authRequest("/api/v1/modules/" + option.module().id() + "/enrollments")
                            .POST(app.jsonBody(new EnrollStudentRequest(studentId))).build(),
                    new TypeReference<EnrollmentResponse>() {
                    },
                    enrolled -> finishBatch(remaining, failures, chosen.size(), "enrolled"),
                    error -> {
                        failures.incrementAndGet();
                        finishBatch(remaining, failures, chosen.size(), "enrolled");
                        if (failures.get() == 1) {
                            app.showError(error);
                        }
                    });
        }
    }

    private void finishBatch(AtomicInteger remaining, AtomicInteger failures, int total, String verb) {
        if (remaining.decrementAndGet() > 0) {
            return;
        }
        int ok = total - failures.get();
        app.toast(ok + (ok == 1 ? " student " : " students ") + verb
                + (failures.get() > 0 ? " · " + failures.get() + " failed" : ""), failures.get() > 0);
        loadEnrollments();
    }

    private void removeEnrollment() {
        ModuleOption option = enrollmentModule.getValue();
        EnrollmentResponse enrollment = enrollmentTable.getSelectionModel().getSelectedItem();
        if (option == null || enrollment == null) {
            return;
        }
        if (!app.confirm("Remove enrollment", "Remove " + enrollment.studentName() + " from " + option.module().code() + "?",
                "They will lose access to this module's activities and materials.", "Remove")) {
            return;
        }
        app.sendWithRetry(() -> app.authRequest("/api/v1/modules/" + option.module().id() + "/enrollments/"
                        + enrollment.studentId()).DELETE().build())
                .whenComplete((response, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        app.showError(app.describe(error));
                        return;
                    }
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        app.showError(app.extractErrorMessage(response));
                        return;
                    }
                    app.toast(enrollment.studentName() + " removed from " + option.module().code(), false);
                    loadEnrollments();
                }));
    }

    // ───────────────────────────── audit log ─────────────────────────────

    Node audit() {
        auditFilter = new TextField();
        auditFilter.setPromptText("Filter this page by person, action or entity");
        auditFilter.textProperty().addListener((observable, oldValue, newValue) -> applyAuditFilter());
        HBox filterBox = new HBox(4, Ui.icon(Ui.Icon.FILTER, 15), auditFilter);
        filterBox.setAlignment(Pos.CENTER_LEFT);
        filterBox.getStyleClass().add("search-box");
        filterBox.setPrefWidth(320);
        HBox.setHgrow(auditFilter, Priority.ALWAYS);

        auditPrev = Ui.iconButton(Ui.Icon.LEFT, "Newer");
        auditPrev.setOnAction(e -> loadAudit(Math.max(0, auditPage - 1)));
        auditNext = Ui.iconButton(Ui.Icon.RIGHT, "Older");
        auditNext.setOnAction(e -> loadAudit(auditPage + 1));
        auditPageLabel = Ui.label("", "muted");
        HBox toolbar = new HBox(10, filterBox, Ui.spacer(), auditPrev, auditPageLabel, auditNext);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        auditTable = new TableView<>();
        auditTable.setPlaceholder(Ui.emptyState(Ui.Icon.REVIEW, "No events", "Nothing has been recorded yet."));
        auditTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        auditTable.getColumns().add(width(app.column("When", log -> DAY_TIME.format(log.createdAt())), 170));
        auditTable.getColumns().add(personColumn("Who", log -> nameOf(log.actorId()), null));
        auditTable.getColumns().add(width(tonedPill("Action", AuditLogResponse::action, AdminPages::actionTone), 180));
        auditTable.getColumns().add(app.column("Entity", log -> Ui.humanize(log.entityType())
                + (log.entityId() == null ? "" : " · " + (userNames.containsKey(log.entityId())
                ? userNames.get(log.entityId()) : log.entityId().toString().substring(0, 8)))));
        auditTable.setPrefHeight(620);

        VBox tile = app.listTile("Audit log", new VBox(14, toolbar, auditTable));
        return page(tile);
    }

    void loadAudit(int page) {
        loadAllUsers(users -> get("/api/v1/audit-logs?size=" + AUDIT_PAGE_SIZE + "&page=" + Math.max(0, page),
                new TypeReference<PageResponse<AuditLogResponse>>() {
                }, result -> {
                    auditRows = result.content();
                    auditPage = result.page();
                    auditTotalPages = result.totalPages();
                    auditPageLabel.setText("Page " + (result.page() + 1) + " of " + Math.max(1, result.totalPages())
                            + " · " + result.totalElements() + " events");
                    auditPrev.setDisable(result.page() <= 0);
                    auditNext.setDisable(result.page() + 1 >= result.totalPages());
                    applyAuditFilter();
                }));
    }

    private void applyAuditFilter() {
        String text = auditFilter.getText().trim().toLowerCase(Locale.ROOT);
        auditTable.setItems(FXCollections.observableArrayList(auditRows.stream()
                .filter(log -> text.isEmpty()
                        || nameOf(log.actorId()).toLowerCase(Locale.ROOT).contains(text)
                        || String.valueOf(log.action()).toLowerCase(Locale.ROOT).replace('_', ' ').contains(text)
                        || String.valueOf(log.entityType()).toLowerCase(Locale.ROOT).contains(text))
                .toList()));
    }

}
