package edu.cit.checkedin.attendance;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.cit.checkedin.attendance.dto.AtRiskStudentResponse;
import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.enrollment.EnrollmentRepository;
import edu.cit.checkedin.enrollment.EnrollmentStatus;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.SectionService;

/**
 * Absence hours per enrollment (FR-046 – FR-048, rule in AbsenceCalculator), the drop rule (FR-050: 18 or more hours
 * -> DROPPED, back to ACTIVE if edits bring it below 18), recomputed after every attendance save (FR-049), and the
 * At Risk list (FR-051). The numbers come from AbsenceRuleSettings (application.properties).
 */
@Service
public class AbsenceHoursService {

    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRecordRepository recordRepository;
    private final SectionService sectionService;
    private final AbsenceRuleSettings rules;

    public AbsenceHoursService(EnrollmentRepository enrollmentRepository, AttendanceRecordRepository recordRepository,
                               SectionService sectionService, AbsenceRuleSettings rules) {
        this.enrollmentRepository = enrollmentRepository;
        this.recordRepository = recordRepository;
        this.sectionService = sectionService;
        this.rules = rules;
    }

    /** The absence result of each of these enrollments (enrollments without records get 0). */
    @Transactional(readOnly = true)
    public Map<Enrollment, AbsenceCalculator.Result> resultsOf(List<Enrollment> enrollments) {
        Map<Long, List<AttendanceRecord>> byStudent = recordRepository.findByEnrollmentIn(enrollments).stream()
                .collect(Collectors.groupingBy(record -> record.getEnrollment().getEnrollmentId()));
        return enrollments.stream().collect(Collectors.toMap(enrollment -> enrollment,
                enrollment -> resultOf(byStudent.getOrDefault(enrollment.getEnrollmentId(), List.of()))));
    }

    /** The absence result of one enrollment's records. */
    public AbsenceCalculator.Result resultOf(List<AttendanceRecord> records) {
        return AbsenceCalculator.calculate(records.stream().map(AbsenceHoursService::markOf).toList(), rules.latesPerAbsence());
    }

    /** FR-049, FR-050: after a save, every student of the section is DROPPED at 18+ hours and ACTIVE below. */
    @Transactional
    public void recompute(CourseSection section) {
        List<Enrollment> enrollments = enrollmentRepository.findBySectionOrderByLastNameAscFirstNameAsc(section);
        resultsOf(enrollments).forEach((enrollment, result) -> enrollment.setStatus(
                result.absenceHours() >= rules.dropHours() ? EnrollmentStatus.DROPPED : EnrollmentStatus.ACTIVE));
    }

    /** FR-051: students with 12 or more absence hours, highest first. */
    @Transactional(readOnly = true)
    public List<AtRiskStudentResponse> atRisk(String professorEmail, Long sectionId) {
        CourseSection section = sectionService.findOwnedSection(professorEmail, sectionId);
        return resultsOf(enrollmentRepository.findBySectionOrderByLastNameAscFirstNameAsc(section)).entrySet().stream()
                .filter(entry -> entry.getValue().absenceHours() >= rules.atRiskHours())
                .map(entry -> AtRiskStudentResponse.of(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingDouble(AtRiskStudentResponse::absenceHours).reversed()
                        .thenComparing(AtRiskStudentResponse::lastName))
                .toList();
    }

    public double remainingHours(double absenceHours) {
        return Math.max(0, rules.dropHours() - absenceHours);
    }

    static AbsenceCalculator.Mark markOf(AttendanceRecord record) {
        ClassMeeting meeting = record.getMeeting();
        return new AbsenceCalculator.Mark(meeting.getMeetingDate(), meeting.getSession().getStartTime(),
                meeting.getSession().getHours(), record.getStatus(), meeting.isNoClass());
    }
}
