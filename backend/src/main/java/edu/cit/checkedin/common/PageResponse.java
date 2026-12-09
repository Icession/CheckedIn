package edu.cit.checkedin.common;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * One page of a list that can grow (room layouts, a class list, a session's meetings): the items, plus what the
 * page needs for its Prev / Next buttons. Pages are counted from 0. Covers NFR-016 (lists stay fast as data grows).
 */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    // A bigger page would make one request slow again
    public static final int MAX_SIZE = 100;

    /** The page the client asked for (?page=0&size=20), checked: a broken value is a 400 with a plain message. */
    public static Pageable request(int page, int size, Sort sort) {
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The page must be 0 or more, and the page size from 1 to " + MAX_SIZE + ".");
        }
        return PageRequest.of(page, size, sort);
    }

    /** Turns a database page of entities into a page of response DTOs. */
    public static <E, T> PageResponse<T> from(Page<E> found, Function<E, T> toResponse) {
        return new PageResponse<>(found.getContent().stream().map(toResponse).toList(), found.getNumber(),
                found.getSize(), found.getTotalElements(), found.getTotalPages());
    }
}
