/** @type {import('next').NextConfig} */
// All /api/* calls are proxied to the Spring Boot backend, so the browser only
// ever talks to ONE origin. That means: no CORS configuration is needed on the
// backend, and the JSESSIONID session cookie + CSRF token work out of the box.
const BACKEND_URL = process.env.BACKEND_URL || "http://localhost:8080";

const nextConfig = {
  reactStrictMode: true,
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${BACKEND_URL}/api/:path*` }];
  },
};

module.exports = nextConfig;
