package edu.cit.checkedin.enrollment.dto;

/** FR-026: how many students were added and how many rows were skipped. */
public record ImportResultResponse(int added, int skipped) {
}
