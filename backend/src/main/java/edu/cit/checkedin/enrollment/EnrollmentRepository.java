package edu.cit.checkedin.enrollment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import edu.cit.checkedin.section.CourseSection;

/** Database access for class lists (FR-024 – FR-028) and linking students to them (FR-006). */
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    List<Enrollment> findBySectionOrderByLastNameAscFirstNameAsc(CourseSection section);

    Optional<Enrollment> findByEnrollmentIdAndSection(Long enrollmentId, CourseSection section);

    boolean existsBySectionAndStudentNumber(CourseSection section, String studentNumber);

    /** Every class list entry with this student ID, in any section (to link a student's account, FR-006). */
    List<Enrollment> findByStudentNumber(String studentNumber);
}
