package edu.cit.checkedin.enrollment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import edu.cit.checkedin.enrollment.dto.ClassListRow;

/** Tests reading class list .xlsx files and the blank template (FR-024, FR-028) with real Excel files made by POI. */
class ClassListExcelTest {

    @Test
    void readsTheThreeColumnsInAnyOrderAndCapitalsAndSkipsEmptyRows() throws IOException {
        byte[] file = workbook(new String[][] {
                {"last name", "STUDENT ID", "First Name"},
                {"  Dela   Cruz ", "22-1234-567", "Juan"},
                {"", "", ""},
                {"Santos", "22-7654-321", "Ma. Cristina"},
        });

        List<ClassListRow> rows = ClassListExcel.read(new ByteArrayInputStream(file));

        assertThat(rows).containsExactly(
                new ClassListRow(2, "22-1234-567", "Dela Cruz", "Juan"),
                new ClassListRow(4, "22-7654-321", "Santos", "Ma. Cristina"));
    }

    @Test
    void aMissingHeaderGetsAPlainMessage() throws IOException {
        byte[] file = workbook(new String[][] {{"ID", "Surname", "Given name"}, {"22-1234-567", "Cruz", "Juan"}});

        assertThatThrownBy(() -> ClassListExcel.read(new ByteArrayInputStream(file)))
                .hasMessageContaining("The first row must have the columns Student ID, Last Name and First Name.");
    }

    @Test
    void aFileThatIsNotAnXlsxGetsAPlainMessage() {
        byte[] notExcel = "Student ID,Last Name,First Name".getBytes();

        assertThatThrownBy(() -> ClassListExcel.read(new ByteArrayInputStream(notExcel)))
                .hasMessageContaining("can't be read as an Excel (.xlsx) file");
    }

    @Test
    void theTemplateHasTheThreeHeadersAndNoStudents() throws IOException {
        List<ClassListRow> rows = ClassListExcel.read(new ByteArrayInputStream(ClassListExcel.template()));

        assertThat(rows).isEmpty(); // the headers were found, and there are no rows
    }

    private static byte[] workbook(String[][] cells) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Class list");
            for (int r = 0; r < cells.length; r++) {
                Row row = sheet.createRow(r);
                for (int c = 0; c < cells[r].length; c++) {
                    row.createCell(c).setCellValue(cells[r][c]);
                }
            }
            workbook.write(bytes);
            return bytes.toByteArray();
        }
    }
}
