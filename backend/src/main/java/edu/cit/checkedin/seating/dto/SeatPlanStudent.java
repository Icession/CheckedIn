package edu.cit.checkedin.seating.dto;

import edu.cit.checkedin.enrollment.Enrollment;

/** A student as the seat plan shows them (FR-034: seat number, student ID and last name on the seat). */
public record SeatPlanStudent(Long enrollmentId, String studentNumber, String lastName, String firstName) {

    public static SeatPlanStudent from(Enrollment enrollment) {
        return new SeatPlanStudent(enrollment.getEnrollmentId(), enrollment.getStudentNumber(),
                enrollment.getLastName(), enrollment.getFirstName());
    }
}
