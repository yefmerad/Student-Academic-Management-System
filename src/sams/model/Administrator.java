package sams.model;

public class Administrator extends User {

    private static final long serialVersionUID = -5880340632353809182L;

    private String email;
    private String phoneNumber;

    public Administrator(String userId, String userName, String password, String fullName, String email, String phoneNumber){

        super(userId, userName, password, fullName);
        setEmail(email);
        setPhoneNumber(phoneNumber);

    }

    public String getEmail(){
        return email;
    }
    public String getPhoneNumber(){
        return phoneNumber;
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
}
