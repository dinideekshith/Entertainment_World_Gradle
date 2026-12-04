import { useState } from 'react';
import { Menu, Star, X } from 'lucide-react';

const NAV_LINKS = [
  { label: 'Home', href: '#top' },
  { label: 'About Us', href: '#about-us' },
  { label: 'Dashboards', href: '#categories' },
  { label: 'Professionals', href: '/actors-login.html' },
  { label: 'Casting', href: '/login.html' },
  { label: 'Vendors', href: '/vendors-login.html' },
  { label: 'Events', href: '/events-login.html' },
  { label: 'Brands', href: '/brands-login.html' },
  { label: 'How It Works', href: '#how-it-works' },
  { label: 'Contact', href: '#contact' },
];

export default function Navbar({ onOpenPortal }) {
  const [menuOpen, setMenuOpen] = useState(false);

  return (
    <header className="sticky top-0 z-50 shadow-sm">
      {/* Dark Navy Top Utility Bar */}
      <div className="hidden bg-[#0B132B] py-1.5 text-xs text-slate-300 sm:block">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4">
          <div className="flex items-center gap-4">
            <span className="font-semibold text-[#F5B841]">The Complete Entertainment Ecosystem</span>
            <a href="mailto:info@entertainmentworld.com" className="hover:text-white transition-colors">
              info@entertainmentworld.com
            </a>
          </div>
          <div className="flex items-center gap-3">
            <a href="/admin-login.html" className="hover:text-white transition-colors">Admin Portal</a>
            <a href="/investor-login.html" className="hover:text-white transition-colors">Investors</a>
            <button
              type="button"
              onClick={() => onOpenPortal('login')}
              className="rounded border border-white/25 px-2.5 py-0.5 font-semibold text-white hover:bg-white/10 transition-colors cursor-pointer"
            >
              Login / Sign In
            </button>
            <button
              type="button"
              onClick={() => onOpenPortal('register')}
              className="rounded bg-[#F5B841] px-2.5 py-0.5 font-semibold text-[#0B132B] hover:brightness-105 transition cursor-pointer"
            >
              Join Now
            </button>
          </div>
        </div>
      </div>

      {/* Crisp White Main Navigation */}
      <nav className="border-b border-slate-200 bg-white/95 backdrop-blur-md" aria-label="Primary Navigation">
        <div className="mx-auto flex min-h-[68px] max-w-7xl items-center justify-between gap-4 px-4">
          <a href="#top" className="flex shrink-0 items-center gap-2.5">
            <span className="grid h-9 w-9 place-items-center rounded-xl bg-gradient-to-br from-[#0B132B] to-[#5B21B6] shadow-md shadow-purple-900/20">
              <Star className="h-4 w-4 fill-[#F5B841] text-[#F5B841]" />
            </span>
            <span className="text-base font-extrabold tracking-tight text-[#0B132B]">
              Entertainment World™
            </span>
          </a>

          {/* Desktop Links */}
          <div className="hidden items-center gap-0.5 lg:flex">
            {NAV_LINKS.map((item) => (
              <a
                key={item.label}
                href={item.href}
                className="whitespace-nowrap rounded-lg px-2 py-1.5 text-[12.5px] font-semibold text-slate-700 transition-colors hover:bg-purple-50 hover:text-[#5B21B6]"
              >
                {item.label}
              </a>
            ))}
          </div>

          <div className="hidden shrink-0 items-center gap-2 lg:flex">
            <button
              type="button"
              onClick={() => onOpenPortal('login')}
              className="rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-xs font-bold text-[#0B132B] transition hover:border-[#5B21B6] hover:text-[#5B21B6] cursor-pointer"
            >
              Login / Sign In
            </button>
            <button
              type="button"
              onClick={() => onOpenPortal('register')}
              className="rounded-lg bg-gradient-to-r from-[#5B21B6] to-[#6C3CE9] px-3.5 py-2 text-xs font-bold text-white shadow-md shadow-purple-700/25 transition hover:-translate-y-0.5 cursor-pointer"
            >
              Join Now
            </button>
          </div>

          {/* Mobile Hamburger */}
          <button
            type="button"
            onClick={() => setMenuOpen((v) => !v)}
            className="grid h-10 w-10 place-items-center rounded-lg border border-slate-200 text-[#0B132B] lg:hidden cursor-pointer"
            aria-label="Toggle Menu"
            aria-expanded={menuOpen}
          >
            {menuOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>

        {/* Mobile Drawer */}
        {menuOpen && (
          <div className="border-t border-slate-200 bg-white px-4 py-4 shadow-lg lg:hidden">
            <div className="flex flex-col gap-1">
              {NAV_LINKS.map((item) => (
                <a
                  key={item.label}
                  href={item.href}
                  onClick={() => setMenuOpen(false)}
                  className="rounded-lg px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-purple-50 hover:text-[#5B21B6]"
                >
                  {item.label}
                </a>
              ))}
              <div className="mt-3 flex gap-2">
                <button
                  type="button"
                  onClick={() => { setMenuOpen(false); onOpenPortal('login'); }}
                  className="flex-1 rounded-lg border border-slate-300 py-2 text-sm font-bold text-[#0B132B]"
                >
                  Login / Sign In
                </button>
                <button
                  type="button"
                  onClick={() => { setMenuOpen(false); onOpenPortal('register'); }}
                  className="flex-1 rounded-lg bg-[#5B21B6] py-2 text-sm font-bold text-white"
                >
                  Join Now
                </button>
              </div>
            </div>
          </div>
        )}
      </nav>
    </header>
  );
}
