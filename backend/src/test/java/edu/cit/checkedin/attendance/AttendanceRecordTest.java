package edu.cit.checkedin.attendance;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import edu.cit.checkedin.auth.Role;
import edu.cit.checkedin.auth.User;

/** Tests the status cycle (FR-038) and "who changed it, and when" (FR-042). */
class AttendanceRecordTest {

    private static final User MARIA = new User("maria.santos@cit.edu", "Maria", "Santos", Role.PROFESSOR);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 2, 8, 0);

    @Test
    void tappingGoesPresentLateAbsentExcusedAndBack() {
        assertThat(AttendanceStatus.PRESENT.next()).isEqualTo(AttendanceStatus.LATE);
        assertThat(AttendanceStatus.LATE.next()).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(AttendanceStatus.ABSENT.next()).isEqualTo(AttendanceStatus.EXCUSED);
        assertThat(AttendanceStatus.EXCUSED.next()).isEqualTo(AttendanceStatus.PRESENT);
    }

    @Test
    void aNewRecordIsPresentAndNobodyChangedItYet() {
        AttendanceRecord record = new AttendanceRecord(null, null);

        assertThat(record.getStatus()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(record.getUpdatedBy()).isNull();
    }

    @Test
    void aChangeRemembersWhoAndWhenButTheSameStatusChangesNothing() {
        AttendanceRecord record = new AttendanceRecord(null, null);

        record.changeStatus(AttendanceStatus.PRESENT, MARIA, NOW);
        assertThat(record.getUpdatedBy()).isNull();

        record.changeStatus(AttendanceStatus.LATE, MARIA, NOW);
        assertThat(record.getStatus()).isEqualTo(AttendanceStatus.LATE);
        assertThat(record.getUpdatedBy()).isSameAs(MARIA);
        assertThat(record.getUpdatedAt()).isEqualTo(NOW);
    }
}
