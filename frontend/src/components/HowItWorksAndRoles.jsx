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

export default function HowItWorksAndRoles() {
  return (
    <>
      {/* How Entertainment World Works */}
      <section id="how-it-works" className="bg-slate-50 py-16 sm:py-20">
        <div className="mx-auto grid max-w-7xl items-center gap-12 px-4 lg:grid-cols-2">
          <div className="relative">
            <img
              src="/images/tour/tour-step2.jpg"
              alt="Entertainment World studio workflow"
              loading="lazy"
              className="h-[420px] w-full rounded-2xl object-cover shadow-xl"
            />
            <div className="absolute bottom-5 left-5 right-5 rounded-xl border border-[#F5B841]/40 bg-[#0B132B]/90 p-4 text-white backdrop-blur-md">
              <strong className="block text-sm font-bold text-[#F5B841]">Verified Onboarding</strong>
              <span className="text-xs text-slate-300">
                Role-based workspaces for talent, studios, vendors &amp; brands.
              </span>
            </div>
          </div>

          <div>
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
      <section id="roles" className="bg-white py-16 sm:py-20">
        <div className="mx-auto max-w-7xl px-4">
          <header className="mx-auto mb-12 max-w-2xl text-center">
            <span className="mb-2 inline-block text-xs font-extrabold tracking-widest text-[#5B21B6]">
              THE ENTERTAINMENT ECOSYSTEM
            </span>
            <h2 className="mb-3 text-3xl font-extrabold text-[#0B132B] sm:text-4xl">
              Built for Talent, Production Seekers &amp; Service Enablers
            </h2>
            <p className="text-slate-600">
              A balanced three-pillar marketplace connecting creators, opportunity providers, and production infrastructure.
            </p>
          </header>

          <div className="mb-14 grid grid-cols-1 gap-5 md:grid-cols-3">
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
              <article key={role.tag} className="grid items-center gap-8 md:grid-cols-2">
                <div className={role.reverse ? 'md:order-2' : ''}>
                  <img
                    src={role.image}
                    alt={role.tag}
                    loading="lazy"
                    className="h-80 w-full rounded-2xl object-cover object-[center_20%] shadow-lg"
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

          <div className="grid gap-4 lg:col-span-5">
            <img
              src="/images/tour/tour-step3.jpg"
              alt="Production team collaborating on set"
              loading="lazy"
              className="h-52 w-full rounded-2xl object-cover shadow-lg"
            />
            <img
              src="/images/tour/tour-step4.jpg"
              alt="Live stage and entertainment networking"
              loading="lazy"
              className="h-52 w-full rounded-2xl object-cover shadow-lg"
            />
          </div>
        </div>
      </section>
    </>
  );
}
