"use client";
import { useState } from "react";
import { get, post } from "@/lib/api";
import { fetchAll } from "@/lib/data";
import { Card, ConfirmButton, ErrorBox, Field, FormActions, FormError, PageHeader, useForm, useLoad, useToast } from "@/components/ui";

function CreateAccount({ students }) {
  const toast = useToast();
  const f = useForm({ loginId: "", password: "", role: "STUDENT", studentId: "" });
  const submit = f.submit(async (v) => {
    const body = { loginId: v.loginId.trim(), password: v.password, role: v.role };
    if (v.role === "STUDENT") body.studentId = Number(v.studentId);
    const res = await post("/api/admin/user-accounts", body);
    toast(`Account ${res.loginId} created. The user must change the password at first login.`);
    f.setValues({ loginId: "", password: "", role: v.role, studentId: "" });
  });
  return (
    <Card title="Create a login account">
      <form onSubmit={submit}>
        <FormError error={f.error} />
        <div className="form-grid">
          <Field label="Role" error={f.fe("role")}>
            <select value={f.values.role} onChange={f.set("role")}><option value="STUDENT">STUDENT</option><option value="TEACHER">TEACHER</option></select>
          </Field>
          <Field label="Login ID" error={f.fe("loginId")} hint="Must start with s (student) or t (teacher), 3–50 chars">
            <input value={f.values.loginId} onChange={f.set("loginId")} placeholder={f.values.role === "STUDENT" ? "s1001" : "t2001"} required />
          </Field>
          <Field label="Initial password" error={f.fe("password")} hint="12–72 characters">
            <input type="text" value={f.values.password} onChange={f.set("password")} minLength={12} maxLength={72} required autoComplete="off" />
          </Field>
          {f.values.role === "STUDENT" && (
            <Field label="Student record" error={f.fe("studentId")}>
              <select value={f.values.studentId} onChange={f.set("studentId")} required>
                <option value="">Select student…</option>
                {students.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.email})</option>)}
              </select>
            </Field>
          )}
        </div>
        {f.values.role === "TEACHER" && <p className="muted small">After creating a TEACHER login, link it to a teacher record from the Teachers page (“Link login”).</p>}
        <FormActions saving={f.saving} label="Create account" />
      </form>
    </Card>
  );
}

function LinkStudent({ students }) {
  const toast = useToast();
  const f = useForm({ loginId: "", studentId: "" });
  const submit = f.submit(async (v) => {
    await post("/api/admin/student-accounts/link", { loginId: v.loginId.trim(), studentId: Number(v.studentId) });
    toast("Student account linked.");
    f.setValues({ loginId: "", studentId: "" });
  });
  return (
    <Card title="Link an existing login to a student">
      <form onSubmit={submit}>
        <FormError error={f.error} />
        <div className="form-grid">
          <Field label="Login ID" error={f.fe("loginId")}><input value={f.values.loginId} onChange={f.set("loginId")} required /></Field>
          <Field label="Student" error={f.fe("studentId")}>
            <select value={f.values.studentId} onChange={f.set("studentId")} required>
              <option value="">Select student…</option>
              {students.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
            </select>
          </Field>
        </div>
        <FormActions saving={f.saving} label="Link" />
      </form>
    </Card>
  );
}

function ResetPassword() {
  const toast = useToast();
  const [loginId, setLoginId] = useState("");
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  async function reset() {
    setBusy(true); setError(null); setResult(null);
    try { setResult(await post(`/api/admin/user-accounts/${encodeURIComponent(loginId.trim())}/reset-password`)); toast("Password reset."); }
    catch (e) { setError(e); } finally { setBusy(false); }
  }
  return (
    <Card title="Reset a user's password">
      <FormError error={error} />
      <div className="filters">
        <Field label="Login ID"><input value={loginId} onChange={(e) => setLoginId(e.target.value)} /></Field>
        <ConfirmButton className="btn btn-danger" disabled={!loginId.trim() || busy} message={`Generate a new temporary password for ${loginId}?`} onConfirm={reset}>
          {busy ? "Resetting…" : "Reset password"}
        </ConfirmButton>
      </div>
      {result && (
        <div className="alert alert-success">
          Temporary password for <strong>{result.loginId}</strong>: <code style={{ fontSize: "1.05rem", userSelect: "all" }}>{result.temporaryPassword}</code>
          <div className="small">Shown once — copy it now and share it securely. The user must change it at next login.</div>
        </div>
      )}
    </Card>
  );
}

export default function AccountsPage() {
  const students = useLoad(() => fetchAll("/api/students"));
  return (
    <>
      <PageHeader title="User accounts" subtitle="Create logins, link them to people, and reset passwords." />
      <ErrorBox error={students.error} onRetry={students.reload} />
      <CreateAccount students={students.data || []} />
      <LinkStudent students={students.data || []} />
      <ResetPassword />
    </>
  );
}
