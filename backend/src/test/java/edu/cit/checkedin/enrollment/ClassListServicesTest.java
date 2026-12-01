package edu.cit.checkedin.enrollment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import edu.cit.checkedin.enrollment.dto.ClassListRow;
import edu.cit.checkedin.enrollment.dto.ImportClassListRequest;
import edu.cit.checkedin.enrollment.dto.ImportResultResponse;
import edu.cit.checkedin.enrollment.dto.StudentRequest;
import edu.cit.checkedin.section.CourseSection;
import edu.cit.checkedin.section.SectionService;

/** Tests saving an imported class list (FR-026) and adding, editing and removing one student (FR-028). */
@ExtendWith(MockitoExtension.class)
class ClassListServicesTest {

    private static final String PROFESSOR = "maria.santos@cit.edu";

    @Mock
    private SectionService sectionService;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private EnrollmentLinker enrollmentLinker;
    @Mock
    private CourseSection section;
    private ClassListService classListService;
    private EnrollmentService enrollmentService;

    @BeforeEach
    void setUp() {
        classListService = new ClassListService(sectionService, enrollmentRepository, enrollmentLinker);
        enrollmentService = new EnrollmentService(sectionService, enrollmentRepository, enrollmentLinker);
        when(sectionService.findOwnedSection(PROFESSOR, 1L)).thenReturn(section);
    }

    @Test
    void savingAnImportKeepsOnlyTheValidRowsAndCountsThem() {
        when(enrollmentRepository.findBySectionOrderByLastNameAscFirstNameAsc(section)).thenReturn(List.of());
        List<ClassListRow> rows = List.of(new ClassListRow(2, "22-1234-567", "Dela Cruz", "Juan"),
                new ClassListRow(3, "bad-id", "Santos", "Ana"), new ClassListRow(4, "22-7654-321", "Reyes", "Ben"));

        ImportResultResponse result = classListService.save(PROFESSOR, 1L, new ImportClassListRequest(rows));

        assertThat(result).isEqualTo(new ImportResultResponse(2, 1));
        verify(enrollmentRepository, times(2)).save(any(Enrollment.class));
        verify(enrollmentLinker, times(2)).linkAccountTo(any(Enrollment.class));
    }

    @Test
    void onlyAnXlsxFileIsPreviewed() {
        MockMultipartFile csv = new MockMultipartFile("file", "list.csv", "text/csv", "a,b,c".getBytes());

        assertThatThrownBy(() -> classListService.preview(PROFESSOR, 1L, csv))
                .hasMessageContaining("Please upload an Excel file ending in .xlsx.");
    }

    @Test
    void anArchivedSectionsListCanNotBeChanged() {
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "This section is archived."))
                .when(sectionService).requireNotArchived(section);

        assertThatThrownBy(() -> enrollmentService.addStudent(PROFESSOR, 1L, juan()))
                .hasMessageContaining("archived");
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void theSameStudentIdCanNotBeAddedTwice() {
        when(enrollmentRepository.existsBySectionAndStudentNumber(section, "22-1234-567")).thenReturn(true);

        assertThatThrownBy(() -> enrollmentService.addStudent(PROFESSOR, 1L, juan()))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("Student ID 22-1234-567 is already on this class list.");
    }

    @Test
    void editingAStudentSavesTheNewDetailsAndLinksAgain() {
        Enrollment enrollment = new Enrollment(section, "22-1234-567", "Cruz", "Juan");
        when(enrollmentRepository.findByEnrollmentIdAndSection(7L, section)).thenReturn(Optional.of(enrollment));

        enrollmentService.updateStudent(PROFESSOR, 1L, 7L, new StudentRequest("22-1234-567", " Dela  Cruz ", "Juan"));

        assertThat(enrollment.getLastName()).isEqualTo("Dela Cruz");
        verify(enrollmentLinker).linkAccountTo(enrollment);
    }

    @Test
    void aStudentFromAnotherSectionCanNotBeRemoved() {
        when(enrollmentRepository.findByEnrollmentIdAndSection(99L, section)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.removeStudent(PROFESSOR, 1L, 99L))
                .hasMessageContaining("This student is not on this class list.");
        verify(enrollmentRepository, never()).delete(any());
    }

    private static StudentRequest juan() {
        return new StudentRequest("22-1234-567", "Dela Cruz", "Juan");
    }
}
