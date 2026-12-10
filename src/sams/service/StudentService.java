package sams.service;

import java.util.*;
import sams.model.Student;

public class StudentService {

    private List<Student> students;

    public StudentService(){
        students = new ArrayList<>();
    }

    public void addStudent(Student student){
        if(student == null){
            throw new IllegalArgumentException("Student cannot be null");
        }

        for(Student existingStudent : students){
            if(existingStudent.getUserId().equalsIgnoreCase(student.getUserId())){
                throw new IllegalArgumentException("Student ID already exists");
            }
        }
        students.add(student);
    }

    public List<Student> getAllStudents(){
        return new ArrayList<>(students);
    }
    public Student getStudentById(String studentId){
        if(studentId == null || studentId.trim().isEmpty()){
            return null;
        }

        for(Student student : students){
            if(student.getUserId().equalsIgnoreCase(studentId)){
                return student;
            }
        }
        return null;
    }
    public List<Student> searchStudentByName(String name){

        List<Student> results = new ArrayList<>();

        if(name == null || name.trim().isEmpty()){
            return results;
        }

        for(Student student : students){
            if(student.getFullName().toLowerCase().contains(name.toLowerCase())){
                results.add(student);
            }
        }
        return results;
    }
    public void updateStudent(Student updatedStudent){
        if(updatedStudent == null){
            throw new IllegalArgumentException("Student cannot be null");
        }

        for(int i = 0; i < students.size(); i++){
            if(students.get(i).getUserId().equalsIgnoreCase(updatedStudent.getUserId())){
                students.set(i, updatedStudent);
                return;
            }
        }
        throw new IllegalArgumentException("Student not found");
    }
    public void deleteStudent(String studentId){

        Student student = getStudentById(studentId);

        if(student == null){
            throw new IllegalArgumentException("Student not found");
        }
        students.remove(student);
    }
}
