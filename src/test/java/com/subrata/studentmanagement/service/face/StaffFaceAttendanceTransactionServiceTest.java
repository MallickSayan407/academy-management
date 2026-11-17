package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.StaffAttendance;
import com.subrata.studentmanagement.entity.StaffFaceProfile;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.AttendanceConflictException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.StaffAttendanceRepository;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class StaffFaceAttendanceTransactionServiceTest {
    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private StaffFaceProfileRepository profileRepository;
    @Mock
    private StaffAttendanceRepository attendanceRepository;
    @InjectMocks
    private StaffFaceAttendanceTransactionService transactionService;
    private UserAccount admin;
    private StaffFaceProfile activeProfile;
    @BeforeEach
    void setUp() throws Exception {
        admin = new UserAccount("admin01", "test-hash", Role.ADMIN);
        setId(admin, 10L);
        activeProfile = new StaffFaceProfile();
        activeProfile.setUserAccount(admin);
        activeProfile.setActive(true);
        lenient().when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(admin));
        lenient().when(profileRepository.findByUserAccount_Id(10L))
                .thenReturn(Optional.of(activeProfile));
    }
    @Test
    void firstSuccessfulScanShouldCreateCheckIn() {
        when(attendanceRepository.findByUserAccountAndDateForUpdate(
                eq(10L), any(LocalDate.class)
        )).thenReturn(Optional.empty());
        when(attendanceRepository.saveAndFlush(any(StaffAttendance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        var result = transactionService.recordSuccessfulScan(10L);
        assertEquals("CHECKED_IN", result.action());
        assertNotNull(result.attendanceDate());
        assertNotNull(result.checkInAt());
        assertNull(result.checkOutAt());
        ArgumentCaptor<StaffAttendance> captor =
                ArgumentCaptor.forClass(StaffAttendance.class);
        verify(attendanceRepository).saveAndFlush(captor.capture());
        StaffAttendance saved = captor.getValue();
        assertSame(admin, saved.getUserAccount());
        assertEquals(LocalDate.now(), saved.getAttendanceDate());
        assertNotNull(saved.getCheckInAt());
        assertNull(saved.getCheckOutAt());
        verify(userAccountRepository).findByIdForUpdate(10L);
        verify(profileRepository).findByUserAccount_Id(10L);
    }
    @Test
    void secondSuccessfulScanShouldRecordCheckOut() {
        LocalDate today = LocalDate.now();
        LocalDateTime checkIn = LocalDateTime.now().minusHours(2);
        StaffAttendance existing = new StaffAttendance();
        existing.setUserAccount(admin);
        existing.setAttendanceDate(today);
        existing.setCheckInAt(checkIn);
        when(attendanceRepository.findByUserAccountAndDateForUpdate(
                10L, today
        )).thenReturn(Optional.of(existing));
        when(attendanceRepository.saveAndFlush(existing))
                .thenReturn(existing);
        var result = transactionService.recordSuccessfulScan(10L);
        assertEquals("CHECKED_OUT", result.action());
        assertEquals(checkIn, result.checkInAt());
        assertNotNull(result.checkOutAt());
        assertFalse(result.checkOutAt().isBefore(checkIn));
        verify(attendanceRepository).saveAndFlush(existing);
    }
    @Test
    void completedAttendanceShouldNotBeModifiedByFurtherScan() {
        LocalDate today = LocalDate.now();
        LocalDateTime checkIn = LocalDateTime.now().minusHours(8);
        LocalDateTime checkOut = LocalDateTime.now().minusHours(1);
        StaffAttendance existing = new StaffAttendance();
        existing.setUserAccount(admin);
        existing.setAttendanceDate(today);
        existing.setCheckInAt(checkIn);
        existing.setCheckOutAt(checkOut);
        when(attendanceRepository.findByUserAccountAndDateForUpdate(
                10L, today
        )).thenReturn(Optional.of(existing));
        var result = transactionService.recordSuccessfulScan(10L);
        assertEquals("ALREADY_COMPLETED", result.action());
        assertEquals(checkIn, result.checkInAt());
        assertEquals(checkOut, result.checkOutAt());
        verify(attendanceRepository, never())
                .saveAndFlush(any(StaffAttendance.class));
    }
    @Test
    void missingAccountShouldBeRejected() {
        when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.empty());
        assertThrows(
                UserAccountNotFoundException.class,
                () -> transactionService.recordSuccessfulScan(10L)
        );
        verifyNoInteractions(profileRepository, attendanceRepository);
    }
    @Test
    void studentAccountShouldBeRejected() throws Exception {
        UserAccount student =
                new UserAccount("student01", "test-hash", Role.STUDENT);
        setId(student, 10L);
        when(userAccountRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(student));
        assertThrows(
                AccountRoleException.class,
                () -> transactionService.recordSuccessfulScan(10L)
        );
        verifyNoInteractions(profileRepository, attendanceRepository);
    }
    @Test
    void disabledAccountShouldBeRejected() {
        admin.setEnabled(false);
        assertThrows(
                AccountRoleException.class,
                () -> transactionService.recordSuccessfulScan(10L)
        );
        verifyNoInteractions(profileRepository, attendanceRepository);
    }
    @Test
    void missingFaceProfileShouldPreventAttendanceWrite() {
        when(profileRepository.findByUserAccount_Id(10L))
                .thenReturn(Optional.empty());
        assertThrows(
                AttendanceConflictException.class,
                () -> transactionService.recordSuccessfulScan(10L)
        );
        verifyNoInteractions(attendanceRepository);
    }
    @Test
    void inactiveFaceProfileShouldPreventAttendanceWrite() {
        activeProfile.setActive(false);
        assertThrows(
                AttendanceConflictException.class,
                () -> transactionService.recordSuccessfulScan(10L)
        );
        verifyNoInteractions(attendanceRepository);
    }
    @Test
    void invalidAccountIdShouldBeRejectedBeforeLock() {
        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.recordSuccessfulScan(0L)
        );
        verifyNoInteractions(
                userAccountRepository,
                profileRepository,
                attendanceRepository
        );
    }
    @Test
    void nullAccountIdShouldBeRejectedBeforeLock() {
        assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.recordSuccessfulScan(null)
        );
        verifyNoInteractions(
                userAccountRepository,
                profileRepository,
                attendanceRepository
        );
    }
    private static void setId(UserAccount account, Long id) {
        try {
            Field field = UserAccount.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(account, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(
                    "Could not assign test account ID.",
                    exception
            );
        }
    }
}
