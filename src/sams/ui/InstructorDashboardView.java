
package sams.ui;

import java.util.ArrayList;
import java.util.List;

import sams.model.Course;
import sams.model.Enrollment;
import sams.model.Instructor;
import sams.model.Student;

import sams.service.CourseService;
import sams.service.CourseInstructorService;
import sams.service.EnrollmentService;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class InstructorDashboardView extends BorderPane {

    private final Instructor instructor;

    private final CourseService courseService;
    private final CourseInstructorService courseInstructorService;
    private final EnrollmentService enrollmentService;

    private final VBox contentArea;
    private Label pageTitle;
    private Button activeNavigationButton;

    private TableView<Course> courseTable;
    private TableView<Enrollment> studentTable;
    private ComboBox<Course> studentCourseBox;
    private Label studentCountLabel;

    private VBox appearanceSettingsCard;

    public InstructorDashboardView(Instructor instructor) {

        this.instructor = instructor;

        courseService = new CourseService();
        courseInstructorService = new CourseInstructorService();
        enrollmentService = new EnrollmentService();

        contentArea = new VBox(18);
        contentArea.getStyleClass().add("content-area");

        getStyleClass().add("app-root");

        createSidebar();
        setLeft(Ui.scrollableSidebar((VBox) getLeft(), 248));

        VBox mainContent = new VBox(0);
        mainContent.setStyle("-fx-background-color: -fx-sams-bg;");

        mainContent.getChildren().addAll(
                createTopBar(),
                createContentScroll()
        );

        setCenter(mainContent);

        showDashboard();
    }

    private void createSidebar() {

        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");

        VBox logoBox = Ui.sidebarBrand("INSTRUCTOR PORTAL");

        Label menuLabel = Ui.label("MAIN MENU", "nav-section-label");

        Button dashboardButton = Ui.navButton("Dashboard", "dashboard");
        Button coursesButton = Ui.navButton("My Courses", "book");
        Button studentsButton = Ui.navButton("My Students", "people");
        Button gradesButton = Ui.navButton("Grade Management", "star");
        Button attendanceButton = Ui.navButton("Attendance", "calendar-check");
        Button settingsButton = Ui.navButton("Settings", "settings");
        Button logoutButton = Ui.navButton("Logout", "logout");

        activeNavigationButton = dashboardButton;
        Ui.setActive(dashboardButton, true);

        dashboardButton.setOnAction(event -> {
            setActiveNavigation(dashboardButton);
            showDashboard();
        });

        coursesButton.setOnAction(event -> {
            setActiveNavigation(coursesButton);
            showCourses();
        });

        studentsButton.setOnAction(event -> {
            setActiveNavigation(studentsButton);
            showStudents();
        });

        gradesButton.setOnAction(event -> {
            setActiveNavigation(gradesButton);
            showGradeManagement();
        });

        attendanceButton.setOnAction(event -> {
            setActiveNavigation(attendanceButton);
            showAttendance();
        });

        settingsButton.setOnAction(event -> {
            setActiveNavigation(settingsButton);
            showSettings();
        });

        logoutButton.setOnAction(event -> {
            if (getScene() != null) {
                getScene().setRoot(new LoginView());
            }
        });

        Label accountLabel = Ui.label("ACCOUNT", "nav-section-label");
        Region spacer = Ui.vSpacer();

        sidebar.getChildren().addAll(
                logoBox,
                menuLabel,
                dashboardButton,
                coursesButton,
                studentsButton,
                gradesButton,
                attendanceButton,
                spacer,
                accountLabel,
                settingsButton,
                logoutButton
        );

        setLeft(sidebar);
    }

    private void setActiveNavigation(Button button) {

        Ui.setActive(activeNavigationButton, false);
        activeNavigationButton = button;
        Ui.setActive(activeNavigationButton, true);
    }

    private HBox createTopBar() {

        pageTitle = Ui.label("Dashboard", "top-bar-title");

        HBox userChip = Ui.userChip(instructor.getFullName(), "Instructor");

        HBox topBar = new HBox(pageTitle, Ui.hSpacer(), userChip);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);

        return topBar;
    }

    private ScrollPane createContentScroll() {

        ScrollPane scrollPane = new ScrollPane(contentArea);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("content-scroll");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        return scrollPane;
    }

    private void setPage(String title, VBox content) {

        if (pageTitle != null) {
            pageTitle.setText(title);
        }

        contentArea.getChildren().setAll(content.getChildren());
    }

    private void showDashboard() {

        VBox content = new VBox(16);

        List<Course> assignedCourses = getAssignedCourses();

        content.getChildren().add(Ui.pageHeader(
                "Welcome, " + instructor.getFullName(),
                "Here is an overview of your teaching activities."
        ));

        HBox statistics = new HBox(16);

        Node coursesCard = Ui.statCard(
                "book",
                "Assigned Courses",
                String.valueOf(assignedCourses.size()),
                "Courses you are teaching"
        );

        Node studentsCard = Ui.statCard(
                "people",
                "Enrolled Students",
                String.valueOf(getEnrolledStudents().size()),
                "Active course enrollments"
        );

        HBox.setHgrow(coursesCard, Priority.ALWAYS);
        HBox.setHgrow(studentsCard, Priority.ALWAYS);

        statistics.getChildren().addAll(coursesCard, studentsCard);

        VBox courseSection = new VBox(10);

        Label courseHeading = Ui.label("Your Assigned Courses", "section-title");

        createCourseTable();

        courseTable.setItems(
                FXCollections.observableArrayList(assignedCourses)
        );

        Label hint = Ui.label(
                "Select a course to inspect its details.",
                "muted"
        );

        courseSection.getChildren().addAll(
                courseHeading,
                courseTable,
                hint
        );

        content.getChildren().addAll(
                statistics,
                courseSection
        );

        setPage("Dashboard", content);
    }

    private void showCourses() {

        VBox content = new VBox(16);

        content.getChildren().add(Ui.pageHeader(
                "My Courses",
                "Courses assigned to your instructor account."
        ));

        createCourseTable();

        List<Course> assignedCourses = getAssignedCourses();

        courseTable.setItems(
                FXCollections.observableArrayList(assignedCourses)
        );

        if (assignedCourses.isEmpty()) {
            content.getChildren().add(Ui.emptyState(
                    "book",
                    "No assigned courses",
                    "No assigned courses were found for your account."
            ));
        } else {
            content.getChildren().add(courseTable);
        }

        setPage("My Courses", content);
    }

    private void showStudents() {

        VBox content = new VBox(16);

        content.getChildren().add(Ui.pageHeader(
                "My Students",
                "View students enrolled in your assigned courses."
        ));

        List<Course> assignedCourses = getAssignedCourses();

        studentCourseBox = new ComboBox<>(
                FXCollections.observableArrayList(assignedCourses)
        );

        studentCourseBox.setPromptText("Select a course");
        studentCourseBox.setPrefWidth(360);
        studentCourseBox.setPrefHeight(38);

        studentCourseBox.setCellFactory(listView ->
                new ListCell<>() {
                    @Override
                    protected void updateItem(Course course, boolean empty) {
                        super.updateItem(course, empty);

                        setText(empty || course == null
                                ? null
                                : course.getCourseCode() + " - "
                                        + course.getCourseName());
                    }
                }
        );

        studentCourseBox.setButtonCell(
                new ListCell<>() {
                    @Override
                    protected void updateItem(Course course, boolean empty) {
                        super.updateItem(course, empty);

                        setText(empty || course == null
                                ? null
                                : course.getCourseCode() + " - "
                                        + course.getCourseName());
                    }
                }
        );

        studentCountLabel = Ui.label(
                "Select a course to view its enrolled students.",
                "muted"
        );

        studentCountLabel.setWrapText(true);

        studentTable = createStudentTable();

        studentCourseBox.setOnAction(event -> refreshStudentTable());

        Button refreshButton = new Button("Refresh Students");
        refreshButton.getStyleClass().add("secondary-button");
        refreshButton.setGraphic(Ui.iconBox("refresh", 16));
        refreshButton.setGraphicTextGap(8);
        refreshButton.setOnAction(event -> refreshStudentTable());

        HBox selectionRow = new HBox(12);
        selectionRow.setAlignment(Pos.CENTER_LEFT);
        selectionRow.getChildren().addAll(
                studentCourseBox,
                refreshButton
        );

        content.getChildren().addAll(
                selectionRow,
                studentCountLabel,
                studentTable
        );

        if (assignedCourses.isEmpty()) {
            studentCountLabel.setText(
                    "You have no assigned courses yet."
            );
        }

        setPage("My Students", content);
    }

    private void showGradeManagement() {

        VBox content = new VBox(16);

        InstructorGradeView gradeView =
                new InstructorGradeView(instructor);

        content.getChildren().add(gradeView);

        setPage("Grade Management", content);
    }

    private void showAttendance() {

        VBox content = new VBox(16);

        InstructorAttendanceView attendanceView =
                new InstructorAttendanceView(instructor);

        content.getChildren().add(attendanceView);

        setPage("Attendance", content);
    }

    private void showSettings() {

        if (appearanceSettingsCard == null) {
            appearanceSettingsCard = Ui.appearanceCard();
        }

        VBox profileCard = new VBox(14);
        profileCard.getStyleClass().add("form-card");
        profileCard.getChildren().add(Ui.sectionHeading("person", "Profile"));

        GridPane info = new GridPane();
        info.setHgap(28);
        info.setVgap(10);

        addProfileRow(info, 0, "Full Name", instructor.getFullName());
        addProfileRow(info, 1, "Instructor ID", instructor.getUserId());
        addProfileRow(info, 2, "Username", instructor.getUserName());
        addProfileRow(info, 3, "Email", instructor.getEmail());
        addProfileRow(info, 4, "Phone Number", instructor.getPhoneNumber());
        addProfileRow(info, 5, "Department", instructor.getDepartment());
        addProfileRow(info, 6, "Specialization", instructor.getSpecialization());

        profileCard.getChildren().add(info);

        VBox content = new VBox(16);

        content.getChildren().addAll(
                Ui.pageHeader(
                        "Settings",
                        "Manage your profile and application appearance."
                ),
                appearanceSettingsCard,
                profileCard
        );

        setPage("Settings", content);
    }

    private void addProfileRow(
            GridPane grid,
            int row,
            String label,
            String value) {

        grid.add(Ui.label(label, "form-label"), 0, row);
        grid.add(
                Ui.label(value == null ? "-" : value, "body-text"),
                1,
                row
        );
    }

    private TableView<Enrollment> createStudentTable() {

        TableView<Enrollment> table = new TableView<>();

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        TableColumn<Enrollment, String> idColumn =
                new TableColumn<>("Student ID");

        idColumn.setCellValueFactory(data -> {
            Student student = data.getValue().getStudent();

            return new SimpleStringProperty(
                    student == null ? "" : student.getUserId()
            );
        });

        TableColumn<Enrollment, String> nameColumn =
                new TableColumn<>("Student Name");

        nameColumn.setCellValueFactory(data -> {
            Student student = data.getValue().getStudent();

            return new SimpleStringProperty(
                    student == null ? "" : student.getFullName()
            );
        });

        TableColumn<Enrollment, String> courseColumn =
                new TableColumn<>("Course Code");

        courseColumn.setCellValueFactory(data -> {
            Course course = data.getValue().getCourse();

            return new SimpleStringProperty(
                    course == null ? "" : course.getCourseCode()
            );
        });

        TableColumn<Enrollment, String> dateColumn =
                new TableColumn<>("Enrollment Date");

        dateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getEnrollmentDate())
                )
        );

        table.getColumns().addAll(
                idColumn,
                nameColumn,
                courseColumn,
                dateColumn
        );

        styleTable(table);

        table.setPrefHeight(400);
        table.setMinHeight(250);

        table.setPlaceholder(
                Ui.label(
                        "Select a course to view its enrolled students.",
                        "muted"
                )
        );

        return table;
    }

    private void refreshStudentTable() {

        if (studentTable == null || studentCourseBox == null) {
            return;
        }

        Course selectedCourse = studentCourseBox.getValue();

        if (selectedCourse == null) {

            studentTable.setItems(
                    FXCollections.observableArrayList()
            );

            studentCountLabel.setText(
                    "Select a course to view its enrolled students."
            );

            return;
        }

        List<Enrollment> matchingEnrollments = new ArrayList<>();

        for (Enrollment enrollment : enrollmentService.getAllEnrollments()) {

            if (enrollment == null
                    || enrollment.getStudent() == null
                    || enrollment.getCourse() == null
                    || enrollment.getStatus() == null) {
                continue;
            }

            boolean active =
                    enrollment.getStatus().equalsIgnoreCase("Enrolled");

            boolean matchingCourse =
                    enrollment.getCourse().getCourseCode()
                            .equalsIgnoreCase(
                                    selectedCourse.getCourseCode()
                            );

            if (active && matchingCourse) {
                matchingEnrollments.add(enrollment);
            }
        }

        studentTable.setItems(
                FXCollections.observableArrayList(matchingEnrollments)
        );

        studentCountLabel.setText(
                "Enrolled students: " + matchingEnrollments.size()
        );
    }

    private List<Enrollment> getEnrolledStudents() {

        List<Enrollment> result = new ArrayList<>();

        List<Course> assignedCourses = getAssignedCourses();

        for (Enrollment enrollment : enrollmentService.getAllEnrollments()) {

            if (enrollment == null
                    || enrollment.getStudent() == null
                    || enrollment.getCourse() == null
                    || enrollment.getStatus() == null) {
                continue;
            }

            if (!enrollment.getStatus().equalsIgnoreCase("Enrolled")) {
                continue;
            }

            for (Course assignedCourse : assignedCourses) {

                if (assignedCourse.getCourseCode().equalsIgnoreCase(
                        enrollment.getCourse().getCourseCode())) {

                    result.add(enrollment);
                    break;
                }
            }
        }

        return result;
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

    private void createCourseTable() {

        courseTable = new TableView<>();

        courseTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        TableColumn<Course, String> codeColumn =
                new TableColumn<>("Course Code");

        codeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getCourseCode()
                )
        );

        TableColumn<Course, String> nameColumn =
                new TableColumn<>("Course Name");

        nameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getCourseName()
                )
        );

        TableColumn<Course, String> creditColumn =
                new TableColumn<>("Credit Hours");

        creditColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getCreditHours())
                )
        );

        TableColumn<Course, String> capacityColumn =
                new TableColumn<>("Capacity");

        capacityColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getCapacity())
                )
        );

        courseTable.getColumns().addAll(
                codeColumn,
                nameColumn,
                creditColumn,
                capacityColumn
        );

        styleTable(courseTable);

        courseTable.setPrefHeight(350);
        courseTable.setMinHeight(250);

        courseTable.setPlaceholder(
                Ui.label("No assigned courses yet.", "muted")
        );
    }

    private void styleTable(TableView<?> table) {

        table.setPadding(Insets.EMPTY);
    }
}
