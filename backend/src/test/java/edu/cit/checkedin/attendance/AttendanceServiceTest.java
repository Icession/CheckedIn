package edu.cit.checkedin.attendance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import edu.cit.checkedin.attendance.dto.RecordChange;
import edu.cit.checkedin.attendance.dto.SaveAttendanceRequest;
import edu.cit.checkedin.auth.AuthService;
import edu.cit.checkedin.auth.Role;
import edu.cit.checkedin.auth.User;
import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.enrollment.EnrollmentRepository;
import edu.cit.checkedin.enrollment.EnrollmentStatus;
import edu.cit.checkedin.seating.SeatPlanService;
import edu.cit.checkedin.section.ClassSession;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.SectionService;

/** Tests starting and saving class meetings (FR-036 – FR-045) with a fake database. Today is 2 December 2026. */
@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    private static final ZoneId MANILA = ZoneId.of("Asia/Manila");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    private static final String MARIA = "maria.santos@cit.edu";

    @Mock
    private SectionService sectionService;
    @Mock
    private AuthService authService;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private ClassMeetingRepository meetingRepository;
    @Mock
    private AttendanceRecordRepository recordRepository;
    @Mock
    private SeatPlanService seatPlanService;
    @Mock
    private AbsenceHoursService absenceHoursService;
    @Mock
    private CourseSection section;
    @Mock
    private ClassSession session;
    private AttendanceService service;
    private final User maria = new User(MARIA, "Maria", "Santos", Role.PROFESSOR);
    private final Enrollment cruz = student(1L, "Cruz");
    private final Enrollment abad = student(2L, "Abad");

    @BeforeEach
    void setUp() {
        service = new AttendanceService(sectionService, authService, enrollmentRepository, meetingRepository,
                recordRepository, seatPlanService, absenceHoursService, Clock.fixed(TODAY.atTime(8, 0).atZone(MANILA).toInstant(), MANILA));
        lenient().when(sectionService.findOwnedSection(MARIA, 1L)).thenReturn(section);
        lenient().when(section.getSessions()).thenReturn(List.of(session));
        lenient().when(section.getProfessor()).thenReturn(maria);
        lenient().when(section.getSectionId()).thenReturn(1L);
        lenient().when(session.getSessionId()).thenReturn(5L);
        lenient().when(session.getSection()).thenReturn(section);
        lenient().when(session.getDayOfWeek()).thenReturn(java.time.DayOfWeek.WEDNESDAY); // TODAY is a Wednesday
        lenient().when(section.getSchoolYear()).thenReturn("2026-2027");
        lenient().when(authService.requireAccount(MARIA)).thenReturn(maria);
    }

    @Test
    void aNewMeetingHasEveryActiveStudentPresent() {
        ClassMeeting meeting = meeting(TODAY);
        when(meetingRepository.findBySessionAndMeetingDate(session, TODAY)).thenReturn(Optional.empty());
        when(meetingRepository.save(any())).thenReturn(meeting);
        when(enrollmentRepository.findBySectionAndStatus(section, EnrollmentStatus.ACTIVE)).thenReturn(List.of(cruz, abad));
        when(meetingRepository.findById(10L)).thenReturn(Optional.of(meeting));

        service.startMeeting(MARIA, 1L, 5L, TODAY);

        ArgumentCaptor<AttendanceRecord> records = ArgumentCaptor.forClass(AttendanceRecord.class);
        verify(recordRepository, times(2)).save(records.capture());
        assertThat(records.getAllValues()).allMatch(record -> record.getStatus() == AttendanceStatus.PRESENT);
        assertThat(records.getAllValues()).extracting(record -> record.getEnrollment().getLastName()).containsExactly("Cruz", "Abad");
    }

    @Test
    void startingTheSameDateAgainOpensTheExistingMeeting() {
        ClassMeeting meeting = meeting(TODAY);
        when(meetingRepository.findBySessionAndMeetingDate(session, TODAY)).thenReturn(Optional.of(meeting));
        when(meetingRepository.findById(10L)).thenReturn(Optional.of(meeting));

        service.startMeeting(MARIA, 1L, 5L, TODAY);

        verify(meetingRepository, never()).save(any());
        verify(recordRepository, never()).save(any());
    }

    @Test
    void attendanceCanNotBeTakenForAFutureDate() {
        assertThatThrownBy(() -> service.startMeeting(MARIA, 1L, 5L, TODAY.plusDays(1)))
                .hasMessageContaining("can't be taken for a future date");
    }

    @Test
    void aDateOnAnotherWeekdayIsRefused() {
        assertThatThrownBy(() -> service.startMeeting(MARIA, 1L, 5L, TODAY.minusDays(1)))
                .hasMessageContaining("This session meets on Wednesdays. Pick a Wednesday.");
    }

    @Test
    void aDateOutsideTheSchoolYearIsRefused() {
        // May 27, 2026 is a Wednesday, but school year 2026-2027 starts on June 1, 2026
        assertThatThrownBy(() -> service.startMeeting(MARIA, 1L, 5L, LocalDate.of(2026, 5, 27)))
                .hasMessageContaining("Pick a date from June 1, 2026 to May 31, 2027");
    }

    @Test
    void savingChangesEveryStatusAtOnceAndNoClass() {
        ClassMeeting meeting = meeting(TODAY);
        AttendanceRecord cruzRecord = new AttendanceRecord(meeting, cruz);
        AttendanceRecord abadRecord = new AttendanceRecord(meeting, abad);
        when(meetingRepository.findById(10L)).thenReturn(Optional.of(meeting));
        when(recordRepository.findByMeeting(meeting)).thenReturn(List.of(cruzRecord, abadRecord));

        service.saveAttendance(MARIA, 10L, new SaveAttendanceRequest(true, List.of(
                new RecordChange(1L, AttendanceStatus.ABSENT), new RecordChange(2L, AttendanceStatus.LATE))));

        assertThat(cruzRecord.getStatus()).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(abadRecord.getStatus()).isEqualTo(AttendanceStatus.LATE);
        assertThat(cruzRecord.getUpdatedBy()).isSameAs(maria);
        assertThat(meeting.isNoClass()).isTrue();
        verify(absenceHoursService).recompute(section); // FR-049
    }

    @Test
    void aStudentWhoIsNotInTheMeetingIsRefused() {
        ClassMeeting meeting = meeting(TODAY);
        when(meetingRepository.findById(10L)).thenReturn(Optional.of(meeting));
        when(recordRepository.findByMeeting(meeting)).thenReturn(List.of(new AttendanceRecord(meeting, cruz)));

        assertThatThrownBy(() -> service.saveAttendance(MARIA, 10L,
                new SaveAttendanceRequest(false, List.of(new RecordChange(99L, AttendanceStatus.ABSENT)))))
                .hasMessageContaining("not in this class meeting");
    }

    @Test
    void anotherProfessorsMeetingIsNotFound() {
        when(meetingRepository.findById(10L)).thenReturn(Optional.of(meeting(TODAY)));

        assertThatThrownBy(() -> service.getMeeting("jose.rizal@cit.edu", 10L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void anArchivedSectionsAttendanceCanNotBeChanged() {
        ClassMeeting meeting = meeting(TODAY);
        when(meetingRepository.findById(10L)).thenReturn(Optional.of(meeting));
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "This section is archived."))
                .when(sectionService).requireNotArchived(section);

        assertThatThrownBy(() -> service.saveAttendance(MARIA, 10L, new SaveAttendanceRequest(true, List.of())))
                .hasMessageContaining("archived");
        assertThat(meeting.isNoClass()).isFalse();
    }

    private ClassMeeting meeting(LocalDate date) {
        ClassMeeting meeting = new ClassMeeting(session, date);
        ReflectionTestUtils.setField(meeting, "meetingId", 10L);
        return meeting;
    }

    private static Enrollment student(Long id, String lastName) {
        Enrollment enrollment = new Enrollment(null, "22-0000-00" + id, lastName, "Test");
        ReflectionTestUtils.setField(enrollment, "enrollmentId", id);
        return enrollment;
    }
}
