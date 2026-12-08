'use client'

import { useEffect, useRef, useState, useCallback } from 'react'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { FrameContainer, FramePill, Section, reveal } from '@/components/site/primitives'
import useInView from '@/hooks/useInView'
import { cn } from '@/lib/utils'
import { team } from '@/content/landing'
import { inter } from './inter'

const myDung = '/site/team/my-dung.webp'
const ngocHuu = '/site/team/ngoc-huu.webp'
const quynhGiao = '/site/team/quynh-giao.webp'
const yenNhi = '/site/team/yen-nhi.webp'
const thuHuyen = '/site/team/thu-huyen.webp'

const photos: Record<string, string> = { 'my-dung': myDung, 'ngoc-huu': ngocHuu, 'quynh-giao': quynhGiao, 'yen-nhi': yenNhi, 'thu-huyen': thuHuyen }
const AUTOPLAY_MS = 5000
// Vị trí ngang của thẻ theo khoảng cách tới thẻ giữa, tính bằng bội số chiều rộng thẻ
const SHIFT = [0, 1.07, 2]

const prefersReducedMotion = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches

// Place card `index` on the ring for an unbounded carousel position `position`.
// `offset` is its slot relative to the centre card, in [-floor(n/2), ceil(n/2) - 1];
// `lap` counts how many times it has wrapped around, so a wrap can remount the card.
function placeOf(index: number, position: number, total: number) {
  const raw = index - position
  const lap = Math.floor((raw + Math.floor(total / 2)) / total)
  return { offset: raw - lap * total, lap }
}

