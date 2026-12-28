
package sams.service;

import java.util.ArrayList;
import java.util.List;

import sams.model.AttendanceRecord;
import sams.storage.DataStorage;

public class AttendanceService {

    private List<AttendanceRecord> attendanceRecords;

    public AttendanceService() {
        attendanceRecords = DataStorage.loadData("attendanceRecords.dat");

        if (attendanceRecords == null) {
            attendanceRecords = new ArrayList<>();
        }
    }

    private void saveAttendanceRecords() {
        DataStorage.saveData(attendanceRecords, "attendanceRecords.dat");
    }

    public void addAttendanceRecord(AttendanceRecord record) {
        validateRecord(record);

        for (AttendanceRecord existing : attendanceRecords) {
            if (existing.getAttendanceId().equalsIgnoreCase(
                    record.getAttendanceId())) {
                throw new IllegalArgumentException(
                        "Attendance ID already exists");
            }

            if (isSameStudentCourseDate(existing, record)) {
                throw new IllegalArgumentException(
                        "Attendance already recorded for this student, course, and date");
            }
        }

        attendanceRecords.add(record);
        saveAttendanceRecords();
    }

    public void updateAttendanceRecord(AttendanceRecord updatedRecord) {
        validateRecord(updatedRecord);

        for (int i = 0; i < attendanceRecords.size(); i++) {
            AttendanceRecord existing = attendanceRecords.get(i);

            if (existing.getAttendanceId().equalsIgnoreCase(
                    updatedRecord.getAttendanceId())) {

                for (AttendanceRecord other : attendanceRecords) {
                    if (!other.getAttendanceId().equalsIgnoreCase(
                            updatedRecord.getAttendanceId())
                            && isSameStudentCourseDate(other, updatedRecord)) {
                        throw new IllegalArgumentException(
                                "Attendance already exists for this student, course, and date");
                    }
                }

                attendanceRecords.set(i, updatedRecord);
                saveAttendanceRecords();
                return;
            }
        }

        throw new IllegalArgumentException("Attendance record not found");
    }

    public void deleteAttendanceRecord(String attendanceId) {
        if (attendanceId == null || attendanceId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Attendance ID cannot be empty");
        }

        boolean removed = attendanceRecords.removeIf(record ->
                record.getAttendanceId().equalsIgnoreCase(attendanceId));

        if (!removed) {
            throw new IllegalArgumentException(
                    "Attendance record not found");
        }

        saveAttendanceRecords();
    }

    public List<AttendanceRecord> getAllAttendanceRecords() {
        return new ArrayList<>(attendanceRecords);
    }

    public List<AttendanceRecord> getStudentAttendance(String studentId) {
        List<AttendanceRecord> results = new ArrayList<>();

        if (studentId == null || studentId.trim().isEmpty()) {
            return results;
        }

        for (AttendanceRecord record : attendanceRecords) {
            if (record.getStudent().getUserId()
                    .equalsIgnoreCase(studentId)) {
                results.add(record);
            }
        }

        return results;
    }

    public List<AttendanceRecord> getCourseAttendance(String courseCode) {
        List<AttendanceRecord> results = new ArrayList<>();

        if (courseCode == null || courseCode.trim().isEmpty()) {
            return results;
        }

        for (AttendanceRecord record : attendanceRecords) {
            if (record.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode)) {
                results.add(record);
            }
        }

        return results;
    }

    public double getAttendancePercentage(
            String studentId, String courseCode) {

        if (studentId == null || studentId.trim().isEmpty()
                || courseCode == null || courseCode.trim().isEmpty()) {
            return 0;
        }

        int totalClasses = 0;
        int attendedClasses = 0;

        for (AttendanceRecord record : attendanceRecords) {
            if (record.getStudent().getUserId()
                    .equalsIgnoreCase(studentId)
                    && record.getCourse().getCourseCode()
                    .equalsIgnoreCase(courseCode)) {

                totalClasses++;

                if (record.getStatus().equalsIgnoreCase("Present")
                        || record.getStatus().equalsIgnoreCase("Late")) {
                    attendedClasses++;
                }
            }
        }

        if (totalClasses == 0) {
            return 0;
        }

        return (double) attendedClasses / totalClasses * 100;
    }

    public boolean isBelowAttendanceThreshold(
            String studentId, String courseCode, double threshold) {

        if (threshold < 0 || threshold > 100) {
            throw new IllegalArgumentException(
                    "Threshold must be between 0 and 100");
        }

        return getAttendancePercentage(studentId, courseCode) < threshold;
    }

    private void validateRecord(AttendanceRecord record) {
        if (record == null) {
            throw new IllegalArgumentException(
                    "Attendance record cannot be null");
        }

        if (record.getAttendanceId() == null
                || record.getAttendanceId().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Attendance ID cannot be empty");
        }

        if (record.getStudent() == null || record.getCourse() == null) {
            throw new IllegalArgumentException(
                    "Student and course cannot be null");
        }

        if (record.getAttendanceDate() == null) {
            throw new IllegalArgumentException(
                    "Attendance date cannot be null");
        }

        String status = record.getStatus();

        if (status == null
                || !(status.equalsIgnoreCase("Present")
                || status.equalsIgnoreCase("Absent")
                || status.equalsIgnoreCase("Late"))) {
            throw new IllegalArgumentException(
                    "Status must be Present, Absent, or Late");
        }
    }

    private boolean isSameStudentCourseDate(
            AttendanceRecord first, AttendanceRecord second) {

        return first.getStudent().getUserId().equalsIgnoreCase(
                    second.getStudent().getUserId())
                && first.getCourse().getCourseCode().equalsIgnoreCase(
                    second.getCourse().getCourseCode())
                && first.getAttendanceDate().equals(
                    second.getAttendanceDate());
    }
}
