package sams.model;

import java.util.*;

public class Transcript {

    private Student student;
    private List<GradeRecord> gradeRecords;

    public Transcript(Student student){

        setStudent(student);
        this.gradeRecords = new ArrayList<>();
    }

    public Student getStudent(){
        return student;
    }
    public List<GradeRecord> getGradeRecords(){
        return gradeRecords;
    }

    public void setStudent(Student student){
        if(student == null){
            throw new IllegalArgumentException("Student cannot be null");
        }
        this.student = student;
    }
    public void addGradeRecord(GradeRecord gradeRecord){
        if(gradeRecord == null){
            throw new IllegalArgumentException("Grade record cannot be null");
        }
        if(!gradeRecord.getStudent().getUserId().equals(student.getUserId())){
            throw new IllegalArgumentException("Grade record belongs to another student");
        }
        gradeRecords.add(gradeRecord);
    }
    public int getTotalCreditHours(){

        Set<Course> courses = new HashSet<>();

        for(GradeRecord record : gradeRecords){
            courses.add(record.getAssessment().getCourse());
        }

        int totalCredits = 0;
        
        for(Course course : courses){
            totalCredits += course.getCreditHours();
        }
        return totalCredits;
    }
}
