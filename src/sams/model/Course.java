package sams.model;

import java.io.Serializable;

public class Course implements Serializable{

    private static final long serialVersionUID = 3596520749515205965L;

    private String courseCode;
    private String courseName;
    private int creditHours;
    private String description;
    private int capacity;

    public Course(String courseCode, String courseName, int creditHours, String description, int capacity){

        setCourseCode(courseCode);
        setCourseName(courseName);
        setCreditHours(creditHours);
        setDescription(description);
        setCapacity(capacity);

    }

    public String getCourseCode(){
        return courseCode;
    }
    public String getCourseName(){
        return courseName;
    }
    public int getCreditHours(){
        return creditHours;
    }
    public String getDescription(){
        return description;
    }
    public int getCapacity(){
        return capacity;
    }

    public void setCourseCode(String courseCode){
        if(courseCode == null || courseCode.trim().isEmpty()){
            throw new IllegalArgumentException("Course Code cannot be empty");
        }
        this.courseCode = courseCode;
    }
    public void setCourseName(String courseName){
        if(courseName == null || courseName.trim().isEmpty()){
            throw new IllegalArgumentException("Course Name cannot be empty");
        }
        this.courseName = courseName;
    }
    public void setCreditHours(int creditHours){
        if(creditHours <= 0){
            throw new IllegalArgumentException("Credit hours must be positive");
        }
        this.creditHours = creditHours;
    }
    public void setDescription(String description){
        this.description = description;
    }
    public void setCapacity(int capacity){
        if(capacity <= 0){
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
    }
}
