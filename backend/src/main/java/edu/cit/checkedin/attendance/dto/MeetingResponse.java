package edu.cit.checkedin.attendance.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import edu.cit.checkedin.seating.dto.SeatPlanResponse;
import edu.cit.checkedin.section.DeliveryMode;
import edu.cit.checkedin.section.SessionType;

/**
 * A class meeting as the attendance page shows it (FR-036 – FR-045): the records by last name, and for in-person
 * and hybrid sessions the session's seat plan, so each seat shows its student's status (null for online and field).
 */
public record MeetingResponse(Long meetingId, Long sectionId, Long sessionId, String subjectCode, String sectionCode,
                              LocalDate meetingDate, SessionType sessionType, DeliveryMode deliveryMode,
                              LocalTime startTime, LocalTime endTime, boolean archived, boolean noClass,
                              List<RecordResponse> records, SeatPlanResponse seatPlan) {
}
