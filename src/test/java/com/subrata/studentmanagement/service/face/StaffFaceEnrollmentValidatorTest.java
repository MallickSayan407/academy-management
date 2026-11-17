package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.lang.reflect.Field;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class StaffFaceEnrollmentValidatorTest {
    @Mock
    private UserAccountRepository userAccountRepository;
    @InjectMocks
    private StaffFaceEnrollmentValidator validator;
    private UserAccount adminAccount;
    @BeforeEach
    void setUp() throws Exception {
        adminAccount = new UserAccount("admin01", "test-hash", Role.ADMIN);
        setId(adminAccount, 10L);
    }
    @Test
    void activeAdminShouldBeEligible() {
        when(userAccountRepository.findByLoginId("admin01"))
                .thenReturn(Optional.of(adminAccount));
        Long result = validator.validateCurrentStaff("admin01");
        assertEquals(10L, result);
        verify(userAccountRepository).findByLoginId("admin01");
    }
    @Test
    void activeTeacherWithLinkedActiveProfileShouldBeEligible() throws Exception {
        UserAccount account = new UserAccount("teacher01", "test-hash", Role.TEACHER);
        setId(account, 20L);
        Teacher teacher = new Teacher();
        teacher.setActive(true);
        account.setTeacher(teacher);
        when(userAccountRepository.findByLoginId("teacher01"))
                .thenReturn(Optional.of(account));
        assertEquals(20L, validator.validateCurrentStaff("teacher01"));
    }
    @Test
    void studentAccountShouldBeRejected() {
        UserAccount account = new UserAccount("student01", "test-hash", Role.STUDENT);
        when(userAccountRepository.findByLoginId("student01"))
                .thenReturn(Optional.of(account));
        assertThrows(
                AccountRoleException.class,
                () -> validator.validateCurrentStaff("student01")
        );
    }
    @Test
    void disabledAdminShouldBeRejected() {
        adminAccount.setEnabled(false);
        when(userAccountRepository.findByLoginId("admin01"))
                .thenReturn(Optional.of(adminAccount));
        assertThrows(
                AccountRoleException.class,
                () -> validator.validateCurrentStaff("admin01")
        );
    }
    @Test
    void teacherWithoutLinkedTeacherProfileShouldBeRejected() {
        UserAccount account = new UserAccount("teacher01", "test-hash", Role.TEACHER);
        when(userAccountRepository.findByLoginId("teacher01"))
                .thenReturn(Optional.of(account));
        assertThrows(
                TeacherNotFoundException.class,
                () -> validator.validateCurrentStaff("teacher01")
        );
    }
    @Test
    void inactiveTeacherShouldBeRejected() {
        UserAccount account = new UserAccount("teacher01", "test-hash", Role.TEACHER);
        Teacher teacher = new Teacher();
        teacher.setActive(false);
        account.setTeacher(teacher);
        when(userAccountRepository.findByLoginId("teacher01"))
                .thenReturn(Optional.of(account));
        assertThrows(
                AccountRoleException.class,
                () -> validator.validateCurrentStaff("teacher01")
        );
    }
    @Test
    void blankLoginIdShouldBeRejectedBeforeRepositoryLookup() {
        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateCurrentStaff("  ")
        );
        verifyNoInteractions(userAccountRepository);
    }
    @Test
    void missingAccountShouldBeRejected() {
        when(userAccountRepository.findByLoginId("missing"))
                .thenReturn(Optional.empty());
        assertThrows(
                UserAccountNotFoundException.class,
                () -> validator.validateCurrentStaff("missing")
        );
    }
    @Test
    void loginIdShouldBeTrimmedBeforeLookup() throws Exception {
        when(userAccountRepository.findByLoginId("admin01"))
                .thenReturn(Optional.of(adminAccount));
        assertEquals(10L, validator.validateCurrentStaff(" admin01 "));
        verify(userAccountRepository).findByLoginId("admin01");
    }
    private static void setId(UserAccount account, Long id) throws Exception {
        Field field = UserAccount.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(account, id);
    }
}