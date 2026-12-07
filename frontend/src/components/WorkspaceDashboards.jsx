import { useCallback, useEffect, useRef, useState } from 'react';
import {
  Briefcase,
  Calendar,
  ChevronLeft,
  ChevronRight,
  DollarSign,
  Layers,
  Star,
  User,
  Video,
} from 'lucide-react';
import { WORKSPACE_DASHBOARDS } from '../data/platformData';

const ICONS = {
  star: Star,
  briefcase: Briefcase,
  calendar: Calendar,
  video: Video,
  layers: Layers,
  user: User,
  dollar: DollarSign,
};

const DECK_DASHBOARDS = WORKSPACE_DASHBOARDS.filter((card) => card.title !== 'Admin');

function getCircularOffset(index, activeIndex, total) {
  let diff = (index - activeIndex + total) % total;
  if (diff > Math.floor(total / 2)) diff -= total;
  return diff;
}

export default function WorkspaceDashboards() {
  const [activeIndex, setActiveIndex] = useState(1);
  const [paused, setPaused] = useState(false);
  const [reducedMotion, setReducedMotion] = useState(false);
  const lastHoverAtRef = useRef(0);

  const total = DECK_DASHBOARDS.length;

  const bringToFrontOnHover = (index) => {
    if (index === activeIndex) return;
    const now = Date.now();
    if (now - lastHoverAtRef.current < 480) return;
    lastHoverAtRef.current = now;
    setActiveIndex(index);
  };

  const goNext = useCallback(() => {
    setActiveIndex((prev) => (prev + 1) % total);
  }, [total]);

  const goPrev = useCallback(() => {
    setActiveIndex((prev) => (prev - 1 + total) % total);
  }, [total]);

  useEffect(() => {
    const mq = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)');
    if (mq) {
      setReducedMotion(mq.matches);
      const onChange = (e) => setReducedMotion(e.matches);
      mq.addEventListener?.('change', onChange);
      return () => mq.removeEventListener?.('change', onChange);
    }
    return undefined;
  }, []);

  useEffect(() => {
    if (paused || reducedMotion) return undefined;
    const timer = window.setInterval(() => {
      setActiveIndex((prev) => (prev + 1) % total);
    }, 3200);
    return () => window.clearInterval(timer);
  }, [paused, reducedMotion, total]);

  const getCardStyle = (offset) => {
    const abs = Math.abs(offset);
    const dir = offset < 0 ? -1 : 1;

    if (offset === 0) {
      return {
        transform: 'translate3d(-50%, -50%, 0px) rotateY(0deg) rotateZ(0deg) scale(1)',
        zIndex: 40,
        opacity: 1,
      };
    }
    if (abs === 1) {
      return {
        transform: `translate3d(calc(-50% + ${dir * 315}px), calc(-50% + 10px), -130px) rotateY(${-dir * 18}deg) rotateZ(${dir * 1.6}deg) scale(0.86)`,
        zIndex: 30,
        opacity: 0.94,
      };
    }
    if (abs === 2) {
      return {
        transform: `translate3d(calc(-50% + ${dir * 535}px), calc(-50% + 18px), -250px) rotateY(${-dir * 26}deg) rotateZ(${dir * 3}deg) scale(0.73)`,
        zIndex: 20,
        opacity: 0.78,
      };
    }
    return {
      transform: `translate3d(calc(-50% + ${dir * 675}px), calc(-50% + 26px), -360px) rotateY(${-dir * 32}deg) rotateZ(${dir * 4.5}deg) scale(0.61)`,
      zIndex: 10,
      opacity: 0.48,
    };
  };

  return (
    <section id="categories" className="overflow-hidden bg-white/70 py-16 sm:py-20">
      <div className="mx-auto max-w-7xl px-4">
        <header className="mx-auto mb-10 max-w-2xl text-center">
          <span className="mb-2 inline-block text-xs font-extrabold tracking-widest text-[#5B21B6]">
            UNIFIED PORTAL DIRECTORY
          </span>
          <h2 className="mb-3 text-3xl font-extrabold text-[#0B132B] sm:text-4xl">
            Choose Your Workspace Dashboard
          </h2>
          <p className="text-slate-600">
            Select your role to sign in, register, or submit verification documents.
          </p>
        </header>

        <div
          className="relative mx-auto max-w-6xl select-none"
          onMouseEnter={() => setPaused(true)}
          onMouseLeave={() => setPaused(false)}
          aria-roledescription="carousel"
          aria-label="Workspace Dashboards 3D Deck"
        >
          <button
            type="button"
            onClick={goPrev}
            aria-label="Previous dashboard"
            className="absolute left-1 top-1/2 z-50 grid h-11 w-11 -translate-y-1/2 place-items-center rounded-full border border-slate-200 bg-white/95 text-slate-700 shadow-lg transition hover:scale-105 hover:border-rose-400 hover:text-rose-600 sm:left-3 cursor-pointer"
          >
            <ChevronLeft className="h-5 w-5" />
          </button>

          <div
            className="relative mx-auto h-[490px] w-full sm:h-[560px]"
            style={{ perspective: '1500px', transformStyle: 'preserve-3d' }}
          >
            {DECK_DASHBOARDS.map((card, index) => {
              const Icon = ICONS[card.iconName] || Star;
              const offset = getCircularOffset(index, activeIndex, total);
              const isFront = offset === 0;
              const deckStyle = getCardStyle(offset);

              return (
                <a
                  key={card.title}
                  href={card.href}
                  onMouseEnter={() => bringToFrontOnHover(index)}
                  onClick={(e) => {
                    if (!isFront) {
                      e.preventDefault();
                      setActiveIndex(index);
                    }
                  }}
                  style={{
                    ...deckStyle,
                    transition: reducedMotion
                      ? 'none'
                      : 'transform 700ms cubic-bezier(0.22, 1, 0.36, 1), opacity 600ms ease, box-shadow 500ms ease',
                  }}
                  className={`group absolute left-1/2 top-1/2 flex w-[320px] flex-col overflow-hidden rounded-[24px] bg-white sm:w-[430px] ${
                    isFront
                      ? 'border border-rose-300/80 shadow-[0_28px_65px_rgba(225,29,72,0.24),0_0_30px_rgba(236,72,153,0.22)]'
                      : 'border border-slate-200/90 shadow-[0_18px_38px_rgba(15,23,42,0.12)]'
                  }`}
                >
                  <div className="h-48 overflow-hidden bg-slate-900 sm:h-60">
                    <img
                      src={card.image}
                      alt={`${card.title} Dashboard`}
                      loading="lazy"
                      className="h-full w-full object-cover object-[center_20%] transition-transform duration-500 group-hover:scale-105"
                    />
                  </div>

                  <div className="relative flex flex-1 flex-col px-5 pb-5 pt-3 sm:px-6 sm:pb-6">
                    <div className="-mt-9 mb-3 flex items-end justify-between gap-2">
                      <span
                        className={`grid h-12 w-12 shrink-0 place-items-center rounded-2xl border border-white shadow-md ${card.iconBg}`}
                      >
                        <Icon className="h-5 w-5" />
                      </span>
                      <span className="truncate rounded-full border border-slate-200 bg-white/95 px-3 py-1 text-[10px] font-bold tracking-wider text-slate-700 shadow-sm">
                        {card.pill}
                      </span>
                    </div>

                    <h3 className="mb-1.5 text-xl font-extrabold text-[#0B132B]">{card.title}</h3>
                    <p className="mb-4 flex-1 text-xs leading-relaxed text-slate-600 sm:text-sm">
                      {card.description}
                    </p>
                    <span className="text-sm font-bold text-[#E11D48] group-hover:underline">
                      {card.cta} &rarr;
                    </span>
                  </div>
                </a>
              );
            })}
          </div>

          <button
            type="button"
            onClick={goNext}
            aria-label="Next dashboard"
            className="absolute right-1 top-1/2 z-50 grid h-11 w-11 -translate-y-1/2 place-items-center rounded-full border border-slate-200 bg-white/95 text-slate-700 shadow-lg transition hover:scale-105 hover:border-rose-400 hover:text-rose-600 sm:right-3 cursor-pointer"
          >
            <ChevronRight className="h-5 w-5" />
          </button>

          <div className="mt-3 flex items-center justify-center gap-2">
            {DECK_DASHBOARDS.map((card, idx) => (
              <button
                key={card.title}
                type="button"
                onClick={() => setActiveIndex(idx)}
                aria-label={`Show ${card.title} dashboard`}
                className={`h-2.5 rounded-full transition-all cursor-pointer ${
                  idx === activeIndex
                    ? 'w-7 bg-[#E11D48] shadow-sm shadow-rose-500/40'
                    : 'w-2.5 bg-slate-300 hover:bg-slate-400'
                }`}
              />
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}
