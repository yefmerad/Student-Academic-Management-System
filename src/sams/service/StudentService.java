package sams.service;

import java.util.ArrayList;
import java.util.List;

import sams.model.Student;
import sams.storage.DataStorage;

public class StudentService {

    private List<Student> students;

    public StudentService() {
        students = DataStorage.loadData("students.dat");

        if (students == null) {
            students = new ArrayList<>();
        }
    }

    private void saveStudents() {
        DataStorage.saveData(students, "students.dat");
    }

    public void addStudent(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Student cannot be null");
        }

        if (getStudentById(student.getUserId()) != null) {
            throw new IllegalArgumentException("Student ID already exists");
        }

        for (Student existingStudent : students) {
            if (existingStudent != null
                    && existingStudent.getUserName() != null
                    && existingStudent.getUserName().equalsIgnoreCase(student.getUserName())) {
                throw new IllegalArgumentException("Username already exists");
            }
        }

        students.add(student);
        saveStudents();
    }

    public List<Student> getAllStudents() {
        return new ArrayList<>(students);
    }

    public Student getStudentById(String studentId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            return null;
        }

        for (Student student : students) {
            if (student != null && student.getUserId().equalsIgnoreCase(studentId.trim())) {
                return student;
            }
        }

        return null;
    }

    public List<Student> searchStudentByName(String name) {
        List<Student> results = new ArrayList<>();

        if (name == null || name.trim().isEmpty()) {
            return results;
        }

        String searchName = name.trim().toLowerCase();

        for (Student student : students) {
            if (student != null && student.getFullName().toLowerCase().contains(searchName)) {
                results.add(student);
            }
        }

        return results;
    }

    public List<Student> searchByProgram(String program) {
        List<Student> results = new ArrayList<>();

        if (program == null || program.trim().isEmpty()) {
            return results;
        }

        String searchProgram = program.trim();

        for (Student student : students) {
            if (student != null
                    && student.getProgram() != null
                    && student.getProgram().equalsIgnoreCase(searchProgram)) {
                results.add(student);
            }
        }

        return results;
    }

    public void updateStudent(Student updatedStudent) {
        if (updatedStudent == null) {
            throw new IllegalArgumentException("Student cannot be null");
        }

        for (int i = 0; i < students.size(); i++) {
            Student existingStudent = students.get(i);

            if (existingStudent != null
                    && existingStudent.getUserId().equalsIgnoreCase(updatedStudent.getUserId())) {

                for (Student other : students) {
                    if (other != null
                            && other != existingStudent
                            && other.getUserName() != null
                            && other.getUserName().equalsIgnoreCase(updatedStudent.getUserName())) {
                        throw new IllegalArgumentException("Username already exists");
                    }
                }

                students.set(i, updatedStudent);
                saveStudents();
                return;
            }
        }

        throw new IllegalArgumentException("Student not found");
    }

    public void deleteStudent(String studentId) {
        Student student = getStudentById(studentId);

        if (student == null) {
            throw new IllegalArgumentException("Student not found");
        }

        students.remove(student);
        saveStudents();
    }
}