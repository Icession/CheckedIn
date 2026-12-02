package edu.cit.checkedin.seating;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.layout.RoomLayout;
import edu.cit.checkedin.layout.Seat;
import edu.cit.checkedin.seating.dto.SeatPlanCell;
import edu.cit.checkedin.seating.dto.SeatPlanResponse;
import edu.cit.checkedin.seating.dto.SeatPlanStudent;
import edu.cit.checkedin.section.ClassSession;

/** Builds the seat plan the page shows (FR-034): the room grid with each seat's student, and who is unassigned. */
final class SeatPlanView {

    private SeatPlanView() {
    }

    static SeatPlanResponse of(ClassSession session, List<SeatAssignment> assignments, List<Enrollment> activeStudents) {
        RoomLayout layout = session.getLayout();
        Map<Long, Enrollment> studentOnSeat = new HashMap<>();
        Set<Long> seated = new HashSet<>();
        for (SeatAssignment assignment : assignments) {
            studentOnSeat.put(assignment.getSeat().getSeatId(), assignment.getEnrollment());
            seated.add(assignment.getEnrollment().getEnrollmentId());
        }
        List<List<SeatPlanCell>> grid = new ArrayList<>();
        for (int row = 0; row < layout.getRowCount(); row++) {
            List<SeatPlanCell> cells = new ArrayList<>();
            for (int column = 0; column < layout.getColumnCount(); column++) {
                Seat seat = layout.findSeat(row, column).orElseThrow();
                Enrollment student = studentOnSeat.get(seat.getSeatId());
                cells.add(new SeatPlanCell(seat.getSeatId(), seat.getCellType(), seat.getSeatLabel(),
                        student == null ? null : SeatPlanStudent.from(student)));
            }
            grid.add(cells);
        }
        List<SeatPlanStudent> unassigned = activeStudents.stream()
                .filter(student -> !seated.contains(student.getEnrollmentId()))
                .sorted(SeatPlanService.BY_NAME)
                .map(SeatPlanStudent::from)
                .toList();
        return new SeatPlanResponse(session.getSessionId(), layout.getRoomName(), grid, unassigned,
                layout.getUsableSeats().size());
    }
}
