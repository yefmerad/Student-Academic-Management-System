package sams.ui;

import java.util.HashMap;
import java.util.Map;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/**
 * Small UI building blocks shared by the SAMS views.
 * This class only builds presentation nodes. It does not change any data.
 */
public final class Ui {

    private static final Map<String, String> ICON_PATHS = new HashMap<>();

    static {
        ICON_PATHS.put("dashboard",
                "M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z");
        ICON_PATHS.put("book",
                "M18 2H6c-1.1 0-2 .9-2 2v16c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zM6 4h5v8l-2.5-1.5L6 12V4z");
        ICON_PATHS.put("assignment",
                "M19 3h-4.18C14.4 1.84 13.3 1 12 1c-1.3 0-2.4.84-2.82 2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-7 0c.55 0 1 .45 1 1s-.45 1-1 1-1-.45-1-1 .45-1 1-1zm2 14H7v-2h7v2zm3-4H7v-2h10v2zm0-4H7V7h10v2z");
        ICON_PATHS.put("exam",
                "M19 3h-4.18C14.4 1.84 13.3 1 12 1s-2.4.84-2.82 2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-7 0c.55 0 1 .45 1 1s-.45 1-1 1-1-.45-1-1 .45-1 1-1zM9 17H7v-2h2v2zm0-4H7v-2h2v2zm0-4H7V7h2v2zm8 8h-6v-2h6v2zm0-4h-6v-2h6v2zm0-4h-6V7h6v2z");
        ICON_PATHS.put("folder",
                "M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z");
        ICON_PATHS.put("star",
                "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z");
        ICON_PATHS.put("attendance",
                "M16.53 11.06L15.47 10l-4.88 4.88-2.12-2.12-1.06 1.06L10.59 17l5.94-5.94zM19 3h-1V1h-2v2H8V1H6v2H5c-1.11 0-1.99.9-1.99 2L3 19c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16H5V8h14v11z");
        ICON_PATHS.put("transcript",
                "M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z");
        ICON_PATHS.put("settings",
                "M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z");
        ICON_PATHS.put("logout",
                "M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z");
        ICON_PATHS.put("people",
                "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z");
        ICON_PATHS.put("enrollment",
                "M19 3h-4.18C14.4 1.84 13.3 1 12 1s-2.4.84-2.82 2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-7 0c.55 0 1 .45 1 1s-.45 1-1 1-1-.45-1-1 .45-1 1-1zm-2 14l-4-4 1.41-1.41L10 14.17l6.59-6.59L18 9l-8 8z");
        ICON_PATHS.put("submissions",
                "M19 3H4.99c-1.11 0-1.98.89-1.98 2L3 19c0 1.1.88 2 1.99 2H19c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 12h-4c0 1.66-1.35 3-3 3s-3-1.34-3-3H4.99V5H19v10z");
        ICON_PATHS.put("person",
                "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z");
        ICON_PATHS.put("shield",
                "M12 1L3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4z");
        ICON_PATHS.put("add", "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z");
        ICON_PATHS.put("search",
                "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z");
        ICON_PATHS.put("delete",
                "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z");
        ICON_PATHS.put("back",
                "M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z");
        ICON_PATHS.put("lock",
                "M18 8h-1V6c0-2.76-2.24-5-5-5S7 3.24 7 6v2H6c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V10c0-1.1-.9-2-2-2zm-6 9c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2zm3.1-9H8.9V6c0-1.71 1.39-3.1 3.1-3.1 1.71 0 3.1 1.39 3.1 3.1v2z");
        ICON_PATHS.put("user",
                "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z");
        ICON_PATHS.put("eye",
                "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z");
        ICON_PATHS.put("palette",
                "M12 3c-4.97 0-9 4.03-9 9s4.03 9 9 9c.83 0 1.5-.67 1.5-1.5 0-.39-.15-.74-.39-1.01-.23-.26-.38-.61-.38-.99 0-.83.67-1.5 1.5-1.5H16c2.76 0 5-2.24 5-5 0-4.42-4.03-8-9-8zm-5.5 9c-.83 0-1.5-.67-1.5-1.5S5.67 9 6.5 9 8 9.67 8 10.5 7.33 12 6.5 12zm3-4C8.67 8 8 7.33 8 6.5S8.67 5 9.5 5s1.5.67 1.5 1.5S10.33 8 9.5 8zm5 0c-.83 0-1.5-.67-1.5-1.5S13.67 5 14.5 5s1.5.67 1.5 1.5S15.33 8 14.5 8zm3 4c-.83 0-1.5-.67-1.5-1.5S16.67 9 17.5 9s1.5.67 1.5 1.5-.67 1.5-1.5 1.5z");
        ICON_PATHS.put("check",
                "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z");
        ICON_PATHS.put("warning", "M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z");
        ICON_PATHS.put("school",
                "M5 13.18v4L12 21l7-3.82v-4L12 17l-7-3.82zM12 3L1 9l11 6 9-4.91V17h2V9L12 3z");
        ICON_PATHS.put("inbox",
                "M19 3H4.99c-1.11 0-1.98.89-1.98 2L3 19c0 1.1.88 2 1.99 2H19c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 12h-4c0 1.66-1.35 3-3 3s-3-1.34-3-3H4.99V5H19v10zm-3-5h-2V7h-4v3H8l4 4 4-4z");
        ICON_PATHS.put("upload",
                "M9 16h6v-6h4l-7-7-7 7h4zm-4 2h14v2H5z");
        ICON_PATHS.put("edit",
                "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34c-.39-.39-1.02-.39-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z");
        ICON_PATHS.put("refresh",
                "M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z");
    }

