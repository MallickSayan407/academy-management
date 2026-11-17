package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.StudentResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Student;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountLinkConflictException;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.StudentNotFoundException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.StudentRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class StudentAccountServiceTest {
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private UserAccountRepository userAccountRepository;
    @InjectMocks
    private StudentAccountService studentAccountService;
    private Student student;
    private UserAccount studentAccount;
    @BeforeEach
    void setUp() {
        student = new Student(
                "Test Student",
                "student@example.com",
                "CSE",
                2,
                "9123456789"
        );
        student.setId(1L);
        studentAccount = new UserAccount(
                "student01",
                "encoded-test-password",
                Role.STUDENT
        );
    }
    @Test
    void linkStudentAccountShouldLinkSuccessfully() {
        when(userAccountRepository.findByLoginId("student01"))
                .thenReturn(Optional.of(studentAccount));
        when(studentRepository.findById(1L))
                .thenReturn(Optional.of(student));
        when(userAccountRepository.existsByStudent_Id(1L))
                .thenReturn(false);
        when(userAccountRepository.save(studentAccount))
                .thenReturn(studentAccount);
        StudentResponseDTO response =
                studentAccountService.linkStudentAccount("student01", 1L);
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Test Student", response.getName());
        assertEquals("student@example.com", response.getEmail());
        assertEquals("CSE", response.getDepartment());
        assertEquals(2, response.getYear());
        assertEquals("9123456789", response.getPhone());
        assertSame(student, studentAccount.getStudent());
        verify(userAccountRepository).save(studentAccount);
    }
    @Test
    void linkStudentAccountShouldRejectMissingAccount() {
        when(userAccountRepository.findByLoginId("missing"))
                .thenReturn(Optional.empty());
        assertThrows(
                UserAccountNotFoundException.class,
                () -> studentAccountService.linkStudentAccount("missing", 1L)
        );
        verifyNoInteractions(studentRepository);
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkStudentAccountShouldRejectWrongRole() {
        UserAccount adminAccount = new UserAccount(
                "admin01",
                "encoded-test-password",
                Role.ADMIN
        );
        when(userAccountRepository.findByLoginId("admin01"))
                .thenReturn(Optional.of(adminAccount));
        assertThrows(
                AccountRoleException.class,
                () -> studentAccountService.linkStudentAccount("admin01", 1L)
        );
        verifyNoInteractions(studentRepository);
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkStudentAccountShouldRejectMissingStudent() {
        when(userAccountRepository.findByLoginId("student01"))
                .thenReturn(Optional.of(studentAccount));
        when(studentRepository.findById(999L))
                .thenReturn(Optional.empty());
        StudentNotFoundException exception = assertThrows(
                StudentNotFoundException.class,
                () -> studentAccountService.linkStudentAccount("student01", 999L)
        );
        assertEquals("Student not found with ID: 999", exception.getMessage());
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkStudentAccountShouldRejectAccountAlreadyLinkedToTeacher() {
        Teacher linkedTeacher = new Teacher();
        linkedTeacher.setId(41L);
        studentAccount.setTeacher(linkedTeacher);
        when(userAccountRepository.findByLoginId("student01"))
                .thenReturn(Optional.of(studentAccount));
        assertThrows(
                AccountLinkConflictException.class,
                () -> studentAccountService.linkStudentAccount("student01", 1L)
        );
        verifyNoInteractions(studentRepository);
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
        @Test
    void linkStudentAccountShouldRejectAlreadyLinkedSameStudent() {
        studentAccount.setStudent(student);
        when(userAccountRepository.findByLoginId("student01"))
                .thenReturn(Optional.of(studentAccount));
        assertThrows(
                AccountLinkConflictException.class,
                () -> studentAccountService.linkStudentAccount("student01", 1L)
        );
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkStudentAccountShouldRejectAccountLinkedToAnotherStudent() {
        Student anotherStudent = new Student(
                "Another Student",
                "another@example.com",
                "ECE",
                3,
                "9876543210"
        );
        anotherStudent.setId(2L);
        studentAccount.setStudent(anotherStudent);
        when(userAccountRepository.findByLoginId("student01"))
                .thenReturn(Optional.of(studentAccount));
        assertThrows(
                AccountLinkConflictException.class,
                () -> studentAccountService.linkStudentAccount("student01", 1L)
        );
        verifyNoInteractions(studentRepository);
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void linkStudentAccountShouldRejectStudentLinkedToAnotherAccount() {
        when(userAccountRepository.findByLoginId("student01"))
                .thenReturn(Optional.of(studentAccount));
        when(studentRepository.findById(1L))
                .thenReturn(Optional.of(student));
        when(userAccountRepository.existsByStudent_Id(1L))
                .thenReturn(true);
        assertThrows(
                AccountLinkConflictException.class,
                () -> studentAccountService.linkStudentAccount("student01", 1L)
        );
        assertNull(studentAccount.getStudent());
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }
    @Test
    void getCurrentStudentProfileShouldReturnLinkedProfile() {
        studentAccount.setStudent(student);
        when(userAccountRepository.findByLoginIdAndRole(
                "student01", Role.STUDENT))
                .thenReturn(Optional.of(studentAccount));
        StudentResponseDTO response =
                studentAccountService.getCurrentStudentProfile("student01");
        assertEquals(1L, response.getId());
        assertEquals("Test Student", response.getName());
        assertEquals("student@example.com", response.getEmail());
    }
    @Test
    void getCurrentStudentProfileShouldRejectMissingLink() {
        when(userAccountRepository.findByLoginIdAndRole(
                "student01", Role.STUDENT))
                .thenReturn(Optional.of(studentAccount));
        assertThrows(
                StudentNotFoundException.class,
                () -> studentAccountService.getCurrentStudentProfile("student01")
        );
    }
    @Test
    void getCurrentStudentProfileShouldRejectNonStudentAccount() {
        when(userAccountRepository.findByLoginIdAndRole(
                "admin01", Role.STUDENT))
                .thenReturn(Optional.empty());
        assertThrows(
                AccountRoleException.class,
                () -> studentAccountService.getCurrentStudentProfile("admin01")
        );
    }
}