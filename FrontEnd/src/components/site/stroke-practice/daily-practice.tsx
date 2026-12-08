'use client'

import { useCallback, useEffect, useState } from 'react'
import { Check, PartyPopper } from 'lucide-react'
import { cn } from '@/lib/utils'
import { CELEBRATED_STORAGE_KEY, DAY_STORAGE_KEY, strokePractice } from '@/content/stroke-practice'
import {
  dateKey,
  parseDayLog,
  recentDays,
  streakEnding,
  type DayEntry,
  type DayLog,
  type SavedDrill
} from './day-log'
import { StreakCelebration, StreakFlame } from './streak-celebration'

const TOAST_MS = 3800

function readLog() {
  try {
    const raw = localStorage.getItem(DAY_STORAGE_KEY)
    return parseDayLog(raw ? JSON.parse(raw) : null)
  } catch {
    return {}
  }
}

function readCelebrated() {
  try {
    return localStorage.getItem(CELEBRATED_STORAGE_KEY) ?? ''
  } catch {
    return ''
  }
}

function knownMoves(ids: string[]) {
  const known = new Set(strokePractice.daily.moves.map((move) => move.id))
  return ids.filter((id) => known.has(id))
}

function hasActivity(entry: DayEntry | undefined) {
  return Boolean(entry && (knownMoves(entry.moves ?? []).length > 0 || entry.drill))
}

function signsOf(drill: SavedDrill) {
  const { signs } = strokePractice.daily
  return [signs.face[drill.face], signs.arms[drill.arms], signs.speech[drill.speech]].join(', ')
}

type Celebration = { from: number; to: number }

