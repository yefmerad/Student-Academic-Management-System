
package sams.service;

import sams.model.Student;
import java.util.ArrayList;

public class StudentService {

    private ArrayList<Student> students;

    public StudentService() {
        students = new ArrayList<>();
    }

    // Add a student
    public void addStudent(Student student) {

        if (student == null) {
            throw new IllegalArgumentException("Student cannot be null");
        }

        if (getStudentById(student.getUserId()) != null) {
            throw new IllegalArgumentException("Student ID already exists");
        }

        for (Student existingStudent : students) {
            if (existingStudent.getUserName()
                    .equalsIgnoreCase(student.getUserName())) {
                throw new IllegalArgumentException("Username already exists");
            }
        }

        students.add(student);
    }

    // Find student by ID
    public Student getStudentById(String studentId) {

        if (studentId == null) {
            return null;
        }

        for (Student student : students) {
            if (student.getUserId().equalsIgnoreCase(studentId.trim())) {
                return student;
            }
        }

        return null;
    }

    // Get all students
    public ArrayList<Student> getAllStudents() {
        return new ArrayList<>(students);
    }

    // Update student information
    public boolean updateStudent(String studentId, Student updatedStudent) {

        if (studentId == null || updatedStudent == null) {
            throw new IllegalArgumentException("Invalid student information");
        }

        Student existingStudent = getStudentById(studentId);

        if (existingStudent == null) {
            return false;
        }

        if (!existingStudent.getUserId()
                .equalsIgnoreCase(updatedStudent.getUserId())) {
            throw new IllegalArgumentException("Student ID cannot be changed");
        }

        for (Student student : students) {
            if (student != existingStudent &&
                    student.getUserName().equalsIgnoreCase(
                            updatedStudent.getUserName())) {
                throw new IllegalArgumentException("Username already exists");
            }
        }

        existingStudent.setUserName(updatedStudent.getUserName());
        existingStudent.setFullName(updatedStudent.getFullName());
        existingStudent.setEmail(updatedStudent.getEmail());
        existingStudent.setPhoneNumber(updatedStudent.getPhoneNumber());
        existingStudent.setProgram(updatedStudent.getProgram());
        existingStudent.setAcademicYear(updatedStudent.getAcademicYear());
        existingStudent.setStatus(updatedStudent.getStatus());

        return true;
    }

    // Delete student
    public boolean deleteStudent(String studentId) {

        Student student = getStudentById(studentId);

        if (student == null) {
            return false;
        }

        students.remove(student);
        return true;
    }

    // Search students by name
    public ArrayList<Student> searchByName(String name) {

        ArrayList<Student> results = new ArrayList<>();

        if (name == null || name.trim().isEmpty()) {
            return results;
        }

        for (Student student : students) {
            if (student.getFullName().toLowerCase()
                    .contains(name.trim().toLowerCase())) {
                results.add(student);
            }
        }

        return results;
    }

    // Search students by program
    public ArrayList<Student> searchByProgram(String program) {

        ArrayList<Student> results = new ArrayList<>();

        if (program == null || program.trim().isEmpty()) {
            return results;
        }

        for (Student student : students) {
            if (student.getProgram().equalsIgnoreCase(program.trim())) {
                results.add(student);
            }
        }

        return results;
    }
}
