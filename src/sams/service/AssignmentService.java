
package sams.service;

import java.util.ArrayList;
import java.util.List;

import sams.model.Assignment;
import sams.model.Assessment;
import sams.model.GradeRecord;
import sams.model.Submission;
import sams.storage.DataStorage;

public class AssignmentService {

    private List<Assignment> assignments;

    public AssignmentService() {

        assignments = DataStorage.loadData("assignments.dat");

        if (assignments == null) {
            assignments = new ArrayList<>();
        }
    }

    private void saveAssignments() {
        DataStorage.saveData(assignments, "assignments.dat");
    }

    public void addAssignment(Assignment assignment) {

        if (assignment == null) {
            throw new IllegalArgumentException(
                    "Assignment cannot be null.");
        }

        if (assignment.getCourse() == null
                || assignment.getCourse().getCourseCode() == null
                || assignment.getCourse().getCourseCode().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "A valid course is required.");
        }

        AssessmentWeightService.validateAssessmentId(
                assignment.getAssessmentId());

        AssessmentWeightService.validateCombinedWeight(
                assignment.getCourse().getCourseCode(),
                null,
                assignment.getWeight());

        assignments.add(assignment);
        saveAssignments();
    }

    public void updateWeight(String assessmentId, double newWeight) {

        if (assessmentId == null || assessmentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Assignment ID cannot be empty.");
        }

        Assignment target = null;

        for (Assignment assignment : assignments) {

            if (assignment != null
                    && assignment.getAssessmentId() != null
                    && assignment.getAssessmentId()
                            .equalsIgnoreCase(assessmentId.trim())) {

                target = assignment;
                break;
            }
        }

        if (target == null) {
            throw new IllegalArgumentException(
                    "Assignment not found: " + assessmentId);
        }

        AssessmentWeightService.validateCombinedWeight(
                target.getCourse().getCourseCode(),
                target.getAssessmentId(),
                newWeight);

        target.setWeight(newWeight);
        saveAssignments();
    }

    public List<Assignment> getAllAssignments() {
        return new ArrayList<>(assignments);
    }

    public List<Assignment> getCourseAssignments(String courseCode) {

        List<Assignment> results = new ArrayList<>();

        if (courseCode == null || courseCode.trim().isEmpty()) {
            return results;
        }

        for (Assignment assignment : assignments) {

            if (assignment == null || assignment.getCourse() == null
                    || assignment.getCourse().getCourseCode() == null) {
                continue;
            }

            if (assignment.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode.trim())) {

                results.add(assignment);
            }
        }

        return results;
    }

    public void deleteAssignment(String assessmentId) {

        if (assessmentId == null || assessmentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Assignment ID cannot be empty.");
        }

        Assignment target = null;

        for (Assignment assignment : assignments) {

            if (assignment != null
                    && assignment.getAssessmentId() != null
                    && assignment.getAssessmentId()
                            .equalsIgnoreCase(assessmentId.trim())) {

                target = assignment;
                break;
            }
        }

        if (target == null) {
            throw new IllegalArgumentException(
                    "Assignment not found: " + assessmentId);
        }

        String targetId = target.getAssessmentId();

        // Check assignment submissions.
        List<Submission> submissions =
                DataStorage.loadData("submissions.dat");

        if (submissions != null) {

            for (Submission submission : submissions) {

                if (submission == null
                        || submission.getAssignment() == null
                        || submission.getAssignment().getAssessmentId() == null) {
                    continue;
                }

                if (submission.getAssignment().getAssessmentId()
                        .equalsIgnoreCase(targetId)) {

                    throw new IllegalArgumentException(
                            "Cannot delete this assignment because "
                            + "student submissions are associated with it.");
                }
            }
        }

        // Check grade records.
        List<GradeRecord> gradeRecords =
                DataStorage.loadData("gradeRecords.dat");

        if (gradeRecords != null) {

            for (GradeRecord record : gradeRecords) {

                if (record == null || record.getAssessment() == null
                        || record.getAssessment().getAssessmentId() == null) {
                    continue;
                }

                if (record.getAssessment().getAssessmentId()
                        .equalsIgnoreCase(targetId)) {

                    throw new IllegalArgumentException(
                            "Cannot delete this assignment because "
                            + "grade records are associated with it.");
                }
            }
        }

        assignments.remove(target);
        saveAssignments();
    }
}
