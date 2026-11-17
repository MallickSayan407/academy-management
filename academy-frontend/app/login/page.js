"use client";
import { Suspense, useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { useAuth, ROLE_HOME } from "@/lib/auth";
import { Field } from "@/components/ui";

function LoginForm() {
  const { user, loading, login } = useAuth();
  const router = useRouter();
  const params = useSearchParams();
  const [loginId, setLoginId] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!loading && user) {
      router.replace(user.passwordChangeRequired ? "/change-password" : ROLE_HOME[user.role] || "/");
    }
  }, [user, loading, router]);

  async function onSubmit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const me = await login(loginId.trim(), password);
      router.replace(me.passwordChangeRequired ? "/change-password" : ROLE_HOME[me.role] || "/");
    } catch (err) {
      setError(err.status === 401 ? "Invalid login ID or password." : err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={onSubmit}>
        <div className="brand-mark" style={{ background: "var(--brand)", color: "var(--brand-ink)", width: 44, height: 44, borderRadius: 12, display: "grid", placeItems: "center", fontWeight: 800 }}>A</div>
        <h1>Academy Management</h1>
        <p className="muted" style={{ marginTop: 0 }}>Sign in to your account</p>

        {params.get("changed") && <div className="alert alert-success">Password changed. Please sign in with your new password.</div>}
        {error && <div className="alert alert-error">{error}</div>}

        <Field label="Login ID">
          <input value={loginId} onChange={(e) => setLoginId(e.target.value)} autoComplete="username" autoFocus required />
        </Field>
        <Field label="Password">
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required />
        </Field>
        <button className="btn btn-primary btn-block" style={{ color: "var(--brand-ink)" }} disabled={busy}>
          {busy ? "Signing in…" : "Sign in"}
        </button>
        <p className="muted small center" style={{ marginBottom: 0 }}>
          Forgot your password? Ask an administrator to reset it.
        </p>
      </form>
    </div>
  );
}

export default function LoginPage() {
  return (
    <Suspense fallback={null}>
      <LoginForm />
    </Suspense>
  );
}
