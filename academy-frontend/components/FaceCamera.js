"use client";
import { useCallback, useEffect, useRef, useState } from "react";

// Opens the webcam, captures a frame, downsizes it and returns RAW base64
// (no "data:image/jpeg;base64," prefix) - exactly what the backend expects.
export default function FaceCamera({ onCapture, busy, actionLabel = "Capture & submit" }) {
  const videoRef = useRef(null);
  const streamRef = useRef(null);
  const [ready, setReady] = useState(false);
  const [err, setErr] = useState(null);
  const [preview, setPreview] = useState(null);

  const stop = useCallback(() => {
    streamRef.current?.getTracks().forEach((t) => t.stop());
    streamRef.current = null;
    setReady(false);
  }, []);

  const start = useCallback(async () => {
    setErr(null);
    setPreview(null);
    if (!navigator.mediaDevices?.getUserMedia) {
      setErr("Camera access needs HTTPS (or localhost) and a supported browser.");
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: "user", width: { ideal: 1280 }, height: { ideal: 720 } },
        audio: false,
      });
      streamRef.current = stream;
      if (videoRef.current) {
        videoRef.current.srcObject = stream;
        await videoRef.current.play();
      }
      setReady(true);
    } catch (e) {
      setErr(
        e?.name === "NotAllowedError"
          ? "Camera permission was denied. Allow camera access in your browser and try again."
          : "Could not start the camera: " + (e?.message || e)
      );
    }
  }, []);

  useEffect(() => () => stop(), [stop]);

  function capture() {
    const video = videoRef.current;
    if (!video || !video.videoWidth) return;
    const maxW = 640; // keeps the payload small (well below the 5 MB limit)
    const scale = Math.min(1, maxW / video.videoWidth);
    const canvas = document.createElement("canvas");
    canvas.width = Math.round(video.videoWidth * scale);
    canvas.height = Math.round(video.videoHeight * scale);
    canvas.getContext("2d").drawImage(video, 0, 0, canvas.width, canvas.height);
    const dataUrl = canvas.toDataURL("image/jpeg", 0.88);
    setPreview(dataUrl);
    onCapture(dataUrl.split(",")[1]);
  }

  return (
    <div className="face-cam">
      <div className="face-frame">
        <video ref={videoRef} muted playsInline className={ready ? "" : "hidden"} />
        {!ready && !preview && <div className="face-placeholder">Camera is off</div>}
        {preview && !ready && <img src={preview} alt="Captured frame" />}
        {ready && <div className="face-guide" aria-hidden />}
      </div>
      {err && <div className="alert alert-error">{err}</div>}
      <div className="form-actions" style={{ justifyContent: "center" }}>
        {!ready ? (
          <button className="btn" onClick={start} disabled={busy}>
            {preview ? "Retake" : "Start camera"}
          </button>
        ) : (
          <>
            <button className="btn" onClick={stop} disabled={busy}>
              Stop
            </button>
            <button className="btn btn-primary" onClick={capture} disabled={busy}>
              {busy ? "Processing…" : actionLabel}
            </button>
          </>
        )}
      </div>
      <p className="muted small center">
        Look straight at the camera in good light. Only one face should be visible.
      </p>
    </div>
  );
}
