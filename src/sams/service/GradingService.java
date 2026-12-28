package sams.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import sams.model.Assessment;
import sams.model.GradeRecord;
import sams.model.Instructor;
import sams.storage.DataStorage;

public class GradingService {

    private List<GradeRecord> gradeRecords;

    private AssignmentService assignmentService;
    private ExamService examService;
    private ProjectService projectService;
    private CourseInstructorService courseInstructorService;

    public GradingService() {

        gradeRecords = DataStorage.loadData("gradeRecords.dat");

        if (gradeRecords == null) {
            gradeRecords = new ArrayList<>();
        }

        assignmentService = new AssignmentService();
        examService = new ExamService();
        projectService = new ProjectService();
        courseInstructorService = new CourseInstructorService();

        refreshAssessmentReferences();
    }

    private void saveGradeRecords() {
        DataStorage.saveData(gradeRecords, "gradeRecords.dat");
    }

    /**
     * Builds a map of the current assessments by ID. All grading calculations
     * use these current objects, not the copies stored inside old grade records.
     */
    private Map<String, Assessment> getCurrentAssessmentMap() {

        Map<String, Assessment> map = new HashMap<>();

        for (Assessment assessment : assignmentService.getAllAssignments()) {
            if (assessment != null) {
                map.put(assessment.getAssessmentId().toUpperCase(), assessment);
            }
        }

        for (Assessment assessment : examService.getAllExams()) {
            if (assessment != null) {
                map.put(assessment.getAssessmentId().toUpperCase(), assessment);
            }
        }

        for (Assessment assessment : projectService.getAllProjects()) {
            if (assessment != null) {
                map.put(assessment.getAssessmentId().toUpperCase(), assessment);
            }
        }

        return map;
    }

    private Assessment getCurrentAssessment(String assessmentId) {

        if (assessmentId == null || assessmentId.trim().isEmpty()) {
            return null;
        }

        return getCurrentAssessmentMap().get(assessmentId.trim().toUpperCase());
    }

    /**
     * Replaces stored assessment copies inside grade records with the current
     * assessment objects. This keeps old grade records in sync after an
     * administrator changes an assessment weight, total marks or title.
     */
    private void refreshAssessmentReferences() {

        Map<String, Assessment> currentAssessments = getCurrentAssessmentMap();
        boolean changed = false;

        for (GradeRecord record : gradeRecords) {

            if (record == null || record.getAssessment() == null) {
                continue;
            }

            Assessment current = currentAssessments.get(
                    record.getAssessment().getAssessmentId().toUpperCase());

            if (current == null) {
                // The assessment no longer exists. Keep the record, but it
                // will not be used in new calculations.
                continue;
            }

            Assessment stored = record.getAssessment();

            boolean same = stored == current
                    || (stored.getTitle().equals(current.getTitle())
                            && stored.getWeight() == current.getWeight()
                            && stored.getTotalMarks() == current.getTotalMarks()
                            && stored.getCourse() != null
                            && stored.getCourse().getCourseCode()
                                    .equalsIgnoreCase(
                                            current.getCourse().getCourseCode()));

            if (!same && record.getMarksObtained() <= current.getTotalMarks()) {
                record.setAssessment(current);
                changed = true;
            }
        }

        if (changed) {
            saveGradeRecords();
        }
    }

    private void validateMarks(GradeRecord record, Assessment current) {

        if (record == null || current == null) {
            return;
        }

        double marks = record.getMarksObtained();

        if (!Double.isFinite(marks) || marks < 0
                || marks > current.getTotalMarks()) {
            throw new IllegalArgumentException(
                    "Marks must be between 0 and "
                            + current.getTotalMarks()
                            + " for this assessment.");
        }
    }

    private GradeRecord prepareRecord(GradeRecord record) {

        if (record == null) {
            throw new IllegalArgumentException("Grade record cannot be null");
        }

        if (record.getStudent() == null || record.getAssessment() == null) {
            throw new IllegalArgumentException(
                    "Grade record needs a student and an assessment");
        }

        Assessment current = getCurrentAssessment(
                record.getAssessment().getAssessmentId());

        if (current == null) {
            throw new IllegalArgumentException(
                    "The assessment no longer exists: "
                            + record.getAssessment().getAssessmentId());
        }

        if (record.getMarksObtained() <= current.getTotalMarks()) {
            record.setAssessment(current);
        }

        validateMarks(record, record.getAssessment());

        return record;
    }

