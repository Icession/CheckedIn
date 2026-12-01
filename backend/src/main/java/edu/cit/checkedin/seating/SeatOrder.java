package edu.cit.checkedin.seating;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import edu.cit.checkedin.layout.Seat;

/**
 * FR-031, FR-032: the order auto-arrange fills seats in, from a corner and in a direction AS THE PROFESSOR SEES THE
 * ROOM ON SCREEN. The builder shows the room from the teacher's desk, turned around (frontend utils/layoutView.js):
 * the front row (stored row 0) is at the bottom, and stored column 0 is on the screen's right. So the screen's top
 * row is the back row, and the screen's left column is the last stored column. Only seats and workstations count.
 */
public final class SeatOrder {

    /** Corners of the screen. */
    public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    /** ROWS: fill a whole screen row before the next one; COLUMNS: a whole screen column first. */
    public enum Direction { ROWS, COLUMNS }

    private SeatOrder() {
    }

    /** The usable seats in filling order. rowCount and columnCount are the layout's size. */
    public static List<Seat> order(List<Seat> seats, int rowCount, int columnCount, Corner corner, Direction direction) {
        List<Seat> usable = new ArrayList<>(seats.stream().filter(Seat::isUsable).toList());
        boolean fromTop = corner == Corner.TOP_LEFT || corner == Corner.TOP_RIGHT;
        boolean fromLeft = corner == Corner.TOP_LEFT || corner == Corner.BOTTOM_LEFT;
        // Screen position from the top left: the room is turned around 180 degrees
        Comparator<Seat> screenRow = Comparator.comparingInt(seat -> rowCount - 1 - seat.getRowIndex());
        Comparator<Seat> screenColumn = Comparator.comparingInt(seat -> columnCount - 1 - seat.getColumnIndex());
        if (!fromTop) {
            screenRow = screenRow.reversed();
        }
        if (!fromLeft) {
            screenColumn = screenColumn.reversed();
        }
        usable.sort(direction == Direction.ROWS ? screenRow.thenComparing(screenColumn) : screenColumn.thenComparing(screenRow));
        return usable;
    }
}
