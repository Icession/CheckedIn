package edu.cit.checkedin.seating;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.enrollment.EnrollmentRepository;
import edu.cit.checkedin.enrollment.EnrollmentStatus;
import edu.cit.checkedin.layout.Seat;
import edu.cit.checkedin.seating.dto.AutoArrangeRequest;
import edu.cit.checkedin.seating.dto.SeatPlanResponse;
import edu.cit.checkedin.section.ClassSession;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.SectionService;

/**
 * A session's seat plan (FR-030 – FR-034): auto-arrange by last name then first name from a corner, move a student
 * to an empty seat, swap two students, or take a student off their seat. Only seats and workstations of the
 * session's own layout can hold a student. Changes only in the professor's own, non-archived sections (NFR-010).
 */
@Service
public class SeatPlanService {

    // FR-031: alphabetical by last name, then first name (capitals don't matter)
    static final Comparator<Enrollment> BY_NAME = Comparator
            .comparing((Enrollment enrollment) -> enrollment.getLastName().toLowerCase())
            .thenComparing(enrollment -> enrollment.getFirstName().toLowerCase());

    private final SectionService sectionService;
    private final EnrollmentRepository enrollmentRepository;
    private final SeatAssignmentRepository assignmentRepository;

    public SeatPlanService(SectionService sectionService, EnrollmentRepository enrollmentRepository,
                           SeatAssignmentRepository assignmentRepository) {
        this.sectionService = sectionService;
        this.enrollmentRepository = enrollmentRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public SeatPlanResponse getPlan(String professorEmail, Long sectionId, Long sessionId) {
        ClassSession session = findSession(sectionService.findOwnedSection(professorEmail, sectionId), sessionId);
        return SeatPlanView.of(session, assignmentRepository.findBySession(session), activeStudents(session));
    }

    /** FR-031 – FR-033: replaces the plan; students who don't fit stay in Unassigned (the response lists them). */
    @Transactional
    public SeatPlanResponse autoArrange(String professorEmail, Long sectionId, Long sessionId, AutoArrangeRequest request) {
        ClassSession session = editableSession(professorEmail, sectionId, sessionId);
        List<Seat> seats = SeatOrder.order(session.getLayout().getSeats(), session.getLayout().getRowCount(),
                session.getLayout().getColumnCount(), request.corner(), request.direction());
        List<Enrollment> students = activeStudents(session).stream().sorted(BY_NAME).toList();
        assignmentRepository.deleteBySession(session);
        for (int i = 0; i < Math.min(seats.size(), students.size()); i++) {
            assignmentRepository.save(new SeatAssignment(session, seats.get(i), students.get(i)));
        }
        return getPlan(professorEmail, sectionId, sessionId);
    }

    /**
     * FR-030, FR-034: puts a student on a seat. An empty seat: the student moves there. A taken seat: the two
     * students swap, or, if the moving student had no seat, the student on it goes to Unassigned.
     */
    @Transactional
    public SeatPlanResponse placeStudent(String professorEmail, Long sectionId, Long sessionId, Long seatId, Long enrollmentId) {
        ClassSession session = editableSession(professorEmail, sectionId, sessionId);
        Seat target = findUsableSeat(session, seatId);
        Enrollment student = activeStudents(session).stream().filter(e -> e.getEnrollmentId().equals(enrollmentId))
                .findFirst().orElseThrow(() -> badRequest("This student is not an active student of this section."));
        List<SeatAssignment> plan = assignmentRepository.findBySession(session);
        Optional<SeatAssignment> onTarget = plan.stream().filter(a -> a.getSeat().getSeatId().equals(seatId)).findFirst();
        Optional<SeatAssignment> ownSeat = plan.stream()
                .filter(a -> a.getEnrollment().getEnrollmentId().equals(enrollmentId)).findFirst();
        onTarget.ifPresent(assignmentRepository::delete);
        ownSeat.ifPresent(assignmentRepository::delete);
        assignmentRepository.flush(); // the old rows go first, so "one per seat / per student" holds at every moment
        assignmentRepository.save(new SeatAssignment(session, target, student));
        boolean swap = onTarget.isPresent() && ownSeat.isPresent() && !onTarget.get().equals(ownSeat.get());
        if (swap) {
            assignmentRepository.save(new SeatAssignment(session, ownSeat.get().getSeat(), onTarget.get().getEnrollment()));
        }
        return getPlan(professorEmail, sectionId, sessionId);
    }

    /** Takes the student off a seat; they go to Unassigned. */
    @Transactional
    public SeatPlanResponse unassignSeat(String professorEmail, Long sectionId, Long sessionId, Long seatId) {
        ClassSession session = editableSession(professorEmail, sectionId, sessionId);
        assignmentRepository.findBySession(session).stream()
                .filter(assignment -> assignment.getSeat().getSeatId().equals(seatId))
                .forEach(assignmentRepository::delete);
        return getPlan(professorEmail, sectionId, sessionId);
    }

    private ClassSession editableSession(String professorEmail, Long sectionId, Long sessionId) {
        CourseSection section = sectionService.findOwnedSection(professorEmail, sectionId);
        sectionService.requireNotArchived(section);
        return findSession(section, sessionId);
    }

    // Only sessions of the professor's own section, and only ones with a room (in person or hybrid)
    private static ClassSession findSession(CourseSection section, Long sessionId) {
        ClassSession session = section.getSessions().stream().filter(s -> s.getSessionId().equals(sessionId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This session does not exist in this section."));
        if (session.getLayout() == null) {
            throw badRequest("Online and field sessions have no room, so they have no seat plan.");
        }
        return session;
    }

    // FR-030: only a seat or workstation of this session's layout
    private static Seat findUsableSeat(ClassSession session, Long seatId) {
        return session.getLayout().getSeats().stream()
                .filter(seat -> seat.getSeatId().equals(seatId) && seat.isUsable())
                .findFirst()
                .orElseThrow(() -> badRequest("Students can sit only on seats and workstations of this room."));
    }

    private List<Enrollment> activeStudents(ClassSession session) {
        return enrollmentRepository.findBySectionAndStatus(session.getSection(), EnrollmentStatus.ACTIVE);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
