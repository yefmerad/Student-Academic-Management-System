/*
 * PURPOSE: Displays projects belonging to courses in which the signed-in
 * student has an active enrollment, and supports project-file submission.
 */

package sams.ui;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import sams.model.Student;
import sams.model.Project;
import sams.model.Enrollment;
import sams.model.ProjectSubmission;

import sams.service.ProjectService;
import sams.service.EnrollmentService;
import sams.service.ProjectSubmissionService;
import sams.storage.DataStorage;

public class StudentProjectsView extends VBox {

    private final Student student;
    private final ProjectService projectService;
    private final EnrollmentService enrollmentService;
    private final ProjectSubmissionService submissionService;

    public StudentProjectsView(Student student) {

        this.student = student;

        projectService = new ProjectService();
        enrollmentService = new EnrollmentService();
        submissionService = new ProjectSubmissionService();

        setSpacing(16);
        setPadding(new Insets(0));

        showProjects();
    }

    private List<Project> getStudentProjects() {

        List<Project> results = new ArrayList<>();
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

            for (Project project : projectService.getCourseProjects(courseCode.trim())) {

                if (project == null || project.getCourse() == null) {
                    continue;
                }

                boolean alreadyAdded = results.stream().anyMatch(existing ->
                        existing.getAssessmentId().equalsIgnoreCase(
                                project.getAssessmentId()));

                if (!alreadyAdded) {
                    results.add(project);
                }
            }
        }

