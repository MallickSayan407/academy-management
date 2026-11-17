package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.AttendanceRequest;
import com.subrata.studentmanagement.dto.AttendanceResponse;
import com.subrata.studentmanagement.entity.*;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.AttendanceConflictException;
import com.subrata.studentmanagement.repository.AcademicGroupRepository;
import com.subrata.studentmanagement.repository.AttendanceRepository;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AttendanceServiceTest {
    private static final Long STUDENT_ID = 50L;
    private static final Long GROUP_ID = 40L;
    private static final Long ENROLLMENT_ID = 100L;
    private static final Long ATTENDANCE_ID = 200L;
    private static final LocalDate ATTENDANCE_DATE =
            LocalDate.now().minusDays(1);
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private StudentEnrollmentRepository enrollmentRepository;
    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private AcademicGroupRepository academicGroupRepository;
    @InjectMocks
    private AttendanceService attendanceService;
    private Student student;
    private Teacher teacher;
    private AcademicGroup group;
    private StudentEnrollment enrollment;
    private Attendance attendance;
    private UserAccount teacherAccount;
    @BeforeEach
    void setUp() {
        student = new Student(
                "Test Student",
                "student@example.com",
                "CSE",
                1,
                "9876543210"
        );
        student.setId(STUDENT_ID);
        teacher = new Teacher();
        teacher.setId(10L);
        teacher.setName("Test Teacher");
        teacher.setEmail("teacher@example.com");
        teacher.setSubject("Computer Science");
        teacher.setDepartment("CSE");
        teacher.setActive(true);
        group = new AcademicGroup();
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        group.setClassTeacher(teacher);
        group.setActive(true);
        enrollment = new StudentEnrollment();
        ReflectionTestUtils.setField(
                enrollment, "id", ENROLLMENT_ID);
        enrollment.setStudent(student);
        enrollment.setAcademicGroup(group);
        enrollment.setEnrollmentDate(ATTENDANCE_DATE.minusDays(10));
        enrollment.setStatus(StudentEnrollmentStatus.ACTIVE);
        teacherAccount = new UserAccount(
                "teacher01", "encoded-password", Role.TEACHER);
        teacherAccount.setTeacher(teacher);
        teacherAccount.setEnabled(true);
        attendance = new Attendance();
        ReflectionTestUtils.setField(
                attendance, "id", ATTENDANCE_ID);
        attendance.setStudent(student);
        attendance.setStudentEnrollment(enrollment);
        attendance.setAttendanceDate(ATTENDANCE_DATE);
        attendance.setStatus(AttendanceStatus.PRESENT);
        attendance.setRemarks("Original");
        attendance.setRecordedBy("admin01");
        ReflectionTestUtils.setField(
                attendance,
                "recordedAt",
                LocalDateTime.of(2026, 7, 1, 9, 0));
        when(enrollmentRepository.findByIdForUpdate(ENROLLMENT_ID))
                .thenReturn(Optional.of(enrollment));
        when(attendanceRepository.saveAndFlush(
                any(Attendance.class)))
                .thenAnswer(invocation -> {
                    Attendance saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(
                            saved, "id", ATTENDANCE_ID);
                    return saved;
                });
        when(userAccountRepository.findByLoginIdAndRole(
                "teacher01", Role.TEACHER))
                .thenReturn(Optional.of(teacherAccount));
        when(academicGroupRepository.findByClassTeacherId(10L))
                .thenReturn(Optional.of(group));
    }
    private AttendanceRequest request(
            Long enrollmentId,
            LocalDate date,
            AttendanceStatus status,
            String remarks) {
        return new AttendanceRequest(
                enrollmentId, date, status, remarks);
    }
    @Test
    void recordAttendance_shouldSucceedForActiveEnrollment() {
        when(attendanceRepository
                .existsByStudent_IdAndAttendanceDate(
                        STUDENT_ID, ATTENDANCE_DATE))
                .thenReturn(false);
        AttendanceResponse response =
                attendanceService.recordAttendance(
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE,
                                AttendanceStatus.PRESENT,
                                "  On time  "
                        ),
                        "teacher01", Role.TEACHER
                );
        assertNotNull(response);
        assertEquals(STUDENT_ID, response.studentId());
        assertEquals(ENROLLMENT_ID, response.enrollmentId());
        assertEquals(GROUP_ID, response.academicGroupId());
        assertEquals("On time", response.remarks());
        verify(attendanceRepository)
                .saveAndFlush(any(Attendance.class));
    }
    @Test
    void recordAttendance_shouldRejectCompletedEnrollment() {
        enrollment.setStatus(StudentEnrollmentStatus.COMPLETED);
        assertThrows(
                IllegalArgumentException.class,
                () -> attendanceService.recordAttendance(
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE,
                                AttendanceStatus.PRESENT,
                                null
                        ),
                        "teacher01", Role.TEACHER
                )
        );
        verify(attendanceRepository, never())
                .saveAndFlush(any(Attendance.class));
    }
    @Test
    void recordAttendance_shouldRejectWithdrawnEnrollment() {
        enrollment.setStatus(StudentEnrollmentStatus.WITHDRAWN);
        assertThrows(
                IllegalArgumentException.class,
                () -> attendanceService.recordAttendance(
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE,
                                AttendanceStatus.PRESENT,
                                null
                        ),
                        "teacher01", Role.TEACHER
                )
        );
        verify(attendanceRepository, never())
                .saveAndFlush(any(Attendance.class));
    }
    @Test
    void recordAttendance_shouldRejectDuplicateStudentDate() {
        when(attendanceRepository
                .existsByStudent_IdAndAttendanceDate(
                        STUDENT_ID, ATTENDANCE_DATE))
                .thenReturn(true);
        assertThrows(
                IllegalArgumentException.class,
                () -> attendanceService.recordAttendance(
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE,
                                AttendanceStatus.PRESENT,
                                null
                        ),
                        "teacher01", Role.TEACHER
                )
        );
        verify(attendanceRepository, never())
                .saveAndFlush(any(Attendance.class));
    }
    private org.springframework.dao.DataIntegrityViolationException integrityViolation(
            String constraintName) {
        return new org.springframework.dao.DataIntegrityViolationException(
                "Database integrity violation",
                new org.hibernate.exception.ConstraintViolationException(
                        "Unique constraint violation",
                        new java.sql.SQLException("Duplicate entry"),
                        constraintName));
    }
    @Test
    void recordAttendance_shouldTranslateStudentDateConstraintRaceToConflict() {
        doThrow(integrityViolation("uk_attendance_student_date"))
                .when(attendanceRepository).saveAndFlush(any(Attendance.class));
        assertThrows(
                AttendanceConflictException.class,
                () -> attendanceService.recordAttendance(
                        request(ENROLLMENT_ID, ATTENDANCE_DATE,
                                AttendanceStatus.PRESENT, null),
                        "teacher01", Role.TEACHER));
    }
    @Test
    void recordAttendance_shouldRethrowUnrelatedIntegrityViolation() {
        org.springframework.dao.DataIntegrityViolationException failure =
                integrityViolation("fk_attendance_student_enrollment");
        doThrow(failure).when(attendanceRepository)
                .saveAndFlush(any(Attendance.class));
        org.springframework.dao.DataIntegrityViolationException thrown =
                assertThrows(
                        org.springframework.dao.DataIntegrityViolationException.class,
                        () -> attendanceService.recordAttendance(
                                request(ENROLLMENT_ID, ATTENDANCE_DATE,
                                        AttendanceStatus.PRESENT, null),
                                "teacher01", Role.TEACHER));
        assertSame(failure, thrown);
    }
    @Test
    void recordAttendance_shouldRejectStudentRole() {
        assertThrows(
                AccountRoleException.class,
                () -> attendanceService.recordAttendance(
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE,
                                AttendanceStatus.PRESENT,
                                null
                        ),
                        "student01",
                        Role.STUDENT
                )
        );
        verifyNoInteractions(enrollmentRepository);
    }    @Test
    void recordAttendance_shouldRejectAdminRole() {
        assertThrows(
                AccountRoleException.class,
                () -> attendanceService.recordAttendance(
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE,
                                AttendanceStatus.PRESENT,
                                null
                        ),
                        "admin01",
                        Role.ADMIN
                )
        );
        verifyNoInteractions(enrollmentRepository);
    }
    @Test
    void recordAttendance_shouldRejectTeacherFromAnotherGroup() {
        AcademicGroup anotherGroup = new AcademicGroup();
        ReflectionTestUtils.setField(anotherGroup, "id", 999L);
        anotherGroup.setActive(true);
        when(academicGroupRepository.findByClassTeacherId(10L))
                .thenReturn(Optional.of(anotherGroup));
        assertThrows(
                AccountRoleException.class,
                () -> attendanceService.recordAttendance(
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE,
                                AttendanceStatus.PRESENT,
                                null
                        ),
                        "teacher01",
                        Role.TEACHER
                )
        );
        verify(attendanceRepository, never())
                .saveAndFlush(any(Attendance.class));
    }
    @Test
    void getTeacherAttendance_shouldReturnOnlyAssignedGroupRecords() {
        when(attendanceRepository
                .findByStudentEnrollment_AcademicGroup_IdOrderByAttendanceDateDesc(
                        GROUP_ID))
                .thenReturn(List.of(attendance));
        List<AttendanceResponse> result =
                attendanceService.getTeacherAttendance(
                        "teacher01", null, null);
        assertEquals(1, result.size());
        assertEquals(GROUP_ID, result.get(0).academicGroupId());
        verify(attendanceRepository)
                .findByStudentEnrollment_AcademicGroup_IdOrderByAttendanceDateDesc(
                        GROUP_ID);
        verify(attendanceRepository, never())
                .findAllByOrderByAttendanceDateDesc();
    }
    @Test
    void getTeacherAttendance_shouldRejectUnassignedTeacher() {
        when(academicGroupRepository.findByClassTeacherId(10L))
                .thenReturn(Optional.empty());
        assertThrows(
                AccountRoleException.class,
                () -> attendanceService.getTeacherAttendance(
                        "teacher01", null, null)
        );
        verify(attendanceRepository, never())
                .findAllByOrderByAttendanceDateDesc();
    }
    @Test
    void updateAttendance_shouldPreserveOriginalAuditFields() {
        LocalDateTime originalRecordedAt = attendance.getRecordedAt();
        when(attendanceRepository.findById(ATTENDANCE_ID))
                .thenReturn(Optional.of(attendance));
        when(attendanceRepository
                .existsByStudent_IdAndAttendanceDateAndIdNot(
                        STUDENT_ID,
                        ATTENDANCE_DATE.minusDays(1),
                        ATTENDANCE_ID))
                .thenReturn(false);
        AttendanceResponse response =
                attendanceService.updateAttendance(
                        ATTENDANCE_ID,
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE.minusDays(1),
                                AttendanceStatus.LATE,
                                "Corrected"
                        )
                );
        assertEquals(AttendanceStatus.LATE, response.status());
        assertEquals("Corrected", response.remarks());
        assertEquals("admin01", response.recordedBy());
        assertEquals(originalRecordedAt, response.recordedAt());
        verify(attendanceRepository).saveAndFlush(attendance);
    }
    @Test
    void updateAttendance_shouldRejectEnrollmentReassignment() {
        when(attendanceRepository.findById(ATTENDANCE_ID))
                .thenReturn(Optional.of(attendance));
        assertThrows(
                IllegalArgumentException.class,
                () -> attendanceService.updateAttendance(
                        ATTENDANCE_ID,
                        request(
                                999L,
                                ATTENDANCE_DATE,
                                AttendanceStatus.ABSENT,
                                null
                        )
                )
        );
        verify(attendanceRepository, never())
                .saveAndFlush(any(Attendance.class));
    }
    @Test
    void updateAttendance_shouldRejectDuplicateDate() {
        when(attendanceRepository.findById(ATTENDANCE_ID))
                .thenReturn(Optional.of(attendance));
        when(attendanceRepository
                .existsByStudent_IdAndAttendanceDateAndIdNot(
                        STUDENT_ID,
                        ATTENDANCE_DATE.minusDays(1),
                        ATTENDANCE_ID))
                .thenReturn(true);
        assertThrows(
                IllegalArgumentException.class,
                () -> attendanceService.updateAttendance(
                        ATTENDANCE_ID,
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE.minusDays(1),
                                AttendanceStatus.ABSENT,
                                null
                        )
                )
        );
        verify(attendanceRepository, never())
                .saveAndFlush(any(Attendance.class));
    }
    @Test
    void updateAttendance_shouldTranslateEnrollmentDateConstraintRaceToConflict() {
        when(attendanceRepository.findById(ATTENDANCE_ID))
                .thenReturn(Optional.of(attendance));
        doThrow(integrityViolation("uk_attendance_enrollment_date"))
                .when(attendanceRepository).saveAndFlush(any(Attendance.class));
        assertThrows(
                AttendanceConflictException.class,
                () -> attendanceService.updateAttendance(
                        ATTENDANCE_ID,
                        request(ENROLLMENT_ID, ATTENDANCE_DATE.minusDays(1),
                                AttendanceStatus.ABSENT, null)));
    }
    @Test
    void updateTeacherAttendance_shouldRejectRecordOutsideAssignedGroup() {
        when(attendanceRepository
                .findByIdAndStudentEnrollment_AcademicGroup_Id(
                        ATTENDANCE_ID, GROUP_ID))
                .thenReturn(Optional.empty());
        assertThrows(
                AccountRoleException.class,
                () -> attendanceService.updateTeacherAttendance(
                        ATTENDANCE_ID,
                        request(
                                ENROLLMENT_ID,
                                ATTENDANCE_DATE,
                                AttendanceStatus.ABSENT,
                                null
                        ),
                        "teacher01"
                )
        );
        verify(attendanceRepository, never())
                .saveAndFlush(any(Attendance.class));
    }
    @Test
    void getStudentSummary_shouldCalculatePercentageIncludingLate() {
        UserAccount studentAccount = new UserAccount(
                "student01", "encoded-password", Role.STUDENT);
        studentAccount.setStudent(student);
        when(userAccountRepository.findByLoginIdAndRole(
                "student01", Role.STUDENT))
                .thenReturn(Optional.of(studentAccount));
        Attendance present = new Attendance();
        present.setStudent(student);
        present.setStatus(AttendanceStatus.PRESENT);
        Attendance late = new Attendance();
        late.setStudent(student);
        late.setStatus(AttendanceStatus.LATE);
        Attendance absent = new Attendance();
        absent.setStudent(student);
        absent.setStatus(AttendanceStatus.ABSENT);
        Attendance leave = new Attendance();
        leave.setStudent(student);
        leave.setStatus(AttendanceStatus.LEAVE);
        when(attendanceRepository
                .findByStudent_IdOrderByAttendanceDateDesc(STUDENT_ID))
                .thenReturn(List.of(present, late, absent, leave));
        var summary = attendanceService.getStudentSummary("student01");
        assertEquals(STUDENT_ID, summary.studentId());
        assertEquals(4, summary.totalRecords());
        assertEquals(1, summary.present());
        assertEquals(1, summary.late());
        assertEquals(1, summary.absent());
        assertEquals(1, summary.leave());
        assertEquals(
                new java.math.BigDecimal("50.00"),
                summary.attendancePercentage()
        );
    }
    @Test
    void getStudentSummary_shouldReturnZeroForNoRecords() {
        UserAccount studentAccount = new UserAccount(
                "student01", "encoded-password", Role.STUDENT);
        studentAccount.setStudent(student);
        when(userAccountRepository.findByLoginIdAndRole(
                "student01", Role.STUDENT))
                .thenReturn(Optional.of(studentAccount));
        when(attendanceRepository
                .findByStudent_IdOrderByAttendanceDateDesc(STUDENT_ID))
                .thenReturn(List.of());
        var summary = attendanceService.getStudentSummary("student01");
        assertEquals(0, summary.totalRecords());
        assertEquals(
                new java.math.BigDecimal("0.00"),
                summary.attendancePercentage()
        );
    }
    @Test
    void recordAttendance_shouldRejectFutureDate() {
        assertThrows(
                IllegalArgumentException.class,
                () -> attendanceService.recordAttendance(
                        request(
                                ENROLLMENT_ID,
                                LocalDate.now().plusDays(1),
                                AttendanceStatus.PRESENT,
                                null
                        ),
                        "teacher01", Role.TEACHER
                )
        );
        verifyNoInteractions(enrollmentRepository);
    }

