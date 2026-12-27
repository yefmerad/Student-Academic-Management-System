
package sams.model;

import java.io.Serializable;
import java.time.LocalDate;

public class ProjectSubmission implements Serializable {

    private static final long serialVersionUID = 1L;

    private String submissionId;
    private Student student;
    private Project project;
    private LocalDate submissionDate;
    private String status;

    public ProjectSubmission(
            String submissionId,
            Student student,
            Project project,
            LocalDate submissionDate,
            String status) {

        setSubmissionId(submissionId);
        setStudent(student);
        setProject(project);
        setSubmissionDate(submissionDate);
        setStatus(status);
    }

    public String getSubmissionId() {
        return submissionId;
    }

    public Student getStudent() {
        return student;
    }

    public Project getProject() {
        return project;
    }

    public LocalDate getSubmissionDate() {
        return submissionDate;
    }

    public String getStatus() {
        return status;
    }

    public void setSubmissionId(String submissionId) {
        if (submissionId == null || submissionId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Submission ID cannot be empty"
            );
        }

        this.submissionId = submissionId;
    }

    public void setStudent(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Student cannot be null");
        }

        this.student = student;
    }

    public void setProject(Project project) {
        if (project == null) {
            throw new IllegalArgumentException("Project cannot be null");
        }

        this.project = project;
    }

    public void setSubmissionDate(LocalDate submissionDate) {
        if (submissionDate == null) {
            throw new IllegalArgumentException(
                    "Submission date cannot be null"
            );
        }

        this.submissionDate = submissionDate;
    }

    public void setStatus(String status) {
        if (status == null
                || !(status.equalsIgnoreCase("Submitted")
                || status.equalsIgnoreCase("Pending")
                || status.equalsIgnoreCase("Late"))) {

            throw new IllegalArgumentException(
                    "Invalid submission status"
            );
        }

        this.status = status;
    }
}
