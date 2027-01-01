package sams.model;

import java.io.Serializable;
import java.time.LocalDate;

public class Enrollment implements Serializable{

    private static final long serialVersionUID = 6496437458023933378L;

    private String enrollmentId;
    private Student student;
    private Course course;
    private LocalDate enrollmentDate;
    private String status;

    public Enrollment(String enrollmentId, Student student, Course course, LocalDate enrollmentDate, String status){

        setEnrollmentId(enrollmentId);
        setStudent(student);
        setCourse(course);
        setEnrollmentDate(enrollmentDate);
        setStatus(status);

    }

    public String getEnrollmentId(){
        return enrollmentId;
    }
    public Student getStudent(){
        return student;
    }
    public Course getCourse(){
        return course;
    }
    public LocalDate getEnrollmentDate(){
        return enrollmentDate;
    }
    public String getStatus(){
        return status;
    }

    public void setEnrollmentId(String enrollmentId){
        if(enrollmentId == null || enrollmentId.trim().isEmpty()){
            throw new IllegalArgumentException("Enrollment ID cannot be empty");
        }
        this.enrollmentId = enrollmentId;
    }
    public void setStudent(Student student){
        if(student == null){
            throw new IllegalArgumentException("Student cannot be null");
        }
        this.student = student;
    }
    public void setCourse(Course course){
        if(course == null){
            throw new IllegalArgumentException("Course cannot be null");
        }
        this.course = course;
    }
    public void setEnrollmentDate(LocalDate enrollmentDate){
        if(enrollmentDate == null){
            throw new IllegalArgumentException("Enrollment date cannot be null");
        }
        this.enrollmentDate = enrollmentDate;
    }
    public void setStatus(String status){
        if(status == null || status.trim().isEmpty()){
            throw new IllegalArgumentException("Status cannot be empty");
        }
        this.status = status;
    }
}
