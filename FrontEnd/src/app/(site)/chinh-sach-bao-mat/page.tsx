import type { Metadata } from "next";
import Link from "next/link";
import AppNav from "@/components/site/app-nav";
import Footer from "@/components/site/landing/Footer";
import { Page } from "@/components/site/primitives";
import {
  PRIVACY_CONTACT_EMAIL,
  PRIVACY_EFFECTIVE_DATE,
  privacyCopy as copy,
  privacySections,
  type PrivacyBlock,
  type PrivacyItem,
} from "@/content/privacy";

export const metadata: Metadata = {
  title: "Chính sách bảo mật – SOS NOW",
  description:
    "SOS NOW thu thập, sử dụng, chia sẻ và bảo vệ dữ liệu cá nhân như thế nào trên trang web và ứng dụng Android, Wear OS, iOS.",
};

/** 2026-12-08 -> 08/12/2026 (fixed format, no locale or time zone involved). */
const effectiveDate = PRIVACY_EFFECTIVE_DATE.split("-").reverse().join("/");

function Item({ item }: { item: PrivacyItem }) {
  if (typeof item === "string") return <li>{item}</li>;
  return (
    <li>
      <strong className="font-semibold text-ink">{item.term}:</strong> {item.text}
    </li>
  );
}

function Block({ block }: { block: PrivacyBlock }) {
  if (typeof block === "string") return <p>{block}</p>;
  return (
    <ul className="grid list-disc gap-2 pl-5 marker:text-brand">
      {block.map((item, index) => (
        <Item key={index} item={item} />
      ))}
    </ul>
  );
}

// Public legal page (Google Play / App Store privacy policy URL): readable column, no sign-in needed.
export default function PrivacyPolicy() {
  return (
    <Page>
      <AppNav bar={false} />
      <main className="mx-auto w-full max-w-3xl px-4 pt-10 pb-16 text-base leading-7 text-ink">
        <header className="grid gap-3 border-b border-line pb-6">
          <h1 className="text-3xl leading-tight font-black text-ink xs:text-4xl">{copy.title}</h1>
          <p className="text-gray">{copy.lede}</p>
          <p className="text-sm text-gray">
            {copy.effective} <time dateTime={PRIVACY_EFFECTIVE_DATE} className="font-semibold text-ink">{effectiveDate}</time>
          </p>
        </header>

        <section aria-labelledby="tom-tat" className="mt-8 rounded-2xl bg-brand-soft p-5">
          <h2 id="tom-tat" className="text-lg font-bold text-brand-dark">{copy.summaryTitle}</h2>
          <ul className="mt-3 grid list-disc gap-2 pl-5 marker:text-brand">
            {copy.summary.map((line) => (
              <li key={line}>{line}</li>
            ))}
          </ul>
        </section>

        <nav aria-labelledby="muc-luc" className="mt-8">
          <h2 id="muc-luc" className="text-lg font-bold">{copy.tocTitle}</h2>
          <ol className="mt-3 grid gap-1.5 sm:grid-cols-2">
            {privacySections.map((section) => (
              <li key={section.id}>
                <a className="text-sm text-gray underline-offset-4 hover:text-brand hover:underline" href={`#${section.id}`}>
                  {section.title}
                </a>
              </li>
            ))}
          </ol>
        </nav>

        {privacySections.map((section) => (
          <section key={section.id} id={section.id} aria-labelledby={`${section.id}-title`} className="mt-10 scroll-mt-6">
            <h2 id={`${section.id}-title`} className="text-xl leading-snug font-bold text-ink xs:text-2xl">
              {section.title}
            </h2>
            <div className="mt-3 grid gap-3 text-[#3d3d3d]">
              {section.body.map((block, index) => (
                <Block key={index} block={block} />
              ))}
            </div>
          </section>
        ))}

        <div className="mt-10 grid gap-2 rounded-2xl border border-line p-5">
          <p>
            {copy.contactLead}{" "}
            <a className="font-semibold break-all text-brand underline underline-offset-4" href={`mailto:${PRIVACY_CONTACT_EMAIL}`}>
              {PRIVACY_CONTACT_EMAIL}
            </a>
            .
          </p>
          <p className="text-sm text-gray">
            {copy.emergency}{" "}
            <a className="font-bold text-brand" href="tel:115">115</a>.
          </p>
        </div>

        <p className="mt-8 text-sm">
          <Link className="text-gray underline underline-offset-4 hover:text-brand" href="/">{copy.backHome}</Link>
        </p>
      </main>
      <Footer />
    </Page>
  );
}
