import "./globals.css";
import { AuthProvider } from "@/lib/auth";

export const metadata = {
  title: "Academy Management",
  description: "Academy management portal for administrators, teachers and students",
};

export default function RootLayout({ children }) {
  return (
    <html lang="en">
      <body>
        <AuthProvider>{children}</AuthProvider>
      </body>
    </html>
  );
}
