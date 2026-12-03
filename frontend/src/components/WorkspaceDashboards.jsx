import { Briefcase, Calendar, DollarSign, Layers, Shield, Star, User, Video } from 'lucide-react';
import { WORKSPACE_DASHBOARDS } from '../data/platformData';

const ICONS = {
  shield: Shield,
  star: Star,
  briefcase: Briefcase,
  calendar: Calendar,
  video: Video,
  layers: Layers,
  user: User,
  dollar: DollarSign,
};

export default function WorkspaceDashboards() {
  return (
    <section id="categories" className="bg-white py-16 sm:py-20">
      <div className="mx-auto max-w-7xl px-4">
        <header className="mx-auto mb-12 max-w-2xl text-center">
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

        <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {WORKSPACE_DASHBOARDS.map((card) => {
            const Icon = ICONS[card.iconName] || Star;
            return (
              <a
                key={card.title}
                href={card.href}
                className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm transition-all duration-300 hover:-translate-y-1.5 hover:border-[#6C3CE9] hover:shadow-xl"
              >
                <div className="h-40 overflow-hidden bg-slate-900">
                  <img
                    src={card.image}
                    alt={`${card.title} Dashboard`}
                    loading="lazy"
                    className="h-full w-full object-cover object-[center_20%] transition-transform duration-500 group-hover:scale-105"
                  />
                </div>
                <div className="flex flex-1 flex-col p-5">
                  <div className="mb-3 flex items-center justify-between gap-2">
                    <span className={`grid h-9 w-9 shrink-0 place-items-center rounded-xl ${card.iconBg}`}>
                      <Icon className="h-4 w-4" />
                    </span>
                    <span className="truncate rounded-full border border-slate-200 bg-slate-50 px-2.5 py-1 text-[10px] font-bold tracking-wider text-slate-600">
                      {card.pill}
                    </span>
                  </div>
                  <h3 className="mb-1.5 text-lg font-extrabold text-[#0B132B]">{card.title}</h3>
                  <p className="mb-4 flex-1 text-xs leading-relaxed text-slate-600">{card.description}</p>
                  <span className="text-xs font-bold text-[#C8153F] group-hover:underline">
                    {card.cta} &rarr;
                  </span>
                </div>
              </a>
            );
          })}
        </div>
      </div>
    </section>
  );
}
