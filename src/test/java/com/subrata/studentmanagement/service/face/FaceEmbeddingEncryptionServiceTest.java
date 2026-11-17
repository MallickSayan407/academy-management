package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.config.FaceServiceProperties;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;
class FaceEmbeddingEncryptionServiceTest {
    private static final String VALID_KEY =
            Base64.getEncoder().encodeToString(new byte[32]);
    private FaceEmbeddingEncryptionService createService(String key) {
        FaceServiceProperties properties = new FaceServiceProperties();
        properties.setEncryptionKeyBase64(key);
        return new FaceEmbeddingEncryptionService(properties);
    }
    @Test
    void encryptAndDecryptShouldPreserveOriginalBytes() {
        FaceEmbeddingEncryptionService service = createService(VALID_KEY);
        byte[] original = "test-face-embedding-data"
                .getBytes(StandardCharsets.UTF_8);
        byte[] encrypted = service.encrypt(original);
        byte[] decrypted = service.decrypt(encrypted);
        assertArrayEquals(original, decrypted);
        assertFalse(Arrays.equals(original, encrypted));
    }
    @Test
    void eachEncryptionShouldUseDifferentNonce() {
        FaceEmbeddingEncryptionService service = createService(VALID_KEY);
        byte[] original = "same-input".getBytes(StandardCharsets.UTF_8);
        byte[] first = service.encrypt(original);
        byte[] second = service.encrypt(original);
        assertFalse(Arrays.equals(first, second));
        assertArrayEquals(original, service.decrypt(first));
        assertArrayEquals(original, service.decrypt(second));
    }
    @Test
    void envelopeShouldContainSupportedVersion() {
        FaceEmbeddingEncryptionService service = createService(VALID_KEY);
        byte[] encrypted = service.encrypt(
                "embedding".getBytes(StandardCharsets.UTF_8));
        assertEquals(1, Byte.toUnsignedInt(encrypted[0]));
        assertTrue(encrypted.length >= 1 + 12 + 16);
    }
    @Test
    void modifiedCiphertextShouldFailAuthentication() {
        FaceEmbeddingEncryptionService service = createService(VALID_KEY);
        byte[] encrypted = service.encrypt(
                "embedding".getBytes(StandardCharsets.UTF_8));
        encrypted[encrypted.length - 1] ^= 0x01;
        assertThrows(
                IllegalArgumentException.class,
                () -> service.decrypt(encrypted)
        );
    }
    @Test
    void differentKeyShouldFailAuthentication() {
        FaceEmbeddingEncryptionService firstService =
                createService(VALID_KEY);
        byte[] encrypted = firstService.encrypt(
                "embedding".getBytes(StandardCharsets.UTF_8));
        byte[] differentKey = new byte[32];
        Arrays.fill(differentKey, (byte) 7);
        FaceEmbeddingEncryptionService secondService =
                createService(Base64.getEncoder().encodeToString(differentKey));
        assertThrows(
                IllegalArgumentException.class,
                () -> secondService.decrypt(encrypted)
        );
    }
    @Test
    void missingKeyShouldBeRejected() {
        FaceEmbeddingEncryptionService service = createService("");
        assertThrows(
                IllegalStateException.class,
                () -> service.encrypt(new byte[]{1, 2, 3})
        );
    }
    @Test
    void incorrectlySizedKeyShouldBeRejected() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);
        FaceEmbeddingEncryptionService service = createService(shortKey);
        assertThrows(
                IllegalStateException.class,
                () -> service.encrypt(new byte[]{1, 2, 3})
        );
    }
    @Test
    void invalidBase64KeyShouldBeRejected() {
        FaceEmbeddingEncryptionService service =
                createService("not-valid-base64!");
        assertThrows(
                IllegalStateException.class,
                () -> service.encrypt(new byte[]{1, 2, 3})
        );
    }
    @Test
    void emptyPlaintextShouldBeRejected() {
        FaceEmbeddingEncryptionService service = createService(VALID_KEY);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.encrypt(new byte[0])
        );
    }
    @Test
    void nullPlaintextShouldBeRejected() {
        FaceEmbeddingEncryptionService service = createService(VALID_KEY);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.encrypt(null)
        );
    }
    @Test
    void nullOrTruncatedEnvelopeShouldBeRejected() {
        FaceEmbeddingEncryptionService service = createService(VALID_KEY);
        assertThrows(
                IllegalArgumentException.class,
                () -> service.decrypt(null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> service.decrypt(new byte[10])
        );
    }
    @Test
    void unsupportedVersionShouldBeRejected() {
        FaceEmbeddingEncryptionService service = createService(VALID_KEY);
        byte[] encrypted = service.encrypt(
                "embedding".getBytes(StandardCharsets.UTF_8));
        encrypted[0] = 2;
        assertThrows(
                IllegalArgumentException.class,
                () -> service.decrypt(encrypted)
        );
    }
}