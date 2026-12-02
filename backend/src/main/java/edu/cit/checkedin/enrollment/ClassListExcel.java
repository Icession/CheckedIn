package edu.cit.checkedin.enrollment;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import edu.cit.checkedin.auth.NameRules;
import edu.cit.checkedin.enrollment.dto.ClassListRow;

/**
 * Reads and writes class list .xlsx files with Apache POI (FR-024, FR-028 template).
 * The first non-empty row must hold the headers Student ID, Last Name and First Name, in any order and any
 * capitals; every following non-empty row is a student. Cells are read as shown in Excel (DataFormatter).
 */
public final class ClassListExcel {

    static final List<String> HEADERS = List.of("Student ID", "Last Name", "First Name");
    static final int MAX_ROWS = 1000;

    private ClassListExcel() {
    }

    /** The rows of the first sheet. 400 with a plain message for a file that is not a usable class list. */
    public static List<ClassListRow> read(InputStream file) {
        try (Workbook workbook = new XSSFWorkbook(file)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            Map<String, Integer> columns = null;
            List<ClassListRow> rows = new ArrayList<>();
            for (Row row : sheet) {
                if (isEmpty(row, formatter)) {
                    continue;
                }
                if (columns == null) {
                    columns = findColumns(row, formatter);
                    continue;
                }
                if (rows.size() == MAX_ROWS) {
                    throw badFile("A class list can have at most " + MAX_ROWS + " students.");
                }
                rows.add(new ClassListRow(row.getRowNum() + 1, cell(row, columns.get("student id"), formatter),
                        cell(row, columns.get("last name"), formatter), cell(row, columns.get("first name"), formatter)));
            }
            if (columns == null) {
                throw badFile("The file is empty. Download the template and fill it in.");
            }
            return rows;
        } catch (IOException | RuntimeException notAnXlsx) {
            if (notAnXlsx instanceof ResponseStatusException problem) {
                throw problem;
            }
            throw badFile("This file can't be read as an Excel (.xlsx) file. Download the template and fill it in.");
        }
    }

    /** A blank class list with the three headers, to download (FR-028). */
    public static byte[] template() throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Class list");
            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.size(); i++) {
                header.createCell(i).setCellValue(HEADERS.get(i));
                sheet.setColumnWidth(i, 20 * 256);
            }
            workbook.write(bytes);
            return bytes.toByteArray();
        }
    }

    // Header text -> column number; all three headers must be there
    private static Map<String, Integer> findColumns(Row headerRow, DataFormatter formatter) {
        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < headerRow.getLastCellNum(); i++) {
            columns.put(cell(headerRow, i, formatter).toLowerCase(), i);
        }
        for (String header : HEADERS) {
            if (!columns.containsKey(header.toLowerCase())) {
                throw badFile("The first row must have the columns Student ID, Last Name and First Name. "
                        + "Download the template to see how.");
            }
        }
        return columns;
    }

    private static String cell(Row row, int column, DataFormatter formatter) {
        return NameRules.cleanUp(formatter.formatCellValue(row.getCell(column)));
    }

    private static boolean isEmpty(Row row, DataFormatter formatter) {
        for (int i = 0; i < Math.max(row.getLastCellNum(), 0); i++) {
            if (!cell(row, i, formatter).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static ResponseStatusException badFile(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
