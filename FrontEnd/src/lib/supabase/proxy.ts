// Supabase session refresh for src/proxy.ts, from the official Supabase Next.js SSR guide
// (https://supabase.com/docs/guides/auth/server-side/nextjs, installed via `shadcn add @supabase/supabase-client-nextjs`).
// Changes from the stock helper: only SOS NOW's protected pages redirect to its own login page, admin accounts are
// kept inside /admin, signed-in users skip the login/register pages, and the cache headers @supabase/ssr hands to
// setAll are applied so no CDN caches a response that sets session cookies.
import { createServerClient } from '@supabase/ssr'
import { NextResponse, type NextRequest } from 'next/server'
import { ADMIN_PATH, AFTER_LOGIN_PATH, isAdminPath, isProtected, isSignInPath, loginUrl, safeNext } from '@/lib/auth/paths'

export async function updateSession(request: NextRequest) {
  let supabaseResponse = NextResponse.next({
    request,
  })
  let cacheHeaders: Record<string, string> = {}

  // With Fluid compute, don't put this client in a global environment
  // variable. Always create a new one on each request.
  const supabase = createServerClient(
    process.env.NEXT_PUBLIC_SUPABASE_URL!,
    process.env.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY!,
    {
      cookies: {
        getAll() {
          return request.cookies.getAll()
        },
        setAll(cookiesToSet, headers) {
          cookiesToSet.forEach(({ name, value }) => request.cookies.set(name, value))
          supabaseResponse = NextResponse.next({
            request,
          })
          cookiesToSet.forEach(({ name, value, options }) =>
            supabaseResponse.cookies.set(name, value, options)
          )
          cacheHeaders = { ...cacheHeaders, ...headers }
          Object.entries(cacheHeaders).forEach(([key, value]) => supabaseResponse.headers.set(key, value))
        },
      },
    }
  )

  // Do not run code between createServerClient and
  // supabase.auth.getClaims(). A simple mistake could make it very hard to debug
  // issues with users being randomly logged out.

  // IMPORTANT: If you remove getClaims() and you use server-side rendering
  // with the Supabase client, your users may be randomly logged out.
  const { data } = await supabase.auth.getClaims()
  const user = data?.claims

  // A redirect is a new response object: it carries over any cookies (e.g. a refreshed or cleared session) and cache
  // headers set above, as the guide requires.
  const redirectTo = (path: string) => {
    const redirect = NextResponse.redirect(new URL(path, request.url))
    supabaseResponse.cookies.getAll().forEach((cookie) => redirect.cookies.set(cookie))
    Object.entries(cacheHeaders).forEach(([key, value]) => redirect.headers.set(key, value))
    return redirect
  }

  const pathname = request.nextUrl.pathname
  if (!user && isProtected(pathname)) {
    // no user: send them to the login page and back here afterwards.
    return redirectTo(loginUrl(pathname + request.nextUrl.search))
  }

  // Admin accounts only manage: every user-facing page sends them to the admin area. The role is the backend's copy in
  // app_metadata (only the service key writes it); it only routes pages; the backend checks the role on every call.
  if (user?.app_metadata?.role === 'ADMIN' && !isAdminPath(pathname) && !pathname.startsWith('/api/')) {
    return redirectTo(ADMIN_PATH)
  }

  // Already signed in: the login and register pages have nothing to do, go straight on to where they were heading.
  if (user && isSignInPath(pathname)) {
    const next = safeNext(request.nextUrl.searchParams.get('next'))
    // ?next= pointing back at a sign-in page would loop
    return redirectTo(isSignInPath(new URL(next, request.url).pathname) ? AFTER_LOGIN_PATH : next)
  }

  // IMPORTANT: You *must* return the supabaseResponse object as it is.
  // If you're creating a new response object with NextResponse.next() make sure to:
  // 1. Pass the request in it, like so:
  //    const myNewResponse = NextResponse.next({ request })
  // 2. Copy over the cookies, like so:
  //    myNewResponse.cookies.setAll(supabaseResponse.cookies.getAll())
  // 3. Change the myNewResponse object to fit your needs, but avoid changing
  //    the cookies!
  // 4. Finally:
  //    return myNewResponse
  // If this is not done, you may be causing the browser and server to go out
  // of sync and terminate the user's session prematurely!

  return supabaseResponse
}