    public void addGradeRecord(Instructor instructor, GradeRecord gradeRecord) {

        requireInstructorForAssessment(instructor, gradeRecord);

        prepareRecord(gradeRecord);

        for (GradeRecord existing : gradeRecords) {

            if (existing.getGradeId().equalsIgnoreCase(
                    gradeRecord.getGradeId())) {

                throw new IllegalArgumentException(
                        "Grade ID already exists");
            }

            if (existing.getStudent().getUserId().equalsIgnoreCase(
                    gradeRecord.getStudent().getUserId())
                    && existing.getAssessment().getAssessmentId()
                            .equalsIgnoreCase(
                                    gradeRecord.getAssessment()
                                            .getAssessmentId())) {

                throw new IllegalArgumentException(
                        "This student already has a grade for this assessment");
            }
        }

        gradeRecords.add(gradeRecord);
        saveGradeRecords();
    }

    public void updateGradeRecord(Instructor instructor, GradeRecord updatedRecord) {

        requireInstructorForAssessment(instructor, updatedRecord);

        prepareRecord(updatedRecord);

        int targetIndex = -1;

        for (int i = 0; i < gradeRecords.size(); i++) {

            GradeRecord existing = gradeRecords.get(i);

            if (existing.getGradeId().equalsIgnoreCase(
                    updatedRecord.getGradeId())) {

                targetIndex = i;
            } else if (existing.getStudent().getUserId().equalsIgnoreCase(
                    updatedRecord.getStudent().getUserId())
                    && existing.getAssessment().getAssessmentId()
                            .equalsIgnoreCase(
                                    updatedRecord.getAssessment()
                                            .getAssessmentId())) {

                throw new IllegalArgumentException(
                        "This student already has a grade for this assessment");
            }
        }

        if (targetIndex < 0) {
            throw new IllegalArgumentException("Grade record not found");
        }

        gradeRecords.set(targetIndex, updatedRecord);
        saveGradeRecords();
    }

    private void requireInstructorForAssessment(
            Instructor instructor, GradeRecord record) {

        if (instructor == null) {
            throw new SecurityException(
                    "Only an instructor assigned to the course can save grades.");
        }

        if (record == null || record.getAssessment() == null
                || record.getAssessment().getCourse() == null) {
            throw new IllegalArgumentException(
                    "Grade record needs a valid assessment");
        }

        String courseCode = record.getAssessment().getCourse().getCourseCode();
        String assignedInstructor =
                courseInstructorService.getInstructorIdForCourse(courseCode);

        if (assignedInstructor == null
                || !assignedInstructor.equalsIgnoreCase(instructor.getUserId())) {

            throw new SecurityException(
                    "You are not assigned to course " + courseCode
                            + " and cannot change its grades.");
        }
    }

    public GradeRecord getGradeForAssessment(
            String studentId, String assessmentId) {

        if (studentId == null || assessmentId == null) {
            return null;
        }

        for (GradeRecord record : gradeRecords) {

            if (record.getStudent().getUserId()
                    .equalsIgnoreCase(studentId)
                    && record.getAssessment().getAssessmentId()
                            .equalsIgnoreCase(assessmentId)) {

                return record;
            }
        }

        return null;
    }

    public List<GradeRecord> getAllGradeRecords() {
        return new ArrayList<>(gradeRecords);
    }

    public List<GradeRecord> getStudentGrades(String studentId) {

        List<GradeRecord> results = new ArrayList<>();

        if (studentId == null || studentId.trim().isEmpty()) {
            return results;
        }

        for (GradeRecord record : gradeRecords) {

            if (record.getStudent().getUserId()
                    .equalsIgnoreCase(studentId)) {

                results.add(record);
            }
        }

        return results;
    }

    private List<Assessment> getCourseAssessments(String courseCode) {

        List<Assessment> assessments = new ArrayList<>();

        if (courseCode == null || courseCode.trim().isEmpty()) {
            return assessments;
        }

        assessments.addAll(
                assignmentService.getCourseAssignments(courseCode));

        assessments.addAll(
                examService.getCourseExams(courseCode));

        assessments.addAll(
                projectService.getCourseProjects(courseCode));

        return assessments;
    }

    public double getCourseAssessmentWeight(String courseCode) {

        double totalWeight = 0;

        for (Assessment assessment : getCourseAssessments(courseCode)) {
            totalWeight += assessment.getWeight();
        }

        return totalWeight;
    }

    public double getStudentCourseGradedWeight(
            String studentId, String courseCode) {

        if (studentId == null || courseCode == null) {
            return 0;
        }

        double gradedWeight = 0;

        for (Assessment assessment : getCourseAssessments(courseCode)) {

            GradeRecord record = getGradeForAssessment(
                    studentId,
                    assessment.getAssessmentId());

            if (record != null) {
                gradedWeight += assessment.getWeight();
            }
        }

        return gradedWeight;
    }

