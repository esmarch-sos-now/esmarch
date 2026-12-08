'use client'

import { useEffect, useId, useRef, type CSSProperties } from 'react'
import { createPortal } from 'react-dom'
import { Check } from 'lucide-react'
import { cn } from '@/lib/utils'
import { STREAK_MILESTONES, strokePractice } from '@/content/stroke-practice'

export type CelebrationDay = { key: string; label: string; done: boolean; today: boolean }

type FlameProps = { className?: string; lit?: boolean; animated?: boolean }

/** Brand flame: red outer tongue with a yellow core. Unlit, it is a grey outline (streak not yet kept today). */
export function StreakFlame({ className, lit = true, animated = false }: FlameProps) {
  const id = useId()
  const outer = `${id}-outer`
  const inner = `${id}-inner`
  return (
    <svg className={cn('streak-flame', animated && 'is-animated', className)} viewBox="0 0 64 80" aria-hidden="true">
      {lit ? (
        <defs>
          <linearGradient id={outer} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#ef5a2a" />
            <stop offset=".55" stopColor="var(--color-brand)" />
            <stop offset="1" stopColor="#b92d14" />
          </linearGradient>
          <linearGradient id={inner} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" stopColor="#ffe08a" />
            <stop offset="1" stopColor="var(--color-brand-yellow)" />
          </linearGradient>
        </defs>
      ) : null}
      <g className="streak-flame-outer">
        <path
          d="M32 3c4 14 20 24 22 43 2 18-9 31-22 31S9 66 9 50c0-12 7-19 12-26 2 9 5 13 9 14-2-12-2-24 2-35z"
          fill={lit ? `url(#${outer})` : 'none'}
          stroke={lit ? 'none' : 'currentColor'}
          strokeWidth={lit ? 0 : 5}
          strokeLinejoin="round"
        />
      </g>
      {lit ? (
        <g className="streak-flame-inner">
          <path d="M32 40c3 8 11 13 11 22 0 8-5 14-11 14s-11-5-11-12c0-7 5-10 7-16 2 4 3 5 4 5-1-4-1-8 0-13z" fill={`url(#${inner})`} />
        </g>
      ) : null}
    </svg>
  )
}

// Deterministic confetti layout (no Math.random during render): a small LCG spreads the pieces around the flame.
const CONFETTI_COLORS = ['var(--color-brand)', 'var(--color-brand-yellow)', '#ef7a3c', '#ffd66b', '#f6a5a0', '#b92d14']
const CONFETTI = (() => {
  let seed = 7
  const next = () => {
    seed = (seed * 16807) % 2147483647
    return (seed - 1) / 2147483646
  }
  return Array.from({ length: 34 }, (_, index) => {
    const angle = (index / 34) * Math.PI * 2 + next() * 0.4
    const distance = 90 + next() * 110
    return {
      x: Math.round(Math.cos(angle) * distance),
      y: Math.round(Math.sin(angle) * distance * 0.8 - 40),
      rotate: Math.round(180 + next() * 540) * (index % 2 ? 1 : -1),
      delay: Math.round(next() * 160),
      width: index % 3 === 0 ? 8 : 6,
      height: index % 3 === 0 ? 8 : 12,
      round: index % 3 === 0,
      color: CONFETTI_COLORS[index % CONFETTI_COLORS.length]
    }
  })
})()

function nextMilestone(days: number) {
  return STREAK_MILESTONES.find((goal) => goal > days)
}

type CelebrationProps = {
  from: number
  to: number
  week: CelebrationDay[]
  onClose: () => void
}

