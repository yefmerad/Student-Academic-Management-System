package sams.ui;

import java.util.HashMap;
import java.util.Map;

import sams.model.Student;
import sams.model.Administrator;
import sams.model.Instructor;
import sams.model.User;

import sams.service.AuthenticationService;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class LoginView extends StackPane {

    private final AuthenticationService authenticationService;

    private final TextField usernameField;
    private final PasswordField passwordField;
    private final TextField visiblePasswordField;

    private final Label messageLabel;

    private final Button loginButton;
    private final Button togglePasswordButton;

    public LoginView() {

        authenticationService = new AuthenticationService();

        getStyleClass().add("login-root");

        // ---------- Brand panel (left) ----------

        Label brandTitle = Ui.label("SAMS", "brand-title");
        brandTitle.setStyle("-fx-font-size: 22px; -fx-text-fill: -fx-sams-hero-text;");

        Label brandLetter = new Label("S");
        brandLetter.setStyle("-fx-text-fill: white; -fx-font-size: 17px; -fx-font-weight: bold;");
        StackPane brandBadge = new StackPane(brandLetter);
        brandBadge.getStyleClass().add("brand-badge");

        HBox brandRow = new HBox(11, brandBadge, brandTitle);
        brandRow.setAlignment(Pos.CENTER_LEFT);

        Label heroTitle = Ui.label(
                "Your academic life,\nbeautifully organised.",
                "login-hero-title"
        );

        Label heroSubtitle = Ui.label(
                "Student Academic Management System",
                "login-hero-subtitle"
        );

        VBox heroFeatures = new VBox(16,
                createHeroFeature("book", "Courses, assignments, exams and projects"),
                createHeroFeature("star", "Grades, GPA and academic transcript"),
                createHeroFeature("attendance", "Attendance tracking and alerts"),
                createHeroFeature("palette", "Five professional themes")
        );

        Region heroSpacer = Ui.vSpacer();

        VBox hero = new VBox(18, brandRow, heroSpacer, heroTitle, heroSubtitle, heroFeatures);
        hero.getStyleClass().add("login-hero");
        hero.setPrefWidth(500);
        hero.setMinWidth(380);
        hero.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(hero, Priority.ALWAYS);

        // ---------- Login card (right) ----------

        Label welcomeLabel = Ui.label("Welcome back", "login-title");

        Label descriptionLabel = Ui.label(
                "Sign in to access your academic dashboard.",
                "page-subtitle"
        );

        Label usernameLabel = Ui.label("Username", "form-label");

        usernameField = new TextField();
        usernameField.setPromptText("Enter your username");
        usernameField.setPrefHeight(44);
        usernameField.getStyleClass().add("login-input");
        usernameField.setMaxWidth(Double.MAX_VALUE);

        Label passwordLabel = Ui.label("Password", "form-label");

        passwordField = new PasswordField();
        passwordField.setPromptText("Enter your password");
        passwordField.setPrefHeight(44);
        passwordField.getStyleClass().add("login-input");
        passwordField.setMaxWidth(Double.MAX_VALUE);

        visiblePasswordField = new TextField();
        visiblePasswordField.setPromptText("Enter your password");
        visiblePasswordField.setPrefHeight(44);
        visiblePasswordField.getStyleClass().add("login-input");
        visiblePasswordField.setMaxWidth(Double.MAX_VALUE);
        visiblePasswordField.setManaged(false);
        visiblePasswordField.setVisible(false);

        togglePasswordButton = new Button("Show");
        togglePasswordButton.setGraphic(Ui.iconBox("eye", 16));
        togglePasswordButton.getStyleClass().add("ghost-button");
        togglePasswordButton.setFocusTraversable(false);

        togglePasswordButton.setOnAction(event -> {

            if (passwordField.isVisible()) {

                visiblePasswordField.setText(passwordField.getText());

                passwordField.setVisible(false);
                passwordField.setManaged(false);

                visiblePasswordField.setVisible(true);
                visiblePasswordField.setManaged(true);

                togglePasswordButton.setText("Hide");

            } else {

                passwordField.setText(visiblePasswordField.getText());

                visiblePasswordField.setVisible(false);
                visiblePasswordField.setManaged(false);

                passwordField.setVisible(true);
                passwordField.setManaged(true);

                togglePasswordButton.setText("Show");
            }
        });

        StackPane passwordStack = new StackPane(
                passwordField,
                visiblePasswordField
        );

        HBox passwordBox = new HBox(8, passwordStack, togglePasswordButton);
        passwordBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(passwordStack, Priority.ALWAYS);

        messageLabel = Ui.label("", "form-error");
        messageLabel.setWrapText(true);
        messageLabel.setMinHeight(18);

        loginButton = new Button("SIGN IN");
        loginButton.setPrefHeight(46);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.getStyleClass().addAll("primary-button", "login-button");
        loginButton.setDefaultButton(true);

        loginButton.setOnAction(event -> login());

        usernameField.setOnAction(event -> passwordField.requestFocus());
        passwordField.setOnAction(event -> login());
        visiblePasswordField.setOnAction(event -> login());

        VBox loginCard = new VBox(6,
                welcomeLabel,
                descriptionLabel,
                spacer(8),
                usernameLabel,
                usernameField,
                spacer(4),
                passwordLabel,
                passwordBox,
                messageLabel,
                spacer(2),
                loginButton
        );

        loginCard.getStyleClass().add("login-card");
        loginCard.setAlignment(Pos.TOP_LEFT);

        Label footer = Ui.label(
                "SAMS \u00A9 2026  |  Student Academic Management System",
                "login-footer"
        );

        HBox themeDots = createThemeDots();

        VBox panelContent = new VBox(18, loginCard, themeDots, footer);
        panelContent.setAlignment(Pos.CENTER);
        panelContent.setFillWidth(false);

        StackPane loginPanel = new StackPane(panelContent);
        loginPanel.getStyleClass().add("login-panel");
        loginPanel.setMinWidth(420);
        loginPanel.setPrefWidth(520);

        HBox layout = new HBox(hero, loginPanel);
        layout.setAlignment(Pos.CENTER);
        HBox.setHgrow(loginPanel, Priority.ALWAYS);

        // Hide the brand panel on very narrow windows.
        hero.visibleProperty().bind(widthProperty().greaterThan(860));
        hero.managedProperty().bind(widthProperty().greaterThan(860));

        getChildren().add(layout);
    }

    private Region spacer(double height) {

        Region region = new Region();
        region.setMinHeight(height);
        region.setPrefHeight(height);
        return region;
    }

    private HBox createHeroFeature(String iconName, String text) {

        StackPane iconWrap = new StackPane(Ui.iconBox(iconName, 18));
        iconWrap.getStyleClass().add("login-feature-icon");

        HBox row = new HBox(iconWrap, Ui.label(text));
        row.getStyleClass().add("login-feature");
        return row;
    }

    private HBox createThemeDots() {

        HBox dots = new HBox(10);
        dots.setAlignment(Pos.CENTER);

        Map<Theme, Region> dotMap = new HashMap<>();

        for (Theme theme : Theme.values()) {

            Region dot = new Region();
            dot.getStyleClass().add("theme-dot");
            dot.setStyle("-fx-background-color: " + theme.getAccentSwatch() + ";");

            javafx.scene.control.Tooltip tooltip =
                    new javafx.scene.control.Tooltip(theme.getDisplayName());
            javafx.scene.control.Tooltip.install(dot, tooltip);

            dot.setOnMouseClicked(event -> ThemeManager.setTheme(theme));
            dotMap.put(theme, dot);
            dots.getChildren().add(dot);
        }

        Runnable refresh = () -> {
            for (Map.Entry<Theme, Region> entry : dotMap.entrySet()) {
                entry.getValue().getStyleClass().remove("selected");
                if (entry.getKey() == ThemeManager.getTheme()) {
                    entry.getValue().getStyleClass().add("selected");
                }
            }
        };

        refresh.run();
        ThemeManager.addListener(newTheme -> refresh.run());

        return dots;
    }

    private void login() {

        String username = usernameField.getText().trim();

        String password = passwordField.isVisible()
                ? passwordField.getText()
                : visiblePasswordField.getText();

        if (username.isEmpty() || password.isEmpty()) {

            messageLabel.getStyleClass().removeAll("warning-text", "form-error");
            messageLabel.getStyleClass().add("form-error");
            messageLabel.setText(
                    "Please enter your username and password."
            );

            return;
        }

        loginButton.setDisable(true);
        loginButton.setText("SIGNING IN...");
        messageLabel.setText("");

        Platform.runLater(() -> {

            try {
                performLogin(username, password);
            } finally {
                loginButton.setDisable(false);
                loginButton.setText("SIGN IN");
            }
        });
    }

    private void performLogin(String username, String password) {

        User loggedInUser = authenticationService.authenticate(
                username,
                password
        );

        if (loggedInUser == null) {

            messageLabel.getStyleClass().removeAll("warning-text", "form-error");
            messageLabel.getStyleClass().add("form-error");
            messageLabel.setText(
                    "Invalid username or password. Please try again."
            );

            return;
        }

        if (loggedInUser instanceof Student studentUser) {

            getScene().setRoot(
                    new StudentDashboardView(studentUser)
            );

        } else if (loggedInUser instanceof Administrator) {

            getScene().setRoot(
                    new AdminDashboardView()
            );

        } else if (loggedInUser instanceof Instructor instructorUser) {

            getScene().setRoot(
                    new InstructorDashboardView(instructorUser)
            );

        } else {

            messageLabel.getStyleClass().removeAll("form-error");
            messageLabel.getStyleClass().add("warning-text");
            messageLabel.setText(
                    "Your dashboard is not available yet."
            );
        }
    }
}
