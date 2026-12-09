package edu.cit.checkedin.enrollment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import edu.cit.checkedin.section.CourseSection;

/** Database access for class lists (FR-024 – FR-028) and linking students to them (FR-006). */
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    List<Enrollment> findBySectionOrderByLastNameAscFirstNameAsc(CourseSection section);

    /** One page of a class list (the order comes from the Pageable). */
    Page<Enrollment> findBySection(CourseSection section, Pageable pageable);

    Optional<Enrollment> findByEnrollmentIdAndSection(Long enrollmentId, CourseSection section);

    boolean existsBySectionAndStudentNumber(CourseSection section, String studentNumber);

    /** E.g. the ACTIVE students, who get seats (FR-031) and new class meetings (FR-036). */
    List<Enrollment> findBySectionAndStatus(CourseSection section, EnrollmentStatus status);

    /** FR-059: the class list entries linked to a student's account. */
    List<Enrollment> findByStudent(edu.cit.checkedin.auth.User student);

    /** Every class list entry with this student ID, in any section (to link a student's account, FR-006). */
    List<Enrollment> findByStudentNumber(String studentNumber);
}
