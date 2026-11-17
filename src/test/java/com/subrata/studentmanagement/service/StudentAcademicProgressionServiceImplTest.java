package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionRequestDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionResponseDTO;
import com.subrata.studentmanagement.dto.StudentAcademicProgressionUpdateDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.AcademicProgressionResult;
import com.subrata.studentmanagement.entity.AcademicSession;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.StudentAcademicProgression;
import com.subrata.studentmanagement.entity.StudentEnrollment;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.exception.StudentAcademicProgressionAlreadyExistsException;
import com.subrata.studentmanagement.exception.StudentEnrollmentNotCompletedException;
import com.subrata.studentmanagement.repository.StudentAcademicProgressionRepository;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudentAcademicProgressionServiceImplTest {
    private static final Long ENROLLMENT_ID = 100L;
    private static final Long STUDENT_ID = 50L;
    private static final Long GROUP_ID = 40L;
    private static final Long PROGRESSION_ID = 200L;
    private static final LocalDate ENROLLMENT_DATE =
            LocalDate.of(2026, 7, 1);
    private static final LocalDate RESULT_DATE =
            LocalDate.of(2026, 12, 20);
    @Mock
    private StudentAcademicProgressionRepository progressionRepository;
    @Mock
    private StudentEnrollmentRepository enrollmentRepository;
    @Mock
    private EntityManager entityManager;
    @InjectMocks
    private StudentAcademicProgressionServiceImpl progressionService;
    private Student student;
    private Department department;
    private AcademicSession session;
    private Semester semester;
    private AcademicGroup group;
    private StudentEnrollment enrollment;
    private StudentAcademicProgression progression;
    @BeforeEach
    void setUp() {
        student = new Student(
                "Subrata Mallick",
                "subrata@example.com",
                "CSE",
                1,
                "9876543210"
        );
        student.setId(STUDENT_ID);
        department = new Department();
        department.setId(1L);
        department.setDepartmentCode("CSE");
        department.setDepartmentName(
                "Computer Science and Engineering"
        );
        department.setActive(true);
        session = new AcademicSession();
        session.setId(20L);
        session.setSessionName("2026-2027");
        session.setStartDate(LocalDate.of(2026, 7, 1));
        session.setEndDate(LocalDate.of(2027, 6, 30));
        session.setActive(true);
        semester = new Semester();
        semester.setId(30L);
        semester.setAcademicSession(session);
        semester.setSemesterNumber(1);
        semester.setSemesterName("Semester 1");
        semester.setStartDate(LocalDate.of(2026, 7, 1));
        semester.setEndDate(LocalDate.of(2026, 12, 31));
        semester.setActive(true);
        group = new AcademicGroup();
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        group.setDepartment(department);
        group.setSemester(semester);
        group.setActive(true);
        enrollment = new StudentEnrollment();
        ReflectionTestUtils.setField(
                enrollment,
                "id",
                ENROLLMENT_ID
        );
        enrollment.setStudent(student);
        enrollment.setAcademicGroup(group);
        enrollment.setEnrollmentDate(ENROLLMENT_DATE);
        enrollment.setStatus(StudentEnrollmentStatus.COMPLETED);
        progression = new StudentAcademicProgression();
        ReflectionTestUtils.setField(
                progression,
                "id",
                PROGRESSION_ID
        );
        progression.setStudentEnrollment(enrollment);
        progression.setResult(AcademicProgressionResult.PROMOTED);
        progression.setResultDate(RESULT_DATE);
        progression.setRemarks("Passed successfully");
        when(enrollmentRepository.findByIdForUpdate(ENROLLMENT_ID))
                .thenReturn(Optional.of(enrollment));
        when(progressionRepository.existsByStudentEnrollmentId(
                ENROLLMENT_ID
        )).thenReturn(false);
        when(progressionRepository.save(
                any(StudentAcademicProgression.class)
        )).thenAnswer(invocation -> {
            StudentAcademicProgression saved =
                    invocation.getArgument(0);
            ReflectionTestUtils.setField(
                    saved,
                    "id",
                    PROGRESSION_ID
            );
            return saved;
        });
        when(progressionRepository.findByIdForUpdate(PROGRESSION_ID))
                .thenReturn(Optional.of(progression));
    }
    private StudentAcademicProgressionRequestDTO createRequest(
            AcademicProgressionResult result,
            LocalDate resultDate,
            String remarks
    ) {
        return new StudentAcademicProgressionRequestDTO(
                ENROLLMENT_ID,
                result,
                resultDate,
                remarks
        );
    }
    // ============================================================
    // RECORD PROGRESSION
    // ============================================================
    @Test
    void recordProgression_shouldSucceedForCompletedEnrollment() {
        StudentAcademicProgressionResponseDTO response =
                progressionService.recordProgression(
                        createRequest(
                                AcademicProgressionResult.PROMOTED,
                                RESULT_DATE,
                                "Passed successfully"
                        )
                );
        assertNotNull(response);
        assertEquals(PROGRESSION_ID, response.id());
        assertEquals(ENROLLMENT_ID, response.enrollmentId());
        assertEquals(STUDENT_ID, response.studentId());
        assertEquals("Subrata Mallick", response.studentName());
        assertEquals(GROUP_ID, response.academicGroupId());
        assertEquals(
                AcademicProgressionResult.PROMOTED,
                response.result()
        );
        assertEquals(RESULT_DATE, response.resultDate());
        assertEquals("Passed successfully", response.remarks());
        verify(enrollmentRepository).findByIdForUpdate(ENROLLMENT_ID);
        verify(progressionRepository)
                .save(any(StudentAcademicProgression.class));
        verify(entityManager).flush();
        verify(entityManager).refresh(any(StudentAcademicProgression.class));
    }
    @Test
    void recordProgression_shouldRejectActiveEnrollment() {
        enrollment.setStatus(StudentEnrollmentStatus.ACTIVE);
        StudentEnrollmentNotCompletedException exception =
                assertThrows(
                        StudentEnrollmentNotCompletedException.class,
                        () -> progressionService.recordProgression(
                                createRequest(
                                        AcademicProgressionResult.PROMOTED,
                                        RESULT_DATE,
                                        null
                                )
                        )
                );
        assertTrue(exception.getMessage().contains("ACTIVE"));
        verify(progressionRepository, never())
                .save(any(StudentAcademicProgression.class));
        verifyNoInteractions(entityManager);
    }
    @Test
    void recordProgression_shouldRejectWithdrawnEnrollment() {
        enrollment.setStatus(StudentEnrollmentStatus.WITHDRAWN);
        assertThrows(
                StudentEnrollmentNotCompletedException.class,
                () -> progressionService.recordProgression(
                        createRequest(
                                AcademicProgressionResult.FAILED,
                                RESULT_DATE,
                                null
                        )
                )
        );
        verify(progressionRepository, never())
                .save(any(StudentAcademicProgression.class));
        verifyNoInteractions(entityManager);
    }
    @Test
    void recordProgression_shouldRejectDuplicateProgression() {
        when(progressionRepository.existsByStudentEnrollmentId(
                ENROLLMENT_ID
        )).thenReturn(true);
        assertThrows(
                StudentAcademicProgressionAlreadyExistsException.class,
                () -> progressionService.recordProgression(
                        createRequest(
                                AcademicProgressionResult.PROMOTED,
                                RESULT_DATE,
                                null
                        )
                )
        );
        verify(progressionRepository, never())
                .save(any(StudentAcademicProgression.class));
        verifyNoInteractions(entityManager);
    }
    @Test
    void recordProgression_shouldRejectResultDateBeforeEnrollmentDate() {
        LocalDate invalidDate = ENROLLMENT_DATE.minusDays(1);
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> progressionService.recordProgression(
                        createRequest(
                                AcademicProgressionResult.PROMOTED,
                                invalidDate,
                                null
                        )
                )
        );
        assertEquals(
                "Result date cannot be earlier than the enrollment date",
                exception.getMessage()
        );
        verify(progressionRepository, never())
                .save(any(StudentAcademicProgression.class));
        verifyNoInteractions(entityManager);
    }
    @Test
    void recordProgression_shouldAllowNullResultDate() {
        StudentAcademicProgressionResponseDTO response =
                progressionService.recordProgression(
                        createRequest(
                                AcademicProgressionResult.REPEAT,
                                null,
                                "Repeat semester"
                        )
                );
        assertNotNull(response);
        assertEquals(
                AcademicProgressionResult.REPEAT,
                response.result()
        );
        assertNull(response.resultDate());
        assertEquals("Repeat semester", response.remarks());
        verify(progressionRepository)
                .save(any(StudentAcademicProgression.class));
    }
    // ============================================================
    // UPDATE / CORRECT PROGRESSION
    // ============================================================
    @Test
    void updateProgression_shouldAllowCorrectionForCompletedEnrollment() {
        StudentAcademicProgressionUpdateDTO request =
                new StudentAcademicProgressionUpdateDTO(
                        AcademicProgressionResult.FAILED,
                        RESULT_DATE,
                        "Corrected result"
                );
        StudentAcademicProgressionResponseDTO response =
                progressionService.updateProgression(
                        PROGRESSION_ID,
                        request
                );
        assertNotNull(response);
        assertEquals(
                AcademicProgressionResult.FAILED,
                response.result()
        );
        assertEquals("Corrected result", response.remarks());
        verify(progressionRepository)
                .findByIdForUpdate(PROGRESSION_ID);
        verify(enrollmentRepository)
                .findByIdForUpdate(ENROLLMENT_ID);
        verify(progressionRepository).save(progression);
        verify(entityManager).flush();
        verify(entityManager).refresh(progression);
    }
    @Test
    void updateProgression_shouldRejectWhenEnrollmentIsNoLongerCompleted() {
        enrollment.setStatus(StudentEnrollmentStatus.WITHDRAWN);
        StudentAcademicProgressionUpdateDTO request =
                new StudentAcademicProgressionUpdateDTO(
                        AcademicProgressionResult.FAILED,
                        RESULT_DATE,
                        "Corrected result"
                );
        assertThrows(
                StudentEnrollmentNotCompletedException.class,
                () -> progressionService.updateProgression(
                        PROGRESSION_ID,
                        request
                )
        );
        verify(progressionRepository, never()).save(any());
        verifyNoInteractions(entityManager);
    }
    @Test
    void updateProgression_shouldRejectResultDateBeforeEnrollmentDate() {
        StudentAcademicProgressionUpdateDTO request =
                new StudentAcademicProgressionUpdateDTO(
                        AcademicProgressionResult.FAILED,
                        ENROLLMENT_DATE.minusDays(1),
                        "Invalid date"
                );
        assertThrows(
                IllegalArgumentException.class,
                () -> progressionService.updateProgression(
                        PROGRESSION_ID,
                        request
                )
        );
        verify(progressionRepository, never()).save(any());
        verifyNoInteractions(entityManager);
    }
}