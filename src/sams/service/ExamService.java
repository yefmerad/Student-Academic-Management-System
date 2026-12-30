
package sams.service;

import java.util.ArrayList;
import java.util.List;

import sams.model.Exam;
import sams.model.GradeRecord;
import sams.model.ExamSubmission;
import sams.storage.DataStorage;

public class ExamService {

    private List<Exam> exams;

    public ExamService() {

        exams = DataStorage.loadData("exams.dat");

        if (exams == null) {
            exams = new ArrayList<>();
        }
    }

    private void saveExams() {
        DataStorage.saveData(exams, "exams.dat");
    }

    public void addExam(Exam exam) {

        if (exam == null) {
            throw new IllegalArgumentException(
                    "Exam cannot be null.");
        }

        if (exam.getCourse() == null
                || exam.getCourse().getCourseCode() == null
                || exam.getCourse().getCourseCode().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "A valid course is required.");
        }

        AssessmentWeightService.validateAssessmentId(
                exam.getAssessmentId());

        AssessmentWeightService.validateCombinedWeight(
                exam.getCourse().getCourseCode(),
                null,
                exam.getWeight());

        exams.add(exam);
        saveExams();
    }

    public void updateWeight(String assessmentId, double newWeight) {

        if (assessmentId == null || assessmentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Exam ID cannot be empty.");
        }

        Exam target = null;

        for (Exam exam : exams) {

            if (exam != null
                    && exam.getAssessmentId() != null
                    && exam.getAssessmentId()
                            .equalsIgnoreCase(assessmentId.trim())) {

                target = exam;
                break;
            }
        }

        if (target == null) {
            throw new IllegalArgumentException(
                    "Exam not found: " + assessmentId);
        }

        AssessmentWeightService.validateCombinedWeight(
                target.getCourse().getCourseCode(),
                target.getAssessmentId(),
                newWeight);

        target.setWeight(newWeight);
        saveExams();
    }

    public List<Exam> getAllExams() {
        return new ArrayList<>(exams);
    }

    public List<Exam> getCourseExams(String courseCode) {

        List<Exam> results = new ArrayList<>();

        if (courseCode == null || courseCode.trim().isEmpty()) {
            return results;
        }

        for (Exam exam : exams) {

            if (exam == null || exam.getCourse() == null
                    || exam.getCourse().getCourseCode() == null) {
                continue;
            }

            if (exam.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode.trim())) {

                results.add(exam);
            }
        }

        return results;
    }

    public void deleteExam(String assessmentId) {

        if (assessmentId == null || assessmentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Exam ID cannot be empty.");
        }

        Exam target = null;

        for (Exam exam : exams) {

            if (exam != null
                    && exam.getAssessmentId() != null
                    && exam.getAssessmentId()
                            .equalsIgnoreCase(assessmentId.trim())) {

                target = exam;
                break;
            }
        }

        if (target == null) {
            throw new IllegalArgumentException(
                    "Exam not found: " + assessmentId);
        }

        String targetId = target.getAssessmentId();

        // Check exam submissions.
        List<ExamSubmission> submissions =
                DataStorage.loadData("examSubmissions.dat");

        if (submissions != null) {

            for (ExamSubmission submission : submissions) {

                if (submission == null
                        || submission.getExam() == null
                        || submission.getExam().getAssessmentId() == null) {
                    continue;
                }

                if (submission.getExam().getAssessmentId()
                        .equalsIgnoreCase(targetId)) {

                    throw new IllegalArgumentException(
                            "Cannot delete this exam because "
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
                            "Cannot delete this exam because "
                            + "grade records are associated with it.");
                }
            }
        }

        exams.remove(target);
        saveExams();
    }
}
