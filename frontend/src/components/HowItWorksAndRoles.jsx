import { useEffect, useRef, useState } from 'react';
import { ALTERNATING_ROLES, HOW_IT_WORKS_STEPS } from '../data/platformData';

const STAKEHOLDERS = [
  ['Professionals', 'Verified actors, models, directors, singers, and crew'],
  ['Casting Agencies', 'Structured audition pipelines and talent shortlisting'],
  ['Production Houses', 'End-to-end crew, studio, and investor coordination'],
  ['Event Organizers', 'Live shows, concerts, award nights, and ticketing'],
  ['Venue Vendors', 'Studios, banquet halls, convention centers, and sets'],
  ['Service Vendors', 'Camera, lighting, audio, costume, catering, and logistics'],
  ['Brands & Influencers', 'Sponsored campaigns, ads, and creator partnerships'],
];

function AlternatingRoleRow({ role }) {
  const [progress, setProgress] = useState(0);
  const rowRef = useRef(null);

  useEffect(() => {
    const update = () => {
      const el = rowRef.current;
      if (!el) return;
      const rect = el.getBoundingClientRect();
      const vh = window.innerHeight || 800;
      const raw = (vh * 1.02 - rect.top) / (vh * 0.85);
      const clamped = Math.min(1, Math.max(0, raw));
      const eased = 1 - Math.pow(1 - clamped, 3);
      setProgress(eased);
    };
    update();
    window.addEventListener('scroll', update, { passive: true });
    window.addEventListener('resize', update, { passive: true });
    return () => {
      window.removeEventListener('scroll', update);
      window.removeEventListener('resize', update);
    };
  }, []);

  const dir = role.reverse ? 1 : -1;
  const offsetPx = Math.round((1 - progress) * 380 * dir);
  const opacityVal = Math.min(1, 0.15 + progress * 0.85);

  return (
    <article ref={rowRef} className="grid items-center gap-8 overflow-hidden md:grid-cols-2">
      <div
        style={{
          transform: `translate3d(${offsetPx}px, 0, 0)`,
          opacity: opacityVal,
          transition: 'transform 750ms cubic-bezier(0.22, 1, 0.36, 1), opacity 650ms ease-out',
        }}
        className={`flex items-end justify-center ${role.reverse ? 'md:order-2' : ''}`}
      >
        <img
          src={role.image}
          alt={role.tag}
          loading="lazy"
          className="h-[360px] w-auto max-w-full object-contain drop-shadow-[0_24px_34px_rgba(15,23,42,0.18)] sm:h-[400px]"
        />
      </div>
      <div>
        <span className="mb-2 inline-block text-xs font-extrabold tracking-widest text-[#D97706]">
          {role.tag}
        </span>
        <h3 className="mb-3 text-2xl font-extrabold text-[#0B132B] sm:text-3xl">{role.title}</h3>
        <p className="mb-5 text-slate-600">{role.description}</p>
        <a
          href={role.href}
          className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#5B21B6] to-[#6C3CE9] px-5 py-2.5 text-sm font-bold text-white shadow-md shadow-purple-700/20 transition hover:-translate-y-0.5"
        >
          {role.cta} &rarr;
        </a>
      </div>
    </article>
  );
}

