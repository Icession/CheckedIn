package edu.cit.checkedin.attendance;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import edu.cit.checkedin.section.ClassSession;
import edu.cit.checkedin.section.CourseSection;

/** Database access for class meetings (FR-036, FR-042, FR-044). */
public interface ClassMeetingRepository extends JpaRepository<ClassMeeting, Long> {

    Optional<ClassMeeting> findBySessionAndMeetingDate(ClassSession session, LocalDate meetingDate);

    Page<ClassMeeting> findBySession(ClassSession session, Pageable pageable);

    /** A session with meetings can't be removed: its attendance would be lost. */
    boolean existsBySession(ClassSession session);

    List<ClassMeeting> findBySessionSection(CourseSection section);
}
