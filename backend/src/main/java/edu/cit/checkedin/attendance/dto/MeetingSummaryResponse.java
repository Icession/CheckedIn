package edu.cit.checkedin.attendance.dto;

import java.time.LocalDate;

/** A meeting in the list of a session's meetings (FR-042): its date, "No Class", and the counts (FR-043). */
public record MeetingSummaryResponse(Long meetingId, LocalDate meetingDate, boolean noClass,
                                     long present, long late, long absent, long excused) {
}
