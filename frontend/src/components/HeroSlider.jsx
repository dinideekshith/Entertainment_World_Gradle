import { useEffect, useState } from 'react';
import {
  Award,
  Camera,
  ChevronLeft,
  ChevronRight,
  Clapperboard,
  Headphones,
  Heart,
  Mic,
  Music,
  Share2,
  Sparkles,
  Star,
  Users,
  Video,
} from 'lucide-react';
import { HERO_SLIDES } from '../data/platformData';

const LEFT_BUBBLES = [
  { Icon: Clapperboard, label: 'Casting', bg: 'bg-[#0F766E]', pos: 'left-3 top-[5%] md:left-4 lg:left-5 lg:top-[6%]' },
  { Icon: Music, label: 'Music', bg: 'bg-[#7C3AED]', pos: 'hidden md:block md:left-12 md:top-[16%] lg:left-20' },
  { Icon: Camera, label: 'Photography', bg: 'bg-[#EAB308]', pos: 'hidden md:block md:left-3 md:top-[32%] lg:left-4' },
  { Icon: Mic, label: 'Singers', bg: 'bg-[#E11D48]', pos: 'hidden md:block md:left-12 md:top-[45%] lg:left-20' },
  { Icon: Video, label: 'Directors', bg: 'bg-[#1D4ED8]', pos: 'hidden md:block md:left-4 md:top-[63%] lg:left-6' },
  { Icon: Users, label: 'Actors', bg: 'bg-[#16A34A]', pos: 'left-3 bottom-[5%] md:bottom-auto md:left-12 md:top-[79%] lg:left-20' },
];

const RIGHT_BUBBLES = [
  { Icon: Sparkles, label: 'Events', bg: 'bg-[#16A34A]', pos: 'right-3 top-[5%] md:right-12 md:top-[6%] lg:right-16' },
  { Icon: Video, label: 'Film Production', bg: 'bg-[#DC2626]', pos: 'hidden md:block md:right-3 md:top-[16%] lg:right-4' },
  { Icon: Headphones, label: 'Brands', bg: 'bg-[#2563EB]', pos: 'hidden md:block md:right-3 md:top-[32%] lg:right-5' },
  { Icon: Heart, label: 'Influencers', bg: 'bg-[#DB2777]', pos: 'hidden md:block md:right-12 md:top-[45%] lg:right-20' },
  { Icon: Share2, label: 'Community', bg: 'bg-[#0D9488]', pos: 'hidden md:block md:right-4 md:top-[64%] lg:right-6' },
  { Icon: Award, label: 'Awards', bg: 'bg-[#D97706]', pos: 'right-3 bottom-[5%] md:bottom-auto md:right-12 md:top-[79%] lg:right-20' },
];

function FloatingSideIcon({ Icon, label, bg, pos, align = 'left', delay = 0 }) {
  const isRight = align === 'right';
  return (
    <div
      style={{ animation: `ewTkBubbleFloat ${4.6 + (delay % 3) * 0.6}s ease-in-out ${delay * 0.35}s infinite` }}
      className={`group pointer-events-auto absolute z-20 hover:z-40 ${pos}`}
    >
      <div
        className={`flex items-center rounded-full bg-white/95 p-0.5 shadow-[0_10px_24px_rgba(120,53,15,0.18)] ring-1 ring-white/80 backdrop-blur-sm transition-all duration-300 ease-out group-hover:scale-[1.12] group-hover:bg-white group-hover:shadow-[0_14px_30px_rgba(139,26,26,0.24)] ${
          isRight ? 'flex-row-reverse' : 'flex-row'
        }`}
      >
        <span
          className={`grid h-10 w-10 shrink-0 place-items-center rounded-full border-2 border-white text-white shadow-sm transition-transform duration-300 md:h-11 md:w-11 lg:h-12 lg:w-12 ${bg}`}
        >
          <Icon className="h-4 w-4 lg:h-5 lg:w-5" />
        </span>
        <span
          className={`max-w-0 overflow-hidden whitespace-nowrap text-xs font-bold text-[#1E293B] opacity-0 transition-all duration-300 ease-out group-hover:max-w-[140px] group-hover:opacity-100 ${
            isRight ? 'group-hover:pl-3 group-hover:pr-2' : 'group-hover:pl-2.5 group-hover:pr-3'
          }`}
        >
          {label}
        </span>
      </div>
    </div>
  );
}

