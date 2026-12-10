import type { NextConfig } from "next";

// Supabase project origin (auth, realtime over wss, Storage uploads and media). Falls back to any Supabase project.
const supabase = process.env.NEXT_PUBLIC_SUPABASE_URL?.replace(/\/+$/, "") || "https://*.supabase.co";
const supabaseWs = supabase.replace(/^http/, "ws");
const isDev = process.env.NODE_ENV !== "production";

// Report-only for now: violations show up in the browser console without blocking anything. Enforce it (rename the
// header to Content-Security-Policy) once production has run clean for a while.
// Origins: Mapbox GL (styles, tiles, events, directions; blob workers), Supabase, the YouTube player for courses,
// MediaPipe for the stroke practice (wasm from jsDelivr, models from Google Storage) and Google Fonts used by the
// standalone 3D guide pages. The voice assistant's WebRTC media is not governed by CSP; its signalling goes through
// /backend. Next.js inlines bootstrap scripts, hence 'unsafe-inline' until nonces are introduced.
const csp = [
  "default-src 'self'",
  `script-src 'self' 'unsafe-inline' 'wasm-unsafe-eval'${isDev ? " 'unsafe-eval'" : ""} https://www.youtube.com https://s.ytimg.com https://cdn.jsdelivr.net`,
  "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com",
  "font-src 'self' data: https://fonts.gstatic.com",
  `img-src 'self' data: blob: https://i.ytimg.com https://api.mapbox.com https://*.tiles.mapbox.com ${supabase}`,
  `media-src 'self' blob: ${supabase}`,
  `connect-src 'self' ${supabase} ${supabaseWs} https://api.mapbox.com https://*.tiles.mapbox.com https://events.mapbox.com https://cdn.jsdelivr.net https://storage.googleapis.com${isDev ? " ws:" : ""}`,
  "worker-src 'self' blob:",
  "child-src 'self' blob:",
  "frame-src 'self' https://www.youtube-nocookie.com https://www.youtube.com",
  "frame-ancestors 'self'",
  "object-src 'none'",
  "base-uri 'self'",
  "form-action 'self'",
].join("; ");

const securityHeaders = [
  // SAMEORIGIN, not DENY: the app embeds its own /guides/*.html 3D pages in a sandboxed iframe.
  { key: "X-Frame-Options", value: "SAMEORIGIN" },
  { key: "X-Content-Type-Options", value: "nosniff" },
  { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
  // Camera (stroke practice, incident photos), microphone (voice assistant, voice notes), geolocation (SOS, helpers).
  { key: "Permissions-Policy", value: "camera=(self), microphone=(self), geolocation=(self)" },
  { key: "Content-Security-Policy-Report-Only", value: csp },
];

const nextConfig: NextConfig = {
  // Dev server reached through a quick tunnel (cloudflared) for outside testers.
  allowedDevOrigins: ["*.trycloudflare.com"],
  reactCompiler: true,
  // The proxy buffers request bodies (default 10 MB). Only the local-dev video fallback (no Supabase Storage) posts up
  // to 25 MB through it; with Storage the browser uploads the video straight to the bucket.
  experimental: { proxyClientMaxBodySize: "30mb" },
  // Browser -> /backend/api/... -> FastAPI /api/... is done in src/proxy.ts, which also adds the session's bearer token.
  async redirects() {
    return [{ source: "/app", destination: "/app/sos", permanent: false }];
  },
  async headers() {
    return [{ source: "/:path*", headers: securityHeaders }];
  },
};

export default nextConfig;
