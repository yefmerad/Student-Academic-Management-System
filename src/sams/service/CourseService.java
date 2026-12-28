
package sams.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import sams.model.Assessment;
import sams.model.AttendanceRecord;
import sams.model.Course;
import sams.model.Enrollment;
import sams.model.GradeRecord;
import sams.model.Submission;
import sams.storage.DataStorage;

public class CourseService {

    private List<Course> courses;

    public CourseService() {

        courses = DataStorage.loadData("courses.dat");

        if (courses == null) {
            courses = new ArrayList<>();
        }
    }

    private void saveCourses() {
        DataStorage.saveData(courses, "courses.dat");
    }

    public void addCourse(Course course) {

        if (course == null) {
            throw new IllegalArgumentException(
                    "Course cannot be null.");
        }

        String courseCode = course.getCourseCode();

        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Course code cannot be empty.");
        }

        if (course.getCourseName() == null
                || course.getCourseName().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Course name cannot be empty.");
        }

        if (course.getCreditHours() <= 0) {
            throw new IllegalArgumentException(
                    "Credit hours must be greater than zero.");
        }

        if (course.getCapacity() <= 0) {
            throw new IllegalArgumentException(
                    "Course capacity must be greater than zero.");
        }

        if (getCourseByCode(courseCode) != null) {
            throw new IllegalArgumentException(
                    "Course code already exists.");
        }

