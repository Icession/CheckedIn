package edu.cit.checkedin.attendance.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** FR-041: "Save Attendance" sends every status of the meeting at once, and whether it is "No Class" (FR-044). */
public record SaveAttendanceRequest(boolean noClass,
                                    @NotNull @Size(max = 1000) List<@Valid RecordChange> records) {
}
