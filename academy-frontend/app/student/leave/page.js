"use client";
import { useState } from "react";
import { get, patch, post } from "@/lib/api";
import { fmtDate, todayISO } from "@/lib/format";
import { Badge, Card, ConfirmButton, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function LeaveForm({ onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ startDate: todayISO(), endDate: todayISO(), reason: "" });
  const submit = f.submit(async (v) => {
    if (v.endDate < v.startDate) throw new Error("End date cannot be before the start date.");
    await post("/api/student/leave-requests", v);
    toast("Leave request submitted.");
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <FormError error={f.error} />
      <div className="form-grid">
        <Field label="From" error={f.fe("startDate")}><input type="date" min={todayISO()} value={f.values.startDate} onChange={f.set("startDate")} required /></Field>
        <Field label="To" error={f.fe("endDate")}><input type="date" min={f.values.startDate} value={f.values.endDate} onChange={f.set("endDate")} required /></Field>
      </div>
      <Field label="Reason" error={f.fe("reason")}><textarea value={f.values.reason} onChange={f.set("reason")} maxLength={2000} required /></Field>
      <FormActions onCancel={onCancel} saving={f.saving} label="Submit request" />
    </form>
  );
}

export default function StudentLeave() {
  const toast = useToast();
  const [creating, setCreating] = useState(false);
  const { data, loading, error, reload } = useLoad(() => get("/api/student/leave-requests"));
  async function cancel(r) {
    try { await patch(`/api/student/leave-requests/${r.id}/cancel`); toast("Request cancelled."); reload(); }
    catch (e) { toast(e.message, "error"); }
  }
  return (
    <>
      <PageHeader title="Leave requests"><button className="btn btn-primary" onClick={() => setCreating(true)}>+ New request</button></PageHeader>
      <ErrorBox error={error} onRetry={reload} />
      <Card>
        {loading && !data ? <Spinner /> : (
          <Table rows={data} columns={[
            { header: "From", render: (r) => fmtDate(r.startDate) },
            { header: "To", render: (r) => fmtDate(r.endDate) },
            { header: "Reason", render: (r) => <span className="pre">{r.reason}</span> },
            { header: "Status", render: (r) => <Badge value={r.status} /> },
            { header: "Reviewer note", render: (r) => r.reviewRemarks ? <><div>{r.reviewRemarks}</div><div className="muted small">{r.reviewerName}</div></> : "—" },
            { header: "", className: "actions", render: (r) => r.status === "PENDING" ? <ConfirmButton className="btn btn-sm btn-danger" message="Cancel this leave request?" onConfirm={() => cancel(r)}>Cancel</ConfirmButton> : null },
          ]} />
        )}
      </Card>
      {creating && <Modal title="New leave request" onClose={() => setCreating(false)}><LeaveForm onCancel={() => setCreating(false)} onDone={() => { setCreating(false); reload(); }} /></Modal>}
    </>
  );
}
