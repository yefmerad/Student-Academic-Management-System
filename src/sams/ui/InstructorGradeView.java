
package sams.ui;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import sams.model.Assessment;
import sams.model.Assignment;
import sams.model.Course;
import sams.model.Enrollment;
import sams.model.Exam;
import sams.model.GradeRecord;
import sams.model.Instructor;
import sams.model.Project;
import sams.model.Student;

import sams.service.AssignmentService;
import sams.service.CourseInstructorService;
import sams.service.CourseService;
import sams.service.EnrollmentService;
import sams.service.ExamService;
import sams.service.ExamSubmissionService;
import sams.service.GradingService;
import sams.service.ProjectService;
import sams.service.ProjectSubmissionService;
import sams.service.SubmissionService;

public class InstructorGradeView extends VBox {

    private final Instructor instructor;

    private final CourseService courseService;
    private final CourseInstructorService courseInstructorService;
    private final EnrollmentService enrollmentService;
    private final AssignmentService assignmentService;
    private final ExamService examService;
    private final ProjectService projectService;
    private final GradingService gradingService;

    private final SubmissionService submissionService;
    private final ExamSubmissionService examSubmissionService;
    private final ProjectSubmissionService projectSubmissionService;

    private ComboBox<Course> courseBox;
    private ComboBox<Student> studentBox;
    private ComboBox<Assessment> assessmentBox;

    private TextField marksField;
    private TextArea feedbackArea;
    private Label statusLabel;

    private Button saveButton;

    private GradeRecord currentGrade;

    public InstructorGradeView(Instructor instructor) {

        this.instructor = instructor;

        courseService = new CourseService();
        courseInstructorService = new CourseInstructorService();
        enrollmentService = new EnrollmentService();
        assignmentService = new AssignmentService();
        examService = new ExamService();
        projectService = new ProjectService();
        gradingService = new GradingService();

        submissionService = new SubmissionService();
        examSubmissionService = new ExamSubmissionService();
        projectSubmissionService = new ProjectSubmissionService();

        setSpacing(16);
        setPadding(new Insets(0));

        createPage();
    }

    private void createPage() {

        courseBox = new ComboBox<>();
        courseBox.setPromptText("Select course");
        courseBox.setPrefWidth(460);
        courseBox.setMaxWidth(Double.MAX_VALUE);
        courseBox.setPrefHeight(38);

        courseBox.setItems(
                FXCollections.observableArrayList(getAssignedCourses())
        );

        courseBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Course course) {
                return course == null ? ""
                        : course.getCourseCode() + " - "
                                + course.getCourseName();
            }

