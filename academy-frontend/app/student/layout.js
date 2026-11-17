"use client";
import Shell from "@/components/Shell";

const nav = [
  { href: "/student", label: "Dashboard", icon: "▦" },
  { href: "/student/attendance", label: "My Attendance", icon: "✅" },
  { href: "/student/assignments", label: "Assignments", icon: "📄" },
  { href: "/student/subjects", label: "My Subjects", icon: "📚" },
  { href: "/student/leave", label: "Leave Requests", icon: "🌴" },
  { href: "/student/profile", label: "My Profile", icon: "👤" },
  { href: "/change-password", label: "Change Password", icon: "🔒" },
];

export default function StudentLayout({ children }) {
  return (
    <Shell role="STUDENT" title="Student" nav={nav}>
      {children}
    </Shell>
  );
}
