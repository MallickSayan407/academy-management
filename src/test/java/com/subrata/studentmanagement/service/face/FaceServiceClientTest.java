package com.subrata.studentmanagement.service.face;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.subrata.studentmanagement.config.FaceServiceProperties;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
class FaceServiceClientTest {
    private static final String SECRET =
            "test-secret-that-is-at-least-32-bytes-long";
    private static final String TEST_IMAGE =
            "dGVzdC1pbWFnZS1ieXRlcw==";
    private final ObjectMapper objectMapper = new ObjectMapper();
    private HttpServer server;
    private FaceServiceClient client;
    private final AtomicReference<ServerResponse> serverResponse =
            new AtomicReference<>();
    private final AtomicReference<CapturedRequest> capturedRequest =
            new AtomicReference<>();
    private final AtomicInteger requestCount = new AtomicInteger();
    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        server.createContext("/", this::handleRequest);
        server.start();
        serverResponse.set(new ServerResponse(
                200,
                validEmbeddingResponse()
        ));
        client = createClient(
                "http://127.0.0.1:" + server.getAddress().getPort(),
                SECRET
        );
    }
    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }
    @Test
    void extractEmbeddingShouldReturn128ValuesAndSendSignedRequest()
            throws Exception {
        List<Double> embedding = client.extractEmbedding(TEST_IMAGE);
        assertEquals(128, embedding.size());
        assertTrue(embedding.stream().allMatch(Double::isFinite));
        assertEquals(0.125, embedding.get(0));
        CapturedRequest request = capturedRequest.get();
        assertNotNull(request);
        assertEquals(
                "/internal/v1/face/extract",
                request.path()
        );
        assertEquals("POST", request.method());
        assertEquals(
                "application/json",
                request.contentType()
        );
        JsonNode requestJson = objectMapper.readTree(request.body());
        assertEquals(
                TEST_IMAGE,
                requestJson.get("imageBase64").asText()
        );
        assertValidSignature(request);
        assertEquals(64, request.nonce().length());
        assertTrue(request.nonce().matches("[0-9a-f]{64}"));
    }
    @Test
    void verifyShouldReturnValidVerificationResult()
            throws Exception {
        serverResponse.set(new ServerResponse(
                200,
                """
                {
                  "matched": true,
                  "score": 0.82,
                  "threshold": 0.363
                }
                """
        ));
        List<Double> template = java.util.Collections.nCopies(
                128,
                0.25
        );
        FaceServiceClient.FaceVerificationResult result =
                client.verify(TEST_IMAGE, template);
        assertTrue(result.matched());
        assertEquals(0.82, result.score(), 0.000001);
        assertEquals(0.363, result.threshold(), 0.000001);
        CapturedRequest request = capturedRequest.get();
        assertNotNull(request);
        assertEquals(
                "/internal/v1/face/verify",
                request.path()
        );
        JsonNode requestJson = objectMapper.readTree(request.body());
        assertEquals(
                TEST_IMAGE,
                requestJson.get("imageBase64").asText()
        );
        assertEquals(128, requestJson.get("template").size());
        assertValidSignature(request);
    }
    @Test
    void extractEmbeddingShouldRejectIncorrectDimensions() {
        serverResponse.set(new ServerResponse(
                200,
                """
                {
                  "dimensions": 2,
                  "embedding": [0.1, 0.2]
                }
                """
        ));
        assertThrows(
                FaceServiceClient.FaceServiceException.class,
                () -> client.extractEmbedding(TEST_IMAGE)
        );
    }
    @Test
    void extractEmbeddingShouldRejectNonFiniteOrInvalidValues() {
        serverResponse.set(new ServerResponse(
                200,
                """
                {
                  "dimensions": 128,
                  "embedding": []
                }
                """
        ));
        assertThrows(
                FaceServiceClient.FaceServiceException.class,
                () -> client.extractEmbedding(TEST_IMAGE)
        );
    }
    @Test
    void verifyShouldRejectInconsistentMatchResult() {
        serverResponse.set(new ServerResponse(
                200,
                """
                {
                  "matched": true,
                  "score": 0.20,
                  "threshold": 0.363
                }
                """
        ));
        List<Double> template = java.util.Collections.nCopies(
                128,
                0.25
        );
        assertThrows(
                FaceServiceClient.FaceServiceException.class,
                () -> client.verify(TEST_IMAGE, template)
        );
    }
    @Test
    void verifyShouldRejectOutOfRangeScore() {
        serverResponse.set(new ServerResponse(
                200,
                """
                {
                  "matched": true,
                  "score": 1.5,
                  "threshold": 0.363
                }
                """
        ));
        List<Double> template = java.util.Collections.nCopies(
                128,
                0.25
        );
        assertThrows(
                FaceServiceClient.FaceServiceException.class,
                () -> client.verify(TEST_IMAGE, template)
        );
    }
    @Test
    void serviceErrorShouldPreserveHttpStatus() {
        serverResponse.set(new ServerResponse(
                503,
                """
                {"error":"service unavailable"}
                """
        ));
        FaceServiceClient.FaceServiceException exception =
                assertThrows(
                        FaceServiceClient.FaceServiceException.class,
                        () -> client.extractEmbedding(TEST_IMAGE)
                );
        assertEquals(503, exception.getHttpStatus());
    }
    @Test
    void invalidImageShouldBeRejectedBeforeNetworkRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> client.extractEmbedding("not-valid-base64!")
        );
        assertEquals(0, requestCount.get());
    }
    @Test
    void blankImageShouldBeRejectedBeforeNetworkRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> client.extractEmbedding("   ")
        );
        assertEquals(0, requestCount.get());
    }
    @Test
    void invalidTemplateShouldBeRejectedBeforeNetworkRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> client.verify(TEST_IMAGE, List.of(0.1, 0.2))
        );
        assertEquals(0, requestCount.get());
    }
    @Test
    void missingServiceSecretShouldPreventNetworkRequest() {
        FaceServiceClient clientWithoutSecret = createClient(
                "http://127.0.0.1:" + server.getAddress().getPort(),
                ""
        );
        assertThrows(
                FaceServiceClient.FaceServiceException.class,
                () -> clientWithoutSecret.extractEmbedding(TEST_IMAGE)
        );
        assertEquals(0, requestCount.get());
    }
    @Test
    void nonLoopbackServiceUrlShouldBeRejected() {
        FaceServiceProperties properties = new FaceServiceProperties();
        properties.setServiceBaseUrl("http://localhost:5001");
        assertThrows(
                IllegalStateException.class,
                () -> new FaceServiceClient(properties, objectMapper)
        );
    }
    @Test
    void nonPositiveTimeoutShouldBeRejected() {
        FaceServiceProperties properties = new FaceServiceProperties();
        properties.setServiceBaseUrl("http://127.0.0.1:5001");
        properties.setConnectTimeoutSeconds(0);
        assertThrows(
                IllegalStateException.class,
                () -> new FaceServiceClient(properties, objectMapper)
        );
    }
    private FaceServiceClient createClient(
            String baseUrl,
            String secret
    ) {
        FaceServiceProperties properties = new FaceServiceProperties();
        properties.setServiceBaseUrl(baseUrl);
        properties.setServiceSecret(secret);
        properties.setConnectTimeoutSeconds(2);
        properties.setRequestTimeoutSeconds(3);
        return new FaceServiceClient(properties, objectMapper);
    }
    private String validEmbeddingResponse() {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "dimensions", 128,
                    "embedding", java.util.Collections.nCopies(128, 0.125)
            ));
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
    private void handleRequest(HttpExchange exchange)
            throws IOException {
        byte[] requestBody = exchange.getRequestBody().readAllBytes();
        capturedRequest.set(new CapturedRequest(
                exchange.getRequestMethod(),
                exchange.getRequestURI().getPath(),
                exchange.getRequestHeaders().getFirst("Content-Type"),
                exchange.getRequestHeaders().getFirst("X-Academy-Timestamp"),
                exchange.getRequestHeaders().getFirst("X-Academy-Nonce"),
                exchange.getRequestHeaders().getFirst("X-Academy-Signature"),
                requestBody
        ));
        requestCount.incrementAndGet();
        ServerResponse response = serverResponse.get();
        byte[] responseBytes = response.body().getBytes(
                StandardCharsets.UTF_8
        );
        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json"
        );
        exchange.sendResponseHeaders(
                response.status(),
                responseBytes.length
        );
        try (var output = exchange.getResponseBody()) {
            output.write(responseBytes);
        }
    }
    private void assertValidSignature(CapturedRequest request)
            throws Exception {
        assertNotNull(request.timestamp());
        assertNotNull(request.nonce());
        assertNotNull(request.signature());
        String signedMessage = request.timestamp()
                + "\n"
                + request.nonce()
                + "\n"
                + new String(request.body(), StandardCharsets.UTF_8);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(
                SECRET.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        ));
        String expectedSignature = HexFormat.of().formatHex(
                mac.doFinal(signedMessage.getBytes(StandardCharsets.UTF_8))
        );
        assertEquals(expectedSignature, request.signature());
    }
    private record ServerResponse(int status, String body) {
    }
    private record CapturedRequest(
            String method,
            String path,
            String contentType,
            String timestamp,
            String nonce,
            String signature,
            byte[] body
    ) {
    }
}
