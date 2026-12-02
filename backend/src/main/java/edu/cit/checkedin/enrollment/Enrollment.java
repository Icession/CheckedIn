package edu.cit.checkedin.enrollment;

import java.time.LocalDateTime;

import org.hibernate.annotations.Check;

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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import edu.cit.checkedin.auth.User;
import edu.cit.checkedin.section.CourseSection;

/**
 * One student on a section's class list (FR-024 – FR-028). Rows come from the professor's .xlsx file or are added
 * by hand, so the student may have no account yet: `student` stays empty until an account with the same student
 * ID exists (FR-006). `nameMismatch` flags a different last name on that account for the professor (FR-007).
 */
@Entity
@Table(name = "enrollments",
        uniqueConstraints = @UniqueConstraint(name = "enrollments_one_per_student_per_section",
                columnNames = {"section_id", "student_number"}))
@Check(name = "enrollments_student_number_format", constraints = "student_number ~ '^[0-9]{2}-[0-9]{4}-[0-9]{3}$'")
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "enrollment_id")
    private Long enrollmentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "section_id", nullable = false)
    private CourseSection section;

    // The student's account, once one with the same student ID exists (FR-006)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_user_id")
    private User student;

    @Column(name = "student_number", columnDefinition = "char(11)", nullable = false)
    private String studentNumber;

    @Column(name = "last_name", length = 60, nullable = false)
    private String lastName;

    @Column(name = "first_name", length = 60, nullable = false)
    private String firstName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 10, nullable = false)
    private EnrollmentStatus status = EnrollmentStatus.ACTIVE;

    @Column(name = "name_mismatch", nullable = false)
    private boolean nameMismatch;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Empty constructor required by JPA. */
    protected Enrollment() {
    }

    public Enrollment(CourseSection section, String studentNumber, String lastName, String firstName) {
        this.section = section;
        this.studentNumber = studentNumber;
        this.lastName = lastName;
        this.firstName = firstName;
    }

    @PrePersist
    private void recordCreationTime() {
        this.createdAt = LocalDateTime.now();
    }

    /** Links (or unlinks, with null) the student's account and flags a different last name (FR-006, FR-007). */
    public void linkStudent(User account) {
        this.student = account;
        this.nameMismatch = account != null && !sameName(account.getLastName(), lastName);
    }

    // "Dela Cruz" and " dela  cruz " are the same last name
    private static boolean sameName(String first, String second) {
        return first.trim().replaceAll("\\s+", " ").equalsIgnoreCase(second.trim().replaceAll("\\s+", " "));
    }

    // ---------- Getters and setters ----------

    public Long getEnrollmentId() {
        return enrollmentId;
    }

    public CourseSection getSection() {
        return section;
    }

    public User getStudent() {
        return student;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    public void setStudentNumber(String studentNumber) {
        this.studentNumber = studentNumber;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
    }

    public boolean isNameMismatch() {
        return nameMismatch;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
