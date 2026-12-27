package sams.ui;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import sams.model.Assessment;
import sams.model.Assignment;
import sams.model.Course;
import sams.model.Exam;
import sams.model.GradeRecord;
import sams.model.Instructor;
import sams.model.Project;
import sams.model.User;

import sams.service.AssignmentService;
import sams.service.AuthenticationService;
import sams.service.CourseService;
import sams.service.EnrollmentService;
import sams.service.ExamService;
import sams.service.ExamSubmissionService;
import sams.service.GradingService;
import sams.service.ProjectService;
import sams.service.ProjectSubmissionService;
import sams.service.StudentService;
import sams.service.SubmissionService;

public class AdminDashboardView extends BorderPane {

    private final AssignmentService assignmentService;
    private final ExamService examService;
    private final ProjectService projectService;
    private final CourseService courseService;

    private TextField courseCodeField;
    private TextField courseNameField;
    private TextField creditHoursField;
    private TextField capacityField;
    private TextArea descriptionArea;

    private TableView<Course> courseTable;
    private ComboBox<Course> courseBox;

    private TextField assessmentIdField;
    private TextField titleField;
    private TextField marksField;
    private TextField weightField;
    private DatePicker dueDatePicker;

    private TextField extraField1;
    private TextField extraField2;
    private CheckBox extraCheckBox;

    private TableView<Assessment> assessmentTable;

    private String currentAssessmentType;

    private final StackPane centerHost;
    private Label pageTitleLabel;
    private Button activeNavigationButton;
    private VBox appearanceSettingsCard;

    private Button coursesNavButton;
    private Button studentsNavButton;
    private Button enrollmentsNavButton;
    private Button instructorsNavButton;
    private Button assignmentsNavButton;
    private Button examsNavButton;
    private Button projectsNavButton;
    private Button gradingNavButton;
    private Button attendanceNavButton;
    private Button submissionsNavButton;

    public AdminDashboardView() {

        assignmentService = new AssignmentService();
        examService = new ExamService();
        projectService = new ProjectService();
        courseService = new CourseService();

        getStyleClass().add("app-root");

        centerHost = new StackPane();
        centerHost.getStyleClass().add("content-area");
        centerHost.setAlignment(Pos.TOP_LEFT);

        createSidebar();
        setLeft(Ui.scrollableSidebar((VBox) getLeft(), 276));

        VBox mainContent = new VBox(0);
        mainContent.setStyle("-fx-background-color: -fx-sams-bg;");

        mainContent.getChildren().addAll(createTopBar(), centerHost);
        VBox.setVgrow(centerHost, Priority.ALWAYS);

        setCenter(mainContent);

        showDashboardOverview();
    }

    // TOP BAR