        return results;
    }

    private void showProjects() {

        getChildren().clear();

        getChildren().add(Ui.pageHeader(
                "My Projects",
                "View your projects and upload your completed work."
        ));

        List<Project> projects = getStudentProjects();

        if (projects.isEmpty()) {

            getChildren().add(Ui.emptyState(
                    "folder",
                    "No projects available",
                    "There are no projects available for your enrolled courses."
            ));
            return;
        }

        for (Project project : projects) {

            boolean submitted = submissionService.hasSubmitted(
                    student.getUserId(),
                    project.getAssessmentId()
            );

            Label title = Ui.label(project.getTitle(), "item-title");
            title.setWrapText(true);

            Label course = Ui.label(
                    project.getCourse().getCourseCode()
                            + " - " + project.getCourse().getCourseName(),
                    "pill",
                    "pill-accent"
            );

            Label dueDate = Ui.label(
                    "Due Date: " + project.getDueDate(),
                    "muted"
            );

            Label status = new Label(
                    submitted ? "Submitted" : "Not submitted"
            );
            status.getStyleClass().add("pill");
            status.getStyleClass().add(submitted ? "pill-success" : "pill-warning");

            VBox text = new VBox(6, title, new HBox(8, course), dueDate);
            HBox.setHgrow(text, Priority.ALWAYS);

            Button detailsButton = new Button("View Details");
            detailsButton.getStyleClass().add("primary-button");
            detailsButton.setGraphic(Ui.iconBox("eye", 16));
            detailsButton.setGraphicTextGap(8);

            detailsButton.setOnAction(event ->
                    showProjectDetails(project)
            );

            HBox row = new HBox(14, Ui.iconBadge("folder"), text, new VBox(8, status, detailsButton));
            row.setAlignment(Pos.CENTER_LEFT);
            ((VBox) row.getChildren().get(2)).setAlignment(Pos.CENTER_RIGHT);

            VBox card = new VBox(row);
            card.getStyleClass().add("card");
            card.setMaxWidth(Double.MAX_VALUE);

            getChildren().add(card);
        }
    }

    private void showProjectDetails(Project project) {

        getChildren().clear();

        GridPane details = new GridPane();
        details.setHgap(22);
        details.setVgap(10);

        addDetail(details, 0, "Project ID", project.getAssessmentId());
        addDetail(details, 1, "Course", project.getCourse().getCourseName()
                + " (" + project.getCourse().getCourseCode() + ")");
        addDetail(details, 2, "Project Type", project.getProjectType());
        addDetail(details, 3, "Due Date", String.valueOf(project.getDueDate()));
        addDetail(details, 4, "Total Marks", String.valueOf(project.getTotalMarks()));
        addDetail(details, 5, "Weight", project.getWeight() + "%");
        addDetail(details, 6, "Group Size", String.valueOf(project.getGroupSize()));
        addDetail(details, 7, "Presentation Required",
                project.isPresentationRequired() ? "Yes" : "No");

        Button uploadButton = new Button("Upload Project");
        uploadButton.getStyleClass().add("success-button");
        uploadButton.setGraphic(Ui.iconBox("upload", 16));
        uploadButton.setGraphicTextGap(8);

        Button backButton = new Button("Back to Projects");
        backButton.getStyleClass().add("secondary-button");
        backButton.setGraphic(Ui.iconBox("back", 16));
        backButton.setGraphicTextGap(8);

        backButton.setOnAction(event -> showProjects());

        boolean submitted = submissionService.hasSubmitted(
                student.getUserId(),
                project.getAssessmentId()
        );

        VBox card = new VBox(16);
        card.getStyleClass().add("form-card");
        card.setMaxWidth(Double.MAX_VALUE);
        card.getChildren().addAll(
                Ui.sectionHeading("folder", "Project Information"),
                details
        );

        if (submitted) {

            ProjectSubmission existing = null;

            for (ProjectSubmission submission :
                    submissionService.getStudentSubmissions(
                            student.getUserId())) {

                if (submission.getProject().getAssessmentId()
                        .equalsIgnoreCase(project.getAssessmentId())) {

                    existing = submission;
                    break;
                }
            }

            Label submissionStatus = Ui.label(
                    existing == null
                            ? "You have already submitted this project."
                            : "Submission Status: " + existing.getStatus(),
                    "pill",
                    "pill-success"
            );

            uploadButton.setDisable(true);
            uploadButton.getStyleClass().remove("success-button");
            uploadButton.getStyleClass().add("secondary-button");
            uploadButton.setGraphic(null);

            HBox actions = new HBox(12, uploadButton, backButton, submissionStatus);
            actions.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(actions);

        } else {

            uploadButton.setOnAction(event ->
                    uploadProject(project)
            );

            HBox actions = new HBox(12, uploadButton, backButton);
            actions.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(actions);
        }

        getChildren().addAll(
                Ui.pageHeader(project.getTitle(), "Review the project details and submit your work."),
                card
        );
    }

    private void addDetail(GridPane grid, int row, String label, String value) {

        grid.add(Ui.label(label, "form-label"), 0, row);
        grid.add(Ui.label(value == null ? "-" : value, "body-text"), 1, row);
    }

    private void uploadProject(Project project) {

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Select Your Project File");

        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(
                        "Documents and project files",
                        "*.pdf", "*.doc", "*.docx",
                        "*.zip", "*.rar", "*.java",
                        "*.py", "*.txt", "*.ppt", "*.pptx"
                ),
                new FileChooser.ExtensionFilter(
                        "All Files",
                        "*.*"
                )
        );

        File selectedFile = fileChooser.showOpenDialog(
                getScene() == null ? null : getScene().getWindow()
        );

        if (selectedFile == null) {
            return;
        }

        String submissionId = UUID.randomUUID().toString();

        Path destination = null;

        try {

            Path directory =
                    DataStorage.getSubdirectory("project_submissions");

            Files.createDirectories(directory);

            String originalName = selectedFile.getName()
                    .replaceAll("[^a-zA-Z0-9._-]", "_");

            destination = directory.resolve(
                    submissionId + "_" + originalName
            );

            Files.copy(
                    selectedFile.toPath(),
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );

            String status = LocalDate.now().isAfter(
                    project.getDueDate()
            ) ? "Late" : "Submitted";

            ProjectSubmission submission = new ProjectSubmission(
                    submissionId,
                    student,
                    project,
                    LocalDate.now(),
                    status
            );

            submissionService.addSubmission(submission);

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Your project has been uploaded successfully!"
            );

            showProjectDetails(project);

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
                    "Could not upload your project: " + e.getMessage()
            );
        }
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
