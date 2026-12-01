package edu.cit.checkedin.attendance;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

/**
 * FR-046 – FR-048: turns one student's attendance records into absence hours, with no database involved:
 * - Absent: the session's hours.
 * - Late: every Nth late (3rd, 6th, 9th... with N = 3), in date order, adds the hours of the session where it
 *   happened.
 * - Excused, and every record of a "No Class" meeting: 0 (a No Class late is not counted as a late either).
 */
public final class AbsenceCalculator {

    /** One record as the rule needs it: when it was, how long the session is, and the status. */
    public record Mark(LocalDate date, LocalTime startTime, double sessionHours, AttendanceStatus status, boolean noClass) {
    }

    /** The result for one enrollment (FR-061: lates, converted lates, hours). */
    public record Result(double absenceHours, int lates, int latesConverted) {
    }

    private static final Comparator<Mark> IN_DATE_ORDER = Comparator.comparing(Mark::date).thenComparing(Mark::startTime);

    private AbsenceCalculator() {
    }

    public static Result calculate(List<Mark> marks, int latesPerAbsence) {
        double hours = 0;
        int lates = 0;
        int latesConverted = 0;
        for (Mark mark : marks.stream().filter(mark -> !mark.noClass()).sorted(IN_DATE_ORDER).toList()) {
            if (mark.status() == AttendanceStatus.ABSENT) {
                hours += mark.sessionHours();
            } else if (mark.status() == AttendanceStatus.LATE) {
                lates++;
                if (lates % latesPerAbsence == 0) {
                    hours += mark.sessionHours();
                    latesConverted++;
                }
            }
        }
        return new Result(hours, lates, latesConverted);
    }
}
