"use client";
import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { useAuth, ROLE_HOME } from "@/lib/auth";
import { Spinner } from "@/components/ui";

export default function Home() {
  const { user, loading } = useAuth();
  const router = useRouter();
  useEffect(() => {
    if (loading) return;
    if (!user) router.replace("/login");
    else if (user.passwordChangeRequired) router.replace("/change-password");
    else router.replace(ROLE_HOME[user.role] || "/login");
  }, [user, loading, router]);
  return (
    <div className="center-screen">
      <Spinner />
    </div>
  );
}
