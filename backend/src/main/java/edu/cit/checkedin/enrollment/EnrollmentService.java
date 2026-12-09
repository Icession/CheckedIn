package edu.cit.checkedin.enrollment;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import edu.cit.checkedin.enrollment.dto.EnrollmentResponse;
import edu.cit.checkedin.enrollment.dto.StudentRequest;
import edu.cit.checkedin.common.PageResponse;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.SectionService;

/**
 * A section's class list (FR-028): list it, and add, edit or remove one student by hand. A new or changed student
 * ID is linked to the student's account if it exists (FR-006, FR-007). Changes only in the professor's own,
 * non-archived sections (NFR-010); an archived section's list can still be read.
 */
@Service
public class EnrollmentService {

    private final SectionService sectionService;
    private final EnrollmentRepository enrollmentRepository;
    private final EnrollmentLinker enrollmentLinker;

    public EnrollmentService(SectionService sectionService, EnrollmentRepository enrollmentRepository,
                             EnrollmentLinker enrollmentLinker) {
        this.sectionService = sectionService;
        this.enrollmentRepository = enrollmentRepository;
        this.enrollmentLinker = enrollmentLinker;
    }

    /** One page of the class list, by last name then first name. */
    @Transactional(readOnly = true)
    public PageResponse<EnrollmentResponse> listStudents(String professorEmail, Long sectionId, int page, int size) {
        CourseSection section = sectionService.findOwnedSection(professorEmail, sectionId);
        Pageable pageable = PageResponse.request(page, size, Sort.by("lastName", "firstName", "enrollmentId"));
        return PageResponse.from(enrollmentRepository.findBySection(section, pageable), EnrollmentResponse::from);
    }

    @Transactional
    public EnrollmentResponse addStudent(String professorEmail, Long sectionId, StudentRequest request) {
        CourseSection section = editableSection(professorEmail, sectionId);
        checkNotInSection(section, request.studentNumber());
        Enrollment enrollment = new Enrollment(section, request.studentNumber(), request.lastName(), request.firstName());
        enrollmentLinker.linkAccountTo(enrollment);
        return EnrollmentResponse.from(enrollmentRepository.save(enrollment));
    }

    @Transactional
    public EnrollmentResponse updateStudent(String professorEmail, Long sectionId, Long enrollmentId,
                                            StudentRequest request) {
        CourseSection section = editableSection(professorEmail, sectionId);
        Enrollment enrollment = findInSection(section, enrollmentId);
        if (!enrollment.getStudentNumber().equals(request.studentNumber())) {
            checkNotInSection(section, request.studentNumber());
        }
        enrollment.setStudentNumber(request.studentNumber());
        enrollment.setLastName(request.lastName());
        enrollment.setFirstName(request.firstName());
        enrollmentLinker.linkAccountTo(enrollment); // the ID or the last name may have changed
        return EnrollmentResponse.from(enrollment);
    }

    @Transactional
    public void removeStudent(String professorEmail, Long sectionId, Long enrollmentId) {
        CourseSection section = editableSection(professorEmail, sectionId);
        enrollmentRepository.delete(findInSection(section, enrollmentId));
    }

    private CourseSection editableSection(String professorEmail, Long sectionId) {
        CourseSection section = sectionService.findOwnedSection(professorEmail, sectionId);
        sectionService.requireNotArchived(section);
        return section;
    }

    private Enrollment findInSection(CourseSection section, Long enrollmentId) {
        return enrollmentRepository.findByEnrollmentIdAndSection(enrollmentId, section)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "This student is not on this class list. Please reload the page."));
    }

    private void checkNotInSection(CourseSection section, String studentNumber) {
        if (enrollmentRepository.existsBySectionAndStudentNumber(section, studentNumber)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Student ID " + studentNumber + " is already on this class list.");
        }
    }
}
