package sams.ui;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import sams.model.Student;
import sams.model.GradeRecord;
import sams.model.Assignment;
import sams.model.Exam;
import sams.model.Project;
import sams.service.GradingService;

public class StudentGradesView extends VBox {

    private final Student student;
    private final GradingService gradingService;

    public StudentGradesView(Student student) {

        this.student = student;
        this.gradingService = new GradingService();

        setSpacing(16);
        setPadding(new Insets(0));

        List<GradeRecord> grades =
                gradingService.getStudentGrades(student.getUserId());

        List<GradeRecord> assignmentGrades = new ArrayList<>();
        List<GradeRecord> examGrades = new ArrayList<>();
        List<GradeRecord> projectGrades = new ArrayList<>();

        for (GradeRecord record : grades) {

            if (record.getAssessment() instanceof Assignment) {
                assignmentGrades.add(record);

            } else if (record.getAssessment() instanceof Exam) {
                examGrades.add(record);

            } else if (record.getAssessment() instanceof Project) {
                projectGrades.add(record);
            }
        }

        TabPane tabPane = new TabPane();

        Tab assignmentsTab = new Tab(
                "Assignments (" + assignmentGrades.size() + ")",
                createGradeList(
                        assignmentGrades,
                        "No assignment grades are available yet."
                )
        );

        Tab examsTab = new Tab(
                "Exams (" + examGrades.size() + ")",
                createGradeList(
                        examGrades,
                        "No exam grades are available yet."
                )
        );

        Tab projectsTab = new Tab(
                "Projects (" + projectGrades.size() + ")",
                createGradeList(
                        projectGrades,
                        "No project grades are available yet."
                )
        );

        assignmentsTab.setClosable(false);
        examsTab.setClosable(false);
        projectsTab.setClosable(false);

        tabPane.getTabs().addAll(
                assignmentsTab,
                examsTab,
                projectsTab
        );

        getChildren().addAll(
                Ui.pageHeader(
                        "My Grades",
                        "View your marks, percentages, weighted scores, and instructor feedback."
                ),
                tabPane
        );

        VBox.setVgrow(tabPane, Priority.ALWAYS);
    }

    private VBox createGradeList(
            List<GradeRecord> grades,
            String emptyMessage) {

        VBox gradeList = new VBox(14);
        gradeList.setPadding(new Insets(6, 2, 12, 2));

        if (grades.isEmpty()) {

            gradeList.getChildren().add(Ui.emptyState(
                    "star",
                    "No grades yet",
                    emptyMessage
            ));

            return gradeList;
        }

        for (GradeRecord record : grades) {

            VBox card = createGradeCard(record);

            gradeList.getChildren().add(card);
        }

        return gradeList;
    }

    private VBox createGradeCard(GradeRecord record) {

        Label assessmentTitle = Ui.label(
                record.getAssessment().getTitle(),
                "item-title"
        );
        assessmentTitle.setWrapText(true);

        Label course = Ui.label(
                record.getAssessment().getCourse().getCourseCode()
                        + " - "
                        + record.getAssessment().getCourse().getCourseName(),
                "pill",
                "pill-accent"
        );

        HBox heading = new HBox(10, assessmentTitle, Ui.hSpacer(), course);
        heading.setAlignment(Pos.CENTER_LEFT);

        Label marks = createDetailValue(String.format(
                "%.2f / %.2f",
                record.getMarksObtained(),
                record.getAssessment().getTotalMarks()
        ));

        Label percentage = createDetailValue(String.format(
                "%.2f%%",
                record.getPercentage()
        ));

        Label weight = createDetailValue(String.format(
                "%.2f%%",
                record.getAssessment().getWeight()
        ));

        Label weightedScore = createDetailValue(String.format(
                "%.2f",
                record.getWeightedScore()
        ));

        GridPane metrics = new GridPane();
        metrics.setHgap(26);
        metrics.setVgap(4);

        metrics.add(Ui.label("Marks Obtained", "form-label"), 0, 0);
        metrics.add(marks, 0, 1);
        metrics.add(Ui.label("Percentage", "form-label"), 1, 0);
        metrics.add(percentage, 1, 1);
        metrics.add(Ui.label("Assessment Weight", "form-label"), 2, 0);
        metrics.add(weight, 2, 1);
        metrics.add(Ui.label("Weighted Score", "form-label"), 3, 0);
        metrics.add(weightedScore, 3, 1);

        Label gradedDate = Ui.label(
                "Graded Date: " + record.getGradedDate(),
                "faint"
        );

        String feedbackText = record.getFeedback();

        if (feedbackText == null || feedbackText.isBlank()) {
            feedbackText = "No feedback provided";
        }

        Label feedback = Ui.label(
                "Instructor Feedback: " + feedbackText,
                "muted"
        );

        feedback.setWrapText(true);

        VBox card = new VBox(14, heading, metrics, gradedDate, feedback);
        card.getStyleClass().add("card");
        card.setMaxWidth(Double.MAX_VALUE);

        return card;
    }

    private Label createDetailValue(String text) {

        Label label = new Label(text);
        label.getStyleClass().add("body-text");
        label.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        return label;
    }
}
