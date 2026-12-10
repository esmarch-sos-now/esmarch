import type { MetadataRoute } from "next";
import { appPages } from "@/content/app";
import { guides3d } from "@/content/guides3d";
import { SITE_URL } from "./site-url";

// Public pages only: the admin area, the account page and the sign-in forms stay out.
export default function sitemap(): MetadataRoute.Sitemap {
  const paths = ["/", ...appPages.map((page) => page.path), ...guides3d.map((guide) => guide.path)];
  return [...new Set(paths)].map((path) => ({
    url: `${SITE_URL}${path === "/" ? "" : path}`,
    changeFrequency: "monthly",
    priority: path === "/" ? 1 : path === "/app/sos" ? 0.9 : 0.7,
  }));
}
