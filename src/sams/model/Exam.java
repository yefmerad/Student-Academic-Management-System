package sams.model;

import java.time.LocalDate;

public class Exam extends Assessment{

    private static final long serialVersionUID = -6164149034406838061L;

    private String examType;
    private int durationMinutes;
    private String examLocation;

    public Exam(String assessmentId, String title, Course course, double totalMarks, double weight, LocalDate dueDate, String examType, int durationMinutes, String examLocation){

        super(assessmentId, title, course, totalMarks, weight, dueDate);
        
        setExamType(examType);
        setDurationMinutes(durationMinutes);
        setExamLocation(examLocation);

    }

    public String getExamType(){
        return examType;
    }
    public int getDurationMinutes(){
        return durationMinutes;
    }
    public String getExamLocation(){
        return examLocation;
    }

    public void setExamType(String examType){
        if(examType == null || examType.trim().isEmpty()){
            throw new IllegalArgumentException("Exam type cannot be empty");
        }
        this.examType = examType;
    }
    public void setDurationMinutes(int durationMinutes){
        if(durationMinutes <= 0){
            throw new IllegalArgumentException("Duration minutes must be positive");
        }
        this.durationMinutes = durationMinutes;
    }
    public void setExamLocation(String examLocation){
        if(examLocation == null || examLocation.trim().isEmpty()){
            throw new IllegalArgumentException("Exam Location cannot be empty");
        }
        this.examLocation = examLocation;
    }
}
