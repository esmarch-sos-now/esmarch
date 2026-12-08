import type { Metadata, Viewport } from "next";
import type { ReactNode } from "react";
import { inter } from "@/components/site/landing/inter";
import { SITE_URL } from "./site-url";
import "./globals.css";

// Inter is the only font: font-sans, font-heading, font-display and font-number all point to --font-inter (globals.css).

const title = "SOS NOW — ESMARCH";
const description = "Hướng dẫn sơ cứu bằng giọng nói, gọi nhanh 115 và tìm cơ sở y tế gần nhất.";

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title,
  description,
  applicationName: "SOS NOW",
  alternates: { canonical: "./" },
  openGraph: {
    type: "website",
    locale: "vi_VN",
    siteName: "SOS NOW",
    title,
    description,
    url: "./",
    images: [{ url: "/site/hero/phone.webp", alt: "Màn hình SOS của ứng dụng SOS NOW" }],
  },
  twitter: { card: "summary_large_image", title, description, images: ["/site/hero/phone.webp"] },
  icons: { icon: "/favicon.svg" },
};

// Brand red (--color-brand in globals.css).
export const viewport: Viewport = { themeColor: "#da361a" };

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="vi" className={inter.variable} data-scroll-behavior="smooth" suppressHydrationWarning>
      <body>{children}</body>
    </html>
  );
}
