// Thin fetch wrapper for the Spring Boot API.
//  - same-origin requests (Next.js proxies /api/* to the backend)
//  - session cookie (JSESSIONID) is sent automatically
//  - CSRF: the backend keeps the token in the HTTP session and expects it in
//    the X-CSRF-TOKEN header on every non-GET request. The session (and thus
//    the token) is REPLACED on login, so the token is re-fetched afterwards.

export class ApiError extends Error {
  constructor(status, message, data) {
    super(message);
    this.status = status;
    this.data = data;
    // field-level validation errors: { fieldName: "message" }
    this.fieldErrors = (data && typeof data === "object" && data.errors) || null;
  }
}

let csrfToken = null;

export async function refreshCsrf() {
  const res = await fetch("/api/auth/csrf", {
    credentials: "same-origin",
    cache: "no-store",
  });
  if (!res.ok) throw new ApiError(res.status, "Could not obtain CSRF token");
  const data = await res.json();
  csrfToken = data.token;
  return csrfToken;
}

export function clearCsrf() {
  csrfToken = null;
}

function buildUrl(path, query) {
  if (!query) return path;
  const params = new URLSearchParams();
  Object.entries(query).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== "") params.append(k, String(v));
  });
  const qs = params.toString();
  return qs ? `${path}?${qs}` : path;
}

async function parseBody(res) {
  if (res.status === 204) return null;
  const type = res.headers.get("content-type") || "";
  if (type.includes("application/json")) {
    try {
      return await res.json();
    } catch {
      return null;
    }
  }
  const text = await res.text();
  return text || null;
}

function messageFrom(status, data) {
  if (data && typeof data === "object") {
    if (data.errors && typeof data.errors === "object") {
      const first = Object.values(data.errors)[0];
      if (first) return String(first);
    }
    if (data.message) return String(data.message);
    if (data.error) return String(data.error);
  }
  if (status === 401) return "Your session has expired. Please log in again.";
  if (status === 403) return "You do not have permission to do that.";
  if (status === 404) return "Not found.";
  if (status >= 500) return "Server error. Please try again.";
  return "Request failed.";
}

async function send(path, { method, body, query }) {
  const mutating = method !== "GET" && method !== "HEAD";
  if (mutating && !csrfToken) await refreshCsrf();

  const headers = { Accept: "application/json" };
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (mutating && csrfToken) headers["X-CSRF-TOKEN"] = csrfToken;

  return fetch(buildUrl(path, query), {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
    credentials: "same-origin",
    cache: "no-store",
  });
}

export async function api(path, { method = "GET", body, query } = {}) {
  let res = await send(path, { method, body, query });

  // A 403 on a write can mean the CSRF token is stale: refresh once and retry.
  if (res.status === 403 && method !== "GET") {
    await refreshCsrf();
    res = await send(path, { method, body, query });
  }

  const data = await parseBody(res);

  if (!res.ok) {
    if (res.status === 401 && typeof window !== "undefined") {
      window.dispatchEvent(new Event("auth:expired"));
    }
    throw new ApiError(res.status, messageFrom(res.status, data), data);
  }
  return data;
}

export const get = (path, query) => api(path, { query });
export const post = (path, body, query) => api(path, { method: "POST", body, query });
export const put = (path, body) => api(path, { method: "PUT", body });
export const patch = (path, body, query) => api(path, { method: "PATCH", body, query });
export const del = (path) => api(path, { method: "DELETE" });

// Normalises Spring's Page (number) and the custom PageResponseDTO (page).
export function normalizePage(p) {
  if (!p) return { content: [], page: 0, totalPages: 0, totalElements: 0 };
  return {
    content: p.content || [],
    page: p.page ?? p.number ?? 0,
    totalPages: p.totalPages ?? 0,
    totalElements: p.totalElements ?? 0,
  };
}
