import base64
import hashlib
import hmac
import json
import time
import unittest
from academy_face_service.app import create_app
class FakeFaceEngine:
    def extract_embedding(self, _image_bytes):
        return [1.0] + [0.0] * 127
    def compare(self, _image_bytes, _template):
        return 0.50
class AcademyFaceServiceTests(unittest.TestCase):
    SECRET = "test-secret-that-is-at-least-32-bytes-long"
    def setUp(self):
        self.app = create_app(
            face_engine=FakeFaceEngine(),
            secret=self.SECRET,
            threshold=0.363,
        )
        self.client = self.app.test_client()
    def signed_post(self, path, payload, nonce=None):
        body = json.dumps(
            payload,
            separators=(",", ":")
        ).encode("utf-8")
        timestamp = str(int(time.time()))
        nonce = nonce or ("nonce-" + str(time.time_ns()))
        message = (
            timestamp.encode("ascii")
            + b"\n"
            + nonce.encode("utf-8")
            + b"\n"
            + body
        )
        signature = hmac.new(
            self.SECRET.encode("utf-8"),
            message,
            hashlib.sha256,
        ).hexdigest()
        return self.client.post(
            path,
            data=body,
            content_type="application/json",
            headers={
                "X-Academy-Timestamp": timestamp,
                "X-Academy-Nonce": nonce,
                "X-Academy-Signature": signature,
            },
        ), nonce, body, timestamp, signature
    def test_health(self):
        response = self.client.get("/health")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["status"], "UP")
    def test_extract(self):
        payload = {
            "imageBase64": base64.b64encode(b"test-image").decode("ascii")
        }
        response, *_ = self.signed_post(
            "/internal/v1/face/extract",
            payload,
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["dimensions"], 128)
    def test_verify(self):
        payload = {
            "imageBase64": base64.b64encode(b"test-image").decode("ascii"),
            "template": [1.0] + [0.0] * 127,
        }
        response, *_ = self.signed_post(
            "/internal/v1/face/verify",
            payload,
        )
        self.assertEqual(response.status_code, 200)
        self.assertTrue(response.json["matched"])
    def test_replayed_nonce_is_rejected(self):
        payload = {
            "imageBase64": base64.b64encode(b"test-image").decode("ascii")
        }
        first, nonce, body, timestamp, signature = self.signed_post(
            "/internal/v1/face/extract",
            payload,
        )
        self.assertEqual(first.status_code, 200)
        second = self.client.post(
            "/internal/v1/face/extract",
            data=body,
            content_type="application/json",
            headers={
                "X-Academy-Timestamp": timestamp,
                "X-Academy-Nonce": nonce,
                "X-Academy-Signature": signature,
            },
        )
        self.assertEqual(second.status_code, 409)
    def test_invalid_signature_is_rejected(self):
        response = self.client.post(
            "/internal/v1/face/extract",
            data=b'{"imageBase64":"dGVzdA=="}',
            content_type="application/json",
            headers={
                "X-Academy-Timestamp": str(int(time.time())),
                "X-Academy-Nonce": "nonce-invalid-signature-123",
                "X-Academy-Signature": "0" * 64,
            },
        )
        self.assertEqual(response.status_code, 401)
    def test_unknown_route_returns_json_404(self):
        response = self.client.get("/this-route-does-not-exist")
        self.assertEqual(response.status_code, 404)
        self.assertEqual(response.content_type, "application/json")
        self.assertIn("error", response.json)
    def test_unsupported_method_returns_json_405(self):
        response = self.client.get("/internal/v1/face/extract")
        self.assertEqual(response.status_code, 405)
        self.assertEqual(response.content_type, "application/json")
        self.assertIn("error", response.json)
    def test_oversized_request_returns_json_413(self):
        oversized_body = b"x" * (6 * 1024 * 1024 + 1)
        response = self.client.post(
            "/internal/v1/face/extract",
            data=oversized_body,
            content_type="application/json",
        )
        self.assertEqual(response.status_code, 413)
        self.assertEqual(response.content_type, "application/json")
        self.assertIn("error", response.json)
if __name__ == "__main__":
    unittest.main()