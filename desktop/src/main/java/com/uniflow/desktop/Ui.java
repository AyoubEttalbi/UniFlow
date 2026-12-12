package com.uniflow.desktop;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Small, stateless UI building blocks shared by every screen: stroke icons, pills, avatars, cards.
 * Colours live in app.css; this class only assigns style classes.
 */
final class Ui {

    private Ui() {
    }

    /** Lucide-style 24x24 stroke icons. */
    static final class Icon {
        static final String HOME = "M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z";
        static final String TASKS = "M9 11l3 3L22 4 M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11";
        static final String USERS = "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z "
                + "M22 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75";
        static final String CALENDAR = "M8 2v4 M16 2v4 M3 10h18 M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5"
                + "a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z";
        static final String CAP = "M22 10 12 5 2 10l10 5 10-5z M6 12v5c3 3 9 3 12 0v-5";
        static final String BELL = "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9 M10.3 21a1.94 1.94 0 0 0 3.4 0";
        static final String CLOCK = "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M12 6v6l4 2";
        static final String USER = "M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2 M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z";
        static final String REVIEW = "M9 2h6a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1H9a1 1 0 0 1-1-1V3a1 1 0 0 1 1-1z "
                + "M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2 M9 14l2 2 4-4";
        static final String PULSE = "M22 12h-4l-3 9L9 3l-3 9H2";
        static final String SEARCH = "M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z M21 21l-4.3-4.3";
        static final String REFRESH = "M21 12a9 9 0 0 1-15 6.7L3 16 M3 12a9 9 0 0 1 15-6.7L21 8 M21 3v5h-5 M3 21v-5h5";
        static final String LOGOUT = "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4 M16 17l5-5-5-5 M21 12H9";
        static final String PLUS = "M12 5v14 M5 12h14";
        static final String CLOSE = "M18 6 6 18 M6 6l12 12";
        static final String BOARD = "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z M9 3v18 M15 3v18";
        static final String LIST = "M8 6h13 M8 12h13 M8 18h13 M3 6h.01 M3 12h.01 M3 18h.01";
        static final String ALERT = "M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z "
                + "M12 9v4 M12 17h.01";
        static final String FLAG = "M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z M4 22v-7";
        static final String TIMER = "M10 2h4 M12 14l3-3 M12 22a8 8 0 1 0 0-16 8 8 0 0 0 0 16z";
        static final String TAG = "M12 2H2v10l9.3 9.3a1 1 0 0 0 1.4 0l8.6-8.6a1 1 0 0 0 0-1.4z M7 7h.01";
        static final String FILE = "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6";
        static final String DOWNLOAD = "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M7 10l5 5 5-5 M12 15V3";
        static final String UPLOAD = "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M17 8l-5-5-5 5 M12 3v12";
        static final String LEFT = "M15 18l-6-6 6-6";
        static final String RIGHT = "M9 18l6-6-6-6";
        static final String TREND = "M22 7 13.5 15.5 8.5 10.5 2 17 M16 7h6v6";
        static final String BOOK = "M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z";
        static final String CHECK_CIRCLE = "M22 11.1V12a10 10 0 1 1-5.9-9.1 M22 4 12 14l-3-3";
        static final String CHECK = "M20 6 9 17l-5-5";
        static final String MESSAGE = "M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z";
        static final String ZAP = "M13 2 3 14h9l-1 8 10-12h-9l1-8z";
        static final String LAYERS = "M12 2 2 7l10 5 10-5z M2 17l10 5 10-5 M2 12l10 5 10-5";
        static final String FILTER = "M22 3H2l8 9.46V19l4 2v-8.54z";
        static final String KEY = "M2 18v3h3l9.3-9.3 M15.5 2a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13z M16.5 7.5h.01";
        static final String LINK = "M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7 "
                + "M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7";
        static final String PLAY = "M6 3l14 9-14 9z";
        static final String ASTERISK = "M12 3v18 M4.2 7.5l15.6 9 M4.2 16.5l15.6-9";
        static final String EYE = "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z";
        static final String EYE_OFF = "M17.94 17.94A10 10 0 0 1 12 19c-6.5 0-10-7-10-7a18 18 0 0 1 5.06-5.94 "
                + "M9.9 4.24A9 9 0 0 1 12 4c6.5 0 10 7 10 7a18 18 0 0 1-2.16 3.19 M1 1l22 22 M14.12 14.12a3 3 0 1 1-4.24-4.24";
        static final String SPARK = "M12 3v3 M12 18v3 M3 12h3 M18 12h3 M5.6 5.6l2.1 2.1 M16.3 16.3l2.1 2.1 "
                + "M5.6 18.4l2.1-2.1 M16.3 7.7l2.1-2.1";

