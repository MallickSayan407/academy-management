package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.CreateLeaveRequest;
import com.subrata.studentmanagement.dto.LeaveRequestResponse;
import com.subrata.studentmanagement.dto.ReviewLeaveRequest;
import com.subrata.studentmanagement.entity.*;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.LeaveConflictException;
import com.subrata.studentmanagement.exception.LeaveRequestNotFoundException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.LeaveRequestRepository;
import com.subrata.studentmanagement.repository.StudentEnrollmentRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LeaveManagementServiceTest {
    private static final Long STUDENT_ID = 50L;
    private static final Long TEACHER_ID = 10L;
    private static final Long GROUP_ID = 40L;
    private static final Long ENROLLMENT_ID = 100L;
    private static final Long REQUEST_ID = 200L;
    private static final String STUDENT_LOGIN = "s1001";
    private static final String TEACHER_LOGIN = "t1001";
    @Mock
    private LeaveRequestRepository leaveRequestRepository;
    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private StudentEnrollmentRepository studentEnrollmentRepository;
    @Mock
    private AcademicGroupRepository academicGroupRepository;
    @InjectMocks
    private LeaveManagementService leaveManagementService;
    private Student student;
    private Teacher teacher;
    private AcademicGroup group;
    private Department department;
    private Semester semester;
    private StudentEnrollment enrollment;
    private UserAccount studentAccount;
    private UserAccount teacherAccount;
    @BeforeEach
    void setUp() {
        student = mock(Student.class);
        when(student.getId()).thenReturn(STUDENT_ID);
        when(student.getName()).thenReturn("Test Student");
        teacher = mock(Teacher.class);
        when(teacher.getId()).thenReturn(TEACHER_ID);
        when(teacher.getName()).thenReturn("Test Teacher");
        when(teacher.isActive()).thenReturn(true);
        department = mock(Department.class);
        when(department.getDepartmentCode()).thenReturn("CSE");
        when(department.getDepartmentName()).thenReturn("Computer Science");
        semester = mock(Semester.class);
        when(semester.getSemesterNumber()).thenReturn(3);
        when(semester.getSemesterName()).thenReturn("Semester 3");
        group = mock(AcademicGroup.class);
        when(group.getId()).thenReturn(GROUP_ID);
        when(group.getDepartment()).thenReturn(department);
        when(group.getSemester()).thenReturn(semester);
        when(group.isActive()).thenReturn(true);
        enrollment = mock(StudentEnrollment.class);
        when(enrollment.getId()).thenReturn(ENROLLMENT_ID);
        when(enrollment.getStudent()).thenReturn(student);
        when(enrollment.getAcademicGroup()).thenReturn(group);
        when(enrollment.getStatus()).thenReturn(StudentEnrollmentStatus.ACTIVE);
        studentAccount = mock(UserAccount.class);
        when(studentAccount.isEnabled()).thenReturn(true);
        when(studentAccount.getStudent()).thenReturn(student);
        teacherAccount = mock(UserAccount.class);
        when(teacherAccount.isEnabled()).thenReturn(true);
        when(teacherAccount.getTeacher()).thenReturn(teacher);
        when(userAccountRepository.findByLoginIdAndRole(
                STUDENT_LOGIN, Role.STUDENT))
                .thenReturn(Optional.of(studentAccount));
        when(userAccountRepository.findByLoginIdAndRole(
                TEACHER_LOGIN, Role.TEACHER))
                .thenReturn(Optional.of(teacherAccount));
        when(studentEnrollmentRepository.findByStudentIdAndStatus(
                STUDENT_ID, StudentEnrollmentStatus.ACTIVE))
                .thenReturn(Optional.of(enrollment));
        when(studentEnrollmentRepository.findByIdForUpdate(ENROLLMENT_ID))
                .thenReturn(Optional.of(enrollment));
        when(academicGroupRepository.findByClassTeacherId(TEACHER_ID))
                .thenReturn(Optional.of(group));
        when(academicGroupRepository.findActiveAssignedGroupForUpdate(
                GROUP_ID, TEACHER_ID))
                .thenReturn(Optional.of(group));
        when(leaveRequestRepository.saveAndFlush(any(LeaveRequest.class)))
                .thenAnswer(invocation -> {
                    LeaveRequest saved = invocation.getArgument(0);
                    if (saved.getId() == null) {
                        ReflectionTestUtils.setField(saved, "id", REQUEST_ID);
                    }
                    return saved;
                });
    }
    private CreateLeaveRequest validCreateRequest() {
        return new CreateLeaveRequest(
                LocalDate.now().plusDays(2),
                LocalDate.now().plusDays(4),
                "Medical appointment");
    }
    private LeaveRequest pendingRequest(Student requestStudent) {
        StudentEnrollment requestEnrollment = mock(StudentEnrollment.class);
        when(requestEnrollment.getId()).thenReturn(ENROLLMENT_ID);
        when(requestEnrollment.getStudent()).thenReturn(requestStudent);
        when(requestEnrollment.getAcademicGroup()).thenReturn(group);
        LeaveRequest request = new LeaveRequest();
        ReflectionTestUtils.setField(request, "id", REQUEST_ID);
        request.setStudentEnrollment(requestEnrollment);
        request.setStartDate(LocalDate.now().plusDays(2));
        request.setEndDate(LocalDate.now().plusDays(4));
        request.setReason("Medical appointment");
        request.setStatus(LeaveRequestStatus.PENDING);
        return request;
    }
    @Test
    void createStudentLeaveRequestShouldSucceed() {
        when(leaveRequestRepository
                .existsByStudentEnrollment_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        eq(ENROLLMENT_ID), any(), any(), any()))
                .thenReturn(false);
        LeaveRequestResponse response =
                leaveManagementService.createStudentLeaveRequest(
                        STUDENT_LOGIN, validCreateRequest());
        assertNotNull(response);
        assertEquals(REQUEST_ID, response.id());
        assertEquals(STUDENT_ID, response.studentId());
        assertEquals(ENROLLMENT_ID, response.enrollmentId());
        assertEquals(GROUP_ID, response.academicGroupId());
        assertEquals("CSE", response.departmentCode());
        assertEquals(LeaveRequestStatus.PENDING, response.status());
        verify(studentEnrollmentRepository).findByIdForUpdate(ENROLLMENT_ID);
        verify(leaveRequestRepository).saveAndFlush(any(LeaveRequest.class));
    }
    @Test
    void createStudentLeaveRequestShouldRejectOverlappingDates() {
        when(leaveRequestRepository
                .existsByStudentEnrollment_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        eq(ENROLLMENT_ID), any(), any(), any()))
                .thenReturn(true);
        assertThrows(
                LeaveConflictException.class,
                () -> leaveManagementService.createStudentLeaveRequest(
                        STUDENT_LOGIN, validCreateRequest()));
        verify(leaveRequestRepository, never()).saveAndFlush(any());
    }
    @Test
    void createStudentLeaveRequestShouldRejectPastStartDate() {
        CreateLeaveRequest request = new CreateLeaveRequest(
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(1),
                "Medical appointment");
        assertThrows(
                IllegalArgumentException.class,
                () -> leaveManagementService.createStudentLeaveRequest(
                        STUDENT_LOGIN, request));
        verifyNoInteractions(userAccountRepository);
        verifyNoInteractions(studentEnrollmentRepository);
        verifyNoInteractions(leaveRequestRepository);
    }
    @Test
    void createStudentLeaveRequestShouldRejectDisabledStudentAccount() {
        when(studentAccount.isEnabled()).thenReturn(false);
        assertThrows(
                AccountRoleException.class,
                () -> leaveManagementService.createStudentLeaveRequest(
                        STUDENT_LOGIN, validCreateRequest()));
        verifyNoInteractions(studentEnrollmentRepository);
        verifyNoInteractions(leaveRequestRepository);
    }
    @Test
    void cancelStudentLeaveRequestShouldRejectAnotherStudentsRequest() {
        Student anotherStudent = mock(Student.class);
        when(anotherStudent.getId()).thenReturn(999L);
        LeaveRequest request = pendingRequest(anotherStudent);
        when(leaveRequestRepository.findByIdForUpdate(REQUEST_ID))
                .thenReturn(Optional.of(request));
        assertThrows(
                LeaveRequestNotFoundException.class,
                () -> leaveManagementService.cancelStudentLeaveRequest(
                        STUDENT_LOGIN, REQUEST_ID));
        verify(leaveRequestRepository, never()).saveAndFlush(any());
    }
    @Test
    void cancelStudentLeaveRequestShouldCancelOwnPendingRequest() {
        LeaveRequest request = pendingRequest(student);
        when(leaveRequestRepository.findByIdForUpdate(REQUEST_ID))
                .thenReturn(Optional.of(request));
        LeaveRequestResponse response =
                leaveManagementService.cancelStudentLeaveRequest(
                        STUDENT_LOGIN, REQUEST_ID);
        assertEquals(LeaveRequestStatus.CANCELLED, response.status());
        assertNull(request.getReviewedBy());
        assertNull(request.getReviewedAt());
        verify(leaveRequestRepository).saveAndFlush(request);
    }
    @Test
    void teacherShouldNotRejectRequestWithoutReviewRemarks() {
        ReviewLeaveRequest review =
                new ReviewLeaveRequest(LeaveRequestStatus.REJECTED, "  ");
        assertThrows(
                IllegalArgumentException.class,
                () -> leaveManagementService.reviewLeaveRequest(
                        TEACHER_LOGIN, REQUEST_ID, review));
        verifyNoInteractions(academicGroupRepository);
        verify(leaveRequestRepository, never()).findByIdForUpdate(any());
    }
    @Test
    void assignedTeacherShouldApprovePendingRequest() {
        LeaveRequest request = pendingRequest(student);
        when(leaveRequestRepository.findByIdForUpdate(REQUEST_ID))
                .thenReturn(Optional.of(request));
        ReviewLeaveRequest review =
                new ReviewLeaveRequest(LeaveRequestStatus.APPROVED, "Approved");
        LeaveRequestResponse response =
                leaveManagementService.reviewLeaveRequest(
                        TEACHER_LOGIN, REQUEST_ID, review);
        assertEquals(LeaveRequestStatus.APPROVED, response.status());
        assertEquals(TEACHER_ID, response.reviewerTeacherId());
        assertEquals("Test Teacher", response.reviewerName());
        assertEquals("Approved", response.reviewRemarks());
        assertNotNull(response.reviewedAt());
        verify(academicGroupRepository).findActiveAssignedGroupForUpdate(
                GROUP_ID, TEACHER_ID);
        verify(leaveRequestRepository).saveAndFlush(request);
    }
    @Test
    void teacherShouldNotReviewAfterGroupWasDeactivatedBeforeLock() {
        when(academicGroupRepository.findActiveAssignedGroupForUpdate(
                GROUP_ID, TEACHER_ID))
                .thenReturn(Optional.empty());
        ReviewLeaveRequest review =
                new ReviewLeaveRequest(LeaveRequestStatus.APPROVED, "Approved");
        assertThrows(
                com.subrata.studentmanagement.exception.AccountRoleException.class,
                () -> leaveManagementService.reviewLeaveRequest(
                        TEACHER_LOGIN, REQUEST_ID, review));
        verify(leaveRequestRepository, never()).findByIdForUpdate(any());
        verify(leaveRequestRepository, never()).saveAndFlush(any());
    }
    @Test
    void teacherShouldNotReviewAfterBeingReassignedBeforeLock() {
        when(academicGroupRepository.findActiveAssignedGroupForUpdate(
                GROUP_ID, TEACHER_ID))
                .thenReturn(Optional.empty());
        ReviewLeaveRequest review =
                new ReviewLeaveRequest(LeaveRequestStatus.REJECTED, "Not assigned");
        assertThrows(
                com.subrata.studentmanagement.exception.AccountRoleException.class,
                () -> leaveManagementService.reviewLeaveRequest(
                        TEACHER_LOGIN, REQUEST_ID, review));
        verify(leaveRequestRepository, never()).findByIdForUpdate(any());
        verify(leaveRequestRepository, never()).saveAndFlush(any());
    }
    @Test
    void teacherShouldNotReviewRequestFromAnotherGroup() {
        AcademicGroup anotherGroup = mock(AcademicGroup.class);
        when(anotherGroup.getId()).thenReturn(999L);
        StudentEnrollment anotherEnrollment = mock(StudentEnrollment.class);
        when(anotherEnrollment.getStudent()).thenReturn(student);
        when(anotherEnrollment.getAcademicGroup()).thenReturn(anotherGroup);
        LeaveRequest request = new LeaveRequest();
        request.setStudentEnrollment(anotherEnrollment);
        request.setStatus(LeaveRequestStatus.PENDING);
        when(leaveRequestRepository.findByIdForUpdate(REQUEST_ID))
                .thenReturn(Optional.of(request));
        ReviewLeaveRequest review =
                new ReviewLeaveRequest(LeaveRequestStatus.APPROVED, null);
        assertThrows(
                LeaveRequestNotFoundException.class,
                () -> leaveManagementService.reviewLeaveRequest(
                        TEACHER_LOGIN, REQUEST_ID, review));
        verify(leaveRequestRepository, never()).saveAndFlush(any());
    }
}