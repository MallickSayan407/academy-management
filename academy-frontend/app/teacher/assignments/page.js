"use client";
import { useState } from "react";
import { get, patch, post, put } from "@/lib/api";
import { fmtDateTime, fromLocalDateTime, toLocalDateTime } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";
import SubmissionsView from "@/components/SubmissionsView";

function AssignmentForm({ initial, offerings, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({
    academicGroupSubjectId: initial?.academicGroupSubjectId || offerings[0]?.id || "",
    title: initial?.title || "", description: initial?.description || "",
    dueAt: fromLocalDateTime(initial?.dueAt), maxMarks: initial?.maxMarks ?? 100, maxAttempts: initial?.maxAttempts ?? 3,
  });
  const submit = f.submit(async (v) => {
    const common = { title: v.title, description: v.description || null, dueAt: toLocalDateTime(v.dueAt), maxMarks: Number(v.maxMarks), maxAttempts: Number(v.maxAttempts) };
    if (initial) await put(`/api/teacher/assignments/${initial.id}`, common);
    else await post("/api/teacher/assignments", { academicGroupSubjectId: Number(v.academicGroupSubjectId), ...common });
    toast(initial ? "Assignment updated." : "Assignment created (as draft).");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      {!initial && (
        <Field label="Subject & group" error={f.fe("academicGroupSubjectId")}>
          <select value={f.values.academicGroupSubjectId} onChange={f.set("academicGroupSubjectId")} required>
            {offerings.map((o) => <option key={o.id} value={o.id}>{o.subjectName} — {o.departmentCode} Sem {o.semesterNumber}</option>)}
          </select>
        </Field>
      )}
      <Field label="Title" error={f.fe("title")}><input value={f.values.title} onChange={f.set("title")} maxLength={200} required /></Field>
      <Field label="Description" error={f.fe("description")}><textarea value={f.values.description} onChange={f.set("description")} /></Field>
      <div className="form-grid">
        <Field label="Due" error={f.fe("dueAt")}><input type="datetime-local" value={f.values.dueAt} onChange={f.set("dueAt")} required /></Field>
        <Field label="Max marks" error={f.fe("maxMarks")}><input type="number" step="0.01" min="0.01" value={f.values.maxMarks} onChange={f.set("maxMarks")} required /></Field>
        <Field label="Max attempts" error={f.fe("maxAttempts")}><input type="number" min="1" value={f.values.maxAttempts} onChange={f.set("maxAttempts")} required /></Field>
      </div>
      <FormActions onCancel={onCancel} saving={f.saving} />
    </form>
  );
}

export default function TeacherAssignments() {
  const toast = useToast();
  const [editing, setEditing] = useState(null);
  const [viewing, setViewing] = useState(null);
  const offerings = useLoad(() => get("/api/teacher/subjects"));
  const { data, loading, error, reload } = useLoad(() => get("/api/teacher/assignments"));

  async function setStatus(a, status) {
    try { await patch(`/api/teacher/assignments/${a.id}/status`, { status }); toast(`Assignment ${status.toLowerCase()}.`); reload(); }
    catch (e) { toast(e.message, "error"); }
  }
  const active = (offerings.data || []).filter((o) => o.active);

  return (
    <>
      <PageHeader title="Assignments">
        <button className="btn btn-primary" disabled={!active.length} onClick={() => setEditing({})}>+ New assignment</button>
      </PageHeader>
      {offerings.data && !active.length && <div className="alert alert-info">You have no active subject offerings, so you cannot create assignments yet.</div>}
      <ErrorBox error={error} onRetry={reload} />
      <Card>
        {loading && !data ? <Spinner /> : (
          <Table rows={data} columns={[
            { header: "Title", key: "title" },
            { header: "Subject", key: "subjectName" },
            { header: "Due", render: (a) => fmtDateTime(a.dueAt) },
            { header: "Marks", key: "maxMarks" },
            { header: "Attempts", key: "maxAttempts" },
            { header: "Status", render: (a) => <Badge value={a.status} /> },
            { header: "", className: "actions", render: (a) => (<>
              <button className="btn btn-sm" onClick={() => setViewing(a)}>Submissions</button>
              <button className="btn btn-sm" onClick={() => setEditing(a)}>Edit</button>
              {a.status === "DRAFT" && <button className="btn btn-sm btn-primary" onClick={() => setStatus(a, "PUBLISHED")}>Publish</button>}
              {a.status === "PUBLISHED" && <button className="btn btn-sm" onClick={() => setStatus(a, "CLOSED")}>Close</button>}
            </>) },
          ]} />
        )}
      </Card>
      {editing && <Modal title={editing.id ? "Edit assignment" : "New assignment"} onClose={() => setEditing(null)} wide><AssignmentForm initial={editing.id ? editing : null} offerings={active} onCancel={() => setEditing(null)} onDone={() => { setEditing(null); reload(); }} /></Modal>}
      {viewing && <Modal title={`Submissions · ${viewing.title}`} onClose={() => setViewing(null)} wide><SubmissionsView assignment={viewing} base="/api/teacher/assignments" canGrade /></Modal>}
    </>
  );
}
