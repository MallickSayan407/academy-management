package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.dto.AdminPasswordResetResponse;
import com.subrata.studentmanagement.dto.ChangePasswordRequest;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class PasswordManagementServiceTest {
    private UserAccountRepository userAccountRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private PasswordManagementService passwordManagementService;
    @BeforeEach
    void setUp() {
        userAccountRepository = mock(UserAccountRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        passwordManagementService = new PasswordManagementService(
                userAccountRepository,
                passwordEncoder
        );
    }
    @Test
    void teacherCanChangePassword() {
        UserAccount teacher = createAccount(
                "t1001", "OldTeacherPassword123", Role.TEACHER
        );
        when(userAccountRepository.findByLoginId("t1001"))
                .thenReturn(Optional.of(teacher));
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldTeacherPassword123",
                "NewTeacherPassword456",
                "NewTeacherPassword456"
        );
        passwordManagementService.changePassword("t1001", request);
        assertTrue(passwordEncoder.matches(
                "NewTeacherPassword456", teacher.getPasswordHash()
        ));
        assertFalse(teacher.isPasswordChangeRequired());
        verify(userAccountRepository).save(teacher);
    }
    @Test
    void studentCanChangePassword() {
        UserAccount student = createAccount(
                "s1001", "OldStudentPassword123", Role.STUDENT
        );
        when(userAccountRepository.findByLoginId("s1001"))
                .thenReturn(Optional.of(student));
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldStudentPassword123",
                "NewStudentPassword456",
                "NewStudentPassword456"
        );
        passwordManagementService.changePassword("s1001", request);
        assertTrue(passwordEncoder.matches(
                "NewStudentPassword456", student.getPasswordHash()
        ));
        assertFalse(student.isPasswordChangeRequired());
        verify(userAccountRepository).save(student);
    }
    @Test
    void incorrectCurrentPasswordIsRejected() {
        UserAccount teacher = createAccount(
                "t1001", "OldTeacherPassword123", Role.TEACHER
        );
        when(userAccountRepository.findByLoginId("t1001"))
                .thenReturn(Optional.of(teacher));
        ChangePasswordRequest request = new ChangePasswordRequest(
                "WrongCurrentPassword123",
                "NewTeacherPassword456",
                "NewTeacherPassword456"
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> passwordManagementService.changePassword(
                        "t1001", request
                )
        );
        verify(userAccountRepository, never()).save(any());
    }
    @Test
    void passwordConfirmationMismatchIsRejected() {
        UserAccount student = createAccount(
                "s1001", "OldStudentPassword123", Role.STUDENT
        );
        when(userAccountRepository.findByLoginId("s1001"))
                .thenReturn(Optional.of(student));
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldStudentPassword123",
                "NewStudentPassword456",
                "DifferentPassword789"
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> passwordManagementService.changePassword(
                        "s1001", request
                )
        );
        verify(userAccountRepository, never()).save(any());
    }
    @Test
    void reusingCurrentPasswordIsRejected() {
        UserAccount teacher = createAccount(
                "t1001", "OldTeacherPassword123", Role.TEACHER
        );
        when(userAccountRepository.findByLoginId("t1001"))
                .thenReturn(Optional.of(teacher));
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldTeacherPassword123",
                "OldTeacherPassword123",
                "OldTeacherPassword123"
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> passwordManagementService.changePassword(
                        "t1001", request
                )
        );
        verify(userAccountRepository, never()).save(any());
    }
    @Test
    void passwordShorterThanTwelveCharactersIsRejected() {
        UserAccount student = createAccount(
                "s1001", "OldStudentPassword123", Role.STUDENT
        );
        when(userAccountRepository.findByLoginId("s1001"))
                .thenReturn(Optional.of(student));
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldStudentPassword123",
                "Short123",
                "Short123"
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> passwordManagementService.changePassword(
                        "s1001", request
                )
        );
        verify(userAccountRepository, never()).save(any());
    }
    @Test
    void adminCannotChangePassword() {
        UserAccount admin = createAccount(
                "admin01", "OldAdminPassword123", Role.ADMIN
        );
        when(userAccountRepository.findByLoginId("admin01"))
                .thenReturn(Optional.of(admin));
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldAdminPassword123",
                "NewAdminPassword456",
                "NewAdminPassword456"
        );
        assertThrows(
                AccountRoleException.class,
                () -> passwordManagementService.changePassword(
                        "admin01", request
                )
        );
        verify(userAccountRepository, never()).save(any());
    }
    @Test
    void adminCanResetTeacherPassword() {
        UserAccount teacher = createAccount(
                "t1001", "OldTeacherPassword123", Role.TEACHER
        );
        when(userAccountRepository.findByLoginId("t1001"))
                .thenReturn(Optional.of(teacher));
        AdminPasswordResetResponse response =
                passwordManagementService.resetPasswordByAdmin("t1001");
        assertEquals("t1001", response.loginId());
        assertTrue(response.passwordChangeRequired());
        assertNotNull(response.temporaryPassword());
        assertEquals(32, response.temporaryPassword().length());
        assertTrue(passwordEncoder.matches(
                response.temporaryPassword(),
                teacher.getPasswordHash()
        ));
        assertTrue(teacher.isPasswordChangeRequired());
        verify(userAccountRepository).save(teacher);
    }
    @Test
    void adminCanResetStudentPassword() {
        UserAccount student = createAccount(
                "s1001", "OldStudentPassword123", Role.STUDENT
        );
        when(userAccountRepository.findByLoginId("s1001"))
                .thenReturn(Optional.of(student));
        AdminPasswordResetResponse response =
                passwordManagementService.resetPasswordByAdmin("s1001");
        assertEquals("s1001", response.loginId());
        assertTrue(response.passwordChangeRequired());
        assertTrue(passwordEncoder.matches(
                response.temporaryPassword(),
                student.getPasswordHash()
        ));
        assertTrue(student.isPasswordChangeRequired());
        verify(userAccountRepository).save(student);
    }
    @Test
    void adminPasswordCannotBeReset() {
        UserAccount admin = createAccount(
                "admin01", "OldAdminPassword123", Role.ADMIN
        );
        when(userAccountRepository.findByLoginId("admin01"))
                .thenReturn(Optional.of(admin));
        assertThrows(
                AccountRoleException.class,
                () -> passwordManagementService.resetPasswordByAdmin(
                        "admin01"
                )
        );
        verify(userAccountRepository, never()).save(any());
    }
    @Test
    void unknownAccountCannotChangePassword() {
        when(userAccountRepository.findByLoginId("unknown"))
                .thenReturn(Optional.empty());
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldPassword123",
                "NewPassword456",
                "NewPassword456"
        );
        assertThrows(
                UserAccountNotFoundException.class,
                () -> passwordManagementService.changePassword(
                        "unknown", request
                )
        );
        verify(userAccountRepository, never()).save(any());
    }
    @Test
    void unknownAccountCannotBeReset() {
        when(userAccountRepository.findByLoginId("unknown"))
                .thenReturn(Optional.empty());
        assertThrows(
                UserAccountNotFoundException.class,
                () -> passwordManagementService.resetPasswordByAdmin(
                        "unknown"
                )
        );
        verify(userAccountRepository, never()).save(any());
    }
    @Test
    void passwordWithExactly72Utf8BytesIsAccepted() {
        UserAccount teacher = createAccount(
                "t1001", "OldTeacherPassword123", Role.TEACHER
        );
        when(userAccountRepository.findByLoginId("t1001"))
                .thenReturn(Optional.of(teacher));
        String newPassword = "Abcdef123456" + "X".repeat(60);
        assertEquals(72, newPassword.getBytes(
                java.nio.charset.StandardCharsets.UTF_8
        ).length);
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldTeacherPassword123",
                newPassword,
                newPassword
        );
        passwordManagementService.changePassword("t1001", request);
        assertTrue(passwordEncoder.matches(
                newPassword, teacher.getPasswordHash()
        ));
        verify(userAccountRepository).save(teacher);
    }
    @Test
    void passwordWithMoreThan72Utf8BytesIsRejected() {
        UserAccount student = createAccount(
                "s1001", "OldStudentPassword123", Role.STUDENT
        );
        when(userAccountRepository.findByLoginId("s1001"))
                .thenReturn(Optional.of(student));
        String newPassword = "Abcdef123456" + "X".repeat(61);
        assertEquals(73, newPassword.getBytes(
                java.nio.charset.StandardCharsets.UTF_8
        ).length);
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldStudentPassword123",
                newPassword,
                newPassword
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> passwordManagementService.changePassword(
                        "s1001", request
                )
        );
        verify(userAccountRepository, never()).save(any());
    }
    @Test
    void twelveBengaliCharactersAreAcceptedWithinUtf8ByteLimit() {
        UserAccount student = createAccount(
                "s1001", "OldStudentPassword123", Role.STUDENT
        );
        when(userAccountRepository.findByLoginId("s1001"))
                .thenReturn(Optional.of(student));
        String newPassword = "অ".repeat(12);
        assertEquals(12, newPassword.codePointCount(
                0, newPassword.length()
        ));
        assertEquals(36, newPassword.getBytes(
                java.nio.charset.StandardCharsets.UTF_8
        ).length);
        ChangePasswordRequest request = new ChangePasswordRequest(
                "OldStudentPassword123",
                newPassword,
                newPassword
        );
        passwordManagementService.changePassword("s1001", request);
        assertTrue(passwordEncoder.matches(
                newPassword, student.getPasswordHash()
        ));
        verify(userAccountRepository).save(student);
    }    private UserAccount createAccount(
            String loginId,
            String rawPassword,
            Role role
    ) {
        return new UserAccount(
                loginId,
                passwordEncoder.encode(rawPassword),
                role
        );
    }
}