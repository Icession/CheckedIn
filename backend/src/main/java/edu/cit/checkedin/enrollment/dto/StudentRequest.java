package edu.cit.checkedin.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import edu.cit.checkedin.auth.NameRules;

/**
 * JSON for adding or editing one student on a class list by hand (FR-028).
 *
 * @param studentNumber the student ID, 00-0000-000 (FR-005)
 * @param lastName      the last name as on the school's list (compared with the account's for FR-007)
 * @param firstName     the first name
 */
public record StudentRequest(
        @NotBlank(message = "Please enter the student ID.")
        @Pattern(regexp = "^$|^[0-9]{2}-[0-9]{4}-[0-9]{3}$",
                message = "The student ID must look like 00-0000-000, for example 22-1234-567.")
        String studentNumber,

        @NotBlank(message = "Please enter the student's last name.")
        @Size(max = 60, message = "The last name can have at most 60 characters.")
        String lastName,

        @NotBlank(message = "Please enter the student's first name.")
        @Size(max = 60, message = "The first name can have at most 60 characters.")
        String firstName) {

    public StudentRequest {
        studentNumber = studentNumber == null ? null : studentNumber.trim();
        lastName = NameRules.cleanUp(lastName);
        firstName = NameRules.cleanUp(firstName);
    }
}