@Test
    void getTeacherAttendance_shouldRejectDisabledTeacherAccount() {
        teacherAccount.setEnabled(false);
        assertThrows(
                AccountRoleException.class,
                () -> attendanceService.getTeacherAttendance(
                        "teacher01", null, null)
        );
        verify(academicGroupRepository, never())
                .findByClassTeacherId(10L);
        verify(attendanceRepository, never())
                .findByStudentEnrollment_AcademicGroup_IdOrderByAttendanceDateDesc(
                        GROUP_ID);
    }
    @Test
    void getTeacherAttendance_shouldRejectInactiveTeacherProfile() {
        teacher.setActive(false);
        assertThrows(
                AccountRoleException.class,
                () -> attendanceService.getTeacherAttendance(
                        "teacher01", null, null)
        );
        verify(academicGroupRepository, never())
                .findByClassTeacherId(10L);
        verify(attendanceRepository, never())
                .findByStudentEnrollment_AcademicGroup_IdOrderByAttendanceDateDesc(
                        GROUP_ID);
    }
    @Test
    void getTeacherAttendance_shouldRejectInactiveAssignedGroup() {
        group.setActive(false);
        assertThrows(
                AccountRoleException.class,
                () -> attendanceService.getTeacherAttendance(
                        "teacher01", null, null)
        );
        verify(attendanceRepository, never())
                .findByStudentEnrollment_AcademicGroup_IdOrderByAttendanceDateDesc(
                        GROUP_ID);
    }
}