export default function HowItWorksAndRoles() {
  const [slideProgress, setSlideProgress] = useState(0);
  const sectionRef = useRef(null);

  useEffect(() => {
    const updateSlide = () => {
      const el = sectionRef.current;
      if (!el) return;
      const rect = el.getBoundingClientRect();
      const vh = window.innerHeight || 800;
      const raw = (vh * 1.05 - rect.top) / (vh * 0.95);
      const clamped = Math.min(1, Math.max(0, raw));
      const eased = 1 - Math.pow(1 - clamped, 3);
      setSlideProgress(eased);
    };

    updateSlide();
    window.addEventListener('scroll', updateSlide, { passive: true });
    window.addEventListener('resize', updateSlide, { passive: true });
    return () => {
      window.removeEventListener('scroll', updateSlide);
      window.removeEventListener('resize', updateSlide);
    };
  }, []);

  const offsetPx = Math.round((1 - slideProgress) * -460);
  const opacityVal = Math.min(1, 0.15 + slideProgress * 0.85);

  return (
    <>
      {/* How Entertainment World Works */}
      <section
        id="how-it-works"
        ref={sectionRef}
        className="overflow-hidden bg-slate-50/65 py-16 sm:py-20"
      >
        <div className="mx-auto grid max-w-7xl items-center gap-6 px-4 lg:grid-cols-12">
          <div
            style={{
              transform: `translate3d(${offsetPx}px, 0, 0)`,
              opacity: opacityVal,
              transition: 'transform 750ms cubic-bezier(0.22, 1, 0.36, 1), opacity 650ms ease-out',
            }}
            className="flex items-end justify-center lg:col-span-5"
          >
            <img
              src="/images/home/musician-guitar-cutout.png"
              alt="Musician with guitar"
              loading="lazy"
              className="h-[520px] w-auto max-w-none object-contain drop-shadow-[0_26px_38px_rgba(15,23,42,0.20)] sm:h-[580px] lg:h-[620px]"
            />
          </div>

          <div className="flex flex-col justify-center lg:col-span-7">
            <span className="mb-2 inline-block text-xs font-extrabold tracking-widest text-[#5B21B6]">
              SIMPLE WORKFLOW
            </span>
            <h2 className="mb-3 text-3xl font-extrabold text-[#0B132B] sm:text-4xl">
              How Entertainment World Works
            </h2>
            <p className="mb-6 text-slate-600">
              From building your verified industry presence to closing production bookings and brand deals, every step happens in one structured platform.
            </p>
            <ol className="space-y-4">
              {HOW_IT_WORKS_STEPS.map((step) => (
                <li
                  key={step.num}
                  className="flex items-start gap-4 rounded-xl border border-slate-200 bg-white p-4 shadow-sm"
                >
                  <span className="grid h-9 w-9 shrink-0 place-items-center rounded-lg bg-gradient-to-br from-[#5B21B6] to-[#6C3CE9] text-xs font-extrabold text-white">
                    {step.num}
                  </span>
                  <div>
                    <h3 className="text-base font-bold text-[#0B132B]">{step.title}</h3>
                    <p className="text-sm text-slate-600">{step.description}</p>
                  </div>
                </li>
              ))}
            </ol>
          </div>
        </div>
      </section>

      {/* Triangle Pillars & Alternating Role Sections */}
      <section id="roles" className="bg-white/70 py-16 sm:py-20">
        <div className="mx-auto max-w-7xl px-4">
          <header className="mx-auto mb-12 max-w-2xl text-center">
            <span className="mb-2 inline-block text-xs font-extrabold tracking-widest text-[#5B21B6]">
              THE ENTERTAINMENT ECOSYSTEM
            </span>
            <h2 className="mb-3 text-3xl font-extrabold text-[#0B132B] sm:text-4xl">
              Built for Talent, Production Seekers &amp; Service Enablers
            </h2>
            <p className="text-slate-600">
              Inspired by a balanced three-pillar marketplace connecting creators, opportunity providers, and production infrastructure.
            </p>
          </header>

          <div className="mb-14 grid grid-cols-1 gap-6 md:grid-cols-3">
            <div className="rounded-2xl border border-slate-200 border-t-4 border-t-[#0B132B] bg-slate-50 p-6">
              <span className="mb-2 inline-block text-[11px] font-extrabold tracking-wider text-[#5B21B6]">
                PILLAR 01 &bull; TALENT
              </span>
              <h3 className="mb-2 text-lg font-bold text-[#0B132B]">Creators &amp; Performers</h3>
              <p className="text-sm text-slate-600">
                Actors, models, singers, dancers, directors, and influencers showcasing verified portfolios.
              </p>
            </div>
            <div className="rounded-2xl border border-slate-200 border-t-4 border-t-[#5B21B6] bg-slate-50 p-6">
              <span className="mb-2 inline-block text-[11px] font-extrabold tracking-wider text-[#5B21B6]">
                PILLAR 02 &bull; SEEKERS
              </span>
              <h3 className="mb-2 text-lg font-bold text-[#0B132B]">Studios, Events &amp; Brands</h3>
              <p className="text-sm text-slate-600">
                Casting houses, production companies, event organizers, and brands hiring verified talent.
              </p>
            </div>
            <div className="rounded-2xl border border-slate-200 border-t-4 border-t-[#D97706] bg-slate-50 p-6">
              <span className="mb-2 inline-block text-[11px] font-extrabold tracking-wider text-[#D97706]">
                PILLAR 03 &bull; ENABLERS
              </span>
              <h3 className="mb-2 text-lg font-bold text-[#0B132B]">Venues &amp; Production Vendors</h3>
              <p className="text-sm text-slate-600">
                Sound, camera, lighting, set decor, and venue partners powering every shoot and live show.
              </p>
            </div>
          </div>

          <div className="space-y-12">
            {ALTERNATING_ROLES.map((role) => (
              <AlternatingRoleRow key={role.tag} role={role} />
            ))}
          </div>
        </div>
      </section>

      {/* Networking & Collaboration */}
      <section id="about-us" className="bg-slate-50 py-16 sm:py-20">
        <div className="mx-auto grid max-w-7xl items-center gap-10 px-4 lg:grid-cols-12">
          <div className="lg:col-span-7">
            <span className="mb-2 inline-block text-xs font-extrabold tracking-widest text-[#5B21B6]">
              NETWORKING &amp; COLLABORATION
            </span>
            <h2 className="mb-3 text-3xl font-extrabold text-[#0B132B] sm:text-4xl">
              One Connected Network Across Every Entertainment Stakeholder
            </h2>
            <p className="mb-6 text-slate-600">
              Entertainment World bridges the gap between creative talent, production leadership, live event execution, and commercial brand sponsorships.
            </p>
            <ul className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              {STAKEHOLDERS.map(([title, desc]) => (
                <li key={title} className="rounded-xl border border-slate-200 bg-white p-3.5 shadow-sm">
                  <strong className="block text-sm font-bold text-[#0B132B]">{title}</strong>
                  <span className="text-xs text-slate-600">{desc}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="overflow-hidden rounded-2xl border border-slate-200 bg-[#0B132B] shadow-xl lg:col-span-5">
            <img
              src="/images/studio-galaxy-stage.jpg"
              alt="Connected entertainment network"
              loading="lazy"
              className="h-56 w-full object-cover"
            />
            <div className="p-6 text-white">
              <span className="mb-1 inline-block text-[11px] font-bold tracking-wider text-[#F5B841]">
                VERIFIED CONNECTIONS
              </span>
              <h3 className="mb-2 text-lg font-bold">Direct, Mutual &amp; Transparent Collaboration</h3>
              <p className="text-sm text-slate-300">
                Every connection request, audition invite, and vendor quotation is tracked inside dedicated role dashboards.
              </p>
            </div>
          </div>
        </div>
      </section>
    </>
  );
}
