package edu.cit.checkedin.attendance.dto;

import jakarta.validation.constraints.NotNull;

import edu.cit.checkedin.attendance.AttendanceStatus;

/** One student's status in a saved meeting (FR-041). */
public record RecordChange(@NotNull Long enrollmentId,
                           @NotNull(message = "Every student needs a status.") AttendanceStatus status) {
}
