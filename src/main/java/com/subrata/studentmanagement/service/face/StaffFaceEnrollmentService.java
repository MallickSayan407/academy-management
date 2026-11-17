package com.subrata.studentmanagement.service.face;
import org.springframework.stereotype.Service;
import java.nio.ByteBuffer;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
@Service
public class StaffFaceEnrollmentService {
    private static final int EMBEDDING_DIMENSIONS = 128;
    private static final int EMBEDDING_BYTES =
            EMBEDDING_DIMENSIONS * Double.BYTES;
    private final StaffFaceEnrollmentValidator enrollmentValidator;
    private final StaffFaceEnrollmentTransactionService transactionService;
    private final FaceServiceClient faceServiceClient;
    private final FaceEmbeddingEncryptionService encryptionService;
    public StaffFaceEnrollmentService(
            StaffFaceEnrollmentValidator enrollmentValidator,
            StaffFaceEnrollmentTransactionService transactionService,
            FaceServiceClient faceServiceClient,
            FaceEmbeddingEncryptionService encryptionService
    ) {
        this.enrollmentValidator = enrollmentValidator;
        this.transactionService = transactionService;
        this.faceServiceClient = faceServiceClient;
        this.encryptionService = encryptionService;
    }
    public EnrollmentResult enrollCurrentStaffFace(
            String authenticatedLoginId,
            String imageBase64
    ) {
        // Read-only account validation completes before the network request.
        Long userAccountId =
                enrollmentValidator.validateCurrentStaff(authenticatedLoginId);
        // Python extraction happens outside a database transaction.
        List<Double> embedding =
                faceServiceClient.extractEmbedding(imageBase64);
        byte[] embeddingBytes = serializeEmbedding(embedding);
        byte[] encryptedEmbedding;
        try {
            encryptedEmbedding = encryptionService.encrypt(embeddingBytes);
        } finally {
            Arrays.fill(embeddingBytes, (byte) 0);
        }
        // The separate transactional service locks and revalidates the account.
        LocalDateTime enrolledAt = transactionService.saveEnrollment(
                userAccountId,
                encryptedEmbedding
        );
        return new EnrollmentResult(true, enrolledAt);
    }
    private byte[] serializeEmbedding(List<Double> embedding) {
        if (embedding == null
                || embedding.size() != EMBEDDING_DIMENSIONS) {
            throw new IllegalArgumentException(
                    "Face embedding must contain exactly 128 values."
            );
        }
        ByteBuffer buffer = ByteBuffer.allocate(EMBEDDING_BYTES);
        for (Double value : embedding) {
            if (value == null || !Double.isFinite(value)) {
                throw new IllegalArgumentException(
                        "Face embedding contains an invalid value."
                );
            }
            buffer.putDouble(value);
        }
        return buffer.array();
    }
    public record EnrollmentResult(
            boolean enrolled,
            LocalDateTime enrolledAt
    ) {
    }
}