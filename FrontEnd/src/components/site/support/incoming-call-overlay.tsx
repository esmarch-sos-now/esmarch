"use client";

import { useEffect, useRef, useState } from "react";
import { HandHeart, ImageIcon, Loader2, MapPin, Siren, Video, X } from "lucide-react";
import { AlertDialog as AlertDialogPrimitive, Dialog as DialogPrimitive } from "radix-ui";
import type { SceneMedia } from "@/components/site/support/use-scene-media";
import { AlertDialog, AlertDialogPortal } from "@/components/ui/alert-dialog";
import { Dialog, DialogPortal } from "@/components/ui/dialog";
import { supportCopy } from "@/content/app";
import { responderMessages } from "@/content/support-messages";
import { distanceBeforeAccepting, type ResponderRequest } from "@/lib/support/protocol";

const formatClock = (seconds: number) => `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;

/**
 * Full-screen "incoming urgent call" for a supporter: who needs help, where, what happened, the scene photos, how long
 * is left to answer, and two big buttons. Shown for the newest open request; `others` counts the requests behind it.
 * `photos` are the scene photos (fetched with the account's token, see use-scene-media) and `video` a playable URL; a
 * file that fails to load is hidden and a note explains it. Built on the Radix AlertDialog: focus stays inside and the
 * page behind does not scroll.
 */
export default function IncomingCallOverlay({
  offer,
  photos = [],
  video,
  others = 0,
  error = "",
  accepting = false,
  onAccept,
  onDecline,
}: {
  offer: ResponderRequest;
  photos?: SceneMedia[];
  /** URL of the requester's video, when there is one. */
  video?: string;
  others?: number;
  /** A failed accept/decline must be visible here: this screen covers the page that would show it. */
  error?: string;
  /** An accept is on its way: the button is disabled so a double tap sends one request. */
  accepting?: boolean;
  onAccept: () => void;
  onDecline: () => void;
}) {
  const [secondsLeft, setSecondsLeft] = useState<number | null>(null);
  const [failed, setFailed] = useState<string[]>([]);
  const [videoFailed, setVideoFailed] = useState(false);
  const [enlarged, setEnlarged] = useState<string | null>(null);
  const acceptButton = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    const expires = new Date(offer.expiresAt).getTime();
    const tick = () => setSecondsLeft(Math.max(0, Math.round((expires - Date.now()) / 1000)));
    tick();
    const timer = setInterval(tick, 1000);
    return () => clearInterval(timer);
  }, [offer.expiresAt]);

  // The supporter's first reach is the "accept" button (also when a newer offer replaces this one).
  useEffect(() => acceptButton.current?.focus(), [offer.id]);

  const where = distanceBeforeAccepting(offer) ?? supportCopy.responder.placeAfterAccepting;
  // A photo that failed to fetch, or whose blob failed to decode, is left out.
  const shown = photos.filter((photo) => photo.status === "loading" || (photo.status === "ready" && !failed.includes(photo.url)));
  const photosHidden = photos.length > 0 && shown.length === 0;

  return (
    // Always open while mounted: the screen answers only to its two buttons, so Escape and outside clicks do nothing.
    <AlertDialog open>
      <AlertDialogPortal>
        <AlertDialogPrimitive.Content
          aria-describedby={undefined}
          onOpenAutoFocus={(event) => {
            event.preventDefault();
            acceptButton.current?.focus();
          }}
          onEscapeKeyDown={(event) => event.preventDefault()}
          className="fixed inset-0 z-[100] flex animate-step-rise flex-col items-center overflow-y-auto bg-[radial-gradient(120%_80%_at_50%_0%,#7a1d0e_0%,#2b0d08_55%,#140504_100%)] px-5 pt-[max(1.25rem,env(safe-area-inset-top))] pb-[max(1.25rem,env(safe-area-inset-bottom))] text-white outline-none"
        >
          <div className="my-auto flex w-full max-w-md flex-col gap-5 lg:max-w-4xl">
            <div className="grid items-center gap-5 lg:grid-cols-2 lg:gap-10">
              <div className="flex flex-col items-center gap-3.5 text-center">
                <p className="inline-flex items-center gap-2 text-xs font-bold tracking-[.18em] text-white/80 uppercase">
                  <span className="size-2 animate-pulse rounded-full bg-[#ff6a4d] motion-reduce:animate-none" /> Cuộc gọi khẩn cấp
                </p>

                <span className="relative grid size-24 place-items-center" aria-hidden="true">
                  <span className="absolute inset-0 animate-sos-wave rounded-full bg-[rgba(255,106,77,.35)] motion-reduce:animate-none motion-reduce:opacity-50" />
                  <span className="absolute inset-0 animate-sos-wave rounded-full bg-[rgba(255,106,77,.35)] [animation-delay:.85s] motion-reduce:animate-none motion-reduce:opacity-50" />
                  <span className="relative grid size-18 place-items-center rounded-full bg-brand shadow-[0_0_0_5px_rgba(255,255,255,.12)]">
                    <Siren className="size-8" strokeWidth={2.2} />
                  </span>
                </span>

                <div>
                  <p className="text-sm font-semibold text-white/70">Có người cần trợ giúp</p>
                  <AlertDialogPrimitive.Title asChild>
                    <h1 className="mt-0.5 text-[clamp(30px,5svh,40px)] leading-tight font-black">{offer.situation ?? "Người cần trợ giúp"}</h1>
                  </AlertDialogPrimitive.Title>
                </div>

                <div className="flex flex-wrap items-center justify-center gap-x-5 gap-y-1.5 text-sm font-semibold text-white/90">
                  <span className="inline-flex items-center gap-1.5">
                    <MapPin aria-hidden="true" className="size-4" /> {where}
                  </span>
                  {offer.photoCount > 0 && (
                    <span className="inline-flex items-center gap-1.5">
                      <ImageIcon aria-hidden="true" className="size-4" /> {offer.photoCount} ảnh
                    </span>
                  )}
                  {offer.hasVideo && (
                    <span className="inline-flex items-center gap-1.5">
                      <Video aria-hidden="true" className="size-4" /> 1 video
                    </span>
                  )}
                </div>

                {secondsLeft !== null && (
                  <p className="text-sm text-white/70" role="timer">
                    {secondsLeft > 0 ? (
                      <>Còn <strong className="text-base text-white tabular-nums">{formatClock(secondsLeft)}</strong> để nhận yêu cầu</>
                    ) : (
                      "Yêu cầu sắp hết hạn"
                    )}
                  </p>
                )}
                {others > 0 && <p className="text-xs font-semibold text-white/60">+{others} yêu cầu khác đang chờ</p>}
              </div>

              <div className="grid gap-3.5">
                {offer.description && (
                  <blockquote className="border-l-2 border-white/30 pl-4 text-left text-[15px] leading-snug text-white/95">
                    <span className="mb-1 block text-xs font-bold tracking-wide text-white/60 uppercase">Mô tả từ người cần giúp</span>
                    {offer.description}
                  </blockquote>
                )}

                {shown.length > 0 && (
                  <div>
                    <p className="mb-2 text-xs font-bold tracking-wide text-white/60 uppercase">Ảnh hiện trường</p>
                    <ul className="grid grid-cols-3 gap-2.5">
                      {shown.map((photo, index) => (
                        <li key={photo.status === "ready" ? photo.url : `loading-${index}`} className="aspect-square overflow-hidden rounded-xl bg-white/10">
                          {photo.status === "ready" ? (
                            <button
                              type="button"
                              onClick={() => setEnlarged(photo.url)}
                              aria-label={`Xem ảnh hiện trường ${index + 1}`}
                              className="size-full cursor-zoom-in focus-visible:ring-4 focus-visible:ring-white/60 focus-visible:outline-none"
                            >
                              <img
                                src={photo.url}
                                alt={`Ảnh hiện trường ${index + 1}`}
                                onError={() => setFailed((current) => [...current, photo.url])}
                                className="size-full object-cover"
                              />
                            </button>
                          ) : (
                            <span className="grid size-full place-items-center text-white/70" role="status" aria-label={responderMessages.photoLoading}>
                              <Loader2 aria-hidden="true" className="size-5 animate-spin motion-reduce:animate-none" />
                            </span>
                          )}
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
                {photosHidden && <p className="text-sm text-white/75">Chưa tải được ảnh hiện trường. Ảnh sẽ hiện sau khi bạn nhận hỗ trợ.</p>}

                {video && !videoFailed && (
                  <div>
                    <p className="mb-2 text-xs font-bold tracking-wide text-white/60 uppercase">Video hiện trường</p>
                    <video src={video} controls playsInline preload="metadata" onError={() => setVideoFailed(true)} className="max-h-56 w-full rounded-xl bg-black/40" />
                  </div>
                )}
              </div>
            </div>

            {error && (
              <p className="mx-auto mt-6 max-w-md text-center text-sm font-semibold text-[#ffb4a6]" role="alert">
                {error}
              </p>
            )}

            <div className="mx-auto mt-8 flex w-full max-w-md items-start justify-around">
              <button
                type="button"
                onClick={onDecline}
                className="group flex cursor-pointer flex-col items-center gap-2 text-sm font-bold focus-visible:outline-none"
              >
                <span className="grid size-16 place-items-center rounded-full border-2 border-white/40 transition-colors group-hover:bg-white/15 group-focus-visible:ring-4 group-focus-visible:ring-white/40">
                  <X aria-hidden="true" className="size-7" />
                </span>
                Bỏ qua
              </button>
              <button
                ref={acceptButton}
                type="button"
                onClick={onAccept}
                disabled={accepting}
                aria-busy={accepting}
                className="group flex cursor-pointer flex-col items-center gap-2 text-sm font-black focus-visible:outline-none disabled:cursor-wait disabled:opacity-80"
              >
                <span className="grid size-16 place-items-center rounded-full bg-[#1e9e4a] transition-colors group-hover:bg-[#23b254] group-focus-visible:ring-4 group-focus-visible:ring-white/60">
                  {accepting ? (
                    <Loader2 aria-hidden="true" className="size-7 animate-spin motion-reduce:animate-none" />
                  ) : (
                    <HandHeart aria-hidden="true" className="size-7" />
                  )}
                </span>
                {accepting ? responderMessages.accepting : "Nhận hỗ trợ"}
              </button>
            </div>
          </div>

          {/* The enlarged photo is a nested Radix dialog: it takes the focus and Escape closes it first. */}
          <Dialog open={enlarged !== null} onOpenChange={(open) => !open && setEnlarged(null)}>
            <DialogPortal>
              <DialogPrimitive.Content
                aria-describedby={undefined}
                onCloseAutoFocus={(event) => {
                  event.preventDefault();
                  acceptButton.current?.focus();
                }}
                onClick={() => setEnlarged(null)}
                className="fixed inset-0 z-[110] grid place-items-center bg-black/85 p-4 outline-none"
              >
                <DialogPrimitive.Title className="sr-only">Ảnh hiện trường</DialogPrimitive.Title>
                {enlarged && <img src={enlarged} alt="Ảnh hiện trường phóng to" className="max-h-full max-w-full rounded-xl object-contain" />}
                <DialogPrimitive.Close
                  aria-label="Đóng ảnh"
                  className="absolute top-4 right-4 grid size-11 cursor-pointer place-items-center rounded-full bg-white/15 text-white hover:bg-white/25"
                >
                  <X aria-hidden="true" className="size-6" />
                </DialogPrimitive.Close>
              </DialogPrimitive.Content>
            </DialogPortal>
          </Dialog>
        </AlertDialogPrimitive.Content>
      </AlertDialogPortal>
    </AlertDialog>
  );
}
