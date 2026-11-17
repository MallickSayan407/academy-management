"use client";
import { get } from "@/lib/api";
import { Card, ErrorBox, PageHeader, Spinner, Table, useLoad } from "@/components/ui";

export default function StudentSubjects() {
  const { data, loading, error, reload } = useLoad(() => get("/api/student/subjects"));
  return (
    <>
      <PageHeader title="My subjects" />
      <ErrorBox error={error} onRetry={reload} />
      <Card>
        {loading && !data ? <Spinner /> : (
          <Table rows={data} columns={[
            { header: "Code", key: "subjectCode" },
            { header: "Subject", key: "subjectName" },
            { header: "Teacher", key: "teacherName" },
          ]} />
        )}
      </Card>
    </>
  );
}
