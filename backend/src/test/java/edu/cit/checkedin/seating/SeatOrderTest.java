package edu.cit.checkedin.seating;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.cit.checkedin.layout.CellType;
import edu.cit.checkedin.layout.Seat;

/**
 * Tests the auto-arrange order (FR-031 – FR-033) as the professor sees the room: turned around, so the screen's
 * top row is the back row (stored row 1 here) and the screen's left column is the last stored column (2).
 * Room: 2 rows x 3 columns, stored (row, column); the stored cell (0, 1) is an aisle.
 */
class SeatOrderTest {

    private static final List<Seat> ROOM = room();

    @Test
    void topLeftRowByRowStartsAtTheBackRowOnTheScreensLeft() {
        assertThat(order(SeatOrder.Corner.TOP_LEFT, SeatOrder.Direction.ROWS))
                .containsExactly("1,2", "1,1", "1,0", "0,2", "0,0"); // the aisle (0,1) is skipped
    }

    @Test
    void bottomLeftRowByRowStartsAtTheFrontRow() {
        assertThat(order(SeatOrder.Corner.BOTTOM_LEFT, SeatOrder.Direction.ROWS))
                .containsExactly("0,2", "0,0", "1,2", "1,1", "1,0");
    }

    @Test
    void bottomRightRowByRowStartsAtTheFrontRowOnTheScreensRight() {
        assertThat(order(SeatOrder.Corner.BOTTOM_RIGHT, SeatOrder.Direction.ROWS))
                .containsExactly("0,0", "0,2", "1,0", "1,1", "1,2");
    }

    @Test
    void topRightColumnByColumnFillsAWholeScreenColumnFirst() {
        assertThat(order(SeatOrder.Corner.TOP_RIGHT, SeatOrder.Direction.COLUMNS))
                .containsExactly("1,0", "0,0", "1,1", "1,2", "0,2");
    }

    @Test
    void topRightRowByRowStartsAtTheBackRowOnTheScreensRight() {
        assertThat(order(SeatOrder.Corner.TOP_RIGHT, SeatOrder.Direction.ROWS))
                .containsExactly("1,0", "1,1", "1,2", "0,0", "0,2");
    }

    @Test
    void topLeftColumnByColumn() {
        assertThat(order(SeatOrder.Corner.TOP_LEFT, SeatOrder.Direction.COLUMNS))
                .containsExactly("1,2", "0,2", "1,1", "1,0", "0,0");
    }

    @Test
    void bottomLeftColumnByColumn() {
        assertThat(order(SeatOrder.Corner.BOTTOM_LEFT, SeatOrder.Direction.COLUMNS))
                .containsExactly("0,2", "1,2", "1,1", "0,0", "1,0");
    }

    @Test
    void bottomRightColumnByColumn() {
        assertThat(order(SeatOrder.Corner.BOTTOM_RIGHT, SeatOrder.Direction.COLUMNS))
                .containsExactly("0,0", "1,0", "1,1", "0,2", "1,2");
    }

    private static List<String> order(SeatOrder.Corner corner, SeatOrder.Direction direction) {
        return SeatOrder.order(ROOM, 2, 3, corner, direction).stream()
                .map(seat -> seat.getRowIndex() + "," + seat.getColumnIndex()).toList();
    }

    private static List<Seat> room() {
        List<Seat> seats = new ArrayList<>();
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 3; column++) {
                seats.add(new Seat(row, column, row == 0 && column == 1 ? CellType.AISLE : CellType.SEAT));
            }
        }
        return seats;
    }
}
