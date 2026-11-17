package com.subrata.studentmanagement.service.face;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.nio.ByteBuffer;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class StaffFaceEnrollmentServiceTest {
    @Mock
    private StaffFaceEnrollmentValidator enrollmentValidator;
    @Mock
    private StaffFaceEnrollmentTransactionService transactionService;
    @Mock
    private FaceServiceClient faceServiceClient;
    @Mock
    private FaceEmbeddingEncryptionService encryptionService;
    private StaffFaceEnrollmentService service;
    private List<Double> validEmbedding;
    @BeforeEach
    void setUp() {
        service = new StaffFaceEnrollmentService(
                enrollmentValidator,
                transactionService,
                faceServiceClient,
                encryptionService
        );
        validEmbedding = Collections.nCopies(128, 0.125);
    }
    @Test
    void successfulEnrollmentShouldValidateExtractEncryptAndPersist() {
        LocalDateTime enrolledAt = LocalDateTime.of(2026, 11, 14, 10, 30);
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(faceServiceClient.extractEmbedding("valid-image"))
                .thenReturn(validEmbedding);
        when(encryptionService.encrypt(any(byte[].class)))
                .thenReturn(new byte[]{1, 2, 3});
        when(transactionService.saveEnrollment(10L, new byte[]{1, 2, 3}))
                .thenReturn(enrolledAt);
        StaffFaceEnrollmentService.EnrollmentResult result =
                service.enrollCurrentStaffFace("admin01", "valid-image");
        assertTrue(result.enrolled());
        assertEquals(enrolledAt, result.enrolledAt());
        InOrder order = inOrder(
                enrollmentValidator,
                faceServiceClient,
                encryptionService,
                transactionService
        );
        order.verify(enrollmentValidator).validateCurrentStaff("admin01");
        order.verify(faceServiceClient).extractEmbedding("valid-image");
        order.verify(encryptionService).encrypt(any(byte[].class));
        order.verify(transactionService)
                .saveEnrollment(10L, new byte[]{1, 2, 3});
    }
    @Test
    void embeddingShouldBeSerializedAs128BigEndianDoubles() {
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(faceServiceClient.extractEmbedding("valid-image"))
                .thenReturn(validEmbedding);
        byte[][] serializedHolder = new byte[1][];
        doAnswer(invocation -> {
            serializedHolder[0] = ((byte[]) invocation.getArgument(0)).clone();
            return new byte[]{9};
        }).when(encryptionService).encrypt(any(byte[].class));
        when(transactionService.saveEnrollment(10L, new byte[]{9}))
                .thenReturn(LocalDateTime.of(2026, 11, 14, 10, 30));
        service.enrollCurrentStaffFace("admin01", "valid-image");
        verify(encryptionService).encrypt(any(byte[].class));
        byte[] serialized = serializedHolder[0];
        assertEquals(128 * Double.BYTES, serialized.length);
        ByteBuffer buffer = ByteBuffer.wrap(serialized);
        for (int i = 0; i < 128; i++) {
            assertEquals(0.125, buffer.getDouble(), 0.0000001);
        }
    }
    @Test
    void incorrectEmbeddingDimensionsShouldBeRejected() {
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(faceServiceClient.extractEmbedding("valid-image"))
                .thenReturn(Collections.nCopies(127, 0.125));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.enrollCurrentStaffFace("admin01", "valid-image")
        );
        verifyNoInteractions(encryptionService, transactionService);
    }
    @Test
    void nullEmbeddingShouldBeRejected() {
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(faceServiceClient.extractEmbedding("valid-image"))
                .thenReturn(null);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.enrollCurrentStaffFace("admin01", "valid-image")
        );
        verifyNoInteractions(encryptionService, transactionService);
    }
    @Test
    void nonFiniteEmbeddingValueShouldBeRejected() {
        List<Double> invalidEmbedding = new java.util.ArrayList<>(
                Collections.nCopies(128, 0.125)
        );
        invalidEmbedding.set(50, Double.NaN);
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(faceServiceClient.extractEmbedding("valid-image"))
                .thenReturn(invalidEmbedding);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.enrollCurrentStaffFace("admin01", "valid-image")
        );
        verifyNoInteractions(encryptionService, transactionService);
    }
    @Test
    void nullEmbeddingValueShouldBeRejected() {
        List<Double> invalidEmbedding = new java.util.ArrayList<>(
                Collections.nCopies(128, 0.125)
        );
        invalidEmbedding.set(50, null);
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(faceServiceClient.extractEmbedding("valid-image"))
                .thenReturn(invalidEmbedding);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.enrollCurrentStaffFace("admin01", "valid-image")
        );
        verifyNoInteractions(encryptionService, transactionService);
    }
    @Test
    void accountValidationFailureShouldPreventFaceServiceCall() {
        when(enrollmentValidator.validateCurrentStaff("student01"))
                .thenThrow(new IllegalStateException("Not eligible"));
        assertThrows(
                IllegalStateException.class,
                () -> service.enrollCurrentStaffFace("student01", "valid-image")
        );
        verifyNoInteractions(
                faceServiceClient,
                encryptionService,
                transactionService
        );
    }
    @Test
    void faceExtractionFailureShouldPreventEncryptionAndPersistence() {
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(faceServiceClient.extractEmbedding("bad-image"))
                .thenThrow(new FaceServiceClient.FaceServiceException(
                        "Face extraction failed.",
                        422
                ));
        assertThrows(
                FaceServiceClient.FaceServiceException.class,
                () -> service.enrollCurrentStaffFace("admin01", "bad-image")
        );
        verifyNoInteractions(encryptionService, transactionService);
    }
    @Test
    void encryptionFailureShouldPreventPersistence() {
        when(enrollmentValidator.validateCurrentStaff("admin01"))
                .thenReturn(10L);
        when(faceServiceClient.extractEmbedding("valid-image"))
                .thenReturn(validEmbedding);
        when(encryptionService.encrypt(any(byte[].class)))
                .thenThrow(new IllegalStateException("Encryption unavailable"));
        assertThrows(
                IllegalStateException.class,
                () -> service.enrollCurrentStaffFace("admin01", "valid-image")
        );
        verifyNoInteractions(transactionService);
    }
}