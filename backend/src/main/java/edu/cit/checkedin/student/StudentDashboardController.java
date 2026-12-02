package edu.cit.checkedin.student;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.cit.checkedin.auth.AuthService;
import edu.cit.checkedin.student.dto.StudentDashboardResponse;
import edu.cit.checkedin.student.dto.StudentEnrollmentResponse;

/**
 * The student's dashboard. Covers FR-008: only students may call it (the rule is in
 * SecurityConfig; anyone else gets HTTP 403), and FR-059 – FR-061: the student's classes, attendance and
 * absence hours.
 *
 * GET /api/student/dashboard             -> { firstName, lastName, studentNumber }
 * GET /api/student/dashboard/enrollments -> the student's classes with meetings and absence hours
 */
@RestController
@RequestMapping("/api/student/dashboard")
public class StudentDashboardController {

    private final AuthService authService;
    private final StudentAttendanceService studentAttendanceService;

    public StudentDashboardController(AuthService authService, StudentAttendanceService studentAttendanceService) {
        this.authService = authService;
        this.studentAttendanceService = studentAttendanceService;
    }

    @GetMapping
    public StudentDashboardResponse getDashboard(Authentication authentication) {
        return StudentDashboardResponse.from(authService.requireStudentWithId(authentication.getName()));
    }

    @GetMapping("/enrollments")
    public List<StudentEnrollmentResponse> getEnrollments(Authentication authentication) {
        return studentAttendanceService.myEnrollments(authentication.getName());
    }
}
