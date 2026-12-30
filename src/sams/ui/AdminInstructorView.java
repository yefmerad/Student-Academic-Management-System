package sams.ui;

import java.util.ArrayList;
import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import sams.model.Course;
import sams.model.Instructor;
import sams.model.User;
import sams.service.AuthenticationService;
import sams.service.CourseInstructorService;
import sams.service.CourseService;

public class AdminInstructorView extends BorderPane {

    private final AuthenticationService authenticationService;
    private final CourseService courseService;
    private final CourseInstructorService courseInstructorService;

    private TextField idField;
    private TextField nameField;
    private TextField usernameField;
    private PasswordField passwordField;
    private TextField emailField;
    private TextField phoneField;
    private TextField departmentField;
    private TextField specializationField;

    private TableView<Instructor> instructorTable;
    private ComboBox<Course> courseBox;

    private final Runnable backAction;

    public AdminInstructorView(Runnable backAction) {

        this.backAction = backAction;

        authenticationService = new AuthenticationService();
        courseService = new CourseService();
        courseInstructorService = new CourseInstructorService();

        getStyleClass().add("app-root");

        createView();
    }

    private void createView() {

        VBox content = new VBox(16);
        content.setPadding(new Insets(0));

        // Instructor registration form

        GridPane form = createForm();

        idField = field("Example: INS001");
        nameField = field("Instructor full name");
        usernameField = field("Login username");

        passwordField = new PasswordField();
        passwordField.setPromptText("Login password");
        passwordField.setPrefHeight(38);

        emailField = field("Email address");
        phoneField = field("Phone number");
        departmentField = field("Department");
        specializationField = field("Specialization");

        addRow(form, 0, "Instructor ID", idField);
        addRow(form, 1, "Full Name", nameField);
        addRow(form, 2, "Username", usernameField);
        addRow(form, 3, "Password", passwordField);
        addRow(form, 4, "Email", emailField);
        addRow(form, 5, "Phone Number", phoneField);
        addRow(form, 6, "Department", departmentField);
        addRow(form, 7, "Specialization", specializationField);

        Button createButton = new Button("Create Instructor");
        createButton.getStyleClass().add("primary-button");
        createButton.setGraphic(Ui.iconBox("add", 16));
        createButton.setGraphicTextGap(8);
        createButton.setOnAction(event -> createInstructor());

        HBox createActions = new HBox(createButton);
        createActions.setAlignment(Pos.CENTER_LEFT);
        form.add(createActions, 1, 8);

        // Instructor table

        instructorTable = new TableView<>();

        instructorTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        TableColumn<Instructor, String> idColumn =
                new TableColumn<>("Instructor ID");

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getUserId()
                )
        );

        TableColumn<Instructor, String> nameColumn =
                new TableColumn<>("Full Name");

        nameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getFullName()
                )
        );

        TableColumn<Instructor, String> usernameColumn =
                new TableColumn<>("Username");

        usernameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getUserName()
                )
        );

        TableColumn<Instructor, String> departmentColumn =
                new TableColumn<>("Department");

        departmentColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getDepartment()
                )
        );

        TableColumn<Instructor, String> emailColumn =
                new TableColumn<>("Email");

        emailColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getEmail()
                )
        );

        TableColumn<Instructor, String> coursesColumn =
                new TableColumn<>("Assigned Courses");

        coursesColumn.setCellValueFactory(data -> {

            Instructor instructor = data.getValue();

            List<String> courseCodes = new ArrayList<>();

            for (Course course : courseService.getAllCourses()) {

                String assignedInstructor =
                        courseInstructorService.getInstructorIdForCourse(
                                course.getCourseCode()
                        );

                if (assignedInstructor != null
                        && assignedInstructor.equalsIgnoreCase(
                                instructor.getUserId())) {

                    courseCodes.add(course.getCourseCode());
                }
            }

            return new SimpleStringProperty(
                    courseCodes.isEmpty()
                            ? "Not assigned"
                            : String.join(", ", courseCodes)
            );
        });

        instructorTable.getColumns().addAll(
                idColumn,
                nameColumn,
                usernameColumn,
                departmentColumn,
                emailColumn,
                coursesColumn
        );

        styleTable(instructorTable);

        refreshInstructorTable();

        // Course assignment

        GridPane assignmentForm = createForm();

        courseBox = new ComboBox<>();

        courseBox.setPromptText("Select a course");
        courseBox.setMaxWidth(Double.MAX_VALUE);
        courseBox.setPrefHeight(38);

        courseBox.setCellFactory(listView ->
                new ListCell<>() {

                    @Override
                    protected void updateItem(
                            Course course,
                            boolean empty) {

                        super.updateItem(course, empty);

                        setText(empty || course == null
                                ? null
                                : course.getCourseCode() + " - "
                                        + course.getCourseName());
                    }
                }
        );

        courseBox.setButtonCell(new ListCell<>() {

            @Override
            protected void updateItem(Course course, boolean empty) {

                super.updateItem(course, empty);

                setText(empty || course == null
                        ? "Select a course"
                        : course.getCourseCode() + " - "
                                + course.getCourseName());
            }
        });

        refreshCourseBox();

        addRow(assignmentForm, 0, "Course", courseBox);

        Button assignButton = new Button("Assign Selected Course");
        assignButton.getStyleClass().add("primary-button");
        assignButton.setGraphic(Ui.iconBox("check", 16));
        assignButton.setGraphicTextGap(8);
        assignButton.setOnAction(event -> assignCourse());

        HBox assignActions = new HBox(assignButton);
        assignActions.setAlignment(Pos.CENTER_LEFT);
        assignmentForm.add(assignActions, 1, 1);

        Button removeButton = new Button("Remove Course Assignment");
        removeButton.getStyleClass().add("danger-button");
        removeButton.setGraphic(Ui.iconBox("delete", 16));
        removeButton.setGraphicTextGap(8);
        removeButton.setOnAction(event -> removeAssignment());

        HBox removeActions = new HBox(removeButton);
        removeActions.setAlignment(Pos.CENTER_LEFT);
        assignmentForm.add(removeActions, 1, 2);

        Label assignmentHint = Ui.label(
                "Select an instructor in the table, then choose a course to assign or remove.",
                "muted"
        );
        assignmentHint.setWrapText(true);

        content.getChildren().addAll(
                Ui.pageHeader(
                        "Instructor Management",
                        "Create instructor accounts and assign courses."
                ),
                Ui.sectionHeading("add", "Create Instructor Account"),
                form,
                Ui.sectionHeading("person", "Registered Instructors"),
                instructorTable,
                Ui.sectionHeading("book", "Assign Course"),
                assignmentHint,
                assignmentForm
        );

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("content-scroll");

        setCenter(scrollPane);
    }

    private void createInstructor() {

        try {

            String id = idField.getText().trim();
            String name = nameField.getText().trim();
            String username = usernameField.getText().trim();
            String password = passwordField.getText();
            String email = emailField.getText().trim();
            String phone = phoneField.getText().trim();
            String department = departmentField.getText().trim();
            String specialization =
                    specializationField.getText().trim();

            if (id.isEmpty()
                    || name.isEmpty()
                    || username.isEmpty()
                    || password.trim().isEmpty()
                    || email.isEmpty()
                    || department.isEmpty()
                    || specialization.isEmpty()) {

                showMessage(
                        Alert.AlertType.WARNING,
                        "Please complete all required instructor fields."
                );
                return;
            }

            Instructor instructor = new Instructor(
                    id,
                    username,
                    password,
                    name,
                    email,
                    phone,
                    department,
                    specialization
            );

            authenticationService.registerUser(instructor);

            refreshInstructorTable();
            clearForm();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Instructor account created successfully."
            );

        } catch (IllegalArgumentException e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    e.getMessage()
            );

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Could not create instructor: " + e.getMessage()
            );
        }
    }

    private void assignCourse() {

        Instructor selectedInstructor =
                instructorTable.getSelectionModel().getSelectedItem();

        Course selectedCourse = courseBox.getValue();

        if (selectedInstructor == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Please select an instructor from the table."
            );
            return;
        }

        if (selectedCourse == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Please select a course."
            );
            return;
        }

        try {

            String currentInstructor =
                    courseInstructorService.getInstructorIdForCourse(
                            selectedCourse.getCourseCode()
                    );

            if (currentInstructor != null) {

                if (currentInstructor.equalsIgnoreCase(
                        selectedInstructor.getUserId())) {

                    showMessage(
                            Alert.AlertType.INFORMATION,
                            "This instructor is already assigned to this course."
                    );
                    return;
                }

                Alert confirmation =
                        new Alert(Alert.AlertType.CONFIRMATION);
                Ui.styleDialog(confirmation);

                confirmation.setTitle("Replace Course Assignment");
                confirmation.setHeaderText(null);

                confirmation.setContentText(
                        "This course is already assigned to another instructor. "
                                + "Do you want to replace that assignment?"
                );

                if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                        != ButtonType.OK) {
                    return;
                }
            }

            courseInstructorService.assignInstructor(
                    selectedCourse.getCourseCode(),
                    selectedInstructor.getUserId()
            );

            refreshInstructorTable();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    selectedCourse.getCourseCode()
                            + " assigned to "
                            + selectedInstructor.getFullName()
                            + " successfully."
            );

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Could not assign course: " + e.getMessage()
            );
        }
    }

    private void removeAssignment() {

        Course selectedCourse = courseBox.getValue();

        if (selectedCourse == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Please select a course first."
            );
            return;
        }

        String assignedInstructor =
                courseInstructorService.getInstructorIdForCourse(
                        selectedCourse.getCourseCode()
                );

        if (assignedInstructor == null) {
            showMessage(
                    Alert.AlertType.INFORMATION,
                    "This course has no instructor assignment."
            );
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        Ui.styleDialog(confirmation);
        confirmation.setTitle("Remove Course Assignment");
        confirmation.setHeaderText(null);
        confirmation.setContentText(
                "Remove the instructor assignment for "
                        + selectedCourse.getCourseCode() + "?"
        );

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {

            courseInstructorService.removeAssignment(
                    selectedCourse.getCourseCode()
            );

            refreshInstructorTable();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Course assignment removed successfully."
            );

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Could not remove assignment: " + e.getMessage()
            );
        }
    }

    private void refreshInstructorTable() {

        List<User> users = authenticationService.getAllUsers();

        List<Instructor> instructors = new ArrayList<>();

        for (User user : users) {

            if (user instanceof Instructor instructor) {
                instructors.add(instructor);
            }
        }

        instructorTable.setItems(
                FXCollections.observableArrayList(instructors)
        );

        instructorTable.refresh();
    }

    private void refreshCourseBox() {

        courseBox.setItems(
                FXCollections.observableArrayList(
                        courseService.getAllCourses()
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
        departmentField.clear();
        specializationField.clear();
    }

    private GridPane createForm() {

        GridPane form = new GridPane();

        form.setHgap(16);
        form.setVgap(12);
        form.setPadding(new Insets(22));
        form.getStyleClass().add("form-card");

        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setMinWidth(140);
        labelColumn.setPrefWidth(150);

        ColumnConstraints inputColumn = new ColumnConstraints();
        inputColumn.setHgrow(Priority.ALWAYS);
        inputColumn.setFillWidth(true);

        form.getColumnConstraints().addAll(labelColumn, inputColumn);

        return form;
    }

    private TextField field(String prompt) {

        TextField field = new TextField();

        field.setPromptText(prompt);
        field.setPrefHeight(38);

        return field;
    }

    private void addRow(
            GridPane form,
            int row,
            String labelText,
            Node input) {

        Label label = Ui.label(labelText, "form-label");

        form.add(label, 0, row);
        form.add(input, 1, row);

        GridPane.setHgrow(input, Priority.ALWAYS);
    }

    private void styleTable(TableView<?> table) {

        table.setPlaceholder(Ui.label("No instructors registered yet.", "muted"));
        table.setPrefHeight(300);
        table.setMinHeight(220);
    }

    private void showMessage(
            Alert.AlertType type,
            String message) {

        Alert alert = new Alert(type);
        Ui.styleDialog(alert);

        alert.setTitle("SAMS");
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
