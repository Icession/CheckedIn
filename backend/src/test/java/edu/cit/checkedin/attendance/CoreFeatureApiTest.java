package edu.cit.checkedin.attendance;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import edu.cit.checkedin.attendance.dto.MeetingResponse;
import edu.cit.checkedin.attendance.dto.MeetingSummaryResponse;
import edu.cit.checkedin.attendance.dto.RecordResponse;
import edu.cit.checkedin.auth.AuthService;
import edu.cit.checkedin.auth.GitHubLoginHandler;
import edu.cit.checkedin.auth.GitHubUserService;
import edu.cit.checkedin.auth.Role;
import edu.cit.checkedin.auth.RoleService;
import edu.cit.checkedin.auth.SessionService;
import edu.cit.checkedin.auth.User;
import edu.cit.checkedin.common.PageResponse;
import edu.cit.checkedin.common.SecurityConfig;
import edu.cit.checkedin.section.ClassSessionService;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.CourseSectionRepository;
import edu.cit.checkedin.section.DeliveryMode;
import edu.cit.checkedin.section.SectionController;
import edu.cit.checkedin.section.SectionService;
import edu.cit.checkedin.section.Semester;
import edu.cit.checkedin.section.SessionScheduleChecker;
import edu.cit.checkedin.section.SessionType;

/**
 * Project Hardening: the core feature (attendance) through the real web layer: security rules, CORS, validation,
 * the JSON error format and the ownership check of SectionService. The database is faked (mocked repositories),
 * and AttendanceService is faked where the test is about the web layer, not the attendance rules.
 */
@WebMvcTest(controllers = {AttendanceController.class, SectionController.class})
@Import({SecurityConfig.class, SessionService.class, GitHubLoginHandler.class, SectionService.class})
class CoreFeatureApiTest {

    private static final String MARIA = "maria.santos@cit.edu";
    private static final String JOSE = "jose.rizal@cit.edu";
    private static final String STUDENT = "juan.delacruz@cit.edu";
    private static final String SAVE_URL = "/api/professor/meetings/10";
    private static final String VALID_BODY = """
            { "noClass": false, "records": [ { "enrollmentId": 1, "status": "LATE" } ] }""";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AttendanceService attendanceService;
    @MockBean
    private RoleService roleService;
    @MockBean
    private AuthService authService;
    @MockBean
    private GitHubUserService gitHubUserService;
    @MockBean
    private CourseSectionRepository sectionRepository;
    @MockBean
    private SessionScheduleChecker scheduleChecker;
    @MockBean
    private ClassSessionService classSessionService;

    @Test
    void saveAttendance_validRequest_returns200() throws Exception {
        when(roleService.roleFor(MARIA)).thenReturn(Role.PROFESSOR);
        when(attendanceService.saveAttendance(eq(MARIA), eq(10L), any())).thenReturn(meetingWithCruzLate());

        mockMvc.perform(put(SAVE_URL).session(signedInAs(MARIA)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meetingId").value(10))
                .andExpect(jsonPath("$.records[0].status").value("LATE"));
    }

    @Test
    void saveAttendance_missingStatus_returns400WithJsonError() throws Exception {
        when(roleService.roleFor(MARIA)).thenReturn(Role.PROFESSOR);
        String noStatus = """
                { "noClass": false, "records": [ { "enrollmentId": 1 } ] }""";

        mockMvc.perform(put(SAVE_URL).session(signedInAs(MARIA)).contentType(MediaType.APPLICATION_JSON).content(noStatus))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Every student needs a status."));
        verifyNoInteractions(attendanceService);
    }

    @Test
    void saveAttendance_unknownStatus_returns400WithJsonError() throws Exception {
        when(roleService.roleFor(MARIA)).thenReturn(Role.PROFESSOR);
        String badStatus = """
                { "noClass": false, "records": [ { "enrollmentId": 1, "status": "SLEEPING" } ] }""";

        mockMvc.perform(put(SAVE_URL).session(signedInAs(MARIA)).contentType(MediaType.APPLICATION_JSON).content(badStatus))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The data sent to the server is missing or has the wrong format. Please try again."));
        verifyNoInteractions(attendanceService);
    }

    @Test
    void saveAttendance_notSignedIn_returns401WithJsonError() throws Exception {
        mockMvc.perform(put(SAVE_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Please sign in first."));
        verifyNoInteractions(attendanceService);
    }

    @Test
    void saveAttendance_asStudent_returns403() throws Exception {
        when(roleService.roleFor(STUDENT)).thenReturn(Role.STUDENT);

        mockMvc.perform(put(SAVE_URL).session(signedInAs(STUDENT)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").exists());
        verifyNoInteractions(attendanceService);
    }

    @Test
    void getSection_anotherProfessorsSection_returns404() throws Exception {
        User maria = professor(1L, MARIA);
        User jose = professor(2L, JOSE);
        CourseSection josesSection = new CourseSection(jose, "IT342", "Systems Integration", "G02", Semester.FIRST, "2026-2027");
        ReflectionTestUtils.setField(josesSection, "sectionId", 7L);
        when(roleService.roleFor(MARIA)).thenReturn(Role.PROFESSOR);
        when(authService.requireAccount(MARIA)).thenReturn(maria);
        when(sectionRepository.findById(7L)).thenReturn(Optional.of(josesSection));

        // Maria changes the ID in the address to Jose's section: same answer as a section that doesn't exist
        mockMvc.perform(get("/api/professor/sections/7").session(signedInAs(MARIA)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("This section does not exist."));
    }

    @Test
    void listMeetings_noPageGiven_returnsFirstPageOf20() throws Exception {
        when(roleService.roleFor(MARIA)).thenReturn(Role.PROFESSOR);
        MeetingSummaryResponse dec2 = new MeetingSummaryResponse(10L, LocalDate.of(2026, 12, 2), false, 20, 1, 1, 0);
        when(attendanceService.listMeetings(MARIA, 1L, 5L, 0, 20)).thenReturn(new PageResponse<>(List.of(dec2), 0, 20, 21, 2));

        mockMvc.perform(get("/api/professor/sections/1/sessions/5/meetings").session(signedInAs(MARIA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].meetingId").value(10))
                .andExpect(jsonPath("$.totalItems").value(21))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void cors_fromTheFrontend_isAllowedWithTheCookie() throws Exception {
        mockMvc.perform(options(SAVE_URL).header("Origin", "http://localhost:5173").header("Access-Control-Request-Method", "PUT"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void cors_fromAnotherWebsite_isRefused() throws Exception {
        mockMvc.perform(options(SAVE_URL).header("Origin", "https://evil.example").header("Access-Control-Request-Method", "PUT"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    private static User professor(Long userId, String email) {
        User professor = new User(email, "Test", "Professor", Role.PROFESSOR);
        ReflectionTestUtils.setField(professor, "userId", userId);
        return professor;
    }

    private static MeetingResponse meetingWithCruzLate() {
        RecordResponse cruz = new RecordResponse(1L, "22-0000-001", "Cruz", "Ana", AttendanceStatus.LATE, false, "Maria Santos", null);
        return new MeetingResponse(10L, 1L, 5L, "IT342", "G01", LocalDate.of(2026, 12, 2), SessionType.LECTURE,
                DeliveryMode.IN_PERSON, LocalTime.of(7, 30), LocalTime.of(10, 30), false, false, List.of(cruz), null);
    }

    /** A session in which the given email is signed in, as SessionService.startSession leaves it. */
    private static MockHttpSession signedInAs(String email) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(email, null, List.of()));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }
}
