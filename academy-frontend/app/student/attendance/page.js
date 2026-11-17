"use client";
import { useState } from "react";
import { get } from "@/lib/api";
import { fmtDate } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, PageHeader, Spinner, StatCard, Table, useLoad } from "@/components/ui";

export default function StudentAttendance() {
  const [range, setRange] = useState({ startDate: "", endDate: "" });
  const [applied, setApplied] = useState({});
  const summary = useLoad(() => get("/api/student/attendance/summary"));
  const list = useLoad(() => get("/api/student/attendance", applied), [applied]);
  const s = summary.data;
  const pct = s ? Number(s.attendancePercentage) : 0;
  return (
    <>
      <PageHeader title="My attendance" />
      <ErrorBox error={summary.error} onRetry={summary.reload} />
      {s && (
        <div className="stats">
          <StatCard label="Attendance" value={`${pct.toFixed(1)}%`} tone={pct >= 75 ? "green" : "red"} />
          <StatCard label="Present" value={s.present} />
          <StatCard label="Absent" value={s.absent} />
          <StatCard label="Late" value={s.late} />
          <StatCard label="Leave" value={s.leave} />
        </div>
      )}
      <Card title="Records">
        <form className="filters" onSubmit={(e) => { e.preventDefault(); if (!!range.startDate !== !!range.endDate) return alert("Provide both dates."); setApplied(range.startDate ? range : {}); }}>
          <Field label="From"><input type="date" value={range.startDate} onChange={(e) => setRange({ ...range, startDate: e.target.value })} /></Field>
          <Field label="To"><input type="date" value={range.endDate} onChange={(e) => setRange({ ...range, endDate: e.target.value })} /></Field>
          <button className="btn btn-primary">Filter</button>
          <button type="button" className="btn" onClick={() => { setRange({ startDate: "", endDate: "" }); setApplied({}); }}>Reset</button>
        </form>
        <ErrorBox error={list.error} onRetry={list.reload} />
        {list.loading && !list.data ? <Spinner /> : (
          <Table rows={list.data} columns={[
            { header: "Date", render: (r) => fmtDate(r.attendanceDate) },
            { header: "Status", render: (r) => <Badge value={r.status} /> },
            { header: "Remarks", render: (r) => r.remarks || "—" },
          ]} />
        )}
      </Card>
    </>
  );
}
