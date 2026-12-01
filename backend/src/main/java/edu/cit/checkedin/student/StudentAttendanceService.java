package edu.cit.checkedin.student;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.cit.checkedin.attendance.AbsenceCalculator;
import edu.cit.checkedin.attendance.AbsenceHoursService;
import edu.cit.checkedin.attendance.AttendanceRecord;
import edu.cit.checkedin.attendance.AttendanceRecordRepository;
import edu.cit.checkedin.auth.AuthService;
import edu.cit.checkedin.auth.User;
import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.enrollment.EnrollmentRepository;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.student.dto.StudentEnrollmentResponse;
import edu.cit.checkedin.student.dto.StudentMeetingResponse;

/**
 * The student's own attendance (FR-059 – FR-061): every class list entry linked to their account (FR-006), with
 * the meetings and absence hours. A student only ever sees their own records.
 */
@Service
public class StudentAttendanceService {

    private static final Comparator<AttendanceRecord> NEWEST_FIRST = Comparator.comparing(
            (AttendanceRecord record) -> record.getMeeting().getMeetingDate()).reversed();

    private final AuthService authService;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRecordRepository recordRepository;
    private final AbsenceHoursService absenceHoursService;

    public StudentAttendanceService(AuthService authService, EnrollmentRepository enrollmentRepository,
                                    AttendanceRecordRepository recordRepository, AbsenceHoursService absenceHoursService) {
        this.authService = authService;
        this.enrollmentRepository = enrollmentRepository;
        this.recordRepository = recordRepository;
        this.absenceHoursService = absenceHoursService;
    }

    @Transactional(readOnly = true)
    public List<StudentEnrollmentResponse> myEnrollments(String studentEmail) {
        User student = authService.requireStudentWithId(studentEmail);
        List<Enrollment> enrollments = enrollmentRepository.findByStudent(student);
        Map<Long, List<AttendanceRecord>> byEnrollment = recordRepository.findByEnrollmentIn(enrollments).stream()
                .collect(Collectors.groupingBy(record -> record.getEnrollment().getEnrollmentId()));
        return enrollments.stream()
                .map(enrollment -> toResponse(enrollment, byEnrollment.getOrDefault(enrollment.getEnrollmentId(), List.of())))
                .sorted(Comparator.comparing(StudentEnrollmentResponse::subjectCode))
                .toList();
    }

    private StudentEnrollmentResponse toResponse(Enrollment enrollment, List<AttendanceRecord> records) {
        CourseSection section = enrollment.getSection();
        User professor = section.getProfessor();
        AbsenceCalculator.Result result = absenceHoursService.resultOf(records);
        return new StudentEnrollmentResponse(enrollment.getEnrollmentId(), section.getSubjectCode(), section.getSubjectTitle(),
                section.getSectionCode(), professor.getFirstName() + " " + professor.getLastName(), enrollment.getStatus(),
                result.lates(), result.latesConverted(), result.absenceHours(),
                absenceHoursService.remainingHours(result.absenceHours()),
                records.stream().sorted(NEWEST_FIRST).map(StudentMeetingResponse::from).toList());
    }
}
