package sams.ui;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import sams.model.AttendanceRecord;
import sams.model.Course;
import sams.model.Enrollment;
import sams.model.Student;
import sams.service.AttendanceService;
import sams.service.CourseService;
import sams.service.EnrollmentService;

public class AdminAttendanceView extends BorderPane {

    private final AttendanceService attendanceService;
    private final EnrollmentService enrollmentService;
    private final CourseService courseService;

    private final ComboBox<Course> courseComboBox;
    private final DatePicker datePicker;

    private final TableView<AttendanceRow> attendanceTable;
    private final ObservableList<AttendanceRow> attendanceRows;

    private final Runnable onBack;

    public AdminAttendanceView(Runnable onBack) {

        this.onBack = onBack;

        attendanceService = new AttendanceService();
        enrollmentService = new EnrollmentService();
        courseService = new CourseService();

        courseComboBox = new ComboBox<>();
        datePicker = new DatePicker(LocalDate.now());

        attendanceTable = new TableView<>();
        attendanceRows = FXCollections.observableArrayList();

        createView();
        loadCourses();
    }

    private void createView() {

        Label heading = Ui.label("Attendance Management", "page-title");

        Label description = Ui.label(
                "Record and update attendance for enrolled students.",
                "page-subtitle"
        );

        courseComboBox.setPromptText("Select Course");
        courseComboBox.setPrefWidth(280);
        courseComboBox.setPrefHeight(38);

        courseComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);

