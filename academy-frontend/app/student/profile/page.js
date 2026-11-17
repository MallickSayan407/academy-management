"use client";
import { get } from "@/lib/api";
import { Card, ErrorBox, PageHeader, Spinner, useLoad } from "@/components/ui";

export default function StudentProfile() {
  const { data, loading, error, reload } = useLoad(() => get("/api/student/me"));
  return (
    <>
      <PageHeader title="My profile" />
      <ErrorBox error={error} onRetry={reload} />
      {loading && !data ? <Spinner /> : data && (
        <Card>
          <dl className="kv">
            <dt>Name</dt><dd>{data.name}</dd>
            <dt>Email</dt><dd>{data.email}</dd>
            <dt>Department</dt><dd>{data.department}</dd>
            <dt>Year</dt><dd>{data.year}</dd>
            <dt>Phone</dt><dd>{data.phone || "—"}</dd>
          </dl>
        </Card>
      )}
    </>
  );
}
