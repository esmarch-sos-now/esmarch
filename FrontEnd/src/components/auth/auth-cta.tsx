"use client";

import Link from "next/link";
import { useSession } from "@/hooks/use-auth";
import { authCopy } from "@/content/auth";
import { ACCOUNT_PATH, AFTER_LOGIN_PATH, LOGIN_PATH, REGISTER_PATH } from "@/lib/auth/paths";
import { cn } from "@/lib/utils";

type AuthCtaProps = {
  /** The wrapper; it keeps its size but is hidden while the session is still being read (no flash, no layout shift). */
  className?: string;
  /** The plain text link: "Đăng ký", or the account name when signed in. */
  linkClassName?: string;
  /** The pill button: "Đăng nhập", or "Vào ứng dụng" when signed in. */
  buttonClassName?: string;
  onNavigate?: () => void;
};

/** The header's account links: sign up / sign in for visitors, the account and the app for signed-in users. */
export default function AuthCta({ className, linkClassName, buttonClassName, onNavigate }: AuthCtaProps) {
  const { user, status } = useSession();
  return (
    <div className={cn(className, status === "loading" && "invisible")}>
      {user ? (
        <>
          <Link href={ACCOUNT_PATH} onClick={onNavigate} className={cn(linkClassName, "inline-block max-w-[14em] truncate")}>
            {user.displayName ?? authCopy.nav.account}
          </Link>
          <Link href={AFTER_LOGIN_PATH} onClick={onNavigate} className={buttonClassName}>
            {authCopy.nav.enterApp}
          </Link>
        </>
      ) : (
        <>
          <Link href={REGISTER_PATH} onClick={onNavigate} className={linkClassName}>
            {authCopy.register.title}
          </Link>
          <Link href={LOGIN_PATH} onClick={onNavigate} className={buttonClassName}>
            {authCopy.login.title}
          </Link>
        </>
      )}
    </div>
  );
}
