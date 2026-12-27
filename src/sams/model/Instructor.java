package sams.model;

public class Instructor extends User {

    private static final long serialVersionUID = 6259810216928489744L;

    private String email;
    private String phoneNumber;
    private String department;
    private String specialization;

    public Instructor(String userId, String userName, String password, String fullName, String email, String phoneNumber, String department, String specialization){

        super(userId, userName, password, fullName);

        setEmail(email);
        setPhoneNumber(phoneNumber);
        setDepartment(department);
        setSpecialization(specialization);

    }

    public String getEmail(){
        return email;
    }
    public String getPhoneNumber(){
        return phoneNumber;
    }
    public String getDepartment(){
        return department;
    }
    public String getSpecialization(){
        return specialization;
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
    public void setDepartment(String department){
        if(department == null || department.trim().isEmpty()){
            throw new IllegalArgumentException("Department cannot be empty");
        }
        this.department = department;
    }
    public void setSpecialization(String specialization){
        if(specialization == null || specialization.trim().isEmpty()){
            throw new IllegalArgumentException("Specialization cannot be empty");
        }
        this.specialization = specialization;
    }
}
