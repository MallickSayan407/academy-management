package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.TeacherResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountLinkConflictException;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.TeacherRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class TeacherAccountServiceTest {
    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private TeacherRepository teacherRepository;
    @InjectMocks
    private TeacherAccountService teacherAccountService;
    private Teacher teacher;
    private UserAccount teacherAccount;
    @BeforeEach
    void setUp() {
        teacher = new Teacher();
        teacher.setId(1L);
        teacher.setName("Test Teacher");
        teacher.setEmail("teacher@example.com");
        teacher.setPhone("9123456789");
        teacher.setSubject("Mathematics");
        teacher.setQualification("M.Sc Mathematics");
        teacher.setJoiningDate(LocalDate.of(2024, 1, 15));
        teacher.setDepartment("Science");
        teacher.setActive(true);
        teacherAccount = new UserAccount(
                "t001",
                "encoded-test-password",
                Role.TEACHER
        );
    }
    // ============================================================
    // LINK TEACHER ACCOUNT
    // ============================================================
    @Test
    void linkTeacherAccountShouldLinkSuccessfully() {
        when(userAccountRepository.findByLoginId("t001"))
                .thenReturn(Optional.of(teacherAccount));
        when(teacherRepository.findById(1L))
                .thenReturn(Optional.of(teacher));
        when(userAccountRepository.existsByTeacher_Id(1L))
                .thenReturn(false);
        when(userAccountRepository.save(teacherAccount))
                .thenReturn(teacherAccount);
        TeacherResponseDTO response =
                teacherAccountService.linkTeacherAccount("t001", 1L);
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("Test Teacher", response.name());
        assertEquals("teacher@example.com", response.email());
        assertEquals("Mathematics", response.subject());
        assertEquals("Science", response.department());
        assertTrue(response.active());
        assertSame(teacher, teacherAccount.getTeacher());
        verify(userAccountRepository).save(teacherAccount);
    }
    @Test
    void linkTeacherAccountShouldTrimLoginId() {
        when(userAccountRepository.findByLoginId("t001"))
                .thenReturn(Optional.of(teacherAccount));
        when(teacherRepository.findById(1L))
                .thenReturn(Optional.of(teacher));
        when(userAccountRepository.existsByTeacher_Id(1L))
                .thenReturn(false);
        TeacherResponseDTO response =
                teacherAccountService.linkTeacherAccount(" t001 ", 1L);
        assertEquals(1L, response.id());
        verify(userAccountRepository).findByLoginId("t001");
        verify(userAccountRepository).save(teacherAccount);
    }
    @Test
    void linkTeacherAccountShouldRejectNullLoginId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherAccountService.linkTeacherAccount(null, 1L)
        );
        verifyNoInteractions(userAccountRepository, teacherRepository);
    }
    @Test
    void linkTeacherAccountShouldRejectBlankLoginId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherAccountService.linkTeacherAccount("   ", 1L)
        );
        verifyNoInteractions(userAccountRepository, teacherRepository);
    }
    @Test
    void linkTeacherAccountShouldRejectNullTeacherId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherAccountService.linkTeacherAccount("t001", null)
        );
        verifyNoInteractions(userAccountRepository, teacherRepository);
    }
    @Test
    void linkTeacherAccountShouldRejectInvalidTeacherId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherAccountService.linkTeacherAccount("t001", 0L)
        );
        verifyNoInteractions(userAccountRepository, teacherRepository);
    }
    @Test
    void linkTeacherAccountShouldRejectMissingAccount() {
        when(userAccountRepository.findByLoginId("missing"))
                .thenReturn(Optional.empty());
        assertThrows(
                UserAccountNotFoundException.class,
                () -> teacherAccountService.linkTeacherAccount("missing", 1L)
        );
        verifyNoInteractions(teacherRepository);
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkTeacherAccountShouldRejectWrongRole() {
        UserAccount adminAccount = new UserAccount(
                "a001",
                "encoded-test-password",
                Role.ADMIN
        );
        when(userAccountRepository.findByLoginId("a001"))
                .thenReturn(Optional.of(adminAccount));
        assertThrows(
                AccountRoleException.class,
                () -> teacherAccountService.linkTeacherAccount("a001", 1L)
        );
        verifyNoInteractions(teacherRepository);
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkTeacherAccountShouldRejectAccountAlreadyLinkedToStudent() {
        UserAccount studentLinkedAccount = new UserAccount(
                "t001",
                "encoded-test-password",
                Role.TEACHER
        );
        Student student = new Student(
                "Test Student",
                "student@example.com",
                "CSE",
                2,
                "9876543210"
        );
        studentLinkedAccount.setStudent(student);
        when(userAccountRepository.findByLoginId("t001"))
                .thenReturn(Optional.of(studentLinkedAccount));
        assertThrows(
                AccountLinkConflictException.class,
                () -> teacherAccountService.linkTeacherAccount("t001", 1L)
        );
        verifyNoInteractions(teacherRepository);
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkTeacherAccountShouldRejectAccountAlreadyLinkedToTeacher() {
        Teacher anotherTeacher = new Teacher();
        anotherTeacher.setId(2L);
        teacherAccount.setTeacher(anotherTeacher);
        when(userAccountRepository.findByLoginId("t001"))
                .thenReturn(Optional.of(teacherAccount));
        assertThrows(
                AccountLinkConflictException.class,
                () -> teacherAccountService.linkTeacherAccount("t001", 1L)
        );
        verifyNoInteractions(teacherRepository);
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkTeacherAccountShouldRejectMissingTeacher() {
        when(userAccountRepository.findByLoginId("t001"))
                .thenReturn(Optional.of(teacherAccount));
        when(teacherRepository.findById(999L))
                .thenReturn(Optional.empty());
        assertThrows(
                TeacherNotFoundException.class,
                () -> teacherAccountService.linkTeacherAccount("t001", 999L)
        );
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkTeacherAccountShouldRejectInactiveTeacher() {
        teacher.setActive(false);
        when(userAccountRepository.findByLoginId("t001"))
                .thenReturn(Optional.of(teacherAccount));
        when(teacherRepository.findById(1L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                AccountLinkConflictException.class,
                () -> teacherAccountService.linkTeacherAccount("t001", 1L)
        );
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkTeacherAccountShouldRejectTeacherAlreadyLinkedToAnotherAccount() {
        when(userAccountRepository.findByLoginId("t001"))
                .thenReturn(Optional.of(teacherAccount));
        when(teacherRepository.findById(1L))
                .thenReturn(Optional.of(teacher));
        when(userAccountRepository.existsByTeacher_Id(1L))
                .thenReturn(true);
        assertThrows(
                AccountLinkConflictException.class,
                () -> teacherAccountService.linkTeacherAccount("t001", 1L)
        );
        assertNull(teacherAccount.getTeacher());
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    // ============================================================
    // GET CURRENT TEACHER PROFILE
    // ============================================================
    @Test
    void getCurrentTeacherProfileShouldReturnLinkedProfile() {
        teacherAccount.setTeacher(teacher);
        when(userAccountRepository.findByLoginIdAndRole(
                "t001",
                Role.TEACHER
        )).thenReturn(Optional.of(teacherAccount));
        TeacherResponseDTO response =
                teacherAccountService.getCurrentTeacherProfile("t001");
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("Test Teacher", response.name());
        assertEquals("teacher@example.com", response.email());
        assertEquals("9123456789", response.phone());
        assertEquals("Mathematics", response.subject());
        assertEquals("M.Sc Mathematics", response.qualification());
        assertEquals(LocalDate.of(2024, 1, 15), response.joiningDate());
        assertEquals("Science", response.department());
        assertTrue(response.active());
    }
    @Test
    void getCurrentTeacherProfileShouldTrimLoginId() {
        teacherAccount.setTeacher(teacher);
        when(userAccountRepository.findByLoginIdAndRole(
                "t001",
                Role.TEACHER
        )).thenReturn(Optional.of(teacherAccount));
        TeacherResponseDTO response =
                teacherAccountService.getCurrentTeacherProfile(" t001 ");
        assertEquals(1L, response.id());
        verify(userAccountRepository).findByLoginIdAndRole(
                "t001",
                Role.TEACHER
        );
    }
    @Test
    void getCurrentTeacherProfileShouldRejectNullLoginId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherAccountService.getCurrentTeacherProfile(null)
        );
        verifyNoInteractions(userAccountRepository, teacherRepository);
    }
    @Test
    void getCurrentTeacherProfileShouldRejectBlankLoginId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> teacherAccountService.getCurrentTeacherProfile("   ")
        );
        verifyNoInteractions(userAccountRepository, teacherRepository);
    }
    @Test
    void getCurrentTeacherProfileShouldRejectNonTeacherAccount() {
        when(userAccountRepository.findByLoginIdAndRole(
                "a001",
                Role.TEACHER
        )).thenReturn(Optional.empty());
        assertThrows(
                AccountRoleException.class,
                () -> teacherAccountService.getCurrentTeacherProfile("a001")
        );
    }
    @Test
    void getCurrentTeacherProfileShouldRejectMissingTeacherLink() {
        when(userAccountRepository.findByLoginIdAndRole(
                "t001",
                Role.TEACHER
        )).thenReturn(Optional.of(teacherAccount));
        assertThrows(
                TeacherNotFoundException.class,
                () -> teacherAccountService.getCurrentTeacherProfile("t001")
        );
    }
    @Test
    void getCurrentTeacherProfileShouldRejectInactiveTeacher() {
        teacher.setActive(false);
        teacherAccount.setTeacher(teacher);
        when(userAccountRepository.findByLoginIdAndRole(
                "t001",
                Role.TEACHER
        )).thenReturn(Optional.of(teacherAccount));
        assertThrows(
                AccountRoleException.class,
                () -> teacherAccountService.getCurrentTeacherProfile("t001")
        );
    }
}