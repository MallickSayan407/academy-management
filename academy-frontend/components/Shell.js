"use client";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useAuth, ROLE_HOME } from "@/lib/auth";
import { Spinner, ToastProvider } from "./ui";

// Role-guarded layout with a responsive sidebar.
export default function Shell({ role, title, nav, children }) {
  const { user, loading, logout } = useAuth();
  const router = useRouter();
  const pathname = usePathname();
  const [open, setOpen] = useState(false);

  useEffect(() => {
    if (loading) return;
    if (!user) router.replace("/login");
    else if (user.passwordChangeRequired) router.replace("/change-password");
    else if (user.role !== role) router.replace(ROLE_HOME[user.role] || "/login");
  }, [user, loading, role, router]);

  useEffect(() => setOpen(false), [pathname]);

  if (loading || !user || user.role !== role || user.passwordChangeRequired) {
    return (
      <div className="center-screen">
        <Spinner label="Checking your session…" />
      </div>
    );
  }

  const isActive = (href) => (href === nav[0].href ? pathname === href : pathname.startsWith(href));

  return (
    <ToastProvider>
      <div className="shell">
        <aside className={`sidebar ${open ? "sidebar-open" : ""}`}>
          <div className="brand">
            <span className="brand-mark">A</span>
            <div>
              <div className="brand-name">Academy</div>
              <div className="brand-sub">{title}</div>
            </div>
          </div>
          <nav>
            {nav.map((n) => (
              <Link key={n.href} href={n.href} className={`nav-link ${isActive(n.href) ? "active" : ""}`}>
                <span className="nav-ico" aria-hidden>
                  {n.icon}
                </span>
                {n.label}
              </Link>
            ))}
          </nav>
          <div className="sidebar-foot">
            <div className="who">
              <div className="avatar">{user.loginId.slice(0, 1).toUpperCase()}</div>
              <div>
                <div className="who-name">{user.loginId}</div>
                <div className="who-role">{user.role}</div>
              </div>
            </div>
            <button className="btn btn-block" onClick={logout}>
              Sign out
            </button>
          </div>
        </aside>
        {open && <div className="scrim" onClick={() => setOpen(false)} />}
        <div className="main">
          <header className="topbar">
            <button className="icon-btn menu-btn" onClick={() => setOpen(true)} aria-label="Open menu">
              ☰
            </button>
            <span className="topbar-title">{title}</span>
          </header>
          <main className="content">{children}</main>
        </div>
      </div>
    </ToastProvider>
  );
}
