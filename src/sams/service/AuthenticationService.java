package sams.service;

import java.util.ArrayList;
import java.util.List;

import sams.model.User;
import sams.storage.DataStorage;

public class AuthenticationService {

    private List<User> users;

    public AuthenticationService() {
        users = DataStorage.loadData("users.dat");

        if (users == null) {
            users = new ArrayList<>();
        }

        migratePlaintextPasswords();
    }

    /**
     * Existing accounts may still store plaintext passwords from older
     * versions. Each one is hashed once and the file is saved again.
     * Already hashed passwords are not touched.
     */
    private void migratePlaintextPasswords() {

        boolean changed = false;

        for (User user : users) {
            if (user == null) {
                continue;
            }

            try {
                if (user.migratePlaintextPassword()) {
                    changed = true;
                }
            } catch (RuntimeException exception) {
                Log.warn("Could not migrate password for user "
                        + user.getUserId() + ".");
            }
        }

        if (changed) {
            saveUsers();
        }
    }

    private void saveUsers() {
        DataStorage.saveData(users, "users.dat");
    }

    public void registerUser(User user) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User cannot be null");
        }

        for (User existingUser : users) {

            if (existingUser == null) {
                continue;
            }

            if (existingUser.getUserName().equalsIgnoreCase(
                    user.getUserName())) {
                throw new IllegalArgumentException(
                        "Username already exists");
            }

            if (existingUser.getUserId().equalsIgnoreCase(
                    user.getUserId())) {
                throw new IllegalArgumentException(
                        "User ID already exists");
            }
        }

        users.add(user);
        saveUsers();
    }

    /**
     * Removes a user account. Used to roll back an account that was saved
     * before its profile could be created.
     */
    public void removeUser(String userId) {

        if (userId == null || userId.trim().isEmpty()) {
            return;
        }

        boolean removed = users.removeIf(existing ->
                existing != null
                        && existing.getUserId().equalsIgnoreCase(userId.trim()));

        if (removed) {
            saveUsers();
        }
    }

    public User authenticate(String userName, String password) {

        if (userName == null || userName.trim().isEmpty()
                || password == null) {
            return null;
        }

        for (User user : users) {

            if (user != null
                    && user.getUserName().equalsIgnoreCase(
                            userName.trim())
                    && user.verifyPassword(password)) {

                // Upgrade a legacy plaintext password after a successful login.
                if (user.migratePlaintextPassword()) {
                    saveUsers();
                }

                return user;
            }
        }

        return null;
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(users);
    }

    public User getUserById(String userId) {

        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }

        for (User user : users) {

            if (user != null
                    && user.getUserId().equalsIgnoreCase(
                            userId.trim())) {
                return user;
            }
        }

        return null;
    }

    public void logout() {
        // Session handling will be added in a later development phase.
    }
}
