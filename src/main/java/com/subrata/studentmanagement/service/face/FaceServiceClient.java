package com.subrata.studentmanagement.service.face;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.subrata.studentmanagement.config.FaceServiceProperties;
import org.springframework.stereotype.Component;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
@Component
public class FaceServiceClient {
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int MIN_SECRET_BYTES = 32;
    private static final int MAX_RESPONSE_BYTES = 64 * 1024;
    private static final int EMBEDDING_DIMENSIONS = 128;
    private static final String EXTRACT_PATH = "/internal/v1/face/extract";
    private static final String VERIFY_PATH = "/internal/v1/face/verify";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final FaceServiceProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final URI serviceBaseUri;
    public FaceServiceClient(
            FaceServiceProperties properties,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        validateTimeouts();
        this.serviceBaseUri = validateLoopbackBaseUrl(
                properties.getServiceBaseUrl()
        );
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(
                        properties.getConnectTimeoutSeconds()
                ))
                .followRedirects(HttpClient.Redirect.NEVER)
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }
    public List<Double> extractEmbedding(String imageBase64) {
        requireImage(imageBase64);
        JsonNode response = post(
                EXTRACT_PATH,
                Map.of("imageBase64", imageBase64)
        );
        JsonNode embeddingNode = response.get("embedding");
        JsonNode dimensionsNode = response.get("dimensions");
        if (embeddingNode == null
                || !embeddingNode.isArray()
                || dimensionsNode == null
                || !dimensionsNode.canConvertToInt()
                || dimensionsNode.asInt() != EMBEDDING_DIMENSIONS
                || embeddingNode.size() != EMBEDDING_DIMENSIONS) {
            throw new FaceServiceException(
                    "Face service returned an invalid embedding."
            );
        }
        List<Double> embedding = new java.util.ArrayList<>(
                EMBEDDING_DIMENSIONS
        );
        for (JsonNode value : embeddingNode) {
            if (!value.isNumber() || !Double.isFinite(value.asDouble())) {
                throw new FaceServiceException(
                        "Face service returned an invalid embedding."
                );
            }
            embedding.add(value.asDouble());
        }
        return List.copyOf(embedding);
    }
    public FaceVerificationResult verify(
            String imageBase64,
            List<Double> encryptedTemplateDecryptedForVerification
    ) {
        requireImage(imageBase64);
        if (encryptedTemplateDecryptedForVerification == null
                || encryptedTemplateDecryptedForVerification.size()
                != EMBEDDING_DIMENSIONS
                || encryptedTemplateDecryptedForVerification.stream()
                .anyMatch(value -> value == null || !Double.isFinite(value))) {
            throw new IllegalArgumentException(
                    "The stored face template is invalid."
            );
        }
        JsonNode response = post(
                VERIFY_PATH,
                Map.of(
                        "imageBase64", imageBase64,
                        "template", encryptedTemplateDecryptedForVerification
                )
        );
        JsonNode matchedNode = response.get("matched");
        JsonNode scoreNode = response.get("score");
        JsonNode thresholdNode = response.get("threshold");
        if (matchedNode == null
                || !matchedNode.isBoolean()
                || scoreNode == null
                || !scoreNode.isNumber()
                || thresholdNode == null
                || !thresholdNode.isNumber()) {
            throw new FaceServiceException(
                    "Face service returned an invalid verification result."
            );
        }
        double score = scoreNode.asDouble();
        double threshold = thresholdNode.asDouble();
        boolean matched = matchedNode.asBoolean();
        if (!Double.isFinite(score)
                || !Double.isFinite(threshold)
                || score < -1.0
                || score > 1.0
                || threshold < -1.0
                || threshold > 1.0
                || matched != (score >= threshold)) {
            throw new FaceServiceException(
                    "Face service returned an inconsistent verification result."
            );
        }
        return new FaceVerificationResult(
                matched,
                score,
                threshold
        );
    }
    private JsonNode post(String path, Object payload) {
        requireConfiguredSecret();
        final byte[] requestBody;
        try {
            // Serialize exactly once. These same bytes are signed and sent.
            requestBody = objectMapper.writeValueAsBytes(payload);
        } catch (IOException exception) {
            throw new FaceServiceException(
                    "Could not prepare the face-service request."
            );
        }
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        String nonce = generateNonce();
        String signature = sign(timestamp, nonce, requestBody);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(serviceBaseUri.resolve(path))
                .timeout(Duration.ofSeconds(
                        properties.getRequestTimeoutSeconds()
                ))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("X-Academy-Timestamp", timestamp)
                .header("X-Academy-Nonce", nonce)
                .header("X-Academy-Signature", signature)
                .POST(HttpRequest.BodyPublishers.ofByteArray(requestBody))
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofInputStream()
            );
            byte[] responseBody;
            try (InputStream bodyStream = response.body()) {
                responseBody = bodyStream.readNBytes(
                        MAX_RESPONSE_BYTES + 1
                );
            }
            if (responseBody.length > MAX_RESPONSE_BYTES) {
                throw new FaceServiceException(
                        "Face service response exceeded the permitted size."
                );
            }
            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new FaceServiceException(
                        "Face service request failed with HTTP status "
                                + response.statusCode() + ".",
                        response.statusCode()
                );
            }
            JsonNode json = objectMapper.readTree(responseBody);
            if (json == null || !json.isObject()) {
                throw new FaceServiceException(
                        "Face service returned an invalid response."
                );
            }
            return json;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new FaceServiceException(
                    "Face service request was interrupted."
            );
        } catch (IOException exception) {
            throw new FaceServiceException(
                    "Face service is unavailable or returned invalid data."
            );
        }
    }
    private String sign(
            String timestamp,
            String nonce,
            byte[] requestBody
    ) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            byte[] secretBytes = properties.getServiceSecret()
                    .getBytes(StandardCharsets.UTF_8);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
            mac.update(timestamp.getBytes(StandardCharsets.US_ASCII));
            mac.update((byte) '\n');
            mac.update(nonce.getBytes(StandardCharsets.UTF_8));
            mac.update((byte) '\n');
            mac.update(requestBody);
            return HexFormat.of().formatHex(mac.doFinal());
        } catch (GeneralSecurityException exception) {
            throw new FaceServiceException(
                    "Could not authenticate the face-service request."
            );
        }
    }
    private void requireConfiguredSecret() {
        String secret = properties.getServiceSecret();
        if (secret == null
                || secret.getBytes(StandardCharsets.UTF_8).length
                < MIN_SECRET_BYTES) {
            throw new FaceServiceException(
                    "Face-service authentication is not configured."
            );
        }
    }
    private static String generateNonce() {
        byte[] nonceBytes = new byte[32];
        SECURE_RANDOM.nextBytes(nonceBytes);
        return HexFormat.of().formatHex(nonceBytes);
    }
    private static void requireImage(String imageBase64) {
        final int maxImageBytes = 4 * 1024 * 1024;
        final int maxEncodedLength = 4 * ((maxImageBytes + 2) / 3);
        if (imageBase64 == null || imageBase64.isBlank()) {
            throw new IllegalArgumentException(
                    "A face image is required."
            );
        }
        if (imageBase64.length() > maxEncodedLength) {
            throw new IllegalArgumentException(
                    "Face image exceeds the allowed size."
            );
        }
        final byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(imageBase64);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Face image must use valid Base64 encoding."
            );
        }
        if (decoded.length == 0 || decoded.length > maxImageBytes) {
            throw new IllegalArgumentException(
                    "Face image exceeds the allowed size."
            );
        }
    }
    private void validateTimeouts() {
        if (properties.getConnectTimeoutSeconds() < 1
                || properties.getRequestTimeoutSeconds() < 1) {
            throw new IllegalStateException(
                    "Face-service timeouts must be positive."
            );
        }
    }
    private static URI validateLoopbackBaseUrl(String configuredUrl) {
        try {
            if (configuredUrl == null || configuredUrl.isBlank()) {
                throw new IllegalStateException(
                        "Face service URL must be configured."
                );
            }
            URI uri = URI.create(configuredUrl);
            if (!"http".equalsIgnoreCase(uri.getScheme())
                    || !"127.0.0.1".equals(uri.getHost())
                    || uri.getUserInfo() != null
                    || uri.getQuery() != null
                    || uri.getFragment() != null
                    || (uri.getPort() != -1
                    && (uri.getPort() < 1 || uri.getPort() > 65535))
                    || (uri.getPath() != null
                    && !uri.getPath().isEmpty()
                    && !"/".equals(uri.getPath()))) {
                throw new IllegalStateException(
                        "Face service URL must use http://127.0.0.1 with an optional valid port."
                );
            }
            return uri;
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Invalid face-service loopback URL.",
                    exception
            );
        }
    }
    public record FaceVerificationResult(
            boolean matched,
            double score,
            double threshold
    ) {
    }
    public static class FaceServiceException extends RuntimeException {
        private final int httpStatus;
        public FaceServiceException(String message) {
            this(message, 0);
        }
        public FaceServiceException(String message, int httpStatus) {
            super(message);
            this.httpStatus = httpStatus;
        }
        public int getHttpStatus() {
            return httpStatus;
        }
    }
}