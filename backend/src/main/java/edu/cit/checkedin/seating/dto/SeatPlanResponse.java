package edu.cit.checkedin.seating.dto;

import java.util.List;

/**
 * A session's seat plan (FR-030 – FR-034): the room grid in stored order (row 0 = front row; the page turns it
 * around for the teacher's view) with the student on each seat, and the active students without a seat.
 */
public record SeatPlanResponse(Long sessionId, String roomName, List<List<SeatPlanCell>> cells,
                               List<SeatPlanStudent> unassigned, int seatCount) {
}
