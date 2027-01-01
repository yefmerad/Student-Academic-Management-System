package sams.ui;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import sams.model.Submission;
import sams.model.ProjectSubmission;
import sams.model.ExamSubmission;
import sams.model.Assessment;

import sams.service.SubmissionService;
import sams.service.ProjectSubmissionService;
import sams.service.ExamSubmissionService;
import sams.storage.DataStorage;

public class AdminSubmissionView extends VBox {

    private final SubmissionService submissionService;
    private final ProjectSubmissionService projectSubmissionService;
    private final ExamSubmissionService examSubmissionService;

    private TableView<SubmissionRow> assignmentTable;
    private TableView<SubmissionRow> projectTable;
    private TableView<SubmissionRow> examTable;

    private SubmissionRow selectedSubmission;

    private Label selectedSubmissionLabel;

    public AdminSubmissionView() {

        submissionService = new SubmissionService();
        projectSubmissionService = new ProjectSubmissionService();
        examSubmissionService = new ExamSubmissionService();

        setSpacing(16);
        setPadding(new Insets(0));

        createPage();
    }

    private void createPage() {

        assignmentTable = createSubmissionTable("No assignment submissions yet.");
        projectTable = createSubmissionTable("No project submissions yet.");
        examTable = createSubmissionTable("No exam submissions yet.");

        Tab assignmentTab = new Tab(
                "Assignment Submissions",
                assignmentTable
        );

        Tab projectTab = new Tab(
                "Project Submissions",
                projectTable
        );

        Tab examTab = new Tab(
                "Exam Submissions",
                examTable
        );

        assignmentTab.setClosable(false);
        projectTab.setClosable(false);
        examTab.setClosable(false);

        TabPane tabPane = new TabPane(
                assignmentTab,
                projectTab,
                examTab
        );

        selectedSubmissionLabel = Ui.label(
                "Select a submission to view its details.",
                "muted"
        );
        selectedSubmissionLabel.setWrapText(true);

        Button openButton = new Button("Open Selected Submission");
        openButton.getStyleClass().add("primary-button");
        openButton.setGraphic(Ui.iconBox("eye", 16));
        openButton.setGraphicTextGap(8);
        openButton.setOnAction(
                event -> openSelectedSubmission()
        );

        Button refreshButton = new Button("Refresh Tables");
        refreshButton.getStyleClass().add("secondary-button");
        refreshButton.setGraphic(Ui.iconBox("refresh", 16));
        refreshButton.setGraphicTextGap(8);
        refreshButton.setOnAction(
                event -> refreshTables()
        );

        assignmentTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, selected) -> {

                    if (selected != null) {
                        projectTable.getSelectionModel().clearSelection();
                        examTable.getSelectionModel().clearSelection();

                        selectSubmission(selected);
                    }
                });

        projectTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, selected) -> {

                    if (selected != null) {
                        assignmentTable.getSelectionModel().clearSelection();
                        examTable.getSelectionModel().clearSelection();

                        selectSubmission(selected);
                    }
                });

        examTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, selected) -> {

                    if (selected != null) {
                        assignmentTable.getSelectionModel().clearSelection();
                        projectTable.getSelectionModel().clearSelection();

                        selectSubmission(selected);
                    }
                });

        HBox actionButtons = new HBox(12, openButton, refreshButton);
        actionButtons.setAlignment(Pos.CENTER_LEFT);

        VBox detailsSection = new VBox(10,
                Ui.sectionHeading("submissions", "Submission Details"),
                selectedSubmissionLabel
        );

        detailsSection.setPadding(new Insets(18));
        detailsSection.getStyleClass().add("form-card");

        getChildren().addAll(
                Ui.pageHeader(
                        "Submission Management",
                        "View and manage assignment, project and exam submissions."
                ),
                tabPane,
                detailsSection,
                actionButtons
        );

        VBox.setVgrow(tabPane, Priority.ALWAYS);

        refreshTables();
    }

    private TableView<SubmissionRow> createSubmissionTable(String placeholderText) {

        TableView<SubmissionRow> table = new TableView<>();

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        TableColumn<SubmissionRow, String> studentColumn =
                new TableColumn<>("Student Name");

        studentColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().studentName)
        );

        TableColumn<SubmissionRow, String> studentIdColumn =
                new TableColumn<>("Student ID");

        studentIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().studentId)
        );

        TableColumn<SubmissionRow, String> assessmentColumn =
                new TableColumn<>("Assessment");

        assessmentColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().assessment.getTitle()
                )
        );

        TableColumn<SubmissionRow, String> courseColumn =
                new TableColumn<>("Course");

        courseColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().assessment.getCourse()
                                .getCourseCode()
                )
        );

        TableColumn<SubmissionRow, String> dateColumn =
                new TableColumn<>("Submission Date");

        dateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().submissionDate)
                )
        );

        TableColumn<SubmissionRow, String> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().status)
        );

        table.getColumns().addAll(
                studentColumn,
                studentIdColumn,
                assessmentColumn,
                courseColumn,
                dateColumn,
                statusColumn
        );

        table.setPlaceholder(Ui.label(placeholderText, "muted"));
        table.setMinHeight(200);

        return table;
    }

    private void selectSubmission(SubmissionRow selected) {

        selectedSubmission = selected;

        selectedSubmissionLabel.setText(
                "Student: " + selected.studentName +
                "  |  Student ID: " + selected.studentId +
                "  |  Assessment: " + selected.assessment.getTitle() +
                "  |  Maximum Marks: " +
                selected.assessment.getTotalMarks() +
                "  |  Status: " + selected.status
        );
    }

    private void refreshTables() {

        List<SubmissionRow> assignmentRows = new ArrayList<>();

        for (Submission submission :
                submissionService.getAllSubmissions()) {

            File file = findSubmissionFile(
                    DataStorage.resolve("submissions").toFile(),
                    submission.getSubmissionId()
            );

            assignmentRows.add(new SubmissionRow(
                    submission.getSubmissionId(),
                    submission.getStudent().getFullName(),
                    submission.getStudent().getUserId(),
                    submission.getAssignment(),
                    submission.getSubmissionDate(),
                    submission.getStatus(),
                    file
            ));
        }

        List<SubmissionRow> projectRows = new ArrayList<>();

        for (ProjectSubmission submission :
                projectSubmissionService.getAllSubmissions()) {

            File file = findSubmissionFile(
                    DataStorage.resolve("project_submissions").toFile(),
                    submission.getSubmissionId()
            );

            projectRows.add(new SubmissionRow(
                    submission.getSubmissionId(),
                    submission.getStudent().getFullName(),
                    submission.getStudent().getUserId(),
                    submission.getProject(),
                    submission.getSubmissionDate(),
                    submission.getStatus(),
                    file
            ));
        }

        List<SubmissionRow> examRows = new ArrayList<>();

        for (ExamSubmission submission :
                examSubmissionService.getAllSubmissions()) {

            File file = findSubmissionFile(
                    DataStorage.resolve("exam_submissions").toFile(),
                    submission.getSubmissionId()
            );

            examRows.add(new SubmissionRow(
                    submission.getSubmissionId(),
                    submission.getStudent().getFullName(),
                    submission.getStudent().getUserId(),
                    submission.getExam(),
                    submission.getSubmissionDate(),
                    submission.getStatus(),
                    file
            ));
        }

        assignmentTable.setItems(
                FXCollections.observableArrayList(assignmentRows)
        );

        projectTable.setItems(
                FXCollections.observableArrayList(projectRows)
        );

        examTable.setItems(
                FXCollections.observableArrayList(examRows)
        );

        selectedSubmission = null;

        selectedSubmissionLabel.setText(
                "Select a submission to view its details."
        );
    }

    private File findSubmissionFile(
            File directory,
            String submissionId) {

        if (directory == null || !directory.isDirectory()) {
            return null;
        }

        File[] matchingFiles = directory.listFiles(
                (folder, name) ->
                        name.startsWith(submissionId + "_")
        );

        if (matchingFiles == null || matchingFiles.length == 0) {
            return null;
        }

        return matchingFiles[0];
    }

    private void openSelectedSubmission() {

        if (selectedSubmission == null) {

            showMessage(
                    Alert.AlertType.WARNING,
                    "Please select a submission first."
            );

            return;
        }

        File submittedFile = selectedSubmission.file;

        if (submittedFile == null
                || !submittedFile.isFile()
                || !submittedFile.canRead()) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "The submitted file could not be found."
            );

            return;
        }

        Thread openThread = new Thread(() -> {

            try {

                new ProcessBuilder(
                        "xdg-open",
                        submittedFile.getAbsolutePath()
                ).start();

            } catch (IOException e) {

                Platform.runLater(() ->
                        showMessage(
                                Alert.AlertType.ERROR,
                                "Could not open the file: " + e.getMessage()
                        )
                );
            }
        });

        openThread.setDaemon(true);
        openThread.start();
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

    private static class SubmissionRow {

        private final String submissionId;
        private final String studentName;
        private final String studentId;
        private final Assessment assessment;
        private final LocalDate submissionDate;
        private final String status;
        private final File file;

        private SubmissionRow(
                String submissionId,
                String studentName,
                String studentId,
                Assessment assessment,
                LocalDate submissionDate,
                String status,
                File file) {

            this.submissionId = submissionId;
            this.studentName = studentName;
            this.studentId = studentId;
            this.assessment = assessment;
            this.submissionDate = submissionDate;
            this.status = status;
            this.file = file;
        }
    }
}
