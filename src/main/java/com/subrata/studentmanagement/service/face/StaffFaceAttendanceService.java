package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.entity.StaffFaceProfile;
import com.subrata.studentmanagement.exception.AccountRoleException;
import com.subrata.studentmanagement.exception.AttendanceConflictException;
import com.subrata.studentmanagement.repository.StaffFaceProfileRepository;
import org.springframework.stereotype.Service;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
@Service
public class StaffFaceAttendanceService {
    private static final int EMBEDDING_DIMENSIONS = 128;
    private static final int EMBEDDING_BYTES =
            EMBEDDING_DIMENSIONS * Double.BYTES;
    private final StaffFaceEnrollmentValidator enrollmentValidator;
    private final StaffFaceProfileRepository staffFaceProfileRepository;
    private final FaceEmbeddingEncryptionService encryptionService;
    private final FaceServiceClient faceServiceClient;
    private final StaffFaceAttendanceTransactionService transactionService;
    public StaffFaceAttendanceService(
            StaffFaceEnrollmentValidator enrollmentValidator,
            StaffFaceProfileRepository staffFaceProfileRepository,
            FaceEmbeddingEncryptionService encryptionService,
            FaceServiceClient faceServiceClient,
            StaffFaceAttendanceTransactionService transactionService
    ) {
        this.enrollmentValidator = enrollmentValidator;
        this.staffFaceProfileRepository = staffFaceProfileRepository;
        this.encryptionService = encryptionService;
        this.faceServiceClient = faceServiceClient;
        this.transactionService = transactionService;
    }
    public StaffFaceAttendanceTransactionService.AttendanceScanResult
    scanCurrentStaff(
            String authenticatedLoginId,
            String imageBase64
    ) {
        Long userAccountId =
                enrollmentValidator.validateCurrentStaff(authenticatedLoginId);
        StaffFaceProfile profile = staffFaceProfileRepository
                .findByUserAccount_Id(userAccountId)
                .orElseThrow(() ->
                        new AttendanceConflictException(
                                "Face enrollment is required before attendance scanning."
                        )
                );
        if (!profile.isActive()) {
            throw new AttendanceConflictException(
                    "The staff face enrollment is inactive."
            );
        }
        byte[] plaintext = encryptionService.decrypt(
                profile.getEncryptedEmbedding()
        );
        List<Double> template;
        try {
            template = deserializeEmbedding(plaintext);
        } finally {
            Arrays.fill(plaintext, (byte) 0);
        }
        FaceServiceClient.FaceVerificationResult verification =
                faceServiceClient.verify(imageBase64, template);
        if (!verification.matched()) {
            throw new AccountRoleException(
                    "Face verification failed. Attendance was not recorded."
            );
        }
        return transactionService.recordSuccessfulScan(userAccountId);
    }
    private List<Double> deserializeEmbedding(byte[] plaintext) {
        if (plaintext == null || plaintext.length != EMBEDDING_BYTES) {
            throw new IllegalArgumentException(
                    "The stored face embedding has an invalid size."
            );
        }
        ByteBuffer buffer = ByteBuffer
                .wrap(plaintext)
                .order(ByteOrder.BIG_ENDIAN);
        List<Double> embedding = new ArrayList<>(EMBEDDING_DIMENSIONS);
        for (int i = 0; i < EMBEDDING_DIMENSIONS; i++) {
            double value = buffer.getDouble();
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException(
                        "The stored face embedding contains an invalid value."
                );
            }
            embedding.add(value);
        }
        return List.copyOf(embedding);
    }
}
