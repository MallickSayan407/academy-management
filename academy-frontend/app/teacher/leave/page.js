"use client";
import { useState } from "react";
import { get, patch } from "@/lib/api";
import { fmtDate, fmtDateTime } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, FormActions, FormError, Modal, PageHeader, Spinner, Table, useForm, useLoad, useToast } from "@/components/ui";

function ReviewForm({ req, onDone, onCancel }) {
  const toast = useToast();
  const f = useForm({ status: "APPROVED", reviewRemarks: "" });
  const submit = f.submit(async (v) => {
    await patch(`/api/teacher/leave-requests/${req.id}/review`, { status: v.status, reviewRemarks: v.reviewRemarks || null });
    toast(`Leave request ${v.status.toLowerCase()}.`);
    onDone();
  });
  return (
    <form onSubmit={submit}>
      <dl className="kv" style={{ marginBottom: 14 }}>
        <dt>Student</dt><dd>{req.studentName}</dd>
        <dt>Dates</dt><dd>{fmtDate(req.startDate)} → {fmtDate(req.endDate)}</dd>
        <dt>Reason</dt><dd className="pre">{req.reason}</dd>
      </dl>
      <FormError error={f.error} />
      <Field label="Decision" error={f.fe("status")}>
        <select value={f.values.status} onChange={f.set("status")}><option value="APPROVED">Approve</option><option value="REJECTED">Reject</option></select>
      </Field>
      <Field label="Remarks" error={f.fe("reviewRemarks")}><textarea value={f.values.reviewRemarks} onChange={f.set("reviewRemarks")} maxLength={1000} /></Field>
      <FormActions onCancel={onCancel} saving={f.saving} label="Submit decision" />
    </form>
  );
}

export default function TeacherLeave() {
  const [filter, setFilter] = useState("PENDING");
  const [reviewing, setReviewing] = useState(null);
  const { data, loading, error, reload } = useLoad(() => get("/api/teacher/leave-requests"));
  const rows = (data || []).filter((r) => !filter || r.status === filter);
  return (
    <>
      <PageHeader title="Leave requests" subtitle="Requests from students in your class." />
      <Card>
        <div className="filters">
          <Field label="Status"><select value={filter} onChange={(e) => setFilter(e.target.value)}><option value="">All</option>{["PENDING", "APPROVED", "REJECTED", "CANCELLED"].map((s) => <option key={s}>{s}</option>)}</select></Field>
        </div>
        <ErrorBox error={error} onRetry={reload} />
        {loading && !data ? <Spinner /> : (
          <Table rows={rows} empty="No leave requests." columns={[
            { header: "Student", key: "studentName" },
            { header: "From", render: (r) => fmtDate(r.startDate) },
            { header: "To", render: (r) => fmtDate(r.endDate) },
            { header: "Reason", render: (r) => <span title={r.reason}>{r.reason.length > 60 ? r.reason.slice(0, 60) + "…" : r.reason}</span> },
            { header: "Status", render: (r) => <Badge value={r.status} /> },
            { header: "Reviewed", render: (r) => (r.reviewedAt ? fmtDateTime(r.reviewedAt) : "—") },
            { header: "", className: "actions", render: (r) => r.status === "PENDING" ? <button className="btn btn-sm btn-primary" onClick={() => setReviewing(r)}>Review</button> : null },
          ]} />
        )}
      </Card>
      {reviewing && <Modal title="Review leave request" onClose={() => setReviewing(null)}><ReviewForm req={reviewing} onCancel={() => setReviewing(null)} onDone={() => { setReviewing(null); reload(); }} /></Modal>}
    </>
  );
}