export function StreakCelebration({ from, to, week, onClose }: CelebrationProps) {
  const { celebrate } = strokePractice.daily
  const titleId = useId()
  const bodyId = useId()
  const buttonRef = useRef<HTMLButtonElement>(null)
  const closeRef = useRef(onClose)
  const milestone = (STREAK_MILESTONES as readonly number[]).includes(to)
  const goal = milestone ? undefined : nextMilestone(to)

  useEffect(() => {
    closeRef.current = onClose
  }, [onClose])

  useEffect(() => {
    const previous = document.activeElement instanceof HTMLElement ? document.activeElement : null
    const root = document.documentElement
    const overflow = root.style.overflow
    root.style.overflow = 'hidden'
    buttonRef.current?.focus()
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault()
        closeRef.current()
      } else if (event.key === 'Tab') {
        // The button is the only focusable control: keep focus inside the dialog.
        event.preventDefault()
        buttonRef.current?.focus()
      }
    }
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('keydown', onKey)
      root.style.overflow = overflow
      if (previous && previous !== document.body && previous.isConnected) previous.focus()
    }
  }, [])

  return createPortal(
    <div
      className="streak-backdrop fixed inset-0 z-100 grid place-items-center bg-[rgb(20_14_12/.55)] p-4 backdrop-blur-[3px]"
      onClick={(event) => {
        if (event.target === event.currentTarget) onClose()
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        aria-describedby={bodyId}
        className="streak-card relative w-full max-w-90 rounded-[28px] bg-paper px-6 pt-7 pb-6 text-center shadow-[0_30px_80px_rgb(20_14_12/.35)]"
      >
        <div aria-hidden="true" className="streak-confetti">
          {CONFETTI.map((piece, index) => (
            <i
              key={index}
              style={{
                '--x': `${piece.x}px`,
                '--y': `${piece.y}px`,
                '--r': `${piece.rotate}deg`,
                animationDelay: `${piece.delay}ms`,
                width: piece.width,
                height: piece.height,
                borderRadius: piece.round ? '50%' : 2,
                background: piece.color
              } as CSSProperties}
            />
          ))}
        </div>

        <div className="relative mx-auto grid size-32 place-items-center">
          <span aria-hidden="true" className="streak-glow absolute inset-2 rounded-full" />
          <StreakFlame animated className="relative h-28 w-24" />
        </div>

        <div className="mt-1 flex items-baseline justify-center gap-2">
          {/* Rolls from the previous streak to the new one; the final value is in the screen reader text below. */}
          <span aria-hidden="true" className="streak-roll text-[56px] leading-none font-black tracking-[-.02em] text-brand tabular-nums">
            <span className="streak-roll-track">
              <span>{from}</span>
              <span>{to}</span>
            </span>
          </span>
          <span aria-hidden="true" className="text-lg font-extrabold text-ink">{celebrate.unit}</span>
        </div>

        {milestone ? (
          <p className="mx-auto mt-2 w-fit rounded-full bg-[#fff4d6] px-3 py-1 text-xs font-extrabold tracking-[.06em] text-[#8a5a00] uppercase">{celebrate.milestone}</p>
        ) : null}

        <h2 id={titleId} className="mt-3 text-[22px] leading-snug font-black text-ink">{celebrate.title}</h2>
        <div id={bodyId}>
          <p className="mt-1.5 text-[15px] font-extrabold text-brand">{celebrate.streak(to)}</p>
          <p className="mt-2 text-sm leading-normal text-muted-foreground">{celebrate.cheer(to)}</p>
          {goal ? <p className="sr-only">{celebrate.next(goal - to, goal)}</p> : null}
        </div>

        <ol aria-hidden="true" className="mt-5 flex list-none justify-between rounded-2xl bg-[#faf6f4] px-3 py-3">
          {week.map((day) => (
            <li key={day.key} className="flex flex-col items-center gap-1.5">
              <span className={cn('text-[11px] leading-none font-bold', day.today ? 'text-ink' : 'text-muted-foreground')}>{day.label}</span>
              <span
                className={cn(
                  'grid size-7 place-items-center rounded-full border-2 border-line bg-paper text-white',
                  day.done && !day.today && 'border-brand bg-brand',
                  day.today && 'streak-today border-brand',
                )}
              >
                {day.done ? <Check className={cn('size-3.5', day.today && 'streak-today-check')} strokeWidth={3.5} /> : null}
              </span>
            </li>
          ))}
        </ol>

        {goal ? (
          <p aria-hidden="true" className="mt-3 text-xs font-bold text-muted-foreground">{celebrate.next(goal - to, goal)}</p>
        ) : null}

        <button
          ref={buttonRef}
          type="button"
          onClick={onClose}
          className="mt-5 h-12 w-full cursor-pointer rounded-full bg-brand text-base font-extrabold text-white shadow-[0_10px_24px_rgb(218_54_26/.35)] transition-[background-color,transform] hover:bg-brand-dark focus-visible:outline-3 focus-visible:outline-offset-3 focus-visible:outline-brand-yellow active:scale-[.98]"
        >
          {celebrate.cta}
        </button>
      </div>
    </div>,
    document.body,
  )
}
