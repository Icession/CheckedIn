package edu.cit.checkedin.attendance;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import edu.cit.checkedin.section.ClassSession;

/**
 * One class meeting: a weekly session on one date (FR-036), with an attendance record for each student.
 * At most one per session per date (database rule). "No Class" (FR-044, e.g. a holiday) means it is not counted.
 */
@Entity
@Table(name = "class_meetings",
        uniqueConstraints = @UniqueConstraint(name = "class_meetings_one_per_session_per_date",
                columnNames = {"session_id", "meeting_date"}))
public class ClassMeeting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "meeting_id")
    private Long meetingId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ClassSession session;

    @Column(name = "meeting_date", nullable = false)
    private LocalDate meetingDate;

    @Column(name = "no_class", nullable = false)
    private boolean noClass;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Empty constructor required by JPA. */
    protected ClassMeeting() {
    }

    public ClassMeeting(ClassSession session, LocalDate meetingDate) {
        this.session = session;
        this.meetingDate = meetingDate;
    }

    @PrePersist
    private void recordCreationTime() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getMeetingId() {
        return meetingId;
    }

    public ClassSession getSession() {
        return session;
    }

    public LocalDate getMeetingDate() {
        return meetingDate;
    }

    public boolean isNoClass() {
        return noClass;
    }

    public void setNoClass(boolean noClass) {
        this.noClass = noClass;
    }
}
