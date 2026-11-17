"use client";
import Link from "next/link";
import { get } from "@/lib/api";
import { groupLabel } from "@/lib/format";
import { Card, ErrorBox, PageHeader, Spinner, StatCard, useLoad } from "@/components/ui";

async function load() {
  const [me, group, students, leaves, subjects] = await Promise.all([
    get("/api/teacher/me"),
    get("/api/teacher/academic-group").catch((e) => (e.status === 403 ? null : Promise.reject(e))),
    get("/api/teacher/academic-group/students").catch(() => []),
    get("/api/teacher/leave-requests").catch(() => []),
    get("/api/teacher/subjects").catch(() => []),
  ]);
  return { me, group, students, pending: leaves.filter((l) => l.status === "PENDING").length, subjects };
}

export default function TeacherDashboard() {
  const { data, loading, error, reload } = useLoad(load);
  return (
    <>
      <PageHeader title={data ? `Welcome, ${data.me.name}` : "Dashboard"} subtitle={data ? `${data.me.subject} · ${data.me.department}` : undefined} />
      <ErrorBox error={error} onRetry={reload} />
      {loading && !data ? <Spinner /> : data && (
        <>
          <div className="stats">
            <StatCard label="My class" value={data.group ? groupLabel(data.group) : "None"} hint={data.group ? "Class teacher" : "Not assigned as class teacher"} />
            <StatCard label="Active students" value={data.students.length} />
            <StatCard label="Pending leave requests" value={data.pending} tone={data.pending ? "amber" : undefined} />
            <StatCard label="Subjects taught" value={data.subjects.length} />
          </div>
          <Card title="Shortcuts">
            <div className="page-actions">
              <Link className="btn btn-primary" href="/teacher/attendance">Take attendance</Link>
              <Link className="btn" href="/teacher/assignments">Assignments</Link>
              <Link className="btn" href="/teacher/leave">Review leave</Link>
              <Link className="btn" href="/teacher/face">Face check-in</Link>
            </div>
          </Card>
          {!data.group && <div className="alert alert-info">You are not the class teacher of any group yet, so attendance and leave review are unavailable. Ask an administrator to assign you.</div>}
        </>
      )}
    </>
  );
}
