package edu.cit.checkedin.layout;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Database access for room layouts. Spring Data writes the SQL from the method names.
 * "@EntityGraph" loads the cells and the creator in the same query, so building the
 * response does not need one extra query per layout.
 */
public interface RoomLayoutRepository extends JpaRepository<RoomLayout, Long> {

    /**
     * FR-021: one page of the layouts of every professor whose room name contains the text. Only the creator is
     * loaded with it: loading the cells too would make the database return every cell before paging.
     */
    @EntityGraph(attributePaths = "createdBy")
    Page<RoomLayout> findByRoomNameContainingIgnoreCase(String text, Pageable pageable);

    /** One layout with all its cells and its creator. */
    @EntityGraph(attributePaths = {"seats", "createdBy"})
    Optional<RoomLayout> findWithSeatsByLayoutId(Long layoutId);

    /** FR-021: room names are unique, so this finds the one layout of a room (used for the duplicate message). */
    @EntityGraph(attributePaths = "createdBy")
    Optional<RoomLayout> findByRoomName(String roomName);
}
