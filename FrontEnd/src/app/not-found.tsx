import type { Metadata } from "next";
import Link from "next/link";
import { Phone } from "lucide-react";
import Logo from "@/components/site/landing/Logo";
import { Page } from "@/components/site/primitives";

export const metadata: Metadata = { title: "Không tìm thấy trang – SOS NOW", robots: { index: false } };

// Site-wide 404. Emergency help (call 115, open SOS) stays one tap away even on a broken link.
export default function NotFound() {
  return (
    <Page className="flex flex-col">
      <header className="mx-auto w-full max-w-7xl px-4 py-4">
        <Logo />
      </header>
      <main className="mx-auto flex w-full max-w-140 flex-1 flex-col items-center justify-center px-4 pb-16 text-center">
        <p className="text-sm font-bold tracking-[.08em] text-brand uppercase">Lỗi 404</p>
        <h1 className="mt-2 text-[clamp(28px,4vw,40px)] leading-[1.15] font-black tracking-[-.01em] text-ink">Không tìm thấy trang</h1>
        <p className="mt-3 text-base leading-[1.6] text-muted-foreground">
          Đường dẫn có thể đã thay đổi hoặc không còn tồn tại. Nếu đang có người gặp nguy hiểm, hãy gọi ngay 115.
        </p>
        <a
          href="tel:115"
          className="mt-7 inline-flex items-center gap-2.5 rounded-full bg-brand px-7 py-3.5 text-lg font-black text-white no-underline shadow-[0_12px_28px_rgba(218,54,26,.35)] transition-colors hover:bg-brand-dark focus-visible:outline-4 focus-visible:outline-offset-4 focus-visible:outline-brand-yellow [&_svg]:size-5"
        >
          <Phone aria-hidden="true" /> Gọi 115
        </a>
        <div className="mt-5 flex flex-wrap justify-center gap-3">
          <Link href="/app/sos" className="rounded-full border border-brand px-5 py-2.5 text-[15px] font-bold text-brand no-underline hover:bg-brand-soft">
            Mở nút SOS
          </Link>
          <Link href="/" className="rounded-full border border-line px-5 py-2.5 text-[15px] font-bold text-ink no-underline hover:bg-black/5">
            Về trang chủ
          </Link>
        </div>
      </main>
    </Page>
  );
}
