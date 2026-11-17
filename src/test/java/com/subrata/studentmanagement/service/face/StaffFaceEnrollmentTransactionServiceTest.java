package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.StaffFaceProfile;
import com.subrata.studentmanagement.entity.Teacher;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.AttendanceConflictException;
import com.subrata.studentmanagement.exception.TeacherNotFoundException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.StaffFaceProfileRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class StaffFaceEnrollmentTransactionServiceTest {
    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private StaffFaceProfileRepository staffFaceProfileRepository;
    @InjectMocks
    private StaffFaceEnrollmentTransactionService transactionService;
    private UserAccount adminAccount;
    @BeforeEach
    void setUp() throws Exception {
        adminAccount = new UserAccount("admin01", "test-hash", Role.ADMIN);
        setId(adminAccount, 10L);
    }
    @Test
    void validAdminShouldBeSavedWithEncryptedEmbedding() {
        byte[] encrypted = new byte[]{1, 2, 3, 4};
        when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(adminAccount));
        when(staffFaceProfileRepository.existsByUserAccount_Id(10L))
                .thenReturn(false);
        when(staffFaceProfileRepository.saveAndFlush(any(StaffFaceProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        LocalDateTime enrolledAt =
                transactionService.saveEnrollment(10L, encrypted);
        assertNotNull(enrolledAt);
        ArgumentCaptor<StaffFaceProfile> captor =
                ArgumentCaptor.forClass(StaffFaceProfile.class);
        verify(staffFaceProfileRepository).saveAndFlush(captor.capture());
        StaffFaceProfile saved = captor.getValue();
        assertSame(adminAccount, saved.getUserAccount());
        assertArrayEquals(encrypted, saved.getEncryptedEmbedding());
        assertTrue(saved.isActive());
        assertEquals(enrolledAt, saved.getEnrolledAt());
        verify(userAccountRepository).findByIdForUpdate(10L);
    }
    @Test
    void existingFaceProfileShouldPreventOverwrite() {
        when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(adminAccount));
        when(staffFaceProfileRepository.existsByUserAccount_Id(10L))
                .thenReturn(true);
        assertThrows(
                AttendanceConflictException.class,
                () -> transactionService.saveEnrollment(10L, new byte[]{1, 2})
        );
        verify(staffFaceProfileRepository, never())
                .saveAndFlush(any(StaffFaceProfile.class));
    }
    @Test
    void missingAccountShouldBeRejected() {
        when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.empty());
        assertThrows(
                UserAccountNotFoundException.class,
                () -> transactionService.saveEnrollment(10L, new byte[]{1})
        );
        verifyNoInteractions(staffFaceProfileRepository);
    }
    @Test
    void studentAccountShouldBeRejectedAfterLock() {
        UserAccount student =
                new UserAccount("student01", "test-hash", Role.STUDENT);
        setId(student, 10L);
        when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(student));
        assertThrows(
                AccountRoleException.class,
                () -> transactionService.saveEnrollment(10L, new byte[]{1})
        );
        verifyNoInteractions(staffFaceProfileRepository);
    }
    @Test
    void disabledAccountShouldBeRejectedAfterLock() {
        adminAccount.setEnabled(false);
        when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(adminAccount));
        assertThrows(
                AccountRoleException.class,
                () -> transactionService.saveEnrollment(10L, new byte[]{1})
        );
        verifyNoInteractions(staffFaceProfileRepository);
    }
    @Test
    void teacherWithoutLinkedProfileShouldBeRejectedAfterLock() {
        UserAccount teacher =
                new UserAccount("teacher01", "test-hash", Role.TEACHER);
        setId(teacher, 10L);
        when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(teacher));
        assertThrows(
                TeacherNotFoundException.class,
                () -> transactionService.saveEnrollment(10L, new byte[]{1})
        );
        verifyNoInteractions(staffFaceProfileRepository);
    }
    @Test
    void inactiveTeacherShouldBeRejectedAfterLock() {
        UserAccount teacherAccount =
                new UserAccount("teacher01", "test-hash", Role.TEACHER);
        setId(teacherAccount, 10L);
        Teacher teacher = new Teacher();
        teacher.setActive(false);
        teacherAccount.setTeacher(teacher);
        when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(teacherAccount));
        assertThrows(
                AccountRoleException.class,
                () -> transactionService.saveEnrollment(10L, new byte[]{1})
        );
        verifyNoInteractions(staffFaceProfileRepository);
    }
    @Test
    void invalidAccountIdShouldBeRejectedBeforeRepositoryLookup() {
        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.saveEnrollment(0L, new byte[]{1})
        );
        verifyNoInteractions(userAccountRepository, staffFaceProfileRepository);
    }
    @Test
    void nullAccountIdShouldBeRejectedBeforeRepositoryLookup() {
        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.saveEnrollment(null, new byte[]{1})
        );
        verifyNoInteractions(userAccountRepository, staffFaceProfileRepository);
    }
    @Test
    void nullEncryptedEmbeddingShouldBeRejectedBeforeRepositoryLookup() {
        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.saveEnrollment(10L, null)
        );
        verifyNoInteractions(userAccountRepository, staffFaceProfileRepository);
    }
    @Test
    void emptyEncryptedEmbeddingShouldBeRejectedBeforeRepositoryLookup() {
        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.saveEnrollment(10L, new byte[0])
        );
        verifyNoInteractions(userAccountRepository, staffFaceProfileRepository);
    }
    private static void setId(UserAccount account, Long id) {
        try {
            Field field = UserAccount.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(account, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not assign test account ID.", exception);
        }
    }
}