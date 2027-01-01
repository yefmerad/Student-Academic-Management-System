package sams.model;

import java.time.LocalDate;

public class Project extends Assessment {

    private static final long serialVersionUID = -5088440844584335457L;

    private String projectType;
    private int groupSize;
    private boolean presentationRequired;

    public Project(String assessmentId, String title, Course course, double totalMarks, double weight, LocalDate dueDate, String projectType, int groupSize, boolean presentationRequired){

        super(assessmentId, title, course, totalMarks, weight, dueDate);

        setProjectType(projectType);
        setGroupSize(groupSize);
        setPresentationRequired(presentationRequired);


    }

    public String getProjectType(){
        return projectType;
    }
    public int getGroupSize(){
        return groupSize;
    }
    public boolean isPresentationRequired(){
        return presentationRequired;
    }

    public void setProjectType(String projectType){
        if(projectType == null || projectType.trim().isEmpty()){
            throw new IllegalArgumentException("Project type cannot be empty");
        }
        this.projectType = projectType;
    }
    public void setGroupSize(int groupSize){
        if(groupSize <= 0){
            throw new IllegalArgumentException("Group size must be positive");
        }
        this.groupSize = groupSize;
    }
    public void setPresentationRequired(boolean presentationRequired){
        this.presentationRequired = presentationRequired;
    }
}
