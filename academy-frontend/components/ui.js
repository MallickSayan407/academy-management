"use client";
import { createContext, useCallback, useContext, useEffect, useRef, useState } from "react";

/* ---------- Toasts ---------- */
const ToastCtx = createContext(() => {});
export const useToast = () => useContext(ToastCtx);

export function ToastProvider({ children }) {
  const [items, setItems] = useState([]);
  const push = useCallback((message, type = "success") => {
    const id = Math.random().toString(36).slice(2);
    setItems((l) => [...l, { id, message, type }]);
    setTimeout(() => setItems((l) => l.filter((t) => t.id !== id)), 4500);
  }, []);
  return (
    <ToastCtx.Provider value={push}>
      {children}
      <div className="toasts" aria-live="polite">
        {items.map((t) => (
          <div key={t.id} className={`toast toast-${t.type}`}>
            {t.message}
          </div>
        ))}
      </div>
    </ToastCtx.Provider>
  );
}

/* ---------- Data loading hook ---------- */
export function useLoad(fn, deps = []) {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  const fnRef = useRef(fn);
  fnRef.current = fn;

  const reload = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await fnRef.current());
    } catch (e) {
      setError(e);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    reload();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);

  return { data, error, loading, reload, setData };
}

/* ---------- Layout bits ---------- */
export function PageHeader({ title, subtitle, children }) {
  return (
    <div className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      <div className="page-actions">{children}</div>
    </div>
  );
}

export function Card({ title, actions, children, className = "" }) {
  return (
    <section className={`card ${className}`}>
      {(title || actions) && (
        <div className="card-head">
          <h2>{title}</h2>
          <div className="page-actions">{actions}</div>
        </div>
      )}
      {children}
    </section>
  );
}

export function Spinner({ label = "Loading…" }) {
  return (
    <div className="spinner-wrap">
      <span className="spinner" /> <span className="muted">{label}</span>
    </div>
  );
}

export function ErrorBox({ error, onRetry }) {
  if (!error) return null;
  return (
    <div className="alert alert-error">
      <span>{error.message || "Something went wrong."}</span>
      {onRetry && (
        <button className="btn btn-sm" onClick={onRetry}>
          Retry
        </button>
      )}
    </div>
  );
}

export function Empty({ children = "Nothing here yet." }) {
  return <div className="empty">{children}</div>;
}

export function Badge({ value, tone }) {
  const map = {
    ACTIVE: "green", PRESENT: "green", APPROVED: "green", PUBLISHED: "green", GRADED: "green",
    PROMOTED: "green", true: "green", CHECKED_IN: "green",
    PENDING: "amber", LATE: "amber", DRAFT: "amber", SUBMITTED: "blue", REPEAT: "amber", LEAVE: "blue",
    CHECKED_OUT: "blue", ALREADY_COMPLETED: "gray",
    ABSENT: "red", REJECTED: "red", FAILED: "red", WITHDRAWN: "red", CLOSED: "gray",
    CANCELLED: "gray", COMPLETED: "blue", INACTIVE: "gray", false: "gray",
  };
  const t = tone || map[String(value)] || "gray";
  return <span className={`badge badge-${t}`}>{typeof value === "boolean" ? (value ? "Active" : "Inactive") : value}</span>;
}

/* ---------- Table ---------- */
export function Table({ columns, rows, rowKey = "id", empty }) {
  if (!rows || rows.length === 0) return <Empty>{empty}</Empty>;
  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            {columns.map((c) => (
              <th key={c.header} style={c.width ? { width: c.width } : undefined}>
                {c.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((r, i) => (
            <tr key={r[rowKey] ?? i}>
              {columns.map((c) => (
                <td key={c.header} className={c.className}>
                  {c.render ? c.render(r) : r[c.key] ?? "—"}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function Pager({ page, totalPages, totalElements, onChange }) {
  if (!totalPages || totalPages <= 1) {
    return totalElements ? <div className="pager muted">{totalElements} record(s)</div> : null;
  }
  return (
    <div className="pager">
      <span className="muted">{totalElements} record(s)</span>
      <div>
        <button className="btn btn-sm" disabled={page <= 0} onClick={() => onChange(page - 1)}>
          ← Prev
        </button>
        <span className="pager-info">
          Page {page + 1} of {totalPages}
        </span>
        <button className="btn btn-sm" disabled={page >= totalPages - 1} onClick={() => onChange(page + 1)}>
          Next →
        </button>
      </div>
    </div>
  );
}

/* ---------- Modal ---------- */
export function Modal({ title, onClose, children, wide }) {
  useEffect(() => {
    const onKey = (e) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);
  return (
    <div className="modal-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className={`modal ${wide ? "modal-wide" : ""}`} role="dialog" aria-modal="true" aria-label={title}>
        <div className="modal-head">
          <h2>{title}</h2>
          <button className="icon-btn" onClick={onClose} aria-label="Close">
            ×
          </button>
        </div>
        <div className="modal-body">{children}</div>
      </div>
    </div>
  );
}

/* ---------- Forms ---------- */
export function Field({ label, error, hint, children }) {
  return (
    <label className="field">
      <span className="field-label">{label}</span>
      {children}
      {hint && !error && <span className="field-hint">{hint}</span>}
      {error && <span className="field-error">{error}</span>}
    </label>
  );
}

// A small form helper: handles values, submit, server field errors.
export function useForm(initial) {
  const [values, setValues] = useState(initial);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);
  const set = (k) => (e) => {
    const v = e && e.target ? (e.target.type === "checkbox" ? e.target.checked : e.target.value) : e;
    setValues((s) => ({ ...s, [k]: v }));
  };
  const submit = (fn) => async (e) => {
    e?.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await fn(values);
    } catch (err) {
      setError(err);
    } finally {
      setSaving(false);
    }
  };
  return { values, setValues, set, submit, saving, error, setError, fe: (k) => error?.fieldErrors?.[k] };
}

export function FormError({ error }) {
  if (!error) return null;
  const hasFields = error.fieldErrors && Object.keys(error.fieldErrors).length > 0;
  return (
    <div className="alert alert-error">
      {hasFields ? "Please fix the highlighted fields." : error.message}
    </div>
  );
}

export function FormActions({ onCancel, saving, label = "Save" }) {
  return (
    <div className="form-actions">
      {onCancel && (
        <button type="button" className="btn" onClick={onCancel} disabled={saving}>
          Cancel
        </button>
      )}
      <button type="submit" className="btn btn-primary" disabled={saving}>
        {saving ? "Saving…" : label}
      </button>
    </div>
  );
}

/* ---------- Confirm button ---------- */
export function ConfirmButton({ children, message, onConfirm, className = "btn btn-sm", disabled }) {
  return (
    <button
      className={className}
      disabled={disabled}
      onClick={() => {
        if (window.confirm(message || "Are you sure?")) onConfirm();
      }}
    >
      {children}
    </button>
  );
}

export function StatCard({ label, value, hint, tone }) {
  return (
    <div className={`stat ${tone ? `stat-${tone}` : ""}`}>
      <div className="stat-label">{label}</div>
      <div className="stat-value">{value ?? "—"}</div>
      {hint && <div className="stat-hint">{hint}</div>}
    </div>
  );
}
