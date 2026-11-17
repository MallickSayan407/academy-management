"use client";
import Shell from "@/components/Shell";

const nav = [
  { href: "/admin", label: "Dashboard", icon: "▦" },
  { href: "/admin/departments", label: "Departments", icon: "🏛" },
  { href: "/admin/academic", label: "Sessions & Semesters", icon: "📅" },
  { href: "/admin/subjects", label: "Subjects", icon: "📚" },
  { href: "/admin/teachers", label: "Teachers", icon: "👩‍🏫" },
  { href: "/admin/students", label: "Students", icon: "🎓" },
  { href: "/admin/groups", label: "Academic Groups", icon: "👥" },
  { href: "/admin/enrollments", label: "Enrollments", icon: "📝" },
  { href: "/admin/accounts", label: "User Accounts", icon: "🔑" },
  { href: "/admin/attendance", label: "Attendance", icon: "✅" },
  { href: "/admin/assignments", label: "Assignments", icon: "📄" },
  { href: "/admin/leave", label: "Leave Requests", icon: "🌴" },
  { href: "/admin/face", label: "My Face Attendance", icon: "🙂" },
  { href: "/change-password", label: "Change Password", icon: "🔒" },
];

export default function AdminLayout({ children }) {
  return (
    <Shell role="ADMIN" title="Administrator" nav={nav}>
      {children}
    </Shell>
  );
}
