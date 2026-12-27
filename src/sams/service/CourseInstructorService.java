
package sams.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import sams.storage.DataStorage;

public class CourseInstructorService {

    private Map<String, String> assignments;

    public CourseInstructorService() {

        assignments = DataStorage.loadData("course_instructors.dat");

        if (assignments == null) {
            assignments = new HashMap<>();
        }
    }

    private void saveAssignments() {
        DataStorage.saveData(assignments, "course_instructors.dat");
    }

    public void assignInstructor(
            String courseCode,
            String instructorId) {

        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Course code is required."
            );
        }

        if (instructorId == null || instructorId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Instructor ID is required."
            );
        }

        String normalizedCourseCode =
                courseCode.trim().toUpperCase();

        String normalizedInstructorId =
                instructorId.trim();

        assignments.put(
                normalizedCourseCode,
                normalizedInstructorId
        );

        saveAssignments();
    }

    public void removeAssignment(String courseCode) {

        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Course code is required."
            );
        }

        assignments.remove(courseCode.trim().toUpperCase());

        saveAssignments();
    }

    public String getInstructorIdForCourse(String courseCode) {

        if (courseCode == null || courseCode.trim().isEmpty()) {
            return null;
        }

        return assignments.get(
                courseCode.trim().toUpperCase()
        );
    }

    public List<String> getCourseCodesForInstructor(
            String instructorId) {

        List<String> courseCodes = new ArrayList<>();

        if (instructorId == null || instructorId.trim().isEmpty()) {
            return courseCodes;
        }

        for (Map.Entry<String, String> entry : assignments.entrySet()) {

            if (entry.getValue() != null
                    && entry.getValue().equalsIgnoreCase(
                            instructorId.trim())) {

                courseCodes.add(entry.getKey());
            }
        }

        return courseCodes;
    }

    public boolean isCourseAssigned(String courseCode) {

        return getInstructorIdForCourse(courseCode) != null;
    }

    public boolean isInstructorAssigned(String instructorId) {

        return !getCourseCodesForInstructor(instructorId).isEmpty();
    }

    public Map<String, String> getAllAssignments() {

        return new HashMap<>(assignments);
    }
}
