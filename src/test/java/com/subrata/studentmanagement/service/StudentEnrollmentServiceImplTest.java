package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.StudentEnrollmentRequestDTO;
import com.subrata.studentmanagement.dto.StudentEnrollmentResponseDTO;
import com.subrata.studentmanagement.entity.AcademicGroup;
import com.subrata.studentmanagement.entity.AcademicSession;
import com.subrata.studentmanagement.entity.Department;
import com.subrata.studentmanagement.entity.Semester;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.StudentEnrollment;
import com.subrata.studentmanagement.entity.StudentEnrollmentStatus;
import com.subrata.studentmanagement.exception.StudentAlreadyEnrolledException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.AcademicSessionRepository;
import com.subrata.studentmanagement.repository.SemesterRepository;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import com.subrata.studentmanagement.repository.StudentRepository;
import com.subrata.studentmanagement.service.impl.StudentEnrollmentServiceImpl;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudentEnrollmentServiceImplTest {
    private static final Long STUDENT_ID = 50L;
    private static final Long SESSION_ID = 20L;
    private static final Long SEMESTER_ID = 30L;
    private static final Long GROUP_ID = 40L;
    private static final LocalDate SEMESTER_START =
            LocalDate.of(2026, 7, 1);
    private static final LocalDate SEMESTER_END =
            LocalDate.of(2026, 12, 31);
    @Mock
    private StudentEnrollmentRepository enrollmentRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private AcademicGroupRepository academicGroupRepository;
    @Mock
    private AcademicSessionRepository academicSessionRepository;
    @Mock
    private SemesterRepository semesterRepository;
    @Mock
    private AcademicActivationLockService activationLockService;
    @Mock
    private EntityManager entityManager;
    @InjectMocks
    private StudentEnrollmentServiceImpl enrollmentService;
    private AcademicSession session;
    private Semester semester;
    private Department department;
    private AcademicGroup group;
    private Student student;
    @BeforeEach
    void setUp() {
        session = new AcademicSession();
        session.setId(SESSION_ID);
        session.setSessionName("2026-2027");
        session.setStartDate(LocalDate.of(2026, 7, 1));
        session.setEndDate(LocalDate.of(2027, 6, 30));
        session.setActive(true);
        semester = new Semester();
        semester.setId(SEMESTER_ID);
        semester.setAcademicSession(session);
        semester.setSemesterNumber(1);
        semester.setSemesterName("Semester 1");
        semester.setStartDate(SEMESTER_START);
        semester.setEndDate(SEMESTER_END);
        semester.setActive(true);
        department = new Department();
        department.setId(1L);
        department.setDepartmentCode("CSE");
        department.setDepartmentName(
                "Computer Science and Engineering"
        );
        department.setActive(true);
        group = new AcademicGroup();
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        group.setDepartment(department);
        group.setSemester(semester);
        group.setActive(true);
        student = new Student(
                "Subrata Mallick",
                "subrata@example.com",
                "CSE",
                1,
                "9876543210"
        );
        student.setId(STUDENT_ID);
        when(academicGroupRepository.findById(GROUP_ID))
                .thenReturn(Optional.of(group));
        when(academicSessionRepository.findByIdForUpdate(SESSION_ID))
                .thenReturn(Optional.of(session));
        when(semesterRepository.findByIdForUpdate(SEMESTER_ID))
                .thenReturn(Optional.of(semester));
        when(academicGroupRepository.findByIdForUpdate(GROUP_ID))
                .thenReturn(Optional.of(group));
        when(studentRepository.findById(STUDENT_ID))
                .thenReturn(Optional.of(student));
        when(enrollmentRepository.existsByStudentIdAndStatus(
                STUDENT_ID,
                StudentEnrollmentStatus.ACTIVE
        )).thenReturn(false);
        when(enrollmentRepository.saveAndFlush(
                any(StudentEnrollment.class)
        )).thenAnswer(invocation -> {
            StudentEnrollment saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 100L);
            return saved;
        });
    }
    private StudentEnrollmentRequestDTO request(LocalDate date) {
        return new StudentEnrollmentRequestDTO(
                STUDENT_ID,
                GROUP_ID,
                date
        );
    }
    private StudentEnrollmentResponseDTO createSuccessfully(
            LocalDate date
    ) {
        return enrollmentService.createEnrollment(request(date));
    }
    @Test
    void createEnrollment_shouldAcceptSemesterStartDate() {
        StudentEnrollmentResponseDTO response =
                createSuccessfully(SEMESTER_START);
        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals(STUDENT_ID, response.studentId());
        assertEquals(GROUP_ID, response.academicGroupId());
        assertEquals(SEMESTER_START, response.enrollmentDate());
        assertEquals(
                StudentEnrollmentStatus.ACTIVE,
                response.status()
        );
        verify(enrollmentRepository).saveAndFlush(
                any(StudentEnrollment.class)
        );
        verify(entityManager).refresh(any(StudentEnrollment.class));
    }
    @Test
    void createEnrollment_shouldAcceptSemesterEndDate() {
        StudentEnrollmentResponseDTO response =
                createSuccessfully(SEMESTER_END);
        assertNotNull(response);
        assertEquals(SEMESTER_END, response.enrollmentDate());
        assertEquals(
                StudentEnrollmentStatus.ACTIVE,
                response.status()
        );
        verify(enrollmentRepository).saveAndFlush(
                any(StudentEnrollment.class)
        );
    }
    @Test
    void createEnrollment_shouldRejectDateBeforeSemester() {
        LocalDate invalidDate = SEMESTER_START.minusDays(1);
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> createSuccessfully(invalidDate)
        );
        assertEquals(
                "Enrollment date must be within the semester date range",
                exception.getMessage()
        );
        verify(studentRepository, never()).findById(any());
        verify(enrollmentRepository, never())
                .saveAndFlush(any(StudentEnrollment.class));
        verifyNoInteractions(entityManager);
    }
    @Test
    void createEnrollment_shouldRejectDateAfterSemester() {
        LocalDate invalidDate = SEMESTER_END.plusDays(1);
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> createSuccessfully(invalidDate)
        );
        assertEquals(
                "Enrollment date must be within the semester date range",
                exception.getMessage()
        );
        verify(studentRepository, never()).findById(any());
        verify(enrollmentRepository, never())
                .saveAndFlush(any(StudentEnrollment.class));
        verifyNoInteractions(entityManager);
    }
    @Test
    void createEnrollment_shouldRejectInactiveSemester() {
        semester.setActive(false);
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> createSuccessfully(SEMESTER_START)
        );
        assertEquals(
                "Cannot enroll students in an inactive semester",
                exception.getMessage()
        );
        verify(studentRepository, never()).findById(any());
        verify(enrollmentRepository, never())
                .saveAndFlush(any(StudentEnrollment.class));
    }
    @Test
    void createEnrollment_shouldRejectStudentWithActiveEnrollment() {
        when(enrollmentRepository.existsByStudentIdAndStatus(
                STUDENT_ID,
                StudentEnrollmentStatus.ACTIVE
        )).thenReturn(true);
        assertThrows(
                StudentAlreadyEnrolledException.class,
                () -> createSuccessfully(SEMESTER_START)
        );
        verify(enrollmentRepository, never())
                .saveAndFlush(any(StudentEnrollment.class));
        verifyNoInteractions(entityManager);
    }
    @Test
    void createEnrollment_shouldTranslateActiveEnrollmentConstraintRace() {
        ConstraintViolationException cause = new ConstraintViolationException(
                "duplicate active student", null,
                "uk_student_enrollment_active_student"
        );
        DataIntegrityViolationException integrityViolation =
                new DataIntegrityViolationException("duplicate active enrollment", cause);
        when(enrollmentRepository.saveAndFlush(any(StudentEnrollment.class)))
                .thenThrow(integrityViolation);
        StudentAlreadyEnrolledException exception = assertThrows(
                StudentAlreadyEnrolledException.class,
                () -> createSuccessfully(SEMESTER_START)
        );
        assertEquals("Student already has an active enrollment", exception.getMessage());
        verifyNoInteractions(entityManager);
    }
    @Test
    void createEnrollment_shouldRethrowUnrelatedIntegrityViolation() {
        ConstraintViolationException cause = new ConstraintViolationException(
                "unrelated constraint", null, "uk_some_other_constraint"
        );
        DataIntegrityViolationException integrityViolation =
                new DataIntegrityViolationException("unrelated integrity error", cause);
        when(enrollmentRepository.saveAndFlush(any(StudentEnrollment.class)))
                .thenThrow(integrityViolation);
        DataIntegrityViolationException thrown = assertThrows(
                DataIntegrityViolationException.class,
                () -> createSuccessfully(SEMESTER_START)
        );
        assertSame(integrityViolation, thrown);
        verifyNoInteractions(entityManager);
    }

}