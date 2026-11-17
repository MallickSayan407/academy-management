package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.AcademicSessionRequestDTO;
import com.subrata.studentmanagement.dto.AcademicSessionResponseDTO;
import com.subrata.studentmanagement.entity.AcademicSession;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.exception.AcademicSessionAlreadyExistsException;
import com.subrata.studentmanagement.exception.AcademicSessionNotFoundException;
import com.subrata.studentmanagement.repository.AcademicSessionRepository;
import com.subrata.studentmanagement.repository.SemesterRepository;
import com.subrata.studentmanagement.service.impl.AcademicSessionServiceImpl;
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
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class AcademicSessionServiceImplTest {
    @Mock
    private AcademicSessionRepository academicSessionRepository;
    @Mock
    private SemesterRepository semesterRepository;
    @Mock
    private AcademicActivationLockService activationLockService;
    @InjectMocks
    private AcademicSessionServiceImpl academicSessionService;
    private AcademicSession academicSession;
    private AcademicSessionRequestDTO requestDTO;
    @BeforeEach
    void setUp() {
        academicSession = new AcademicSession();
        academicSession.setId(1L);
        academicSession.setSessionName("2026-2027");
        academicSession.setStartDate(LocalDate.of(2026, 7, 1));
        academicSession.setEndDate(LocalDate.of(2027, 6, 30));
        academicSession.setActive(false);
        requestDTO = new AcademicSessionRequestDTO(
                "2026-2027",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2027, 6, 30)
        );
    }
    // ============================================================
    // CREATE ACADEMIC SESSION
    // ============================================================
    @Test
    void createAcademicSession_shouldCreateSuccessfully() {
        when(academicSessionRepository.findBySessionNameIgnoreCase("2026-2027"))
                .thenReturn(Optional.empty());
        when(academicSessionRepository.saveAndFlush(any(AcademicSession.class)))
                .thenAnswer(invocation -> {
                    AcademicSession saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });
        AcademicSessionResponseDTO response =
                academicSessionService.createAcademicSession(requestDTO);
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("2026-2027", response.sessionName());
        assertFalse(response.active());
        verify(academicSessionRepository)
                .findBySessionNameIgnoreCase("2026-2027");
        verify(academicSessionRepository)
                .saveAndFlush(any(AcademicSession.class));
    }
    @Test
    void createAcademicSession_shouldTrimSessionName() {
        AcademicSessionRequestDTO input = new AcademicSessionRequestDTO(
                "  2026-2027  ",
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2027, 6, 30)
        );
        when(academicSessionRepository.findBySessionNameIgnoreCase("2026-2027"))
                .thenReturn(Optional.empty());
        when(academicSessionRepository.saveAndFlush(any(AcademicSession.class)))
                .thenAnswer(invocation -> {
                    AcademicSession saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });
        AcademicSessionResponseDTO response =
                academicSessionService.createAcademicSession(input);
        assertEquals("2026-2027", response.sessionName());
        verify(academicSessionRepository)
                .saveAndFlush(any(AcademicSession.class));
    }
    @Test
    void createAcademicSession_shouldRejectDuplicateName() {
        when(academicSessionRepository.findBySessionNameIgnoreCase("2026-2027"))
                .thenReturn(Optional.of(academicSession));
        assertThrows(
                AcademicSessionAlreadyExistsException.class,
                () -> academicSessionService.createAcademicSession(requestDTO)
        );
        verify(academicSessionRepository, never())
                .saveAndFlush(any(AcademicSession.class));
    }
    @Test
    void createAcademicSession_shouldTranslateConcurrentDuplicateNameViolation() {
        when(academicSessionRepository.findBySessionNameIgnoreCase("2026-2027"))
                .thenReturn(Optional.empty());
        ConstraintViolationException violation =
                new ConstraintViolationException(
                        "Duplicate academic session name",
                        null,
                        "uk_academic_session_name"
                );
        when(academicSessionRepository.saveAndFlush(any(AcademicSession.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        violation
                ));
        assertThrows(
                AcademicSessionAlreadyExistsException.class,
                () -> academicSessionService.createAcademicSession(requestDTO)
        );
    }
    @Test
    void createAcademicSession_shouldPropagateUnrelatedIntegrityViolation() {
        when(academicSessionRepository.findBySessionNameIgnoreCase("2026-2027"))
                .thenReturn(Optional.empty());
        ConstraintViolationException violation =
                new ConstraintViolationException(
                        "Different database constraint",
                        null,
                        "uk_another_constraint"
                );
        when(academicSessionRepository.saveAndFlush(any(AcademicSession.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Database constraint violation",
                        violation
                ));
        assertThrows(
                DataIntegrityViolationException.class,
                () -> academicSessionService.createAcademicSession(requestDTO)
        );
    }
    // ============================================================
    // INVALID CREATE REQUESTS
    // ============================================================
    @Test
    void createAcademicSession_shouldRejectNullRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.createAcademicSession(null)
        );
        verifyNoInteractions(academicSessionRepository);
    }
    @Test
    void createAcademicSession_shouldRejectBlankName() {
        AcademicSessionRequestDTO invalidRequest =
                new AcademicSessionRequestDTO(
                        "   ",
                        LocalDate.of(2026, 7, 1),
                        LocalDate.of(2027, 6, 30)
                );
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.createAcademicSession(invalidRequest)
        );
        verifyNoInteractions(academicSessionRepository);
    }
    @Test
    void createAcademicSession_shouldRejectNameLongerThan20Characters() {
        AcademicSessionRequestDTO invalidRequest =
                new AcademicSessionRequestDTO(
                        "2026-2027-ACADEMIC-SESSION",
                        LocalDate.of(2026, 7, 1),
                        LocalDate.of(2027, 6, 30)
                );
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.createAcademicSession(invalidRequest)
        );
        verifyNoInteractions(academicSessionRepository);
    }
    @Test
    void createAcademicSession_shouldRejectInvalidDateRange() {
        AcademicSessionRequestDTO invalidRequest =
                new AcademicSessionRequestDTO(
                        "2026-2027",
                        LocalDate.of(2027, 6, 30),
                        LocalDate.of(2026, 7, 1)
                );
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.createAcademicSession(invalidRequest)
        );
        verifyNoInteractions(academicSessionRepository);
    }
    @Test
    void createAcademicSession_shouldRejectEqualStartAndEndDates() {
        LocalDate date = LocalDate.of(2026, 7, 1);
        AcademicSessionRequestDTO invalidRequest =
                new AcademicSessionRequestDTO("2026-2027", date, date);
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.createAcademicSession(invalidRequest)
        );
        verifyNoInteractions(academicSessionRepository);
    }
    // ============================================================
    // GET ACADEMIC SESSION BY ID
    // ============================================================
    @Test
    void getAcademicSessionById_shouldReturnSession() {
        when(academicSessionRepository.findById(1L))
                .thenReturn(Optional.of(academicSession));
        AcademicSessionResponseDTO response =
                academicSessionService.getAcademicSessionById(1L);
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("2026-2027", response.sessionName());
        verify(academicSessionRepository).findById(1L);
    }
    @Test
    void getAcademicSessionById_shouldThrowWhenNotFound() {
        when(academicSessionRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicSessionNotFoundException.class,
                () -> academicSessionService.getAcademicSessionById(999L)
        );
        verify(academicSessionRepository).findById(999L);
    }
    @Test
    void getAcademicSessionById_shouldRejectInvalidId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.getAcademicSessionById(0L)
        );
        verifyNoInteractions(academicSessionRepository);
    }
    // ============================================================
    // UPDATE ACADEMIC SESSION
    // ============================================================
    @Test
    void updateAcademicSession_shouldUpdateSuccessfully() {
        AcademicSessionRequestDTO updateRequest =
                new AcademicSessionRequestDTO(
                        "2026-2027 Revised",
                        LocalDate.of(2026, 6, 1),
                        LocalDate.of(2027, 7, 31)
                );
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(academicSessionRepository.findBySessionNameIgnoreCase(
                "2026-2027 Revised"
        )).thenReturn(Optional.empty());
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of());
        when(academicSessionRepository.saveAndFlush(any(AcademicSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicSessionResponseDTO response =
                academicSessionService.updateAcademicSession(1L, updateRequest);
        assertEquals("2026-2027 Revised", response.sessionName());
        assertEquals(LocalDate.of(2026, 6, 1), response.startDate());
        assertEquals(LocalDate.of(2027, 7, 31), response.endDate());
        verify(academicSessionRepository).saveAndFlush(academicSession);
    }
    @Test
    void updateAcademicSession_shouldRejectWhenSessionNotFound() {
        when(academicSessionRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicSessionNotFoundException.class,
                () -> academicSessionService.updateAcademicSession(
                        999L,
                        requestDTO
                )
        );
        verify(academicSessionRepository, never())
                .saveAndFlush(any(AcademicSession.class));
    }
    @Test
    void updateAcademicSession_shouldRejectDateRangeExcludingExistingSemester() {
        Semester semester = new Semester();
        semester.setSemesterNumber(1);
        semester.setStartDate(LocalDate.of(2026, 7, 1));
        semester.setEndDate(LocalDate.of(2026, 12, 31));
        AcademicSessionRequestDTO updateRequest =
                new AcademicSessionRequestDTO(
                        "2026-2027",
                        LocalDate.of(2026, 8, 1),
                        LocalDate.of(2027, 6, 30)
                );
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(academicSessionRepository.findBySessionNameIgnoreCase("2026-2027"))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findAllByAcademicSessionId(1L))
                .thenReturn(List.of(semester));
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.updateAcademicSession(
                        1L,
                        updateRequest
                )
        );
        verify(academicSessionRepository, never())
                .saveAndFlush(any(AcademicSession.class));
    }
    // ============================================================
    // ACTIVATE / DEACTIVATE ACADEMIC SESSION
    // ============================================================
    @Test
    void updateAcademicSessionStatus_shouldActivateSession() {
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(academicSessionRepository.findActiveSessionForUpdate())
                .thenReturn(Optional.empty());
        when(academicSessionRepository.saveAndFlush(any(AcademicSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicSessionResponseDTO response =
                academicSessionService.updateAcademicSessionStatus(1L, true);
        assertTrue(response.active());
        verify(activationLockService).acquireActivationLock();
        verify(academicSessionRepository).saveAndFlush(academicSession);
    }
    @Test
    void updateAcademicSessionStatus_shouldDeactivatePreviousActiveSession() {
        AcademicSession previousSession = new AcademicSession();
        previousSession.setId(2L);
        previousSession.setSessionName("2025-2026");
        previousSession.setStartDate(LocalDate.of(2025, 7, 1));
        previousSession.setEndDate(LocalDate.of(2026, 6, 30));
        previousSession.setActive(true);
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(academicSessionRepository.findActiveSessionForUpdate())
                .thenReturn(Optional.of(previousSession));
        when(academicSessionRepository.saveAndFlush(any(AcademicSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicSessionResponseDTO response =
                academicSessionService.updateAcademicSessionStatus(1L, true);
        assertTrue(response.active());
        assertFalse(previousSession.isActive());
        verify(activationLockService).acquireActivationLock();
        verify(semesterRepository).findActiveSemesterForUpdate(2L);
        verify(academicSessionRepository).saveAndFlush(previousSession);
        verify(academicSessionRepository).saveAndFlush(academicSession);
    }
    @Test
    void updateAcademicSessionStatus_shouldDeactivateSessionAndItsActiveSemester() {
        academicSession.setActive(true);
        Semester activeSemester = new Semester();
        activeSemester.setId(10L);
        activeSemester.setSemesterNumber(1);
        activeSemester.setActive(true);
        when(academicSessionRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(academicSession));
        when(semesterRepository.findActiveSemesterForUpdate(1L))
                .thenReturn(Optional.of(activeSemester));
        when(academicSessionRepository.saveAndFlush(any(AcademicSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AcademicSessionResponseDTO response =
                academicSessionService.updateAcademicSessionStatus(1L, false);
        assertFalse(response.active());
        assertFalse(activeSemester.isActive());
        verify(activationLockService).acquireActivationLock();
        verify(semesterRepository).saveAndFlush(activeSemester);
        verify(academicSessionRepository).saveAndFlush(academicSession);
    }
    @Test
    void updateAcademicSessionStatus_shouldRejectUnknownSession() {
        when(academicSessionRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicSessionNotFoundException.class,
                () -> academicSessionService.updateAcademicSessionStatus(
                        999L,
                        true
                )
        );
        verify(activationLockService).acquireActivationLock();
        verify(academicSessionRepository, never())
                .saveAndFlush(any(AcademicSession.class));
    }
    // ============================================================
    // GET ACTIVE ACADEMIC SESSION
    // ============================================================
    @Test
    void getActiveAcademicSession_shouldReturnActiveSession() {
        academicSession.setActive(true);
        when(academicSessionRepository.findByActiveTrue())
                .thenReturn(Optional.of(academicSession));
        Optional<AcademicSessionResponseDTO> response =
                academicSessionService.getActiveAcademicSession();
        assertTrue(response.isPresent());
        assertEquals("2026-2027", response.get().sessionName());
        assertTrue(response.get().active());
        verify(academicSessionRepository).findByActiveTrue();
    }
    @Test
    void getActiveAcademicSession_shouldReturnEmptyWhenNoneExists() {
        when(academicSessionRepository.findByActiveTrue())
                .thenReturn(Optional.empty());
        Optional<AcademicSessionResponseDTO> response =
                academicSessionService.getActiveAcademicSession();
        assertTrue(response.isEmpty());
    }
    // ============================================================
    // PAGINATION
    // ============================================================
    @Test
    void getAllAcademicSessions_shouldReturnPaginatedSessions() {
        Page<AcademicSession> sessionPage =
                new PageImpl<>(
                        List.of(academicSession),
                        PageRequest.of(0, 5),
                        1
                );
        when(academicSessionRepository.findAll(any(Pageable.class)))
                .thenReturn(sessionPage);
        Page<AcademicSessionResponseDTO> response =
                academicSessionService.getAllAcademicSessions(
                        0,
                        5,
                        "id",
                        "asc"
                );
        assertEquals(1, response.getContent().size());
        assertEquals(0, response.getNumber());
        assertEquals(5, response.getSize());
        assertEquals(1, response.getTotalElements());
        verify(academicSessionRepository).findAll(any(Pageable.class));
    }
    @Test
    void getAllAcademicSessions_shouldRejectNegativePage() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.getAllAcademicSessions(
                        -1,
                        5,
                        "id",
                        "asc"
                )
        );
        verifyNoInteractions(academicSessionRepository);
    }
    @Test
    void getAllAcademicSessions_shouldRejectInvalidPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.getAllAcademicSessions(
                        0,
                        0,
                        "id",
                        "asc"
                )
        );
        verifyNoInteractions(academicSessionRepository);
    }
    @Test
    void getAllAcademicSessions_shouldRejectPageSizeGreaterThan100() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.getAllAcademicSessions(
                        0,
                        101,
                        "id",
                        "asc"
                )
        );
        verifyNoInteractions(academicSessionRepository);
    }
    @Test
    void getAllAcademicSessions_shouldRejectInvalidSortField() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.getAllAcademicSessions(
                        0,
                        5,
                        "invalid",
                        "asc"
                )
        );
        verifyNoInteractions(academicSessionRepository);
    }
    @Test
    void getAllAcademicSessions_shouldRejectInvalidSortDirection() {
        assertThrows(
                IllegalArgumentException.class,
                () -> academicSessionService.getAllAcademicSessions(
                        0,
                        5,
                        "id",
                        "random"
                )
        );
        verifyNoInteractions(academicSessionRepository);
    }
}