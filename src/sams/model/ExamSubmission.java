
package sams.model;

import java.io.Serializable;
import java.time.LocalDate;

public class ExamSubmission implements Serializable {

    private static final long serialVersionUID = 1L;

    private String submissionId;
    private Student student;
    private Exam exam;
    private LocalDate submissionDate;
    private String status;

    public ExamSubmission(
            String submissionId,
            Student student,
            Exam exam,
            LocalDate submissionDate,
            String status) {

        setSubmissionId(submissionId);
        setStudent(student);
        setExam(exam);
        setSubmissionDate(submissionDate);
        setStatus(status);
    }

    public String getSubmissionId() {
        return submissionId;
    }

    public Student getStudent() {
        return student;
    }

    public Exam getExam() {
        return exam;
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
                    "Submission ID cannot be empty");
        }
        this.submissionId = submissionId;
    }

    public void setStudent(Student student) {
        if (student == null) {
            throw new IllegalArgumentException(
                    "Student cannot be null");
        }
        this.student = student;
    }

    public void setExam(Exam exam) {
        if (exam == null) {
            throw new IllegalArgumentException(
                    "Exam cannot be null");
        }
        this.exam = exam;
    }

    public void setSubmissionDate(LocalDate submissionDate) {
        if (submissionDate == null) {
            throw new IllegalArgumentException(
                    "Submission date cannot be null");
        }
        this.submissionDate = submissionDate;
    }

    public void setStatus(String status) {
        if (status == null ||
                !(status.equalsIgnoreCase("Submitted")
                || status.equalsIgnoreCase("Pending")
                || status.equalsIgnoreCase("Late"))) {

            throw new IllegalArgumentException(
                    "Invalid submission status");
        }

        this.status = status;
    }
}