    private Ui() {
    }

    public static SVGPath icon(String name) {

        SVGPath path = new SVGPath();
        path.setContent(ICON_PATHS.getOrDefault(name, ICON_PATHS.get("inbox")));
        path.getStyleClass().add("icon");
        return path;
    }

    /**
     * Returns an icon fitted into a fixed-size box.
     */
    public static StackPane iconBox(String name, double size) {

        SVGPath path = icon(name);
        double scale = size / 24.0;
        path.setScaleX(scale);
        path.setScaleY(scale);

        StackPane box = new StackPane(path);
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        return box;
    }

    public static StackPane iconBadge(String name) {

        StackPane badge = new StackPane(iconBox(name, 21));
        badge.getStyleClass().add("icon-badge");
        return badge;
    }

    public static Label label(String text, String... styleClasses) {

        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    public static Region hSpacer() {

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static Region vSpacer() {

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static VBox pageHeader(String title, String subtitle) {

        VBox header = new VBox();
        header.getStyleClass().add("page-heading");
        header.getChildren().add(label(title, "page-title"));

        if (subtitle != null && !subtitle.isBlank()) {
            Label description = label(subtitle, "page-subtitle");
            description.setWrapText(true);
            header.getChildren().add(description);
        }

        return header;
    }

    public static VBox statCard(
            String iconName,
            String title,
            String value,
            String description) {

        StackPane badge = iconBadge(iconName);

        Label titleLabel = label(title, "stat-title");
        Label valueLabel = label(value, "stat-value");
        Label descLabel = label(description, "stat-desc");
        descLabel.setWrapText(true);

        VBox text = new VBox(2, titleLabel, valueLabel, descLabel);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox top = new HBox(12, text, badge);
        top.setAlignment(Pos.TOP_LEFT);

        VBox card = new VBox(top);
        card.getStyleClass().add("stat-card");
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinHeight(104);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    public static VBox emptyState(String iconName, String title, String message) {

        VBox box = new VBox();
        box.getStyleClass().add("empty-state");
        box.setAlignment(Pos.CENTER);
        box.getChildren().add(iconBox(iconName, 30));
        box.getChildren().add(label(title, "empty-title"));

        Label text = label(message, "empty-text");
        text.setMaxWidth(420);
        box.getChildren().add(text);
        return box;
    }

    public static VBox sidebarBrand(String subtitle) {

        Label letter = new Label("S");
        StackPane badge = new StackPane(letter);
        badge.getStyleClass().add("brand-badge");

        Label title = label("SAMS", "brand-title");
        Label sub = label(subtitle, "brand-subtitle");

        VBox text = new VBox(0, title, sub);
        HBox row = new HBox(11, badge, text);
        row.setAlignment(Pos.CENTER_LEFT);

        VBox brand = new VBox(row);
        brand.getStyleClass().add("sidebar-brand");
        return brand;
    }

    public static Button navButton(String text, String iconName) {

        Button button = new Button(text);
        button.getStyleClass().add("nav-button");
        button.setGraphic(iconBox(iconName, 18));
        button.setGraphicTextGap(11);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMinWidth(0);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setPrefHeight(38);
        return button;
    }

    /**
     * Wraps a sidebar in a transparent scroll pane so it stays usable in
     * short windows.
     */
    public static javafx.scene.control.ScrollPane scrollableSidebar(
            VBox sidebar, double width) {

        javafx.scene.control.ScrollPane scroll =
                new javafx.scene.control.ScrollPane(sidebar);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(
                javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(
                javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefWidth(width);
        scroll.setMinWidth(width);
        scroll.getStyleClass().add("sidebar-scroll");
        return scroll;
    }

    public static void setActive(Button button, boolean active) {

        if (button == null) {
            return;
        }

        if (active) {
            if (!button.getStyleClass().contains("active")) {
                button.getStyleClass().add("active");
            }
        } else {
            button.getStyleClass().remove("active");
        }
    }

    public static HBox userChip(String fullName, String role) {

        Label initials = new Label(initials(fullName));
        StackPane avatar = new StackPane(initials);
        avatar.getStyleClass().add("avatar");

        Label name = label(
                fullName == null || fullName.isBlank() ? "User" : fullName,
                "user-name"
        );
        Label roleLabel = label(role, "user-role");

        VBox text = new VBox(0, name, roleLabel);

        HBox chip = new HBox(avatar, text);
        chip.getStyleClass().add("user-chip");
        chip.setAlignment(Pos.CENTER_LEFT);
        return chip;
    }

    public static String initials(String name) {

        if (name == null || name.isBlank()) {
            return "?";
        }

        String[] parts = name.trim().split("\\s+");
        StringBuilder builder = new StringBuilder();

        for (String part : parts) {
            if (builder.length() >= 2) {
                break;
            }
            if (!part.isEmpty()) {
                builder.append(Character.toUpperCase(part.charAt(0)));
            }
        }

        return builder.toString();
    }

    public static Region divider() {

        Region divider = new Region();
        divider.getStyleClass().add("sidebar-divider");
        return divider;
    }

    /**
     * Builds the Appearance settings card with all five themes.
     */
    public static VBox appearanceCard() {

        Label title = label("Appearance", "section-title");
        Label description = label(
                "Choose a theme. It applies to every screen, table, form and dialog.",
                "page-subtitle"
        );
        description.setWrapText(true);

        FlowPane themes = new FlowPane();
        themes.setHgap(12);
        themes.setVgap(12);
        themes.setPrefWrapLength(720);

        Map<Theme, VBox> cards = new HashMap<>();

        for (Theme theme : Theme.values()) {

            HBox swatch = new HBox();
            swatch.getStyleClass().add("theme-swatch");

            for (String color : new String[] {
                    theme.getBackgroundSwatch(),
                    theme.getSidebarSwatch(),
                    theme.getSurfaceSwatch(),
                    theme.getAccentSwatch()
            }) {
                Region block = new Region();
                block.setPrefWidth(34);
                block.setMinWidth(34);
                block.setPrefHeight(38);
                block.setMinHeight(38);
                block.setStyle("-fx-background-color: " + color + ";");
                HBox.setHgrow(block, Priority.ALWAYS);
                swatch.getChildren().add(block);
            }

            Label name = label(theme.getDisplayName(), "theme-card-title");
            Label desc = label(theme.getDescription(), "theme-card-desc");
            desc.setWrapText(true);

            VBox card = new VBox(swatch, name, desc);
            card.getStyleClass().add("theme-card");
            card.setPrefWidth(160);
            card.setFocusTraversable(true);
            card.setOnMouseClicked(event -> ThemeManager.setTheme(theme));
            card.setOnKeyPressed(event -> {
                if (event.getCode() == javafx.scene.input.KeyCode.ENTER
                        || event.getCode() == javafx.scene.input.KeyCode.SPACE) {
                    ThemeManager.setTheme(theme);
                }
            });

            cards.put(theme, card);
            themes.getChildren().add(card);
        }

        Runnable refreshSelection = () -> {
            for (Map.Entry<Theme, VBox> entry : cards.entrySet()) {
                entry.getValue().getStyleClass().remove("selected");
                if (entry.getKey() == ThemeManager.getTheme()) {
                    entry.getValue().getStyleClass().add("selected");
                }
            }
        };

        refreshSelection.run();
        ThemeManager.addListener(newTheme -> refreshSelection.run());

        VBox card = new VBox(10, title, description, themes);
        card.getStyleClass().add("form-card");
        return card;
    }

    public static HBox sectionHeading(String iconName, String title) {

        HBox heading = new HBox(9, iconBox(iconName, 18), label(title, "section-title"));
        heading.setAlignment(Pos.CENTER_LEFT);
        return heading;
    }

    public static void styleDialog(Alert alert) {

        if (alert != null) {
            ThemeManager.styleDialog(alert.getDialogPane());
        }
    }

    public static void styleCard(Node node) {

        if (node != null) {
            node.getStyleClass().add("card");
        }
    }
}
