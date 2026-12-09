package edu.cit.checkedin.enrollment;

import java.io.IOException;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import edu.cit.checkedin.common.PageResponse;
import edu.cit.checkedin.enrollment.dto.ClassListPreviewResponse;
import edu.cit.checkedin.enrollment.dto.EnrollmentResponse;
import edu.cit.checkedin.enrollment.dto.ImportClassListRequest;
import edu.cit.checkedin.enrollment.dto.ImportResultResponse;
import edu.cit.checkedin.enrollment.dto.StudentRequest;

/**
 * A section's class list (FR-024 – FR-028). Professors only (SecurityConfig: /api/professor/**), own sections only.
 *
 * GET    /api/professor/sections/{sectionId}/students                     -> the class list
 * POST   /api/professor/sections/{sectionId}/students                     -> add one student
 * PUT    /api/professor/sections/{sectionId}/students/{enrollmentId}      -> edit one student
 * DELETE /api/professor/sections/{sectionId}/students/{enrollmentId}      -> remove one student
 * POST   /api/professor/sections/{sectionId}/students/import/preview      (.xlsx file) -> rows with their problems
 * POST   /api/professor/sections/{sectionId}/students/import              { rows } -> { added, skipped }
 * GET    /api/professor/class-list-template                               -> blank .xlsx with the headers
 */
@RestController
public class ClassListController {

    private static final String STUDENTS = "/api/professor/sections/{sectionId}/students";

    private final EnrollmentService enrollmentService;
    private final ClassListService classListService;

    public ClassListController(EnrollmentService enrollmentService, ClassListService classListService) {
        this.enrollmentService = enrollmentService;
        this.classListService = classListService;
    }

    @GetMapping(STUDENTS)
    public PageResponse<EnrollmentResponse> listStudents(@PathVariable Long sectionId,
                                                         @RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "50") int size,
                                                         Authentication authentication) {
        return enrollmentService.listStudents(authentication.getName(), sectionId, page, size);
    }

    @PostMapping(STUDENTS)
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse addStudent(@PathVariable Long sectionId, @Valid @RequestBody StudentRequest request,
                                         Authentication authentication) {
        return enrollmentService.addStudent(authentication.getName(), sectionId, request);
    }

    @PutMapping(STUDENTS + "/{enrollmentId}")
    public EnrollmentResponse updateStudent(@PathVariable Long sectionId, @PathVariable Long enrollmentId,
                                            @Valid @RequestBody StudentRequest request, Authentication authentication) {
        return enrollmentService.updateStudent(authentication.getName(), sectionId, enrollmentId, request);
    }

    @DeleteMapping(STUDENTS + "/{enrollmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeStudent(@PathVariable Long sectionId, @PathVariable Long enrollmentId,
                              Authentication authentication) {
        enrollmentService.removeStudent(authentication.getName(), sectionId, enrollmentId);
    }

    @PostMapping(STUDENTS + "/import/preview")
    public ClassListPreviewResponse previewImport(@PathVariable Long sectionId,
                                                  @RequestParam(value = "file", required = false) MultipartFile file,
                                                  Authentication authentication) {
        return classListService.preview(authentication.getName(), sectionId, file);
    }

    @PostMapping(STUDENTS + "/import")
    public ImportResultResponse saveImport(@PathVariable Long sectionId, @Valid @RequestBody ImportClassListRequest request,
                                           Authentication authentication) {
        return classListService.save(authentication.getName(), sectionId, request);
    }

    @GetMapping("/api/professor/class-list-template")
    public ResponseEntity<byte[]> downloadTemplate() throws IOException {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"class-list-template.xlsx\"")
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .body(ClassListExcel.template());
    }
}