export default function Team({ id }: { id: string }) {
  const { label, title, subtitle, members } = team
  // Unbounded so every step moves each card by exactly one slot
  const [position, setPosition] = useState(0)
  const [paused, setPaused] = useState(false)
  const [ref, inView] = useInView<HTMLDivElement>()
  const swipeStart = useRef<number | null>(null)
  const total = members.length
  const active = ((position % total) + total) % total
  const go = useCallback((step: number) => setPosition((current) => current + step), [])
  // Jump to a card along the shortest way round the ring
  const select = (index: number) => setPosition((current) => current + placeOf(index, current, total).offset)

  // Tự chuyển thẻ, dừng khi rê chuột/focus vào hoặc khi người dùng giảm chuyển động
  useEffect(() => {
    if (!inView || paused || prefersReducedMotion()) return
    const timer = setTimeout(() => go(1), AUTOPLAY_MS)
    return () => clearTimeout(timer)
  }, [position, inView, paused, go])

  const onKeyDown = (event: React.KeyboardEvent) => {
    if (event.key === 'ArrowLeft') go(-1)
    if (event.key === 'ArrowRight') go(1)
  }
  const onPointerUp = (event: React.PointerEvent) => {
    if (swipeStart.current === null) return
    const dx = event.clientX - swipeStart.current
    swipeStart.current = null
    if (Math.abs(dx) > 40) go(dx < 0 ? 1 : -1)
  }

  return (
    // clip (không phải hidden) để cuộn tới #doi-ngu không làm lệch ngang băng chuyền
    <Section id={id} className={cn(inter.className, 'overflow-clip bg-[#111] [--card-w:230px] max-md:[--card-w:180px]')} aria-labelledby={`${id}-title`}>
      <FrameContainer>
        <FramePill>{label}</FramePill>
        <div ref={ref} className={cn('mt-5 flex items-end justify-between gap-6 max-md:flex-col max-md:items-start', reveal(inView))}>
          <div>
            <h2 id={`${id}-title`} className="text-[min(3.011vw,43.4px)] leading-[1.1] font-bold tracking-[-.025em] text-white max-lp:text-[clamp(28px,8vw,44px)] max-lp:leading-[1.12]">{title[0]} {title[1]}</h2>
            <p className="mt-2.5 text-[17px] leading-normal text-white/65 max-lp:text-[15px]">{subtitle}</p>
          </div>
          <div className="flex flex-none gap-3">
            {[{ step: -1, label: 'Thành viên trước', Icon: ChevronLeft }, { step: 1, label: 'Thành viên tiếp theo', Icon: ChevronRight }].map(({ step, label: arrowLabel, Icon }) => (
              <button
                key={step}
                type="button"
                onClick={() => go(step)}
                aria-label={arrowLabel}
                className="grid size-11.5 cursor-pointer place-items-center rounded-full border border-white/20 bg-white/5 text-white transition-colors duration-200 hover:border-white hover:bg-white hover:text-[#111] [&_svg]:size-5.5"
              >
                <Icon />
              </button>
            ))}
          </div>
        </div>
      </FrameContainer>

      {/* Băng chuyền 3D: thẻ giữa nổi bật, các thẻ hai bên nghiêng và mờ dần */}
      <div
        className="relative mt-8 h-[calc(var(--card-w)*1.417+40px)] touch-pan-y outline-none select-none perspective-[1400px] focus-visible:outline-3 focus-visible:-outline-offset-3 focus-visible:outline-brand-yellow"
        role="region"
        aria-roledescription="carousel"
        aria-label="Thành viên đội ngũ"
        tabIndex={0}
        onKeyDown={onKeyDown}
        onMouseEnter={() => setPaused(true)}
        onMouseLeave={() => setPaused(false)}
        onFocus={() => setPaused(true)}
        onBlur={() => setPaused(false)}
        onPointerDown={(event) => { swipeStart.current = event.clientX }}
        onPointerUp={onPointerUp}
      >
        {members.map((member, index) => {
          const { offset, lap } = placeOf(index, position, total)
          const distance = Math.abs(offset)
          const hidden = distance > 2
          return (
            // A new key on each lap remounts a wrapping card at the far end, where it fades in instead of sweeping across the stage
            <article
              key={`${member.id}:${lap}`}
              className={cn(
                'absolute top-5 left-1/2 ml-[calc(var(--card-w)/-2)] aspect-[360/510] w-(--card-w) cursor-pointer overflow-hidden rounded-[22px] shadow-[0_20px_40px_-16px_rgba(20,30,80,.35)] max-md:rounded-[18px]',
                '[transform:translateX(calc(var(--card-w)*var(--shift)))_rotateY(var(--tilt))_scale(var(--scale))] transition-[transform,opacity] duration-600 ease-[cubic-bezier(.22,.8,.3,1)] motion-reduce:transition-none',
                // Lớp phủ tối mờ cho thẻ ở xa
                "after:pointer-events-none after:absolute after:inset-0 after:bg-[rgba(17,17,17,var(--fade))] after:transition-[background] after:duration-600 after:content-[''] motion-reduce:after:transition-none",
                offset === 0 && 'cursor-default',
                hidden ? 'pointer-events-none opacity-0' : 'starting:opacity-0',
              )}
              style={{ '--shift': Math.sign(offset) * SHIFT[Math.min(distance, 2)], '--tilt': `${-Math.sign(offset) * 26}deg`, '--scale': 1 - distance * 0.12, '--fade': distance * 0.32, zIndex: 10 - distance } as React.CSSProperties}
              aria-hidden={offset !== 0}
              onClick={() => offset !== 0 && select(index)}
            >
              <img src={photos[member.id]} alt={`${member.name}, ${member.role}`} width="360" height="510" draggable="false" className="block size-full object-cover" />
              {/* Ô kính mờ ở chân thẻ */}
              <div className="absolute right-2.5 bottom-2.5 left-2.5 rounded-[14px] border border-white/35 bg-white/16 px-3 py-2 text-white backdrop-blur-[10px] max-md:right-2 max-md:bottom-2 max-md:left-2 max-md:rounded-xl max-md:px-2.5 max-md:py-1.5">
                <span className="grid gap-0.5">
                  <strong className="text-[13px] font-semibold max-md:text-xs">SOS NOW</strong>
                  <small className="text-xs opacity-90 max-md:text-[11px]">{member.area}</small>
                </span>
              </div>
            </article>
          )
        })}
      </div>

      <div className="mt-7 flex justify-center gap-2" role="tablist" aria-label="Chọn thành viên">
        {members.map((member, index) => (
          <button
            key={member.id}
            type="button"
            role="tab"
            aria-selected={index === active}
            aria-label={member.name}
            className={cn('h-2.5 cursor-pointer rounded-full transition-[width,background] duration-300', index === active ? 'w-7 bg-white' : 'w-2.5 bg-white/25')}
            onClick={() => select(index)}
          />
        ))}
      </div>
    </Section>
  )
}
