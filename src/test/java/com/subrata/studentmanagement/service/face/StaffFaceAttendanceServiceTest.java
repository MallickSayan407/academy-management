package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.entity.StaffFaceProfile;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.AttendanceConflictException;
import com.subrata.studentmanagement.repository.StaffFaceProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class StaffFaceAttendanceServiceTest {
    @Mock
    private StaffFaceEnrollmentValidator enrollmentValidator;
    @Mock
    private StaffFaceProfileRepository profileRepository;
    @Mock
    private FaceEmbeddingEncryptionService encryptionService;
    @Mock
    private FaceServiceClient faceServiceClient;
    @Mock
    private StaffFaceAttendanceTransactionService transactionService;
    private StaffFaceAttendanceService service;
    private StaffFaceProfile profile;
    private byte[] encrypted;
    private byte[] serialized;
    @BeforeEach
    void setUp() {
        service = new StaffFaceAttendanceService(
                enrollmentValidator,
                profileRepository,
                encryptionService,
                faceServiceClient,
                transactionService
        );
        profile = new StaffFaceProfile();
        profile.setActive(true);
        encrypted = new byte[]{1, 2, 3};
        profile.setEncryptedEmbedding(encrypted);
        ByteBuffer buffer = ByteBuffer.allocate(128 * Double.BYTES);
        for (int i = 0; i < 128; i++) {
            buffer.putDouble(0.125);
        }
        serialized = buffer.array();
    }
    @Test
    void successfulVerificationShouldRecordAttendance() {
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(profileRepository.findByUserAccount_Id(10L))
                .thenReturn(Optional.of(profile));
        when(encryptionService.decrypt(any(byte[].class)))
                .thenReturn(serialized);
        when(faceServiceClient.verify(eq("valid-image"), anyList()))
                .thenReturn(new FaceServiceClient.FaceVerificationResult(
                        true, 0.8, 0.363
                ));
        StaffFaceAttendanceTransactionService.AttendanceScanResult expected =
                new StaffFaceAttendanceTransactionService.AttendanceScanResult(
                        "CHECKED_IN",
                        java.time.LocalDate.of(2026, 11, 14),
                        java.time.LocalDateTime.of(2026, 11, 14, 9, 0),
                        null
                );
        when(transactionService.recordSuccessfulScan(10L))
                .thenReturn(expected);
        var result = service.scanCurrentStaff("admin01", "valid-image");
        assertSame(expected, result);
        ArgumentCaptor<List<Double>> templateCaptor =
                ArgumentCaptor.forClass(List.class);
        verify(faceServiceClient).verify(
                eq("valid-image"),
                templateCaptor.capture()
        );
        assertEquals(128, templateCaptor.getValue().size());
        assertEquals(0.125, templateCaptor.getValue().get(0));
        verify(transactionService).recordSuccessfulScan(10L);
    }
    @Test
    void faceMismatchShouldNotRecordAttendance() {
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(profileRepository.findByUserAccount_Id(10L))
                .thenReturn(Optional.of(profile));
        when(encryptionService.decrypt(any(byte[].class)))
                .thenReturn(serialized);
        when(faceServiceClient.verify(eq("other-face"), anyList()))
                .thenReturn(new FaceServiceClient.FaceVerificationResult(
                        false, 0.2, 0.363
                ));
        assertThrows(
                AccountRoleException.class,
                () -> service.scanCurrentStaff("admin01", "other-face")
        );
        verify(transactionService, never()).recordSuccessfulScan(any());
    }
    @Test
    void missingFaceProfileShouldPreventVerification() {
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(profileRepository.findByUserAccount_Id(10L))
                .thenReturn(Optional.empty());
        assertThrows(
                AttendanceConflictException.class,
                () -> service.scanCurrentStaff("admin01", "valid-image")
        );
        verifyNoInteractions(
                encryptionService,
                faceServiceClient,
                transactionService
        );
    }
    @Test
    void inactiveFaceProfileShouldPreventVerification() {
        profile.setActive(false);
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(profileRepository.findByUserAccount_Id(10L))
                .thenReturn(Optional.of(profile));
        assertThrows(
                AttendanceConflictException.class,
                () -> service.scanCurrentStaff("admin01", "valid-image")
        );
        verifyNoInteractions(
                encryptionService,
                faceServiceClient,
                transactionService
        );
    }
    @Test
    void invalidStoredEmbeddingLengthShouldPreventVerification() {
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(profileRepository.findByUserAccount_Id(10L))
                .thenReturn(Optional.of(profile));
        when(encryptionService.decrypt(any(byte[].class)))
                .thenReturn(new byte[100]);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.scanCurrentStaff("admin01", "valid-image")
        );
        verifyNoInteractions(faceServiceClient, transactionService);
    }
    @Test
    void nonFiniteStoredEmbeddingValueShouldBeRejected() {
        ByteBuffer invalid = ByteBuffer.allocate(128 * Double.BYTES);
        for (int i = 0; i < 128; i++) {
            invalid.putDouble(i == 12 ? Double.NaN : 0.125);
        }
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(profileRepository.findByUserAccount_Id(10L))
                .thenReturn(Optional.of(profile));
        when(encryptionService.decrypt(any(byte[].class)))
                .thenReturn(invalid.array());
        assertThrows(
                IllegalArgumentException.class,
                () -> service.scanCurrentStaff("admin01", "valid-image")
        );
        verifyNoInteractions(faceServiceClient, transactionService);
    }
    @Test
    void accountValidationFailureShouldPreventProfileLookup() {
        when(enrollmentValidator.validateCurrentStaff("student01"))
                .thenThrow(new AccountRoleException("Not eligible"));
        assertThrows(
                AccountRoleException.class,
                () -> service.scanCurrentStaff("student01", "valid-image")
        );
        verifyNoInteractions(
                profileRepository,
                encryptionService,
                faceServiceClient,
                transactionService
        );
    }
}
