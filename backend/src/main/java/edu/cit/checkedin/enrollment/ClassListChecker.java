package edu.cit.checkedin.enrollment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import edu.cit.checkedin.enrollment.dto.ClassListPreviewRow;
import edu.cit.checkedin.enrollment.dto.ClassListRow;

/**
 * FR-025: marks what is wrong with each class list row: missing fields, a student ID not in the format
 * 00-0000-000, the same ID twice in the file (the first one is kept), and IDs already in the section.
 * Used for the preview and again when saving, so only valid rows are ever saved (FR-026).
 */
public final class ClassListChecker {

    private static final String STUDENT_ID_FORMAT = "^\\d{2}-\\d{4}-\\d{3}$";
    private static final int MAX_NAME_LENGTH = 60;

    private ClassListChecker() {
    }

    public static List<ClassListPreviewRow> check(List<ClassListRow> rows, Set<String> idsInSection) {
        Map<String, Integer> firstRowOfId = new HashMap<>();
        List<ClassListPreviewRow> checked = new ArrayList<>();
        for (ClassListRow row : rows) {
            List<String> problems = new ArrayList<>();
            addMissing(row, problems);
            String id = row.studentNumber();
            if (!isBlank(id) && !id.matches(STUDENT_ID_FORMAT)) {
                problems.add("Student ID must look like 00-0000-000");
            } else if (!isBlank(id) && firstRowOfId.containsKey(id)) {
                problems.add("Same student ID as row " + firstRowOfId.get(id));
            } else if (!isBlank(id) && idsInSection.contains(id)) {
                problems.add("Already in this section");
            }
            if (length(row.lastName()) > MAX_NAME_LENGTH || length(row.firstName()) > MAX_NAME_LENGTH) {
                problems.add("Name longer than " + MAX_NAME_LENGTH + " characters");
            }
            if (!isBlank(id)) {
                firstRowOfId.putIfAbsent(id, row.rowNumber());
            }
            checked.add(new ClassListPreviewRow(row, problems));
        }
        return checked;
    }

    private static void addMissing(ClassListRow row, List<String> problems) {
        if (isBlank(row.studentNumber())) {
            problems.add("Missing student ID");
        }
        if (isBlank(row.lastName())) {
            problems.add("Missing last name");
        }
        if (isBlank(row.firstName())) {
            problems.add("Missing first name");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static int length(String value) {
        return value == null ? 0 : value.length();
    }
}
