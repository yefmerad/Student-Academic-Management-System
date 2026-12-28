package sams.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import sams.model.Student;
import sams.model.Course;
import sams.model.Enrollment;
import sams.model.GradeRecord;
import sams.model.AttendanceRecord;
import sams.model.Assignment;
import sams.model.Submission;

import sams.service.EnrollmentService;
import sams.service.CourseService;
import sams.service.GradingService;
import sams.service.AttendanceService;
import sams.service.AssignmentService;
import sams.service.SubmissionService;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class StudentDashboardView extends BorderPane {

    private static final double ATTENDANCE_THRESHOLD = 75.0;

    private final Student student;
    private final VBox contentArea;

    private Button activeNavigationButton;
    private Label pageTitleLabel;

    private VBox appearanceSettingsCard;

    private final EnrollmentService enrollmentService;
    private final CourseService courseService;
    private final GradingService gradingService;
    private final AttendanceService attendanceService;
    private final AssignmentService assignmentService;
    private final SubmissionService submissionService;

    public StudentDashboardView(Student student) {

        this.student = student;
        this.contentArea = new VBox(18);

        this.enrollmentService = new EnrollmentService();
        this.courseService = new CourseService();
        this.gradingService = new GradingService();
        this.attendanceService = new AttendanceService();
        this.assignmentService = new AssignmentService();
        this.submissionService = new SubmissionService();

        getStyleClass().add("app-root");

        VBox sidebar = createSidebar();
        setLeft(Ui.scrollableSidebar(sidebar, 248));

        VBox mainContent = new VBox(0);
        mainContent.setStyle("-fx-background-color: -fx-sams-bg;");

        HBox topBar = createTopBar();

        contentArea.getStyleClass().add("content-area");

        ScrollPane scrollPane = new ScrollPane(contentArea);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.getStyleClass().add("content-scroll");

        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        mainContent.getChildren().addAll(topBar, scrollPane);

        setCenter(mainContent);

        showDashboard();
    }

    // Sidebar
    private VBox createSidebar() {

        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");

        VBox logoBox = Ui.sidebarBrand("STUDENT PORTAL");

        Label menuLabel = Ui.label("MAIN MENU", "nav-section-label");

        Button dashboardButton = Ui.navButton("Dashboard", "dashboard");
        Button coursesButton = Ui.navButton("My Courses", "book");
        Button assignmentsButton = Ui.navButton("My Assignments", "assignment");
        Button examsButton = Ui.navButton("My Exams", "exam");
        Button projectsButton = Ui.navButton("My Projects", "folder");
        Button gradesButton = Ui.navButton("My Grades", "star");
        Button attendanceButton = Ui.navButton("Attendance", "attendance");
        Button transcriptButton = Ui.navButton("Transcript", "transcript");

        Button settingsButton = Ui.navButton("Settings", "settings");
        Button logoutButton = Ui.navButton("Logout", "logout");

        activeNavigationButton = dashboardButton;
        Ui.setActive(dashboardButton, true);

        dashboardButton.setOnAction(event -> {
            setActiveNavigation(dashboardButton, "Student Dashboard");
            showDashboard();
        });

        coursesButton.setOnAction(event -> {
            setActiveNavigation(coursesButton, "My Courses");
            showCourses();
        });

        assignmentsButton.setOnAction(event -> {
            setActiveNavigation(assignmentsButton, "My Assignments");
            setPageContent(new StudentAssignmentsView(student));
        });

        examsButton.setOnAction(event -> {
            setActiveNavigation(examsButton, "My Exams");
            setPageContent(new StudentExamsView(student));
        });

        projectsButton.setOnAction(event -> {
            setActiveNavigation(projectsButton, "My Projects");
            setPageContent(new StudentProjectsView(student));
        });

        gradesButton.setOnAction(event -> {
            setActiveNavigation(gradesButton, "My Grades");
            showGrades();
        });

        attendanceButton.setOnAction(event -> {
            setActiveNavigation(attendanceButton, "Attendance");
            showAttendance();
        });

        transcriptButton.setOnAction(event -> {
            setActiveNavigation(transcriptButton, "Academic Transcript");
            showTranscript();
        });

        settingsButton.setOnAction(event -> {
            setActiveNavigation(settingsButton, "Settings");
            showSettings();
        });

        logoutButton.setOnAction(event -> {
            if (getScene() != null) {
                getScene().setRoot(new LoginView());
            }
        });

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label accountLabel = Ui.label("ACCOUNT", "nav-section-label");

        sidebar.getChildren().addAll(
                logoBox,
                menuLabel,
                dashboardButton,
                coursesButton,
                assignmentsButton,
                examsButton,
                projectsButton,
                gradesButton,
                attendanceButton,
                transcriptButton,
                spacer,
                accountLabel,
                settingsButton,
                logoutButton
        );

        return sidebar;
    }

    // Top bar
    private HBox createTopBar() {

        pageTitleLabel = Ui.label("Student Dashboard", "top-bar-title");

        HBox userChip = Ui.userChip(student.getFullName(), "Student");

        HBox topBar = new HBox(pageTitleLabel, Ui.hSpacer(), userChip);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);

        return topBar;
    }

    // Update active navigation button and page title
    private void setActiveNavigation(Button button, String pageTitle) {

        Ui.setActive(activeNavigationButton, false);
        activeNavigationButton = button;
        Ui.setActive(activeNavigationButton, true);

        if (pageTitleLabel != null) {
            pageTitleLabel.setText(pageTitle);
        }
    }

    // Display content
    private void setPageContent(Node content) {

        contentArea.getChildren().clear();
        contentArea.getChildren().add(content);
    }

    // Get active student enrollments
    private List<Enrollment> getActiveEnrollments() {

        List<Enrollment> results = new ArrayList<>();

        List<Enrollment> studentEnrollments =
                enrollmentService.getStudentEnrollments(student.getUserId());

        for (Enrollment enrollment : studentEnrollments) {

            if (enrollment.getStatus() != null
                    && enrollment.getStatus().equalsIgnoreCase("Enrolled")) {

                results.add(enrollment);
            }
        }

        return results;
    }

    // Calculate GPA using fully completed courses only
    private double calculateCurrentGPA() {

        List<GradeRecord> grades =
                gradingService.getStudentGrades(student.getUserId());

        Map<String, Course> courses = new LinkedHashMap<>();

        for (GradeRecord record : grades) {

            Course course = record.getAssessment().getCourse();

            courses.putIfAbsent(
                    course.getCourseCode().toUpperCase(),
                    course
            );
        }

        int totalCreditHours = 0;
        double totalGradePoints = 0;

        for (Course course : courses.values()) {

            String courseCode = course.getCourseCode();

            double totalWeight =
                    gradingService.getCourseAssessmentWeight(courseCode);

            boolean completed =
                    Math.abs(totalWeight - 100.0) <= 0.01
                    && gradingService.hasAllCourseAssessmentsGraded(
                            student.getUserId(), courseCode);

            if (completed) {

                double gradePoints =
                        gradingService.getStudentCourseGradePoints(
                                student.getUserId(), courseCode);

                int creditHours = course.getCreditHours();

                totalCreditHours += creditHours;
                totalGradePoints += gradePoints * creditHours;
            }
        }

        if (totalCreditHours == 0) {
            return -1;
        }

        return totalGradePoints / totalCreditHours;
    }

    // Calculate overall attendance percentage
    private double calculateOverallAttendance() {

        List<AttendanceRecord> records =
                attendanceService.getStudentAttendance(student.getUserId());

        if (records.isEmpty()) {
            return -1;
        }

        int attendedClasses = 0;

        for (AttendanceRecord record : records) {

            String status = record.getStatus();

            if (status != null
                    && (status.equalsIgnoreCase("Present")
                    || status.equalsIgnoreCase("Late"))) {

                attendedClasses++;
            }
        }

        return (double) attendedClasses / records.size() * 100;
    }

    // Calculate pending assignments
    private int calculatePendingAssignments() {

        List<Enrollment> enrollments = getActiveEnrollments();

        List<Assignment> assignments =
                assignmentService.getAllAssignments();

        List<Submission> submissions =
                submissionService.getStudentSubmissions(student.getUserId());

        int pendingCount = 0;

        for (Assignment assignment : assignments) {

            boolean isEnrolled = false;

            for (Enrollment enrollment : enrollments) {

                if (enrollment.getCourse().getCourseCode()
                        .equalsIgnoreCase(
                                assignment.getCourse().getCourseCode())) {

                    isEnrolled = true;
                    break;
                }
            }

            if (!isEnrolled) {
                continue;
            }

            boolean isSubmitted = false;

            for (Submission submission : submissions) {

                if (submission.getAssignment().getAssessmentId()
                        .equalsIgnoreCase(assignment.getAssessmentId())) {

                    if (!submission.getStatus().equalsIgnoreCase("Pending")) {
                        isSubmitted = true;
                    }

                    break;
                }
            }

            if (!isSubmitted) {
                pendingCount++;
            }
        }

        return pendingCount;
    }

    // Dashboard overview
    private void showDashboard() {

        Label welcome = Ui.label(
                "Welcome back, " + student.getFullName() + "!",
                "page-title"
        );

        Label description = Ui.label(
                "Here is an overview of your academic activities.",
                "page-subtitle"
        );

        GridPane cards = createTwoColumnGrid();

        int enrolledCount = getActiveEnrollments().size();

        double currentGPA = calculateCurrentGPA();
        double attendance = calculateOverallAttendance();

        int pendingAssignments = calculatePendingAssignments();

        String gpaValue = currentGPA < 0
                ? "N/A"
                : String.format("%.2f", currentGPA);

        String attendanceValue = attendance < 0
                ? "N/A"
                : String.format("%.1f%%", attendance);

        cards.add(Ui.statCard(
                "book",
                "Enrolled Courses",
                String.valueOf(enrolledCount),
                "Your current courses"
        ), 0, 0);

        cards.add(Ui.statCard(
                "star",
                "Current GPA",
                gpaValue,
                "Completed courses only"
        ), 1, 0);

        cards.add(Ui.statCard(
                "attendance",
                "Attendance",
                attendanceValue,
                "Overall attendance record"
        ), 0, 1);

        cards.add(Ui.statCard(
                "assignment",
                "Pending Assignments",
                String.valueOf(pendingAssignments),
                "Assignments awaiting submission"
        ), 1, 1);

        VBox overview = new VBox(
                8,
                welcome,
                description,
                cards
        );

        setPageContent(overview);
    }

    private GridPane createTwoColumnGrid() {

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);

        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(50);
        left.setHgrow(Priority.ALWAYS);
        left.setFillWidth(true);

        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(50);
        right.setHgrow(Priority.ALWAYS);
        right.setFillWidth(true);

        grid.getColumnConstraints().addAll(left, right);
        return grid;
    }

    // My courses
    private void showCourses() {

        VBox page = new VBox(16);
        page.getChildren().add(Ui.pageHeader(
                "My Courses",
                "Here are the courses you are currently enrolled in."
        ));

        VBox courseList = new VBox(12);
        List<Enrollment> enrollments = getActiveEnrollments();

        if (enrollments.isEmpty()) {

            courseList.getChildren().add(Ui.emptyState(
                    "book",
                    "No enrolled courses",
                    "You are not enrolled in any courses yet."
            ));

        } else {

            for (Enrollment enrollment : enrollments) {

                Course course = courseService.getCourseByCode(
                        enrollment.getCourse().getCourseCode()
                );

                if (course == null) {
                    course = enrollment.getCourse();
                }

                Label courseCode = Ui.label(course.getCourseCode(), "pill", "pill-accent");
                Label status = Ui.label("Enrolled", "pill", "pill-success");

                HBox topRow = new HBox(courseCode, Ui.hSpacer(), status);
                topRow.setAlignment(Pos.CENTER_LEFT);

                Label courseName = Ui.label(course.getCourseName(), "card-title");
                courseName.setWrapText(true);

                Label meta = Ui.label(
                        "Credit hours: " + course.getCreditHours()
                                + "    |    Capacity: " + course.getCapacity(),
                        "muted"
                );

                VBox courseCard = new VBox(8, topRow, courseName, meta);

                String courseDescription = course.getDescription();
                if (courseDescription != null && !courseDescription.isBlank()) {
                    Label descriptionLabel = Ui.label(courseDescription, "faint");
                    descriptionLabel.setWrapText(true);
                    courseCard.getChildren().add(descriptionLabel);
                }

                courseCard.getStyleClass().add("card");
                courseCard.setMaxWidth(Double.MAX_VALUE);

                courseList.getChildren().add(courseCard);
            }
        }

        page.getChildren().add(courseList);
        setPageContent(page);
    }

    // My grades
    private void showGrades() {

        setPageContent(new StudentGradesView(student));
    }

    // Attendance
    private void showAttendance() {

        VBox page = new VBox(16);
        page.getChildren().add(Ui.pageHeader(
                "My Attendance",
                "Track your attendance records and attendance percentage."
        ));

        List<AttendanceRecord> records =
                attendanceService.getStudentAttendance(student.getUserId());

        int totalClasses = records.size();
        int presentCount = 0;
        int absentCount = 0;
        int lateCount = 0;

        for (AttendanceRecord record : records) {

            String status = record.getStatus();

            if (status == null) {
                continue;
            }

            if (status.equalsIgnoreCase("Present")) {
                presentCount++;
            } else if (status.equalsIgnoreCase("Absent")) {
                absentCount++;
            } else if (status.equalsIgnoreCase("Late")) {
                lateCount++;
            }
        }

        int attendedClasses = presentCount + lateCount;

        String overallPercentage = totalClasses == 0
                ? "N/A"
                : String.format(
                        "%.1f%%",
                        (double) attendedClasses / totalClasses * 100
                );

        double overallValue = totalClasses == 0
                ? -1
                : (double) attendedClasses / totalClasses * 100;

        GridPane statistics = createTwoColumnGrid();

        statistics.add(Ui.statCard(
                "attendance",
                "Total Classes",
                String.valueOf(totalClasses),
                "Recorded classes"
        ), 0, 0);

        statistics.add(Ui.statCard(
                "check",
                "Present",
                String.valueOf(presentCount),
                "Classes attended"
        ), 1, 0);

        statistics.add(Ui.statCard(
                "warning",
                "Absent",
                String.valueOf(absentCount),
                "Classes missed"
        ), 0, 1);

        statistics.add(Ui.statCard(
                "assignment",
                "Late",
                String.valueOf(lateCount),
                "Late arrivals"
        ), 1, 1);

        VBox percentageCard = Ui.statCard(
                "star",
                "Overall Attendance",
                overallPercentage,
                "Present and Late count as attended"
        );

        Label overallWarning = new Label();
        overallWarning.setWrapText(true);

        if (totalClasses == 0) {
            overallWarning.setText(
                    "Attendance information is not available yet."
            );
            overallWarning.getStyleClass().add("muted");
        } else if (overallValue < ATTENDANCE_THRESHOLD) {
            overallWarning.setText(
                    "Your attendance is below the "
                    + ATTENDANCE_THRESHOLD + "% threshold."
            );
            overallWarning.getStyleClass().add("danger-text");
        } else {
            overallWarning.setText(
                    "Your attendance is meeting the required threshold."
            );
            overallWarning.getStyleClass().add("success-text");
        }

        percentageCard.getChildren().add(overallWarning);

        Label courseHeading = Ui.label("Attendance by Course", "section-title");

        VBox courseList = new VBox(12);
        List<Course> recordedCourses = new ArrayList<>();

        for (AttendanceRecord record : records) {

            Course course = record.getCourse();

            if (course == null) {
                continue;
            }

            boolean alreadyAdded = false;

            for (Course existingCourse : recordedCourses) {
                if (existingCourse.getCourseCode().equalsIgnoreCase(
                        course.getCourseCode())) {
                    alreadyAdded = true;
                    break;
                }
            }

            if (!alreadyAdded) {
                recordedCourses.add(course);
            }
        }

        if (recordedCourses.isEmpty()) {

            courseList.getChildren().add(Ui.emptyState(
                    "attendance",
                    "No course attendance yet",
                    "No course attendance records are available yet."
            ));

        } else {

            for (Course course : recordedCourses) {

                double coursePercentage =
                        attendanceService.getAttendancePercentage(
                                student.getUserId(),
                                course.getCourseCode()
                        );

                Label courseName = Ui.label(
                        course.getCourseCode() + " - " + course.getCourseName(),
                        "item-title"
                );
                courseName.setWrapText(true);

                Label coursePercentageLabel = Ui.label(
                        String.format(
                                "Attendance: %.1f%%",
                                coursePercentage
                        ),
                        "muted"
                );

                Label courseWarning = new Label();

                if (attendanceService.isBelowAttendanceThreshold(
                        student.getUserId(),
                        course.getCourseCode(),
                        ATTENDANCE_THRESHOLD)) {

                    courseWarning.setText(
                            "Below the " + ATTENDANCE_THRESHOLD + "% threshold"
                    );
                    courseWarning.getStyleClass().add("pill");
                    courseWarning.getStyleClass().add("pill-danger");

                } else {
                    courseWarning.setText(
                            "Meeting the attendance threshold"
                    );
                    courseWarning.getStyleClass().add("pill");
                    courseWarning.getStyleClass().add("pill-success");
                }

                ProgressBar progress = new ProgressBar(
                        Math.max(0, Math.min(1, coursePercentage / 100.0))
                );
                progress.setMaxWidth(Double.MAX_VALUE);

                HBox topRow = new HBox(
                        10,
                        new VBox(4, courseName, coursePercentageLabel),
                        Ui.hSpacer(),
                        courseWarning
                );
                topRow.setAlignment(Pos.CENTER_LEFT);

                VBox courseCard = new VBox(10, topRow, progress);
                courseCard.getStyleClass().add("card");
                courseCard.setMaxWidth(Double.MAX_VALUE);

                courseList.getChildren().add(courseCard);
            }
        }

        Label recordsHeading = Ui.label("Attendance History", "section-title");

        VBox recordList = new VBox(12);

        if (records.isEmpty()) {

            recordList.getChildren().add(Ui.emptyState(
                    "attendance",
                    "No attendance records",
                    "No attendance records are available yet."
            ));

        } else {

            for (AttendanceRecord record : records) {

                if (record.getCourse() == null) {
                    continue;
                }

                Label courseName = Ui.label(
                        record.getCourse().getCourseCode()
                                + " - "
                                + record.getCourse().getCourseName(),
                        "item-title"
                );

                Label date = Ui.label(
                        "Date: " + record.getAttendanceDate(),
                        "faint"
                );

                String recordStatus = record.getStatus() == null
                        ? "Not specified"
                        : record.getStatus();

                Label status = new Label(recordStatus);
                status.getStyleClass().add("pill");

                if (recordStatus.equalsIgnoreCase("Present")) {
                    status.getStyleClass().add("pill-success");
                } else if (recordStatus.equalsIgnoreCase("Absent")) {
                    status.getStyleClass().add("pill-danger");
                } else {
                    status.getStyleClass().add("pill-warning");
                }

                HBox recordDetails = new HBox(
                        15,
                        new VBox(5, courseName, date),
                        Ui.hSpacer(),
                        status
                );

                recordDetails.setAlignment(Pos.CENTER_LEFT);

                VBox recordCard = new VBox(recordDetails);
                recordCard.getStyleClass().add("card-flat");
                recordCard.setMaxWidth(Double.MAX_VALUE);

                recordList.getChildren().add(recordCard);
            }
        }

        page.getChildren().addAll(
                statistics,
                percentageCard,
                courseHeading,
                courseList,
                recordsHeading,
                recordList
        );

        setPageContent(page);
    }

    // Academic Transcript
    private void showTranscript() {

        VBox page = new VBox(16);
        page.getChildren().add(Ui.pageHeader(
                "Academic Transcript",
                "Your academic results and overall academic performance."
        ));

        Map<String, Course> courses = new LinkedHashMap<>();

        for (Enrollment enrollment : getActiveEnrollments()) {

            Course course = enrollment.getCourse();

            courses.putIfAbsent(
                    course.getCourseCode().toUpperCase(),
                    course
            );
        }

        List<GradeRecord> grades =
                gradingService.getStudentGrades(student.getUserId());

        for (GradeRecord record : grades) {

            Course course = record.getAssessment().getCourse();

            courses.putIfAbsent(
                    course.getCourseCode().toUpperCase(),
                    course
            );
        }

        VBox courseList = new VBox(12);

        int totalCreditHours = 0;
        double totalGradePoints = 0;
        int completedCourses = 0;

        if (courses.isEmpty()) {

            courseList.getChildren().add(Ui.emptyState(
                    "transcript",
                    "Transcript not available",
                    "Your transcript is not available yet."
            ));

        } else {

            for (Course course : courses.values()) {

                String courseCode = course.getCourseCode();

                double totalWeight =
                        gradingService.getCourseAssessmentWeight(courseCode);

                double gradedWeight =
                        gradingService.getStudentCourseGradedWeight(
                                student.getUserId(), courseCode);

                boolean correctWeight =
                        Math.abs(totalWeight - 100.0) <= 0.01;

                boolean completed =
                        correctWeight
                        && gradingService.hasAllCourseAssessmentsGraded(
                                student.getUserId(), courseCode);

                Label courseName = Ui.label(
                        courseCode + " - " + course.getCourseName(),
                        "item-title"
                );
                courseName.setWrapText(true);

                Label credits = Ui.label(
                        "Credit Hours: " + course.getCreditHours(),
                        "muted"
                );

                Label assessmentWeight = Ui.label(
                        String.format(
                                "Total Assessment Weight: %.2f%%",
                                totalWeight
                        ),
                        "muted"
                );

                Label gradedWeightLabel = Ui.label(
                        String.format(
                                "Graded Assessment Weight: %.2f%%",
                                gradedWeight
                        ),
                        "muted"
                );

                Label percentage;
                Label grade;
                Label points;
                Label status;

                if (completed) {

                    double finalPercentage =
                            gradingService.getStudentCourseFinalGrade(
                                    student.getUserId(), courseCode);

                    String letterGrade =
                            gradingService.getStudentCourseLetterGrade(
                                    student.getUserId(), courseCode);

                    double gradePoints =
                            gradingService.getStudentCourseGradePoints(
                                    student.getUserId(), courseCode);

                    percentage = Ui.label(
                            String.format(
                                    "Final Percentage: %.2f%%",
                                    finalPercentage
                            ),
                            "body-text"
                    );

                    grade = Ui.label("Letter Grade: " + letterGrade, "body-text");

                    points = Ui.label(
                            String.format("GPA Points: %.2f", gradePoints),
                            "body-text"
                    );

                    status = Ui.label("Complete", "pill", "pill-success");

                    totalCreditHours += course.getCreditHours();
                    totalGradePoints +=
                            gradePoints * course.getCreditHours();

                    completedCourses++;

                } else {

                    percentage = Ui.label(
                            String.format(
                                    "Current Weighted Score: %.2f / 100",
                                    gradingService.getStudentCourseTotal(
                                            student.getUserId(), courseCode)
                            ),
                            "body-text"
                    );

                    grade = Ui.label("Letter Grade: Pending", "body-text");
                    points = Ui.label("GPA Points: Pending", "body-text");

                    String statusText;
                    if (totalWeight <= 0) {
                        statusText = "No assessments available";
                    } else if (!correctWeight) {
                        statusText = "Assessment weights must total 100%";
                    } else {
                        statusText = "Waiting for all assessments to be graded";
                    }

                    status = Ui.label(statusText, "pill", "pill-warning");
                }

                GridPane detailsGrid = new GridPane();
                detailsGrid.setHgap(24);
                detailsGrid.setVgap(6);

                Label weightLabel = Ui.label("Assessment Weight", "form-label");
                Label gradedLabel = Ui.label("Graded Weight", "form-label");
                Label gradeLabel = Ui.label("Result", "form-label");
                Label statusLabel = Ui.label("Status", "form-label");

                detailsGrid.add(weightLabel, 0, 0);
                detailsGrid.add(assessmentWeight, 0, 1);
                detailsGrid.add(gradedLabel, 1, 0);
                detailsGrid.add(gradedWeightLabel, 1, 1);
                detailsGrid.add(gradeLabel, 2, 0);
                detailsGrid.add(new VBox(4, percentage, grade, points), 2, 1);
                detailsGrid.add(statusLabel, 3, 0);
                detailsGrid.add(status, 3, 1);
                detailsGrid.setAlignment(Pos.TOP_LEFT);

                HBox headerRow = new HBox(
                        10,
                        new VBox(4, courseName, credits),
                        Ui.hSpacer()
                );
                headerRow.setAlignment(Pos.TOP_LEFT);

                VBox card = new VBox(14, headerRow, detailsGrid);
                card.getStyleClass().add("card");
                card.setMaxWidth(Double.MAX_VALUE);

                courseList.getChildren().add(card);
            }
        }

        double cumulativeGPA = totalCreditHours == 0
                ? 0
                : totalGradePoints / totalCreditHours;

        GridPane summary = createTwoColumnGrid();

        summary.add(Ui.statCard(
                "book",
                "Total Courses",
                String.valueOf(courses.size()),
                "Courses in your academic record"
        ), 0, 0);

        summary.add(Ui.statCard(
                "check",
                "Completed Courses",
                String.valueOf(completedCourses),
                "Courses with finalized grades"
        ), 1, 0);

        summary.add(Ui.statCard(
                "transcript",
                "Completed Credit Hours",
                String.valueOf(totalCreditHours),
                "Credits from completed courses"
        ), 0, 1);

        summary.add(Ui.statCard(
                "star",
                "Cumulative GPA",
                totalCreditHours == 0
                        ? "N/A"
                        : String.format("%.2f", cumulativeGPA),
                "Provisional 4.0 scale"
        ), 1, 1);

        page.getChildren().addAll(
                summary,
                Ui.label("Course Results", "section-title"),
                courseList
        );

        setPageContent(page);
    }

    // Settings
    private void showSettings() {

        if (appearanceSettingsCard == null) {
            appearanceSettingsCard = Ui.appearanceCard();
        }

        VBox accountCard = new VBox(14);
        accountCard.getStyleClass().add("form-card");
        accountCard.getChildren().add(Ui.sectionHeading("user", "Account Details"));

        GridPane info = new GridPane();
        info.setHgap(28);
        info.setVgap(12);

        addInfoRow(info, 0, "Full Name", student.getFullName());
        addInfoRow(info, 1, "Student ID", student.getUserId());
        addInfoRow(info, 2, "Username", student.getUserName());
        addInfoRow(info, 3, "Email", student.getEmail());
        addInfoRow(info, 4, "Phone Number", student.getPhoneNumber());
        addInfoRow(info, 5, "Program", student.getProgram());
        addInfoRow(info, 6, "Academic Year", String.valueOf(student.getAcademicYear()));
        addInfoRow(info, 7, "Status", student.getStatus());

        accountCard.getChildren().add(info);

        VBox page = new VBox(16);
        page.getChildren().addAll(
                Ui.pageHeader("Settings", "Manage your profile and application appearance."),
                appearanceSettingsCard,
                accountCard
        );

        setPageContent(page);
    }

    private void addInfoRow(GridPane grid, int row, String label, String value) {

        grid.add(Ui.label(label, "form-label"), 0, row);
        grid.add(Ui.label(value == null ? "-" : value, "body-text"), 1, row);
    }
}
