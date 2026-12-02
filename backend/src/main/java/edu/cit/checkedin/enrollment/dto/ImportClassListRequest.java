package edu.cit.checkedin.enrollment.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** JSON for saving a previewed class list (FR-026): the rows the preview showed. They are all checked again. */
public record ImportClassListRequest(
        @NotNull(message = "There are no rows to save. Please upload the class list again.")
        @Size(max = 1000, message = "A class list can have at most 1000 rows.")
        List<ClassListRow> rows) {
}
