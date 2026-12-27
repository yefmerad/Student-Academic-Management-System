
package sams.service;

import java.util.List;

import sams.model.GradeRecord;
import sams.model.Student;
import sams.model.Transcript;

public class ReportGenerator {

    
    public String generateStudentAcademicReport(
            Student student, List<GradeRecord> gradeRecords) {

        if (student == null || gradeRecords == null) {
            throw new IllegalArgumentException(
                    "Student and grade records cannot be null");
        }

        StringBuilder report = new StringBuilder();

        report.append("STUDENT ACADEMIC REPORT\n");
        report.append("=======================\n");
        report.append("Student ID: ").append(student.getUserId()).append("\n");
        report.append("Student Name: ").append(student.getFullName()).append("\n\n");

        report.append("ACADEMIC RESULTS\n");
        report.append("----------------\n");

        for (GradeRecord record : gradeRecords) {

            if (record == null) {
                continue;
            }

            if (!record.getStudent().getUserId()
                    .equalsIgnoreCase(student.getUserId())) {
                continue;
            }

            report.append("Course: ")
                    .append(record.getAssessment().getCourse().getCourseName())
                    .append("\n");

            report.append("Course Code: ")
                    .append(record.getAssessment().getCourse().getCourseCode())
                    .append("\n");

            report.append("Assessment: ")
                    .append(record.getAssessment().getTitle())
                    .append("\n");

            report.append("Percentage: ")
                    .append(record.getPercentage())
                    .append("%\n");

            report.append("Weighted Score: ")
                    .append(record.getWeightedScore())
                    .append("\n\n");
        }

        return report.toString();
    }

    
    public String generateCourseGradeReport(
            List<GradeRecord> gradeRecords, String courseCode) {

        if (gradeRecords == null || courseCode == null
                || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Grade records and course code are required");
        }

        StringBuilder report = new StringBuilder();

        report.append("COURSE GRADE REPORT\n");
        report.append("===================\n");
        report.append("Course Code: ").append(courseCode).append("\n\n");

        for (GradeRecord record : gradeRecords) {

            if (record == null) {
                continue;
            }

            if (record.getAssessment().getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode)) {

                report.append("Student ID: ")
                        .append(record.getStudent().getUserId())
                        .append("\n");

                report.append("Student Name: ")
                        .append(record.getStudent().getFullName())
                        .append("\n");

                report.append("Assessment: ")
                        .append(record.getAssessment().getTitle())
                        .append("\n");

                report.append("Percentage: ")
                        .append(record.getPercentage())
                        .append("%\n");

                report.append("Weighted Score: ")
                        .append(record.getWeightedScore())
                        .append("\n\n");
            }
        }

        return report.toString();
    }

    
    public String generateTranscriptReport(Transcript transcript) {

        if (transcript == null) {
            throw new IllegalArgumentException(
                    "Transcript cannot be null");
        }

        Student student = transcript.getStudent();

        StringBuilder report = new StringBuilder();

        report.append("STUDENT TRANSCRIPT\n");
        report.append("==================\n");
        report.append("Student ID: ").append(student.getUserId()).append("\n");
        report.append("Student Name: ").append(student.getFullName()).append("\n");

        report.append("Total Credit Hours: ")
                .append(transcript.getTotalCreditHours())
                .append("\n\n");

        report.append("ACADEMIC RECORDS\n");
        report.append("----------------\n");

        for (GradeRecord record : transcript.getGradeRecords()) {

            if (record == null) {
                continue;
            }

            report.append("Course: ")
                    .append(record.getAssessment().getCourse().getCourseName())
                    .append("\n");

            report.append("Course Code: ")
                    .append(record.getAssessment().getCourse().getCourseCode())
                    .append("\n");

            report.append("Assessment: ")
                    .append(record.getAssessment().getTitle())
                    .append("\n");

            report.append("Percentage: ")
                    .append(record.getPercentage())
                    .append("%\n");

            report.append("Weighted Score: ")
                    .append(record.getWeightedScore())
                    .append("\n\n");
        }

        return report.toString();
    }
}
