"use client";
import { useState } from "react";
import { get, patch, post, put } from "@/lib/api";
import { fetchAll } from "@/lib/data";
import { fmtDate, groupLabel, todayISO } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function EnrollForm({ students, groups, defaultGroupId, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ studentId: students[0]?.id || "", academicGroupId: defaultGroupId || groups[0]?.id || "", enrollmentDate: todayISO() });
  const submit = f.submit(async (v) => {
    await post("/api/admin/student-enrollments", { studentId: Number(v.studentId), academicGroupId: Number(v.academicGroupId), enrollmentDate: v.enrollmentDate });
    toast("Student enrolled.");
    onDone(Number(v.academicGroupId));
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <Field label="Student" error={f.fe("studentId")}>
        <select value={f.values.studentId} onChange={f.set("studentId")} required>{students.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.email})</option>)}</select>
      </Field>
      <Field label="Academic group" error={f.fe("academicGroupId")}>
        <select value={f.values.academicGroupId} onChange={f.set("academicGroupId")} required>{groups.map((g) => <option key={g.id} value={g.id}>{groupLabel(g)}</option>)}</select>
      </Field>
      <Field label="Enrollment date" error={f.fe("enrollmentDate")}><input type="date" value={f.values.enrollmentDate} onChange={f.set("enrollmentDate")} required /></Field>
      <FormActions onCancel={onCancel} saving={f.saving} label="Enroll" />
    </form>
  );
}

function ProgressionModal({ enrollment, onClose }) {
  const toast = useToast();
  const existing = useLoad(async () => {
    try { return await get(`/api/admin/student-progressions/enrollment/${enrollment.id}`); }
    catch (e) { if (e.status === 404) return null; throw e; }
  }, [enrollment.id]);
  const f = useForm({ result: "PROMOTED", resultDate: todayISO(), remarks: "" });
  const prog = existing.data;
  const submit = f.submit(async (v) => {
    const body = { result: v.result, resultDate: v.resultDate || null, remarks: v.remarks || null };
    if (prog) await put(`/api/admin/student-progressions/${prog.id}`, body);
    else await post("/api/admin/student-progressions", { enrollmentId: enrollment.id, ...body });
    toast("Progression saved.");
    existing.reload();
  });
  return (
    <Modal title={`Progression · ${enrollment.studentName}`} onClose={onClose}>
      {existing.loading ? <Spinner /> : (
        <>
          {prog && <div className="alert alert-info">Current result: <Badge value={prog.result} /> on {fmtDate(prog.resultDate)}</div>}
          <form onSubmit={submit}>
            <FormError error={f.error} />
            <Field label="Result" error={f.fe("result")}><select value={f.values.result} onChange={f.set("result")}>{["PROMOTED", "FAILED", "REPEAT"].map((r) => <option key={r}>{r}</option>)}</select></Field>
            <Field label="Result date" error={f.fe("resultDate")}><input type="date" value={f.values.resultDate} onChange={f.set("resultDate")} /></Field>
            <Field label="Remarks" error={f.fe("remarks")}><textarea value={f.values.remarks} onChange={f.set("remarks")} maxLength={1000} /></Field>
            <FormActions onCancel={onClose} saving={f.saving} label={prog ? "Update result" : "Record result"} />
          </form>
        </>
      )}
    </Modal>
  );
}

export default function EnrollmentsPage() {
  const toast = useToast();
  const [groupId, setGroupId] = useState("");
  const [creating, setCreating] = useState(false);
  const [progFor, setProgFor] = useState(null);

  const refs = useLoad(async () => {
    const [groups, students] = await Promise.all([fetchAll("/api/admin/academic-groups"), fetchAll("/api/students")]);
    return { groups, students };
  });
  const list = useLoad(() => (groupId ? get(`/api/admin/student-enrollments/academic-group/${groupId}`) : Promise.resolve(null)), [groupId]);

  async function setStatus(e, status) {
    try { await patch(`/api/admin/student-enrollments/${e.id}/status`, undefined, { status }); toast(`Marked ${status}.`); list.reload(); }
    catch (err) { toast(err.message, "error"); }
  }
  const r = refs.data;

  return (
    <>
      <PageHeader title="Student enrollments" subtitle="Place students into academic groups and record semester results.">
        <button className="btn btn-primary" disabled={!r || !r.groups.length || !r.students.length} onClick={() => setCreating(true)}>+ Enroll student</button>
      </PageHeader>
      <ErrorBox error={refs.error} onRetry={refs.reload} />
      <Card>
        <div className="filters">
          <Field label="Academic group">
            <select value={groupId} onChange={(e) => setGroupId(e.target.value)}>
              <option value="">Select a group…</option>
              {r?.groups.map((g) => <option key={g.id} value={g.id}>{groupLabel(g)}</option>)}
            </select>
          </Field>
        </div>
        <ErrorBox error={list.error} onRetry={list.reload} />
        {!groupId ? <p className="muted">Choose a group to see its enrollments.</p> : list.loading ? <Spinner /> : (
          <Table rows={list.data} empty="No students enrolled in this group." columns={[
            { header: "Student", render: (e) => <><div>{e.studentName}</div><div className="muted small">{e.studentEmail}</div></> },
            { header: "Enrolled", render: (e) => fmtDate(e.enrollmentDate) },
            { header: "Status", render: (e) => <Badge value={e.status} /> },
            { header: "", className: "actions", render: (e) => (<>
              <button className="btn btn-sm" onClick={() => setProgFor(e)}>Result</button>
              {e.status === "ACTIVE" && <button className="btn btn-sm" onClick={() => setStatus(e, "COMPLETED")}>Complete</button>}
              {e.status === "ACTIVE" && <button className="btn btn-sm btn-danger" onClick={() => window.confirm("Withdraw this student from the group?") && setStatus(e, "WITHDRAWN")}>Withdraw</button>}
            </>) },
          ]} />
        )}
      </Card>
      {creating && r && (
        <Modal title="Enroll student" onClose={() => setCreating(false)}>
          <EnrollForm students={r.students} groups={r.groups.filter((g) => g.active)} defaultGroupId={groupId ? Number(groupId) : undefined}
            onCancel={() => setCreating(false)} onDone={(gid) => { setCreating(false); setGroupId(String(gid)); list.reload(); }} />
        </Modal>
      )}
      {progFor && <ProgressionModal enrollment={progFor} onClose={() => setProgFor(null)} />}
    </>
  );
}