                if (empty || course == null) {
                    setText(null);
                } else {
                    setText(course.getCourseCode() + " - "
                            + course.getCourseName());
                }
            }
        });

        courseComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);

                if (empty || course == null) {
                    setText("Select Course");
                } else {
                    setText(course.getCourseCode() + " - "
                            + course.getCourseName());
                }
            }
        });

        datePicker.setPrefWidth(160);
        datePicker.setPrefHeight(38);

        Button loadButton = new Button("Load Students");
        loadButton.getStyleClass().add("secondary-button");
        loadButton.setGraphic(Ui.iconBox("refresh", 16));
        loadButton.setGraphicTextGap(8);
        loadButton.setOnAction(event -> loadStudents());

        HBox selectionBox = new HBox(
                12,
                Ui.label("Course", "form-label"),
                courseComboBox,
                Ui.label("Date", "form-label"),
                datePicker,
                loadButton
        );

        selectionBox.setAlignment(Pos.CENTER_LEFT);
        selectionBox.setPadding(new Insets(16, 18, 16, 18));
        selectionBox.getStyleClass().add("form-card");

        createAttendanceTable();

        Button saveButton = new Button("Save / Update Attendance");
        saveButton.getStyleClass().add("primary-button");
        saveButton.setGraphic(Ui.iconBox("check", 16));
        saveButton.setGraphicTextGap(8);
        saveButton.setOnAction(event -> saveAttendance());

        Button deleteButton = new Button("Delete Selected Record");
        deleteButton.getStyleClass().add("danger-button");
        deleteButton.setGraphic(Ui.iconBox("delete", 16));
        deleteButton.setGraphicTextGap(8);
        deleteButton.setOnAction(event -> deleteSelectedRecord());

        HBox actionBox = new HBox(12, saveButton, deleteButton);
        actionBox.setAlignment(Pos.CENTER_RIGHT);

        Label instruction = Ui.label(
                "Choose a status for every enrolled student, then save attendance.",
                "muted"
        );

        VBox content = new VBox(
                16,
                new VBox(4, heading, description),
                selectionBox,
                instruction,
                attendanceTable,
                actionBox
        );

        content.setPadding(new Insets(0));
        VBox.setVgrow(attendanceTable, Priority.ALWAYS);

        setCenter(content);

        courseComboBox.setOnAction(event -> loadStudents());
        datePicker.setOnAction(event -> loadStudents());
    }

    private void createAttendanceTable() {

        attendanceTable.setEditable(true);
        attendanceTable.setItems(attendanceRows);
        attendanceTable.setPlaceholder(Ui.label(
                "Select a course and date to load enrolled students.", "muted"));

        TableColumn<AttendanceRow, String> idColumn =
                new TableColumn<>("Student ID");

        idColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue().getStudent().getUserId()
                )
        );

        TableColumn<AttendanceRow, String> nameColumn =
                new TableColumn<>("Student Name");

        nameColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(
                        cell.getValue().getStudent().getFullName()
                )
        );

        TableColumn<AttendanceRow, String> statusColumn =
                new TableColumn<>("Attendance Status");

        statusColumn.setCellValueFactory(cell ->
                cell.getValue().statusProperty()
        );

        statusColumn.setCellFactory(
                ComboBoxTableCell.forTableColumn(
                        "Present",
                        "Absent",
                        "Late"
                )
        );

        statusColumn.setOnEditCommit(event -> {
            AttendanceRow row = event.getRowValue();
            row.setStatus(event.getNewValue());
        });

        idColumn.setPrefWidth(180);
        nameColumn.setPrefWidth(300);
        statusColumn.setPrefWidth(220);

        attendanceTable.getColumns().addAll(
                idColumn,
                nameColumn,
                statusColumn
        );

        attendanceTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
        attendanceTable.setMinHeight(240);
    }

    private void loadCourses() {

        courseComboBox.getItems().clear();

        List<Course> courses = courseService.getAllCourses();

        if (courses != null) {
            courseComboBox.getItems().addAll(courses);
        }
    }

    private void loadStudents() {

        attendanceRows.clear();

        Course selectedCourse = courseComboBox.getValue();
        LocalDate selectedDate = datePicker.getValue();

        if (selectedCourse == null || selectedDate == null) {
            return;
        }

        List<AttendanceRecord> existingRecords =
                attendanceService.getCourseAttendance(
                        selectedCourse.getCourseCode()
                );

        List<Enrollment> enrollments =
                enrollmentService.getAllEnrollments();

        List<String> addedStudentIds = new ArrayList<>();

        for (Enrollment enrollment : enrollments) {

            if (enrollment == null
                    || enrollment.getStudent() == null
                    || enrollment.getCourse() == null) {
                continue;
            }

            if (!"Enrolled".equalsIgnoreCase(enrollment.getStatus())) {
                continue;
            }

            if (!enrollment.getCourse().getCourseCode()
                    .equalsIgnoreCase(selectedCourse.getCourseCode())) {
                continue;
            }

            Student student = enrollment.getStudent();

            if (addedStudentIds.contains(student.getUserId())) {
                continue;
            }

            addedStudentIds.add(student.getUserId());

            AttendanceRecord existingRecord =
                    findExistingRecord(
                            existingRecords,
                            student.getUserId(),
                            selectedDate
                    );

            String status = existingRecord == null
                    ? null
                    : existingRecord.getStatus();

            attendanceRows.add(
                    new AttendanceRow(student, existingRecord, status)
            );
        }

        attendanceTable.refresh();
    }

    private AttendanceRecord findExistingRecord(
            List<AttendanceRecord> records,
            String studentId,
            LocalDate date) {

        if (records == null) {
            return null;
        }

        for (AttendanceRecord record : records) {

            if (record == null || record.getStudent() == null) {
                continue;
            }

            if (record.getStudent().getUserId().equals(studentId)
                    && record.getAttendanceDate().equals(date)) {
                return record;
            }
        }

        return null;
    }

    private void saveAttendance() {

        Course selectedCourse = courseComboBox.getValue();
        LocalDate selectedDate = datePicker.getValue();

        if (selectedCourse == null || selectedDate == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Missing Information",
                    "Please select a course and date."
            );
            return;
        }

        if (attendanceRows.isEmpty()) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "No Students",
                    "There are no enrolled students for this course."
            );
            return;
        }

        for (AttendanceRow row : attendanceRows) {

            if (row.getStatus() == null
                    || row.getStatus().isBlank()) {

                showMessage(
                        Alert.AlertType.WARNING,
                        "Missing Attendance",
                        "Please select an attendance status for every student."
                );
                return;
            }
        }

        try {

            for (AttendanceRow row : attendanceRows) {

                AttendanceRecord record = new AttendanceRecord(
                        row.getExistingRecord() == null
                                ? "ATT-" + UUID.randomUUID()
                                : row.getExistingRecord().getAttendanceId(),
                        row.getStudent(),
                        selectedCourse,
                        selectedDate,
                        row.getStatus()
                );

                if (row.getExistingRecord() == null) {
                    attendanceService.addAttendanceRecord(record);
                } else {
                    attendanceService.updateAttendanceRecord(record);
                }

                row.setExistingRecord(record);
            }

            attendanceTable.refresh();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Success",
                    "Attendance has been saved successfully."
            );

        } catch (Exception exception) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Save Failed",
                    exception.getMessage()
            );
        }
    }

    private void deleteSelectedRecord() {

        AttendanceRow selectedRow =
                attendanceTable.getSelectionModel().getSelectedItem();

        if (selectedRow == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select a student record first."
            );
            return;
        }

        if (selectedRow.getExistingRecord() == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "No Saved Record",
                    "This student's attendance has not been saved yet."
            );
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        Ui.styleDialog(confirmation);
        confirmation.setTitle("Delete Attendance");
        confirmation.setHeaderText("Delete this attendance record?");
        confirmation.setContentText(
                "Student: " + selectedRow.getStudent().getFullName()
        );

        confirmation.showAndWait().ifPresent(response -> {

            if (response == javafx.scene.control.ButtonType.OK) {

                attendanceService.deleteAttendanceRecord(
                        selectedRow.getExistingRecord().getAttendanceId()
                );

                loadStudents();

                showMessage(
                        Alert.AlertType.INFORMATION,
                        "Deleted",
                        "Attendance record deleted successfully."
                );
            }
        });
    }

    private void showMessage(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);
        Ui.styleDialog(alert);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static class AttendanceRow {

        private final Student student;
        private AttendanceRecord existingRecord;
        private final StringProperty status;

        public AttendanceRow(
                Student student,
                AttendanceRecord existingRecord,
                String status) {

            this.student = student;
            this.existingRecord = existingRecord;
            this.status = new SimpleStringProperty(status);
        }

        public Student getStudent() {
            return student;
        }

        public AttendanceRecord getExistingRecord() {
            return existingRecord;
        }

        public void setExistingRecord(AttendanceRecord existingRecord) {
            this.existingRecord = existingRecord;
        }

        public String getStatus() {
            return status.get();
        }

        public void setStatus(String status) {
            this.status.set(status);
        }

        public StringProperty statusProperty() {
            return status;
        }
    }
}
