
package sams.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import sams.model.Course;
import sams.model.Enrollment;
import sams.model.Student;
import sams.storage.DataStorage;

public class EnrollmentService {

    private List<Enrollment> enrollments;

    public EnrollmentService() {

        enrollments = DataStorage.loadData("enrollments.dat");

        if (enrollments == null) {
            enrollments = new ArrayList<>();
        }
    }

    private void saveEnrollments() {
        DataStorage.saveData(enrollments, "enrollments.dat");
    }

    private boolean isEnrolledStatus(String status) {
        return status != null
                && status.trim().equalsIgnoreCase("Enrolled");
    }

    private boolean isSameStudent(
            Enrollment enrollment,
            String studentId) {

        return enrollment != null
                && enrollment.getStudent() != null
                && enrollment.getStudent().getUserId() != null
                && studentId != null
                && enrollment.getStudent().getUserId()
                        .equalsIgnoreCase(studentId.trim());
    }

    private boolean isSameCourse(
            Enrollment enrollment,
            String courseCode) {

        return enrollment != null
                && enrollment.getCourse() != null
                && enrollment.getCourse().getCourseCode() != null
                && courseCode != null
                && enrollment.getCourse().getCourseCode()
                        .equalsIgnoreCase(courseCode.trim());
    }

    public static boolean isActivelyEnrolled(
            String studentId,
            String courseCode) {

        if (studentId == null || studentId.trim().isEmpty()
                || courseCode == null || courseCode.trim().isEmpty()) {
            return false;
        }

        List<Enrollment> savedEnrollments =
                DataStorage.loadData("enrollments.dat");

        if (savedEnrollments == null) {
            return false;
        }

        for (Enrollment enrollment : savedEnrollments) {

            if (enrollment == null
                    || enrollment.getStudent() == null
                    || enrollment.getCourse() == null) {
                continue;
            }

            String savedStudentId =
                    enrollment.getStudent().getUserId();

            String savedCourseCode =
                    enrollment.getCourse().getCourseCode();

            if (savedStudentId != null
                    && savedCourseCode != null
                    && savedStudentId.equalsIgnoreCase(studentId.trim())
                    && savedCourseCode.equalsIgnoreCase(courseCode.trim())
                    && enrollment.getStatus() != null
                    && enrollment.getStatus().trim()
                            .equalsIgnoreCase("Enrolled")) {

                return true;
            }
        }

        return false;
    }

    public void enrollStudent(
            String enrollmentId,
            Student student,
            Course course) {

        if (enrollmentId == null || enrollmentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Enrollment ID cannot be empty.");
        }

        if (student == null) {
            throw new IllegalArgumentException(
                    "Student cannot be null.");
        }

        if (course == null) {
            throw new IllegalArgumentException(
                    "Course cannot be null.");
        }

        String id = enrollmentId.trim();
        String studentId = student.getUserId();
        String courseCode = course.getCourseCode();

        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Student ID cannot be empty.");
        }

        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Course code cannot be empty.");
        }

        for (Enrollment enrollment : enrollments) {

            if (enrollment == null) {
                continue;
            }

            if (enrollment.getEnrollmentId() != null
                    && enrollment.getEnrollmentId()
                            .equalsIgnoreCase(id)) {

                throw new IllegalArgumentException(
                        "Enrollment ID already exists: " + id);
            }

            if (isSameStudent(enrollment, studentId)
                    && isSameCourse(enrollment, courseCode)
                    && isEnrolledStatus(enrollment.getStatus())) {

                throw new IllegalArgumentException(
                        "Student is already enrolled in this course.");
            }
        }

        int activeEnrollments = 0;

        for (Enrollment enrollment : enrollments) {

            if (isSameCourse(enrollment, courseCode)
                    && isEnrolledStatus(enrollment.getStatus())) {

                activeEnrollments++;
            }
        }

        if (activeEnrollments >= course.getCapacity()) {
            throw new IllegalArgumentException(
                    "Course capacity has been reached.");
        }

        Enrollment newEnrollment = new Enrollment(
                id,
                student,
                course,
                LocalDate.now(),
                "Enrolled"
        );

        enrollments.add(newEnrollment);
        saveEnrollments();
    }

    public List<Enrollment> getAllEnrollments() {
        return new ArrayList<>(enrollments);
    }

    public List<Enrollment> getStudentEnrollments(String studentId) {

        List<Enrollment> results = new ArrayList<>();

        if (studentId == null || studentId.trim().isEmpty()) {
            return results;
        }

        for (Enrollment enrollment : enrollments) {

            if (isSameStudent(enrollment, studentId)) {
                results.add(enrollment);
            }
        }

        return results;
    }

    public List<Enrollment> getCourseEnrollments(String courseCode) {

        List<Enrollment> results = new ArrayList<>();

        if (courseCode == null || courseCode.trim().isEmpty()) {
            return results;
        }

        for (Enrollment enrollment : enrollments) {

            if (isSameCourse(enrollment, courseCode)) {
                results.add(enrollment);
            }
        }

        return results;
    }

    public List<Enrollment> getActiveEnrollments() {

        List<Enrollment> results = new ArrayList<>();

        for (Enrollment enrollment : enrollments) {

            if (enrollment != null
                    && isEnrolledStatus(enrollment.getStatus())) {

                results.add(enrollment);
            }
        }

        return results;
    }

    public void dropCourse(String studentId, String courseCode) {

        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Student ID cannot be empty.");
        }

        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Course code cannot be empty.");
        }

        for (Enrollment enrollment : enrollments) {

            if (isSameStudent(enrollment, studentId)
                    && isSameCourse(enrollment, courseCode)
                    && isEnrolledStatus(enrollment.getStatus())) {

                enrollment.setStatus("Dropped");
                saveEnrollments();
                return;
            }
        }

        throw new IllegalArgumentException(
                "No active enrollment found for this student and course.");
    }
}
