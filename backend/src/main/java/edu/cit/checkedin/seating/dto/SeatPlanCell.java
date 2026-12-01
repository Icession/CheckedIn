package edu.cit.checkedin.seating.dto;

import edu.cit.checkedin.layout.CellType;

/** One cell of the room in a seat plan; `student` is null for an empty seat and for tables, aisles and no-chair cells. */
public record SeatPlanCell(Long seatId, CellType cellType, String seatLabel, SeatPlanStudent student) {
}
