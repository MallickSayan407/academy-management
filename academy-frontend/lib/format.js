export const fmtDate = (d) => {
  if (!d) return "—";
  const dt = new Date(d.length === 10 ? `${d}T00:00:00` : d);
  return isNaN(dt) ? d : dt.toLocaleDateString(undefined, { day: "2-digit", month: "short", year: "numeric" });
};

export const fmtDateTime = (d) => {
  if (!d) return "—";
  const dt = new Date(d);
  return isNaN(dt)
    ? d
    : dt.toLocaleString(undefined, { day: "2-digit", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" });
};

export const fmtTime = (d) => {
  if (!d) return "—";
  const dt = new Date(d);
  return isNaN(dt) ? d : dt.toLocaleTimeString(undefined, { hour: "2-digit", minute: "2-digit" });
};

// value for <input type="date">
export const todayISO = () => {
  const d = new Date();
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
  return d.toISOString().slice(0, 10);
};

// Backend expects LocalDateTime without zone: "2026-11-20T17:00"
export const toLocalDateTime = (v) => (v && v.length === 16 ? `${v}:00` : v);
export const fromLocalDateTime = (v) => (v ? v.slice(0, 16) : "");

export const groupLabel = (g) =>
  g ? `${g.departmentCode || g.departmentName} · ${g.semesterName || `Sem ${g.semesterNumber}`}` : "—";
