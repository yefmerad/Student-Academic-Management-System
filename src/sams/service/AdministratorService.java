package sams.service;

import java.util.ArrayList;
import java.util.List;

import sams.model.Administrator;
import sams.storage.DataStorage;

public class AdministratorService {

    private List<Administrator> administrators;

    public AdministratorService() {
        administrators = DataStorage.loadData("administrators.dat");

        if (administrators == null) {
            administrators = new ArrayList<>();
        }

        migratePlaintextPasswords();
    }

    private void migratePlaintextPasswords() {

        boolean changed = false;

        for (Administrator administrator : administrators) {
            if (administrator == null) {
                continue;
            }

            try {
                if (administrator.migratePlaintextPassword()) {
                    changed = true;
                }
            } catch (RuntimeException exception) {
                Log.warn("Could not migrate password for administrator "
                        + administrator.getUserId() + ".");
            }
        }

        if (changed) {
            saveAdministrators();
        }
    }

    private void saveAdministrators() {
        DataStorage.saveData(administrators, "administrators.dat");
    }

    public void addAdministrator(Administrator administrator) {
        if (administrator == null) {
            throw new IllegalArgumentException("Administrator cannot be null");
        }

        for (Administrator existing : administrators) {
            if (existing.getUserId().equalsIgnoreCase(administrator.getUserId())) {
                throw new IllegalArgumentException("Administrator ID already exists");
            }
        }

        administrators.add(administrator);
        saveAdministrators();
    }

    public List<Administrator> getAllAdministrators() {
        return new ArrayList<>(administrators);
    }

    public Administrator getAdministratorById(String administratorId) {
        if (administratorId == null || administratorId.trim().isEmpty()) {
            return null;
        }

        for (Administrator administrator : administrators) {
            if (administrator.getUserId().equalsIgnoreCase(administratorId)) {
                return administrator;
            }
        }

        return null;
    }

    public void updateAdministrator(Administrator updatedAdministrator) {
        if (updatedAdministrator == null) {
            throw new IllegalArgumentException("Administrator cannot be null");
        }

        for (int i = 0; i < administrators.size(); i++) {
            if (administrators.get(i).getUserId()
                    .equalsIgnoreCase(updatedAdministrator.getUserId())) {

                administrators.set(i, updatedAdministrator);
                saveAdministrators();
                return;
            }
        }

        throw new IllegalArgumentException("Administrator not found");
    }

    public void deleteAdministrator(String administratorId) {
        Administrator administrator = getAdministratorById(administratorId);

        if (administrator == null) {
            throw new IllegalArgumentException("Administrator not found");
        }

        administrators.remove(administrator);
        saveAdministrators();
    }
}
