package edu.cit.checkedin.attendance.dto;

import edu.cit.checkedin.attendance.AbsenceCalculator;
import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.enrollment.EnrollmentStatus;

/** FR-051: one student on the At Risk list (12 or more absence hours). */
public record AtRiskStudentResponse(Long enrollmentId, String studentNumber, String lastName, String firstName,
                                    double absenceHours, EnrollmentStatus status) {

    public static AtRiskStudentResponse of(Enrollment enrollment, AbsenceCalculator.Result result) {
        return new AtRiskStudentResponse(enrollment.getEnrollmentId(), enrollment.getStudentNumber(),
                enrollment.getLastName(), enrollment.getFirstName(), result.absenceHours(), enrollment.getStatus());
    }
}
