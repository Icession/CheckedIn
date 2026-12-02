package edu.cit.checkedin.attendance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import edu.cit.checkedin.attendance.dto.AtRiskStudentResponse;
import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.enrollment.EnrollmentRepository;
import edu.cit.checkedin.enrollment.EnrollmentStatus;
import edu.cit.checkedin.section.ClassSession;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.DeliveryMode;
import edu.cit.checkedin.section.SectionService;
import edu.cit.checkedin.section.SessionType;

/** Tests the drop rule (FR-049, FR-050) and the At Risk list (FR-051) with 3-hour sessions and the CIT-U numbers. */
@ExtendWith(MockitoExtension.class)
class AbsenceHoursServiceTest {

    private static final String MARIA = "maria.santos@cit.edu";
    private static final LocalDate FIRST_DAY = LocalDate.of(2026, 11, 2);

    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private AttendanceRecordRepository recordRepository;
    @Mock
    private SectionService sectionService;
    @Mock
    private CourseSection section;
    private AbsenceHoursService service;
    private final ClassSession threeHours = new ClassSession(DayOfWeek.MONDAY, LocalTime.of(7, 30), LocalTime.of(10, 30),
            SessionType.LECTURE, DeliveryMode.ONLINE, null);
    private final List<AttendanceRecord> records = new ArrayList<>();
    private final Enrollment abad = student(1L, "Abad");
    private final Enrollment cruz = student(2L, "Cruz");
    private final Enrollment tan = student(3L, "Tan");

    @BeforeEach
    void setUp() {
        service = new AbsenceHoursService(enrollmentRepository, recordRepository, sectionService, new AbsenceRuleSettings(3, 18, 12));
        lenient().when(enrollmentRepository.findBySectionOrderByLastNameAscFirstNameAsc(section)).thenReturn(List.of(abad, cruz, tan));
        lenient().when(recordRepository.findByEnrollmentIn(any())).thenReturn(records);
    }

    @Test
    void eighteenHoursDropsAStudentAndFewerBringsThemBack() {
        absences(abad, 6); // 18 h
        absences(cruz, 5); // 15 h
        cruz.setStatus(EnrollmentStatus.DROPPED); // dropped before an edit brought them below 18

        service.recompute(section);

        assertThat(abad.getStatus()).isEqualTo(EnrollmentStatus.DROPPED);
        assertThat(cruz.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(tan.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
    }

    @Test
    void theAtRiskListHasTwelveHoursOrMoreHighestFirst() {
        when(sectionService.findOwnedSection(MARIA, 1L)).thenReturn(section);
        absences(abad, 4); // 12 h
        absences(cruz, 6); // 18 h
        absences(tan, 3);  // 9 h: not at risk

        List<AtRiskStudentResponse> atRisk = service.atRisk(MARIA, 1L);

        assertThat(atRisk).extracting(AtRiskStudentResponse::lastName).containsExactly("Cruz", "Abad");
        assertThat(atRisk).extracting(AtRiskStudentResponse::absenceHours).containsExactly(18.0, 12.0);
    }

    @Test
    void remainingHoursNeverGoBelowZero() {
        assertThat(service.remainingHours(4.5)).isEqualTo(13.5);
        assertThat(service.remainingHours(21)).isZero();
    }

    private void absences(Enrollment student, int count) {
        for (int i = 0; i < count; i++) {
            AttendanceRecord record = new AttendanceRecord(new ClassMeeting(threeHours, FIRST_DAY.plusWeeks(i)), student);
            record.changeStatus(AttendanceStatus.ABSENT, null, LocalDateTime.now());
            records.add(record);
        }
    }

    private static Enrollment student(Long id, String lastName) {
        Enrollment enrollment = new Enrollment(null, "22-0000-00" + id, lastName, "Test");
        ReflectionTestUtils.setField(enrollment, "enrollmentId", id);
        return enrollment;
    }
}
