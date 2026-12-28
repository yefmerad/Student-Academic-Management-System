package sams.model;

public class Student extends User {

    private static final long serialVersionUID = -1845435632764355912L;

    private String email;
    private String phoneNumber;
    private String program;
    private int academicYear;
    private String status;

    public Student(String userId, String userName, String password, String fullName, String email, String phoneNumber, String program, int academicYear, String status){

        super(userId, userName, password, fullName);
        
        setEmail(email);
        setPhoneNumber(phoneNumber);
        setProgram(program);
        setAcademicYear(academicYear);
        setStatus(status);

    }

    public String getEmail(){
        return email;
    }
    public String getPhoneNumber(){
        return phoneNumber;
    }
    public String getProgram(){
        return program;
    }
    public int getAcademicYear(){
        return academicYear;
    }
    public String getStatus(){
        return status;
    }

    public void setEmail(String email){
        if(email == null || email.trim().isEmpty()){
            throw new IllegalArgumentException("Email cannot be empty");
        }
        this.email = email;
    }
    public void setPhoneNumber(String phoneNumber){
        this.phoneNumber = phoneNumber;
    }
    public void setProgram(String program){
        if(program == null || program.trim().isEmpty()){
            throw new IllegalArgumentException("Program cannot be empty");
        }
        this.program = program;
    }
    public void setAcademicYear(int acadamicYear){
        if(acadamicYear < 1){
            throw new IllegalArgumentException("Invalid academic Year");
        }
        this.academicYear = acadamicYear;
    }
    public void setStatus(String status){
        if(status == null || status.trim().isEmpty()){
            throw new IllegalArgumentException("Status cannot be empty");
        }
        this.status = status;
    }
}
