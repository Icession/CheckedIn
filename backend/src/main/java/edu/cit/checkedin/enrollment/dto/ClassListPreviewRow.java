package edu.cit.checkedin.enrollment.dto;

import java.util.List;

/** A class list row with what is wrong with it (FR-025); a row with no problems is saved (FR-026). */
public record ClassListPreviewRow(ClassListRow row, List<String> problems) {

    public boolean valid() {
        return problems.isEmpty();
    }
}