        private Icon() {
        }
    }

    /** A stroke icon rendered at {@code size} px, coloured by the {@code icon} style class (and optional extra class). */
    static Node icon(String path, double size, String... extraClasses) {
        SVGPath svg = new SVGPath();
        svg.setContent(path);
        svg.getStyleClass().add("icon");
        svg.getStyleClass().addAll(extraClasses);
        double scale = size / 24.0;
        svg.setScaleX(scale);
        svg.setScaleY(scale);
        StackPane box = new StackPane(new Group(svg));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.getStyleClass().add("icon-box");
        return box;
    }

    static Node icon(String path) {
        return icon(path, 18);
    }

    /** A rounded tinted square holding an icon, as used by stat cards and list rows. */
    static StackPane iconTile(String path, String tone) {
        StackPane tile = new StackPane(icon(path, 20));
        tile.getStyleClass().addAll("icon-tile", "tone-" + tone);
        tile.setMinSize(40, 40);
        tile.setMaxSize(40, 40);
        return tile;
    }

    static Button iconButton(String path, String tooltip) {
        Button button = new Button();
        button.setGraphic(icon(path, 18));
        button.getStyleClass().add("icon-button");
        button.setTooltip(new javafx.scene.control.Tooltip(tooltip));
        button.setAccessibleText(tooltip);
        return button;
    }

    static Button button(String text, String path, String... classes) {
        Button button = new Button(text);
        if (path != null) {
            button.setGraphic(icon(path, 16));
        }
        button.getStyleClass().addAll(classes);
        return button;
    }

    static Label label(String text, String... classes) {
        Label label = new Label(text);
        label.getStyleClass().addAll(classes);
        return label;
    }

    static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        VBox.setVgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    /** White rounded surface with an optional header row (title + trailing nodes). */
    static VBox card(String title, Node... trailing) {
        VBox card = new VBox(14);
        card.getStyleClass().add("surface");
        if (title != null) {
            HBox header = new HBox(8, label(title, "card-title"), spacer());
            header.getChildren().addAll(trailing);
            header.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(header);
        }
        return card;
    }

    /** Coloured status / type pill. The tone is derived from the value so the same word is always the same colour. */
    static Label pill(String value) {
        String text = value == null || value.isBlank() ? "—" : humanize(value);
        Label pill = new Label(text);
        pill.getStyleClass().addAll("pill", "tone-" + toneFor(value));
        pill.setMinWidth(Region.USE_PREF_SIZE);
        return pill;
    }

    static Label pill(String text, String tone) {
        Label pill = new Label(text);
        pill.getStyleClass().addAll("pill", "tone-" + tone);
        pill.setMinWidth(Region.USE_PREF_SIZE);
        return pill;
    }

