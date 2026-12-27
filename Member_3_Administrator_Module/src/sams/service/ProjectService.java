
package sams.service;

import java.util.ArrayList;
import java.util.List;

import sams.model.Project;
import sams.model.ProjectSubmission;
import sams.model.GradeRecord;
import sams.storage.DataStorage;

public class ProjectService {

    private List<Project> projects;

    public ProjectService() {

        projects = DataStorage.loadData("projects.dat");

        if (projects == null) {
            projects = new ArrayList<>();
        }
    }

    private void saveProjects() {
        DataStorage.saveData(projects, "projects.dat");
    }

    public void addProject(Project project) {

        if (project == null) {
            throw new IllegalArgumentException(
                    "Project cannot be null.");
        }

        if (project.getCourse() == null
                || project.getCourse().getCourseCode() == null
                || project.getCourse().getCourseCode().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "A valid course is required.");
        }

        AssessmentWeightService.validateAssessmentId(
                project.getAssessmentId());

        AssessmentWeightService.validateCombinedWeight(
                project.getCourse().getCourseCode(),
                null,
                project.getWeight());

        projects.add(project);
        saveProjects();
    }

    public void updateWeight(String assessmentId, double newWeight) {

        if (assessmentId == null || assessmentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Project ID cannot be empty.");
        }

        Project target = null;

        for (Project project : projects) {

            if (project != null
                    && project.getAssessmentId() != null
                    && project.getAssessmentId()
                            .equalsIgnoreCase(assessmentId.trim())) {

                target = project;
                break;
            }
        }

        if (target == null) {
            throw new IllegalArgumentException(
                    "Project not found: " + assessmentId);
        }

        if (target.getCourse() == null
                || target.getCourse().getCourseCode() == null) {

            throw new IllegalStateException(
                    "The project's course information is missing.");
        }

        AssessmentWeightService.validateCombinedWeight(
                target.getCourse().getCourseCode(),
                target.getAssessmentId(),
                newWeight);

        target.setWeight(newWeight);
        saveProjects();
    }

    public List<Project> getAllProjects() {
        return new ArrayList<>(projects);
    }

    public List<Project> getCourseProjects(String courseCode) {

        List<Project> results = new ArrayList<>();

        if (courseCode == null || courseCode.trim().isEmpty()) {
            return results;
        }

        for (Project project : projects) {

            if (project == null || project.getCourse() == null
                    || project.getCourse().getCourseCode() == null) {
                continue;
            }

            if (project.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode.trim())) {

                results.add(project);
            }
        }

        return results;
    }

    public void deleteProject(String assessmentId) {

        if (assessmentId == null || assessmentId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Project ID cannot be empty.");
        }

        Project target = null;

        for (Project project : projects) {

            if (project != null
                    && project.getAssessmentId() != null
                    && project.getAssessmentId()
                            .equalsIgnoreCase(assessmentId.trim())) {

                target = project;
                break;
            }
        }

        if (target == null) {
            throw new IllegalArgumentException(
                    "Project not found: " + assessmentId);
        }

        String targetId = target.getAssessmentId();

        // Check project submissions.
        List<ProjectSubmission> submissions =
                DataStorage.loadData("projectSubmissions.dat");

        if (submissions != null) {

            for (ProjectSubmission submission : submissions) {

                if (submission == null
                        || submission.getProject() == null
                        || submission.getProject().getAssessmentId() == null) {
                    continue;
                }

                if (submission.getProject().getAssessmentId()
                        .equalsIgnoreCase(targetId)) {

                    throw new IllegalArgumentException(
                            "Cannot delete this project because "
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
                            "Cannot delete this project because "
                            + "grade records are associated with it.");
                }
            }
        }

        projects.remove(target);
        saveProjects();
    }
}
