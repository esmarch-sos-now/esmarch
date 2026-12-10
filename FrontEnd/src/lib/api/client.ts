// Browser-side API client for public data. Requests go to the Next origin and src/proxy.ts forwards them to FastAPI,
// so no CORS and no backend URL in the bundle. Cookies are omitted on purpose: these calls stay anonymous.
// Authenticated calls use useAuthFetch() from hooks/use-auth.
export const API_BASE = "/backend";

export class ApiError extends Error {
  status: number;
  retryAfter: number;
  constructor(status: number, retryAfter = 0) {
    super(
      status === 429
        ? "Bạn đã tra cứu nhiều lần. Vui lòng chờ rồi thử lại."
        : status === 400
          ? "Thông tin tìm kiếm chưa hợp lệ. Hãy chọn lại vị trí hoặc quận/huyện."
          : "Chưa kết nối được dịch vụ. Hãy thử lại sau.",
    );
    this.status = status;
    this.retryAfter = retryAfter;
  }
}

/** The browser's own fetch errors ("Failed to fetch", "signal timed out", ...) are English and get shown on screen, so
 * they are replaced with Vietnamese ones. Not an ApiError on purpose: SWR keeps retrying network failures. */
export function networkError(cause: unknown): Error {
  const timedOut = cause instanceof DOMException && cause.name === "TimeoutError";
  return new Error(
    timedOut ? "Mạng đang chậm, chưa tải được dữ liệu. Hãy thử lại." : "Không kết nối được mạng. Hãy kiểm tra kết nối rồi thử lại.",
    { cause },
  );
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  // A hard timeout also covers slow response bodies. Never log or send these URLs to analytics.
  const timeout = AbortSignal.timeout(8000);
  let response: Response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...init,
      signal: init.signal ? AbortSignal.any([init.signal, timeout]) : timeout,
      headers: { Accept: "application/json", ...init.headers },
      credentials: "omit",
      cache: "no-store",
    });
  } catch (cause) {
    throw networkError(cause);
  }
  if (!response.ok) {
    const retry = response.headers.get("Retry-After") ?? "";
    const seconds = /^\d+$/.test(retry) ? Number(retry) : Math.ceil((Date.parse(retry) - Date.now()) / 1000);
    throw new ApiError(response.status, response.status === 429 ? Math.min(3600, Math.max(1, seconds || 60)) : 0);
  }
  try {
    return (await response.json()) as T;
  } catch (cause) {
    // A body cut off by the timeout or the network; a malformed body counts as a service error.
    if (cause instanceof SyntaxError) throw new ApiError(502);
    throw networkError(cause);
  }
}

/** Default SWR fetcher: the SWR key is the API path (with query string). */
export const fetcher = <T = unknown>(path: string): Promise<T> => request<T>(path);

export const postJson = <T, B>(path: string, body: B): Promise<T> =>
  request<T>(path, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
