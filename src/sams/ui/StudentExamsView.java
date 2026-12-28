/*
 * PURPOSE: Displays exams belonging to courses in which the signed-in
 * student has an active enrollment, and supports exam submission.
 */

package sams.ui;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import sams.model.Student;
import sams.model.Exam;
import sams.model.Enrollment;
import sams.model.ExamSubmission;

import sams.service.ExamService;
import sams.service.EnrollmentService;
import sams.service.ExamSubmissionService;
import sams.storage.DataStorage;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

public class StudentExamsView extends VBox {

    private final Student student;
    private final ExamService examService;
    private final EnrollmentService enrollmentService;
    private final ExamSubmissionService submissionService;

    public StudentExamsView(Student student) {

        this.student = student;
        this.examService = new ExamService();
        this.enrollmentService = new EnrollmentService();
        this.submissionService = new ExamSubmissionService();

        setSpacing(16);
        setPadding(new Insets(0));

        showExams();
    }

    private List<Exam> getStudentExams() {

        List<Exam> results = new ArrayList<>();
        List<Enrollment> enrollments =
                enrollmentService.getStudentEnrollments(student.getUserId());

        for (Enrollment enrollment : enrollments) {

            if (enrollment == null
                    || enrollment.getStudent() == null
                    || enrollment.getCourse() == null
                    || enrollment.getStatus() == null) {
                continue;
            }

            String status = enrollment.getStatus().trim();

            if (!status.equalsIgnoreCase("Enrolled")
                    && !status.equalsIgnoreCase("Active")) {
                continue;
            }

            String courseCode = enrollment.getCourse().getCourseCode();

            if (courseCode == null || courseCode.trim().isEmpty()) {
                continue;
            }

            for (Exam exam : examService.getCourseExams(courseCode.trim())) {

                if (exam == null || exam.getCourse() == null) {
                    continue;
                }

                boolean alreadyAdded = results.stream().anyMatch(existing ->
                        existing.getAssessmentId().equalsIgnoreCase(
                                exam.getAssessmentId()));

                if (!alreadyAdded) {
                    results.add(exam);
                }
            }
        }

        return results;
    }

    private void showExams() {

        VBox examList = new VBox(12);

        List<Exam> exams = getStudentExams();

        if (exams.isEmpty()) {

            examList.getChildren().add(Ui.emptyState(
                    "exam",
                    "No exams available",
                    "No exams are available for your enrolled courses yet."
            ));

        } else {

            for (Exam exam : exams) {

                Label title = Ui.label(exam.getTitle(), "item-title");
                title.setWrapText(true);

                Label course = Ui.label(
                        exam.getCourse().getCourseCode()
                        + " - "
                        + exam.getCourse().getCourseName(),
                        "pill",
                        "pill-accent"
                );

                Label date = Ui.label("Exam Date: " + exam.getDueDate(), "muted");

                Label type = Ui.label(
                        (exam.getExamType() == null ? "Exam" : exam.getExamType())
                                + "  |  " + exam.getDurationMinutes() + " minutes"
                                + "  |  " + exam.getWeight() + "% weight",
                        "faint"
                );

                Button detailsButton = new Button("View Details");
                detailsButton.getStyleClass().add("primary-button");
                detailsButton.setGraphic(Ui.iconBox("eye", 16));
                detailsButton.setGraphicTextGap(8);

                detailsButton.setOnAction(
                        event -> showExamDetails(exam)
                );

                VBox text = new VBox(6, title, new HBox(8, course), date, type);
                HBox.setHgrow(text, javafx.scene.layout.Priority.ALWAYS);

                HBox row = new HBox(14, Ui.iconBadge("exam"), text, detailsButton);
                row.setAlignment(Pos.CENTER_LEFT);

                VBox card = new VBox(row);
                card.getStyleClass().add("card");
                card.setMaxWidth(Double.MAX_VALUE);

                examList.getChildren().add(card);
            }
        }

        getChildren().setAll(
                Ui.pageHeader(
                        "My Exams",
                        "View exams for the courses you are currently enrolled in."
                ),
                examList
        );
    }

