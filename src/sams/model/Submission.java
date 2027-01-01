
package sams.model;

import java.io.Serializable;
import java.time.LocalDate;

public class Submission implements Serializable {

    private static final long serialVersionUID = -7669834660049716762L;

    private String submissionId;
    private Student student;
    private Assignment assignment;
    private LocalDate submissionDate;
    private String status;

    public Submission(String submissionId, Student student,
            Assignment assignment, LocalDate submissionDate, String status) {

        setSubmissionId(submissionId);
        setStudent(student);
        setAssignment(assignment);
        setSubmissionDate(submissionDate);
        setStatus(status);
    }

    public String getSubmissionId() {
        return submissionId;
    }

    public Student getStudent() {
        return student;
    }

    public Assignment getAssignment() {
        return assignment;
    }

    public LocalDate getSubmissionDate() {
        return submissionDate;
    }

    public String getStatus() {
        return status;
    }

    public void setSubmissionId(String submissionId) {
        if (submissionId == null || submissionId.trim().isEmpty()) {
            throw new IllegalArgumentException("Submission ID cannot be empty");
        }
        this.submissionId = submissionId;
    }

    public void setStudent(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Student cannot be null");
        }
        this.student = student;
    }

    public void setAssignment(Assignment assignment) {
        if (assignment == null) {
            throw new IllegalArgumentException("Assignment cannot be null");
        }
        this.assignment = assignment;
    }

    public void setSubmissionDate(LocalDate submissionDate) {
        this.submissionDate = submissionDate;
    }

    public void setStatus(String status) {
        if (status == null ||
                !(status.equalsIgnoreCase("Submitted")
                || status.equalsIgnoreCase("Pending")
                || status.equalsIgnoreCase("Late"))) {
            throw new IllegalArgumentException("Invalid submission status");
        }
        this.status = status;
    }
}
