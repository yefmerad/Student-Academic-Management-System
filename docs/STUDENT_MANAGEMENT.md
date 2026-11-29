# Student Management Module

## Developer
Ephrem Adisu Bajira

## Overview
The Student Management module provides functionality for managing student records in the Student Academic Management System (SAMS).

## Implemented Features
1. Add new students.
2. Retrieve students using their unique student ID.
3. Retrieve all registered students.
4. Update existing student information.
5. Delete student records.
6. Search students by name.
7. Search students by academic program.

## Data Management
- Uses Java ArrayList to store student objects in memory.
- Prevents duplicate student IDs.
- Prevents duplicate usernames.
- Protects the internal collection by returning a copy.
- Prevents changing a student's unique ID during updates.

## Validation and Error Handling
- Rejects null student records.
- Handles duplicate student IDs and usernames.
- Rejects invalid academic years through model validation.
- Handles missing student records safely.
- Returns empty search results for blank queries.

## Testing
The StudentServiceTest program was used to verify the implementation.

Tests covered:
- Adding and retrieving students.
- Searching by name and program.
- Updating and deleting records.
- Duplicate ID and username prevention.
- Invalid academic year rejection.
- Missing student handling.
- Update safety.
- Internal collection protection.
- Null input rejection.

All 17 reported checks passed.

## Current Limitations
- Student records are currently stored in memory.
- Data is not yet saved permanently between program executions.
- A graphical user interface has not yet been connected to this module.
- Password management is handled separately from student profile updates.

## Future Integration
The module is designed to integrate with the authentication, persistence, course management, and graphical user interface components of SAMS.