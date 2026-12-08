import type { MetadataRoute } from "next";

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "SOS NOW",
    short_name: "SOS NOW",
    description: "Hướng dẫn sơ cứu bằng giọng nói, gọi nhanh 115 và tìm cơ sở y tế gần nhất.",
    lang: "vi",
    start_url: "/app/sos",
    scope: "/",
    display: "standalone",
    // Brand red (--color-brand in globals.css).
    theme_color: "#da361a",
    background_color: "#ffffff",
    icons: [
      { src: "/favicon.svg", sizes: "any", type: "image/svg+xml" },
      { src: "/favicon.ico", sizes: "48x48 32x32 16x16", type: "image/x-icon" },
    ],
  };
}
