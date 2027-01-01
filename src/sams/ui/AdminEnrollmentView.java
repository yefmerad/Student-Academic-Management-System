package sams.ui;

import java.util.Optional;
import java.util.UUID;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import sams.model.Course;
import sams.model.Enrollment;
import sams.model.Student;
import sams.service.CourseService;
import sams.service.EnrollmentService;
import sams.service.StudentService;

public class AdminEnrollmentView extends VBox {

    private final EnrollmentService enrollmentService;
    private final StudentService studentService;
    private final CourseService courseService;

    private final ComboBox<Student> studentBox;
    private final ComboBox<Course> courseBox;

    private final TableView<Enrollment> enrollmentTable;

    private final Runnable onBack;

    public AdminEnrollmentView(Runnable onBack) {

        this.onBack = onBack;

        enrollmentService = new EnrollmentService();
        studentService = new StudentService();
        courseService = new CourseService();

        studentBox = new ComboBox<>();
        courseBox = new ComboBox<>();
        enrollmentTable = new TableView<>();

        createView();
        loadStudents();
        loadCourses();
        refreshTable();
    }

    private void createView() {

        setSpacing(16);
        setPadding(new Insets(0));

        studentBox.setPromptText("Select Student");
        studentBox.setMaxWidth(Double.MAX_VALUE);
        studentBox.setPrefHeight(38);

        studentBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Student student, boolean empty) {
                super.updateItem(student, empty);

                setText(empty || student == null
                        ? null
                        : student.getUserId() + " - "
                                + student.getFullName());
            }
        });

        studentBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Student student, boolean empty) {
                super.updateItem(student, empty);

                setText(empty || student == null
                        ? "Select Student"
                        : student.getUserId() + " - "
                                + student.getFullName());
            }
        });

        courseBox.setPromptText("Select Course");
        courseBox.setMaxWidth(Double.MAX_VALUE);
        courseBox.setPrefHeight(38);

        courseBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);

                setText(empty || course == null
                        ? null
                        : course.getCourseCode() + " - "
                                + course.getCourseName());
            }
        });

        courseBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);

                setText(empty || course == null
                        ? "Select Course"
                        : course.getCourseCode() + " - "
                                + course.getCourseName());
            }
        });

        Button enrollButton = new Button("Enroll Student");
        enrollButton.getStyleClass().add("primary-button");
        enrollButton.setGraphic(Ui.iconBox("add", 16));
        enrollButton.setGraphicTextGap(8);
        enrollButton.setOnAction(event -> enrollStudent());

        HBox.setHgrow(studentBox, Priority.ALWAYS);
        HBox.setHgrow(courseBox, Priority.ALWAYS);

        HBox form = new HBox(12, studentBox, courseBox, enrollButton);
        form.setAlignment(Pos.CENTER_LEFT);
        form.setPadding(new Insets(18));
        form.getStyleClass().add("form-card");

        createEnrollmentTable();

        Button dropButton = new Button("Drop Selected Enrollment");
        dropButton.getStyleClass().add("danger-button");
        dropButton.setGraphic(Ui.iconBox("delete", 16));
        dropButton.setGraphicTextGap(8);
        dropButton.setOnAction(event -> dropEnrollment());

        HBox actions = new HBox(dropButton);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Label tableHeading = Ui.label("Enrollment Records", "section-title");

        getChildren().addAll(
                Ui.pageHeader(
                        "Enrollment Management",
                        "Enroll students in courses and manage their enrollment records."
                ),
                form,
                tableHeading,
                enrollmentTable,
                actions
        );

        VBox.setVgrow(enrollmentTable,
                Priority.ALWAYS);
    }

    private void createEnrollmentTable() {

        enrollmentTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        TableColumn<Enrollment, String> idColumn =
                new TableColumn<>("Enrollment ID");

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getEnrollmentId()
                )
        );

        TableColumn<Enrollment, String> studentColumn =
                new TableColumn<>("Student");

        studentColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getStudent().getFullName()
                )
        );

        TableColumn<Enrollment, String> studentIdColumn =
                new TableColumn<>("Student ID");

        studentIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getStudent().getUserId()
                )
        );

        TableColumn<Enrollment, String> courseColumn =
                new TableColumn<>("Course");

        courseColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getCourse().getCourseCode()
                )
        );

        TableColumn<Enrollment, String> dateColumn =
                new TableColumn<>("Enrollment Date");

        dateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getEnrollmentDate().toString()
                )
        );

        TableColumn<Enrollment, String> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getStatus()
                )
        );

        enrollmentTable.getColumns().addAll(
                idColumn,
                studentColumn,
                studentIdColumn,
                courseColumn,
                dateColumn,
                statusColumn
        );

        enrollmentTable.setPlaceholder(
                Ui.label("No enrollment records yet.", "muted")
        );
        enrollmentTable.setMinHeight(240);
    }

    private void loadStudents() {
        studentBox.setItems(
                FXCollections.observableArrayList(
                        studentService.getAllStudents()
                )
        );
    }

    private void loadCourses() {
        courseBox.setItems(
                FXCollections.observableArrayList(
                        courseService.getAllCourses()
                )
        );
    }

    private void refreshTable() {
        enrollmentTable.setItems(
                FXCollections.observableArrayList(
                        enrollmentService.getAllEnrollments()
                )
        );
    }

    private void enrollStudent() {

        Student student = studentBox.getValue();
        Course course = courseBox.getValue();

        if (student == null || course == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Select both a student and a course."
            );
            return;
        }

        try {

            String enrollmentId =
                    "ENR-" + UUID.randomUUID()
                            .toString().substring(0, 8).toUpperCase();

            enrollmentService.enrollStudent(
                    enrollmentId,
                    student,
                    course
            );

            refreshTable();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    student.getFullName()
                            + " was enrolled in "
                            + course.getCourseCode()
                            + " successfully."
            );

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    e.getMessage()
            );
        }
    }

    private void dropEnrollment() {

        Enrollment selected =
                enrollmentTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Select an enrollment record first."
            );
            return;
        }

        if (!selected.getStatus().equalsIgnoreCase("Enrolled")) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "This enrollment is not active."
            );
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        Ui.styleDialog(confirmation);
        confirmation.setTitle("Drop Enrollment");
        confirmation.setHeaderText(null);
        confirmation.setContentText(
                "Drop " + selected.getStudent().getFullName()
                        + " from " + selected.getCourse().getCourseCode() + "?"
        );

        Optional<ButtonType> response = confirmation.showAndWait();
        if (response.orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {

            enrollmentService.dropCourse(
                    selected.getStudent().getUserId(),
                    selected.getCourse().getCourseCode()
            );

            refreshTable();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Enrollment dropped successfully."
            );

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    e.getMessage()
            );
        }
    }

    private void showMessage(Alert.AlertType type, String message) {

        Alert alert = new Alert(type);
        Ui.styleDialog(alert);
        alert.setTitle("SAMS");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
