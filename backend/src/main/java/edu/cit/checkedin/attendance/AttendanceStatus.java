package edu.cit.checkedin.attendance;

/**
 * FR-038: a student's status in one class meeting. Tapping a seat goes Present (green) -> Late (yellow) ->
 * Absent (red) -> Excused (blue) -> Present. The colors and letters P, L, A, E are shown by the frontend.
 */
public enum AttendanceStatus {
    PRESENT,
    LATE,
    ABSENT,
    EXCUSED;

    /** The status after one more tap. */
    public AttendanceStatus next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
