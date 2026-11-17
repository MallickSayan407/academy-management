"use client";
import Link from "next/link";
import { get, normalizePage } from "@/lib/api";
import { fmtDate } from "@/lib/format";
import { Card, ErrorBox, PageHeader, Spinner, StatCard, useLoad } from "@/components/ui";

async function loadDashboard() {
  const count = async (path, q = {}) => normalizePage(await get(path, { page: 0, size: 1, ...q })).totalElements;
  const [students, teachers, departments, groups, session, leaves] = await Promise.all([
    count("/api/students"),
    count("/api/admin/teachers"),
    count("/api/admin/departments"),
    count("/api/admin/academic-groups"),
    get("/api/admin/academic-sessions/active").catch(() => null),
    get("/api/admin/leave-requests").catch(() => []),
  ]);
  return { students, teachers, departments, groups, session, pending: (leaves || []).filter((l) => l.status === "PENDING").length };
}

export default function AdminDashboard() {
  const { data, loading, error, reload } = useLoad(loadDashboard);
  return (
    <>
      <PageHeader title="Dashboard" subtitle="Overview of the academy" />
      <ErrorBox error={error} onRetry={reload} />
      {loading && !data ? (
        <Spinner />
      ) : (
        data && (
          <>
            <div className="stats">
              <StatCard label="Students" value={data.students} />
              <StatCard label="Teachers" value={data.teachers} />
              <StatCard label="Departments" value={data.departments} />
              <StatCard label="Academic groups" value={data.groups} />
              <StatCard label="Pending leave requests" value={data.pending} tone={data.pending ? "amber" : undefined} />
            </div>
            <Card title="Active academic session">
              {data.session ? (
                <dl className="kv">
                  <dt>Session</dt><dd>{data.session.sessionName}</dd>
                  <dt>Dates</dt><dd>{fmtDate(data.session.startDate)} → {fmtDate(data.session.endDate)}</dd>
                </dl>
              ) : (
                <p className="muted">
                  No session is active. Create and activate one under <Link href="/admin/academic">Sessions &amp; Semesters</Link>.
                </p>
              )}
            </Card>
            <Card title="Quick start">
              <ol className="muted" style={{ margin: 0, paddingLeft: 20, lineHeight: 1.9 }}>
                <li><Link href="/admin/departments">Departments</Link> → <Link href="/admin/academic">Session &amp; semesters</Link> → <Link href="/admin/subjects">Subjects</Link></li>
                <li><Link href="/admin/teachers">Teachers</Link> and <Link href="/admin/students">Students</Link>, then <Link href="/admin/accounts">create their login accounts</Link></li>
                <li><Link href="/admin/groups">Create academic groups</Link>, assign a class teacher and subject offerings</li>
                <li><Link href="/admin/enrollments">Enroll students</Link> into groups</li>
              </ol>
            </Card>
          </>
        )
      )}
    </>
  );
}
