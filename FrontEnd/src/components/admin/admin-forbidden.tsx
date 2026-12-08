"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { ShieldAlert } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Empty, EmptyContent, EmptyDescription, EmptyHeader, EmptyMedia, EmptyTitle } from "@/components/ui/empty";
import { Spinner } from "@/components/ui/spinner";
import { adminCopy } from "@/content/admin";
import { authCopy } from "@/content/auth";
import { useLogout } from "@/hooks/use-auth";
import { LOGIN_PATH } from "@/lib/auth/paths";
import { createClient } from "@/lib/supabase/client";

const copy = adminCopy.forbidden;

/** /admin for a signed-in account without the ADMIN role (or one demoted while its token still said ADMIN). */
export default function AdminForbidden() {
  const router = useRouter();
  const logout = useLogout();
  const [goingHome, setGoingHome] = useState(false);
  const [logoutFailed, setLogoutFailed] = useState(false);

  // A demoted admin's token may still say ADMIN, and the proxy would send them straight back here: get a fresh
  // token (with the current role) first. Best effort: go home even if the refresh fails.
  async function goHome() {
    setGoingHome(true);
    await createClient().auth.refreshSession().catch(() => undefined);
    router.replace("/");
  }

  async function signOut() {
    setLogoutFailed(false);
    try {
      await logout.trigger({ everywhere: false });
    } catch {
      setLogoutFailed(true); // not even this browser's session could be cleared: stay here and say so
      return;
    }
    router.replace(LOGIN_PATH);
  }

  return (
    <main className="flex min-h-svh items-center justify-center p-4">
      <Empty className="max-w-md border">
        <EmptyHeader>
          <EmptyMedia variant="icon">
            <ShieldAlert />
          </EmptyMedia>
          <EmptyTitle>{copy.title}</EmptyTitle>
          <EmptyDescription>{copy.lede}</EmptyDescription>
        </EmptyHeader>
        <EmptyContent>
          <div className="flex flex-row justify-center gap-2">
            <Button variant="outline" disabled={goingHome} onClick={goHome}>
              {goingHome && <Spinner data-icon="inline-start" />}
              {copy.home}
            </Button>
            <Button disabled={logout.isMutating} onClick={signOut}>
              {copy.logout}
            </Button>
          </div>
          {logoutFailed && (
            <p role="alert" className="text-sm text-destructive">
              {authCopy.nav.logoutFailed}
            </p>
          )}
        </EmptyContent>
      </Empty>
    </main>
  );
}
