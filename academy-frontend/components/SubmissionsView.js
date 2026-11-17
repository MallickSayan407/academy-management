"use client";
import { useState } from "react";
import { get, patch } from "@/lib/api";
import { fmtDateTime } from "@/lib/format";
import { Badge, Empty, ErrorBox, Field, FormActions, FormError, Spinner, useForm, useLoad, useToast } from "./ui";

function GradeForm({ attempt, max, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ marksObtained: attempt.marksObtained ?? "", feedback: attempt.feedback || "" });
  const submit = f.submit(async (v) => {
    await patch(`/api/teacher/assignments/attempts/${attempt.id}/grade`, { marksObtained: Number(v.marksObtained), feedback: v.feedback || null });
    toast("Attempt graded.");
    onDone();
  });
  return (
    <form onSubmit={submit} style={{ marginTop: 10 }}>
      <FormError error={f.error} />
      <div className="form-grid">
        <Field label={`Marks (max ${max})`} error={f.fe("marksObtained")}><input type="number" step="0.01" min="0" max={max} value={f.values.marksObtained} onChange={f.set("marksObtained")} required /></Field>
        <Field label="Feedback" error={f.fe("feedback")}><input value={f.values.feedback} onChange={f.set("feedback")} /></Field>
      </div>
      <FormActions onCancel={onCancel} saving={f.saving} label="Save grade" />
    </form>
  );
}

// base = "/api/admin/assignments" (read-only) | "/api/teacher/assignments" (can grade)
export default function SubmissionsView({ assignment, base, canGrade = false }) {
  const { data, loading, error, reload } = useLoad(() => get(`${base}/${assignment.id}/submissions`), [assignment.id]);
  const [grading, setGrading] = useState(null);

  if (loading && !data) return <Spinner />;
  return (
    <>
      <ErrorBox error={error} onRetry={reload} />
      {data && data.length === 0 && <Empty>No submissions yet.</Empty>}
      {(data || []).map((s) => (
        <div key={s.id} className="card" style={{ boxShadow: "none" }}>
          <div className="card-head"><h2>Enrollment #{s.studentEnrollmentId}</h2><span className="muted small">{s.attempts.length} attempt(s)</span></div>
          {s.attempts.map((a) => (
            <div key={a.id} style={{ borderTop: "1px solid var(--line)", padding: "10px 0" }}>
              <div className="page-actions" style={{ justifyContent: "space-between" }}>
                <span><strong>Attempt {a.attemptNumber}</strong> · {fmtDateTime(a.submittedAt)} {a.submittedLate && <Badge value="LATE" />}</span>
                <span><Badge value={a.status} /> {a.marksObtained != null && <strong>{a.marksObtained}/{assignment.maxMarks}</strong>}</span>
              </div>
              {a.submissionText && <p className="pre">{a.submissionText}</p>}
              {a.attachmentReference && <p className="small">Attachment: <a href={/^https?:\/\//.test(a.attachmentReference) ? a.attachmentReference : undefined} target="_blank" rel="noreferrer">{a.attachmentReference}</a></p>}
              {a.feedback && <p className="small muted">Feedback: {a.feedback}</p>}
              {canGrade && (grading === a.id
                ? <GradeForm attempt={a} max={assignment.maxMarks} onCancel={() => setGrading(null)} onDone={() => { setGrading(null); reload(); }} />
                : <button className="btn btn-sm" onClick={() => setGrading(a.id)}>{a.status === "GRADED" ? "Re-grade" : "Grade"}</button>)}
            </div>
          ))}
        </div>
      ))}
    </>
  );
}
