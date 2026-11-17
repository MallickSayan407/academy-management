"use client";
import { useState } from "react";
import { get, patch } from "@/lib/api";
import { fetchAll } from "@/lib/data";
import { fmtDateTime, groupLabel } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, Modal, PageHeader, Spinner, Table, useLoad, useToast } from "@/components/ui";
import SubmissionsView from "@/components/SubmissionsView";

export default function AdminAssignments() {
  const toast = useToast();
  const [filter, setFilter] = useState({ academicGroupId: "", teacherId: "" });
  const [viewing, setViewing] = useState(null);
  const refs = useLoad(async () => ({ groups: await fetchAll("/api/admin/academic-groups"), teachers: await fetchAll("/api/admin/teachers") }));
  const { data, loading, error, reload } = useLoad(() => get("/api/admin/assignments", filter), [filter.academicGroupId, filter.teacherId]);

  async function setStatus(a, status) {
    try { await patch(`/api/admin/assignments/${a.id}/status`, { status }); toast("Assignment status updated."); reload(); }
    catch (e) { toast(e.message, "error"); }
  }

  return (
    <>
      <PageHeader title="Assignments" subtitle="Overview across all groups. Teachers create and grade assignments." />
      <Card>
        <div className="filters">
          <Field label="Group"><select value={filter.academicGroupId} onChange={(e) => setFilter({ ...filter, academicGroupId: e.target.value })}><option value="">All groups</option>{refs.data?.groups.map((g) => <option key={g.id} value={g.id}>{groupLabel(g)}</option>)}</select></Field>
          <Field label="Teacher"><select value={filter.teacherId} onChange={(e) => setFilter({ ...filter, teacherId: e.target.value })}><option value="">All teachers</option>{refs.data?.teachers.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}</select></Field>
        </div>
        <ErrorBox error={error} onRetry={reload} />
        {loading && !data ? <Spinner /> : (
          <Table rows={data} columns={[
            { header: "Title", key: "title" },
            { header: "Subject", key: "subjectName" },
            { header: "Teacher", key: "teacherName" },
            { header: "Due", render: (a) => fmtDateTime(a.dueAt) },
            { header: "Max", key: "maxMarks" },
            { header: "Status", render: (a) => <Badge value={a.status} /> },
            { header: "", className: "actions", render: (a) => (<>
              <button className="btn btn-sm" onClick={() => setViewing(a)}>Submissions</button>
              {a.status !== "CLOSED" && <button className="btn btn-sm" onClick={() => setStatus(a, "CLOSED")}>Close</button>}
            </>) },
          ]} />
        )}
      </Card>
      {viewing && <Modal title={`Submissions · ${viewing.title}`} onClose={() => setViewing(null)} wide><SubmissionsView assignment={viewing} base="/api/admin/assignments" /></Modal>}
    </>
  );
}
