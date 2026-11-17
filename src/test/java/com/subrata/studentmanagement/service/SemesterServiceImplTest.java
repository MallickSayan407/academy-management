package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.SemesterRequestDTO;
import com.subrata.studentmanagement.dto.SemesterResponseDTO;
import com.subrata.studentmanagement.entity.AcademicSession;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.exception.AcademicSessionNotFoundException;
import com.subrata.studentmanagement.exception.SemesterAlreadyExistsException;
import com.subrata.studentmanagement.exception.SemesterNotFoundException;
import com.subrata.studentmanagement.repository.AcademicSessionRepository;
import com.subrata.studentmanagement.repository.SemesterRepository;
import com.subrata.studentmanagement.service.impl.SemesterServiceImpl;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class SemesterServiceImplTest {
    @Mock
    private SemesterRepository semesterRepository;
    @Mock
    private AcademicSessionRepository academicSessionRepository;
    @Mock
    private AcademicActivationLockService activationLockService;
    @InjectMocks
    private SemesterServiceImpl semesterService;
    private AcademicSession academicSession;
    private Semester semester;
    private SemesterRequestDTO requestDTO;
    @BeforeEach
    void setUp() {
        academicSession = new AcademicSession();
        academicSession.setId(1L);
        academicSession.setSessionName("2026-2027");
        academicSession.setStartDate(LocalDate.of(2026, 7, 1));
        academicSession.setEndDate(LocalDate.of(2027, 6, 30));
        academicSession.setActive(true);
        semester = new Semester();
        semester.setId(10L);
        semester.setAcademicSession(academicSession);
        semester.setSemesterNumber(1);
        semester.setSemesterName("Semester 1");
        semester.setStartDate(LocalDate.of(2026, 7, 1));
        semester.setEndDate(LocalDate.of(2026, 12, 31));
        semester.setActive(false);
        requestDTO = new SemesterRequestDTO(
                1L,
                1,
                "Semester 1",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 12, 31)
        );
    }
    // ============================================================
    // CREATE SEMESTER
    // ============================================================
    @Test
    void createSemester_shouldCreateSuccessfully() {
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of());
        when(semesterRepository.saveAndFlush(any(Semester.class)))
                .thenAnswer(invocation -> {
                    Semester saved = invocation.getArgument(0);
                    saved.setId(10L);
                    return saved;
                });
        SemesterResponseDTO response =
                semesterService.createSemester(requestDTO);
        assertNotNull(response);
        assertEquals(10L, response.id());
        assertEquals(1L, response.academicSessionId());
        assertEquals("2026-2027", response.academicSessionName());
        assertEquals(1, response.semesterNumber());
        assertEquals("Semester 1", response.semesterName());
        assertFalse(response.active());
        verify(academicSessionRepository).findByIdForUpdate(1L);
        verify(semesterRepository).saveAndFlush(any(Semester.class));
    }
    @Test
    void createSemester_shouldTrimSemesterName() {
        SemesterRequestDTO input = new SemesterRequestDTO(
                1L,
                1,
                "  Semester 1  ",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of());
        when(semesterRepository.saveAndFlush(any(Semester.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        SemesterResponseDTO response =
                semesterService.createSemester(input);
        assertEquals("Semester 1", response.semesterName());
    }
    @Test
    void createSemester_shouldRejectUnknownAcademicSession() {
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicSessionNotFoundException.class,
                () -> semesterService.createSemester(requestDTO)
        );
        verify(semesterRepository, never())
                .saveAndFlush(any(Semester.class));
    }
    @Test
    void createSemester_shouldRejectDuplicateSemesterNumber() {
        Semester existing = new Semester();
        existing.setId(11L);
        existing.setAcademicSession(academicSession);
        existing.setSemesterNumber(1);
        existing.setSemesterName("Existing Semester");
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of(existing));
        assertThrows(
                SemesterAlreadyExistsException.class,
                () -> semesterService.createSemester(requestDTO)
        );
        verify(semesterRepository, never())
                .saveAndFlush(any(Semester.class));
    }
    @Test
    void createSemester_shouldTranslateConcurrentDuplicateViolation() {
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of());
        ConstraintViolationException violation =
                new ConstraintViolationException(
                        "Duplicate semester number",
                        null,
                        "uk_semester_session_number"
                );
        when(semesterRepository.saveAndFlush(any(Semester.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        violation
                ));
        assertThrows(
                SemesterAlreadyExistsException.class,
                () -> semesterService.createSemester(requestDTO)
        );
    }
    @Test
    void createSemester_shouldPropagateUnrelatedIntegrityViolation() {
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of());
        ConstraintViolationException violation =
                new ConstraintViolationException(
                        "Different constraint",
                        null,
                        "another_constraint"
                );
        when(semesterRepository.saveAndFlush(any(Semester.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        violation
                ));
        assertThrows(
                DataIntegrityViolationException.class,
                () -> semesterService.createSemester(requestDTO)
        );
    }
    @Test
    void createSemester_shouldRejectSemesterOutsideSessionDates() {
        SemesterRequestDTO invalid = new SemesterRequestDTO(
                1L,
                1,
                "Semester 1",
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.createSemester(invalid)
        );
        verify(semesterRepository, never())
                .saveAndFlush(any(Semester.class));
    }
    @Test
    void createSemester_shouldRejectEndDateAfterSession() {
        SemesterRequestDTO invalid = new SemesterRequestDTO(
                1L,
                1,
                "Semester 1",
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 7, 1)
        );
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.createSemester(invalid)
        );
    }
    @Test
    void createSemester_shouldRejectNullRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.createSemester(null)
        );
        verifyNoInteractions(
                academicSessionRepository,
                semesterRepository
        );
    }
    @Test
    void createSemester_shouldRejectInvalidSessionId() {
        SemesterRequestDTO invalid = new SemesterRequestDTO(
                0L,
                1,
                "Semester 1",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 12, 31)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.createSemester(invalid)
        );
        verifyNoInteractions(academicSessionRepository);
    }
    @Test
    void createSemester_shouldRejectBlankName() {
        SemesterRequestDTO invalid = new SemesterRequestDTO(
                1L,
                1,
                "   ",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.createSemester(invalid)
        );
    }
    @Test
    void createSemester_shouldRejectNameLongerThan50Characters() {
        SemesterRequestDTO invalid = new SemesterRequestDTO(
                1L,
                1,
                "A".repeat(51),
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.createSemester(invalid)
        );
    }
    @Test
    void createSemester_shouldRejectZeroSemesterNumber() {
        SemesterRequestDTO invalid = new SemesterRequestDTO(
                1L,
                0,
                "Semester 1",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.createSemester(invalid)
        );
    }
    @Test
    void createSemester_shouldRejectInvalidDateRange() {
        SemesterRequestDTO invalid = new SemesterRequestDTO(
                1L,
                1,
                "Semester 1",
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 7, 1)
        );
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.createSemester(invalid)
        );
    }
    // ============================================================
    // GET SEMESTERS
    // ============================================================
    @Test
    void getSemesterById_shouldReturnSemester() {
        when(semesterRepository.findById(10L))
                .thenReturn(Optional.of(semester));
        SemesterResponseDTO response =
                semesterService.getSemesterById(10L);
        assertEquals(10L, response.id());
        assertEquals(1L, response.academicSessionId());
        assertEquals("2026-2027", response.academicSessionName());
        assertEquals("Semester 1", response.semesterName());
    }
    @Test
    void getSemesterById_shouldRejectUnknownId() {
        when(semesterRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                SemesterNotFoundException.class,
                () -> semesterService.getSemesterById(999L)
        );
    }
    @Test
    void getSemesterById_shouldRejectInvalidId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.getSemesterById(0L)
        );
        verifyNoInteractions(semesterRepository);
    }
    @Test
    void getAllSemesters_shouldReturnPage() {
        Page<Semester> semesterPage = new PageImpl<>(
                List.of(semester),
                PageRequest.of(0, 5),
                1
        );
        when(semesterRepository.findAll(any(PageRequest.class)))
                .thenReturn(semesterPage);
        Page<SemesterResponseDTO> response =
                semesterService.getAllSemesters(
                        0, 5, "semesterNumber", "asc"
                );
        assertEquals(1, response.getTotalElements());
        assertEquals("Semester 1", response.getContent().get(0).semesterName());
    }
    @Test
    void getAllSemesters_shouldRejectNegativePage() {
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.getAllSemesters(
                        -1, 5, "id", "asc"
                )
        );
    }
    @Test
    void getAllSemesters_shouldRejectInvalidPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.getAllSemesters(
                        0, 101, "id", "asc"
                )
        );
    }
    @Test
    void getAllSemesters_shouldRejectInvalidSortField() {
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.getAllSemesters(
                        0, 5, "academicSession.password", "asc"
                )
        );
    }
    @Test
    void getAllSemesters_shouldRejectInvalidSortDirection() {
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.getAllSemesters(
                        0, 5, "id", "sideways"
                )
        );
    }
    // ============================================================
    // UPDATE SEMESTER
    // ============================================================
    @Test
    void updateSemester_shouldUpdateSuccessfully() {
        SemesterRequestDTO updatedRequest = new SemesterRequestDTO(
                1L,
                2,
                "Semester 2",
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 6, 30)
        );
        when(semesterRepository.findById(10L))
                .thenReturn(Optional.of(semester));
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(semester));
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of(semester));
        when(semesterRepository.saveAndFlush(any(Semester.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        SemesterResponseDTO response =
                semesterService.updateSemester(10L, updatedRequest);
        assertEquals(2, response.semesterNumber());
        assertEquals("Semester 2", response.semesterName());
        assertEquals(LocalDate.of(2027, 1, 1), response.startDate());
        assertEquals(LocalDate.of(2027, 6, 30), response.endDate());
        assertEquals(1L, response.academicSessionId());
    }
    @Test
    void updateSemester_shouldRejectAcademicSessionReassignment() {
        SemesterRequestDTO reassignment = new SemesterRequestDTO(
                2L,
                1,
                "Semester 1",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(semesterRepository.findById(10L))
                .thenReturn(Optional.of(semester));
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(semester));
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.updateSemester(10L, reassignment)
        );
        verify(semesterRepository, never())
                .saveAndFlush(any(Semester.class));
    }
    @Test
    void updateSemester_shouldRejectSemesterOutsideSessionDates() {
        SemesterRequestDTO invalid = new SemesterRequestDTO(
                1L,
                1,
                "Semester 1",
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 12, 31)
        );
        when(semesterRepository.findById(10L))
                .thenReturn(Optional.of(semester));
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(semester));
        assertThrows(
                IllegalArgumentException.class,
                () -> semesterService.updateSemester(10L, invalid)
        );
    }
    @Test
    void updateSemester_shouldRejectUnknownSemester() {
        when(semesterRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                SemesterNotFoundException.class,
                () -> semesterService.updateSemester(999L, requestDTO)
        );
    }
    @Test
    void updateSemester_shouldRejectUnknownParentSession() {
        when(semesterRepository.findById(10L))
                .thenReturn(Optional.of(semester));
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicSessionNotFoundException.class,
                () -> semesterService.updateSemester(10L, requestDTO)
        );
        verify(semesterRepository, never()).findByIdForUpdate(10L);
    }
    // ============================================================
    // SEMESTER ACTIVATION AND DEACTIVATION
    // ============================================================
    @Test
    void updateSemesterStatus_shouldActivateSemester() {
        when(semesterRepository.findById(10L))
                .thenReturn(Optional.of(semester));
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(semester));
        when(semesterRepository.findActiveSemesterForUpdate(1L))
                .thenReturn(Optional.empty());
        when(semesterRepository.saveAndFlush(any(Semester.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        SemesterResponseDTO response =
                semesterService.updateSemesterStatus(10L, true);
        assertTrue(response.active());
        verify(activationLockService).acquireActivationLock();
    }
    @Test
    void updateSemesterStatus_shouldDeactivatePreviousActiveSemester() {
        Semester previous = new Semester();
        previous.setId(11L);
        previous.setAcademicSession(academicSession);
        previous.setSemesterNumber(2);
        previous.setSemesterName("Semester 2");
        previous.setStartDate(LocalDate.of(2027, 1, 1));
        previous.setEndDate(LocalDate.of(2027, 6, 30));
        previous.setActive(true);
        when(semesterRepository.findById(10L))
                .thenReturn(Optional.of(semester));
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(semester));
        when(semesterRepository.findActiveSemesterForUpdate(1L))
                .thenReturn(Optional.of(previous));
        when(semesterRepository.saveAndFlush(any(Semester.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        SemesterResponseDTO response =
                semesterService.updateSemesterStatus(10L, true);
        assertTrue(response.active());
        assertFalse(previous.isActive());
        verify(semesterRepository).saveAndFlush(previous);
    }
    @Test
    void updateSemesterStatus_shouldRejectActivationWhenSessionInactive() {
        academicSession.setActive(false);
        when(semesterRepository.findById(10L))
                .thenReturn(Optional.of(semester));
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(semester));
        assertThrows(
                IllegalStateException.class,
                () -> semesterService.updateSemesterStatus(10L, true)
        );
        verify(semesterRepository, never())
                .findActiveSemesterForUpdate(1L);
        verify(semesterRepository, never())
                .saveAndFlush(any(Semester.class));
    }
    @Test
    void updateSemesterStatus_shouldDeactivateSemester() {
        semester.setActive(true);
        when(semesterRepository.findById(10L))
                .thenReturn(Optional.of(semester));
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(semester));
        when(semesterRepository.saveAndFlush(any(Semester.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        SemesterResponseDTO response =
                semesterService.updateSemesterStatus(10L, false);
        assertFalse(response.active());
        verify(activationLockService).acquireActivationLock();
    }
    @Test
    void updateSemesterStatus_shouldRejectUnknownSemester() {
        when(semesterRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                SemesterNotFoundException.class,
                () -> semesterService.updateSemesterStatus(999L, true)
        );
        verify(activationLockService).acquireActivationLock();
    }
    // ============================================================
    // SEMESTERS BY ACADEMIC SESSION
    // ============================================================
    @Test
    void getSemestersByAcademicSession_shouldReturnSemesters() {
        when(academicSessionRepository.findById(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of(semester));
        List<SemesterResponseDTO> response =
                semesterService.getSemestersByAcademicSession(1L);
        assertEquals(1, response.size());
        assertEquals("Semester 1", response.get(0).semesterName());
    }
    @Test
    void getActiveSemestersByAcademicSession_shouldReturnOnlyActive() {
        Semester activeSemester = new Semester();
        activeSemester.setId(12L);
        activeSemester.setAcademicSession(academicSession);
        activeSemester.setSemesterNumber(2);
        activeSemester.setSemesterName("Semester 2");
        activeSemester.setStartDate(LocalDate.of(2027, 1, 1));
        activeSemester.setEndDate(LocalDate.of(2027, 6, 30));
        activeSemester.setActive(true);
        when(academicSessionRepository.findById(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of(semester, activeSemester));
        List<SemesterResponseDTO> response =
                semesterService.getActiveSemestersByAcademicSession(1L);
        assertEquals(1, response.size());
        assertEquals(12L, response.get(0).id());
        assertTrue(response.get(0).active());
    }
    @Test
    void getSemestersByAcademicSession_shouldRejectUnknownSession() {
        when(academicSessionRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicSessionNotFoundException.class,
                () -> semesterService.getSemestersByAcademicSession(999L)
        );
        verify(semesterRepository, never())
                .findAllByAcademicSessionId(anyLong());
    }
}