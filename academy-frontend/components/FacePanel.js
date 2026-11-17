"use client";
import { useState } from "react";
import { get, post } from "@/lib/api";
import { fmtDate, fmtTime, fmtDateTime } from "@/lib/format";
import FaceCamera from "./FaceCamera";
import { Badge, Card, ErrorBox, PageHeader, Spinner, Table, useLoad, useToast } from "./ui";

// Shared by the ADMIN and TEACHER portals. `base` = "/api/admin/face" | "/api/teacher/face".
export default function FacePanel({ base }) {
  const toast = useToast();
  const status = useLoad(() => get(`${base}/status`), [base]);
  const history = useLoad(() => get(`${base}/attendance/history`), [base]);
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);
  const [mode, setMode] = useState(null); // "enroll" | "scan"

  const s = status.data;
  const activeMode = mode || (s && s.enrolled ? "scan" : "enroll");

  async function enroll(imageBase64) {
    setBusy(true);
    setError(null);
    try {
      await post(`${base}/enrollment`, { imageBase64 });
      toast("Face enrolled successfully.");
      setMode("scan");
      status.reload();
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }

  async function scan(imageBase64) {
    setBusy(true);
    setError(null);
    setResult(null);
    try {
      const r = await post(`${base}/attendance/scan`, { imageBase64 });
      setResult(r);
      toast(
        r.action === "CHECKED_IN" ? "Checked in." : r.action === "CHECKED_OUT" ? "Checked out." : "Today's attendance is already complete.",
        r.action === "ALREADY_COMPLETED" ? "info" : "success"
      );
      status.reload();
      history.reload();
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }

  const label = { CHECKED_IN: "Checked in", CHECKED_OUT: "Checked out", ALREADY_COMPLETED: "Already completed today" };

  return (
    <>
      <PageHeader title="Face attendance" subtitle="Check in and out by scanning your face. Your own attendance only." />
      {status.loading && !s ? <Spinner /> : <ErrorBox error={status.error} onRetry={status.reload} />}

      {s && (
        <div className="grid-2">
          <Card
            title={activeMode === "enroll" ? "Enroll your face" : "Scan to check in / out"}
            actions={
              s.enrolled && (
                <button className="btn btn-sm" onClick={() => { setMode(activeMode === "enroll" ? "scan" : "enroll"); setError(null); setResult(null); }}>
                  {activeMode === "enroll" ? "Back to scan" : "Re-enroll face"}
                </button>
              )
            }
          >
            {!s.enrolled && (
              <div className="alert alert-info">You have not enrolled a face yet. Enroll once, then scan each day.</div>
            )}
            {s.enrolled && !s.active && <div className="alert alert-error">Your face enrollment is inactive. Contact an administrator.</div>}
            <FaceCamera
              key={activeMode}
              busy={busy}
              actionLabel={activeMode === "enroll" ? "Capture & enroll" : "Capture & scan"}
              onCapture={activeMode === "enroll" ? enroll : scan}
            />
            <ErrorBox error={error} />
            {result && (
              <div className="alert alert-success">
                <strong>{label[result.action] || result.action}</strong>
                <div className="small">
                  In: {fmtTime(result.checkInAt)} · Out: {fmtTime(result.checkOutAt)}
                </div>
              </div>
            )}
          </Card>

          <Card title="Today">
            <dl className="kv">
              <dt>Face enrolled</dt>
              <dd><Badge value={s.enrolled} /></dd>
              <dt>Enrolled at</dt>
              <dd>{fmtDateTime(s.enrolledAt)}</dd>
              <dt>Check-in</dt>
              <dd>{fmtTime(s.today?.checkInAt)}</dd>
              <dt>Check-out</dt>
              <dd>{fmtTime(s.today?.checkOutAt)}</dd>
            </dl>
            <p className="muted small">
              The first successful scan of the day checks you in; the second checks you out.
            </p>
          </Card>
        </div>
      )}

      <Card title="My attendance history">
        {history.loading ? (
          <Spinner />
        ) : (
          <Table
            rows={history.data || []}
            rowKey="attendanceDate"
            columns={[
              { header: "Date", render: (r) => fmtDate(r.attendanceDate) },
              { header: "Check-in", render: (r) => fmtTime(r.checkInAt) },
              { header: "Check-out", render: (r) => fmtTime(r.checkOutAt) },
            ]}
          />
        )}
      </Card>
    </>
  );
}
