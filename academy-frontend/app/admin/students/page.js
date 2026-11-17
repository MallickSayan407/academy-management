"use client";
import { useState } from "react";
import { del, get, normalizePage, post, put } from "@/lib/api";
import { Card, ConfirmButton, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Pager, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function StudentForm({ initial, departments, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({
    name: initial?.name || "", email: initial?.email || "", department: initial?.department || "",
    year: initial?.year || 1, phone: initial?.phone || "",
  });
  const submit = f.submit(async (v) => {
    const body = { ...v, year: Number(v.year), phone: v.phone || null };
    initial ? await put(`/api/students/${initial.id}`, body) : await post("/api/students", body);
    toast(initial ? "Student updated." : "Student created.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <div className="form-grid">
        <Field label="Full name" error={f.fe("name")}><input value={f.values.name} onChange={f.set("name")} required /></Field>
        <Field label="Email" error={f.fe("email")}><input type="email" value={f.values.email} onChange={f.set("email")} required /></Field>
        <Field label="Department" error={f.fe("department")}>
          <input list="dept-list" value={f.values.department} onChange={f.set("department")} required />
          <datalist id="dept-list">{departments.map((d) => <option key={d.id} value={d.departmentCode} />)}</datalist>
        </Field>
        <Field label="Year (1–4)" error={f.fe("year")}>
          <select value={f.values.year} onChange={f.set("year")}>{[1, 2, 3, 4].map((y) => <option key={y} value={y}>{y}</option>)}</select>
        </Field>
        <Field label="Phone" error={f.fe("phone")} hint="10 digits"><input value={f.values.phone} onChange={f.set("phone")} inputMode="numeric" maxLength={10} /></Field>
      </div>
      <FormActions onCancel={onCancel} saving={f.saving} />
    </form>
  );
}

export default function StudentsPage() {
  const toast = useToast();
  const [page, setPage] = useState(0);
  const [q, setQ] = useState({ name: "", department: "" });
  const [applied, setApplied] = useState({ name: "", department: "" });
  const [editing, setEditing] = useState(null);
  const departments = useLoad(() => get("/api/admin/departments/active"));

  const { data, loading, error, reload } = useLoad(async () => {
    const { name, department } = applied;
    if (name && department) return normalizePage(await get("/api/students/search", { name, department, page, size: 10 }));
    if (name) { const list = await get("/api/students/search/name", { name }); return { content: list, page: 0, totalPages: 1, totalElements: list.length }; }
    if (department) { const list = await get("/api/students/search/department", { department }); return { content: list, page: 0, totalPages: 1, totalElements: list.length }; }
    return normalizePage(await get("/api/students", { page, size: 10 }));
  }, [page, applied]);

  async function remove(s) {
    try { await del(`/api/students/${s.id}`); toast("Student deleted."); reload(); }
    catch (e) { toast(e.message, "error"); }
  }

  return (
    <>
      <PageHeader title="Students"><button className="btn btn-primary" onClick={() => setEditing({})}>+ New student</button></PageHeader>
      <Card>
        <form className="filters" onSubmit={(e) => { e.preventDefault(); setPage(0); setApplied(q); }}>
          <Field label="Name"><input value={q.name} onChange={(e) => setQ({ ...q, name: e.target.value })} placeholder="Search by name" /></Field>
          <Field label="Department"><input value={q.department} onChange={(e) => setQ({ ...q, department: e.target.value })} placeholder="e.g. CSE" /></Field>
          <button className="btn btn-primary">Search</button>
          <button type="button" className="btn" onClick={() => { setQ({ name: "", department: "" }); setApplied({ name: "", department: "" }); setPage(0); }}>Clear</button>
        </form>
        <ErrorBox error={error} onRetry={reload} />
        {loading && !data ? <Spinner /> : (
          <>
            <Table rows={data?.content} columns={[
              { header: "ID", key: "id", width: 60 },
              { header: "Name", key: "name" },
              { header: "Email", key: "email" },
              { header: "Department", key: "department" },
              { header: "Year", key: "year" },
              { header: "Phone", render: (s) => s.phone || "—" },
              { header: "", className: "actions", render: (s) => (<>
                <button className="btn btn-sm" onClick={() => setEditing(s)}>Edit</button>
                <ConfirmButton className="btn btn-sm btn-danger" message={`Delete ${s.name}? This cannot be undone.`} onConfirm={() => remove(s)}>Delete</ConfirmButton>
              </>) },
            ]} />
            {data && <Pager {...data} onChange={setPage} />}
          </>
        )}
      </Card>
      {editing && (
        <Modal title={editing.id ? "Edit student" : "New student"} onClose={() => setEditing(null)} wide>
          <StudentForm initial={editing.id ? editing : null} departments={departments.data || []} onCancel={() => setEditing(null)} onDone={() => { setEditing(null); reload(); }} />
        </Modal>
      )}
    </>
  );
}
