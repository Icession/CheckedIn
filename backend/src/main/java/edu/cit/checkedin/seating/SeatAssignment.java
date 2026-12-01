package edu.cit.checkedin.seating;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import edu.cit.checkedin.enrollment.Enrollment;
import edu.cit.checkedin.layout.Seat;
import edu.cit.checkedin.section.ClassSession;

/**
 * One student on one seat in one weekly session (FR-030). Each session has its own seat plan, because lecture and
 * laboratory sessions may use different rooms. The database allows one student per seat and one seat per student
 * in a session. Removing the session, the seat or the student removes the assignment too (ON DELETE CASCADE).
 */
@Entity
@Table(name = "seat_assignments", uniqueConstraints = {
        @UniqueConstraint(name = "seat_assignments_one_student_per_seat", columnNames = {"session_id", "seat_id"}),
        @UniqueConstraint(name = "seat_assignments_one_seat_per_student", columnNames = {"session_id", "enrollment_id"})})
public class SeatAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_id")
    private Long assignmentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ClassSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Seat seat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Enrollment enrollment;

    /** Empty constructor required by JPA. */
    protected SeatAssignment() {
    }

    public SeatAssignment(ClassSession session, Seat seat, Enrollment enrollment) {
        this.session = session;
        this.seat = seat;
        this.enrollment = enrollment;
    }

    public Long getAssignmentId() {
        return assignmentId;
    }

    public ClassSession getSession() {
        return session;
    }

    public Seat getSeat() {
        return seat;
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }
}
