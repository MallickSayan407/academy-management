# Academy Face Service
Private face-processing service for Academy Management.
## Responsibilities
- YuNet face detection.
- SFace face alignment and embedding extraction.
- Comparison against a template supplied by the Spring Boot backend.
- HMAC authentication for internal requests.
This service does not access the Academy database, identify account owners,
store face templates, or create/update attendance records.
Spring Boot must authenticate the user, authorize the operation, encrypt
stored templates, decide attendance outcomes, and write all attendance data.
## Models
The `models` directory contains YuNet and SFace ONNX model files and their
license notices. Retain those notices when redistributing the models.
## Configuration
Set `ACADEMY_FACE_SERVICE_SECRET` to a random secret of at least 32 bytes.
The exact same secret must be configured securely in Spring Boot.
The service accepts:
- `ACADEMY_FACE_SERVICE_HOST` (default `127.0.0.1`)
- `ACADEMY_FACE_SERVICE_PORT` (default `5001`)
- `ACADEMY_FACE_MATCH_THRESHOLD` (initial default `0.363`)
Do not expose this service publicly. Use loopback for local development.
Use a private authenticated service network and TLS where applicable in a
multi-host deployment.
## Run
From the parent `face-recognition-service` directory:
    python -m academy_face_service.run
The `/health` endpoint is a basic health check. Internal endpoints require
HMAC headers:
- `X-Academy-Timestamp`
- `X-Academy-Nonce`
- `X-Academy-Signature`
Signature input is UTF-8 timestamp, newline, nonce, newline, then the exact
raw HTTP request body. Sign the resulting bytes with HMAC-SHA256 and send
the lowercase hexadecimal digest.
Internal endpoints:
- POST `/internal/v1/face/extract`
- POST `/internal/v1/face/verify`
JSON image property: `imageBase64`.
Verification also requires a 128-element numeric `template`.
## Security and limitations
The nonce replay cache is in-memory and resets when the process restarts.
Spring Boot must also enforce one-time challenges and short expiry.
Face similarity is not liveness detection. This implementation does not
claim to prevent printed-photo, screen-replay, or other presentation attacks.
The initial match threshold is provisional. Validate it using representative
enrollment and verification samples before production use.