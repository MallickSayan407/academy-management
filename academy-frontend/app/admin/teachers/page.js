"use client";
import { useState } from "react";
import { get, normalizePage, patch, post, put } from "@/lib/api";
import { fmtDate } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Pager, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function TeacherForm({ initial, departments, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({
    name: initial?.name || "", email: initial?.email || "", phone: initial?.phone || "",
    subject: initial?.subject || "", qualification: initial?.qualification || "",
    joiningDate: initial?.joiningDate || "", department: initial?.department || departments[0]?.departmentCode || "",
  });
  const submit = f.submit(async (v) => {
    const body = { ...v, phone: v.phone || null, qualification: v.qualification || null, joiningDate: v.joiningDate || null };
    initial ? await put(`/api/admin/teachers/${initial.id}`, body) : await post("/api/admin/teachers", body);
    toast(initial ? "Teacher updated." : "Teacher created.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <div className="form-grid">
        <Field label="Full name" error={f.fe("name")}><input value={f.values.name} onChange={f.set("name")} required /></Field>
        <Field label="Email" error={f.fe("email")}><input type="email" value={f.values.email} onChange={f.set("email")} required /></Field>
        <Field label="Phone" error={f.fe("phone")} hint="10 digits"><input value={f.values.phone} onChange={f.set("phone")} inputMode="numeric" maxLength={10} /></Field>
        <Field label="Main subject" error={f.fe("subject")}><input value={f.values.subject} onChange={f.set("subject")} required /></Field>
        <Field label="Qualification" error={f.fe("qualification")}><input value={f.values.qualification} onChange={f.set("qualification")} /></Field>
        <Field label="Joining date" error={f.fe("joiningDate")}><input type="date" value={f.values.joiningDate} onChange={f.set("joiningDate")} /></Field>
        <Field label="Department" error={f.fe("department")}>
          <select value={f.values.department} onChange={f.set("department")} required>
            {departments.map((d) => <option key={d.id} value={d.departmentCode}>{d.departmentCode}{d.departmentName ? ` — ${d.departmentName}` : ""}</option>)}
          </select>
        </Field>
      </div>
      <FormActions onCancel={onCancel} saving={f.saving} />
    </form>
  );
}

function LinkForm({ teacher, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ loginId: "" });
  const submit = f.submit(async (v) => {
    await post("/api/admin/teacher-accounts/link", { loginId: v.loginId.trim(), teacherId: teacher.id });
    toast("Login account linked to teacher.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <p className="muted">Link an existing TEACHER login to <strong>{teacher.name}</strong>. Create the login first under User Accounts.</p>
      <FormError error={f.error} />
      <Field label="Login ID" error={f.fe("loginId")}><input value={f.values.loginId} onChange={f.set("loginId")} required /></Field>
      <FormActions onCancel={onCancel} saving={f.saving} label="Link account" />
    </form>
  );
}

export default function TeachersPage() {
  const toast = useToast();
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState(null);
  const [linking, setLinking] = useState(null);
  const departments = useLoad(() => get("/api/admin/departments/active"));
  const { data, loading, error, reload } = useLoad(async () => normalizePage(await get("/api/admin/teachers", { page, size: 10 })), [page]);

  async function toggle(t) {
    try {
      await patch(`/api/admin/teachers/${t.id}/status`, undefined, { active: !t.active });
      toast(`Teacher ${t.active ? "deactivated" : "activated"}.`);
      reload();
    } catch (e) { toast(e.message, "error"); }
  }

  return (
    <>
      <PageHeader title="Teachers">
        <button className="btn btn-primary" disabled={!departments.data?.length} onClick={() => setEditing({})}>+ New teacher</button>
      </PageHeader>
      {departments.data && departments.data.length === 0 && <div className="alert alert-info">Create an active department first — every teacher belongs to one.</div>}
      <ErrorBox error={error} onRetry={reload} />
      <Card>
        {loading && !data ? <Spinner /> : (
          <>
            <Table rows={data?.content} columns={[
              { header: "ID", key: "id", width: 60 },
              { header: "Name", key: "name" },
              { header: "Email", key: "email" },
              { header: "Subject", key: "subject" },
              { header: "Department", key: "department" },
              { header: "Joined", render: (t) => fmtDate(t.joiningDate) },
              { header: "Status", render: (t) => <Badge value={t.active} /> },
              { header: "", className: "actions", render: (t) => (<>
                <button className="btn btn-sm" onClick={() => setEditing(t)}>Edit</button>
                <button className="btn btn-sm" onClick={() => setLinking(t)}>Link login</button>
                <button className="btn btn-sm" onClick={() => toggle(t)}>{t.active ? "Deactivate" : "Activate"}</button>
              </>) },
            ]} />
            {data && <Pager {...data} onChange={setPage} />}
          </>
        )}
      </Card>
      {editing && (
        <Modal title={editing.id ? "Edit teacher" : "New teacher"} onClose={() => setEditing(null)} wide>
          <TeacherForm initial={editing.id ? editing : null} departments={departments.data || []} onCancel={() => setEditing(null)} onDone={() => { setEditing(null); reload(); }} />
        </Modal>
      )}
      {linking && (
        <Modal title="Link login account" onClose={() => setLinking(null)}>
          <LinkForm teacher={linking} onCancel={() => setLinking(null)} onDone={() => setLinking(null)} />
        </Modal>
      )}
    </>
  );
}
