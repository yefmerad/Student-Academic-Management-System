
package sams.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import sams.model.Assessment;
import sams.model.Assignment;
import sams.model.Exam;
import sams.model.Project;
import sams.storage.DataStorage;

public final class AssessmentWeightService {

    public static final double MAX_WEIGHT_TOTAL = 100.0;
    private static final double TOLERANCE = 0.000001;

    private AssessmentWeightService() {
    }

    public static List<Assessment> getAllAssessments() {

        List<Assessment> all = new ArrayList<>();

        List<Assignment> assignments =
                DataStorage.loadData("assignments.dat");

        if (assignments != null) {
            for (Assignment assignment : assignments) {
                if (assignment != null) {
                    all.add(assignment);
                }
            }
        }

        List<Exam> exams = DataStorage.loadData("exams.dat");

        if (exams != null) {
            for (Exam exam : exams) {
                if (exam != null) {
                    all.add(exam);
                }
            }
        }

        List<Project> projects = DataStorage.loadData("projects.dat");

        if (projects != null) {
            for (Project project : projects) {
                if (project != null) {
                    all.add(project);
                }
            }
        }

        return all;
    }

    public static Assessment findAssessmentById(String assessmentId) {

        if (assessmentId == null || assessmentId.trim().isEmpty()) {
            return null;
        }

        String targetId = assessmentId.trim();

        for (Assessment assessment : getAllAssessments()) {

            if (assessment.getAssessmentId() != null
                    && assessment.getAssessmentId()
                            .equalsIgnoreCase(targetId)) {
                return assessment;
            }
        }

        return null;
    }

    public static boolean assessmentIdExists(String assessmentId) {
        return findAssessmentById(assessmentId) != null;
    }

    public static double getCombinedWeight(
            String courseCode,
            String excludeAssessmentId) {

        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Course code cannot be empty.");
        }

        String targetCourse = courseCode.trim();

        double total = 0;

        for (Assessment assessment : getAllAssessments()) {

            if (assessment.getCourse() == null
                    || assessment.getCourse().getCourseCode() == null) {
                continue;
            }

            if (!assessment.getCourse().getCourseCode()
                    .equalsIgnoreCase(targetCourse)) {
                continue;
            }

            String currentId = assessment.getAssessmentId();

            if (excludeAssessmentId != null
                    && currentId != null
                    && currentId.equalsIgnoreCase(
                            excludeAssessmentId.trim())) {
                continue;
            }

            total += assessment.getWeight();
        }

        return total;
    }

    public static void validateCombinedWeight(
            String courseCode,
            String excludeAssessmentId,
            double newWeight) {

        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Course code cannot be empty.");
        }

        if (!Double.isFinite(newWeight)
                || newWeight <= 0
                || newWeight > MAX_WEIGHT_TOTAL) {

            throw new IllegalArgumentException(
                    "Assessment weight must be greater than 0 "
                    + "and at most 100%.");
        }

        double existingWeight =
                getCombinedWeight(courseCode, excludeAssessmentId);

        double proposedTotal = existingWeight + newWeight;

        if (proposedTotal > MAX_WEIGHT_TOTAL + TOLERANCE) {

            throw new IllegalArgumentException(
                    "Combined assessment weight for "
                    + courseCode.trim()
                    + " cannot exceed 100%. Current weight without "
                    + "this assessment: "
                    + format(existingWeight)
                    + "%, proposed total: "
                    + format(proposedTotal)
                    + "%.");
        }
    }

    public static void validateAssessmentId(String assessmentId) {

        if (assessmentId == null || assessmentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Assessment ID cannot be empty.");
        }

        String id = assessmentId.trim();

        if (assessmentIdExists(id)) {
            throw new IllegalArgumentException(
                    "Assessment ID already exists: " + id);
        }
    }

    private static String format(double value) {

        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }

        return String.format(Locale.ROOT, "%.2f", value);
    }
}
