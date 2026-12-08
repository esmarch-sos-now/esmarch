'use client'

import { FrameContainer, reveal } from '@/components/site/primitives'
import useInView from '@/hooks/useInView'
import { callToAction, hero } from '@/content/landing'
import { cn } from '@/lib/utils'
import HeroPhone from './HeroPhone'
import { inter } from './inter'

const googlePlay = '/site/badge-google-play.webp'
const appStore = '/site/badge-app-store.webp'

const badges: Record<string, string> = { 'google-play': googlePlay, 'app-store': appStore }

// Lời mời tải app bên trái, điện thoại minh họa màn SOS bên phải, cắt ngang bởi đường kẻ cuối mục
export default function CallToAction({ id }: { id: string }) {
  const { title, comingSoon, stores } = callToAction
  const [ref, inView] = useInView<HTMLDivElement>()
  return (
    <section id={id} className={cn(inter.className, 'mt-10 overflow-hidden border-b border-white/15')} aria-labelledby={`${id}-title`}>
      <FrameContainer
        ref={ref}
        className={cn('grid grid-cols-[minmax(0,1fr)_auto] items-center gap-8 pt-12 max-[899px]:grid-cols-1 max-[899px]:gap-2 max-[899px]:pt-10', reveal(inView))}
      >
        <div className="pb-12 max-[899px]:p-0 max-[899px]:text-center">
          <h2 id={`${id}-title`} className="max-w-140 text-[min(3.011vw,43.4px)] leading-[1.1] font-bold tracking-[-.025em] text-white max-[899px]:mx-auto max-[899px]:text-[clamp(26px,7vw,40px)]">
            {title}
          </h2>
          {/* The mobile apps are not published yet: the store badges are not links, each carries a "coming soon" tag */}
          <ul className="mt-6.5 flex flex-wrap gap-3.5 max-[899px]:justify-center max-xs:gap-2.5">
            {stores.map((store) => (
              <li key={store.id} className="relative block rounded-lg">
                <img src={badges[store.id]} alt={store.label} width="192" height="64" className="block h-auto w-37.5 rounded-lg opacity-80 max-xs:w-33" />
                <span aria-hidden="true" className="absolute -top-2 -right-2 rounded-full bg-brand px-2 py-0.5 text-[11px] leading-[1.4] font-bold text-white shadow-[0_4px_10px_rgba(0,0,0,.25)]">
                  {comingSoon}
                </span>
              </li>
            ))}
          </ul>
        </div>

        {/* Cùng ảnh điện thoại + màn hình SOS như ở hero, dựng thẳng; phần dưới bị cắt bởi đường kẻ cuối mục */}
        <div className="relative mr-[clamp(0px,4vw,60px)] h-95 w-70 self-end overflow-hidden max-[899px]:mt-7 max-[899px]:mr-0 max-[899px]:h-80 max-[899px]:w-60 max-[899px]:justify-self-center">
          <HeroPhone alt={hero.phoneAlt} className="relative aspect-[866/1454] w-full" />
        </div>
      </FrameContainer>
    </section>
  )
}
