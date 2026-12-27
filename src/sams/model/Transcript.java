package sams.model;

import java.io.Serializable;
import java.util.*;

public class Transcript implements Serializable{

    private static final long serialVersionUID = 931798330824370894L;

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
        for(GradeRecord existing : gradeRecords){
            if(existing.getAssessment() != null
                    && gradeRecord.getAssessment() != null
                    && existing.getAssessment().getAssessmentId()
                            .equalsIgnoreCase(gradeRecord.getAssessment().getAssessmentId())){
                throw new IllegalArgumentException("Duplicate grade record for this assessment");
            }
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
