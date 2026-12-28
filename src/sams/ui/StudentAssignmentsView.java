package sams.ui;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import sams.model.Assignment;
import sams.model.Enrollment;
import sams.model.Student;
import sams.model.Submission;
import sams.model.GradeRecord;

import sams.service.AssignmentService;
import sams.service.EnrollmentService;
import sams.service.SubmissionService;
import sams.service.GradingService;
import sams.storage.DataStorage;

public class StudentAssignmentsView extends VBox {

    private final Student student;

    private final AssignmentService assignmentService;
    private final EnrollmentService enrollmentService;
    private final SubmissionService submissionService;
    private final GradingService gradingService;

    public StudentAssignmentsView(Student student) {

        this.student = student;

        assignmentService = new AssignmentService();
        enrollmentService = new EnrollmentService();
        submissionService = new SubmissionService();
        gradingService = new GradingService();

        setSpacing(16);
        setPadding(new Insets(0));

        showAssignments();
    }

    private void showAssignments() {

        getChildren().clear();

        getChildren().add(Ui.pageHeader(
                "My Assignments",
                "View assignments, submit your work, and check your marks."
        ));

        List<Enrollment> enrollments =
                enrollmentService.getStudentEnrollments(student.getUserId());

        List<Assignment> assignments =
                assignmentService.getAllAssignments();

        List<Submission> submissions =
                submissionService.getStudentSubmissions(student.getUserId());

        List<GradeRecord> grades =
                gradingService.getStudentGrades(student.getUserId());

        List<Assignment> studentAssignments = new ArrayList<>();

        for (Assignment assignment : assignments) {

            for (Enrollment enrollment : enrollments) {

                if (enrollment.getStatus() != null
                        && enrollment.getStatus().equalsIgnoreCase("Enrolled")
                        && enrollment.getCourse().getCourseCode()
                                .equalsIgnoreCase(
                                        assignment.getCourse().getCourseCode())) {

                    studentAssignments.add(assignment);
                    break;
                }
            }
        }

        if (studentAssignments.isEmpty()) {

            getChildren().add(Ui.emptyState(
                    "assignment",
                    "No assignments",
                    "There are no assignments available for your enrolled courses."
            ));
            return;
        }

        for (Assignment assignment : studentAssignments) {

            String status = "Pending";

            for (Submission submission : submissions) {

                if (submission.getAssignment().getAssessmentId()
                        .equalsIgnoreCase(assignment.getAssessmentId())) {

                    status = submission.getStatus();
                    break;
                }
            }

            Label title = Ui.label(assignment.getTitle(), "item-title");
            title.setWrapText(true);

            Label course = Ui.label(
                    assignment.getCourse().getCourseCode()
                            + " - " + assignment.getCourse().getCourseName(),
                    "pill",
                    "pill-accent"
            );

            Label statusLabel = new Label("Status: " + status);
            statusLabel.getStyleClass().add("pill");

            if (status.equalsIgnoreCase("Submitted")) {
                statusLabel.getStyleClass().add("pill-success");
            } else if (status.equalsIgnoreCase("Late")) {
                statusLabel.getStyleClass().add("pill-warning");
            } else {
                statusLabel.getStyleClass().add("pill-danger");
            }

            HBox heading = new HBox(10, new VBox(4, title, course), Ui.hSpacer(), statusLabel);
            heading.setAlignment(Pos.TOP_LEFT);

            // Display the mark for this particular assignment.
            Label gradeLabel = new Label();

            GradeRecord assignmentGrade = null;

            for (GradeRecord grade : grades) {

                if (grade.getAssessment().getAssessmentId()
                        .equalsIgnoreCase(assignment.getAssessmentId())) {

                    assignmentGrade = grade;
                    break;
                }
            }

            if (assignmentGrade != null) {

                gradeLabel.setText(
                        "Your Mark: " +
                        assignmentGrade.getMarksObtained() +
                        " / " +
                        assignment.getTotalMarks()
                );

                gradeLabel.setStyle(
                        "-fx-text-fill: -fx-sams-success;" +
                        "-fx-font-size: 15px;" +
                        "-fx-font-weight: bold;"
                );

            } else if (!status.equalsIgnoreCase("Pending")) {

                gradeLabel.setText("Your Mark: Not graded yet");

                gradeLabel.setStyle(
                        "-fx-text-fill: -fx-sams-warning;" +
                        "-fx-font-size: 14px;"
                );

            } else {

                gradeLabel.setText("Your Mark: Not available");
                gradeLabel.getStyleClass().add("muted");
            }

            GridPane details = new GridPane();
            details.setHgap(26);
            details.setVgap(4);

            addDetail(details, 0, "Total Marks", String.valueOf(assignment.getTotalMarks()));
            addDetail(details, 1, "Weight", assignment.getWeight() + "%");
            addDetail(details, 2, "Due Date", String.valueOf(assignment.getDueDate()));
            addDetail(details, 3, "Submission Format", assignment.getSubmissionFormat());
            addDetail(details, 4, "Late Submission",
                    assignment.isLateSubmissionAllowed() ? "Allowed" : "Not Allowed");

            Button submitButton = new Button("Choose File & Submit");
            submitButton.getStyleClass().add("primary-button");
            submitButton.setGraphic(Ui.iconBox("upload", 16));
            submitButton.setGraphicTextGap(8);

            if (!status.equalsIgnoreCase("Pending")) {

                submitButton.setText("Already Submitted");
                submitButton.getStyleClass().remove("primary-button");
                submitButton.getStyleClass().add("secondary-button");
                submitButton.setGraphic(null);
                submitButton.setDisable(true);
            }

            if (assignment.getDueDate() != null
                    && LocalDate.now().isAfter(assignment.getDueDate())
                    && !assignment.isLateSubmissionAllowed()
                    && status.equalsIgnoreCase("Pending")) {

                submitButton.setText("Submission Closed");
                submitButton.getStyleClass().remove("primary-button");
                submitButton.getStyleClass().add("secondary-button");
                submitButton.setGraphic(null);
                submitButton.setDisable(true);
            }

            submitButton.setOnAction(event ->
                    submitAssignment(assignment)
            );

            VBox card = new VBox(
                    14,
                    heading,
                    details,
                    new VBox(6, gradeLabel, submitButton)
            );

            card.getStyleClass().add("card");
            card.setMaxWidth(Double.MAX_VALUE);

            getChildren().add(card);
        }
    }