        courses.add(course);
        saveCourses();
    }

    public List<Course> getAllCourses() {
        return new ArrayList<>(courses);
    }

    public Course getCourseByCode(String courseCode) {

        if (courseCode == null || courseCode.trim().isEmpty()) {
            return null;
        }

        for (Course course : courses) {

            if (course == null || course.getCourseCode() == null) {
                continue;
            }

            if (course.getCourseCode()
                    .equalsIgnoreCase(courseCode.trim())) {

                return course;
            }
        }

        return null;
    }

    public List<Course> searchCourseByName(String name) {

        List<Course> results = new ArrayList<>();

        if (name == null || name.trim().isEmpty()) {
            return results;
        }

        String searchText = name.trim().toLowerCase();

        for (Course course : courses) {

            if (course == null || course.getCourseName() == null) {
                continue;
            }

            if (course.getCourseName()
                    .toLowerCase()
                    .contains(searchText)) {

                results.add(course);
            }
        }

        return results;
    }

    public void updateCourse(Course updatedCourse) {

        if (updatedCourse == null) {
            throw new IllegalArgumentException(
                    "Updated course cannot be null.");
        }

        String courseCode = updatedCourse.getCourseCode();

        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Course code cannot be empty.");
        }

        if (updatedCourse.getCourseName() == null
                || updatedCourse.getCourseName().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Course name cannot be empty.");
        }

        if (updatedCourse.getCreditHours() <= 0) {
            throw new IllegalArgumentException(
                    "Credit hours must be greater than zero.");
        }

        if (updatedCourse.getCapacity() <= 0) {
            throw new IllegalArgumentException(
                    "Course capacity must be greater than zero.");
        }

        Course existingCourse = getCourseByCode(courseCode);

        if (existingCourse == null) {
            throw new IllegalArgumentException(
                    "Course not found: " + courseCode);
        }

        int activeEnrollments = countActiveEnrollments(courseCode);

        if (updatedCourse.getCapacity() < activeEnrollments) {
            throw new IllegalArgumentException(
                    "Course capacity cannot be less than the number "
                    + "of currently enrolled students.");
        }

        int index = courses.indexOf(existingCourse);

        courses.set(index, updatedCourse);
        saveCourses();
    }

    private int countActiveEnrollments(String courseCode) {

        List<Enrollment> enrollments =
                DataStorage.loadData("enrollments.dat");

        if (enrollments == null) {
            return 0;
        }

        int count = 0;

        for (Enrollment enrollment : enrollments) {

            if (enrollment == null
                    || enrollment.getCourse() == null
                    || enrollment.getCourse().getCourseCode() == null
                    || enrollment.getStatus() == null) {
                continue;
            }

            boolean sameCourse =
                    enrollment.getCourse().getCourseCode()
                            .equalsIgnoreCase(courseCode.trim());

            boolean active =
                    enrollment.getStatus().equalsIgnoreCase("Enrolled");

            if (sameCourse && active) {
                count++;
            }
        }

        return count;
    }

    public void deleteCourse(String courseCode) {

        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Course code cannot be empty.");
        }

        Course target = getCourseByCode(courseCode);

        if (target == null) {
            throw new IllegalArgumentException(
                    "Course not found: " + courseCode);
        }

        String code = target.getCourseCode();

        List<String> blockers = new ArrayList<>();

        // Check enrollments.
        List<Enrollment> enrollments =
                DataStorage.loadData("enrollments.dat");

        if (enrollments != null) {

            for (Enrollment enrollment : enrollments) {

                if (enrollment != null
                        && enrollment.getCourse() != null
                        && enrollment.getCourse().getCourseCode() != null
                        && enrollment.getCourse().getCourseCode()
                                .equalsIgnoreCase(code)) {

                    blockers.add("student enrollments");
                    break;
                }
            }
        }

        // Check assignments.
        checkAssessmentCourse(
                DataStorage.loadData("assignments.dat"),
                code,
                blockers,
                "assignments");

        // Check exams.
        checkAssessmentCourse(
                DataStorage.loadData("exams.dat"),
                code,
                blockers,
                "exams");

        // Check projects.
        checkAssessmentCourse(
                DataStorage.loadData("projects.dat"),
                code,
                blockers,
                "projects");

        // Check assignment submissions.
        List<Submission> submissions =
                DataStorage.loadData("submissions.dat");

        if (submissions != null) {

            for (Submission submission : submissions) {

                if (submission != null
                        && submission.getAssignment() != null
                        && submission.getAssignment().getCourse() != null
                        && submission.getAssignment().getCourse()
                                .getCourseCode() != null
                        && submission.getAssignment().getCourse()
                                .getCourseCode().equalsIgnoreCase(code)) {

                    blockers.add("assignment submissions");
                    break;
                }
            }
        }

        // Check exam submissions.
        List<sams.model.ExamSubmission> examSubmissions =
                DataStorage.loadData("examSubmissions.dat");

        if (examSubmissions != null) {

            for (sams.model.ExamSubmission submission : examSubmissions) {

                if (submission != null
                        && submission.getExam() != null
                        && submission.getExam().getCourse() != null
                        && submission.getExam().getCourse()
                                .getCourseCode() != null
                        && submission.getExam().getCourse()
                                .getCourseCode().equalsIgnoreCase(code)) {

                    blockers.add("exam submissions");
                    break;
                }
            }
        }

        // Check project submissions.
        List<sams.model.ProjectSubmission> projectSubmissions =
                DataStorage.loadData("projectSubmissions.dat");

        if (projectSubmissions != null) {

            for (sams.model.ProjectSubmission submission : projectSubmissions) {

                if (submission != null
                        && submission.getProject() != null
                        && submission.getProject().getCourse() != null
                        && submission.getProject().getCourse()
                                .getCourseCode() != null
                        && submission.getProject().getCourse()
                                .getCourseCode().equalsIgnoreCase(code)) {

                    blockers.add("project submissions");
                    break;
                }
            }
        }

        // Check attendance records.
        List<AttendanceRecord> attendanceRecords =
                DataStorage.loadData("attendanceRecords.dat");

        if (attendanceRecords != null) {

            for (AttendanceRecord record : attendanceRecords) {

                if (record != null
                        && record.getCourse() != null
                        && record.getCourse().getCourseCode() != null
                        && record.getCourse().getCourseCode()
                                .equalsIgnoreCase(code)) {

                    blockers.add("attendance records");
                    break;
                }
            }
        }

        // Check grade records.
        List<GradeRecord> gradeRecords =
                DataStorage.loadData("gradeRecords.dat");

        if (gradeRecords != null) {

            for (GradeRecord record : gradeRecords) {

                if (record != null
                        && record.getAssessment() != null
                        && record.getAssessment().getCourse() != null
                        && record.getAssessment().getCourse()
                                .getCourseCode() != null
                        && record.getAssessment().getCourse()
                                .getCourseCode().equalsIgnoreCase(code)) {

                    blockers.add("grade records");
                    break;
                }
            }
        }

        // Do not delete a course that still has related records.
        if (!blockers.isEmpty()) {

            throw new IllegalArgumentException(
                    "Cannot delete this course because it has associated "
                    + String.join(", ", blockers) + ".");
        }

        // Remove course-instructor mappings only after all checks pass.
        Map<String, String> courseInstructors =
                DataStorage.loadData("course_instructors.dat");

        if (courseInstructors != null) {

            courseInstructors.keySet().removeIf(
                    key -> key != null && key.equalsIgnoreCase(code));

            DataStorage.saveData(
                    courseInstructors,
                    "course_instructors.dat");
        }

        courses.remove(target);
        saveCourses();
    }

    private void checkAssessmentCourse(
            List<? extends Assessment> assessments,
            String courseCode,
            List<String> blockers,
            String blockerName) {

        if (assessments == null) {
            return;
        }

        for (Assessment assessment : assessments) {

            if (assessment != null
                    && assessment.getCourse() != null
                    && assessment.getCourse().getCourseCode() != null
                    && assessment.getCourse().getCourseCode()
                            .equalsIgnoreCase(courseCode)) {

                blockers.add(blockerName);
                return;
            }
        }
    }
}
