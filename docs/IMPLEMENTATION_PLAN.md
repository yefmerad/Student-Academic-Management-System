# SAMS Milestone 1 – Implementation Plan

## Student Management contract

Use the existing `sams.model.Student` class. The agreed initial collection is `ArrayList<Student>`.

Required operations:

- Add a student; reject null records and duplicate `userId` and `userName`.
- Find by ID; return `null` when absent.
- Return all students without exposing the service's mutable internal list.
- Update an existing record without changing its ID.
- Delete by ID and report whether deletion occurred.
- Search by name and program using case-insensitive partial matching.

Suggested signatures (the team should agree before implementation):

```java
void addStudent(Student student);
Student getStudentById(String id);
List<Student> getAllStudents();
boolean updateStudent(String id, Student replacement);
boolean deleteStudent(String id);
List<Student> searchByName(String name);
List<Student> searchByProgram(String program);
```

## Course Management contract

Review `Course.java` first. Agree which fields identify a course and how instructor assignment and prerequisites will be represented. Implement add, find, list, update, delete, and search operations with duplicate course-code protection.

## Authentication contract

Use the existing `User`, `Administrator`, `Instructor`, and `Student` hierarchy. Agree on credential handling and role-specific authorization. Do not expose a password getter or store plaintext credentials in persistent files. Discuss secure password handling with the instructor before implementation.

## Persistence contract

Define which records are saved, the file format, error handling, and how data is loaded at startup. Test that saved records can be restored in a new application run. Avoid serializing passwords in plaintext.

## GUI contract

The GUI should call service methods; business rules should remain in service/model classes rather than being duplicated in button event handlers.

## Completion evidence

For every feature, record: what a user can do, classes involved, data structure and why it was selected, test cases and outcomes, and a screenshot if the feature has a visible interface.
