package edu.cit.checkedin.attendance;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import edu.cit.checkedin.enrollment.Enrollment;

/** Database access for attendance records (FR-037 – FR-042) and absence hours (FR-046 – FR-049). */
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    List<AttendanceRecord> findByMeeting(ClassMeeting meeting);

    List<AttendanceRecord> findByMeetingIn(Collection<ClassMeeting> meetings);

    /** All records of these students, for absence hours (FR-046) and the student page (FR-060). */
    List<AttendanceRecord> findByEnrollmentIn(Collection<Enrollment> enrollments);
}
