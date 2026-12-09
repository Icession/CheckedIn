package edu.cit.checkedin.attendance;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edu.cit.checkedin.attendance.dto.MeetingResponse;
import edu.cit.checkedin.attendance.dto.MeetingSummaryResponse;
import edu.cit.checkedin.attendance.dto.SaveAttendanceRequest;
import edu.cit.checkedin.attendance.dto.StartMeetingRequest;
import edu.cit.checkedin.common.PageResponse;

/**
 * Attendance (FR-036 – FR-045). Professors only (/api/professor/**), own sections only.
 *
 * GET  /api/professor/sections/{sectionId}/sessions/{sessionId}/meetings   -> the session's meetings, newest first
 * POST /api/professor/sections/{sectionId}/sessions/{sessionId}/meetings   { date } -> start (or open) that meeting
 * GET  /api/professor/meetings/{meetingId}                                 -> the meeting with records and seat plan
 * PUT  /api/professor/meetings/{meetingId}                                 { noClass, records } -> "Save Attendance"
 */
@RestController
public class AttendanceController {

    private static final String SESSION_MEETINGS = "/api/professor/sections/{sectionId}/sessions/{sessionId}/meetings";

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping(SESSION_MEETINGS)
    public PageResponse<MeetingSummaryResponse> listMeetings(@PathVariable Long sectionId, @PathVariable Long sessionId,
                                                             @RequestParam(defaultValue = "0") int page,
                                                             @RequestParam(defaultValue = "20") int size,
                                                             Authentication authentication) {
        return attendanceService.listMeetings(authentication.getName(), sectionId, sessionId, page, size);
    }

    @PostMapping(SESSION_MEETINGS)
    public MeetingResponse startMeeting(@PathVariable Long sectionId, @PathVariable Long sessionId,
                                        @Valid @RequestBody StartMeetingRequest request, Authentication authentication) {
        return attendanceService.startMeeting(authentication.getName(), sectionId, sessionId, request.date());
    }

    @GetMapping("/api/professor/meetings/{meetingId}")
    public MeetingResponse getMeeting(@PathVariable Long meetingId, Authentication authentication) {
        return attendanceService.getMeeting(authentication.getName(), meetingId);
    }

    @PutMapping("/api/professor/meetings/{meetingId}")
    public MeetingResponse saveAttendance(@PathVariable Long meetingId, @Valid @RequestBody SaveAttendanceRequest request,
                                          Authentication authentication) {
        return attendanceService.saveAttendance(authentication.getName(), meetingId, request);
    }
}
