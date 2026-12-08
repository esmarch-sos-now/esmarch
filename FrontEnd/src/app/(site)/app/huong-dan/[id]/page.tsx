import type { Metadata } from "next";
import { notFound } from "next/navigation";
import Guide3D from "@/components/site/guide-3d";
import { guides3d } from "@/content/guides3d";

export const dynamicParams = false;

export function generateStaticParams() {
  return guides3d.map((guide) => ({ id: guide.id }));
}

export async function generateMetadata({ params }: PageProps<"/app/huong-dan/[id]">): Promise<Metadata> {
  const { id } = await params;
  const guide = guides3d.find((item) => item.id === id);
  if (!guide) return {};
  return {
    title: `${guide.title} – SOS NOW`,
    description: `${guide.title}. Hướng dẫn 3D có giọng đọc từng bước, dùng khi: ${guide.hint.toLowerCase()}.`,
  };
}

export default async function Page({ params }: PageProps<"/app/huong-dan/[id]">) {
  const { id } = await params;
  const guide = guides3d.find((item) => item.id === id);
  if (!guide) notFound();
  return <Guide3D title={guide.title} file={guide.file} />;
}
