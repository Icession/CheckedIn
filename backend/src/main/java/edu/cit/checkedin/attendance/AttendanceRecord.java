package edu.cit.checkedin.attendance;

import java.time.LocalDateTime;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import edu.cit.checkedin.auth.User;
import edu.cit.checkedin.enrollment.Enrollment;

/**
 * One student's status in one class meeting (FR-037, FR-038). Starts as PRESENT. Keeps who made the latest change
 * and when (FR-042). One record per student per meeting (database rule); removing the student from the class list
 * removes their records (ON DELETE CASCADE).
 */
@Entity
@Table(name = "attendance_records",
        uniqueConstraints = @UniqueConstraint(name = "attendance_records_one_per_student_per_meeting",
                columnNames = {"meeting_id", "enrollment_id"}))
public class AttendanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "record_id")
    private Long recordId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meeting_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ClassMeeting meeting;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Enrollment enrollment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 10, nullable = false)
    private AttendanceStatus status = AttendanceStatus.PRESENT;

    // FR-042: the latest change
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** Empty constructor required by JPA. */
    protected AttendanceRecord() {
    }

    /** FR-037: a new record is PRESENT. */
    public AttendanceRecord(ClassMeeting meeting, Enrollment enrollment) {
        this.meeting = meeting;
        this.enrollment = enrollment;
    }

    /** Sets a new status and remembers who and when (FR-042); the same status changes nothing. */
    public void changeStatus(AttendanceStatus newStatus, User professor, LocalDateTime now) {
        if (newStatus != status) {
            this.status = newStatus;
            this.updatedBy = professor;
            this.updatedAt = now;
        }
    }

    public Long getRecordId() {
        return recordId;
    }

    public ClassMeeting getMeeting() {
        return meeting;
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public User getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
