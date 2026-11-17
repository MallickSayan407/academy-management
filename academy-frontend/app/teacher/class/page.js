"use client";
import { get } from "@/lib/api";
import { fmtDate, groupLabel } from "@/lib/format";
import { Badge, Card, ErrorBox, PageHeader, Spinner, Table, useLoad } from "@/components/ui";

export default function MyClass() {
  const { data, loading, error, reload } = useLoad(async () => ({
    group: await get("/api/teacher/academic-group"),
    students: await get("/api/teacher/academic-group/students"),
  }));
  return (
    <>
      <PageHeader title="My class" subtitle={data ? groupLabel(data.group) : undefined} />
      <ErrorBox error={error} onRetry={reload} />
      {loading && !data ? <Spinner /> : data && (
        <Card title={`Active students (${data.students.length})`}>
          <Table rows={data.students} columns={[
            { header: "Enrollment", key: "id", width: 90 },
            { header: "Name", key: "studentName" },
            { header: "Email", key: "studentEmail" },
            { header: "Enrolled", render: (e) => fmtDate(e.enrollmentDate) },
            { header: "Status", render: (e) => <Badge value={e.status} /> },
          ]} />
        </Card>
      )}
    </>
  );
}
