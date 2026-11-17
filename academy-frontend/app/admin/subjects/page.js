"use client";
import { useState } from "react";
import { get, patch, post, put } from "@/lib/api";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function SubjectForm({ initial, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ subjectCode: initial?.subjectCode || "", subjectName: initial?.subjectName || "", description: initial?.description || "" });
  const submit = f.submit(async (v) => {
    initial ? await put(`/api/admin/subjects/${initial.id}`, v) : await post("/api/admin/subjects", v);
    toast(initial ? "Subject updated." : "Subject created.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <div className="form-grid">
        <Field label="Subject code" error={f.fe("subjectCode")}><input value={f.values.subjectCode} onChange={f.set("subjectCode")} required /></Field>
        <Field label="Subject name" error={f.fe("subjectName")}><input value={f.values.subjectName} onChange={f.set("subjectName")} required /></Field>
      </div>
      <Field label="Description" error={f.fe("description")}><textarea value={f.values.description} onChange={f.set("description")} /></Field>
      <FormActions onCancel={onCancel} saving={f.saving} />
    </form>
  );
}

export default function SubjectsPage() {
  const toast = useToast();
  const [editing, setEditing] = useState(null);
  const { data, loading, error, reload } = useLoad(() => get("/api/admin/subjects"));

  async function toggle(s) {
    try {
      await patch(`/api/admin/subjects/${s.id}/status`, undefined, { active: !s.active });
      toast(`Subject ${s.active ? "deactivated" : "activated"}.`);
      reload();
    } catch (e) { toast(e.message, "error"); }
  }

  return (
    <>
      <PageHeader title="Subjects"><button className="btn btn-primary" onClick={() => setEditing({})}>+ New subject</button></PageHeader>
      <ErrorBox error={error} onRetry={reload} />
      <Card>
        {loading && !data ? <Spinner /> : (
          <Table rows={data} columns={[
            { header: "Code", key: "subjectCode" },
            { header: "Name", key: "subjectName" },
            { header: "Description", render: (s) => s.description || "—" },
            { header: "Status", render: (s) => <Badge value={s.active} /> },
            { header: "", className: "actions", render: (s) => (<>
              <button className="btn btn-sm" onClick={() => setEditing(s)}>Edit</button>
              <button className="btn btn-sm" onClick={() => toggle(s)}>{s.active ? "Deactivate" : "Activate"}</button>
            </>) },
          ]} />
        )}
      </Card>
      {editing && (
        <Modal title={editing.id ? "Edit subject" : "New subject"} onClose={() => setEditing(null)}>
          <SubjectForm initial={editing.id ? editing : null} onCancel={() => setEditing(null)} onDone={() => { setEditing(null); reload(); }} />
        </Modal>
      )}
    </>
  );
}