export default function DailyPractice({ drill }: { drill: SavedDrill | null }) {
  const { daily } = strokePractice
  const [log, setLog] = useState<DayLog>({})
  // The page is prerendered: the date (like the saved log) is only known in the browser, after mount. Reading it during
  // render would make the server and client HTML differ around midnight or across time zones.
  const [now, setNow] = useState<Date | null>(null)
  const ready = now !== null
  const today = now ? dateKey(now) : ''
  const moves = knownMoves(log[today]?.moves ?? [])
  const [celebratedOn, setCelebratedOn] = useState('')
  const [celebration, setCelebration] = useState<Celebration | null>(null)
  const [toast, setToast] = useState(0)
  const [announcement, setAnnouncement] = useState('')
  const [tick, setTick] = useState({ id: '', count: 0 })
  const [todayLit, setTodayLit] = useState(false)

  // Today just went from "nothing logged" to "practised". Opens the streak celebration once per day; returns whether it
  // opened. `previous` is the streak before today's first activity. Only touches state, so it may run during render.
  const startToday = (previous: number) => {
    setTodayLit(true)
    if (celebratedOn === today) return false
    setCelebratedOn(today)
    setCelebration({ from: previous, to: previous + 1 })
    setAnnouncement(daily.celebrate.announce(previous + 1))
    return true
  }

  const drillKey = drill ? `${today}:${drill.face}:${drill.arms}:${drill.speech}` : ''
  const [savedDrillKey, setSavedDrillKey] = useState('')
  if (now && drill && drillKey !== savedDrillKey) {
    setSavedDrillKey(drillKey)
    if (!hasActivity(log[today])) startToday(streakEnding(log, now))
    setLog((current) => {
      const entry = current[today]
      if (entry?.drill && entry.drill.face === drill.face && entry.drill.arms === drill.arms && entry.drill.speech === drill.speech) {
        return current
      }
      return { ...current, [today]: { moves: entry?.moves ?? [], drill } }
    })
  }

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const loaded = readLog()
      const next: DayLog = {}
      for (const [key, entry] of Object.entries(loaded)) {
        const kept = knownMoves(entry.moves)
        if (kept.length === 0 && !entry.drill) continue
        next[key] = entry.drill ? { moves: kept, drill: entry.drill } : { moves: kept }
      }
      setLog(next)
      setCelebratedOn(readCelebrated())
      setNow(new Date())
    }, 0)
    return () => window.clearTimeout(timer)
  }, [])

  useEffect(() => {
    if (!ready) return
    try {
      localStorage.setItem(DAY_STORAGE_KEY, JSON.stringify(log))
    } catch {
      // Storage blocked or full (private mode, quota): progress stays for this visit only.
    }
  }, [log, ready])

  useEffect(() => {
    if (!ready || !celebratedOn) return
    try {
      localStorage.setItem(CELEBRATED_STORAGE_KEY, celebratedOn)
    } catch {
      // Without storage the celebration may show again on the next visit today; nothing else depends on it.
    }
  }, [celebratedOn, ready])

  useEffect(() => {
    if (!toast) return
    const timer = window.setTimeout(() => setToast(0), TOAST_MS)
    return () => window.clearTimeout(timer)
  }, [toast])

  const closeCelebration = useCallback(() => setCelebration(null), [])

  const toggle = (id: string) => {
    if (!now) return
    const before = log[today]
    const checking = !(before?.moves ?? []).includes(id)
    setLog((current) => {
      const entry = current[today] ?? { moves: [] }
      const next = entry.moves.includes(id) ? entry.moves.filter((item) => item !== id) : [...entry.moves, id]
      if (next.length === 0 && !entry.drill) {
        const rest = { ...current }
        delete rest[today]
        return rest
      }
      return { ...current, [today]: { ...entry, moves: next } }
    })
    if (!checking) return
    setTick((current) => ({ id, count: current.count + 1 }))
    const opened = !hasActivity(before) && startToday(streakEnding(log, now))
    const total = daily.moves.length
    const doneBefore = knownMoves(before?.moves ?? []).length
    // All moves ticked: a light toast, unless the big celebration is opening (or open) at the same moment.
    if (doneBefore === total - 1 && knownMoves([id]).length === 1 && !opened && !celebration) {
      setToast((count) => count + 1)
      setAnnouncement(daily.allDone(total))
    }
  }

  const days = now ? recentDays(now) : []
  const chain = now ? streakEnding(log, now) : 0
  const todayDone = hasActivity(log[today])
  const todayDrill = log[today]?.drill
  const week = days.map((day) => ({ key: day.key, label: day.label, done: hasActivity(log[day.key]), today: day.key === today }))

  return (
    // No visible section heading; the section name is for screen readers only
    <section className="mt-6" aria-label={daily.title}>
      <p className="text-base leading-[1.6] text-muted-foreground">{daily.intro}</p>
      <p className="mt-2 text-sm leading-normal font-semibold text-[#6d4a00]">{daily.caution}</p>
      <div className="mt-4 flex items-center gap-3">
        <p className="text-sm font-bold text-ink">{daily.progress(moves.length, daily.moves.length)}</p>
        <span aria-hidden="true" className="h-1.5 max-w-40 flex-1 overflow-hidden rounded-full bg-line">
          <span
            className="block h-full origin-left rounded-full bg-brand transition-transform duration-300 ease-out motion-reduce:transition-none"
            style={{ transform: `scaleX(${moves.length / daily.moves.length})` }}
          />
        </span>
      </div>
      <ul className="mt-2 grid list-none gap-1 p-0">
        {daily.moves.map((move) => {
          const checked = moves.includes(move.id)
          return (
            <li key={move.id}>
              <label className="-mx-2.5 flex cursor-pointer items-start gap-3 rounded-xl px-2.5 py-2.5 transition-colors hover:bg-[#faf6f4] has-[:checked]:bg-brand-soft/60">
                <span className="relative mt-px grid size-5.5 shrink-0 place-items-center">
                  <input
                    className="peer size-5.5 cursor-pointer appearance-none rounded-full border-2 border-[#d8d4d2] bg-paper transition-colors checked:border-brand checked:bg-brand focus-visible:outline-3 focus-visible:outline-offset-2 focus-visible:outline-brand-yellow disabled:cursor-default"
                    type="checkbox"
                    disabled={!ready}
                    checked={checked}
                    onChange={() => toggle(move.id)}
                  />
                  <Check
                    key={tick.id === move.id ? tick.count : 0}
                    aria-hidden="true"
                    strokeWidth={3.5}
                    className={cn('pointer-events-none absolute size-3.5 text-white opacity-0 peer-checked:opacity-100', tick.id === move.id && 'practice-tick-pop')}
                  />
                </span>
                <span>
                  <strong className="block text-[15px] leading-snug font-extrabold text-ink">{move.title}</strong>
                  <span className="text-sm leading-normal text-muted-foreground">{move.text}</span>
                </span>
              </label>
            </li>
          )
        })}
      </ul>

      <div className="mt-6 flex items-center justify-between gap-3">
        <h3 className="text-base font-extrabold text-ink">{daily.week}</h3>
        {ready ? (
          <p
            key={todayLit ? `lit-${chain}` : 'idle'}
            title={todayDone ? daily.streakDone : daily.streakKeep}
            className={cn(
              'inline-flex h-8 items-center gap-1.5 rounded-full border pr-3 pl-2 text-sm font-extrabold whitespace-nowrap',
              todayDone && chain > 0 ? 'border-[#f6cfc6] bg-brand-soft text-brand' : 'border-line bg-paper text-muted-foreground',
              todayLit && 'practice-pill-bump',
            )}
          >
            <StreakFlame lit={todayDone && chain > 0} className="h-5 w-4" />
            {daily.streak(chain)}
            {!todayDone ? <span className="sr-only">. {daily.streakKeep}</span> : null}
          </p>
        ) : (
          // Same size as the pill so nothing jumps once the date is known
          <span aria-hidden="true" className="h-8 w-32 rounded-full bg-[#f4f4f4] motion-safe:animate-pulse" />
        )}
      </div>
      {/* Same height as the week strip so nothing jumps once the date is known */}
      {!ready ? <div aria-hidden="true" className="mt-4 h-16.5 rounded-xl bg-[#f4f4f4] motion-safe:animate-pulse" /> : null}
      <ol className="mt-4 flex list-none p-0" hidden={!ready}>
        {days.map((day, index) => {
          const entry = log[day.key]
          const done = hasActivity(entry)
          const isToday = day.key === today
          const next = days[index + 1]
          const nextDone = next ? hasActivity(log[next.key]) : false
          return (
            <li key={day.key} className="relative flex flex-1 flex-col items-center" aria-current={isToday ? 'date' : undefined} title={entry?.drill ? signsOf(entry.drill) : undefined}>
              {index < days.length - 1 ? (
                <span aria-hidden="true" className={cn('absolute top-4 left-1/2 h-0.5 w-full transition-colors', done && nextDone ? 'bg-brand' : 'bg-line')} />
              ) : null}
              <span
                className={cn(
                  'relative z-1 grid size-8 place-items-center rounded-full border-2 border-line bg-paper text-white',
                  done && 'border-brand bg-brand',
                  isToday && 'ring-4 ring-brand-soft',
                  isToday && !done && 'practice-dot-pending border-brand',
                  isToday && done && todayLit && 'practice-dot-pop',
                )}
              >
                {isToday && done ? <Check aria-hidden="true" className="size-4" strokeWidth={3.5} /> : null}
              </span>
              <span className={cn('mt-2 text-[11px] leading-none font-bold', done || isToday ? 'text-ink' : 'text-muted-foreground')}>{day.label}</span>
              <span className="mt-1 text-[11px] leading-none font-bold text-muted-foreground">{day.number}</span>
            </li>
          )
        })}
      </ol>
      {todayDrill && (todayDrill.face === 'uneven' || todayDrill.arms === 'uneven') ? <p className="mt-3.5 rounded-xl bg-[#fff8e8] px-3.5 py-3 text-sm leading-normal font-semibold text-[#6d4a00]">{daily.attentionNote}</p> : null}

      <p className="sr-only" aria-live="polite">{announcement}</p>
      {toast ? (
        <div aria-hidden="true" className="pointer-events-none fixed inset-x-4 bottom-[calc(96px+env(safe-area-inset-bottom))] z-90 flex justify-center">
          <p key={toast} className="practice-toast flex items-center gap-2.5 rounded-full bg-ink py-3 pr-5 pl-3.5 text-sm font-bold text-white shadow-[0_14px_34px_rgb(20_14_12/.3)]">
            <span className="grid size-7 place-items-center rounded-full bg-brand-yellow text-ink">
              <PartyPopper className="size-4" strokeWidth={2.5} />
            </span>
            {daily.allDone(daily.moves.length)}
          </p>
        </div>
      ) : null}
      {celebration ? <StreakCelebration from={celebration.from} to={celebration.to} week={week} onClose={closeCelebration} /> : null}
    </section>
  )
}
