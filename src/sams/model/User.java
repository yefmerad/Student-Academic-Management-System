package sams.model;

import java.io.Serializable;

import sams.security.PasswordHasher;

public abstract class User implements Serializable {

    private static final long serialVersionUID = 2399922013770050983L;

    private String userId;
    private String userName;
    private String password;
    private String fullName;

    public User(String userId, String userName,
                String password, String fullName) {

        setUserId(userId);
        setUserName(userName);
        setPassword(password);
        setFullName(fullName);
    }

    public String getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getFullName() {
        return fullName;
    }

    public boolean verifyPassword(String password) {
        if (password == null || this.password == null) {
            return false;
        }

        return PasswordHasher.verify(password, this.password);
    }

    /**
     * True when the stored password is a salted hash.
     */
    public boolean isPasswordHashed() {
        return PasswordHasher.isHashed(this.password);
    }

    /**
     * Replaces a legacy plaintext password with a salted hash.
     * Already hashed values are left unchanged.
     *
     * @return true when the stored value was changed.
     */
    public boolean migratePlaintextPassword() {

        if (this.password == null || isPasswordHashed()) {
            return false;
        }

        if (this.password.isEmpty()) {
            return false;
        }

        this.password = PasswordHasher.hash(this.password);
        return true;
    }

    public void setUserId(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "User ID cannot be empty");
        }

        this.userId = userId.trim();
    }

    public void setUserName(String userName) {
        if (userName == null || userName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty");
        }

        this.userName = userName.trim();
    }

    public void setPassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException(
                    "Password cannot be empty");
        }

        if (PasswordHasher.isHashed(password)) {
            this.password = password;
        } else {
            this.password = PasswordHasher.hash(password);
        }
    }

    public void setFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Full name cannot be empty");
        }

        this.fullName = fullName.trim();
    }
}
