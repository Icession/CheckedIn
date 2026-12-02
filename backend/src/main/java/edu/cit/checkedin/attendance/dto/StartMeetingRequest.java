package edu.cit.checkedin.attendance.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

/** FR-036: the date of the class meeting to start (or open, if it already exists). */
public record StartMeetingRequest(@NotNull(message = "Please choose the date of the class.") LocalDate date) {
}
