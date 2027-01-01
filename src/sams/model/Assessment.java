package sams.model;

import java.io.Serializable;
import java.time.LocalDate;

public abstract class Assessment implements Serializable{

    private static final long serialVersionUID = 610935991044560763L;

    private String assessmentId;
    private String title;
    private Course course;
    private double totalMarks;
    private double weight;
    private LocalDate dueDate;

    public Assessment(String assessmentId, String title, Course course, double totalMarks, double weight, LocalDate dueDate){

        setAssessmentId(assessmentId);
        setTitle(title);
        setCourse(course);
        setTotalMarks(totalMarks);
        setWeight(weight);
        setDueDate(dueDate);

    }

    public String getAssessmentId(){
        return assessmentId;
    }
    public String getTitle(){
        return title;
    }
    public Course getCourse(){
        return course;
    }
    public double getTotalMarks(){
        return totalMarks;
    }
    public double getWeight(){
        return weight;
    }
    public LocalDate getDueDate(){
        return dueDate;
    }

    public void setAssessmentId(String assessmentId){
        if(assessmentId == null || assessmentId.trim().isEmpty()){
            throw new IllegalArgumentException("Assessment ID cannot be empty");
        }
        this.assessmentId = assessmentId;
    }
    public void setTitle(String title){
        if(title == null || title.trim().isEmpty()){
            throw new IllegalArgumentException(" Assessment title cannot be empty");
        }
        this.title = title;
    }
    public void setCourse(Course course){
        if(course == null){
            throw new IllegalArgumentException("Course cannot be null");
        }
        this.course = course;
    }
    public void setTotalMarks(double totalMarks){
        if(totalMarks <= 0){
            throw new IllegalArgumentException("Total mark must be positive");
        }
        this.totalMarks = totalMarks;
    }
    public void setWeight(double weight){
        if(weight <= 0 || weight > 100){
            throw new IllegalArgumentException("Weight must be between 0 and 100");
        }
        this.weight = weight;
    }
    public void setDueDate(LocalDate dueDate){
        if(dueDate == null){
            throw new IllegalArgumentException("Due date cannot be null");
        }
        this.dueDate = dueDate;
    }
}
