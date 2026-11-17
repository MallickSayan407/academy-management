"use client";
import { get } from "@/lib/api";
import { Badge, Card, ErrorBox, PageHeader, Spinner, Table, useLoad } from "@/components/ui";

export default function TeacherSubjects() {
  const { data, loading, error, reload } = useLoad(() => get("/api/teacher/subjects"));
  return (
    <>
      <PageHeader title="My subjects" subtitle="Subject offerings assigned to you." />
      <ErrorBox error={error} onRetry={reload} />
      <Card>
        {loading && !data ? <Spinner /> : (
          <Table rows={data} columns={[
            { header: "Code", key: "subjectCode" },
            { header: "Subject", key: "subjectName" },
            { header: "Group", render: (s) => `${s.departmentCode} · Sem ${s.semesterNumber}` },
            { header: "Status", render: (s) => <Badge value={s.active} /> },
          ]} />
        )}
      </Card>
    </>
  );
}