            @Override
            public Course fromString(String value) {
                return null;
            }
        });

        studentBox = new ComboBox<>();
        studentBox.setPromptText("Select student");
        studentBox.setPrefWidth(460);
        studentBox.setMaxWidth(Double.MAX_VALUE);
        studentBox.setPrefHeight(38);

        studentBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Student student) {
                return student == null ? ""
                        : student.getFullName()
                                + " (" + student.getUserId() + ")";
            }

            @Override
            public Student fromString(String value) {
                return null;
            }
        });

        assessmentBox = new ComboBox<>();
        assessmentBox.setPromptText("Select assessment");
        assessmentBox.setPrefWidth(460);
        assessmentBox.setMaxWidth(Double.MAX_VALUE);
        assessmentBox.setPrefHeight(38);

        assessmentBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Assessment assessment) {
                return assessment == null ? ""
                        : assessment.getClass().getSimpleName()
                                + " - " + assessment.getTitle()
                                + " | Total: " + assessment.getTotalMarks()
                                + " | Weight: " + assessment.getWeight() + "%";
            }

            @Override
            public Assessment fromString(String value) {
                return null;
            }
        });

        courseBox.setOnAction(event -> loadCourseData());
        studentBox.setOnAction(event -> loadExistingGrade());
        assessmentBox.setOnAction(event -> loadExistingGrade());

        marksField = new TextField();
        marksField.setPromptText("Enter marks obtained");
        marksField.setMaxWidth(Double.MAX_VALUE);
        marksField.setPrefHeight(38);
        marksField.setDisable(true);

        feedbackArea = new TextArea();
        feedbackArea.setPromptText("Enter feedback for the student (optional)");
        feedbackArea.setWrapText(true);
        feedbackArea.setPrefRowCount(4);
        feedbackArea.setMaxWidth(Double.MAX_VALUE);
        feedbackArea.setDisable(true);

        statusLabel = Ui.label(
                "Choose a course, student, and assessment to begin.",
                "muted"
        );
        statusLabel.setWrapText(true);

        saveButton = new Button("Save Grade");
        saveButton.getStyleClass().add("primary-button");
        saveButton.setGraphic(Ui.iconBox("check", 16));
        saveButton.setGraphicTextGap(8);
        saveButton.setDisable(true);
        saveButton.setOnAction(event -> saveGrade());

        Button clearButton = new Button("Clear Fields");
        clearButton.getStyleClass().add("secondary-button");
        clearButton.setOnAction(event -> clearGradeFields());

        HBox buttons = new HBox(12, saveButton, clearButton);
        buttons.setAlignment(Pos.CENTER_LEFT);

        VBox form = new VBox(14);
        form.setPadding(new Insets(22));
        form.setMaxWidth(720);
        form.getStyleClass().add("form-card");

        form.getChildren().addAll(
                createSubheading("Select Course"),
                courseBox,
                createSubheading("Select Student"),
                studentBox,
                createSubheading("Select Assessment"),
                assessmentBox,
                createSubheading("Marks Obtained"),
                marksField,
                createSubheading("Feedback"),
                feedbackArea,
                statusLabel,
                buttons
        );

        Label info = Ui.label(
                "Only submitted assignments, exams, and projects can be graded. "
                        + "Existing grades can be updated.",
                "muted"
        );
        info.setWrapText(true);

        VBox page = new VBox(16,
                Ui.pageHeader(
                        "Grade Management",
                        "Select a course, student, and assessment to enter or update a grade."
                ),
                form,
                info
        );

        getChildren().addAll(page.getChildren());

        if (courseBox.getItems().isEmpty()) {
            statusLabel.setText(
                    "No courses are currently assigned to your instructor account."
            );
        }
    }

    private void loadCourseData() {

        Course selectedCourse = courseBox.getValue();

        studentBox.getItems().clear();
        assessmentBox.getItems().clear();

        studentBox.setValue(null);
        assessmentBox.setValue(null);

        clearGradeFields();
        setGradingEnabled(false);

        if (selectedCourse == null) {
            return;
        }

        List<Student> students = getCourseStudents(selectedCourse);
        List<Assessment> assessments =
                getCourseAssessments(selectedCourse);

        studentBox.setItems(
                FXCollections.observableArrayList(students)
        );

        assessmentBox.setItems(
                FXCollections.observableArrayList(assessments)
        );

        statusLabel.setText(
                "Students: " + students.size()
                        + " | Assessments: " + assessments.size()
        );

        if (students.isEmpty()) {
            statusLabel.setText(
                    "No students are currently enrolled in this course."
            );
        } else if (assessments.isEmpty()) {
            statusLabel.setText(
                    "No assignments, exams, or projects are available for this course."
            );
        }
    }

    private List<Student> getCourseStudents(Course course) {

        List<Student> students = new ArrayList<>();
        Set<String> addedStudentIds = new HashSet<>();

        for (Enrollment enrollment : enrollmentService.getAllEnrollments()) {

            if (enrollment == null
                    || enrollment.getStudent() == null
                    || enrollment.getCourse() == null
                    || enrollment.getStatus() == null) {
                continue;
            }

            boolean active = enrollment.getStatus()
                    .equalsIgnoreCase("Enrolled");

            boolean matchingCourse = enrollment.getCourse()
                    .getCourseCode()
                    .equalsIgnoreCase(course.getCourseCode());

            if (active && matchingCourse) {

                Student student = enrollment.getStudent();
                String studentId = student.getUserId();

                if (studentId != null
                        && addedStudentIds.add(studentId.toLowerCase())) {
                    students.add(student);
                }
            }
        }

        return students;
    }

    private List<Assessment> getCourseAssessments(Course course) {

        List<Assessment> assessments = new ArrayList<>();

        String courseCode = course.getCourseCode();

        List<Assignment> assignments =
                assignmentService.getCourseAssignments(courseCode);

        List<Exam> exams =
                examService.getCourseExams(courseCode);

        List<Project> projects =
                projectService.getCourseProjects(courseCode);

        if (assignments != null) {
            assessments.addAll(assignments);
        }

        if (exams != null) {
            assessments.addAll(exams);
        }

        if (projects != null) {
            assessments.addAll(projects);
        }

        return assessments;
    }

    private List<Course> getAssignedCourses() {

        List<Course> assignedCourses = new ArrayList<>();

        List<String> courseCodes =
                courseInstructorService.getCourseCodesForInstructor(
                        instructor.getUserId()
                );

        for (String courseCode : courseCodes) {

            Course course = courseService.getCourseByCode(courseCode);

            if (course != null) {
                assignedCourses.add(course);
            }
        }

        return assignedCourses;
    }

    private boolean hasSubmitted(
            Student student,
            Assessment assessment) {

        if (student == null || assessment == null) {
            return false;
        }

        String studentId = student.getUserId();
        String assessmentId = assessment.getAssessmentId();

        if (assessment instanceof Assignment) {
            return submissionService.hasSubmitted(
                    studentId,
                    assessmentId
            );
        }

        if (assessment instanceof Exam) {
            return examSubmissionService.hasSubmitted(
                    studentId,
                    assessmentId
            );
        }

        if (assessment instanceof Project) {
            return projectSubmissionService.hasSubmitted(
                    studentId,
                    assessmentId
            );
        }

        return false;
    }

    private void loadExistingGrade() {

        Student student = studentBox.getValue();
        Assessment assessment = assessmentBox.getValue();

        currentGrade = null;
        clearGradeFields();
        setGradingEnabled(false);

        if (student == null || assessment == null) {
            statusLabel.setText(
                    "Select a student and assessment."
            );
            return;
        }

        if (!hasSubmitted(student, assessment)) {

            statusLabel.setText(
                    "Not Submitted: This student has not submitted this assessment. "
                            + "Grading is unavailable."
            );

            return;
        }

        setGradingEnabled(true);

        currentGrade = gradingService.getGradeForAssessment(
                student.getUserId(),
                assessment.getAssessmentId()
        );

        if (currentGrade == null) {

            statusLabel.setText(
                    "Submitted: This student has submitted the assessment. "
                            + "You can now enter a grade."
            );

        } else {

            marksField.setText(
                    String.valueOf(currentGrade.getMarksObtained())
            );

            feedbackArea.setText(
                    currentGrade.getFeedback() == null
                            ? ""
                            : currentGrade.getFeedback()
            );

            statusLabel.setText(
                    "Already Graded: Existing grade loaded. You can update it."
            );
        }
    }

    private void setGradingEnabled(boolean enabled) {

        marksField.setDisable(!enabled);
        feedbackArea.setDisable(!enabled);
        saveButton.setDisable(!enabled);
    }

    private void saveGrade() {

        Student student = studentBox.getValue();
        Assessment assessment = assessmentBox.getValue();

        if (courseBox.getValue() == null) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Missing Course",
                    "Please select a course."
            );
            return;
        }

        if (student == null) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Missing Student",
                    "Please select a student."
            );
            return;
        }

        if (assessment == null) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Missing Assessment",
                    "Please select an assignment, exam, or project."
            );
            return;
        }

        // Check submission again before saving.
        if (!hasSubmitted(student, assessment)) {

            currentGrade = null;
            clearGradeFields();
            setGradingEnabled(false);

            statusLabel.setText(
                    "Not Submitted: A grade cannot be saved because "
                            + "the student has not submitted this assessment."
            );

            showAlert(
                    Alert.AlertType.WARNING,
                    "Submission Required",
                    "The student must submit this assessment before it can be graded."
            );

            return;
        }

        double marks;

        try {
            marks = Double.parseDouble(marksField.getText().trim());
        } catch (NumberFormatException exception) {
            showAlert(
                    Alert.AlertType.ERROR,
                    "Invalid Marks",
                    "Enter a valid number for marks obtained."
            );
            return;
        }

        if (!Double.isFinite(marks)
                || marks < 0
                || marks > assessment.getTotalMarks()) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Invalid Marks",
                    "Marks must be between 0 and "
                            + assessment.getTotalMarks() + "."
            );
            return;
        }

        try {

            String feedback = feedbackArea.getText().trim();

            if (currentGrade == null) {

                String gradeId = "GR-" + System.currentTimeMillis();

                GradeRecord newRecord = new GradeRecord(
                        gradeId,
                        student,
                        assessment,
                        marks,
                        LocalDate.now(),
                        feedback
                );

                gradingService.addGradeRecord(instructor, newRecord);

                currentGrade = newRecord;

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Grade Saved",
                        "The student's grade has been saved successfully."
                );

            } else {

                GradeRecord updatedRecord = new GradeRecord(
                        currentGrade.getGradeId(),
                        student,
                        assessment,
                        marks,
                        LocalDate.now(),
                        feedback
                );

                gradingService.updateGradeRecord(instructor, updatedRecord);

                currentGrade = updatedRecord;

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Grade Updated",
                        "The student's grade has been updated successfully."
                );
            }

            loadExistingGrade();

        } catch (IllegalArgumentException | IllegalStateException exception) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Unable to Save Grade",
                    exception.getMessage()
            );
        }
    }

    private void clearGradeFields() {

        if (marksField != null) {
            marksField.clear();
        }

        if (feedbackArea != null) {
            feedbackArea.clear();
        }

        currentGrade = null;
    }

    private Label createSubheading(String text) {
        return Ui.label(text, "form-label");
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
