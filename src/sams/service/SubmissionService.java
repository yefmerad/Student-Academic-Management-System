
package sams.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import sams.model.Assignment;
import sams.model.Submission;
import sams.storage.DataStorage;

public class SubmissionService {

    private List<Submission> submissions;

    public SubmissionService() {

        submissions = DataStorage.loadData("submissions.dat");

        if (submissions == null) {
            submissions = new ArrayList<>();
        }
    }

    private void saveSubmissions() {
        DataStorage.saveData(submissions, "submissions.dat");
    }

    public void addSubmission(Submission submission) {

        if (submission == null) {
            throw new IllegalArgumentException(
                    "Submission cannot be null.");
        }

        if (submission.getSubmissionId() == null
                || submission.getSubmissionId().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Submission ID cannot be empty.");
        }

        if (submission.getStudent() == null
                || submission.getStudent().getUserId() == null
                || submission.getStudent().getUserId().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "A valid student is required.");
        }

        Assignment assignment = submission.getAssignment();

        if (assignment == null) {
            throw new IllegalArgumentException(
                    "A valid assignment is required.");
        }

        if (assignment.getCourse() == null
                || assignment.getCourse().getCourseCode() == null
                || assignment.getCourse().getCourseCode().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "The assignment must belong to a valid course.");
        }

        String studentId = submission.getStudent().getUserId().trim();
        String assignmentId = assignment.getAssessmentId();

        if (assignmentId == null || assignmentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Assignment ID cannot be empty.");
        }

        String submissionId = submission.getSubmissionId().trim();

        // Prevent duplicate submission IDs.
        for (Submission existing : submissions) {

            if (existing != null
                    && existing.getSubmissionId() != null
                    && existing.getSubmissionId()
                            .equalsIgnoreCase(submissionId)) {

                throw new IllegalArgumentException(
                        "Submission ID already exists.");
            }
        }

        // Verify that the student is enrolled in the course.
        EnrollmentService enrollmentService = new EnrollmentService();

        if (!enrollmentService.isActivelyEnrolled(
                studentId,
                assignment.getCourse().getCourseCode())) {

            throw new IllegalArgumentException(
                    "Student must be actively enrolled in this course.");
        }

        // Prevent duplicate submissions for the same assignment.
        if (hasSubmitted(studentId, assignmentId)) {
            throw new IllegalArgumentException(
                    "Student has already submitted this assignment.");
        }

        LocalDate submissionDate = submission.getSubmissionDate();

        if (submissionDate == null) {
            submissionDate = LocalDate.now();
            submission.setSubmissionDate(submissionDate);
        }

        // Apply the assignment's late-submission policy.
        LocalDate dueDate = assignment.getDueDate();

        if (dueDate != null && submissionDate.isAfter(dueDate)) {

            if (!assignment.isLateSubmissionAllowed()) {
                throw new IllegalArgumentException(
                        "The assignment deadline has passed. "
                        + "Late submissions are not allowed.");
            }

            submission.setStatus("Late");

        } else {

            submission.setStatus("Submitted");
        }

        submissions.add(submission);
        saveSubmissions();
    }

    public List<Submission> getStudentSubmissions(String studentId) {

        List<Submission> results = new ArrayList<>();

        if (studentId == null || studentId.trim().isEmpty()) {
            return results;
        }

        for (Submission submission : submissions) {

            if (submission == null || submission.getStudent() == null
                    || submission.getStudent().getUserId() == null) {
                continue;
            }

            if (submission.getStudent().getUserId()
                    .equalsIgnoreCase(studentId.trim())) {

                results.add(submission);
            }
        }

        return results;
    }

    public List<Submission> getAllSubmissions() {
        return new ArrayList<>(submissions);
    }

    public boolean hasSubmitted(String studentId, String assignmentId) {

        if (studentId == null || studentId.trim().isEmpty()
                || assignmentId == null || assignmentId.trim().isEmpty()) {
            return false;
        }

        for (Submission submission : submissions) {

            if (submission == null
                    || submission.getStudent() == null
                    || submission.getAssignment() == null
                    || submission.getStudent().getUserId() == null
                    || submission.getAssignment().getAssessmentId() == null) {
                continue;
            }

            boolean sameStudent = submission.getStudent().getUserId()
                    .equalsIgnoreCase(studentId.trim());

            boolean sameAssignment =
                    submission.getAssignment().getAssessmentId()
                            .equalsIgnoreCase(assignmentId.trim());

            if (sameStudent && sameAssignment) {
                return true;
            }
        }

        return false;
    }
}