export default function HeroSlider() {
  const [active, setActive] = useState(0);
  const [paused, setPaused] = useState(false);

  useEffect(() => {
    if (paused) return undefined;
    const timer = setInterval(() => {
      setActive((prev) => (prev + 1) % HERO_SLIDES.length);
    }, 4800);
    return () => clearInterval(timer);
  }, [paused]);

  const goTo = (idx) => setActive((idx + HERO_SLIDES.length) % HERO_SLIDES.length);
  const slide = HERO_SLIDES[active];

  return (
    <section
      className="relative flex min-h-[510px] w-full items-center overflow-hidden border-b border-amber-200/80 bg-gradient-to-br from-[#F6E2CC] via-[#FDF3E7] to-[#EED4B8] sm:min-h-[565px]"
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
      aria-label="Featured Entertainment Opportunities"
    >
      <style>{`
        @keyframes ewTkBubbleFloat {
          0%, 100% { transform: translate3d(0, 0, 0); }
          50% { transform: translate3d(0, -6px, 0); }
        }
      `}</style>

      {/* Soft cinematic spotlight & ambient lighting */}
      <div
        className="pointer-events-none absolute inset-0"
        aria-hidden="true"
        style={{
          background:
            'radial-gradient(circle at 28% 52%, rgba(255,255,255,0.92) 0%, rgba(251,191,36,0.16) 38%, transparent 68%), radial-gradient(circle at 78% 35%, rgba(255,255,255,0.65) 0%, transparent 55%)',
        }}
      />

      {/* Left & right floating industry icons with single-item hover expansion */}
      <div className="pointer-events-none" aria-hidden="true">
        {LEFT_BUBBLES.map((b, i) => (
          <FloatingSideIcon key={b.label} {...b} align="left" delay={i} />
        ))}
        {RIGHT_BUBBLES.map((b, i) => (
          <FloatingSideIcon key={b.label} {...b} align="right" delay={i + 1} />
        ))}
      </div>

      {/* Main 2-column Hero Content */}
      <div className="relative z-10 mx-auto grid w-full max-w-6xl items-center gap-6 px-12 pt-8 md:px-24 lg:grid-cols-12 lg:pl-32 lg:pr-32">
        <div className="relative flex h-[340px] items-end justify-center sm:h-[480px] lg:col-span-6">
          {HERO_SLIDES.map((item, idx) => (
            <img
              key={item.title}
              src={item.image}
              alt={item.eyebrow}
              className={`absolute bottom-0 max-h-full w-auto object-contain drop-shadow-[0_22px_32px_rgba(67,20,7,0.22)] transition-all duration-700 ${
                idx === active
                  ? 'translate-x-0 scale-100 opacity-100'
                  : 'pointer-events-none -translate-x-8 scale-95 opacity-0'
              }`}
            />
          ))}
        </div>

        <div className="pb-12 text-center lg:col-span-6 lg:pb-6 lg:text-left">
          <span className="mb-3 inline-flex items-center gap-1.5 rounded-full bg-[#FEE2E2] px-3.5 py-1 text-[11px] font-extrabold tracking-widest text-[#B91C1C] shadow-xs ring-1 ring-[#B91C1C]/15">
            <Star className="h-3 w-3 fill-[#B91C1C]" />
            {slide.eyebrow}
          </span>
          <h1 className="mb-4 text-3xl font-black leading-[1.08] tracking-tight text-[#8B1A1A] sm:text-5xl">
            {slide.title}
          </h1>
          <p className="mx-auto mb-6 max-w-lg text-sm font-medium leading-relaxed text-[#475569] sm:text-base lg:mx-0">
            {slide.description}
          </p>
          <div className="flex flex-wrap items-center justify-center gap-3 lg:justify-start">
            <a
              href={slide.primaryHref}
              className="inline-flex items-center gap-2 rounded-lg bg-[#DC2626] px-7 py-3 text-sm font-bold text-white shadow-lg shadow-red-700/25 transition hover:-translate-y-0.5 hover:bg-[#B91C1C]"
            >
              {slide.primaryLabel} &rarr;
            </a>
            <a
              href={slide.secondaryHref}
              className="inline-flex items-center rounded-lg border border-[#DC2626]/30 bg-white/90 px-6 py-3 text-sm font-bold text-[#991B1B] shadow-xs transition hover:bg-white"
            >
              {slide.secondaryLabel}
            </a>
          </div>
        </div>
      </div>

      {/* Previous & Next slide controls */}
      <button
        type="button"
        onClick={() => goTo(active - 1)}
        aria-label="Previous slide"
        className="absolute left-3 top-1/2 z-30 hidden h-10 w-10 -translate-y-1/2 place-items-center rounded-full border border-amber-900/15 bg-white/95 text-[#0F172A] shadow-md transition hover:scale-105 hover:bg-white sm:grid cursor-pointer"
      >
        <ChevronLeft className="h-5 w-5" />
      </button>

      <button
        type="button"
        onClick={() => goTo(active + 1)}
        aria-label="Next slide"
        className="absolute right-3 top-1/2 z-30 hidden h-10 w-10 -translate-y-1/2 place-items-center rounded-full border border-amber-900/15 bg-white/95 text-[#0F172A] shadow-md transition hover:scale-105 hover:bg-white sm:grid cursor-pointer"
      >
        <ChevronRight className="h-5 w-5" />
      </button>

      {/* Pagination indicators */}
      <div className="absolute bottom-4 left-1/2 z-30 flex -translate-x-1/2 gap-2">
        {HERO_SLIDES.map((s, idx) => (
          <button
            key={s.title}
            type="button"
            onClick={() => goTo(idx)}
            aria-label={`Go to slide ${idx + 1}`}
            className={`h-2.5 rounded-full transition-all cursor-pointer ${
              idx === active ? 'w-7 bg-[#DC2626]' : 'w-2.5 bg-white/85 hover:bg-white'
            }`}
          />
        ))}
      </div>
    </section>
  );
}
