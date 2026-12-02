package edu.cit.checkedin.attendance;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The CIT-U attendance rule numbers, read from application.properties ("checkedin.absence.*"), never from the code:
 * every 3rd late counts as an absence (FR-047), 18 absence hours drop a student (FR-050), and 12 put them on the
 * At Risk list (FR-051).
 *
 * @param latesPerAbsence how many lates make one absence (3: the 3rd, 6th, 9th... late)
 * @param dropHours       absence hours at which the enrollment becomes DROPPED
 * @param atRiskHours     absence hours from which a student is listed as At Risk
 */
@ConfigurationProperties(prefix = "checkedin.absence")
public record AbsenceRuleSettings(int latesPerAbsence, double dropHours, double atRiskHours) {
}
