'use client'

import { useSyncExternalStore } from 'react'

// The landing page is prerendered, so a year computed on the server would freeze at build time. The server snapshot is
// the build year; the browser swaps in the visitor's current year right after hydration, without a mismatch warning.
const BUILD_YEAR = new Date().getFullYear()
const subscribe = () => () => {}

export default function CopyrightYear() {
  return useSyncExternalStore(subscribe, () => new Date().getFullYear(), () => BUILD_YEAR)
}
