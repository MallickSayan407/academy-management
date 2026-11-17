import threading
import cv2
import numpy as np
from pathlib import Path
class FaceProcessingError(Exception):
    """Safe, expected face-processing failure."""
class FaceNotFoundError(FaceProcessingError):
    pass
class MultipleFacesError(FaceProcessingError):
    pass
class FaceQualityError(FaceProcessingError):
    pass
class FaceEngine:
    def __init__(self, model_dir=None):
        base_dir = Path(__file__).resolve().parent
        model_dir = Path(model_dir) if model_dir else base_dir / "models"
        yunet_path = model_dir / "face_detection_yunet_2023mar.onnx"
        sface_path = model_dir / "face_recognition_sface_2021dec.onnx"
        if not yunet_path.is_file() or not sface_path.is_file():
            raise RuntimeError("Required face-recognition models are unavailable.")
        self._lock = threading.RLock()
        try:
            self.detector = cv2.FaceDetectorYN.create(
                str(yunet_path),
                "",
                (320, 320),
                0.85,
                0.30,
                5000,
                cv2.dnn.DNN_BACKEND_OPENCV,
                cv2.dnn.DNN_TARGET_CPU,
            )
            self.recognizer = cv2.FaceRecognizerSF.create(
                str(sface_path),
                "",
                cv2.dnn.DNN_BACKEND_OPENCV,
                cv2.dnn.DNN_TARGET_CPU,
            )
        except cv2.error as exc:
            raise RuntimeError("Could not initialize face-recognition models.") from exc
    @staticmethod
    def _decode_image(image_bytes):
        if not isinstance(image_bytes, bytes) or not image_bytes:
            raise FaceProcessingError("Image data is empty.")
        if len(image_bytes) > 4 * 1024 * 1024:
            raise FaceProcessingError("Image exceeds the allowed size.")
        try:
            encoded = np.frombuffer(image_bytes, dtype=np.uint8)
            image = cv2.imdecode(encoded, cv2.IMREAD_COLOR)
        except cv2.error as exc:
            raise FaceProcessingError("Image could not be decoded.") from exc
        if image is None:
            raise FaceProcessingError("Image format is invalid or unsupported.")
        height, width = image.shape[:2]
        if width < 160 or height < 160:
            raise FaceQualityError("Image resolution is too low.")
        if width > 4096 or height > 4096 or width * height > 12_000_000:
            raise FaceProcessingError("Image dimensions exceed the allowed limit.")
        return image
    def extract_embedding(self, image_bytes):
        image = self._decode_image(image_bytes)
        height, width = image.shape[:2]
        with self._lock:
            try:
                self.detector.setInputSize((width, height))
                _, faces = self.detector.detect(image)
                if faces is None or len(faces) == 0:
                    raise FaceNotFoundError("No face detected.")
                if len(faces) != 1:
                    raise MultipleFacesError("Exactly one face must be visible.")
                face = faces[0]
                face_width = float(face[2])
                face_height = float(face[3])
                confidence = float(face[14])
                if face_width < 80 or face_height < 80 or confidence < 0.85:
                    raise FaceQualityError("Face image quality is insufficient.")
                aligned = self.recognizer.alignCrop(image, face)
                feature = self.recognizer.feature(aligned)
            except FaceProcessingError:
                raise
            except cv2.error as exc:
                raise FaceProcessingError("Face processing failed.") from exc
        embedding = np.asarray(feature, dtype=np.float32).reshape(-1)
        if embedding.size != 128 or not np.all(np.isfinite(embedding)):
            raise FaceProcessingError("Face feature extraction returned invalid data.")
        norm = float(np.linalg.norm(embedding))
        if norm <= 1e-12:
            raise FaceProcessingError("Face feature extraction returned an empty vector.")
        normalized = embedding / norm
        return normalized.astype(float).tolist()
    def compare(self, image_bytes, template):
        probe = np.asarray(
            self.extract_embedding(image_bytes),
            dtype=np.float32
        )
        reference = np.asarray(template, dtype=np.float32)
        if reference.shape != (128,) or not np.all(np.isfinite(reference)):
            raise FaceProcessingError("Stored face template is invalid.")
        norm = float(np.linalg.norm(reference))
        if norm <= 1e-12:
            raise FaceProcessingError("Stored face template is invalid.")
        reference = reference / norm
        score = float(np.dot(probe, reference))
        if not np.isfinite(score):
            raise FaceProcessingError("Face comparison failed.")
        return max(-1.0, min(1.0, score))