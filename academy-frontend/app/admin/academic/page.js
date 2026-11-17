"use client";
import { useState } from "react";
import { get, normalizePage, patch, post, put } from "@/lib/api";
import { fmtDate } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function SessionForm({ initial, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ sessionName: initial?.sessionName || "", startDate: initial?.startDate || "", endDate: initial?.endDate || "" });
  const submit = f.submit(async (v) => {
    initial ? await put(`/api/admin/academic-sessions/${initial.id}`, v) : await post("/api/admin/academic-sessions", v);
    toast("Session saved.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <Field label="Session name" hint="e.g. 2026-27 (max 20 chars)" error={f.fe("sessionName")}><input value={f.values.sessionName} onChange={f.set("sessionName")} maxLength={20} required /></Field>
      <div className="form-grid">
        <Field label="Start date" error={f.fe("startDate")}><input type="date" value={f.values.startDate} onChange={f.set("startDate")} required /></Field>
        <Field label="End date" error={f.fe("endDate")}><input type="date" value={f.values.endDate} onChange={f.set("endDate")} required /></Field>
      </div>
      <FormActions onCancel={onCancel} saving={f.saving} />
    </form>
  );
}

function SemesterForm({ initial, sessions, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({
    academicSessionId: initial?.academicSessionId || sessions[0]?.id || "",
    semesterNumber: initial?.semesterNumber || "",
    semesterName: initial?.semesterName || "",
    startDate: initial?.startDate || "",
    endDate: initial?.endDate || "",
  });
  const submit = f.submit(async (v) => {
    const body = { ...v, academicSessionId: Number(v.academicSessionId), semesterNumber: Number(v.semesterNumber) };
    initial ? await put(`/api/admin/semesters/${initial.id}`, body) : await post("/api/admin/semesters", body);
    toast("Semester saved.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <Field label="Academic session" error={f.fe("academicSessionId")}>
        <select value={f.values.academicSessionId} onChange={f.set("academicSessionId")} required>
          {sessions.map((s) => <option key={s.id} value={s.id}>{s.sessionName}</option>)}
        </select>
      </Field>
      <div className="form-grid">
        <Field label="Semester number" error={f.fe("semesterNumber")}><input type="number" min="1" value={f.values.semesterNumber} onChange={f.set("semesterNumber")} required /></Field>
        <Field label="Semester name" error={f.fe("semesterName")}><input value={f.values.semesterName} onChange={f.set("semesterName")} placeholder="Semester 1" required /></Field>
        <Field label="Start date" error={f.fe("startDate")}><input type="date" value={f.values.startDate} onChange={f.set("startDate")} required /></Field>
        <Field label="End date" error={f.fe("endDate")}><input type="date" value={f.values.endDate} onChange={f.set("endDate")} required /></Field>
      </div>
      <FormActions onCancel={onCancel} saving={f.saving} />
    </form>
  );
}

export default function AcademicPage() {
  const toast = useToast();
  const [editSession, setEditSession] = useState(null);
  const [editSem, setEditSem] = useState(null);
  const sessions = useLoad(async () => normalizePage(await get("/api/admin/academic-sessions", { size: 100 })).content);
  const semesters = useLoad(async () => normalizePage(await get("/api/admin/semesters", { size: 200, sortBy: "semesterNumber", direction: "asc" })).content);

  async function toggle(kind, row) {
    try {
      await patch(`/api/admin/${kind}/${row.id}/status`, undefined, { active: !row.active });
      toast("Status updated.");
      sessions.reload(); semesters.reload();
    } catch (e) { toast(e.message, "error"); }
  }

  return (
    <>
      <PageHeader title="Academic sessions & semesters" subtitle="Only one session can be active at a time." />
      <Card title="Sessions" actions={<button className="btn btn-primary btn-sm" onClick={() => setEditSession({})}>+ New session</button>}>
        <ErrorBox error={sessions.error} onRetry={sessions.reload} />
        {sessions.loading && !sessions.data ? <Spinner /> : (
          <Table rows={sessions.data} columns={[
            { header: "Session", key: "sessionName" },
            { header: "Start", render: (s) => fmtDate(s.startDate) },
            { header: "End", render: (s) => fmtDate(s.endDate) },
            { header: "Status", render: (s) => <Badge value={s.active} /> },
            { header: "", className: "actions", render: (s) => (<>
              <button className="btn btn-sm" onClick={() => setEditSession(s)}>Edit</button>
              <button className="btn btn-sm" onClick={() => toggle("academic-sessions", s)}>{s.active ? "Deactivate" : "Activate"}</button>
            </>) },
          ]} />
        )}
      </Card>
      <Card title="Semesters" actions={<button className="btn btn-primary btn-sm" disabled={!sessions.data?.length} onClick={() => setEditSem({})}>+ New semester</button>}>
        <ErrorBox error={semesters.error} onRetry={semesters.reload} />
        {semesters.loading && !semesters.data ? <Spinner /> : (
          <Table rows={semesters.data} columns={[
            { header: "Session", key: "academicSessionName" },
            { header: "No.", key: "semesterNumber" },
            { header: "Name", key: "semesterName" },
            { header: "Start", render: (s) => fmtDate(s.startDate) },
            { header: "End", render: (s) => fmtDate(s.endDate) },
            { header: "Status", render: (s) => <Badge value={s.active} /> },
            { header: "", className: "actions", render: (s) => (<>
              <button className="btn btn-sm" onClick={() => setEditSem(s)}>Edit</button>
              <button className="btn btn-sm" onClick={() => toggle("semesters", s)}>{s.active ? "Deactivate" : "Activate"}</button>
            </>) },
          ]} />
        )}
      </Card>
      {editSession && (
        <Modal title={editSession.id ? "Edit session" : "New session"} onClose={() => setEditSession(null)}>
          <SessionForm initial={editSession.id ? editSession : null} onCancel={() => setEditSession(null)} onDone={() => { setEditSession(null); sessions.reload(); }} />
        </Modal>
      )}
      {editSem && (
        <Modal title={editSem.id ? "Edit semester" : "New semester"} onClose={() => setEditSem(null)}>
          <SemesterForm initial={editSem.id ? editSem : null} sessions={sessions.data || []} onCancel={() => setEditSem(null)} onDone={() => { setEditSem(null); semesters.reload(); }} />
        </Modal>
      )}
    </>
  );
}
