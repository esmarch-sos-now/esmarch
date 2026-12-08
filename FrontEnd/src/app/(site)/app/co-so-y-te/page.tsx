import { Suspense } from "react";
import { Phone } from "lucide-react";
import FacilitiesScreen from "@/components/site/facilities/facilities-screen";

// Shown until the client screen is ready: on a slow network the user can still call 115 right away.
function Loading() {
  return (
    <main className="mx-auto flex min-h-[60svh] w-full max-w-180 flex-col items-center justify-center gap-4 px-4 py-10 text-center">
      <p className="text-base text-muted-foreground" role="status">Đang tìm cơ sở y tế…</p>
      <a
        href="tel:115"
        className="inline-flex items-center gap-2 rounded-full bg-brand px-5.5 py-3 text-base font-bold text-white no-underline shadow-[0_10px_24px_rgba(218,54,26,.3)] hover:bg-brand-dark [&_svg]:size-4.5"
      >
        <Phone aria-hidden="true" /> Gọi 115
      </a>
    </main>
  );
}

export default function Page() {
  // useSearchParams (the ?sos=1 flag) needs a Suspense boundary for static prerendering.
  return (
    <Suspense fallback={<Loading />}>
      <FacilitiesScreen />
    </Suspense>
  );
}