    private void addDetail(GridPane grid, int column, String label, String value) {

        grid.add(Ui.label(label, "form-label"), column, 0);
        grid.add(Ui.label(value, "body-text"), column, 1);
    }

    private void submitAssignment(Assignment assignment) {

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Select Assignment File");

        File selectedFile = fileChooser.showOpenDialog(
                getScene().getWindow()
        );

        if (selectedFile == null) {
            return;
        }

        LocalDate today = LocalDate.now();

        boolean isLate = assignment.getDueDate() != null
                && today.isAfter(assignment.getDueDate());

        if (isLate && !assignment.isLateSubmissionAllowed()) {

            showMessage(
                    Alert.AlertType.WARNING,
                    "Submission Closed",
                    "The deadline has passed. Late submissions are not allowed."
            );

            return;
        }

        String submissionId = student.getUserId()
                + "_" + assignment.getAssessmentId()
                + "_" + System.currentTimeMillis();

        String status = isLate ? "Late" : "Submitted";

        if (submissionService.hasSubmitted(
                student.getUserId(), assignment.getAssessmentId())) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Already Submitted",
                    "You have already submitted this assignment."
            );
            showAssignments();
            return;
        }

        Path destination = null;

        try {

            Path submissionDirectory =
                    DataStorage.getSubdirectory("submissions");

            Files.createDirectories(submissionDirectory);

            String safeFileName = selectedFile.getName()
                    .replaceAll("[^a-zA-Z0-9._-]", "_");

            destination = submissionDirectory.resolve(
                    submissionId + "_" + safeFileName
            );

            Files.copy(selectedFile.toPath(), destination);

            Submission submission = new Submission(
                    submissionId,
                    student,
                    assignment,
                    today,
                    status
            );

            submissionService.addSubmission(submission);

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Submission Successful",
                    "Your assignment has been submitted successfully."
            );

            showAssignments();

        } catch (IOException | RuntimeException e) {

            if (destination != null) {
                try {
                    Files.deleteIfExists(destination);
                } catch (IOException ignored) {
                    // Keep the original error message.
                }
            }

            showMessage(
                    Alert.AlertType.ERROR,
                    "Submission Failed",
                    "Could not submit your assignment: " + e.getMessage()
            );
        }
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
}
