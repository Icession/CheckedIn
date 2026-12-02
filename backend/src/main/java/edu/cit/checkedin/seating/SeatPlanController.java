package edu.cit.checkedin.seating;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.cit.checkedin.seating.dto.AutoArrangeRequest;
import edu.cit.checkedin.seating.dto.PlaceStudentRequest;
import edu.cit.checkedin.seating.dto.SeatPlanResponse;

/**
 * A session's seat plan (FR-030 – FR-034). Professors only (/api/professor/**), own sections only.
 * Every call answers with the whole plan, so the page always shows what is saved.
 *
 * GET    .../seat-plan                         -> the plan
 * POST   .../seat-plan/auto-arrange            { corner, direction } -> the new plan
 * PUT    .../seat-plan/seats/{seatId}          { enrollmentId } -> move or swap
 * DELETE .../seat-plan/seats/{seatId}          -> the student on it goes to Unassigned
 */
@RestController
@RequestMapping("/api/professor/sections/{sectionId}/sessions/{sessionId}/seat-plan")
public class SeatPlanController {

    private final SeatPlanService seatPlanService;

    public SeatPlanController(SeatPlanService seatPlanService) {
        this.seatPlanService = seatPlanService;
    }

    @GetMapping
    public SeatPlanResponse getPlan(@PathVariable Long sectionId, @PathVariable Long sessionId, Authentication authentication) {
        return seatPlanService.getPlan(authentication.getName(), sectionId, sessionId);
    }

    @PostMapping("/auto-arrange")
    public SeatPlanResponse autoArrange(@PathVariable Long sectionId, @PathVariable Long sessionId,
                                        @Valid @RequestBody AutoArrangeRequest request, Authentication authentication) {
        return seatPlanService.autoArrange(authentication.getName(), sectionId, sessionId, request);
    }

    @PutMapping("/seats/{seatId}")
    public SeatPlanResponse placeStudent(@PathVariable Long sectionId, @PathVariable Long sessionId, @PathVariable Long seatId,
                                         @Valid @RequestBody PlaceStudentRequest request, Authentication authentication) {
        return seatPlanService.placeStudent(authentication.getName(), sectionId, sessionId, seatId, request.enrollmentId());
    }

    @DeleteMapping("/seats/{seatId}")
    public SeatPlanResponse unassignSeat(@PathVariable Long sectionId, @PathVariable Long sessionId, @PathVariable Long seatId,
                                         Authentication authentication) {
        return seatPlanService.unassignSeat(authentication.getName(), sectionId, sessionId, seatId);
    }
}
