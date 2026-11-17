"use client";
import Shell from "@/components/Shell";

const nav = [
  { href: "/teacher", label: "Dashboard", icon: "▦" },
  { href: "/teacher/class", label: "My Class", icon: "👥" },
  { href: "/teacher/attendance", label: "Student Attendance", icon: "✅" },
  { href: "/teacher/assignments", label: "Assignments", icon: "📄" },
  { href: "/teacher/leave", label: "Leave Requests", icon: "🌴" },
  { href: "/teacher/subjects", label: "My Subjects", icon: "📚" },
  { href: "/teacher/face", label: "My Face Attendance", icon: "🙂" },
  { href: "/change-password", label: "Change Password", icon: "🔒" },
];

export default function TeacherLayout({ children }) {
  return (
    <Shell role="TEACHER" title="Teacher" nav={nav}>
      {children}
    </Shell>
  );
}