    private HBox createTopBar() {

        pageTitleLabel = Ui.label("Dashboard", "top-bar-title");

        HBox userChip = Ui.userChip("Administrator", "Administrator");

        HBox topBar = new HBox(pageTitleLabel, Ui.hSpacer(), userChip);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);
        return topBar;
    }

    // SIDEBAR

    private void createSidebar() {

        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");

        VBox logoBox = Ui.sidebarBrand("ADMINISTRATOR");

        Label overviewLabel = Ui.label("OVERVIEW", "nav-section-label");

        Button dashboardButton = Ui.navButton("Dashboard", "dashboard");

        Label academicsLabel = Ui.label("ACADEMICS", "nav-section-label");

        Button coursesButton = Ui.navButton("Course Management", "book");
        Button studentsButton = Ui.navButton("Student Management", "people");
        Button enrollmentsButton = Ui.navButton("Enrollment Management", "enrollment");
        Button instructorsButton = Ui.navButton("Instructor Management", "person");

        Label assessmentLabel = Ui.label("ASSESSMENT", "nav-section-label");

        Button assignmentsButton = Ui.navButton("Assignment Management", "assignment");
        Button examsButton = Ui.navButton("Exam Management", "exam");
        Button projectsButton = Ui.navButton("Project Management", "folder");
        Button gradingButton = Ui.navButton("Grading Management", "star");
        Button attendanceButton = Ui.navButton("Attendance Management", "attendance");
        Button submissionsButton = Ui.navButton("Submission Management", "submissions");

        coursesNavButton = coursesButton;
        studentsNavButton = studentsButton;
        enrollmentsNavButton = enrollmentsButton;
        instructorsNavButton = instructorsButton;
        assignmentsNavButton = assignmentsButton;
        examsNavButton = examsButton;
        projectsNavButton = projectsButton;
        gradingNavButton = gradingButton;
        attendanceNavButton = attendanceButton;
        submissionsNavButton = submissionsButton;

        Label accountLabel = Ui.label("ACCOUNT", "nav-section-label");

        Button settingsButton = Ui.navButton("Settings", "settings");
        Button logoutButton = Ui.navButton("Logout", "logout");

        activeNavigationButton = dashboardButton;
        Ui.setActive(dashboardButton, true);

        dashboardButton.setOnAction(event -> {
            setActiveNavigation(dashboardButton, "Dashboard");
            showDashboardOverview();
        });

        coursesButton.setOnAction(event -> {
            setActiveNavigation(coursesButton, "Course Management");
            showCourseManagement();
        });

        studentsButton.setOnAction(event -> {
            setActiveNavigation(studentsButton, "Student Management");
            setScrollablePage(new AdminStudentView(this::showCourseManagement));
        });

        enrollmentsButton.setOnAction(event -> {
            setActiveNavigation(enrollmentsButton, "Enrollment Management");
            setPageContent(new AdminEnrollmentView(this::showCourseManagement));
        });

        assignmentsButton.setOnAction(event -> {
            setActiveNavigation(assignmentsButton, "Assignment Management");
            showAssessmentManagement("Assignment");
        });

        examsButton.setOnAction(event -> {
            setActiveNavigation(examsButton, "Exam Management");
            showAssessmentManagement("Exam");
        });

        projectsButton.setOnAction(event -> {
            setActiveNavigation(projectsButton, "Project Management");
            showAssessmentManagement("Project");
        });

        gradingButton.setOnAction(event -> {
            setActiveNavigation(gradingButton, "Grading Management");
            showGradingManagement();
        });

        attendanceButton.setOnAction(event -> {
            setActiveNavigation(attendanceButton, "Attendance Management");
            setPageContent(new AdminAttendanceView(this::showCourseManagement));
        });

        submissionsButton.setOnAction(event -> {
            setActiveNavigation(submissionsButton, "Submission Management");
            setPageContent(new AdminSubmissionView());
        });

        instructorsButton.setOnAction(event -> {
            setActiveNavigation(instructorsButton, "Instructor Management");
            setPageContent(new AdminInstructorView(this::showCourseManagement));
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

        Region spacer = Ui.vSpacer();

        VBox nav = new VBox(
                2,
                overviewLabel,
                dashboardButton,
                academicsLabel,
                coursesButton,
                studentsButton,
                enrollmentsButton,
                instructorsButton,
                assessmentLabel,
                assignmentsButton,
                examsButton,
                projectsButton,
                gradingButton,
                attendanceButton,
                submissionsButton
        );

        sidebar.getChildren().addAll(
                logoBox,
                nav,
                spacer,
                accountLabel,
                settingsButton,
                logoutButton
        );

        setLeft(sidebar);
    }

    private void setActiveNavigation(Button button, String pageTitle) {

        Ui.setActive(activeNavigationButton, false);
        activeNavigationButton = button;
        Ui.setActive(activeNavigationButton, true);

        if (pageTitleLabel != null) {
            pageTitleLabel.setText(pageTitle);
        }
    }

    private void setPageContent(Node content) {

        centerHost.getChildren().setAll(content);
    }

    private void setScrollablePage(Node content) {

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("content-scroll");
        setPageContent(scrollPane);
    }

    // DASHBOARD OVERVIEW

    private void showDashboardOverview() {

        StudentService studentService = new StudentService();
        EnrollmentService enrollmentService = new EnrollmentService();
        AuthenticationService authenticationService = new AuthenticationService();
        SubmissionService submissionService = new SubmissionService();
        ProjectSubmissionService projectSubmissionService = new ProjectSubmissionService();
        ExamSubmissionService examSubmissionService = new ExamSubmissionService();

        int studentCount = studentService.getAllStudents().size();
        int courseCount = courseService.getAllCourses().size();
        int activeEnrollments = enrollmentService.getActiveEnrollments().size();

        int instructorCount = 0;
        for (User user : authenticationService.getAllUsers()) {
            if (user instanceof Instructor) {
                instructorCount++;
            }
        }

        int assessmentCount = assignmentService.getAllAssignments().size()
                + examService.getAllExams().size()
                + projectService.getAllProjects().size();

        int submissionCount = submissionService.getAllSubmissions().size()
                + projectSubmissionService.getAllSubmissions().size()
                + examSubmissionService.getAllSubmissions().size();

        Label welcome = Ui.label("Welcome to SAMS Administration", "page-title");
        Label description = Ui.label(
                "Manage students, courses, assessments and academic records from one place.",
                "page-subtitle"
        );

        GridPane cards = new GridPane();
        cards.setHgap(16);
        cards.setVgap(16);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(50);
            column.setHgrow(Priority.ALWAYS);
            column.setFillWidth(true);
            cards.getColumnConstraints().add(column);
        }

        cards.add(Ui.statCard("people", "Students", String.valueOf(studentCount), "Registered student accounts"), 0, 0);
        cards.add(Ui.statCard("book", "Courses", String.valueOf(courseCount), "Academic courses offered"), 1, 0);
        cards.add(Ui.statCard("enrollment", "Active Enrollments", String.valueOf(activeEnrollments), "Current course enrollments"), 0, 1);
        cards.add(Ui.statCard("person", "Instructors", String.valueOf(instructorCount), "Registered instructor accounts"), 1, 1);
        cards.add(Ui.statCard("assignment", "Assessments", String.valueOf(assessmentCount), "Assignments, exams and projects"), 0, 2);
        cards.add(Ui.statCard("submissions", "Submissions", String.valueOf(submissionCount), "Received student submissions"), 1, 2);

        Label quickTitle = Ui.label("Quick Actions", "section-title");

        javafx.scene.layout.FlowPane actions = new javafx.scene.layout.FlowPane();
        actions.setHgap(10);
        actions.setVgap(10);

        actions.getChildren().addAll(
                actionButton("Manage Courses", "book", () -> {
                    setActiveNavigation(coursesNavButton, "Course Management");
                    showCourseManagement();
                }),
                actionButton("Manage Students", "people", () -> {
                    setActiveNavigation(studentsNavButton, "Student Management");
                    setScrollablePage(new AdminStudentView(this::showCourseManagement));
                }),
                actionButton("Enroll a Student", "enrollment", () -> {
                    setActiveNavigation(enrollmentsNavButton, "Enrollment Management");
                    setPageContent(new AdminEnrollmentView(this::showCourseManagement));
                }),
                actionButton("Record Attendance", "attendance", () -> {
                    setActiveNavigation(attendanceNavButton, "Attendance Management");
                    setPageContent(new AdminAttendanceView(this::showCourseManagement));
                }),
                actionButton("Create Assignment", "assignment", () -> {
                    setActiveNavigation(assignmentsNavButton, "Assignment Management");
                    showAssessmentManagement("Assignment");
                }),
                actionButton("Review Grades", "star", () -> {
                    setActiveNavigation(gradingNavButton, "Grading Management");
                    showGradingManagement();
                })
        );

        VBox quickCard = new VBox(12, quickTitle, actions);
        quickCard.getStyleClass().add("form-card");

        VBox page = new VBox(
                8,
                welcome,
                description,
                cards,
                quickCard
        );
        page.setFillWidth(true);
        VBox.setVgrow(quickCard, Priority.NEVER);

        setPageContent(page);
    }

    private Button actionButton(String text, String icon, Runnable action) {

        Button button = new Button(text);
        button.getStyleClass().add("secondary-button");
        button.setGraphic(Ui.iconBox(icon, 16));
        button.setGraphicTextGap(8);
        button.setOnAction(event -> action.run());
        return button;
    }

    // SETTINGS

    private void showSettings() {

        if (appearanceSettingsCard == null) {
            appearanceSettingsCard = Ui.appearanceCard();
        }

        VBox aboutCard = new VBox(12);
        aboutCard.getStyleClass().add("form-card");
        aboutCard.getChildren().add(Ui.sectionHeading("shield", "About SAMS"));

        Label aboutText = Ui.label(
                "SAMS \u2013 Student Academic Management System\n"
                        + "Version 1.0  |  Administrator Edition\n\n"
                        + "All student, course, assessment and grade data is stored locally "
                        + "in the application data folder. Your existing data is preserved.",
                "muted"
        );
        aboutText.setWrapText(true);
        aboutCard.getChildren().add(aboutText);

        VBox page = new VBox(16);
        page.getChildren().addAll(
                Ui.pageHeader("Settings", "Manage application appearance and view system information."),
                appearanceSettingsCard,
                aboutCard
        );

        setPageContent(page);
    }

    private void setScrollableContent(VBox content) {

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("content-scroll");

        setPageContent(scrollPane);
    }

    // COURSE MANAGEMENT

    private void showCourseManagement() {

        VBox content = new VBox(18);

        GridPane form = createForm();

        courseCodeField = createTextField("Example: CS101");
        courseNameField = createTextField("Course name");
        creditHoursField = createTextField("Example: 3");
        capacityField = createTextField("Example: 40");

        descriptionArea = new TextArea();
        descriptionArea.setPromptText("Course description");
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setWrapText(true);

        addFormRow(form, 0, "Course Code", courseCodeField);
        addFormRow(form, 1, "Course Name", courseNameField);
        addFormRow(form, 2, "Credit Hours", creditHoursField);
        addFormRow(form, 3, "Capacity", capacityField);
        addFormRow(form, 4, "Description", descriptionArea);

        Button saveButton = createPrimaryButton("Save Course");
        saveButton.setGraphic(Ui.iconBox("add", 16));
        saveButton.setGraphicTextGap(8);
        saveButton.setOnAction(event -> saveCourse());

        HBox formActions = new HBox(saveButton);
        formActions.setAlignment(Pos.CENTER_LEFT);
        form.add(formActions, 1, 5);

        createCourseTable();

        Button deleteButton =
                createDeleteButton("Delete Selected Course");

        deleteButton.setOnAction(event -> deleteCourse());

        HBox tableActions = new HBox(deleteButton);
        tableActions.setAlignment(Pos.CENTER_RIGHT);

        content.getChildren().addAll(
                Ui.pageHeader(
                        "Course Management",
                        "Create, view, and manage academic courses."
                ),
                Ui.sectionHeading("add", "Add New Course"),
                form,
                Ui.sectionHeading("book", "Registered Courses"),
                courseTable,
                tableActions
        );

        setScrollableContent(content);
    }

    private void createCourseTable() {

        courseTable = new TableView<>();

        courseTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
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
        refreshCourseTable();
    }

    private void saveCourse() {

        try {

            String code = courseCodeField.getText().trim();
            String name = courseNameField.getText().trim();
            String description = descriptionArea.getText().trim();

            if (code.isEmpty()
                    || name.isEmpty()
                    || creditHoursField.getText().trim().isEmpty()
                    || capacityField.getText().trim().isEmpty()) {

                showMessage(
                        Alert.AlertType.WARNING,
                        "Please complete all required course fields."
                );
                return;
            }

            int creditHours =
                    Integer.parseInt(creditHoursField.getText().trim());

            int capacity =
                    Integer.parseInt(capacityField.getText().trim());

            Course course = new Course(
                    code,
                    name,
                    creditHours,
                    description,
                    capacity
            );

            courseService.addCourse(course);

            refreshCourseTable();
            clearCourseForm();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Course added successfully."
            );

        } catch (NumberFormatException e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Credit hours and capacity must be whole numbers."
            );

        } catch (IllegalArgumentException e) {

            showMessage(Alert.AlertType.ERROR, e.getMessage());

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Could not save course: " + e.getMessage()
            );
        }
    }

    private void deleteCourse() {

        Course selected =
                courseTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Please select a course first."
            );
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        Ui.styleDialog(confirmation);
        confirmation.setTitle("Delete Course");
        confirmation.setHeaderText(null);
        confirmation.setContentText(
                "Are you sure you want to delete "
                        + selected.getCourseCode() + "?"
        );

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {
            return;
        }

        try {

            courseService.deleteCourse(selected.getCourseCode());
            refreshCourseTable();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Course deleted successfully."
            );

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Could not delete course: " + e.getMessage()
            );
        }
    }

    private void refreshCourseTable() {

        if (courseTable != null) {
            courseTable.setItems(
                    FXCollections.observableArrayList(
                            courseService.getAllCourses()
                    )
            );
        }
    }

    private void clearCourseForm() {

        courseCodeField.clear();
        courseNameField.clear();
        creditHoursField.clear();
        capacityField.clear();
        descriptionArea.clear();
    }

    // ASSESSMENT MANAGEMENT

    private void showAssessmentManagement(String type) {

        currentAssessmentType = type;

        VBox content = new VBox(18);

        GridPane form = createForm();

        courseBox = new ComboBox<>();
        courseBox.setPromptText("Select a course");
        courseBox.setMaxWidth(Double.MAX_VALUE);

        courseBox.setCellFactory(listView ->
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

        courseBox.setButtonCell(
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

        refreshCourseBox();

        assessmentIdField = createTextField("Example: ASSESS001");
        titleField = createTextField("Assessment title");
        marksField = createTextField("Example: 100");
        weightField = createTextField("Example: 20");

        dueDatePicker = new DatePicker();
        dueDatePicker.setPromptText("Select due date");
        dueDatePicker.setMaxWidth(Double.MAX_VALUE);

        addFormRow(form, 0, "Course", courseBox);
        addFormRow(form, 1, "Assessment ID", assessmentIdField);
        addFormRow(form, 2, "Title", titleField);
        addFormRow(form, 3, "Total Marks", marksField);
        addFormRow(form, 4, "Weight (%)", weightField);
        addFormRow(form, 5, "Due Date", dueDatePicker);

        extraField1 = createTextField("");
        extraField2 = createTextField("");

        extraCheckBox = new CheckBox();

        if ("Assignment".equals(type)) {

            extraField1.setPromptText("PDF, DOCX, etc.");
            extraCheckBox.setText("Allow late submission");

            addFormRow(form, 6, "Submission Format", extraField1);
            form.add(extraCheckBox, 1, 7);

        } else if ("Exam".equals(type)) {

            extraField1.setPromptText("Midterm, Final, etc.");
            extraField2.setPromptText("Example: 120");

            addFormRow(form, 6, "Exam Type", extraField1);
            addFormRow(form, 7, "Duration (minutes)", extraField2);

            extraCheckBox.setVisible(false);
            extraCheckBox.setManaged(false);

        } else if ("Project".equals(type)) {

            extraField1.setPromptText("Research, Software, etc.");
            extraField2.setPromptText("Example: 4");
            extraCheckBox.setText("Presentation required");

            addFormRow(form, 6, "Project Type", extraField1);
            addFormRow(form, 7, "Group Size", extraField2);
            form.add(extraCheckBox, 1, 8);
        }

        Button saveButton = createPrimaryButton("Save " + type);
        saveButton.setGraphic(Ui.iconBox("add", 16));
        saveButton.setGraphicTextGap(8);
        saveButton.setOnAction(event -> saveAssessment());

        int saveRow = "Assignment".equals(type) ? 8 : 9;
        HBox formActions = new HBox(saveButton);
        formActions.setAlignment(Pos.CENTER_LEFT);
        form.add(formActions, 1, saveRow);

        createAssessmentTable();

        Button editButton =
                createSecondaryButton("Edit Selected Weight", "edit");

        editButton.setOnAction(event -> editAssessmentWeight());

        Button deleteButton =
                createDeleteButton("Delete Selected " + type);

        deleteButton.setOnAction(event -> deleteAssessment());

        HBox tableActions = new HBox(12, editButton, deleteButton);
        tableActions.setAlignment(Pos.CENTER_RIGHT);

        content.getChildren().addAll(
                Ui.pageHeader(
                        type + " Management",
                        "Create, view, and manage " + type.toLowerCase()
                                + " assessments for registered courses."
                ),
                Ui.sectionHeading("add", "Create New " + type),
                form,
                Ui.sectionHeading("submissions", "Existing " + type + "s"),
                assessmentTable,
                tableActions
        );

        setScrollableContent(content);
    }

    private void createAssessmentTable() {

        assessmentTable = new TableView<>();

        assessmentTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        TableColumn<Assessment, String> idColumn =
                new TableColumn<>("Assessment ID");

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getAssessmentId()
                )
        );

        TableColumn<Assessment, String> titleColumn =
                new TableColumn<>("Title");

        titleColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getTitle()
                )
        );

        TableColumn<Assessment, String> courseColumn =
                new TableColumn<>("Course");

        courseColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getCourse().getCourseCode()
                )
        );

        TableColumn<Assessment, String> dateColumn =
                new TableColumn<>("Due Date");

        dateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getDueDate().toString()
                )
        );

        TableColumn<Assessment, String> marksColumn =
                new TableColumn<>("Total Marks");

        marksColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue().getTotalMarks())
                )
        );

        TableColumn<Assessment, String> weightColumn =
                new TableColumn<>("Weight");

        weightColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getWeight() + "%"
                )
        );

        assessmentTable.getColumns().addAll(
                idColumn,
                titleColumn,
                courseColumn,
                dateColumn,
                marksColumn,
                weightColumn
        );

        styleTable(assessmentTable);
        refreshAssessmentTable();
    }

    private void editAssessmentWeight() {

        Assessment selected =
                assessmentTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Please select an assessment first."
            );
            return;
        }

        TextField newWeightField =
                new TextField(String.valueOf(selected.getWeight()));

        newWeightField.setPromptText("Enter new weight");

        VBox box = new VBox(
                10,
                Ui.label("Current weight: " + selected.getWeight() + "%", "muted"),
                Ui.label("New weight (%)", "form-label"),
                newWeightField
        );

        box.setPadding(new Insets(10));

        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        Ui.styleDialog(dialog);
        dialog.setTitle("Edit Assessment Weight");
        dialog.setHeaderText("Change weight for " + selected.getTitle());
        dialog.getDialogPane().setContent(box);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {
            return;
        }

        try {

            double newWeight =
                    Double.parseDouble(newWeightField.getText().trim());

            if (!Double.isFinite(newWeight)
                    || newWeight <= 0
                    || newWeight > 100) {

                throw new IllegalArgumentException(
                        "Weight must be greater than 0 and at most 100."
                );
            }

            double currentTotal = getCourseAssessmentWeight(
                    selected.getCourse().getCourseCode()
            );

            double proposedTotal =
                    currentTotal - selected.getWeight() + newWeight;

            if (proposedTotal > 100.000001) {
                throw new IllegalArgumentException(
                        "This change would make the course assessment weight "
                                + proposedTotal + "%. The maximum is 100%."
                );
            }

            if (selected instanceof Assignment) {

                assignmentService.updateWeight(
                        selected.getAssessmentId(),
                        newWeight
                );

            } else if (selected instanceof Exam) {

                examService.updateWeight(
                        selected.getAssessmentId(),
                        newWeight
                );

            } else if (selected instanceof Project) {

                projectService.updateWeight(
                        selected.getAssessmentId(),
                        newWeight
                );
            }

            refreshAssessmentTable();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Assessment weight updated successfully."
            );

        } catch (NumberFormatException e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Please enter a valid number."
            );

        } catch (IllegalArgumentException e) {

            showMessage(Alert.AlertType.ERROR, e.getMessage());

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Could not update weight: " + e.getMessage()
            );
        }
    }

    private void saveAssessment() {

        try {

            Course selectedCourse = courseBox.getValue();

            if (selectedCourse == null) {
                showMessage(
                        Alert.AlertType.WARNING,
                        "Please select a course."
                );
                return;
            }

            String id = assessmentIdField.getText().trim();
            String title = titleField.getText().trim();

            if (id.isEmpty()
                    || title.isEmpty()
                    || marksField.getText().trim().isEmpty()
                    || weightField.getText().trim().isEmpty()) {

                showMessage(
                        Alert.AlertType.WARNING,
                        "Please complete all required fields."
                );
                return;
            }

            double marks =
                    Double.parseDouble(marksField.getText().trim());

            double weight =
                    Double.parseDouble(weightField.getText().trim());

            LocalDate dueDate = dueDatePicker.getValue();

            if (dueDate == null) {
                showMessage(
                        Alert.AlertType.WARNING,
                        "Please select a due date."
                );
                return;
            }

            if (!Double.isFinite(marks)
                    || !Double.isFinite(weight)
                    || marks <= 0
                    || weight <= 0
                    || weight > 100) {

                throw new IllegalArgumentException(
                        "Marks must be positive and weight must be between 0 and 100."
                );
            }

            if (assessmentIdExists(id)) {
                throw new IllegalArgumentException(
                        "Assessment ID already exists."
                );
            }

            double existingWeight = getCourseAssessmentWeight(
                    selectedCourse.getCourseCode()
            );

            if (existingWeight + weight > 100.000001) {
                throw new IllegalArgumentException(
                        "The combined assessment weight for "
                                + selectedCourse.getCourseCode()
                                + " would exceed 100%. Current weight: "
                                + existingWeight + "%"
                );
            }

            if ("Assignment".equals(currentAssessmentType)) {

                String format = extraField1.getText().trim();

                if (format.isEmpty()) {
                    throw new IllegalArgumentException(
                            "Submission format cannot be empty."
                    );
                }

                Assignment assignment = new Assignment(
                        id,
                        title,
                        selectedCourse,
                        marks,
                        weight,
                        dueDate,
                        format,
                        extraCheckBox.isSelected()
                );

                assignmentService.addAssignment(assignment);

            } else if ("Exam".equals(currentAssessmentType)) {

                String examType = extraField1.getText().trim();

                if (examType.isEmpty()
                        || extraField2.getText().trim().isEmpty()) {

                    throw new IllegalArgumentException(
                            "Please enter exam type and duration."
                    );
                }

                int duration =
                        Integer.parseInt(extraField2.getText().trim());

                Exam exam = new Exam(
                        id,
                        title,
                        selectedCourse,
                        marks,
                        weight,
                        dueDate,
                        examType,
                        duration,
                        "To be announced"
                );

                examService.addExam(exam);

            } else if ("Project".equals(currentAssessmentType)) {

                String projectType = extraField1.getText().trim();

                if (projectType.isEmpty()
                        || extraField2.getText().trim().isEmpty()) {

                    throw new IllegalArgumentException(
                            "Please enter project type and group size."
                    );
                }

                int groupSize =
                        Integer.parseInt(extraField2.getText().trim());

                Project project = new Project(
                        id,
                        title,
                        selectedCourse,
                        marks,
                        weight,
                        dueDate,
                        projectType,
                        groupSize,
                        extraCheckBox.isSelected()
                );

                projectService.addProject(project);
            }

            refreshAssessmentTable();
            clearAssessmentForm();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    currentAssessmentType + " saved successfully."
            );

        } catch (NumberFormatException e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Please enter valid numbers for marks, weight, duration, or group size."
            );

        } catch (IllegalArgumentException e) {

            showMessage(Alert.AlertType.ERROR, e.getMessage());

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Could not save assessment: " + e.getMessage()
            );
        }
    }

    private boolean assessmentIdExists(String assessmentId) {

        for (Assignment assignment : assignmentService.getAllAssignments()) {
            if (assignment.getAssessmentId()
                    .equalsIgnoreCase(assessmentId)) {
                return true;
            }
        }

        for (Exam exam : examService.getAllExams()) {
            if (exam.getAssessmentId().equalsIgnoreCase(assessmentId)) {
                return true;
            }
        }

        for (Project project : projectService.getAllProjects()) {
            if (project.getAssessmentId().equalsIgnoreCase(assessmentId)) {
                return true;
            }
        }

        return false;
    }

    private double getCourseAssessmentWeight(String courseCode) {

        double total = 0;

        for (Assignment assignment : assignmentService.getAllAssignments()) {
            if (assignment.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode)) {
                total += assignment.getWeight();
            }
        }

        for (Exam exam : examService.getAllExams()) {
            if (exam.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode)) {
                total += exam.getWeight();
            }
        }

        for (Project project : projectService.getAllProjects()) {
            if (project.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode)) {
                total += project.getWeight();
            }
        }

        return total;
    }

    private List<Assessment> getAssessmentsForCurrentType() {

        List<Assessment> results = new ArrayList<>();

        if ("Assignment".equals(currentAssessmentType)) {

            results.addAll(assignmentService.getAllAssignments());

        } else if ("Exam".equals(currentAssessmentType)) {

            results.addAll(examService.getAllExams());

        } else if ("Project".equals(currentAssessmentType)) {

            results.addAll(projectService.getAllProjects());
        }

        return results;
    }

    private void refreshAssessmentTable() {

        if (assessmentTable != null) {
            assessmentTable.setItems(
                    FXCollections.observableArrayList(
                            getAssessmentsForCurrentType()
                    )
            );
        }
    }

    private void deleteAssessment() {

        Assessment selected =
                assessmentTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Please select an assessment first."
            );
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        Ui.styleDialog(confirmation);
        confirmation.setTitle("Delete Assessment");
        confirmation.setHeaderText(null);
        confirmation.setContentText(
                "Are you sure you want to delete "
                        + selected.getTitle() + "?"
        );

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {
            return;
        }

        try {

            if (selected instanceof Assignment) {

                assignmentService.deleteAssignment(
                        selected.getAssessmentId()
                );

            } else if (selected instanceof Exam) {

                examService.deleteExam(
                        selected.getAssessmentId()
                );

            } else if (selected instanceof Project) {

                projectService.deleteProject(
                        selected.getAssessmentId()
                );
            }

            refreshAssessmentTable();

            showMessage(
                    Alert.AlertType.INFORMATION,
                    "Assessment deleted successfully."
            );

        } catch (Exception e) {

            showMessage(
                    Alert.AlertType.ERROR,
                    "Could not delete assessment: " + e.getMessage()
            );
        }
    }

    private void clearAssessmentForm() {

        courseBox.setValue(null);
        assessmentIdField.clear();
        titleField.clear();
        marksField.clear();
        weightField.clear();
        dueDatePicker.setValue(null);
        extraField1.clear();
        extraField2.clear();
        extraCheckBox.setSelected(false);
    }

    private void refreshCourseBox() {

        if (courseBox != null) {
            courseBox.setItems(
                    FXCollections.observableArrayList(
                            courseService.getAllCourses()
                    )
            );
        }
    }

    // GRADING MANAGEMENT

    private void showGradingManagement() {

        GradingService gradingService = new GradingService();

        TableView<GradeRecord> gradeTable = new TableView<>();
        gradeTable.setColumnResizePolicy(
                TableView.UNCONSTRAINED_RESIZE_POLICY
        );

        TableColumn<GradeRecord, String> studentColumn = new TableColumn<>("Student");
        studentColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStudent().getFullName()));

        TableColumn<GradeRecord, String> studentIdColumn = new TableColumn<>("Student ID");
        studentIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStudent().getUserId()));

        TableColumn<GradeRecord, String> courseColumn = new TableColumn<>("Course");
        courseColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getAssessment().getCourse().getCourseCode()));

        TableColumn<GradeRecord, String> assessmentColumn = new TableColumn<>("Assessment");
        assessmentColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getAssessment().getTitle()));

        TableColumn<GradeRecord, String> marksColumn = new TableColumn<>("Marks");
        marksColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        trimNumber(data.getValue().getMarksObtained())
                                + " / "
                                + trimNumber(data.getValue().getAssessment().getTotalMarks())));

        TableColumn<GradeRecord, String> percentageColumn = new TableColumn<>("Percentage");
        percentageColumn.setCellValueFactory(data ->
                new SimpleStringProperty(String.format(
                        "%.2f%%", data.getValue().getPercentage())));

        TableColumn<GradeRecord, String> dateColumn = new TableColumn<>("Graded Date");
        dateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(String.valueOf(data.getValue().getGradedDate())));

        studentColumn.setPrefWidth(130);
        studentIdColumn.setPrefWidth(85);
        courseColumn.setPrefWidth(85);
        assessmentColumn.setPrefWidth(180);
        marksColumn.setPrefWidth(95);
        percentageColumn.setPrefWidth(95);
        dateColumn.setPrefWidth(115);

        gradeTable.getColumns().addAll(
                studentColumn,
                studentIdColumn,
                courseColumn,
                assessmentColumn,
                marksColumn,
                percentageColumn,
                dateColumn
        );

        gradeTable.setItems(FXCollections.observableArrayList(
                gradingService.getAllGradeRecords()));
        gradeTable.setPlaceholder(Ui.label("No grades recorded yet.", "muted"));
        gradeTable.setPrefHeight(460);
        gradeTable.setMinHeight(280);

        Label note = Ui.label(
                "Showing all grades recorded across courses. Instructors enter and update grades from the instructor dashboard.",
                "muted"
        );
        note.setWrapText(true);

        VBox content = new VBox(16);
        content.getChildren().addAll(
                Ui.pageHeader(
                        "Grading Management",
                        "Review all recorded grades across courses and assessments."
                ),
                gradeTable,
                note
        );

        setPageContent(content);
    }

    private static String trimNumber(double value) {

        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }

        return String.format("%.2f", value);
    }

    // COMMON UI METHODS

    private GridPane createForm() {

        GridPane form = new GridPane();

        form.setHgap(16);
        form.setVgap(12);
        form.setPadding(new Insets(22));
        form.getStyleClass().add("form-card");

        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setMinWidth(150);
        labelColumn.setPrefWidth(160);
        labelColumn.setHalignment(javafx.geometry.HPos.LEFT);

        ColumnConstraints inputColumn = new ColumnConstraints();
        inputColumn.setHgrow(Priority.ALWAYS);
        inputColumn.setFillWidth(true);

        form.getColumnConstraints().addAll(labelColumn, inputColumn);

        return form;
    }

    private void styleTable(TableView<?> table) {

        table.setPlaceholder(Ui.label("No records to display yet.", "muted"));
        table.setPrefHeight(300);
        table.setMinHeight(220);
    }

    private TextField createTextField(String prompt) {

        TextField field = new TextField();

        field.setPromptText(prompt);
        field.setPrefHeight(38);

        return field;
    }

    private void addFormRow(
            GridPane form,
            int row,
            String labelText,
            Node input
    ) {

        Label label = Ui.label(labelText, "form-label");

        form.add(label, 0, row);
        form.add(input, 1, row);

        GridPane.setHgrow(input, Priority.ALWAYS);
    }

    private Button createSecondaryButton(String text, String iconName) {

        Button button = new Button(text);
        button.getStyleClass().add("secondary-button");
        button.setGraphic(Ui.iconBox(iconName, 16));
        button.setGraphicTextGap(8);
        return button;
    }

    private Button createPrimaryButton(String text) {

        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        return button;
    }

    private Button createDeleteButton(String text) {

        Button button = new Button(text);
        button.getStyleClass().add("danger-button");
        button.setGraphic(Ui.iconBox("delete", 16));
        button.setGraphicTextGap(8);
        return button;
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
