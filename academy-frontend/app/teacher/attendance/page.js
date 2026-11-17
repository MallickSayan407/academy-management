"use client";
import { useEffect, useState } from "react";
import { get, post, put } from "@/lib/api";
import { ATTENDANCE_STATUSES } from "@/lib/data";
import { fmtDate, todayISO } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, PageHeader, Spinner, Table, useLoad, useToast } from "@/components/ui";

export default function TeacherAttendance() {
  const toast = useToast();
  const [date, setDate] = useState(todayISO());
  const [marks, setMarks] = useState({}); // enrollmentId -> { status, remarks }
  const [saving, setSaving] = useState(false);
  const [tab, setTab] = useState("record");
  const [hist, setHist] = useState({ startDate: "", endDate: "" });
  const [histApplied, setHistApplied] = useState({});

  const students = useLoad(() => get("/api/teacher/academic-group/students"));
  const day = useLoad(() => get("/api/teacher/attendance", { startDate: date, endDate: date }), [date]);
  const history = useLoad(() => (tab === "history" ? get("/api/teacher/attendance", histApplied) : Promise.resolve(null)), [tab, histApplied]);

  // Pre-fill from existing records for the selected day.
  useEffect(() => {
    if (!students.data || !day.data) return;
    const byEnrollment = Object.fromEntries(day.data.map((r) => [r.enrollmentId, r]));
    const next = {};
    students.data.forEach((s) => {
      const ex = byEnrollment[s.id];
      next[s.id] = { status: ex?.status || "", remarks: ex?.remarks || "", recordId: ex?.id, original: ex?.status || "" };
    });
    setMarks(next);
  }, [students.data, day.data]);

  const setStatus = (id, status) => setMarks((m) => ({ ...m, [id]: { ...m[id], status } }));
  const setRemarks = (id, remarks) => setMarks((m) => ({ ...m, [id]: { ...m[id], remarks } }));
  const markAll = (status) => setMarks((m) => Object.fromEntries(Object.entries(m).map(([k, v]) => [k, { ...v, status }])));

  async function save() {
    setSaving(true);
    let ok = 0;
    const failures = [];
    for (const s of students.data) {
      const m = marks[s.id];
      if (!m?.status) continue;
      const body = { enrollmentId: s.id, attendanceDate: date, status: m.status, remarks: m.remarks || null };
      try {
        if (m.recordId) await put(`/api/teacher/attendance/${m.recordId}`, body);
        else await post("/api/teacher/attendance", body);
        ok++;
      } catch (e) {
        failures.push(`${s.studentName}: ${e.message}`);
      }
    }
    setSaving(false);
    if (ok) toast(`Saved ${ok} record(s).`);
    if (failures.length) toast(failures.slice(0, 2).join(" | "), "error");
    day.reload();
  }

  const unmarked = students.data ? students.data.filter((s) => !marks[s.id]?.status).length : 0;

  return (
    <>
      <PageHeader title="Student attendance" subtitle="Record daily attendance for your class." />
      <div className="page-actions" style={{ marginBottom: 14 }}>
        <button className={`btn ${tab === "record" ? "btn-primary" : ""}`} onClick={() => setTab("record")}>Record</button>
        <button className={`btn ${tab === "history" ? "btn-primary" : ""}`} onClick={() => setTab("history")}>History</button>
      </div>
      <ErrorBox error={students.error} onRetry={students.reload} />

      {tab === "record" && (
        <Card>
          <div className="filters">
            <Field label="Date"><input type="date" max={todayISO()} value={date} onChange={(e) => setDate(e.target.value)} /></Field>
            <div className="page-actions">
              <span className="muted small">Mark all:</span>
              {ATTENDANCE_STATUSES.map((s) => <button key={s} className="btn btn-sm" onClick={() => markAll(s)}>{s}</button>)}
            </div>
          </div>
          {(students.loading || day.loading) && !students.data ? <Spinner /> : (
            <>
              <Table rows={students.data} empty="No active students in your class." columns={[
                { header: "Student", key: "studentName" },
                { header: "Status", render: (s) => (
                  <div className="seg">{ATTENDANCE_STATUSES.map((st) => (
                    <button key={st} type="button" className={marks[s.id]?.status === st ? `on-${st}` : ""} onClick={() => setStatus(s.id, st)}>{st[0] + st.slice(1).toLowerCase()}</button>
                  ))}</div>) },
                { header: "Remarks", render: (s) => <input style={{ minWidth: 160 }} value={marks[s.id]?.remarks || ""} maxLength={500} onChange={(e) => setRemarks(s.id, e.target.value)} placeholder="Optional" /> },
                { header: "", render: (s) => (marks[s.id]?.recordId ? <span className="muted small">saved</span> : null) },
              ]} />
              {students.data?.length > 0 && (
                <div className="form-actions" style={{ alignItems: "center" }}>
                  {unmarked > 0 && <span className="muted small">{unmarked} not marked yet</span>}
                  <button className="btn btn-primary" onClick={save} disabled={saving}>{saving ? "Saving…" : "Save attendance"}</button>
                </div>
              )}
            </>
          )}
        </Card>
      )}

      {tab === "history" && (
        <Card>
          <form className="filters" onSubmit={(e) => { e.preventDefault(); if (!!hist.startDate !== !!hist.endDate) return alert("Provide both dates."); setHistApplied(hist.startDate ? hist : {}); }}>
            <Field label="From"><input type="date" value={hist.startDate} onChange={(e) => setHist({ ...hist, startDate: e.target.value })} /></Field>
            <Field label="To"><input type="date" value={hist.endDate} onChange={(e) => setHist({ ...hist, endDate: e.target.value })} /></Field>
            <button className="btn btn-primary">Apply</button>
          </form>
          <ErrorBox error={history.error} onRetry={history.reload} />
          {history.loading ? <Spinner /> : (
            <Table rows={history.data || []} columns={[
              { header: "Date", render: (r) => fmtDate(r.attendanceDate) },
              { header: "Student", key: "studentName" },
              { header: "Status", render: (r) => <Badge value={r.status} /> },
              { header: "Remarks", render: (r) => r.remarks || "—" },
            ]} />
          )}
        </Card>
      )}
    </>
  );
}
