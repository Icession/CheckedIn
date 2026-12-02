package edu.cit.checkedin.enrollment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import edu.cit.checkedin.enrollment.dto.ClassListPreviewRow;
import edu.cit.checkedin.enrollment.dto.ClassListRow;

/** Tests the class list preview rules (FR-025): missing fields, ID format, duplicates in the file, IDs in the section. */
class ClassListCheckerTest {

    @Test
    void marksEveryKindOfProblemAndLeavesGoodRowsValid() {
        List<ClassListPreviewRow> checked = ClassListChecker.check(List.of(
                new ClassListRow(2, "22-1234-567", "Dela Cruz", "Juan"),       // good
                new ClassListRow(3, "", "Santos", ""),                          // missing ID and first name
                new ClassListRow(4, "221234567", "Reyes", "Ana"),               // bad format
                new ClassListRow(5, "22-1234-567", "Cruz", "Juan"),             // same ID as row 2
                new ClassListRow(6, "21-0000-001", "Lim", "Ben")),              // already in the section
                Set.of("21-0000-001"));

        assertThat(checked).extracting(ClassListPreviewRow::problems).containsExactly(
                List.of(),
                List.of("Missing student ID", "Missing first name"),
                List.of("Student ID must look like 00-0000-000"),
                List.of("Same student ID as row 2"),
                List.of("Already in this section"));
        assertThat(checked.get(0).valid()).isTrue();
    }

    @Test
    void aNameLongerThanTheDatabaseColumnIsMarked() {
        List<ClassListPreviewRow> checked = ClassListChecker.check(
                List.of(new ClassListRow(2, "22-1234-567", "C".repeat(61), "Juan")), Set.of());

        assertThat(checked.get(0).problems()).containsExactly("Name longer than 60 characters");
    }
}
