package sams.model;

public abstract class User {
    private String userId;
    private String userName;
    private String password;
    private String fullName;

    public User(String userId, String userName, String password, String fullName){

        setUserId(userId);
        setUserName(userName);
        setPassword(password);
        setFullName(fullName);

    }

    public String getUserId(){
        return userId;
    }
    public String getUserName(){
        return userName;
    }
    public String getFullName(){
        return fullName;
    }

    public void setUserId(String userId){
        if(userId == null || userId.trim().isEmpty()){
            throw new IllegalArgumentException("User ID cannot be empty");
        }
        this.userId = userId;
    }
    public void setUserName(String userName){
        if(userName == null || userName.trim().isEmpty()){
            throw new IllegalArgumentException("Username cannot be empty");
        }
        this.userName = userName;
    }
    public void setPassword(String password){
        if(password == null || password.isEmpty()){
            throw new IllegalArgumentException("Password cannot be empty");
        }
        this.password = password;
    }
    public void setFullName(String fullName){
        if(fullName == null || fullName.trim().isEmpty()){
             throw new IllegalArgumentException("Fullname cannot be empty");
        }
        this.fullName = fullName;
    }
}
