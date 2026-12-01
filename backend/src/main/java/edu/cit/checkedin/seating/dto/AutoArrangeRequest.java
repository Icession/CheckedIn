package edu.cit.checkedin.seating.dto;

import jakarta.validation.constraints.NotNull;

import edu.cit.checkedin.seating.SeatOrder;

/** FR-031, FR-032: where auto-arrange starts (a corner of the screen) and which way it fills. */
public record AutoArrangeRequest(
        @NotNull(message = "Please choose the corner to start from.") SeatOrder.Corner corner,
        @NotNull(message = "Please choose row by row or column by column.") SeatOrder.Direction direction) {
}
