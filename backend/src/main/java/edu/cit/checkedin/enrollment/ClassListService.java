package edu.cit.checkedin.enrollment;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import edu.cit.checkedin.enrollment.dto.ClassListPreviewResponse;
import edu.cit.checkedin.enrollment.dto.ClassListPreviewRow;
import edu.cit.checkedin.enrollment.dto.ImportClassListRequest;
import edu.cit.checkedin.enrollment.dto.ImportResultResponse;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.SectionService;

/**
 * Class list import (FR-024 – FR-026): upload an .xlsx of up to 5 MB, see a preview that marks the problems of
 * every row (ClassListChecker), then save only the valid rows and report how many were added and skipped.
 * Only in the professor's own, non-archived sections (NFR-010).
 */
@Service
public class ClassListService {

    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;

    private final SectionService sectionService;
    private final EnrollmentRepository enrollmentRepository;
    private final EnrollmentLinker enrollmentLinker;

    public ClassListService(SectionService sectionService, EnrollmentRepository enrollmentRepository,
                            EnrollmentLinker enrollmentLinker) {
        this.sectionService = sectionService;
        this.enrollmentRepository = enrollmentRepository;
        this.enrollmentLinker = enrollmentLinker;
    }

    /** FR-024, FR-025: reads the file and marks every row; nothing is saved yet. */
    @Transactional(readOnly = true)
    public ClassListPreviewResponse preview(String professorEmail, Long sectionId, MultipartFile file) {
        CourseSection section = editableSection(professorEmail, sectionId);
        checkFile(file);
        try {
            return ClassListPreviewResponse.of(ClassListChecker.check(ClassListExcel.read(file.getInputStream()),
                    idsIn(section)));
        } catch (IOException unreadable) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file could not be read. Please try again.");
        }
    }

    /** FR-026: checks the confirmed rows again and saves only the valid ones. */
    @Transactional
    public ImportResultResponse save(String professorEmail, Long sectionId, ImportClassListRequest request) {
        CourseSection section = editableSection(professorEmail, sectionId);
        List<ClassListPreviewRow> checked = ClassListChecker.check(request.rows(), idsIn(section));
        int added = 0;
        for (ClassListPreviewRow previewRow : checked) {
            if (previewRow.valid()) {
                Enrollment enrollment = new Enrollment(section, previewRow.row().studentNumber(),
                        previewRow.row().lastName(), previewRow.row().firstName());
                enrollmentLinker.linkAccountTo(enrollment);
                enrollmentRepository.save(enrollment);
                added++;
            }
        }
        return new ImportResultResponse(added, checked.size() - added);
    }

    private CourseSection editableSection(String professorEmail, Long sectionId) {
        CourseSection section = sectionService.findOwnedSection(professorEmail, sectionId);
        sectionService.requireNotArchived(section);
        return section;
    }

    private Set<String> idsIn(CourseSection section) {
        return enrollmentRepository.findBySectionOrderByLastNameAscFirstNameAsc(section).stream()
                .map(Enrollment::getStudentNumber).collect(Collectors.toSet());
    }

    // FR-024: an .xlsx file of at most 5 MB (bigger uploads are already stopped by spring.servlet.multipart)
    private static void checkFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please choose the class list file (.xlsx).");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!name.endsWith(".xlsx")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Please upload an Excel file ending in .xlsx. Download the template if you need one.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file is larger than 5 MB.");
        }
    }
}
