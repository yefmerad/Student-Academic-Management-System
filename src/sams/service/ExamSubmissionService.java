
package sams.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import sams.model.Exam;
import sams.model.ExamSubmission;
import sams.storage.DataStorage;

public class ExamSubmissionService {

    private List<ExamSubmission> submissions;

    public ExamSubmissionService() {

        submissions = DataStorage.loadData("examSubmissions.dat");

        if (submissions == null) {
            submissions = new ArrayList<>();
        }
    }

    private void saveSubmissions() {
        DataStorage.saveData(submissions, "examSubmissions.dat");
    }

    public void addSubmission(ExamSubmission submission) {

        if (submission == null) {
            throw new IllegalArgumentException(
                    "Exam submission cannot be null.");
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

        Exam exam = submission.getExam();

        if (exam == null) {
            throw new IllegalArgumentException(
                    "A valid exam is required.");
        }

        if (exam.getAssessmentId() == null
                || exam.getAssessmentId().trim().isEmpty()
                || exam.getCourse() == null
                || exam.getCourse().getCourseCode() == null
                || exam.getCourse().getCourseCode().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "The exam must have valid identification and course information.");
        }

        String studentId = submission.getStudent().getUserId().trim();
        String examId = exam.getAssessmentId().trim();
        String submissionId = submission.getSubmissionId().trim();

        // Prevent duplicate submission IDs.
        for (ExamSubmission existing : submissions) {

            if (existing != null
                    && existing.getSubmissionId() != null
                    && existing.getSubmissionId()
                            .equalsIgnoreCase(submissionId)) {

                throw new IllegalArgumentException(
                        "Submission ID already exists.");
            }
        }

        // Verify active enrollment.
        EnrollmentService enrollmentService = new EnrollmentService();

        if (!enrollmentService.isActivelyEnrolled(
                studentId,
                exam.getCourse().getCourseCode())) {

            throw new IllegalArgumentException(
                    "Student must be actively enrolled in this course.");
        }

        // Prevent duplicate exam submissions.
        if (hasSubmitted(studentId, examId)) {
            throw new IllegalArgumentException(
                    "Student has already submitted this exam.");
        }

        LocalDate submissionDate = submission.getSubmissionDate();

        if (submissionDate == null) {
            submissionDate = LocalDate.now();
            submission.setSubmissionDate(submissionDate);
        }

        // Mark submissions after the exam date as late.
        if (exam.getDueDate() != null
                && submissionDate.isAfter(exam.getDueDate())) {

            submission.setStatus("Late");

        } else {

            submission.setStatus("Submitted");
        }

        submissions.add(submission);
        saveSubmissions();
    }

    public List<ExamSubmission> getStudentSubmissions(String studentId) {

        List<ExamSubmission> results = new ArrayList<>();

        if (studentId == null || studentId.trim().isEmpty()) {
            return results;
        }

        for (ExamSubmission submission : submissions) {

            if (submission == null
                    || submission.getStudent() == null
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

    public List<ExamSubmission> getAllSubmissions() {
        return new ArrayList<>(submissions);
    }

    public boolean hasSubmitted(String studentId, String examId) {

        if (studentId == null || studentId.trim().isEmpty()
                || examId == null || examId.trim().isEmpty()) {
            return false;
        }

        for (ExamSubmission submission : submissions) {

            if (submission == null
                    || submission.getStudent() == null
                    || submission.getExam() == null
                    || submission.getStudent().getUserId() == null
                    || submission.getExam().getAssessmentId() == null) {
                continue;
            }

            boolean sameStudent = submission.getStudent().getUserId()
                    .equalsIgnoreCase(studentId.trim());

            boolean sameExam = submission.getExam().getAssessmentId()
                    .equalsIgnoreCase(examId.trim());

            if (sameStudent && sameExam) {
                return true;
            }
        }

        return false;
    }
}
