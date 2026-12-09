package edu.cit.checkedin.integration;

/**
 * Thrown when an email could not be sent (email service not set up, rejected, or unreachable).
 * The caller decides what to tell the user; NFR-023 says a failed email must never stop
 * professors from checking and saving attendance.
 */
public class EmailSendingException extends RuntimeException {

    /** What the user sees when an email could not be sent (with HTTP 503): never Brevo's own error text. */
    public static final String USER_MESSAGE = "We couldn't send the email right now. Please try again in a few minutes.";

    public EmailSendingException(String message) {
        super(message);
    }

    public EmailSendingException(String message, Throwable cause) {
        super(message, cause);
    }
}
