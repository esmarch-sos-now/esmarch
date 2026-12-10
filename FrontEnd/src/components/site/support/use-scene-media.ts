"use client";

import { useEffect, useState } from "react";
import useSWR from "swr";
import { useAuthFetch } from "@/hooks/use-auth";

// Scene photos and the dev video stream are served by the backend only with the account's bearer token (the /backend
// proxy forwards no cookies), so a plain <img src>/<video src> always gets 401. These hooks fetch the bytes with
// authFetch and hand out short-lived blob: URLs, revoked when the paths change or the component unmounts.

export type SceneMedia = { status: "loading" } | { status: "ready"; url: string } | { status: "failed" };

const LOADING: SceneMedia = { status: "loading" };
const NO_PATHS: readonly string[] = [];

/** API path (for authFetch) of one scene photo. */
export const scenePhotoPath = (requestId: string, index: number) => `/api/support/me/requests/${requestId}/photos/${index}`;

/** The API paths of a request's scene photos. */
export const scenePhotoPaths = (requestId: string, count: number) =>
  Array.from({ length: count }, (_, index) => scenePhotoPath(requestId, index));

/** Fetches each path with the account's token and returns one state per path, in the same order. */
export function useAuthedObjectUrls(paths: readonly string[]): SceneMedia[] {
  const authFetch = useAuthFetch();
  // Keyed by the joined paths so a new array with the same paths (every render) does not refetch.
  const key = paths.join("\n");
  const [loaded, setLoaded] = useState<{ key: string; byPath: Record<string, SceneMedia> }>({ key: "", byPath: {} });

  useEffect(() => {
    if (!key) return;
    const controller = new AbortController();
    const created: string[] = [];
    let alive = true;
    const store = (path: string, media: SceneMedia) =>
      setLoaded((current) => ({ key, byPath: { ...(current.key === key ? current.byPath : {}), [path]: media } }));
    for (const path of key.split("\n")) {
      authFetch(path, { signal: controller.signal })
        .then((response) => {
          if (!response.ok) throw new Error(`HTTP ${response.status}`);
          return response.blob();
        })
        .then((blob) => {
          if (!alive) return;
          const url = URL.createObjectURL(blob);
          created.push(url);
          store(path, { status: "ready", url });
        })
        .catch(() => {
          if (alive) store(path, { status: "failed" });
        });
    }
    return () => {
      alive = false;
      controller.abort();
      for (const url of created) URL.revokeObjectURL(url);
    };
  }, [key, authFetch]);

  return paths.map((path) => (loaded.key === key ? (loaded.byPath[path] ?? LOADING) : LOADING));
}

type VideoSource = { kind: "url"; url: string } | { kind: "stream"; path: string };

async function sceneVideoSource(authFetch: (path: string) => Promise<Response>, requestId: string): Promise<VideoSource | null> {
  const response = await authFetch(`/api/support/me/requests/${requestId}/video-url`);
  if (!response.ok) return null;
  const { url } = (await response.json()) as { url: string | null };
  return url ? { kind: "url", url } : { kind: "stream", path: `/api/support/me/requests/${requestId}/video` };
}

/**
 * The scene video of a request: a short-lived Storage link (signed, usable as a plain src), or in local dev the
 * backend stream, fetched with the token into a blob: URL. `null` request id = no video wanted.
 */
export function useSceneVideo(requestId: string | null): SceneMedia | null {
  const authFetch = useAuthFetch();
  // Signed links last 5 minutes: fetch one when the video is wanted, not on every focus.
  const source = useSWR(requestId ? ["support-video", requestId] : null, ([, id]: [string, string]) => sceneVideoSource(authFetch, id), {
    revalidateOnFocus: false,
  });
  const stream = source.data?.kind === "stream" ? [source.data.path] : NO_PATHS;
  const [streamed] = useAuthedObjectUrls(stream);
  if (!requestId) return null;
  if (source.error || source.data === null) return { status: "failed" };
  if (!source.data) return LOADING;
  return source.data.kind === "url" ? { status: "ready", url: source.data.url } : streamed;
}
