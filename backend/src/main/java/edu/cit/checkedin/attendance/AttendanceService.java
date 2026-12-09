package edu.cit.checkedin.attendance;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import edu.cit.checkedin.attendance.dto.MeetingResponse;
import edu.cit.checkedin.attendance.dto.MeetingSummaryResponse;
import edu.cit.checkedin.attendance.dto.RecordChange;
import edu.cit.checkedin.attendance.dto.RecordResponse;
import edu.cit.checkedin.attendance.dto.SaveAttendanceRequest;
import edu.cit.checkedin.auth.AuthService;
import edu.cit.checkedin.common.PageResponse;
import edu.cit.checkedin.auth.User;
import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.enrollment.EnrollmentRepository;
import edu.cit.checkedin.enrollment.EnrollmentStatus;
import edu.cit.checkedin.seating.SeatPlanService;
import edu.cit.checkedin.section.ClassSession;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.SectionService;

/**
 * Seat-map attendance (FR-036 – FR-045): start a class meeting for a session on a date with every ACTIVE student
 * Present, save all statuses at once, open and edit past meetings, mark "No Class". Only in the professor's own
 * sections; changes only while the section isn't archived (NFR-010). After a save, absence hours and the drop
 * status are recomputed (AbsenceHoursService, FR-049, FR-050).
 */
@Service
public class AttendanceService {

    private static final Comparator<AttendanceRecord> BY_NAME = Comparator
            .comparing((AttendanceRecord record) -> record.getEnrollment().getLastName().toLowerCase())
            .thenComparing(record -> record.getEnrollment().getFirstName().toLowerCase());

    private final SectionService sectionService;
    private final AuthService authService;
    private final EnrollmentRepository enrollmentRepository;
    private final ClassMeetingRepository meetingRepository;
    private final AttendanceRecordRepository recordRepository;
    private final SeatPlanService seatPlanService;
    private final AbsenceHoursService absenceHoursService;
    private final Clock clock;

    public AttendanceService(SectionService sectionService, AuthService authService, EnrollmentRepository enrollmentRepository,
                             ClassMeetingRepository meetingRepository, AttendanceRecordRepository recordRepository,
                             SeatPlanService seatPlanService, AbsenceHoursService absenceHoursService, Clock clock) {
        this.sectionService = sectionService;
        this.authService = authService;
        this.enrollmentRepository = enrollmentRepository;
        this.meetingRepository = meetingRepository;
        this.recordRepository = recordRepository;
        this.seatPlanService = seatPlanService;
        this.absenceHoursService = absenceHoursService;
        this.clock = clock;
    }

    /** FR-042: one page of a session's meetings, newest first, with their counts. */
    @Transactional(readOnly = true)
    public PageResponse<MeetingSummaryResponse> listMeetings(String professorEmail, Long sectionId, Long sessionId,
                                                             int page, int size) {
        ClassSession session = findSession(sectionService.findOwnedSection(professorEmail, sectionId), sessionId);
        Pageable pageable = PageResponse.request(page, size, Sort.by(Sort.Direction.DESC, "meetingDate"));
        return PageResponse.from(meetingRepository.findBySession(session, pageable), this::summarize);
    }

    /** FR-036, FR-037, FR-045: one meeting per session per date; a new one has every ACTIVE student Present. */
    @Transactional
    public MeetingResponse startMeeting(String professorEmail, Long sectionId, Long sessionId, LocalDate date) {
        CourseSection section = sectionService.findOwnedSection(professorEmail, sectionId);
        sectionService.requireNotArchived(section);
        ClassSession session = findSession(section, sessionId);
        requireValidMeetingDate(section, session, date);
        ClassMeeting meeting = meetingRepository.findBySessionAndMeetingDate(session, date).orElseGet(() -> {
            ClassMeeting newMeeting = meetingRepository.save(new ClassMeeting(session, date));
            enrollmentRepository.findBySectionAndStatus(section, EnrollmentStatus.ACTIVE)
                    .forEach(student -> recordRepository.save(new AttendanceRecord(newMeeting, student)));
            return newMeeting;
        });
        return getMeeting(professorEmail, meeting.getMeetingId());
    }

