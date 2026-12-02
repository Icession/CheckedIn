package edu.cit.checkedin.attendance.dto;

import java.time.LocalDateTime;

import edu.cit.checkedin.attendance.AttendanceRecord;
import edu.cit.checkedin.attendance.AttendanceStatus;
import edu.cit.checkedin.enrollment.EnrollmentStatus;

/**
 * One student in a meeting (FR-037 – FR-045).
 *
 * @param dropped   the student is DROPPED: shown greyed out (FR-045), still editable to correct past records
 * @param updatedBy the professor who made the latest change, or null if nobody changed it (FR-042)
 */
public record RecordResponse(Long enrollmentId, String studentNumber, String lastName, String firstName,
                             AttendanceStatus status, boolean dropped, String updatedBy, LocalDateTime updatedAt) {

    public static RecordResponse from(AttendanceRecord record) {
        var enrollment = record.getEnrollment();
        var editor = record.getUpdatedBy();
        return new RecordResponse(enrollment.getEnrollmentId(), enrollment.getStudentNumber(), enrollment.getLastName(),
                enrollment.getFirstName(), record.getStatus(), enrollment.getStatus() == EnrollmentStatus.DROPPED,
                editor == null ? null : editor.getFirstName() + " " + editor.getLastName(), record.getUpdatedAt());
    }
}
