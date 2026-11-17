"use client";
import { useState } from "react";
import { get, normalizePage, patch, post, put } from "@/lib/api";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Pager, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function DepartmentForm({ initial, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ departmentCode: initial?.departmentCode || "", departmentName: initial?.departmentName || "" });
  const submit = f.submit(async (v) => {
    initial ? await put(`/api/admin/departments/${initial.id}`, v) : await post("/api/admin/departments", v);
    toast(initial ? "Department updated." : "Department created.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <Field label="Department code" error={f.fe("departmentCode")} hint="e.g. CSE">
        <input value={f.values.departmentCode} onChange={f.set("departmentCode")} required />
      </Field>
      <Field label="Department name" error={f.fe("departmentName")}>
        <input value={f.values.departmentName} onChange={f.set("departmentName")} />
      </Field>
      <FormActions onCancel={onCancel} saving={f.saving} />
    </form>
  );
}

export default function DepartmentsPage() {
  const toast = useToast();
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState(null); // null | {} (new) | dept
  const { data, loading, error, reload } = useLoad(async () => normalizePage(await get("/api/admin/departments", { page, size: 10 })), [page]);

  async function toggle(d) {
    try {
      await patch(`/api/admin/departments/${d.id}/status`, undefined, { active: !d.active });
      toast(`Department ${d.active ? "deactivated" : "activated"}.`);
      reload();
    } catch (e) {
      toast(e.message, "error");
    }
  }

  return (
    <>
      <PageHeader title="Departments">
        <button className="btn btn-primary" onClick={() => setEditing({})}>+ New department</button>
      </PageHeader>
      <ErrorBox error={error} onRetry={reload} />
      <Card>
        {loading && !data ? <Spinner /> : (
          <>
            <Table
              rows={data?.content}
              columns={[
                { header: "Code", key: "departmentCode" },
                { header: "Name", key: "departmentName" },
                { header: "Status", render: (d) => <Badge value={d.active} /> },
                { header: "", className: "actions", render: (d) => (
                  <>
                    <button className="btn btn-sm" onClick={() => setEditing(d)}>Edit</button>
                    <button className="btn btn-sm" onClick={() => toggle(d)}>{d.active ? "Deactivate" : "Activate"}</button>
                  </>
                ) },
              ]}
            />
            {data && <Pager {...data} onChange={setPage} />}
          </>
        )}
      </Card>
      {editing && (
        <Modal title={editing.id ? "Edit department" : "New department"} onClose={() => setEditing(null)}>
          <DepartmentForm initial={editing.id ? editing : null} onCancel={() => setEditing(null)} onDone={() => { setEditing(null); reload(); }} />
        </Modal>
      )}
    </>
  );
}
