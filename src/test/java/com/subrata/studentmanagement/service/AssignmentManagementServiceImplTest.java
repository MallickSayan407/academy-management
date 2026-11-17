package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.*;
import com.subrata.studentmanagement.entity.*;
import com.subrata.studentmanagement.exception.*;
import com.subrata.studentmanagement.repository.*;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AssignmentManagementServiceImplTest {
    private static final Long ASSIGNMENT_ID = 10L;
    private static final Long OFFERING_ID = 20L;
    private static final Long GROUP_ID = 30L;
    private static final Long TEACHER_ID = 40L;
    private static final Long STUDENT_ID = 50L;
    private static final Long ENROLLMENT_ID = 60L;
    private static final Long SUBMISSION_ID = 70L;
    private static final Long ATTEMPT_ID = 80L;
    private static final String TEACHER_LOGIN = "t1001";
    private static final String STUDENT_LOGIN = "s1001";
    private static final LocalDateTime FUTURE_DUE =
            LocalDateTime.now().plusDays(7);
    @Mock
    private AssignmentRepository assignmentRepository;
    @Mock
    private AssignmentSubmissionRepository submissionRepository;
    @Mock
    private AssignmentSubmissionAttemptRepository attemptRepository;
    @Mock
    private AcademicGroupSubjectRepository offeringRepository;
    @Mock
    private StudentEnrollmentRepository enrollmentRepository;
    @Mock
    private StudentAccountService studentAccountService;
    @Mock
    private TeacherAccountService teacherAccountService;
    @Mock
    private EntityManager entityManager;
    @InjectMocks
    private AssignmentManagementServiceImpl assignmentService;
    private Teacher teacher;
    private Teacher otherTeacher;
    private Subject subject;
    private AcademicGroup group;
    private AcademicGroupSubject offering;
    private Student student;
    private StudentEnrollment enrollment;
    private Assignment assignment;
    private AssignmentSubmission submission;
    private AssignmentSubmissionAttempt attempt;
    @BeforeEach
    void setUp() {
        teacher = new Teacher();
        teacher.setId(TEACHER_ID);
        teacher.setName("Test Teacher");
        teacher.setEmail("teacher@example.com");
        teacher.setSubject("Java");
        teacher.setDepartment("CSE");
        teacher.setActive(true);
        otherTeacher = new Teacher();
        otherTeacher.setId(41L);
        otherTeacher.setName("Other Teacher");
        otherTeacher.setEmail("other@example.com");
        otherTeacher.setSubject("Java");
        otherTeacher.setDepartment("CSE");
        otherTeacher.setActive(true);
        subject = new Subject();
        ReflectionTestUtils.setField(subject, "id", 21L);
        subject.setSubjectCode("CS101");
        subject.setSubjectName("Java Programming");
        subject.setActive(true);
        Department department = new Department();
        department.setId(31L);
        department.setDepartmentCode("CSE");
        department.setDepartmentName("Computer Science");
        department.setActive(true);
        AcademicSession academicSession = new AcademicSession();
        academicSession.setId(32L);
        academicSession.setSessionName("2026-2027");
        academicSession.setStartDate(LocalDate.now().minusMonths(3));
        academicSession.setEndDate(LocalDate.now().plusMonths(9));
        academicSession.setActive(true);
        Semester semester = new Semester();
        semester.setId(33L);
        semester.setAcademicSession(academicSession);
        semester.setSemesterNumber(1);
        semester.setSemesterName("Semester 1");
        semester.setStartDate(LocalDate.now().minusMonths(2));
        semester.setEndDate(LocalDate.now().plusMonths(4));
        semester.setActive(true);
        group = new AcademicGroup();
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        group.setDepartment(department);
        group.setSemester(semester);
        group.setActive(true);
        offering = new AcademicGroupSubject();
        ReflectionTestUtils.setField(offering, "id", OFFERING_ID);
        offering.setAcademicGroup(group);
        offering.setSubject(subject);
        offering.setTeacher(teacher);
        offering.setActive(true);
        student = new Student(
                "Test Student",
                "student@example.com",
                "CSE",
                1,
                "9876543210"
        );
        student.setId(STUDENT_ID);
        enrollment = new StudentEnrollment();
        ReflectionTestUtils.setField(enrollment, "id", ENROLLMENT_ID);
        enrollment.setStudent(student);
        enrollment.setAcademicGroup(group);
        enrollment.setEnrollmentDate(LocalDate.now().minusMonths(2));
        enrollment.setStatus(StudentEnrollmentStatus.ACTIVE);
        assignment = new Assignment();
        ReflectionTestUtils.setField(assignment, "id", ASSIGNMENT_ID);
        assignment.setAcademicGroup(group);
        assignment.setTeacher(teacher);
        assignment.setAcademicGroupSubject(offering);
        assignment.setTitle("Java Assignment");
        assignment.setDescription("Write a Java program");
        assignment.setDueAt(FUTURE_DUE);
        assignment.setMaxMarks(new BigDecimal("100.00"));
        assignment.setStatus(AssignmentStatus.DRAFT);
        submission = new AssignmentSubmission();
        ReflectionTestUtils.setField(submission, "id", SUBMISSION_ID);
        submission.setAssignment(assignment);
        submission.setStudentEnrollment(enrollment);
        attempt = new AssignmentSubmissionAttempt();
        ReflectionTestUtils.setField(attempt, "id", ATTEMPT_ID);
        attempt.setSubmission(submission);
        attempt.setAttemptNumber(1);
        attempt.setSubmissionText("My solution");
        attempt.setStatus(AssignmentSubmissionAttemptStatus.SUBMITTED);
        when(assignmentRepository.save(any(Assignment.class)))
                .thenAnswer(invocation -> {
                    Assignment saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(
                            saved, "id", ASSIGNMENT_ID
                    );
                    return saved;
                });
        when(submissionRepository.save(any(AssignmentSubmission.class)))
                .thenAnswer(invocation -> {
                    AssignmentSubmission saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(
                            saved, "id", SUBMISSION_ID
                    );
                    return saved;
                });
        when(submissionRepository.findByIdForUpdate(SUBMISSION_ID))
                .thenReturn(Optional.of(submission));
        when(attemptRepository.findAllBySubmission_IdOrderByAttemptNumberAsc(
                SUBMISSION_ID
        )).thenReturn(List.of(attempt));
        when(attemptRepository.findTopBySubmission_IdOrderByAttemptNumberDesc(
                SUBMISSION_ID
        )).thenReturn(Optional.of(attempt));
        when(attemptRepository.save(any(AssignmentSubmissionAttempt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(assignmentRepository.findByIdForUpdate(ASSIGNMENT_ID))
                .thenReturn(Optional.of(assignment));
        when(assignmentRepository.findById(ASSIGNMENT_ID))
                .thenReturn(Optional.of(assignment));
        when(offeringRepository.findByIdAndActiveTrue(OFFERING_ID))
                .thenReturn(Optional.of(offering));
        when(teacherAccountService.getCurrentTeacherProfile(TEACHER_LOGIN))
                .thenReturn(new TeacherResponseDTO(
                        TEACHER_ID,
                        "Test Teacher",
                        "teacher@example.com",
                        null,
                        "Java",
                        null,
                        null,
                        "CSE",
                        true
                ));
        when(studentAccountService.getCurrentStudentProfile(STUDENT_LOGIN))
                .thenReturn(new StudentResponseDTO(
                        STUDENT_ID,
                        "Test Student",
                        "student@example.com",
                        "CSE",
                        1,
                        "9876543210"
                ));
        when(enrollmentRepository.findByStudentIdAndStatus(
                STUDENT_ID,
                StudentEnrollmentStatus.ACTIVE
        )).thenReturn(Optional.of(enrollment));
        when(enrollmentRepository.findByStudentIdAndStatusForUpdate(
                STUDENT_ID,
                StudentEnrollmentStatus.ACTIVE
        )).thenReturn(Optional.of(enrollment));
    }
    private AssignmentRequestDTO createRequest() {
        AssignmentRequestDTO request = new AssignmentRequestDTO();
        request.setAcademicGroupSubjectId(OFFERING_ID);
        request.setTitle("  Java Assignment  ");
        request.setDescription("Write a Java program");
        request.setDueAt(FUTURE_DUE);
        request.setMaxMarks(new BigDecimal("100.00"));
        return request;
    }
    private AssignmentUpdateDTO updateRequest() {
        AssignmentUpdateDTO request = new AssignmentUpdateDTO();
        request.setTitle("Updated Java Assignment");
        request.setDescription("Updated description");
        request.setDueAt(FUTURE_DUE.plusDays(1));
        request.setMaxMarks(new BigDecimal("80.00"));
        return request;
    }
    private AssignmentStatusUpdateDTO statusRequest(
            AssignmentStatus status
    ) {
        AssignmentStatusUpdateDTO request =
                new AssignmentStatusUpdateDTO();
        request.setStatus(status);
        return request;
    }
    private AssignmentSubmissionRequestDTO submissionRequest() {
        AssignmentSubmissionRequestDTO request =
                new AssignmentSubmissionRequestDTO();
        request.setSubmissionText("My completed solution");
        return request;
    }
    private AssignmentGradingRequestDTO gradingRequest(
            String marks
    ) {
        AssignmentGradingRequestDTO request =
                new AssignmentGradingRequestDTO();
        request.setMarksObtained(new BigDecimal(marks));
        request.setFeedback("Good work");
        return request;
    }
    // ============================================================
    // ASSIGNMENT CREATION
    // ============================================================
    @Test
    void createAssignment_shouldCreateDraftFromActiveOffering() {
        AssignmentResponseDTO response =
                assignmentService.createAssignment(createRequest());
        assertNotNull(response);
        assertEquals(ASSIGNMENT_ID, response.getId());
        assertEquals(GROUP_ID, response.getAcademicGroupId());
        assertEquals(OFFERING_ID, response.getAcademicGroupSubjectId());
        assertEquals(TEACHER_ID, response.getTeacherId());
        assertEquals("Java Assignment", response.getTitle());
        assertEquals(AssignmentStatus.DRAFT, response.getStatus());
        assertEquals(3, response.getMaxAttempts());
        verify(offeringRepository).findByIdAndActiveTrue(OFFERING_ID);
        verify(assignmentRepository).save(any(Assignment.class));
        verify(entityManager).flush();
        verify(entityManager).refresh(any(Assignment.class));
    }
    @Test
    void createAssignment_shouldAcceptConfiguredMaximumAttempts() {
        AssignmentRequestDTO request = createRequest();
        request.setMaxAttempts(5);
        AssignmentResponseDTO response =
                assignmentService.createAssignment(request);
        assertEquals(5, response.getMaxAttempts());
        verify(assignmentRepository).save(argThat(saved ->
                saved.getMaxAttempts() == 5
        ));
    }
    @Test
    void createAssignment_shouldRejectNonPositiveMaximumAttempts() {
        AssignmentRequestDTO request = createRequest();
        request.setMaxAttempts(0);
        assertThrows(
                IllegalArgumentException.class,
                () -> assignmentService.createAssignment(request)
        );
        verifyNoInteractions(offeringRepository);
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void createAssignment_shouldRejectInactiveOffering() {
        when(offeringRepository.findByIdAndActiveTrue(OFFERING_ID))
                .thenReturn(Optional.empty());
        assertThrows(
                AcademicGroupSubjectOfferingNotFoundException.class,
                () -> assignmentService.createAssignment(createRequest())
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void createAssignment_shouldRejectInactiveAcademicGroup() {
        group.setActive(false);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.createAssignment(createRequest())
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void createAssignment_shouldRejectInactiveDepartment() {
        group.getDepartment().setActive(false);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.createAssignment(createRequest())
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void createAssignment_shouldRejectInactiveSemester() {
        group.getSemester().setActive(false);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.createAssignment(createRequest())
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void createAssignment_shouldRejectInactiveAcademicSession() {
        group.getSemester().getAcademicSession().setActive(false);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.createAssignment(createRequest())
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void createAssignment_shouldRejectInvalidMaximumMarks() {
        AssignmentRequestDTO request = createRequest();
        request.setMaxMarks(BigDecimal.ZERO);
        assertThrows(
                IllegalArgumentException.class,
                () -> assignmentService.createAssignment(request)
        );
        verifyNoInteractions(offeringRepository);
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void createAssignment_shouldRejectInvalidOfferingId() {
        AssignmentRequestDTO request = createRequest();
        request.setAcademicGroupSubjectId(0L);
        assertThrows(
                IllegalArgumentException.class,
                () -> assignmentService.createAssignment(request)
        );
        verifyNoInteractions(offeringRepository);
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void createTeacherAssignment_shouldRejectAnotherTeachersOffering() {
        offering.setTeacher(otherTeacher);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.createTeacherAssignment(
                        TEACHER_LOGIN,
                        createRequest()
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void createTeacherAssignment_shouldCreateForOwnOffering() {
        AssignmentResponseDTO response =
                assignmentService.createTeacherAssignment(
                        TEACHER_LOGIN,
                        createRequest()
                );
        assertNotNull(response);
        assertEquals(TEACHER_ID, response.getTeacherId());
        verify(teacherAccountService)
                .getCurrentTeacherProfile(TEACHER_LOGIN);
        verify(assignmentRepository).save(any(Assignment.class));
    }
    // ============================================================
    // ASSIGNMENT STATUS
    // ============================================================
    @Test
    void updateAssignmentStatus_shouldPublishDraftAssignment() {
        AssignmentResponseDTO response =
                assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.PUBLISHED)
                );
        assertEquals(AssignmentStatus.PUBLISHED, response.getStatus());
        verify(assignmentRepository).save(assignment);
        verify(entityManager).flush();
    }
    @Test
    void updateAssignmentStatus_shouldClosePublishedAssignment() {
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        AssignmentResponseDTO response =
                assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.CLOSED)
                );
        assertEquals(AssignmentStatus.CLOSED, response.getStatus());
    }
    @Test
    void updateAssignmentStatus_shouldRejectPublishingWithInactiveOffering() {
        offering.setActive(false);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.PUBLISHED)
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void updateAssignmentStatus_shouldRejectPublishingWhenOfferingBelongsToAnotherGroup() {
        AcademicGroup anotherGroup = new AcademicGroup();
        ReflectionTestUtils.setField(anotherGroup, "id", 999L);
        offering.setAcademicGroup(anotherGroup);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.PUBLISHED)
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void updateAssignmentStatus_shouldRejectPublishingWhenOfferingTeacherDoesNotMatchAssignmentTeacher() {
        offering.setTeacher(otherTeacher);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.PUBLISHED)
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
        @Test
    void updateAssignmentStatus_shouldRejectPublishingWithInactiveGroup() {
        group.setActive(false);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.PUBLISHED)
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void updateAssignmentStatus_shouldRejectPublishingWithInactiveDepartment() {
        group.getDepartment().setActive(false);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.PUBLISHED)
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void updateAssignmentStatus_shouldRejectPublishingWithInactiveSemester() {
        group.getSemester().setActive(false);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.PUBLISHED)
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void updateAssignmentStatus_shouldRejectPublishingWithInactiveAcademicSession() {
        group.getSemester().getAcademicSession().setActive(false);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.PUBLISHED)
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void updateAssignmentStatus_shouldRejectInvalidTransition() {
        assignment.setStatus(AssignmentStatus.CLOSED);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignmentStatus(
                        ASSIGNMENT_ID,
                        statusRequest(AssignmentStatus.PUBLISHED)
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    // ============================================================
    // ASSIGNMENT UPDATES
    // ============================================================
    @Test
    void updateAssignment_shouldUpdateDraftWithoutSubmissions() {
        when(submissionRepository.existsByAssignment_Id(ASSIGNMENT_ID))
                .thenReturn(false);
        AssignmentResponseDTO response =
                assignmentService.updateAssignment(
                        ASSIGNMENT_ID,
                        updateRequest()
                );
        assertEquals("Updated Java Assignment", response.getTitle());
        assertEquals(
                new BigDecimal("80.00"),
                response.getMaxMarks()
        );
        assertEquals(3, response.getMaxAttempts());
        verify(assignmentRepository).save(assignment);
    }
    @Test
    void updateAssignment_shouldChangeMaximumAttemptsInDraft() {
        AssignmentUpdateDTO request = updateRequest();
        request.setMaxAttempts(5);
        when(submissionRepository.existsByAssignment_Id(ASSIGNMENT_ID))
                .thenReturn(false);
        AssignmentResponseDTO response =
                assignmentService.updateAssignment(ASSIGNMENT_ID, request);
        assertEquals(5, response.getMaxAttempts());
        assertEquals(5, assignment.getMaxAttempts());
    }
    @Test
    void updateAssignment_shouldPreserveCustomMaximumAttemptsWhenOmitted() {
        assignment.setMaxAttempts(5);
        AssignmentUpdateDTO request = updateRequest();
        assertNull(request.getMaxAttempts());
        when(submissionRepository.existsByAssignment_Id(ASSIGNMENT_ID))
                .thenReturn(false);
        AssignmentResponseDTO response =
                assignmentService.updateAssignment(ASSIGNMENT_ID, request);
        assertEquals(5, response.getMaxAttempts());
        assertEquals(5, assignment.getMaxAttempts());
        verify(assignmentRepository).save(assignment);
    }
    @Test
    void updateAssignment_shouldRejectNonPositiveMaximumAttempts() {
        AssignmentUpdateDTO request = updateRequest();
        request.setMaxAttempts(0);
        assertThrows(
                IllegalArgumentException.class,
                () -> assignmentService.updateAssignment(ASSIGNMENT_ID, request)
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void updateAssignment_shouldRejectPublishedAssignment() {
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignment(
                        ASSIGNMENT_ID,
                        updateRequest()
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void updateAssignment_shouldRejectWhenSubmissionsExist() {
        when(submissionRepository.existsByAssignment_Id(ASSIGNMENT_ID))
                .thenReturn(true);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateAssignment(
                        ASSIGNMENT_ID,
                        updateRequest()
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    @Test
    void updateTeacherAssignment_shouldRejectNonOwner() {
        when(teacherAccountService.getCurrentTeacherProfile(TEACHER_LOGIN))
                .thenReturn(new TeacherResponseDTO(
                        999L,
                        "Other",
                        "other@example.com",
                        null,
                        "Java",
                        null,
                        null,
                        "CSE",
                        true
                ));
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.updateTeacherAssignment(
                        TEACHER_LOGIN,
                        ASSIGNMENT_ID,
                        updateRequest()
                )
        );
        verify(assignmentRepository, never()).save(any());
    }
    // ============================================================
    // STUDENT ASSIGNMENT ACCESS
    // ============================================================
    @Test
    void getCurrentStudentAssignments_shouldReturnPublishedGroupAssignments() {
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        when(assignmentRepository
                .findAllByAcademicGroup_IdAndStatusOrderByDueAtAsc(
                        GROUP_ID,
                        AssignmentStatus.PUBLISHED
                )).thenReturn(List.of(assignment));
        List<AssignmentResponseDTO> response =
                assignmentService.getCurrentStudentAssignments(
                        STUDENT_LOGIN
                );
        assertEquals(1, response.size());
        assertEquals(AssignmentStatus.PUBLISHED, response.get(0).getStatus());
        verify(enrollmentRepository).findByStudentIdAndStatus(
                STUDENT_ID,
                StudentEnrollmentStatus.ACTIVE
        );
    }
    @Test
    void getCurrentStudentAssignments_shouldRejectWithoutActiveEnrollment() {
        when(enrollmentRepository.findByStudentIdAndStatus(
                STUDENT_ID,
                StudentEnrollmentStatus.ACTIVE
        )).thenReturn(Optional.empty());
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.getCurrentStudentAssignments(
                        STUDENT_LOGIN
                )
        );
        verify(assignmentRepository, never())
                .findAllByAcademicGroup_IdAndStatusOrderByDueAtAsc(
                        anyLong(),
                        any()
                );
    }
    // ============================================================
    // STUDENT SUBMISSION
    // ============================================================
    @Test
    void submitAssignment_shouldCreateFirstOnTimeAttempt() {
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        when(assignmentRepository.findByIdForUpdate(ASSIGNMENT_ID))
                .thenReturn(Optional.of(assignment));
        when(submissionRepository
                .findByAssignment_IdAndStudentEnrollment_Id(
                        ASSIGNMENT_ID,
                        ENROLLMENT_ID
                )).thenReturn(Optional.of(submission));
        when(attemptRepository
                .findTopBySubmission_IdOrderByAttemptNumberDesc(
                        SUBMISSION_ID
                )).thenReturn(Optional.empty());
        AssignmentSubmissionResponseDTO response =
                assignmentService.submitAssignment(
                        STUDENT_LOGIN,
                        ASSIGNMENT_ID,
                        submissionRequest()
                );
        assertNotNull(response);
        assertEquals(SUBMISSION_ID, response.getId());
        verify(submissionRepository).findByIdForUpdate(SUBMISSION_ID);
        org.mockito.InOrder submissionOrder = inOrder(
                assignmentRepository,
                enrollmentRepository,
                submissionRepository,
                attemptRepository
        );
        submissionOrder.verify(assignmentRepository)
                .findByIdForUpdate(ASSIGNMENT_ID);
        submissionOrder.verify(enrollmentRepository)
                .findByStudentIdAndStatusForUpdate(
                        STUDENT_ID,
                        StudentEnrollmentStatus.ACTIVE
                );
        submissionOrder.verify(submissionRepository)
                .findByAssignment_IdAndStudentEnrollment_Id(
                        ASSIGNMENT_ID,
                        ENROLLMENT_ID
                );
        submissionOrder.verify(submissionRepository)
                .findByIdForUpdate(SUBMISSION_ID);
        submissionOrder.verify(attemptRepository)
                .findTopBySubmission_IdOrderByAttemptNumberDesc(
                        SUBMISSION_ID
                );
        verify(attemptRepository).save(argThat(saved ->
                saved.getAttemptNumber() == 1
                        && saved.getStatus()
                        == AssignmentSubmissionAttemptStatus.SUBMITTED
                        && !saved.isSubmittedLate()
                        && saved.getSubmittedAt() != null
                        && saved.getSubmittedAt().getNano() % 1_000 == 0
                        && !saved.isSubmittedLate()
                        == !saved.getSubmittedAt().isAfter(assignment.getDueAt())
        ));
        verify(entityManager).flush();
    }
    @Test
    void submitAssignment_shouldRejectWhenMaximumAttemptsReached() {
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        assignment.setMaxAttempts(3);
        attempt.setAttemptNumber(3);
        when(submissionRepository
                .findByAssignment_IdAndStudentEnrollment_Id(
                        ASSIGNMENT_ID,
                        ENROLLMENT_ID
                )).thenReturn(Optional.of(submission));
        when(attemptRepository
                .findTopBySubmission_IdOrderByAttemptNumberDesc(
                        SUBMISSION_ID
                )).thenReturn(Optional.of(attempt));
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.submitAssignment(
                        STUDENT_LOGIN,
                        ASSIGNMENT_ID,
                        submissionRequest()
                )
        );
        verify(attemptRepository, never()).save(any());
    }
    @Test
    void submitAssignment_shouldRecordLateSubmission() {
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        assignment.setDueAt(LocalDateTime.now().minusHours(1));
        when(submissionRepository
                .findByAssignment_IdAndStudentEnrollment_Id(
                        ASSIGNMENT_ID,
                        ENROLLMENT_ID
                )).thenReturn(Optional.of(submission));
        when(attemptRepository
                .findTopBySubmission_IdOrderByAttemptNumberDesc(
                        SUBMISSION_ID
                )).thenReturn(Optional.empty());
        assignmentService.submitAssignment(
                STUDENT_LOGIN,
                ASSIGNMENT_ID,
                submissionRequest()
        );
        verify(attemptRepository).save(argThat(saved ->
                saved.getAttemptNumber() == 1
                        && saved.isSubmittedLate()
                        && saved.getStatus()
                        == AssignmentSubmissionAttemptStatus.LATE
                        && saved.getSubmittedAt() != null
                        && saved.getSubmittedAt().getNano() % 1_000 == 0
                        && saved.isSubmittedLate()
                        == saved.getSubmittedAt().isAfter(assignment.getDueAt())
        ));
    }
    @Test
    void submitAssignment_shouldRejectWhenNoActiveEnrollmentCanBeLocked() {
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        when(enrollmentRepository.findByStudentIdAndStatusForUpdate(
                STUDENT_ID,
                StudentEnrollmentStatus.ACTIVE
        )).thenReturn(Optional.empty());
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.submitAssignment(
                        STUDENT_LOGIN,
                        ASSIGNMENT_ID,
                        submissionRequest()
                )
        );
        verify(submissionRepository, never())
                .findByAssignment_IdAndStudentEnrollment_Id(
                        anyLong(),
                        anyLong()
                );
        verify(attemptRepository, never()).save(any());
    }
    @Test
    void submitAssignment_shouldRejectUnpublishedAssignment() {
        assignment.setStatus(AssignmentStatus.DRAFT);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.submitAssignment(
                        STUDENT_LOGIN,
                        ASSIGNMENT_ID,
                        submissionRequest()
                )
        );
        verify(attemptRepository, never()).save(any());
    }
    @Test
    void submitAssignment_shouldRejectStudentFromAnotherGroup() {
        assignment.setStatus(AssignmentStatus.PUBLISHED);
        AcademicGroup anotherGroup = new AcademicGroup();
        ReflectionTestUtils.setField(anotherGroup, "id", 999L);
        enrollment.setAcademicGroup(anotherGroup);
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.submitAssignment(
                        STUDENT_LOGIN,
                        ASSIGNMENT_ID,
                        submissionRequest()
                )
        );
        verify(attemptRepository, never()).save(any());
    }
    @Test
    void submitAssignment_shouldRejectEmptySubmission() {
        AssignmentSubmissionRequestDTO request =
                new AssignmentSubmissionRequestDTO();
        assertThrows(
                IllegalArgumentException.class,
                () -> assignmentService.submitAssignment(
                        STUDENT_LOGIN,
                        ASSIGNMENT_ID,
                        request
                )
        );
        verifyNoInteractions(studentAccountService);
        verify(attemptRepository, never()).save(any());
    }
    // ============================================================
    // GRADING
    // ============================================================
    @Test
    void gradeTeacherSubmissionAttempt_shouldGradeWithinMaximumMarks() {
        attempt.setSubmittedLate(true);
        attempt.setStatus(AssignmentSubmissionAttemptStatus.LATE);
        when(entityManager.getReference(Teacher.class, TEACHER_ID))
                .thenReturn(teacher);
        when(attemptRepository.findByIdForUpdate(ATTEMPT_ID))
                .thenReturn(Optional.of(attempt));
        AssignmentSubmissionResponseDTO response =
                assignmentService.gradeTeacherSubmissionAttempt(
                        TEACHER_LOGIN,

                        ATTEMPT_ID,
                        gradingRequest("85.00")
                );
        assertNotNull(response);
        assertEquals(
                AssignmentSubmissionAttemptStatus.GRADED,
                attempt.getStatus()
        );
        assertTrue(attempt.isSubmittedLate());
        assertEquals(
                new BigDecimal("85.00"),
                attempt.getMarksObtained()
        );
        assertEquals("Good work", attempt.getFeedback());
        assertNotNull(attempt.getGradedAt());
        assertSame(teacher, attempt.getGradedByTeacher());
        verify(attemptRepository).save(attempt);
        verify(entityManager).flush();
    }
    @Test
    void gradeTeacherSubmissionAttempt_shouldRejectMarksAboveMaximum() {
        when(attemptRepository.findByIdForUpdate(ATTEMPT_ID))
                .thenReturn(Optional.of(attempt));
        assertThrows(
                IllegalArgumentException.class,
                () -> assignmentService.gradeTeacherSubmissionAttempt(
                        TEACHER_LOGIN,

                        ATTEMPT_ID,
                        gradingRequest("100.01")
                )
        );
        verify(attemptRepository, never()).save(any());
    }
    @Test
    void gradeTeacherSubmissionAttempt_shouldRejectAlreadyGradedAttempt() {
        attempt.setStatus(AssignmentSubmissionAttemptStatus.GRADED);
        when(attemptRepository.findByIdForUpdate(ATTEMPT_ID))
                .thenReturn(Optional.of(attempt));
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.gradeTeacherSubmissionAttempt(
                        TEACHER_LOGIN,

                        ATTEMPT_ID,
                        gradingRequest("80.00")
                )
        );
        verify(attemptRepository, never()).save(any());
    }
    @Test
    void gradeTeacherSubmissionAttempt_shouldRejectAnotherTeachersAssignment() {
        when(teacherAccountService.getCurrentTeacherProfile(TEACHER_LOGIN))
                .thenReturn(new TeacherResponseDTO(
                        999L,
                        "Other",
                        "other@example.com",
                        null,
                        "Java",
                        null,
                        null,
                        "CSE",
                        true
                ));
        when(attemptRepository.findByIdForUpdate(ATTEMPT_ID))
                .thenReturn(Optional.of(attempt));
        assertThrows(
                AssignmentOperationNotAllowedException.class,
                () -> assignmentService.gradeTeacherSubmissionAttempt(
                        TEACHER_LOGIN,
                        ATTEMPT_ID,
                        gradingRequest("80.00")
                )
        );
        verify(attemptRepository, never()).save(any());
    }
}
