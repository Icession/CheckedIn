package edu.cit.checkedin.student.dto;

import java.util.List;

import edu.cit.checkedin.enrollment.EnrollmentStatus;

/**
 * FR-059 – FR-061: one class of the student: subject, section, professor, status, the meetings (newest first),
 * total lates, lates converted to absences, absence hours, and hours left before being dropped (never below 0).
 */
public record StudentEnrollmentResponse(Long enrollmentId, String subjectCode, String subjectTitle, String sectionCode,
                                        String professorName, EnrollmentStatus status, int lates, int latesConverted,
                                        double absenceHours, double remainingHours, List<StudentMeetingResponse> meetings) {
}
