import base64
import binascii
import math
import os
from functools import wraps
from flask import Flask, jsonify, request
from werkzeug.exceptions import HTTPException, RequestEntityTooLarge
from .face_engine import FaceEngine, FaceProcessingError
from .security import RequestAuthenticator
def create_app(face_engine=None, secret=None, threshold=None):
    app = Flask(__name__)
    app.config["MAX_CONTENT_LENGTH"] = 6 * 1024 * 1024
    engine = face_engine if face_engine is not None else FaceEngine()
    signing_secret = secret if secret is not None else os.getenv(
        "ACADEMY_FACE_SERVICE_SECRET", ""
    )
    try:
        match_threshold = float(
            threshold
            if threshold is not None
            else os.getenv("ACADEMY_FACE_MATCH_THRESHOLD", "0.363")
        )
    except (TypeError, ValueError) as exc:
        raise RuntimeError(
            "Face match threshold configuration is invalid."
        ) from exc
    if not math.isfinite(match_threshold) or not -1.0 <= match_threshold <= 1.0:
        raise RuntimeError("Face match threshold must be between -1 and 1.")
    authenticator = RequestAuthenticator(signing_secret)
    def signed_endpoint(function):
        @wraps(function)
        def wrapper(*args, **kwargs):
            result = authenticator.authenticate(
                request.headers.get("X-Academy-Timestamp", ""),
                request.headers.get("X-Academy-Nonce", ""),
                request.headers.get("X-Academy-Signature", ""),
                request.get_data(cache=True),
            )
            if result == "unavailable":
                return jsonify(
                    error=(
                        "Service authentication is not configured "
                        "or temporarily unavailable."
                    )
                ), 503
            if result == "replayed":
                return jsonify(error="Request has already been used."), 409
            if result != "ok":
                return jsonify(error="Request authentication failed."), 401
            return function(*args, **kwargs)
        return wrapper
    def read_payload():
        payload = request.get_json(silent=True)
        if not isinstance(payload, dict):
            return None, (
                jsonify(error="A JSON request body is required."),
                400,
            )
        encoded = payload.get("imageBase64")
        if not isinstance(encoded, str) or not encoded:
            return None, (
                jsonify(error="imageBase64 is required."),
                400,
            )
        try:
            image_bytes = base64.b64decode(encoded, validate=True)
        except (binascii.Error, ValueError):
            return None, (
                jsonify(error="Image encoding is invalid."),
                400,
            )
        if not image_bytes or len(image_bytes) > 4 * 1024 * 1024:
            return None, (
                jsonify(error="Image data is empty or too large."),
                400,
            )
        return (payload, image_bytes), None
    @app.get("/health")
    def health():
        return jsonify(
            status="UP",
            service="academy-face-service",
            engine="OpenCV YuNet + SFace",
            execution="CPU",
        ), 200
    @app.post("/internal/v1/face/extract")
    @signed_endpoint
    def extract():
        result, error = read_payload()
        if error:
            return error
        _, image_bytes = result
        try:
            embedding = engine.extract_embedding(image_bytes)
            return jsonify(
                embedding=embedding,
                dimensions=len(embedding),
                model="OpenCV-SFace",
            ), 200
        except FaceProcessingError as exc:
            return jsonify(error=str(exc)), 422
    @app.post("/internal/v1/face/verify")
    @signed_endpoint
    def verify():
        result, error = read_payload()
        if error:
            return error
        payload, image_bytes = result
        template = payload.get("template")
        if not isinstance(template, list) or len(template) != 128:
            return jsonify(
                error="A valid 128-dimensional face template is required."
            ), 400
        if any(
            isinstance(value, bool)
            or not isinstance(value, (int, float))
            or not math.isfinite(value)
            for value in template
        ):
            return jsonify(
                error="Face template contains invalid values."
            ), 400
        try:
            score = engine.compare(image_bytes, template)
            return jsonify(
                matched=score >= match_threshold,
                score=score,
                threshold=match_threshold,
            ), 200
        except FaceProcessingError as exc:
            return jsonify(error=str(exc)), 422
    @app.errorhandler(RequestEntityTooLarge)
    def too_large(_error):
        return jsonify(
            error="Request exceeds the maximum allowed size."
        ), 413
    @app.errorhandler(HTTPException)
    def handle_http_exception(error):
        response = error.get_response()
        response.set_data(
            app.json.dumps({"error": error.description})
        )
        response.content_type = "application/json"
        return response
    @app.errorhandler(Exception)
    def unexpected_error(_error):
        app.logger.exception("Unexpected internal face-service error.")
        return jsonify(error="Internal face-service error."), 500
    return app