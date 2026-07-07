import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  /* §7.8 — Security headers applied to every response.
     These are defense-in-depth controls; the backend gateway
     should duplicate them, but setting them here ensures the
     Next.js frontend layer never serves a response without them. */
  async headers() {
    return [
      {
        source: "/(.*)",
        headers: [
          {
            key: "Strict-Transport-Security",
            value: "max-age=31536000; includeSubDomains",
          },
          {
            key: "X-Content-Type-Options",
            value: "nosniff",
          },
          {
            key: "X-Frame-Options",
            value: "DENY",
          },
          {
            key: "Referrer-Policy",
            value: "strict-origin-when-cross-origin",
          },
          {
            key: "Permissions-Policy",
            value: "camera=(), microphone=(), geolocation=(self)",
          },
          {
            key: "Content-Security-Policy",
            value: [
              "default-src 'self'",
              "script-src 'self' 'unsafe-inline' 'unsafe-eval' https://checkout.razorpay.com https://maps.googleapis.com",
              "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com",
              "font-src 'self' https://fonts.gstatic.com",
              "img-src 'self' data: blob: https://*.amazonaws.com https://*.r2.dev",
              "media-src 'self' blob: https://*.amazonaws.com https://*.r2.dev",
              "connect-src 'self' https://api.spacebookindia.com https://lumberjack-cx.razorpay.com",
              "frame-src https://api.razorpay.com https://checkout.razorpay.com",
            ].join("; "),
          },
        ],
      },
    ];
  },
};

export default nextConfig;
