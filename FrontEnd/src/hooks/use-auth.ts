"use client";

// Client-side auth wrapper built on SWR over Supabase Auth. The session user lives in the SWR cache under SESSION_KEY;
// Supabase's onAuthStateChange keeps it current (sign-in, sign-out, token refresh, other tabs), and actions that
// sign in or out also write their result straight into that cache. Phone arguments are E.164 (+84…).
import { useCallback, useEffect } from "react";
import useSWR, { useSWRConfig, type ScopedMutator } from "swr";
import useSWRMutation from "swr/mutation";
import { authApi, authFetch, toUser, type User } from "@/lib/auth/client";
import { createClient } from "@/lib/supabase/client";

export const SESSION_KEY = "supabase:session";

export type SessionStatus = "loading" | "authenticated" | "unauthenticated";

/**
 * Drops every cached SWR entry except the session, so nothing fetched for one account shows for the next.
 * `revalidate` refetches the entries still on screen (another account signed in); after a sign-out they are left
 * empty, as the page is about to change.
 */
function clearAccountData(mutate: ScopedMutator, revalidate: boolean) {
  void mutate((key) => key !== SESSION_KEY, undefined, { revalidate });
}

export function useSession() {
  const { cache, fallback, mutate: mutateAll } = useSWRConfig();
  const serverUser = fallback?.[SESSION_KEY] as User | null | undefined; // seeded by SessionProvider
  const { data, isLoading, mutate } = useSWR<User | null>(SESSION_KEY, authApi.session, {
    revalidateOnFocus: true,
    shouldRetryOnError: false,
  });
  useEffect(() => {
    const { data: listener } = createClient().auth.onAuthStateChange((_event, session) => {
      const next = toUser(session?.user);
      // The user this page knew (the cache, else the server-rendered one); undefined until either is known.
      const cached = cache.get(SESSION_KEY)?.data as User | null | undefined;
      const previous = cached === undefined ? serverUser : cached;
      if (previous !== undefined && (previous?.id ?? null) !== (next?.id ?? null)) {
        clearAccountData(mutateAll, next !== null); // signed out, or another account signed in (e.g. in another tab)
      }
      void mutate(next, { revalidate: false });
    });
    return () => listener.subscription.unsubscribe();
  }, [cache, serverUser, mutate, mutateAll]);
  const user = data ?? null;
  const status: SessionStatus = data === undefined && isLoading ? "loading" : user ? "authenticated" : "unauthenticated";
  return { user, status, mutate };
}

/** A mutation whose result (the signed-in user, or null) replaces the cached session. */
function useSessionMutation<Arg>(run: (arg: Arg) => Promise<User | null>) {
  return useSWRMutation<User | null, Error, string, Arg>(SESSION_KEY, (_key, { arg }) => run(arg), {
    populateCache: true,
    revalidate: false,
  });
}

/** A mutation that does not change the session. */
function useAction<Arg, Data = void>(key: string, run: (arg: Arg) => Promise<Data>) {
  return useSWRMutation<Data, Error, string, Arg>(key, (_key, { arg }) => run(arg));
}

export const useLogin = () =>
  useSessionMutation((arg: { phone: string; password: string }) => authApi.login(arg.phone, arg.password));

/** Signs up and texts a code; the result is the user only when the project skips phone confirmation, otherwise null. */
export const useRegister = () =>
  useSessionMutation((arg: { phone: string; password: string; displayName?: string }) =>
    authApi.register(arg.phone, arg.password, arg.displayName ?? null),
  );

/** Verifies a texted code (sign-up confirmation or password reset); Supabase signs the user in. */
export const useVerifyPhone = () =>
  useSessionMutation((arg: { phone: string; code: string }) => authApi.verifyPhone(arg.phone, arg.code));

export const useSetNewPassword = () =>
  useSessionMutation((arg: { newPassword: string }) => authApi.setNewPassword(arg.newPassword).then(() => null));

export const useChangePassword = () =>
  useSessionMutation((arg: { currentPassword: string; newPassword: string }) =>
    authApi.changePassword(arg.currentPassword, arg.newPassword),
  );

export const useUpdateProfile = () =>
  useSessionMutation((arg: { displayName: string | null }) => authApi.updateProfile(arg.displayName));

/** Signs out and drops the account's cached data; rejects only when even this browser's session could not be cleared. */
export function useLogout() {
  const { mutate } = useSWRConfig();
  return useSessionMutation(async (arg: { everywhere: boolean }) => {
    await authApi.logout(arg.everywhere);
    clearAccountData(mutate, false);
    return null;
  });
}

export const useResendSignupCode = () =>
  useAction("auth:resend-signup-code", (arg: { phone: string }) => authApi.resendSignupCode(arg.phone));

export const useSendResetCode = () =>
  useAction("auth:send-reset-code", (arg: { phone: string }) => authApi.sendResetCode(arg.phone));

/** fetch() to /backend with `Authorization: Bearer <access token>`; refreshes once on 401. */
export function useAuthFetch() {
  const { mutate } = useSWRConfig();
  return useCallback(
    (path: string, init?: RequestInit) => authFetch(path, init, () => void mutate(SESSION_KEY, null, { revalidate: false })),
    [mutate],
  );
}
