import hashlib
import hmac
import threading
import time
class RequestAuthenticator:
    def __init__(self, secret, max_clock_skew_seconds=60, nonce_ttl_seconds=120):
        self.secret = secret.encode("utf-8") if isinstance(secret, str) else secret
        self.max_clock_skew = max_clock_skew_seconds
        self.nonce_ttl = nonce_ttl_seconds
        self._seen = {}
        self._lock = threading.Lock()
    def authenticate(self, timestamp, nonce, signature, body):
        if not self.secret or len(self.secret) < 32:
            return "unavailable"
        if not timestamp or not nonce or not signature:
            return "unauthorized"
        if len(nonce) < 16 or len(nonce) > 128:
            return "unauthorized"
        try:
            request_time = int(timestamp)
        except (TypeError, ValueError):
            return "unauthorized"
        now = int(time.time())
        if abs(now - request_time) > self.max_clock_skew:
            return "unauthorized"
        signed_message = (
            timestamp.encode("ascii")
            + b"\n"
            + nonce.encode("utf-8")
            + b"\n"
            + body
        )
        expected = hmac.new(
            self.secret,
            signed_message,
            hashlib.sha256
        ).hexdigest()
        if not hmac.compare_digest(expected, signature.lower()):
            return "unauthorized"
        current_time = time.time()
        with self._lock:
            expired = [
                key for key, expiry in self._seen.items()
                if expiry <= current_time
            ]
            for key in expired:
                del self._seen[key]
            if nonce in self._seen:
                return "replayed"
            if len(self._seen) >= 10000:
                return "unavailable"
            self._seen[nonce] = current_time + self.nonce_ttl
        return "ok"