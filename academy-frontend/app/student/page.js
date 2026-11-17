"use client";
import Link from "next/link";
import { get } from "@/lib/api";
import { Card, ErrorBox, PageHeader, Spinner, StatCard, useLoad } from "@/components/ui";

async function load() {
  const [dash, summary, assignments] = await Promise.all([
    get("/api/student/dashboard"),
    get("/api/student/attendance/summary").catch(() => null),
    get("/api/student/assignments").catch(() => []),
  ]);
  return { dash, summary, assignments };
}

export default function StudentDashboard() {
  const { data, loading, error, reload } = useLoad(load);
  const d = data?.dash;
  const s = data?.summary;
  const pct = s ? Number(s.attendancePercentage) : 0;
  const upcoming = (data?.assignments || []).filter((a) => a.status === "PUBLISHED" && new Date(a.dueAt) > new Date()).length;
  return (
    <>
      <PageHeader title={d?.profile ? `Hello, ${d.profile.name}` : "Dashboard"} subtitle={d?.profile ? `${d.profile.department} · Year ${d.profile.year}` : undefined} />
      <ErrorBox error={error} onRetry={reload} />
      {loading && !data ? <Spinner /> : data && (
        <>
          <div className="stats">
            <StatCard label="Attendance" value={s ? `${pct.toFixed(1)}%` : "—"} tone={s ? (pct >= 75 ? "green" : "red") : undefined} hint={s ? `${s.present} present of ${s.totalRecords} days` : undefined} />
            <StatCard label="Absent" value={s?.absent} />
            <StatCard label="Open assignments" value={upcoming} tone={upcoming ? "amber" : undefined} />
          </div>
          {s && <Card title="Attendance"><div className="progress"><span style={{ width: `${Math.min(100, pct)}%`, background: pct >= 75 ? "var(--green)" : "var(--red)" }} /></div><p className="muted small">Minimum recommended: 75%</p></Card>}
          <Card title="Quick links">
            <div className="page-actions">
              <Link className="btn" href="/student/assignments">Assignments</Link>
              <Link className="btn" href="/student/attendance">Attendance</Link>
              <Link className="btn" href="/student/leave">Apply for leave</Link>
            </div>
          </Card>
          {[d.marks, d.academicRoutine, d.performanceReviews].filter((x) => x && x.message).length > 0 && (
            <Card title="Coming soon">
              <dl className="kv">
                {d.marks && <><dt>Marks</dt><dd className="muted">{d.marks.message}</dd></>}
                {d.academicRoutine && <><dt>Routine</dt><dd className="muted">{d.academicRoutine.message}</dd></>}
                {d.performanceReviews && <><dt>Reviews</dt><dd className="muted">{d.performanceReviews.message}</dd></>}
              </dl>
            </Card>
          )}
        </>
      )}
    </>
  );
}
