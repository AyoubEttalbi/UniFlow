package com.uniflow.desktop;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;

import java.util.List;

/**
 * Bento-grid widgets: soft white tiles with one strong visual each (a hero number, rings, bars,
 * progress rows, an avatar stack). Colours come from app.css ({@code .bento*} classes).
 */
final class Bento {

    static final String UP = "M7 17 17 7 M8 7h9v9";
    static final String DOWN = "M7 7l10 10 M17 8v9H8";

    private Bento() {
    }

    record Ring(double fraction, String color) {
    }

    record Bar(String label, double value, String tooltip, boolean highlight, boolean warn) {
    }

    record Row(String label, double fraction, String color) {
    }

    static VBox tile(String title, String subtitle) {
        VBox tile = new VBox(4);
        tile.getStyleClass().add("bento");
        if (title != null) {
            tile.getChildren().add(Ui.label(title, "bento-title"));
        }
        if (subtitle != null) {
            tile.getChildren().add(Ui.label(subtitle, "bento-sub"));
        }
        tile.setMaxWidth(Double.MAX_VALUE);
        tile.setMaxHeight(Double.MAX_VALUE);
        return tile;
    }

    /** Big number with an optional smaller unit/decimal part, like "21" + " h". */
    static HBox hero(String main, String unit) {
        Label big = Ui.label(main, "bento-hero");
        HBox box = new HBox(4, big);
        box.setAlignment(Pos.BASELINE_LEFT);
        if (unit != null && !unit.isBlank()) {
            box.getChildren().add(Ui.label(unit, "bento-hero-unit"));
        }
        return box;
    }

    /** Green (or red) round arrow + text, e.g. "2.3 h planned today". */
    static HBox trend(String text, boolean positive) {
        StackPane dot = new StackPane(Ui.icon(positive ? UP : DOWN, 14));
        dot.getStyleClass().addAll("trend-dot", positive ? "up" : "down");
        dot.setMinSize(24, 24);
        dot.setMaxSize(24, 24);
        HBox box = new HBox(8, dot, Ui.label(text, "trend-text", positive ? "up" : "down"));
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /** Filled accent tag ("Sprint 2" style) or quiet grey tag ("Production" style). */
    static Label tag(String text, boolean accent) {
        Label tag = Ui.label(text, "bento-tag", accent ? "accent" : "quiet");
        tag.setMinWidth(Region.USE_PREF_SIZE);
        return tag;
    }

    /** Small status line with a round coloured badge, like "RESTRICTED". */
    static HBox badge(String icon, String text, String tone) {
        StackPane circle = new StackPane(Ui.icon(icon, 13));
        circle.getStyleClass().addAll("badge-dot", "tone-" + tone);
        circle.setMinSize(24, 24);
        circle.setMaxSize(24, 24);
        HBox box = new HBox(8, circle, Ui.label(text, "badge-text", "tone-" + tone));
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /** Concentric progress rings, outermost first, with an optional centre node. */
    static StackPane rings(double size, List<Ring> rings, Node center) {
        Group group = new Group();
        double stroke = Math.max(8, size * 0.075);
        double radius = size / 2 - stroke / 2;
        for (Ring ring : rings) {
            Arc track = arc(radius, 360, stroke);
            track.setStyle("-fx-stroke: #f0f1f4;");
            double value = Math.max(0, Math.min(1, ring.fraction()));
            Arc arc = arc(radius, -360 * Math.max(value, 0.002), stroke);
            arc.setStyle("-fx-stroke: " + ring.color() + ";");
            group.getChildren().addAll(track, arc);
            radius -= stroke * 1.9;
        }
        StackPane pane = new StackPane(group);
        if (center != null) {
            pane.getChildren().add(center);
        }
        pane.setMinSize(size, size);
        pane.setPrefSize(size, size);
        pane.setMaxSize(size, size);
        return pane;
    }

    private static Arc arc(double radius, double length, double stroke) {
        Arc arc = new Arc(0, 0, radius, radius, 90, length);
        arc.setType(ArcType.OPEN);
        arc.setStrokeWidth(stroke);
        arc.setStrokeLineCap(StrokeLineCap.ROUND);
        arc.setFill(null);
        return arc;
    }

    /** Vertical bar chart; highlighted bars are solid accent, the rest soft lavender. */
    static HBox bars(List<Bar> bars, double height) {
        double max = bars.stream().mapToDouble(Bar::value).max().orElse(0);
        HBox row = new HBox(12);
        row.setAlignment(Pos.BOTTOM_LEFT);
        for (Bar bar : bars) {
            Region column = new Region();
            double h = max <= 0 ? 6 : Math.max(6, height * bar.value() / max);
            column.setMinHeight(h);
            column.setPrefHeight(h);
            column.setMaxHeight(h);
            column.setMaxWidth(Double.MAX_VALUE);
            column.getStyleClass().add("bento-bar");
            if (bar.highlight()) {
                column.getStyleClass().add("highlight");
            } else if (bar.warn()) {
                column.getStyleClass().add("warn");
            }
            Label label = Ui.label(bar.label(), "bento-bar-label");
            if (bar.highlight()) {
                label.getStyleClass().add("highlight");
            }
            VBox stack = new VBox(8, column, label);
            stack.setAlignment(Pos.BOTTOM_CENTER);
            stack.setMinHeight(height + 24);
            HBox.setHgrow(stack, Priority.ALWAYS);
            stack.setMaxWidth(Double.MAX_VALUE);
            if (bar.tooltip() != null) {
                Tooltip.install(stack, new Tooltip(bar.tooltip()));
            }
            row.getChildren().add(stack);
        }
        return row;
    }

    /** "Madrid  45%" label row above a thin coloured bar. */
    static VBox progressRow(Row row) {
        double value = Math.max(0, Math.min(1, row.fraction()));
        Label percent = Ui.label(Math.round(value * 100) + "%", "bento-row-value");
        percent.setStyle("-fx-text-fill: " + row.color() + ";");
        HBox header = new HBox(Ui.label(row.label(), "bento-row-label"), Ui.spacer(), percent);
        StackPane track = new StackPane();
        track.getStyleClass().add("bento-track");
        Region fill = new Region();
        fill.getStyleClass().add("bento-fill");
        fill.setStyle("-fx-background-color: " + row.color() + ";");
        fill.maxWidthProperty().bind(track.widthProperty().multiply(Math.max(value, 0.02)));
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        track.getChildren().add(fill);
        VBox box = new VBox(8, header, track);
        box.setPadding(new Insets(4, 0, 4, 0));
        return box;
    }

    /** Overlapping avatars with a "+N" bubble. */
    static HBox avatars(List<String> names, int max) {
        HBox box = new HBox(-9);
        box.setAlignment(Pos.CENTER_LEFT);
        names.stream().limit(max).forEach(name -> {
            StackPane avatar = Ui.avatar(name, 34);
            Tooltip.install(avatar, new Tooltip(name));
            box.getChildren().add(avatar);
        });
        if (names.size() > max) {
            Label more = Ui.label("+" + (names.size() - max), "avatar-more");
            more.setMinSize(34, 34);
            more.setAlignment(Pos.CENTER);
            box.getChildren().add(more);
        }
        return box;
    }

    /** Legend entry: coloured dot + text. */
    static HBox legend(String color, String text) {
        Region dot = new Region();
        dot.getStyleClass().add("dot");
        dot.setStyle("-fx-background-color: " + color + ";");
        HBox box = new HBox(6, dot, Ui.label(text, "bento-legend"));
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
}
