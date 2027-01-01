package sams.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import sams.model.Student;
import sams.service.AuthenticationService;
import sams.service.StudentService;

public class AdminStudentView extends VBox {

    private final AuthenticationService authenticationService;
    private final StudentService studentService;

    private TextField idField;
    private TextField nameField;
    private TextField usernameField;
    private PasswordField passwordField;
    private TextField emailField;
    private TextField phoneField;
    private TextField programField;
    private TextField yearField;

    private TextField searchField;
    private TableView<Student> studentTable;

    public AdminStudentView(Runnable backAction) {

        authenticationService = new AuthenticationService();
        studentService = new StudentService();

        setSpacing(16);
        setPadding(new Insets(0));

        // STUDENT ACCOUNT FORM

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(12);
        form.setPadding(new Insets(22));
        form.getStyleClass().add("form-card");

        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setMinWidth(130);
        labelColumn.setPrefWidth(140);

        ColumnConstraints inputColumn = new ColumnConstraints();
        inputColumn.setHgrow(Priority.ALWAYS);
        inputColumn.setFillWidth(true);

        form.getColumnConstraints().addAll(labelColumn, inputColumn);

        idField = createField("Example: STU001");
        nameField = createField("Student full name");
        usernameField = createField("Login username");

        passwordField = new PasswordField();
        passwordField.setPromptText("Login password");
        passwordField.setPrefHeight(38);

        emailField = createField("Email address");
        phoneField = createField("Phone number");
        programField = createField("Academic program");
        yearField = createField("Example: 1");

        addRow(form, 0, "Student ID", idField);
        addRow(form, 1, "Full Name", nameField);
        addRow(form, 2, "Username", usernameField);
        addRow(form, 3, "Password", passwordField);
        addRow(form, 4, "Email", emailField);
        addRow(form, 5, "Phone Number", phoneField);
        addRow(form, 6, "Program", programField);
        addRow(form, 7, "Academic Year", yearField);

        Button createButton = new Button("Create Student");
        createButton.getStyleClass().add("primary-button");
        createButton.setGraphic(Ui.iconBox("add", 16));
        createButton.setGraphicTextGap(8);
        createButton.setOnAction(event -> createStudent());

        HBox formActions = new HBox(createButton);
        formActions.setAlignment(Pos.CENTER_LEFT);
        form.add(formActions, 1, 8);

        // STUDENT TABLE

        searchField = createField("Search student by name");
        searchField.setPrefWidth(300);
        searchField.setMaxWidth(340);

        Button searchButton = new Button("Search");
        searchButton.getStyleClass().add("secondary-button");
        searchButton.setGraphic(Ui.iconBox("search", 16));
        searchButton.setGraphicTextGap(8);
        searchButton.setOnAction(event -> searchStudents());

        Button showAllButton = new Button("Show All");
        showAllButton.getStyleClass().add("secondary-button");
        showAllButton.setOnAction(event -> {
            searchField.clear();
            refreshStudentTable();
        });

        HBox searchBar = new HBox(10, searchField, searchButton, showAllButton);
        searchBar.setAlignment(Pos.CENTER_LEFT);

        studentTable = new TableView<>();
        studentTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        TableColumn<Student, String> idColumn =
                new TableColumn<>("Student ID");

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getUserId()
                )
        );

        TableColumn<Student, String> nameColumn =
                new TableColumn<>("Full Name");

        nameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getFullName()
                )
        );

        TableColumn<Student, String> usernameColumn =
                new TableColumn<>("Username");

        usernameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getUserName()
                )
        );

        TableColumn<Student, String> emailColumn =
                new TableColumn<>("Email");

        emailColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getEmail()
                )
        );

        TableColumn<Student, String> programColumn =
                new TableColumn<>("Program");

        programColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getProgram()
                )
        );

        TableColumn<Student, String> yearColumn =
                new TableColumn<>("Academic Year");

        yearColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getAcademicYear())
                )
        );

        studentTable.getColumns().addAll(
                idColumn,
                nameColumn,
                usernameColumn,
                emailColumn,
                programColumn,
                yearColumn
        );

        studentTable.setPlaceholder(Ui.label("No students registered yet.", "muted"));
        studentTable.setPrefHeight(330);
        studentTable.setMinHeight(240);

        refreshStudentTable();

        getChildren().addAll(
                Ui.pageHeader(
                        "Student Management",
                        "Create student accounts, view registered students, and search by name."
                ),
                Ui.sectionHeading("add", "Create Student Account"),
                form,
                Ui.sectionHeading("people", "Registered Students"),
                searchBar,
                studentTable
        );
    }

    private void createStudent() {

        try {

            String id = idField.getText().trim();
            String name = nameField.getText().trim();
            String username = usernameField.getText().trim();
            String password = passwordField.getText();
            String email = emailField.getText().trim();
            String phone = phoneField.getText().trim();
            String program = programField.getText().trim();
            String yearText = yearField.getText().trim();

            if (id.isEmpty() || name.isEmpty()
                    || username.isEmpty() || password.trim().isEmpty()
                    || email.isEmpty() || program.isEmpty()
                    || yearText.isEmpty()) {

                showMessage(
                        Alert.AlertType.WARNING,
                        "Please complete all required student fields."
                );
                return;
            }

            int academicYear = Integer.parseInt(yearText);

            if (academicYear < 1) {
                showMessage(
                        Alert.AlertType.WARNING,
                        "Academic year must be 1 or higher."
                );
                return;
            }

            if (studentService.getStudentById(id) != null) {
                showMessage(
                        Alert.AlertType.ERROR,
                        "Student ID already exists: " + id
                );
                return;
            }

            for (sams.model.User existing :
                    authenticationService.getAllUsers()) {
                if (existing != null
                        && existing.getUserName().equalsIgnoreCase(username)) {
                    showMessage(
                            Alert.AlertType.ERROR,
                            "Username already exists: " + username
                    );
                    return;
                }
            }

            Student student = new Student(
                    id,
                    username,
                    password,
                    name,
                    email,
                    phone,
                    program,
                    academicYear,
                    "Active"
            );

            authenticationService.registerUser(student);

            try {
                studentService.addStudent(student);
            } catch (RuntimeException e) {
                // Roll back the login account so no incomplete account remains.
                authenticationService.removeUser(student.getUserId());
                throw e;
            }

            refreshStudentTable();
            clearForm();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Student account created successfully.\n"
                            + "Username: " + username
                            + "\nThe student can now log in."
            );

        } catch (NumberFormatException e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Academic year must be a whole number."
            );

        } catch (IllegalArgumentException e) {

            showMessage(Alert.AlertType.ERROR, e.getMessage());

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Could not create student: " + e.getMessage()
            );
        }
    }

    private void refreshStudentTable() {

        studentTable.setItems(
                FXCollections.observableArrayList(
                        studentService.getAllStudents()
                )
        );
    }

    private void searchStudents() {

        String search = searchField.getText();

        if (search == null || search.trim().isEmpty()) {
            refreshStudentTable();
            return;
        }

        studentTable.setItems(
                FXCollections.observableArrayList(
                        studentService.searchStudentByName(search)
                )
        );
    }

    private void clearForm() {

        idField.clear();
        nameField.clear();
        usernameField.clear();
        passwordField.clear();
        emailField.clear();
        phoneField.clear();
        programField.clear();
        yearField.clear();
    }

    private TextField createField(String prompt) {

        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setPrefHeight(38);
        field.setMaxWidth(Double.MAX_VALUE);

        return field;
    }

    private void addRow(
            GridPane form,
            int row,
            String labelText,
            javafx.scene.Node input) {

        Label label = Ui.label(labelText, "form-label");

        GridPane.setHgrow(input, Priority.ALWAYS);

        form.add(label, 0, row);
        form.add(input, 1, row);
    }

    private void showMessage(Alert.AlertType type, String message) {

        Alert alert = new Alert(type);
        Ui.styleDialog(alert);
        alert.setTitle("Student Management");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