    public boolean hasAllCourseAssessmentsGraded(
            String studentId, String courseCode) {

        if (studentId == null || courseCode == null) {
            return false;
        }

        List<Assessment> assessments =
                getCourseAssessments(courseCode);

        if (assessments.isEmpty()) {
            return false;
        }

        for (Assessment assessment : assessments) {

            if (getGradeForAssessment(
                    studentId,
                    assessment.getAssessmentId()) == null) {

                return false;
            }
        }

        return true;
    }

    /**
     * Weighted score for one grade record, calculated with the current
     * assessment weight and total marks. Returns 0 when the assessment no
     * longer exists.
     */
    private double getWeightedScore(GradeRecord record) {

        if (record == null || record.getAssessment() == null) {
            return 0;
        }

        Assessment current = getCurrentAssessment(
                record.getAssessment().getAssessmentId());

        if (current == null || current.getTotalMarks() <= 0) {
            return 0;
        }

        double marks = Math.max(0, Math.min(
                record.getMarksObtained(), current.getTotalMarks()));

        return (marks / current.getTotalMarks()) * current.getWeight();
    }

    public double getStudentCourseTotal(
            String studentId, String courseCode) {

        if (studentId == null || courseCode == null) {
            return 0;
        }

        Map<String, Assessment> currentAssessments = getCurrentAssessmentMap();
        double total = 0;

        for (GradeRecord record : gradeRecords) {

            if (!record.getStudent().getUserId()
                    .equalsIgnoreCase(studentId)) {
                continue;
            }

            Assessment current = currentAssessments.get(
                    record.getAssessment().getAssessmentId().toUpperCase());

            if (current == null || current.getCourse() == null) {
                continue;
            }

            if (!current.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode.trim())) {
                continue;
            }

            if (current.getTotalMarks() <= 0) {
                continue;
            }

            double marks = Math.max(0, Math.min(
                    record.getMarksObtained(), current.getTotalMarks()));

            total += (marks / current.getTotalMarks()) * current.getWeight();
        }

        return Math.min(Math.max(total, 0), 100.0);
    }

    public double getStudentCourseFinalGrade(
            String studentId, String courseCode) {

        double totalWeight =
                getCourseAssessmentWeight(courseCode);

        if (totalWeight <= 0) {
            throw new IllegalStateException(
                    "No assessments are available for this course");
        }

        if (Math.abs(totalWeight - 100.0) > 0.01) {
            throw new IllegalStateException(
                    "Assessment weights must total 100%. Current total: "
                            + totalWeight + "%");
        }

        if (!hasAllCourseAssessmentsGraded(
                studentId, courseCode)) {

            throw new IllegalStateException(
                    "Some course assessments have not been graded yet");
        }

        return getStudentCourseTotal(studentId, courseCode);
    }

    public String getStudentCourseLetterGrade(
            String studentId, String courseCode) {

        double percentage =
                getStudentCourseFinalGrade(studentId, courseCode);

        return getLetterGrade(percentage);
    }

    public double getStudentCourseGradePoints(
            String studentId, String courseCode) {

        String letterGrade =
                getStudentCourseLetterGrade(studentId, courseCode);

        return getGradePoints(letterGrade);
    }

    public String getLetterGrade(double percentage) {

        if (!Double.isFinite(percentage)
                || percentage < 0 || percentage > 100) {

            throw new IllegalArgumentException(
                    "Percentage must be between 0 and 100");
        }

        if (percentage >= 93) return "A";
        if (percentage >= 90) return "A-";
        if (percentage >= 87) return "B+";
        if (percentage >= 83) return "B";
        if (percentage >= 80) return "B-";
        if (percentage >= 77) return "C+";
        if (percentage >= 73) return "C";
        if (percentage >= 70) return "C-";
        if (percentage >= 67) return "D+";
        if (percentage >= 60) return "D";

        return "F";
    }

    public double getGradePoints(String letterGrade) {

        if (letterGrade == null) {
            throw new IllegalArgumentException(
                    "Letter grade cannot be null");
        }

        switch (letterGrade.toUpperCase()) {

            case "A": return 4.0;
            case "A-": return 3.7;
            case "B+": return 3.3;
            case "B": return 3.0;
            case "B-": return 2.7;
            case "C+": return 2.3;
            case "C": return 2.0;
            case "C-": return 1.7;
            case "D+": return 1.3;
            case "D": return 1.0;
            case "F": return 0.0;

            default:
                throw new IllegalArgumentException(
                        "Invalid letter grade");
        }
    }
}
