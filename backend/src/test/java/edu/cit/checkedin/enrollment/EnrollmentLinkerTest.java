package edu.cit.checkedin.enrollment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import edu.cit.checkedin.auth.Role;
import edu.cit.checkedin.auth.User;
import edu.cit.checkedin.auth.UserRepository;

/** Tests linking class list entries and student accounts by student ID (FR-006) and the last-name flag (FR-007). */
@ExtendWith(MockitoExtension.class)
class EnrollmentLinkerTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private EnrollmentLinker linker;

    @Test
    void aStudentAddedToTheListIsLinkedToTheExistingAccount() {
        User juan = student("22-1234-567", "Dela Cruz");
        when(userRepository.findByStudentNumber("22-1234-567")).thenReturn(Optional.of(juan));
        Enrollment enrollment = new Enrollment(null, "22-1234-567", " dela  cruz ", "Juan");

        linker.linkAccountTo(enrollment);

        assertThat(enrollment.getStudent()).isSameAs(juan);
        assertThat(enrollment.isNameMismatch()).isFalse(); // capitals and spaces don't matter
    }

    @Test
    void withoutAnAccountTheEntryStaysUnlinked() {
        when(userRepository.findByStudentNumber("22-1234-567")).thenReturn(Optional.empty());
        Enrollment enrollment = new Enrollment(null, "22-1234-567", "Dela Cruz", "Juan");

        linker.linkAccountTo(enrollment);

        assertThat(enrollment.getStudent()).isNull();
        assertThat(enrollment.isNameMismatch()).isFalse();
    }

    @Test
    void aStudentWhoLinksTheirIdLaterGetsEveryEntryAndADifferentLastNameIsFlagged() {
        User juan = student("22-1234-567", "Dela Cruz");
        Enrollment it342 = new Enrollment(null, "22-1234-567", "Dela Cruz", "Juan");
        Enrollment it343 = new Enrollment(null, "22-1234-567", "Santos", "Juan");
        when(enrollmentRepository.findByStudentNumber("22-1234-567")).thenReturn(List.of(it342, it343));

        linker.linkEnrollmentsOf(juan);

        assertThat(it342.getStudent()).isSameAs(juan);
        assertThat(it343.getStudent()).isSameAs(juan);
        assertThat(it342.isNameMismatch()).isFalse();
        assertThat(it343.isNameMismatch()).isTrue();
        verify(enrollmentRepository).save(it343);
    }

    private static User student(String studentNumber, String lastName) {
        User user = new User(studentNumber.replace("-", "") + "@cit.edu", "Juan", lastName, Role.STUDENT);
        user.linkStudentNumber(studentNumber);
        return user;
    }
}
