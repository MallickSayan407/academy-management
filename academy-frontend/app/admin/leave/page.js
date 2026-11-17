"use client";
import { useState } from "react";
import { get } from "@/lib/api";
import { fmtDate } from "@/lib/format";
import { Badge, Card, ErrorBox, Field, PageHeader, Spinner, Table, useLoad } from "@/components/ui";

export default function AdminLeave() {
  const [status, setStatus] = useState("");
  const { data, loading, error, reload } = useLoad(() => get("/api/admin/leave-requests"));
  const rows = (data || []).filter((r) => !status || r.status === status);
  return (
    <>
      <PageHeader title="Leave requests" subtitle="Read-only overview. Class teachers review requests for their group." />
      <Card>
        <div className="filters">
          <Field label="Status"><select value={status} onChange={(e) => setStatus(e.target.value)}><option value="">All</option>{["PENDING", "APPROVED", "REJECTED", "CANCELLED"].map((s) => <option key={s}>{s}</option>)}</select></Field>
        </div>
        <ErrorBox error={error} onRetry={reload} />
        {loading && !data ? <Spinner /> : (
          <Table rows={rows} columns={[
            { header: "Student", key: "studentName" },
            { header: "Group", render: (r) => `${r.departmentCode} · ${r.semesterName}` },
            { header: "From", render: (r) => fmtDate(r.startDate) },
            { header: "To", render: (r) => fmtDate(r.endDate) },
            { header: "Reason", render: (r) => <span title={r.reason}>{r.reason.length > 50 ? r.reason.slice(0, 50) + "…" : r.reason}</span> },
            { header: "Status", render: (r) => <Badge value={r.status} /> },
            { header: "Reviewed by", render: (r) => r.reviewerName || "—" },
          ]} />
        )}
      </Card>
    </>
  );
}
