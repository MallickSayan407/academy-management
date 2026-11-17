"use client";
import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "@/lib/auth";
import { Field } from "@/components/ui";

export default function ChangePasswordPage() {
  const { user, loading, changePassword, logout } = useAuth();
  const router = useRouter();
  const [form, setForm] = useState({ currentPassword: "", newPassword: "", confirmPassword: "" });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const finished = useRef(false); // stops the guard below from overriding the redirect after success

  useEffect(() => {
    if (!loading && !user && !finished.current) router.replace("/login");
  }, [user, loading, router]);

  const set = (k) => (e) => setForm((f) => ({ ...f, [k]: e.target.value }));

  async function onSubmit(e) {
    e.preventDefault();
    setError(null);
    if (form.newPassword !== form.confirmPassword) {
      setError({ message: "New password and confirmation do not match." });
      return;
    }
    setBusy(true);
    try {
      finished.current = true;
      await changePassword(form);
      router.replace("/login?changed=1");
    } catch (err) {
      finished.current = false;
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={onSubmit}>
        <h1>Change password</h1>
        <p className="muted" style={{ marginTop: 0 }}>
          {user?.passwordChangeRequired
            ? "You must set a new password before continuing."
            : "Choose a new password (at least 12 characters)."}
        </p>
        {error && (
          <div className="alert alert-error">
            {error.fieldErrors ? Object.values(error.fieldErrors)[0] : error.message}
          </div>
        )}
        <Field label="Current (or temporary) password">
          <input type="password" value={form.currentPassword} onChange={set("currentPassword")} autoComplete="current-password" required />
        </Field>
        <Field label="New password" hint="Minimum 12 characters">
          <input type="password" value={form.newPassword} onChange={set("newPassword")} autoComplete="new-password" minLength={12} required />
        </Field>
        <Field label="Confirm new password">
          <input type="password" value={form.confirmPassword} onChange={set("confirmPassword")} autoComplete="new-password" required />
        </Field>
        <button className="btn btn-primary btn-block" style={{ color: "var(--brand-ink)" }} disabled={busy}>
          {busy ? "Saving…" : "Change password"}
        </button>
        <button type="button" className="btn btn-block" style={{ marginTop: 8, color: "var(--muted)", borderColor: "var(--line)" }} onClick={logout}>
          Sign out
        </button>
      </form>
    </div>
  );
}
