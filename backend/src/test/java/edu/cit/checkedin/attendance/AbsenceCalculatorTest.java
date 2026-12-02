package edu.cit.checkedin.attendance;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.cit.checkedin.attendance.AbsenceCalculator.Mark;
import edu.cit.checkedin.attendance.AbsenceCalculator.Result;

/** Tests the absence-hour rule (FR-046 – FR-048): absences, every 3rd late, Excused and No Class. */
class AbsenceCalculatorTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);
    private static final LocalTime SEVEN_THIRTY = LocalTime.of(7, 30);

    @Test
    void theSrsAppendixBExampleGivesEightHours() {
        // IT342 G01: a 2-hour lecture (1-3 PM) and a 3-hour lab (6-9 PM) on Thursdays, weeks 2 to 7
        LocalDate week2 = LocalDate.of(2026, 8, 20);
        List<Mark> marks = List.of(
                new Mark(week2, LocalTime.of(13, 0), 2, AttendanceStatus.LATE, false),
                new Mark(week2.plusWeeks(1), LocalTime.of(18, 0), 3, AttendanceStatus.ABSENT, false),
                new Mark(week2.plusWeeks(2), LocalTime.of(13, 0), 2, AttendanceStatus.LATE, false),
                new Mark(week2.plusWeeks(3), LocalTime.of(18, 0), 3, AttendanceStatus.EXCUSED, false),
                new Mark(week2.plusWeeks(4), LocalTime.of(18, 0), 3, AttendanceStatus.LATE, false),
                new Mark(week2.plusWeeks(5), LocalTime.of(13, 0), 2, AttendanceStatus.ABSENT, false));

        assertThat(AbsenceCalculator.calculate(marks, 3)).isEqualTo(new Result(8, 3, 1));
    }

    @Test
    void noRecordsMeansNoAbsenceHours() {
        assertThat(AbsenceCalculator.calculate(List.of(), 3)).isEqualTo(new Result(0, 0, 0));
    }

    @Test
    void anAbsenceCountsTheSessionsHours() {
        Result result = AbsenceCalculator.calculate(List.of(mark(0, 3, AttendanceStatus.ABSENT), mark(1, 1.5, AttendanceStatus.ABSENT)), 3);

        assertThat(result.absenceHours()).isEqualTo(4.5);
    }

    @Test
    void everyThirdLateCountsTheHoursOfTheSessionWhereItHappened() {
        // lates on days 0..6 (in shuffled order); the 3rd (day 2, 1.5 h) and 6th (day 5, 3 h) count
        List<Mark> marks = new ArrayList<>();
        double[] hours = {3, 3, 1.5, 3, 3, 3, 3};
        for (int day : new int[] {6, 0, 3, 2, 5, 1, 4}) {
            marks.add(mark(day, hours[day], AttendanceStatus.LATE));
        }

        assertThat(AbsenceCalculator.calculate(marks, 3)).isEqualTo(new Result(4.5, 7, 2));
    }

    @Test
    void excusedAndPresentCountNothing() {
        Result result = AbsenceCalculator.calculate(List.of(mark(0, 3, AttendanceStatus.EXCUSED), mark(1, 3, AttendanceStatus.PRESENT)), 3);

        assertThat(result.absenceHours()).isZero();
    }

    @Test
    void aNoClassMeetingCountsNothingNotEvenALate() {
        List<Mark> marks = List.of(mark(0, 3, AttendanceStatus.LATE), noClass(1, AttendanceStatus.LATE),
                mark(2, 3, AttendanceStatus.LATE), noClass(3, AttendanceStatus.ABSENT));

        assertThat(AbsenceCalculator.calculate(marks, 3)).isEqualTo(new Result(0, 2, 0));
    }

    @Test
    void theLateRuleNumberComesFromTheSettings() {
        List<Mark> marks = List.of(mark(0, 3, AttendanceStatus.LATE), mark(1, 3, AttendanceStatus.LATE));

        assertThat(AbsenceCalculator.calculate(marks, 2).absenceHours()).isEqualTo(3);
    }

    private static Mark mark(int day, double hours, AttendanceStatus status) {
        return new Mark(MONDAY.plusDays(day), SEVEN_THIRTY, hours, status, false);
    }

    private static Mark noClass(int day, AttendanceStatus status) {
        return new Mark(MONDAY.plusDays(day), SEVEN_THIRTY, 3, status, true);
    }
}
