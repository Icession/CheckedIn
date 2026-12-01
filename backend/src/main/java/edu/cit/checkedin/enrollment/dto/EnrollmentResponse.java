package edu.cit.checkedin.enrollment.dto;

import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.enrollment.EnrollmentStatus;

/**
 * One student on a class list, as the section page shows it (FR-024 – FR-028).
 *
 * @param linked       a student account with this student ID exists (FR-006)
 * @param nameMismatch that account has a different last name: the professor should check it (FR-007)
 */
public record EnrollmentResponse(Long enrollmentId, String studentNumber, String lastName, String firstName,
                                 EnrollmentStatus status, boolean linked, boolean nameMismatch) {

    public static EnrollmentResponse from(Enrollment enrollment) {
        return new EnrollmentResponse(enrollment.getEnrollmentId(), enrollment.getStudentNumber(),
                enrollment.getLastName(), enrollment.getFirstName(), enrollment.getStatus(),
                enrollment.getStudent() != null, enrollment.isNameMismatch());
    }
}
