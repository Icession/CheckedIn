package edu.cit.checkedin.enrollment.dto;

import java.util.List;

/** The preview of an uploaded class list (FR-025): every row with its problems, and the counts. */
public record ClassListPreviewResponse(List<ClassListPreviewRow> rows, long validCount, long skippedCount) {

    public static ClassListPreviewResponse of(List<ClassListPreviewRow> rows) {
        long valid = rows.stream().filter(ClassListPreviewRow::valid).count();
        return new ClassListPreviewResponse(rows, valid, rows.size() - valid);
    }
}
