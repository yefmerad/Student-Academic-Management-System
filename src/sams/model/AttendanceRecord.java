package sams.model;

import java.io.Serializable;
import java.time.LocalDate;

public class AttendanceRecord implements Serializable{

    private static final long serialVersionUID = -930369810486703825L;

    private String attendanceId;
    private Student student;
    private Course course;
    private LocalDate attendanceDate;
    private String status;

    public AttendanceRecord(String attendanceId, Student student, Course course, LocalDate attendanceDate, String status){

        setAttendanceId(attendanceId);
        setStudent(student);
        setCourse(course);
        setAttendanceDate(attendanceDate);
        setStatus(status);

    }

    public String getAttendanceId(){
        return attendanceId;
    }
    public Student getStudent(){
        return student;
    }
    public Course getCourse(){
        return course;
    }
    public LocalDate getAttendanceDate(){
        return attendanceDate;
    }
    public String getStatus(){
        return status;
    }

    public void setAttendanceId(String attendanceId){
        if(attendanceId == null || attendanceId.trim().isEmpty()){
            throw new IllegalArgumentException("Attendance ID cannot be empty");
        }
        this.attendanceId = attendanceId;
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
    public void setAttendanceDate(LocalDate attendanceDate){
        if(attendanceDate == null){
            throw new IllegalArgumentException("Attendance date cannot be null");
        }
        this.attendanceDate = attendanceDate;
    }
    public void setStatus(String status){
        if(status == null || !(status.equalsIgnoreCase("Present") || status.equalsIgnoreCase("Absent") || status.equalsIgnoreCase("Late"))){
            throw new IllegalArgumentException("Status must be Present, Absent, or Late");
        }
        this.status = status;
    }
}
