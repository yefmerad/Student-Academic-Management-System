
package sams.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import sams.model.Project;
import sams.model.ProjectSubmission;
import sams.storage.DataStorage;

public class ProjectSubmissionService {

    private List<ProjectSubmission> submissions;

    public ProjectSubmissionService() {

        submissions = DataStorage.loadData("projectSubmissions.dat");

        if (submissions == null) {
            submissions = new ArrayList<>();
        }
    }

    private void saveSubmissions() {
        DataStorage.saveData(submissions, "projectSubmissions.dat");
    }

    public void addSubmission(ProjectSubmission submission) {

        if (submission == null) {
            throw new IllegalArgumentException(
                    "Project submission cannot be null.");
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

        Project project = submission.getProject();

        if (project == null) {
            throw new IllegalArgumentException(
                    "A valid project is required.");
        }

        if (project.getAssessmentId() == null
                || project.getAssessmentId().trim().isEmpty()
                || project.getCourse() == null
                || project.getCourse().getCourseCode() == null
                || project.getCourse().getCourseCode().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "The project must have valid identification and course information.");
        }

        String studentId = submission.getStudent().getUserId().trim();
        String projectId = project.getAssessmentId().trim();
        String submissionId = submission.getSubmissionId().trim();

        // Prevent duplicate submission IDs.
        for (ProjectSubmission existing : submissions) {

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
                project.getCourse().getCourseCode())) {

            throw new IllegalArgumentException(
                    "Student must be actively enrolled in this course.");
        }

        // Prevent duplicate project submissions.
        if (hasSubmitted(studentId, projectId)) {
            throw new IllegalArgumentException(
                    "Student has already submitted this project.");
        }

        LocalDate submissionDate = submission.getSubmissionDate();

        if (submissionDate == null) {
            submissionDate = LocalDate.now();
            submission.setSubmissionDate(submissionDate);
        }

        // Mark submissions after the project deadline as late.
        if (project.getDueDate() != null
                && submissionDate.isAfter(project.getDueDate())) {

            submission.setStatus("Late");

        } else {

            submission.setStatus("Submitted");
        }

        submissions.add(submission);
        saveSubmissions();
    }

    public List<ProjectSubmission> getStudentSubmissions(String studentId) {

        List<ProjectSubmission> results = new ArrayList<>();

        if (studentId == null || studentId.trim().isEmpty()) {
            return results;
        }

        for (ProjectSubmission submission : submissions) {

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

    public List<ProjectSubmission> getAllSubmissions() {
        return new ArrayList<>(submissions);
    }

    public boolean hasSubmitted(String studentId, String projectId) {

        if (studentId == null || studentId.trim().isEmpty()
                || projectId == null || projectId.trim().isEmpty()) {
            return false;
        }

        for (ProjectSubmission submission : submissions) {

            if (submission == null
                    || submission.getStudent() == null
                    || submission.getProject() == null
                    || submission.getStudent().getUserId() == null
                    || submission.getProject().getAssessmentId() == null) {
                continue;
            }

            boolean sameStudent = submission.getStudent().getUserId()
                    .equalsIgnoreCase(studentId.trim());

            boolean sameProject = submission.getProject().getAssessmentId()
                    .equalsIgnoreCase(projectId.trim());

            if (sameStudent && sameProject) {
                return true;
            }
        }

        return false;
    }
}