    static String toneFor(String value) {
        if (value == null) {
            return "slate";
        }
        return switch (value.toUpperCase(Locale.ROOT)) {
            case "COURSE", "SUBMITTED", "RESUBMITTED", "TODO" -> "blue";
            case "TD", "UNDER_REVIEW", "WATCH", "DRAFT" -> "amber";
            case "TP", "IN_PROGRESS", "ACTIVE", "FORMING" -> "violet";
            case "PROJECT" -> "teal";
            case "EXAM", "OVERDUE", "AT_RISK", "CRITICAL", "ALERT", "REJECTED", "REQUEST_CHANGES",
                 "CHANGES_REQUESTED", "HIGH", "YES", "BEHIND", "LATE" -> "rose";
            case "ON_TRACK", "AHEAD" -> "green";
            case "COMPLETED", "APPROVED", "PUBLISHED", "OK", "DONE", "HEALTHY", "LOW", "NO" -> "green";
            case "CLOSED", "ARCHIVED", "PENDING", "NOT_STARTED", "LOCKED" -> "slate";
            default -> "slate";
        };
    }

    /** "IN_PROGRESS" → "In progress". */
    static String humanize(String value) {
        if (value == null || value.isBlank()) {
            return "—";
        }
        if (value.length() <= 3) {
            return value.toUpperCase(Locale.ROOT);
        }
        String lower = value.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    /** Circle with initials; the colour is stable per name. */
    static StackPane avatar(String name, double size) {
        String initials = initials(name);
        Label text = new Label(initials);
        text.getStyleClass().add("avatar-text");
        text.setStyle("-fx-font-size: " + Math.round(size * 0.38) + "px;");
        StackPane avatar = new StackPane(text);
        String[] tones = {"violet", "blue", "teal", "amber", "rose", "green"};
        int index = Math.floorMod(name == null ? 0 : name.hashCode(), tones.length);
        avatar.getStyleClass().addAll("avatar", "tone-" + tones[index]);
        avatar.setMinSize(size, size);
        avatar.setMaxSize(size, size);
        avatar.setStyle("-fx-background-radius: " + size + ";");
        return avatar;
    }

    static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + second).toUpperCase(Locale.ROOT);
    }

    /** Slim progress bar with a percentage label, as in the reference task cards. */
    static VBox progress(double fraction, String caption) {
        double clamped = Math.max(0, Math.min(1, fraction));
        ProgressBar bar = new ProgressBar(clamped);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.getStyleClass().add("slim-progress");
        if (clamped >= 1) {
            bar.getStyleClass().add("complete");
        }
        HBox meta = new HBox(label(caption, "muted"), spacer(),
                label(Math.round(clamped * 100) + "%", "progress-value"));
        return new VBox(6, bar, meta);
    }

    /** Remaining → completed fraction for an activity or workload item. */
    static double completion(BigDecimal estimated, BigDecimal remaining) {
        if (estimated == null || remaining == null || estimated.signum() <= 0) {
            return 0;
        }
        double done = 1 - remaining.doubleValue() / estimated.doubleValue();
        return Math.max(0, Math.min(1, done));
    }

    /** "in 3 days", "today", "2 days ago". */
    static String relative(Instant when) {
        if (when == null) {
            return "No due date";
        }
        Duration diff = Duration.between(Instant.now(), when);
        long minutes = diff.toMinutes();
        if (minutes > -1 && minutes < 2 && diff.getSeconds() < 120) {
            return "just now";
        }
        long abs = Math.abs(minutes);
        String amount;
        if (abs < 60) {
            amount = Math.max(abs, 1) + " min";
        } else if (abs < 60 * 24) {
            amount = (abs / 60) + " h";
        } else {
            long days = abs / (60 * 24);
            amount = days + (days == 1 ? " day" : " days");
        }
        return minutes >= 0 ? "in " + amount : amount + " ago";
    }

    /** Empty-state block for lists: icon, headline, hint. */
    static VBox emptyState(String path, String title, String hint) {
        VBox box = new VBox(6, iconTile(path, "slate"), label(title, "empty-title"), label(hint, "muted"));
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("empty-state");
        return box;
    }

    /** First installed family from the list, so the theme degrades gracefully across machines. */
    static String pickFont(List<String> preferred) {
        List<String> installed = Font.getFamilies();
        for (String family : preferred) {
            if (installed.contains(family)) {
                return family;
            }
        }
        return Font.getDefault().getFamily();
    }
}
