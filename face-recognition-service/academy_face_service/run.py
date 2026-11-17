import os
from .app import create_app
app = create_app()
if __name__ == "__main__":
    host = os.getenv("ACADEMY_FACE_SERVICE_HOST", "127.0.0.1")
    port = int(os.getenv("ACADEMY_FACE_SERVICE_PORT", "5001"))
    if host not in ("127.0.0.1", "localhost"):
        raise RuntimeError("Development service must bind to loopback only.")
    app.run(host=host, port=port, debug=False, threaded=True)