package edu.cit.checkedin.enrollment.dto;

/**
 * One row of an uploaded class list (FR-024), exactly as read from the file (cleaned of extra spaces).
 * The same shape comes back from the browser when the professor confirms the preview; it is checked again then.
 *
 * @param rowNumber the row number in the Excel sheet, for the messages
 */
public record ClassListRow(int rowNumber, String studentNumber, String lastName, String firstName) {
}
