package edu.cit.checkedin.attendance;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import edu.cit.checkedin.attendance.dto.AtRiskStudentResponse;

/**
 * FR-051: GET /api/professor/sections/{sectionId}/at-risk -> students with 12 or more absence hours, highest first.
 * Professors only, own sections only.
 */
@RestController
public class AbsenceController {

    private final AbsenceHoursService absenceHoursService;

    public AbsenceController(AbsenceHoursService absenceHoursService) {
        this.absenceHoursService = absenceHoursService;
    }

    @GetMapping("/api/professor/sections/{sectionId}/at-risk")
    public List<AtRiskStudentResponse> atRisk(@PathVariable Long sectionId, Authentication authentication) {
        return absenceHoursService.atRisk(authentication.getName(), sectionId);
    }
}
