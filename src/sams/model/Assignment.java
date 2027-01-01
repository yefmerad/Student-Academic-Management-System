package sams.model;

import java.time.LocalDate;

public class Assignment extends Assessment {

    private static final long serialVersionUID = -3146647978429165477L;

    private String submissionFormat;
    private boolean lateSubmissionAllowed;

    public Assignment(String assessmentId, String title, Course course, double totalMarks, double weight, LocalDate dueDate, String submissionFormat, boolean lateSubmissionAllowed){

        super(assessmentId, title, course, totalMarks, weight, dueDate);

        setSubmissionFormat(submissionFormat);
        setLateSubmissionAllowed(lateSubmissionAllowed);


    }

    public String getSubmissionFormat(){
        return submissionFormat;
    }
    public boolean isLateSubmissionAllowed(){
        return lateSubmissionAllowed;
    }

    public void setSubmissionFormat(String submissionFormat){
        if(submissionFormat == null || submissionFormat.trim().isEmpty()){
            throw new IllegalArgumentException("Submission format cannot be empty");
        }
        this.submissionFormat = submissionFormat;
    }
    public void setLateSubmissionAllowed(boolean lateSubmissionAllowed){
        this.lateSubmissionAllowed = lateSubmissionAllowed;
    }
}
