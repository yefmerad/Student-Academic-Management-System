
package sams.test;

import sams.model.Student;
import sams.service.StudentService;

public class StudentServiceTest {

    public static void main(String[] args) {

        StudentService service = new StudentService();

        Student student1 = new Student(
            "ST001", "ephrem", "pass123",
            "Ephrem Adisu", "ephrem@gmail.com",
            "0911000000", "Artificial Intelligence", 2, "Active"
        );

        Student student2 = new Student(
            "ST002", "bereket", "pass456",
            "Bereket Girma", "bereket@gmail.com",
            "0922000000", "Software Engineering", 2, "Active"
        );

        service.addStudent(student1);
        service.addStudent(student2);

        // Test 1: Duplicate student ID
        try {
            Student duplicate = new Student(
                "ST001", "anotherUser", "pass789",
                "Another Student", "another@gmail.com",
                "0933000000", "Computer Science", 1, "Active"
            );

            service.addStudent(duplicate);
            System.out.println("FAIL: Duplicate ID accepted");

        } catch (IllegalArgumentException e) {
            System.out.println("PASS: Duplicate ID rejected");
        }

        // Test 2: Duplicate username
        try {
            Student duplicate = new Student(
                "ST003", "ephrem", "pass789",
                "Another Student", "another@gmail.com",
                "0933000000", "Computer Science", 1, "Active"
            );

            service.addStudent(duplicate);
            System.out.println("FAIL: Duplicate username accepted");

        } catch (IllegalArgumentException e) {
            System.out.println("PASS: Duplicate username rejected");
        }

        // Test 3: Search for nonexistent student
        Student missing = service.getStudentById("ST999");

        if (missing == null) {
            System.out.println("PASS: Missing student returns null");
        } else {
            System.out.println("FAIL: Unexpected student found");
        }

        // Test 4: Delete nonexistent student
        if (!service.deleteStudent("ST999")) {
            System.out.println("PASS: Missing student cannot be deleted");
        } else {
            System.out.println("FAIL: Unexpected deletion");
        }

        // Test 5: Invalid academic year
        try {
            new Student(
                "ST004", "testuser", "pass123",
                "Test Student", "test@gmail.com",
                "0944000000", "AI", 0, "Active"
            );

            System.out.println("FAIL: Invalid academic year accepted");

        } catch (IllegalArgumentException e) {
            System.out.println("PASS: Invalid academic year rejected");
        }

        // Test 6: Empty name search
        if (service.searchByName(" ").isEmpty()) {
            System.out.println("PASS: Empty search returns no results");
        } else {
            System.out.println("FAIL: Empty search returned results");
        }




// Test 7: Prevent updating with an existing username
try {
    Student conflictingStudent = new Student(
        "ST001", "bereket", "newpass",
        "Ephrem Adisu", "ephrem@gmail.com",
        "0911000000", "Artificial Intelligence", 2, "Active"
    );

    service.updateStudent("ST001", conflictingStudent);
    System.out.println("FAIL: Duplicate username allowed during update");

} catch (IllegalArgumentException e) {
    System.out.println("PASS: Duplicate username rejected during update");
}

// Test 8: Prevent changing student ID
try {
    Student changedIdStudent = new Student(
        "ST999", "ephrem", "newpass",
        "Ephrem Adisu", "ephrem@gmail.com",
        "0911000000", "Artificial Intelligence", 2, "Active"
    );

    service.updateStudent("ST001", changedIdStudent);
    System.out.println("FAIL: Student ID changed");

} catch (IllegalArgumentException e) {
    System.out.println("PASS: Student ID cannot be changed");
}

// Test 9: Updating nonexistent student
Student missingStudent = new Student(
    "ST999", "missing", "pass123",
    "Missing Student", "missing@gmail.com",
    "0955000000", "AI", 1, "Active"
);

if (!service.updateStudent("ST999", missingStudent)) {
    System.out.println("PASS: Missing student cannot be updated");
} else {
    System.out.println("FAIL: Unexpected update");
}

// Test 10: Protect internal student collection
java.util.ArrayList<Student> copiedStudents = service.getAllStudents();
copiedStudents.clear();

if (service.getAllStudents().size() == 2) {
    System.out.println("PASS: Internal collection is protected");
} else {
    System.out.println("FAIL: Internal collection was modified");
}

// Test 11: Reject null student
try {
    service.addStudent(null);
    System.out.println("FAIL: Null student accepted");

} catch (IllegalArgumentException e) {
    System.out.println("PASS: Null student rejected");
}

        System.out.println("\nFinal student count: " +
            service.getAllStudents().size());
    }
}
