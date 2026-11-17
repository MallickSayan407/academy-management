"use client";
import { useState } from "react";
import { get, normalizePage, patch, post } from "@/lib/api";
import { fetchAll } from "@/lib/data";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Pager, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function GroupForm({ departments, semesters, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ departmentId: departments[0]?.id || "", semesterId: semesters[0]?.id || "" });
  const submit = f.submit(async (v) => {
    await post("/api/admin/academic-groups", { departmentId: Number(v.departmentId), semesterId: Number(v.semesterId) });
    toast("Academic group created.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <Field label="Department" error={f.fe("departmentId")}>
        <select value={f.values.departmentId} onChange={f.set("departmentId")} required>
          {departments.map((d) => <option key={d.id} value={d.id}>{d.departmentCode} {d.departmentName ? `— ${d.departmentName}` : ""}</option>)}
        </select>
      </Field>
      <Field label="Semester" error={f.fe("semesterId")}>
        <select value={f.values.semesterId} onChange={f.set("semesterId")} required>
          {semesters.map((s) => <option key={s.id} value={s.id}>{s.academicSessionName} · {s.semesterName}</option>)}
        </select>
      </Field>
      <FormActions onCancel={onCancel} saving={f.saving} label="Create group" />
    </form>
  );
}

function ClassTeacherForm({ group, teachers, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ teacherId: group.classTeacherId || "" });
  const submit = f.submit(async (v) => {
    await patch(`/api/admin/academic-groups/${group.id}/class-teacher`, { teacherId: v.teacherId ? Number(v.teacherId) : null });
    toast("Class teacher updated.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <p className="muted">The class teacher records attendance for this group.</p>
      <Field label="Class teacher" error={f.fe("teacherId")}>
        <select value={f.values.teacherId} onChange={f.set("teacherId")}>
          <option value="">— none —</option>
          {teachers.filter((t) => t.active).map((t) => <option key={t.id} value={t.id}>{t.name} ({t.department})</option>)}
        </select>
      </Field>
      <FormActions onCancel={onCancel} saving={f.saving} />
    </form>
  );
}

function SubjectsModal({ group, teachers, subjects, onClose }) {
  const toast = useToast();
  const offerings = useLoad(() => get(`/api/admin/academic-group-subjects/academic-group/${group.id}`), [group.id]);
  const f = useForm({ subjectId: subjects[0]?.id || "", teacherId: teachers[0]?.id || "" });
  const add = f.submit(async (v) => {
    await post("/api/admin/academic-group-subjects", { academicGroupId: group.id, subjectId: Number(v.subjectId), teacherId: Number(v.teacherId) });
    toast("Subject assigned to group.");
    offerings.reload();
  });
  async function toggle(o) {
    try { await patch(`/api/admin/academic-group-subjects/${o.id}/status`, undefined, { active: !o.active }); offerings.reload(); }
    catch (e) { toast(e.message, "error"); }
  }
  return (
    <Modal title={`Subjects · ${group.departmentCode} ${group.semesterName}`} onClose={onClose} wide>
      {offerings.loading && !offerings.data ? <Spinner /> : (
        <Table rows={offerings.data} empty="No subjects assigned yet." columns={[
          { header: "Code", key: "subjectCode" },
          { header: "Subject", key: "subjectName" },
          { header: "Teacher", key: "teacherName" },
          { header: "Status", render: (o) => <Badge value={o.active} /> },
          { header: "", className: "actions", render: (o) => <button className="btn btn-sm" onClick={() => toggle(o)}>{o.active ? "Deactivate" : "Activate"}</button> },
        ]} />
      )}
      <h2 style={{ margin: "18px 0 10px" }}>Assign a subject</h2>
      <form onSubmit={add}>
        <FormError error={f.error} />
        <div className="form-grid">
          <Field label="Subject"><select value={f.values.subjectId} onChange={f.set("subjectId")} required>{subjects.map((s) => <option key={s.id} value={s.id}>{s.subjectCode} — {s.subjectName}</option>)}</select></Field>
          <Field label="Teacher"><select value={f.values.teacherId} onChange={f.set("teacherId")} required>{teachers.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}</select></Field>
        </div>
        <FormActions saving={f.saving} label="Assign" />
      </form>
    </Modal>
  );
}

export default function GroupsPage() {
  const toast = useToast();
  const [page, setPage] = useState(0);
  const [creating, setCreating] = useState(false);
  const [classFor, setClassFor] = useState(null);
  const [subjectsFor, setSubjectsFor] = useState(null);

  const refs = useLoad(async () => {
    const [departments, semesters, teachers, subjects] = await Promise.all([
      get("/api/admin/departments/active"),
      fetchAll("/api/admin/semesters"),
      fetchAll("/api/admin/teachers"),
      get("/api/admin/subjects/active"),
    ]);
    return { departments, semesters: semesters.filter((s) => s.active), teachers, subjects };
  });
  const { data, loading, error, reload } = useLoad(async () => normalizePage(await get("/api/admin/academic-groups", { page, size: 10 })), [page]);

  async function toggle(g) {
    try { await patch(`/api/admin/academic-groups/${g.id}/status`, undefined, { active: !g.active }); toast("Group status updated."); reload(); }
    catch (e) { toast(e.message, "error"); }
  }
  const r = refs.data;

  return (
    <>
      <PageHeader title="Academic groups" subtitle="A group is one department in one semester.">
        <button className="btn btn-primary" disabled={!r || !r.departments.length || !r.semesters.length} onClick={() => setCreating(true)}>+ New group</button>
      </PageHeader>
      {r && (!r.departments.length || !r.semesters.length) && <div className="alert alert-info">You need at least one active department and one active semester first.</div>}
      <ErrorBox error={error || refs.error} onRetry={reload} />
      <Card>
        {loading && !data ? <Spinner /> : (
          <>
            <Table rows={data?.content} columns={[
              { header: "ID", key: "id", width: 60 },
              { header: "Department", render: (g) => `${g.departmentCode}${g.departmentName ? ` — ${g.departmentName}` : ""}` },
              { header: "Semester", key: "semesterName" },
              { header: "Class teacher", render: (g) => g.classTeacherName || <span className="muted">Unassigned</span> },
              { header: "Status", render: (g) => <Badge value={g.active} /> },
              { header: "", className: "actions", render: (g) => (<>
                <button className="btn btn-sm" onClick={() => setClassFor(g)}>Class teacher</button>
                <button className="btn btn-sm" onClick={() => setSubjectsFor(g)}>Subjects</button>
                <button className="btn btn-sm" onClick={() => toggle(g)}>{g.active ? "Deactivate" : "Activate"}</button>
              </>) },
            ]} />
            {data && <Pager {...data} onChange={setPage} />}
          </>
        )}
      </Card>
      {creating && r && <Modal title="New academic group" onClose={() => setCreating(false)}><GroupForm departments={r.departments} semesters={r.semesters} onCancel={() => setCreating(false)} onDone={() => { setCreating(false); reload(); }} /></Modal>}
      {classFor && r && <Modal title="Assign class teacher" onClose={() => setClassFor(null)}><ClassTeacherForm group={classFor} teachers={r.teachers} onCancel={() => setClassFor(null)} onDone={() => { setClassFor(null); reload(); }} /></Modal>}
      {subjectsFor && r && <SubjectsModal group={subjectsFor} teachers={r.teachers.filter((t) => t.active)} subjects={r.subjects} onClose={() => setSubjectsFor(null)} />}
    </>
  );
}
