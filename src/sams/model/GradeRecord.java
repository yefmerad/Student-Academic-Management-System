
package sams.model;

import java.io.Serializable;
import java.time.LocalDate;

public class GradeRecord implements Serializable {

    private static final long serialVersionUID = -3812280523076362571L;

    private String gradeId;
    private Student student;
    private Assessment assessment;
    private double marksObtained;
    private LocalDate gradedDate;
    private String feedback;

    public GradeRecord(String gradeId, Student student,
            Assessment assessment, double marksObtained,
            LocalDate gradedDate, String feedback) {

        setGradeId(gradeId);
        setStudent(student);
        setAssessment(assessment);
        setMarksObtained(marksObtained);
        setGradedDate(gradedDate);
        setFeedback(feedback);
    }

    public String getGradeId() {
        return gradeId;
    }

    public Student getStudent() {
        return student;
    }

    public Assessment getAssessment() {
        return assessment;
    }

    public double getMarksObtained() {
        return marksObtained;
    }

    public LocalDate getGradedDate() {
        return gradedDate;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setGradeId(String gradeId) {
        if (gradeId == null || gradeId.trim().isEmpty()) {
            throw new IllegalArgumentException("Grade ID cannot be empty");
        }
        this.gradeId = gradeId;
    }

    public void setStudent(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Student cannot be null");
        }
        this.student = student;
    }

    public void setAssessment(Assessment assessment) {
        if (assessment == null) {
            throw new IllegalArgumentException("Assessment cannot be null");
        }
        this.assessment = assessment;
    }

    public void setMarksObtained(double marksObtained) {
        if (!Double.isFinite(marksObtained)
                || assessment == null
                || marksObtained < 0
                || marksObtained > assessment.getTotalMarks()) {
            throw new IllegalArgumentException("Invalid marks obtained");
        }

        this.marksObtained = marksObtained;
    }

    public void setGradedDate(LocalDate gradedDate) {
        if (gradedDate == null) {
            throw new IllegalArgumentException("Graded date cannot be null");
        }
        this.gradedDate = gradedDate;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public double getPercentage() {
        return (marksObtained / assessment.getTotalMarks()) * 100;
    }

    public double getWeightedScore() {
        return (marksObtained / assessment.getTotalMarks())
                * assessment.getWeight();
    }
}
