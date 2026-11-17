"use client";
import { useState } from "react";
import { get, post } from "@/lib/api";
import { fmtDateTime } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function SubmitForm({ assignment, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ submissionText: "", attachmentReference: "" });
  const submit = f.submit(async (v) => {
    if (!v.submissionText.trim() && !v.attachmentReference.trim()) throw Object.assign(new Error("Add an answer or an attachment link."), {});
    await post(`/api/student/assignments/${assignment.id}/submissions`, { submissionText: v.submissionText || null, attachmentReference: v.attachmentReference || null });
    toast("Submitted.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <Field label="Your answer" error={f.fe("submissionText")}><textarea style={{ minHeight: 140 }} value={f.values.submissionText} onChange={f.set("submissionText")} /></Field>
      <Field label="Attachment link (optional)" hint="Paste a shared link, e.g. Google Drive" error={f.fe("attachmentReference")}>
        <input value={f.values.attachmentReference} onChange={f.set("attachmentReference")} maxLength={1000} />
      </Field>
      <FormActions onCancel={onCancel} saving={f.saving} label="Submit" />
    </form>
  );
}

function MySubmission({ assignment }) {
  const { data, loading, error } = useLoad(async () => {
    try { return await get(`/api/student/assignments/${assignment.id}/submissions/me`); }
    catch (e) { if (e.status === 404) return { attempts: [] }; throw e; }
  }, [assignment.id]);
  if (loading) return <Spinner />;
  return (
    <>
      <ErrorBox error={error} />
      {data && data.attempts.length === 0 && <p className="muted">You have not submitted yet.</p>}
      {data?.attempts.map((a) => (
        <div key={a.id} style={{ borderTop: "1px solid var(--line)", padding: "10px 0" }}>
          <div className="page-actions" style={{ justifyContent: "space-between" }}>
            <span><strong>Attempt {a.attemptNumber}</strong> · {fmtDateTime(a.submittedAt)} {a.submittedLate && <Badge value="LATE" />}</span>
            <span><Badge value={a.status} /> {a.marksObtained != null && <strong>{a.marksObtained}/{assignment.maxMarks}</strong>}</span>
          </div>
          {a.submissionText && <p className="pre">{a.submissionText}</p>}
          {a.attachmentReference && <p className="small">Attachment: {a.attachmentReference}</p>}
          {a.feedback && <div className="alert alert-info">Feedback: {a.feedback}</div>}
        </div>
      ))}
    </>
  );
}

export default function StudentAssignments() {
  const [submitting, setSubmitting] = useState(null);
  const [viewing, setViewing] = useState(null);
  const { data, loading, error, reload } = useLoad(() => get("/api/student/assignments"));
  return (
    <>
      <PageHeader title="Assignments" subtitle="Published assignments for your group." />
      <ErrorBox error={error} onRetry={reload} />
      <Card>
        {loading && !data ? <Spinner /> : (
          <Table rows={data} columns={[
            { header: "Title", render: (a) => <><div>{a.title}</div><div className="muted small">{a.description}</div></> },
            { header: "Subject", key: "subjectName" },
            { header: "Due", render: (a) => fmtDateTime(a.dueAt) },
            { header: "Marks", key: "maxMarks" },
            { header: "Attempts", key: "maxAttempts" },
            { header: "Status", render: (a) => <Badge value={a.status} /> },
            { header: "", className: "actions", render: (a) => (<>
              <button className="btn btn-sm" onClick={() => setViewing(a)}>My submissions</button>
              {a.status === "PUBLISHED" && <button className="btn btn-sm btn-primary" onClick={() => setSubmitting(a)}>Submit</button>}
            </>) },
          ]} />
        )}
      </Card>
      {submitting && <Modal title={`Submit · ${submitting.title}`} onClose={() => setSubmitting(null)}><SubmitForm assignment={submitting} onCancel={() => setSubmitting(null)} onDone={() => { setSubmitting(null); reload(); }} /></Modal>}
      {viewing && <Modal title={`My submissions · ${viewing.title}`} onClose={() => setViewing(null)} wide><MySubmission assignment={viewing} /></Modal>}
    </>
  );
}