    private void showExamDetails(Exam exam) {

        Label submissionStatus = new Label();
        submissionStatus.getStyleClass().add("pill");

        Button uploadButton = new Button("Upload Exam Submission");
        uploadButton.getStyleClass().add("primary-button");
        uploadButton.setGraphic(Ui.iconBox("upload", 16));
        uploadButton.setGraphicTextGap(8);

        Button backButton = new Button("Back to Exams");
        backButton.getStyleClass().add("secondary-button");
        backButton.setGraphic(Ui.iconBox("back", 16));
        backButton.setGraphicTextGap(8);

        backButton.setOnAction(event -> showExams());

        ExamSubmission existingSubmission =
                getExistingSubmission(exam);

        if (existingSubmission != null) {

            submissionStatus.setText(
                    "Submission Status: " + existingSubmission.getStatus()
            );
            submissionStatus.getStyleClass().add("pill-success");

            uploadButton.setDisable(true);
            uploadButton.setText("Already Submitted");
            uploadButton.getStyleClass().remove("primary-button");
            uploadButton.getStyleClass().add("secondary-button");
            uploadButton.setGraphic(null);

        } else {

            submissionStatus.setText("Submission Status: Not submitted");
            submissionStatus.getStyleClass().add("pill-warning");

            uploadButton.setOnAction(
                    event -> uploadExam(exam)
            );
        }

        GridPane singleColumn = new GridPane();
        singleColumn.setHgap(20);
        singleColumn.setVgap(10);

        addDetailRow(singleColumn, 0, "Title", exam.getTitle());
        addDetailRow(singleColumn, 1, "Exam ID", exam.getAssessmentId());
        addDetailRow(singleColumn, 2, "Course",
                exam.getCourse().getCourseCode() + " - " + exam.getCourse().getCourseName());
        addDetailRow(singleColumn, 3, "Exam Type", exam.getExamType());
        addDetailRow(singleColumn, 4, "Exam Date", String.valueOf(exam.getDueDate()));
        addDetailRow(singleColumn, 5, "Duration", exam.getDurationMinutes() + " minutes");
        addDetailRow(singleColumn, 6, "Total Marks", String.valueOf(exam.getTotalMarks()));
        addDetailRow(singleColumn, 7, "Course Weight", exam.getWeight() + "%");
        addDetailRow(singleColumn, 8, "Location", exam.getExamLocation());

        HBox actions = new HBox(12, uploadButton, backButton);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox detailsCard = new VBox(16,
                Ui.sectionHeading("exam", "Exam Information"),
                singleColumn,
                submissionStatus,
                actions
        );

        detailsCard.getStyleClass().add("form-card");
        detailsCard.setMaxWidth(Double.MAX_VALUE);

        getChildren().setAll(
                Ui.pageHeader("Exam Details", "Review the exam details and submit your work."),
                detailsCard
        );
    }

    private void addDetailRow(GridPane grid, int row, String label, String value) {

        grid.add(Ui.label(label, "form-label"), 0, row);
        grid.add(Ui.label(value == null ? "-" : value, "body-text"), 1, row);
    }

    private ExamSubmission getExistingSubmission(Exam exam) {

        for (ExamSubmission submission :
                submissionService.getStudentSubmissions(
                        student.getUserId())) {

            if (submission.getExam().getAssessmentId()
                    .equalsIgnoreCase(exam.getAssessmentId())) {

                return submission;
            }
        }

        return null;
    }

    private void uploadExam(Exam exam) {

        if (submissionService.hasSubmitted(
                student.getUserId(), exam.getAssessmentId())) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Already Submitted",
                    "You have already submitted this exam."
            );

            showExamDetails(exam);
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Exam Submission");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Supported Files",
                        "*.pdf", "*.doc", "*.docx",
                        "*.zip", "*.rar", "*.java",
                        "*.py", "*.txt", "*.ppt", "*.pptx"
                )
        );

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "All Files", "*.*"
                )
        );

        File selectedFile = fileChooser.showOpenDialog(
                getScene().getWindow()
        );

        if (selectedFile == null) {
            return;
        }

        String submissionId = UUID.randomUUID().toString();

        String status = LocalDate.now().isAfter(exam.getDueDate())
                ? "Late"
                : "Submitted";

        Path directory = DataStorage.getSubdirectory("exam_submissions");

        String safeFileName = selectedFile.getName()
                .replaceAll("[^a-zA-Z0-9._-]", "_");

        Path destination = directory.resolve(
                submissionId + "_" + safeFileName
        );

        try {

            Files.createDirectories(directory);

            Files.copy(
                    selectedFile.toPath(),
                    destination
            );

            ExamSubmission submission = new ExamSubmission(
                    submissionId,
                    student,
                    exam,
                    LocalDate.now(),
                    status
            );

            submissionService.addSubmission(submission);

            showAlert(
                    Alert.AlertType.INFORMATION,
                    "Submission Successful",
                    "Your exam file has been submitted successfully."
            );

            showExamDetails(exam);

        } catch (IOException | RuntimeException exception) {

            try {
                Files.deleteIfExists(destination);
            } catch (IOException ignored) {
                // Keep the original error message.
            }

            showAlert(
                    Alert.AlertType.ERROR,
                    "Submission Failed",
                    exception.getMessage() == null
                            ? "Could not save your submission."
                            : exception.getMessage()
            );
        }
    }

    private Label createDetailLabel(String text) {

        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("body-text");

        return label;
    }

    private void showAlert(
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
}
