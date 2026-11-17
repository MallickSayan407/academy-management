package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.config.FaceServiceProperties;
import org.springframework.stereotype.Service;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
@Service
public class FaceEmbeddingEncryptionService {
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final String KEY_ALGORITHM = "AES";
    private static final int KEY_LENGTH_BYTES = 32;
    private static final int NONCE_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final int TAG_LENGTH_BYTES = TAG_LENGTH_BITS / 8;
    private static final byte FORMAT_VERSION = 1;
    private static final int HEADER_LENGTH =
            1 + NONCE_LENGTH_BYTES;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final FaceServiceProperties properties;
    public FaceEmbeddingEncryptionService(FaceServiceProperties properties) {
        this.properties = properties;
    }
    /**
     * Encrypts face embedding bytes into a versioned envelope:
     * version (1 byte) + nonce (12 bytes) + ciphertext and GCM tag.
     */
    public byte[] encrypt(byte[] plaintext) {
        if (plaintext == null || plaintext.length == 0) {
            throw new IllegalArgumentException(
                    "Face embedding plaintext must not be null or empty.");
        }
        SecretKeySpec key = loadEncryptionKey();
        byte[] nonce = new byte[NONCE_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(nonce);
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    key,
                    new GCMParameterSpec(TAG_LENGTH_BITS, nonce)
            );
            cipher.updateAAD(new byte[]{FORMAT_VERSION});
            byte[] ciphertext = cipher.doFinal(plaintext);
            ByteBuffer envelope = ByteBuffer.allocate(
                    HEADER_LENGTH + ciphertext.length
            );
            envelope.put(FORMAT_VERSION);
            envelope.put(nonce);
            envelope.put(ciphertext);
            return envelope.array();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Face embedding encryption failed.", exception);
        }
    }
    /**
     * Decrypts and authenticates a previously encrypted face embedding.
     * Modified, truncated, or unsupported envelopes are rejected.
     */
    public byte[] decrypt(byte[] encryptedEnvelope) {
        if (encryptedEnvelope == null
                || encryptedEnvelope.length < HEADER_LENGTH + TAG_LENGTH_BYTES) {
            throw new IllegalArgumentException(
                    "Encrypted face embedding is missing or malformed.");
        }
        ByteBuffer envelope = ByteBuffer.wrap(encryptedEnvelope);
        byte version = envelope.get();
        if (version != FORMAT_VERSION) {
            throw new IllegalArgumentException(
                    "Unsupported face embedding encryption format version.");
        }
        byte[] nonce = new byte[NONCE_LENGTH_BYTES];
        envelope.get(nonce);
        byte[] ciphertext = new byte[envelope.remaining()];
        envelope.get(ciphertext);
        SecretKeySpec key = loadEncryptionKey();
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    new GCMParameterSpec(TAG_LENGTH_BITS, nonce)
            );
            cipher.updateAAD(new byte[]{FORMAT_VERSION});
            return cipher.doFinal(ciphertext);
        } catch (GeneralSecurityException exception) {
            throw new IllegalArgumentException(
                    "Encrypted face embedding authentication or decryption failed.",
                    exception
            );
        }
    }
    private SecretKeySpec loadEncryptionKey() {
        String configuredKey = properties.getEncryptionKeyBase64();
        if (configuredKey == null || configuredKey.isBlank()) {
            throw new IllegalStateException(
                    "Face embedding encryption key is not configured.");
        }
        final byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(configuredKey);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Face embedding encryption key must be valid Base64.",
                    exception
            );
        }
        if (keyBytes.length != KEY_LENGTH_BYTES) {
            throw new IllegalStateException(
                    "Face embedding encryption key must decode to exactly 32 bytes.");
        }
        return new SecretKeySpec(keyBytes, KEY_ALGORITHM);
    }
}