    // FR-036: a meeting date is today or earlier, inside the section's school year, and on the session's weekday
    private void requireValidMeetingDate(CourseSection section, ClassSession session, LocalDate date) {
        if (date.isAfter(LocalDate.now(clock))) {
            throw badRequest("Attendance can't be taken for a future date. Choose today or an earlier date.");
        }
        int firstYear = Integer.parseInt(section.getSchoolYear().substring(0, 4));
        LocalDate yearStart = LocalDate.of(firstYear, Month.JUNE, 1); // CIT-U school year: June 1 to May 31
        LocalDate yearEnd = LocalDate.of(firstYear + 1, Month.MAY, 31);
        if (date.isBefore(yearStart) || date.isAfter(yearEnd)) {
            throw badRequest("This section is for school year " + section.getSchoolYear() + ". Pick a date from "
                    + "June 1, " + firstYear + " to May 31, " + (firstYear + 1) + ".");
        }
        if (date.getDayOfWeek() != session.getDayOfWeek()) {
            String day = session.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
            throw badRequest("This session meets on " + day + "s. Pick a " + day + ".");
        }
    }

    @Transactional(readOnly = true)
    public MeetingResponse getMeeting(String professorEmail, Long meetingId) {
        ClassMeeting meeting = findOwnedMeeting(professorEmail, meetingId);
        ClassSession session = meeting.getSession();
        CourseSection section = session.getSection();
        List<RecordResponse> records = recordRepository.findByMeeting(meeting).stream()
                .sorted(BY_NAME).map(RecordResponse::from).toList();
        return new MeetingResponse(meeting.getMeetingId(), section.getSectionId(), session.getSessionId(),
                section.getSubjectCode(), section.getSectionCode(), meeting.getMeetingDate(), session.getSessionType(),
                session.getDeliveryMode(), session.getStartTime(), session.getEndTime(), section.isArchived(),
                meeting.isNoClass(), records,
                session.getLayout() == null ? null : seatPlanService.getPlan(professorEmail, section.getSectionId(), session.getSessionId()));
    }

    /** FR-041, FR-042, FR-044: saves every status of the meeting and "No Class" in one action. */
    @Transactional
    public MeetingResponse saveAttendance(String professorEmail, Long meetingId, SaveAttendanceRequest request) {
        ClassMeeting meeting = findOwnedMeeting(professorEmail, meetingId);
        sectionService.requireNotArchived(meeting.getSession().getSection());
        User professor = authService.requireAccount(professorEmail);
        Map<Long, AttendanceRecord> byStudent = recordRepository.findByMeeting(meeting).stream()
                .collect(Collectors.toMap(record -> record.getEnrollment().getEnrollmentId(), Function.identity()));
        LocalDateTime now = LocalDateTime.now(clock);
        for (RecordChange change : request.records()) {
            AttendanceRecord record = byStudent.get(change.enrollmentId());
            if (record == null) {
                throw badRequest("A student in this list is not in this class meeting. Please reload the page.");
            }
            record.changeStatus(change.status(), professor, now);
        }
        meeting.setNoClass(request.noClass());
        recordRepository.flush();
        absenceHoursService.recompute(meeting.getSession().getSection()); // FR-049, FR-050
        return getMeeting(professorEmail, meetingId);
    }

    private MeetingSummaryResponse summarize(ClassMeeting meeting) {
        Map<AttendanceStatus, Long> counts = recordRepository.findByMeeting(meeting).stream()
                .collect(Collectors.groupingBy(AttendanceRecord::getStatus, Collectors.counting()));
        return new MeetingSummaryResponse(meeting.getMeetingId(), meeting.getMeetingDate(), meeting.isNoClass(),
                counts.getOrDefault(AttendanceStatus.PRESENT, 0L), counts.getOrDefault(AttendanceStatus.LATE, 0L),
                counts.getOrDefault(AttendanceStatus.ABSENT, 0L), counts.getOrDefault(AttendanceStatus.EXCUSED, 0L));
    }

    // Only a meeting of one of the professor's own sections (otherwise "not found", so nothing is given away)
    private ClassMeeting findOwnedMeeting(String professorEmail, Long meetingId) {
        ClassMeeting meeting = meetingRepository.findById(meetingId).orElseThrow(this::meetingNotFound);
        CourseSection section = meeting.getSession().getSection();
        if (!section.getProfessor().getEmail().equals(professorEmail)) {
            throw meetingNotFound();
        }
        return meeting;
    }

    private static ClassSession findSession(CourseSection section, Long sessionId) {
        return section.getSessions().stream().filter(session -> session.getSessionId().equals(sessionId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This session does not exist in this section."));
    }

    private ResponseStatusException meetingNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "This class meeting does not exist.");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
