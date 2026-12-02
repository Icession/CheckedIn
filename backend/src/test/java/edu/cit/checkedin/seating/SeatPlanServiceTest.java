package edu.cit.checkedin.seating;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import edu.cit.checkedin.auth.Role;
import edu.cit.checkedin.auth.User;
import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.enrollment.EnrollmentRepository;
import edu.cit.checkedin.enrollment.EnrollmentStatus;
import edu.cit.checkedin.layout.CellType;
import edu.cit.checkedin.layout.RoomLayout;
import edu.cit.checkedin.layout.RoomType;
import edu.cit.checkedin.layout.Seat;
import edu.cit.checkedin.seating.dto.AutoArrangeRequest;
import edu.cit.checkedin.seating.dto.SeatPlanResponse;
import edu.cit.checkedin.section.ClassSession;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.SectionService;

/**
 * Tests seat plans (FR-030 – FR-034) with a fake database. The room is 1 row x 3 cells: seat (0,0), a table (0,1)
 * and seat (0,2), so only 2 students fit. Seat IDs are 100 + column.
 */
@ExtendWith(MockitoExtension.class)
class SeatPlanServiceTest {

    private static final String PROFESSOR = "maria.santos@cit.edu";

    @Mock
    private SectionService sectionService;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private SeatAssignmentRepository assignmentRepository;
    @Mock
    private CourseSection section;
    @Mock
    private ClassSession session;
    private SeatPlanService service;
    private RoomLayout room;
    private final Enrollment cruz = student(1L, "Cruz", "Juan");
    private final Enrollment abad = student(2L, "Abad", "Lea");
    private final Enrollment bautista = student(3L, "bautista", "Ben");

    @BeforeEach
    void setUp() {
        service = new SeatPlanService(sectionService, enrollmentRepository, assignmentRepository);
        room = new RoomLayout(new User("maria.santos@cit.edu", "Maria", "Santos", Role.PROFESSOR), "GLE201",
                RoomType.LECTURE_ROOM, 1, 3);
        for (Seat seat : room.getSeats()) {
            ReflectionTestUtils.setField(seat, "seatId", 100L + seat.getColumnIndex());
            seat.changeType(seat.getColumnIndex() == 1 ? CellType.TABLE : CellType.SEAT);
        }
        lenient().when(sectionService.findOwnedSection(PROFESSOR, 1L)).thenReturn(section);
        lenient().when(section.getSessions()).thenReturn(List.of(session));
        lenient().when(session.getSessionId()).thenReturn(5L);
        lenient().when(session.getLayout()).thenReturn(room);
        lenient().when(session.getSection()).thenReturn(section);
        lenient().when(enrollmentRepository.findBySectionAndStatus(section, EnrollmentStatus.ACTIVE))
                .thenReturn(List.of(cruz, abad, bautista));
    }

    @Test
    void autoArrangeGoesByLastNameAndPutsWhoDoesNotFitInUnassigned() {
        service.autoArrange(PROFESSOR, 1L, 5L, new AutoArrangeRequest(SeatOrder.Corner.BOTTOM_RIGHT, SeatOrder.Direction.ROWS));

        ArgumentCaptor<SeatAssignment> saved = ArgumentCaptor.forClass(SeatAssignment.class);
        verify(assignmentRepository).deleteBySession(session); // the old plan goes first
        verify(assignmentRepository, times(2)).save(saved.capture());
        // Bottom right of the screen = the front row's first stored seat (0,0); the table (0,1) is skipped
        assertThat(saved.getAllValues()).extracting(a -> a.getEnrollment().getLastName() + "@" + a.getSeat().getSeatId())
                .containsExactly("Abad@100", "bautista@102");
    }

    @Test
    void thePlanListsTheStudentsWithoutASeat() {
        when(assignmentRepository.findBySession(session)).thenReturn(List.of(new SeatAssignment(session, seat(100L), abad)));

        SeatPlanResponse plan = service.getPlan(PROFESSOR, 1L, 5L);

        assertThat(plan.cells().get(0).get(0).student().lastName()).isEqualTo("Abad");
        assertThat(plan.unassigned()).extracting(s -> s.lastName()).containsExactly("bautista", "Cruz");
        assertThat(plan.seatCount()).isEqualTo(2);
    }

    @Test
    void movingToAnEmptySeatFreesTheOldOne() {
        SeatAssignment abadOn100 = new SeatAssignment(session, seat(100L), abad);
        when(assignmentRepository.findBySession(session)).thenReturn(new ArrayList<>(List.of(abadOn100)));

        service.placeStudent(PROFESSOR, 1L, 5L, 102L, 2L);

        verify(assignmentRepository).delete(abadOn100);
        assertThat(savedSeats()).containsExactly("Abad@102");
    }

    @Test
    void placingOnATakenSeatSwapsTheTwoStudents() {
        SeatAssignment abadOn100 = new SeatAssignment(session, seat(100L), abad);
        SeatAssignment cruzOn102 = new SeatAssignment(session, seat(102L), cruz);
        when(assignmentRepository.findBySession(session)).thenReturn(new ArrayList<>(List.of(abadOn100, cruzOn102)));

        service.placeStudent(PROFESSOR, 1L, 5L, 102L, 2L);

        assertThat(savedSeats()).containsExactly("Abad@102", "Cruz@100");
    }

    @Test
    void anUnseatedStudentTakesATakenSeatAndTheOtherGoesToUnassigned() {
        SeatAssignment cruzOn102 = new SeatAssignment(session, seat(102L), cruz);
        when(assignmentRepository.findBySession(session)).thenReturn(new ArrayList<>(List.of(cruzOn102)));

        service.placeStudent(PROFESSOR, 1L, 5L, 102L, 3L);

        verify(assignmentRepository).delete(cruzOn102);
        assertThat(savedSeats()).containsExactly("bautista@102");
    }

    @Test
    void aTableCanNotHoldAStudent() {
        assertThatThrownBy(() -> service.placeStudent(PROFESSOR, 1L, 5L, 101L, 2L))
                .hasMessageContaining("Students can sit only on seats and workstations");
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    void anOnlineSessionHasNoSeatPlan() {
        when(session.getLayout()).thenReturn(null);

        assertThatThrownBy(() -> service.getPlan(PROFESSOR, 1L, 5L)).hasMessageContaining("have no seat plan");
    }

    private List<String> savedSeats() {
        ArgumentCaptor<SeatAssignment> saved = ArgumentCaptor.forClass(SeatAssignment.class);
        verify(assignmentRepository, org.mockito.Mockito.atLeastOnce()).save(saved.capture());
        return saved.getAllValues().stream().map(a -> a.getEnrollment().getLastName() + "@" + a.getSeat().getSeatId()).toList();
    }

    private Seat seat(Long seatId) {
        return room.getSeats().stream().filter(seat -> seat.getSeatId().equals(seatId)).findFirst().orElseThrow();
    }

    private static Enrollment student(Long id, String lastName, String firstName) {
        Enrollment enrollment = new Enrollment(null, "22-0000-00" + id, lastName, firstName);
        ReflectionTestUtils.setField(enrollment, "enrollmentId", id);
        return enrollment;
    }
}
