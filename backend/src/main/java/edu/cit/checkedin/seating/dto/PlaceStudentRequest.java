package edu.cit.checkedin.seating.dto;

import jakarta.validation.constraints.NotNull;

/** FR-030, FR-034: the student to put on a seat (moved there, or swapped with the student already on it). */
public record PlaceStudentRequest(@NotNull(message = "Please choose a student.") Long enrollmentId) {
}
