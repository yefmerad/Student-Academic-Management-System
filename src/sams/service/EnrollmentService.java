package sams.service;

import java.time.LocalDate;
import java.util.*;

import sams.model.Enrollment;
import sams.model.Student;
import sams.model.Course;

public class EnrollmentService {

    private List<Enrollment> enrollments;

    public EnrollmentService(){

        enrollments = new ArrayList<>();
    }

    public void enrollStudent(String enrollmentId, Student student, Course course){
        if(enrollmentId == null || enrollmentId.trim().isEmpty()){
            throw new IllegalArgumentException("Enrollment ID cannot be empty");
        }
        if(student == null || course == null){
            throw new IllegalArgumentException("Student and Course cannot be null");
        }

        for(Enrollment enrollment : enrollments){
            if(enrollment.getStudent().getUserId().equals(student.getUserId()) 
            && enrollment.getCourse().getCourseCode().equalsIgnoreCase(course.getCourseCode()) && enrollment.getStatus().equalsIgnoreCase("Enrolled")){

                throw new IllegalArgumentException("Student is already enrolled in this course");
            }
        }

        int enrolledCount = 0;

        for(Enrollment enrollment : enrollments){
            if(enrollment.getCourse().getCourseCode().equalsIgnoreCase(course.getCourseCode()) && enrollment.getStatus().equalsIgnoreCase("Enrolled")){
                enrolledCount++;
            }
        }
        if(enrolledCount >= course.getCapacity()){
            throw new IllegalArgumentException("Course is full");
        }

        Enrollment enrollment = new Enrollment(enrollmentId, student, course, LocalDate.now(), "Enrolled");

        enrollments.add(enrollment);
    }

    public List<Enrollment> getAllEnrollments(){
        return new ArrayList<>(enrollments);
    }

    public List<Enrollment> getStudentEnrollments(String studentId) {

        List<Enrollment> results = new ArrayList<>();

        if (studentId == null || studentId.trim().isEmpty()) {
            return results;
        }

        for (Enrollment enrollment : enrollments) {

            if (enrollment.getStudent().getUserId()
                    .equalsIgnoreCase(studentId)) {

                results.add(enrollment);
            }
        }

        return results;
    }


    public void dropCourse(String studentId, String courseCode) {

        for (Enrollment enrollment : enrollments) {

            if (enrollment.getStudent().getUserId()
                    .equalsIgnoreCase(studentId)
                    && enrollment.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode)
                    && enrollment.getStatus().equalsIgnoreCase("Enrolled")) {

                enrollment.setStatus("Dropped");
                return;
            }
        }

        throw new IllegalArgumentException("Active enrollment not found");
    }
}

