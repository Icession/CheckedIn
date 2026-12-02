package edu.cit.checkedin.enrollment;

import org.springframework.stereotype.Component;

import edu.cit.checkedin.auth.User;
import edu.cit.checkedin.auth.UserRepository;

/**
 * FR-006, FR-007: links class list entries and student accounts that have the same student ID, whichever comes
 * first. When the professor adds a student, the existing account is linked; when a student links their ID on
 * sign-in, every class list entry with that ID is linked. A different last name is flagged for the professor.
 */
@Component
public class EnrollmentLinker {

    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    public EnrollmentLinker(EnrollmentRepository enrollmentRepository, UserRepository userRepository) {
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
    }

    /** A new or edited class list entry: link the account with its student ID, if there is one. */
    public void linkAccountTo(Enrollment enrollment) {
        enrollment.linkStudent(userRepository.findByStudentNumber(enrollment.getStudentNumber()).orElse(null));
    }

    /** A student just linked their student ID: link every class list entry with that ID. */
    public void linkEnrollmentsOf(User student) {
        for (Enrollment enrollment : enrollmentRepository.findByStudentNumber(student.getStudentNumber())) {
            enrollment.linkStudent(student);
            enrollmentRepository.save(enrollment);
        }
    }
}
