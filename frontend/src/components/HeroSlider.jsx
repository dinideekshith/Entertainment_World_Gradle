import { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { HERO_SLIDES } from '../data/platformData';

export default function HeroSlider() {
  const [active, setActive] = useState(0);
  const [paused, setPaused] = useState(false);

  useEffect(() => {
    if (paused) return undefined;
    const timer = setInterval(() => {
      setActive((prev) => (prev + 1) % HERO_SLIDES.length);
    }, 5500);
    return () => clearInterval(timer);
  }, [paused]);

  const goTo = (idx) => setActive((idx + HERO_SLIDES.length) % HERO_SLIDES.length);

  return (
    <section
      className="relative h-[520px] w-full overflow-hidden bg-[#0B132B] sm:h-[580px]"
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
      aria-label="Featured Entertainment Opportunities"
    >
      {HERO_SLIDES.map((slide, idx) => (
        <article
          key={slide.title}
          className={`absolute inset-0 flex items-center bg-cover bg-center transition-opacity duration-700 ${
            idx === active ? 'z-10 opacity-100' : 'pointer-events-none z-0 opacity-0'
          }`}
          style={{ backgroundImage: `url(${slide.image})` }}
        >
          <div className="absolute inset-0 bg-gradient-to-r from-[#0B132B]/90 via-[#0B132B]/70 to-[#5B21B6]/35" />
          <div className="relative z-10 mx-auto w-full max-w-7xl px-6 sm:px-16">
            <div className="max-w-2xl">
              <span className="mb-3 inline-block rounded-full border border-[#F5B841]/45 bg-[#F5B841]/15 px-3 py-1 text-xs font-bold tracking-widest text-[#F5B841]">
                {slide.eyebrow}
              </span>
              <h1 className="mb-4 text-3xl font-extrabold leading-tight tracking-tight text-white sm:text-5xl">
                {slide.title}
              </h1>
              <p className="mb-6 text-base text-slate-200 sm:text-lg">{slide.description}</p>
              <div className="flex flex-wrap gap-3">
                <a
                  href={slide.primaryHref}
                  className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#F5B841] to-[#E5A93C] px-6 py-3 text-sm font-bold text-[#0B132B] shadow-lg shadow-amber-500/25 transition hover:-translate-y-0.5"
                >
                  {slide.primaryLabel} &rarr;
                </a>
                <a
                  href={slide.secondaryHref}
                  className="inline-flex items-center rounded-xl border border-white/35 bg-white/15 px-6 py-3 text-sm font-bold text-white backdrop-blur-md transition hover:bg-white/25"
                >
                  {slide.secondaryLabel}
                </a>
              </div>
            </div>
          </div>
        </article>
      ))}

      <button
        type="button"
        onClick={() => goTo(active - 1)}
        aria-label="Previous slide"
        className="absolute left-4 top-1/2 z-20 hidden h-11 w-11 -translate-y-1/2 place-items-center rounded-full border border-white/35 bg-[#0B132B]/60 text-white transition hover:border-[#F5B841] hover:bg-[#5B21B6] sm:grid cursor-pointer"
      >
        <ChevronLeft className="h-5 w-5" />
      </button>

      <button
        type="button"
        onClick={() => goTo(active + 1)}
        aria-label="Next slide"
        className="absolute right-4 top-1/2 z-20 hidden h-11 w-11 -translate-y-1/2 place-items-center rounded-full border border-white/35 bg-[#0B132B]/60 text-white transition hover:border-[#F5B841] hover:bg-[#5B21B6] sm:grid cursor-pointer"
      >
        <ChevronRight className="h-5 w-5" />
      </button>

      <div className="absolute bottom-5 left-1/2 z-20 flex -translate-x-1/2 gap-2">
        {HERO_SLIDES.map((s, idx) => (
          <button
            key={s.title}
            type="button"
            onClick={() => goTo(idx)}
            aria-label={`Go to slide ${idx + 1}`}
            className={`h-2.5 rounded-full transition-all cursor-pointer ${
              idx === active ? 'w-7 bg-[#F5B841]' : 'w-2.5 bg-white/45 hover:bg-white/75'
            }`}
          />
        ))}
      </div>
    </section>
  );
}
