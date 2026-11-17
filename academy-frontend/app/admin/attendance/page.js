"use client";
import { useState } from "react";
import { get, put } from "@/lib/api";
import { fmtDate, fmtDateTime } from "@/lib/format";
import { ATTENDANCE_STATUSES } from "@/lib/data";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function EditForm({ row, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ status: row.status, remarks: row.remarks || "" });
  const submit = f.submit(async (v) => {
    await put(`/api/admin/attendance/${row.id}`, { enrollmentId: row.enrollmentId, attendanceDate: row.attendanceDate, status: v.status, remarks: v.remarks || null });
    toast("Attendance corrected.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <p className="muted">{row.studentName} · {fmtDate(row.attendanceDate)}</p>
      <FormError error={f.error} />
      <Field label="Status"><select value={f.values.status} onChange={f.set("status")}>{ATTENDANCE_STATUSES.map((s) => <option key={s}>{s}</option>)}</select></Field>
      <Field label="Remarks" error={f.fe("remarks")}><textarea value={f.values.remarks} onChange={f.set("remarks")} maxLength={500} /></Field>
      <FormActions onCancel={onCancel} saving={f.saving} />
    </form>
  );
}

export default function AdminAttendance() {
  const [range, setRange] = useState({ startDate: "", endDate: "" });
  const [applied, setApplied] = useState({});
  const [search, setSearch] = useState("");
  const [editing, setEditing] = useState(null);
  const { data, loading, error, reload } = useLoad(() => get("/api/admin/attendance", applied), [applied]);

  const rows = (data || []).filter((r) => !search || r.studentName?.toLowerCase().includes(search.toLowerCase()));

  function apply(e) {
    e.preventDefault();
    if ((range.startDate && !range.endDate) || (!range.startDate && range.endDate)) return alert("Provide both a start and an end date.");
    setApplied(range.startDate ? range : {});
  }

  return (
    <>
      <PageHeader title="Student attendance" subtitle="Teachers record attendance; administrators can correct it here." />
      <Card>
        <form className="filters" onSubmit={apply}>
          <Field label="From"><input type="date" value={range.startDate} onChange={(e) => setRange({ ...range, startDate: e.target.value })} /></Field>
          <Field label="To"><input type="date" value={range.endDate} onChange={(e) => setRange({ ...range, endDate: e.target.value })} /></Field>
          <Field label="Student name"><input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Filter…" /></Field>
          <button className="btn btn-primary">Apply</button>
          <button type="button" className="btn" onClick={() => { setRange({ startDate: "", endDate: "" }); setApplied({}); setSearch(""); }}>Reset</button>
        </form>
        <ErrorBox error={error} onRetry={reload} />
        {loading && !data ? <Spinner /> : (
          <Table rows={rows} columns={[
            { header: "Date", render: (r) => fmtDate(r.attendanceDate) },
            { header: "Student", key: "studentName" },
            { header: "Group", key: "academicGroupId" },
            { header: "Status", render: (r) => <Badge value={r.status} /> },
            { header: "Remarks", render: (r) => r.remarks || "—" },
            { header: "Recorded by", render: (r) => <><div>{r.recordedBy}</div><div className="muted small">{fmtDateTime(r.recordedAt)}</div></> },
            { header: "", className: "actions", render: (r) => <button className="btn btn-sm" onClick={() => setEditing(r)}>Correct</button> },
          ]} />
        )}
      </Card>
      {editing && <Modal title="Correct attendance" onClose={() => setEditing(null)}><EditForm row={editing} onCancel={() => setEditing(null)} onDone={() => { setEditing(null); reload(); }} /></Modal>}
    </>
  );
}
