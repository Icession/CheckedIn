package edu.cit.checkedin.seating;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import edu.cit.checkedin.layout.Seat;
import edu.cit.checkedin.section.ClassSession;

/** Database access for seat plans (FR-030 – FR-034, FR-022). */
public interface SeatAssignmentRepository extends JpaRepository<SeatAssignment, Long> {

    List<SeatAssignment> findBySession(ClassSession session);

    /** FR-022: students sitting on seats that a layout change would remove, in any session using the layout. */
    List<SeatAssignment> findBySeatIn(Collection<Seat> seats);

    // A new auto-arrange, or a new layout for the session: the old plan goes
    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM SeatAssignment a WHERE a.session = :session")
    void deleteBySession(ClassSession session);
}
