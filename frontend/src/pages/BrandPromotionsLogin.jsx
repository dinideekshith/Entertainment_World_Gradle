import { useEffect, useState } from 'react';
import { ArrowLeft, ChevronLeft, ChevronRight, Play, Rocket, Sparkles, Star, X } from 'lucide-react';
import RocketPilotIllustration from '../components/RocketPilotIllustration';
import '../styles/brand-rocket-login.css';

const API_BASE = '/api/auth/brands';
const ROLE = 'BRAND';

const BRAND_SLIDES = [
  {
    tag: 'Campaigns & Direct Hire',
    title: 'Launch Ad Shoots, Review Pitches & Hire Creators',
    description:
      'Post multi-slot campaigns, review Applicant Inbox pitches, and manage shoot coordinates seamlessly in one workspace.',
    image: '/images/vendor-slide-1.jpg',
    primaryLabel: 'Try Direct Hire Demo',
    primaryHref: '/brands-login.html?demo=direct-hire',
    secondaryLabel: 'View Campaign Post',
    secondaryHref: '/brands-login.html?demo=campaigns',
  },
  {
    tag: 'Creators & Influencer Squads',
    title: 'Discover Talent, Shortlist & Build Influencer Teams',
    description:
      'Search verified actors and influencers, save shortlists to your Wishlist, and coordinate team group chats with real-time messaging.',
    image: '/images/vendor-slide-2.jpg',
    primaryLabel: 'Explore Creator Directory',
    primaryHref: '/brands-login.html?demo=talents',
    secondaryLabel: 'Try Team Builder',
    secondaryHref: '/brands-login.html?demo=team-builder',
  },
  {
    tag: 'Razorpay Escrow & 0% Commission',
    title: 'Secure Payments, GST Invoices & Brand Promo Videos',
    description:
      'Fund campaigns securely with Razorpay Checkout, download GST-compliant invoices, and showcase brand promotional reels.',
    image: '/images/vendor-slide-3.jpg',
    primaryLabel: 'View Payments Demo',
    primaryHref: '/brands-login.html?demo=billing',
    secondaryLabel: 'See Plans',
    secondaryHref: '/brands-login.html?demo=subscription',
  },
  {
    tag: 'Analytics & Audience Insights',
    title: 'Track Campaign ROI, Engagement & Creator Performance',
    description:
      'Monitor plan quotas, campaign reach, engagement rates, and audience demographics with real-time dashboards and exportable reports.',
    image: '/images/tour/tour-step2.jpg',
    primaryLabel: 'View Analytics Demo',
    primaryHref: '/brands-login.html?demo=analytics',
    secondaryLabel: 'Dedicated Support',
    secondaryHref: '/brands-login.html?demo=support',
  },
];

export default function BrandPromotionsLogin() {
  const [stage, setStage] = useState('welcome'); // 'welcome' | 'auth'
  const [launching, setLaunching] = useState(false);
  const [activeTab, setActiveTab] = useState('login'); // 'login' | 'register'
  const [slideIdx, setSlideIdx] = useState(0);
  const [slidePaused, setSlidePaused] = useState(false);

  const [status, setStatus] = useState({ text: '', type: '' });
  const [busy, setBusy] = useState(false);

  // Sign In state
  const [loginEmail, setLoginEmail] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [showLoginPw, setShowLoginPw] = useState(false);

  // Sign Up state
  const [regName, setRegName] = useState('');
  const [regOrg, setRegOrg] = useState('');
  const [regEmail, setRegEmail] = useState('');
  const [regPhone, setRegPhone] = useState('');
  const [regAddress, setRegAddress] = useState('');
  const [regDocType, setRegDocType] = useState('');
  const [regDocNumber, setRegDocNumber] = useState('');
  const [regDocFile, setRegDocFile] = useState(null);
  const [regPassword, setRegPassword] = useState('');
  const [regConfirm, setRegConfirm] = useState('');
  const [showRegPw, setShowRegPw] = useState(false);
  const [showRegConfirmPw, setShowRegConfirmPw] = useState(false);

  // Modals: Video Tour, OTP, Forgot Password, Terms
  const [tourOpen, setTourOpen] = useState(false);
  const [tourChapter, setTourChapter] = useState(0);
  const [otpOpen, setOtpOpen] = useState(false);
  const [otpCode, setOtpCode] = useState('');
  const [otpMsg, setOtpMsg] = useState('');
  const [fpOpen, setFpOpen] = useState(false);
  const [fpStep, setFpStep] = useState(1);
  const [fpEmail, setFpEmail] = useState('');
  const [fpOtp, setFpOtp] = useState('');
  const [fpNewPw, setFpNewPw] = useState('');
  const [fpMsg, setFpMsg] = useState({ text: '', ok: true });
  const [termsOpen, setTermsOpen] = useState(false);

  useEffect(() => {
    if (slidePaused) return undefined;
    const t = window.setInterval(() => {
      setSlideIdx((prev) => (prev + 1) % BRAND_SLIDES.length);
    }, 5000);
    return () => window.clearInterval(t);
  }, [slidePaused]);

  const triggerRocketLaunch = (targetTab = 'login') => {
    if (launching) return;
    setStatus({ text: '', type: '' });
    setLaunching(true);
    window.setTimeout(() => {
      setActiveTab(targetTab);
      setStage('auth');
    }, 520);
  };

  const returnToWelcome = () => {
    setStatus({ text: '', type: '' });
    setLaunching(false);
    setStage('welcome');
  };

  async function parseJsonSafe(res) {
    const ct = res.headers.get('content-type') || '';
    if (ct.includes('application/json')) return res.json().catch(() => ({}));
    const text = await res.text().catch(() => '');
    const cleaned = text.replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim();
    return cleaned ? { message: cleaned.slice(0, 220) } : {};
  }

  const handleLoginSubmit = async (e) => {
    e.preventDefault();
    const email = loginEmail.trim();
    if (!email || !loginPassword) {
      setStatus({ text: 'Please enter both Brand Email and Password.', type: 'error' });
      return;
    }
    setBusy(true);
    setStatus({ text: '', type: '' });
    try {
      const res = await fetch(`${API_BASE}/login`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password: loginPassword }),
      });
      const data = await parseJsonSafe(res);
      if (!res.ok || data.success === false) {
        setStatus({ text: data.message || data.error || `Login failed (${res.status}).`, type: 'error' });
        return;
      }
      sessionStorage.setItem(
        `ew_session_${ROLE}`,
        JSON.stringify({
          fullName: data.fullName,
          email: data.email,
          role: data.role,
          profilePhotoUrl: data.profilePhotoUrl || '',
        })
      );
      setStatus({ text: data.message || 'Sign in successful! Redirecting...', type: 'success' });
      window.location.href = data.redirectUrl || '/dashboards/brands.html';
    } catch {
      setStatus({ text: 'Unable to reach the server. Please try again.', type: 'error' });
    } finally {
      setBusy(false);
    }
  };

  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    if (
      !regName.trim() ||
      !regOrg.trim() ||
      !regEmail.trim() ||
      !regPhone.trim() ||
      !regAddress.trim() ||
      !regDocType ||
      !regDocNumber.trim()
    ) {
      setStatus({ text: 'Please fill in all mandatory Brand & Verification fields.', type: 'error' });
      return;
    }
    if (!regDocFile) {
      setStatus({ text: 'Please upload a verification document (PDF / Image).', type: 'error' });
      return;
    }
    if (regPassword.length < 6) {
      setStatus({ text: 'Password must be at least 6 characters.', type: 'error' });
      return;
    }
    if (regPassword !== regConfirm) {
      setStatus({ text: 'Passwords do not match.', type: 'error' });
      return;
    }

    setBusy(true);
    setStatus({ text: '', type: '' });
    try {
      const res = await fetch('/api/auth/otp/send', {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: regEmail.trim(), role: ROLE }),
      });
      const data = await parseJsonSafe(res);
      if (!res.ok || data.success === false) {
        setStatus({ text: data.message || 'Unable to send verification OTP.', type: 'error' });
        return;
      }
      setOtpCode('');
      setOtpMsg(`Verification code sent to ${regEmail.trim()}.`);
      setOtpOpen(true);
    } catch {
      setStatus({ text: 'Unable to reach OTP service. Please try again.', type: 'error' });
    } finally {
      setBusy(false);
    }
  };

  const handleVerifyOtpAndRegister = async (e) => {
    e.preventDefault();
    if (!otpCode.trim()) {
      setOtpMsg('Please enter the verification code.');
      return;
    }
    setBusy(true);
    try {
      const vRes = await fetch('/api/auth/otp/verify', {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: regEmail.trim(), role: ROLE, otp: otpCode.trim() }),
      });
      const vData = await parseJsonSafe(vRes);
      if (!vRes.ok || vData.success === false) {
        setOtpMsg(vData.message || 'Invalid or expired OTP.');
        return;
      }

      const fd = new FormData();
      fd.append('fullName', regName.trim());
      fd.append('organizationName', regOrg.trim());
      fd.append('email', regEmail.trim());
      fd.append('mobile', regPhone.trim());
      fd.append('address', regAddress.trim());
      fd.append('documentType', regDocType);
      fd.append('documentNumber', regDocNumber.trim());
      fd.append('documentFile', regDocFile);
      fd.append('password', regPassword);

      const rRes = await fetch(`${API_BASE}/register`, { method: 'POST', credentials: 'include', body: fd });
      const rData = await parseJsonSafe(rRes);
      setOtpOpen(false);
      if (!rRes.ok || rData.success === false) {
        setStatus({ text: rData.message || 'Registration failed.', type: 'error' });
        return;
      }
      setLoginEmail(rData.email || regEmail.trim());
      setRegPassword('');
      setRegConfirm('');
      setActiveTab('login');
      setStatus({
        text: rData.message || 'Submitted for Admin Verification. You can sign in once approved.',
        type: 'success',
      });
    } catch {
      setOtpMsg('Unable to complete registration right now.');
    } finally {
      setBusy(false);
    }
  };

  const handleFpSend = async () => {
    if (!fpEmail.trim()) {
      setFpMsg({ text: 'Please enter your Brand Email.', ok: false });
      return;
    }
    const res = await fetch('/api/auth/otp/forgot/send', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: fpEmail.trim(), role: ROLE }),
    });
    const data = await parseJsonSafe(res);
    if (!res.ok || data.success === false) {
      setFpMsg({ text: data.message || 'Failed to send reset OTP.', ok: false });
      return;
    }
    setFpStep(2);
    setFpMsg({ text: data.message || 'Reset OTP sent to your email.', ok: true });
  };

  const handleFpVerify = async () => {
    const res = await fetch('/api/auth/otp/forgot/verify', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: fpEmail.trim(), role: ROLE, otp: fpOtp.trim() }),
    });
    const data = await parseJsonSafe(res);
    if (!res.ok || data.success === false) {
      setFpMsg({ text: data.message || 'Invalid OTP.', ok: false });
      return;
    }
    setFpStep(3);
    setFpMsg({ text: 'OTP verified. Enter your new password.', ok: true });
  };

  const handleFpReset = async (e) => {
    e.preventDefault();
    const res = await fetch('/api/auth/otp/forgot/reset', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: fpEmail.trim(), role: ROLE, newPassword: fpNewPw }),
    });
    const data = await parseJsonSafe(res);
    if (!res.ok || data.success === false) {
      setFpMsg({ text: data.message || 'Reset failed.', ok: false });
      return;
    }
    setFpOpen(false);
    setFpStep(1);
    setLoginEmail(fpEmail.trim());
    setActiveTab('login');
    setStatus({ text: data.message || 'Password updated. You can sign in now.', type: 'success' });
  };

  const slide = BRAND_SLIDES[slideIdx];

  return (
    <div className="ew-br-page">
      <div className="ew-br-ambient is-1" aria-hidden="true" />
      <div className="ew-br-ambient is-2" aria-hidden="true" />

      <main className="ew-br-card" data-stage={stage}>
        {/* CURVED PURPLE / VIOLET GRADIENT PANEL */}
        <aside className="ew-br-purple-pane" aria-label="Brand Promotions portal overview">
          {/* Header Lockup */}
          <div className="relative z-10 flex items-center justify-between gap-3">
            <a
              href="/"
              className="inline-flex items-center gap-1.5 rounded-full border border-white/25 bg-white/10 px-3 py-1.5 text-xs font-bold text-white backdrop-blur-sm transition hover:bg-white/20"
            >
              <ArrowLeft className="h-3.5 w-3.5" /> All Modules
            </a>

            <div className="flex items-center gap-2.5">
              <span className="grid h-9 w-9 place-items-center rounded-xl bg-white/15 ring-1 ring-white/25">
                <Star className="h-4 w-4 fill-[#FBBF24] text-[#FBBF24]" />
              </span>
              <div className="leading-tight">
                <span className="block text-sm font-extrabold text-white">Entertainment World</span>
                <span className="block text-[10px] font-bold tracking-widest text-pink-200">
                  BRAND PROMOTIONS PORTAL
                </span>
              </div>
            </div>
          </div>

          {/* Center Content: Welcome Rocket OR 4-Slide Brand Carousel */}
          {stage === 'welcome' ? (
            <div className="relative z-10 my-auto flex flex-col items-center text-center">
              <RocketPilotIllustration launching={launching} />
              <span className="mt-2 inline-flex items-center gap-1.5 rounded-full border border-pink-300/40 bg-pink-500/20 px-3.5 py-1 text-[11px] font-bold tracking-wider text-pink-100">
                <Sparkles className="h-3.5 w-3.5" /> Campaigns &amp; Direct Hire
              </span>
              <h2 className="mt-2.5 text-2xl font-extrabold text-white">
                Launch Ad Shoots, Review Pitches &amp; Hire Creators
              </h2>
            </div>
          ) : (
            <div
              className="ew-br-reveal relative z-10 my-5 flex flex-1 flex-col justify-center overflow-hidden rounded-2xl border border-white/20 bg-slate-950/35 p-6 backdrop-blur-md"
              onMouseEnter={() => setSlidePaused(true)}
              onMouseLeave={() => setSlidePaused(false)}
            >
              <img
                src={slide.image}
                alt={slide.tag}
                className="pointer-events-none absolute inset-0 h-full w-full object-cover opacity-25 transition-opacity duration-500"
              />
              <div className="relative z-10 text-center">
                <span className="mb-3 inline-block rounded-full border border-pink-300/50 bg-rose-500/25 px-3.5 py-1 text-[11px] font-bold uppercase tracking-wider text-pink-100">
                  {slide.tag}
                </span>
                <h2 className="mb-3 text-2xl font-extrabold leading-tight text-white">{slide.title}</h2>
                <p className="mx-auto mb-5 max-w-md text-xs leading-relaxed text-purple-100 sm:text-sm">
                  {slide.description}
                </p>
                <div className="flex flex-wrap justify-center gap-2.5">
                  <button
                    type="button"
                    onClick={() => {
                      window.location.href = slide.primaryHref;
                    }}
                    className="rounded-xl bg-gradient-to-r from-[#E11D48] to-[#BE123C] px-4 py-2.5 text-xs font-bold text-white shadow-lg shadow-rose-900/35 transition hover:-translate-y-0.5 cursor-pointer"
                  >
                    {slide.primaryLabel}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      window.location.href = slide.secondaryHref;
                    }}
                    className="rounded-xl border border-white/30 bg-white/10 px-4 py-2.5 text-xs font-bold text-white transition hover:bg-white/20 cursor-pointer"
                  >
                    {slide.secondaryLabel}
                  </button>
                </div>
              </div>

              <button
                type="button"
                onClick={() => setSlideIdx((prev) => (prev - 1 + BRAND_SLIDES.length) % BRAND_SLIDES.length)}
                aria-label="Previous slide"
                className="absolute left-2.5 top-1/2 z-20 grid h-8 w-8 -translate-y-1/2 place-items-center rounded-full border border-white/25 bg-slate-900/50 text-white transition hover:bg-rose-600 cursor-pointer"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={() => setSlideIdx((prev) => (prev + 1) % BRAND_SLIDES.length)}
                aria-label="Next slide"
                className="absolute right-2.5 top-1/2 z-20 grid h-8 w-8 -translate-y-1/2 place-items-center rounded-full border border-white/25 bg-slate-900/50 text-white transition hover:bg-rose-600 cursor-pointer"
              >
                <ChevronRight className="h-4 w-4" />
              </button>

              <div className="relative z-20 mt-5 flex justify-center gap-1.5">
                {BRAND_SLIDES.map((s, idx) => (
                  <button
                    key={s.tag}
                    type="button"
                    onClick={() => setSlideIdx(idx)}
                    aria-label={`Slide ${idx + 1}: ${s.tag}`}
                    className={`h-2 rounded-full transition-all cursor-pointer ${
                      idx === slideIdx ? 'w-6 bg-rose-400' : 'w-2 bg-white/40 hover:bg-white/70'
                    }`}
                  />
                ))}
              </div>
            </div>
          )}

          {/* Video Tour Card (Bottom of Purple Panel) */}
          <button
            type="button"
            onClick={() => {
              setTourChapter(0);
              setTourOpen(true);
            }}
            className="relative z-10 flex w-full items-center gap-3 rounded-2xl border border-white/20 bg-white/10 p-3 text-left backdrop-blur-md transition hover:bg-white/20 cursor-pointer"
          >
            <img
              src="/images/tour/tour-step2.jpg"
              alt="Brand Promotions Video Tour preview"
              className="h-12 w-16 shrink-0 rounded-xl object-cover"
            />
            <div className="min-w-0 flex-1">
              <span className="block text-[10px] font-extrabold tracking-widest text-amber-300">
                VIDEO TOUR &bull; 0:28
              </span>
              <strong className="block truncate text-sm font-bold text-white">Watch Brand Portal Tour</strong>
              <span className="block truncate text-xs text-purple-100">See how Brands &amp; Creators collaborate</span>
            </div>
            <span className="grid h-9 w-9 shrink-0 place-items-center rounded-full bg-rose-500 text-white shadow-md">
              <Play className="h-4 w-4 fill-white" />
            </span>
          </button>
        </aside>

        {/* WHITE FORM / WELCOME PANE */}
        <section className="ew-br-form-pane" aria-label="Brand Promotions authentication">
          {stage === 'welcome' ? (
            <div className="ew-br-reveal">
              <span className="mb-3 inline-block rounded-full bg-rose-50 px-3.5 py-1 text-xs font-bold text-rose-600">
                Brands &bull; Agencies &bull; D2C Marketers
              </span>
              <h1 className="mb-2 text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl">
                Entertainment World
              </h1>
              <p className="mb-2 text-xs font-extrabold tracking-widest text-purple-700">
                BRAND PROMOTIONS PORTAL
              </p>
              <p className="mb-6 text-sm leading-relaxed text-slate-600">
                Post multi-slot campaigns, review Applicant Inbox pitches, and manage shoot coordinates seamlessly in one workspace.
              </p>

              <div className="space-y-3">
                <button
                  type="button"
                  onClick={() => triggerRocketLaunch('login')}
                  disabled={launching}
                  className="flex w-full items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-[#5B21B6] via-[#7C3AED] to-[#EC4899] py-3.5 text-sm font-bold text-white shadow-lg shadow-purple-600/25 transition hover:-translate-y-0.5 cursor-pointer"
                >
                  <Rocket className="h-4 w-4" />
                  {launching ? 'Launching Workspace...' : 'Sign In'}
                </button>
                <button
                  type="button"
                  onClick={() => triggerRocketLaunch('register')}
                  disabled={launching}
                  className="w-full rounded-xl border border-purple-200 bg-purple-50/70 py-3.5 text-sm font-bold text-purple-900 transition hover:bg-purple-100 cursor-pointer"
                >
                  Sign Up
                </button>
              </div>
            </div>
          ) : (
            <div className="ew-br-reveal">
              <div className="mb-3 flex items-center justify-between">
                <span className="inline-block rounded-full bg-rose-50 px-3 py-1 text-[11px] font-bold text-rose-600">
                  Brands &bull; Agencies &bull; D2C Marketers
                </span>
                <button
                  type="button"
                  onClick={returnToWelcome}
                  className="inline-flex items-center gap-1 rounded-lg border border-purple-200 px-2.5 py-1 text-[11px] font-bold text-purple-700 transition hover:bg-purple-50 cursor-pointer"
                >
                  <Rocket className="h-3 w-3" /> Welcome
                </button>
              </div>

              <h2 className="text-2xl font-extrabold text-slate-900">Sign in to your workspace</h2>
              <p className="mb-4 text-xs text-slate-600">
                Access your Brand Promotions Dashboard or register your brand.
              </p>

              {/* Sign In / Sign Up Tabs */}
              <div className="mb-4 grid grid-cols-2 rounded-xl bg-slate-100 p-1" role="tablist">
                <button
                  type="button"
                  role="tab"
                  aria-selected={activeTab === 'login'}
                  onClick={() => {
                    setStatus({ text: '', type: '' });
                    setActiveTab('login');
                  }}
                  className={`rounded-lg py-2 text-xs font-bold transition cursor-pointer ${
                    activeTab === 'login'
                      ? 'bg-white text-rose-600 shadow-sm'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  Sign In
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={activeTab === 'register'}
                  onClick={() => {
                    setStatus({ text: '', type: '' });
                    setActiveTab('register');
                  }}
                  className={`rounded-lg py-2 text-xs font-bold transition cursor-pointer ${
                    activeTab === 'register'
                      ? 'bg-white text-rose-600 shadow-sm'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  Sign Up
                </button>
              </div>

              {status.text && (
                <div
                  role="alert"
                  className={`mb-3 rounded-xl border px-3.5 py-2.5 text-xs font-semibold ${
                    status.type === 'error'
                      ? 'border-rose-200 bg-rose-50 text-rose-700'
                      : 'border-emerald-200 bg-emerald-50 text-emerald-700'
                  }`}
                >
                  {status.text}
                </div>
              )}

              {activeTab === 'login' ? (
                <form key="login" onSubmit={handleLoginSubmit} className="ew-br-reveal space-y-3.5" noValidate>
                  <div>
                    <label htmlFor="br-login-email" className="mb-1 block text-xs font-bold text-slate-700">
                      Brand Email
                    </label>
                    <input
                      id="br-login-email"
                      type="email"
                      value={loginEmail}
                      onChange={(e) => setLoginEmail(e.target.value)}
                      placeholder="team@yourbrand.com"
                      required
                      className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm outline-none focus:border-purple-600 focus:bg-white"
                    />
                  </div>
                  <div>
                    <label htmlFor="br-login-pw" className="mb-1 block text-xs font-bold text-slate-700">
                      Password
                    </label>
                    <div className="relative">
                      <input
                        id="br-login-pw"
                        type={showLoginPw ? 'text' : 'password'}
                        value={loginPassword}
                        onChange={(e) => setLoginPassword(e.target.value)}
                        placeholder="Enter password"
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 pr-16 text-sm outline-none focus:border-purple-600 focus:bg-white"
                      />
                      <button
                        type="button"
                        onClick={() => setShowLoginPw((v) => !v)}
                        className="absolute right-3 top-1/2 -translate-y-1/2 text-xs font-bold text-slate-500 hover:text-purple-700 cursor-pointer"
                      >
                        {showLoginPw ? 'Hide' : 'Show'}
                      </button>
                    </div>
                  </div>

                  <div
                    onClick={() => {
                      setLoginEmail('brand@entertainmentworld.com');
                      setLoginPassword('brand123');
                    }}
                    className="cursor-pointer rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900 transition hover:bg-amber-100/70"
                    title="Click to fill Demo Brand Account"
                  >
                    <strong>Demo Brand Account:</strong>
                    <br />
                    Email: <code>brand@entertainmentworld.com</code>
                    <br />
                    Password: <code>brand123</code>
                  </div>

                  <div className="flex justify-end">
                    <button
                      type="button"
                      onClick={() => {
                        setFpStep(1);
                        setFpMsg({ text: '', ok: true });
                        setFpOpen(true);
                      }}
                      className="text-xs font-semibold text-rose-600 hover:underline cursor-pointer"
                    >
                      Forgot Password?
                    </button>
                  </div>

                  <button
                    type="submit"
                    disabled={busy}
                    className="w-full rounded-xl bg-gradient-to-r from-[#5B21B6] via-[#7C3AED] to-[#EC4899] py-3 text-sm font-bold text-white shadow-lg shadow-purple-600/25 transition hover:-translate-y-0.5 cursor-pointer"
                  >
                    {busy ? 'Signing In...' : 'Sign In to Brand Dashboard'}
                  </button>

                  <p className="text-center text-xs text-slate-500">
                    By signing in, you agree to the{' '}
                    <button
                      type="button"
                      onClick={() => setTermsOpen(true)}
                      className="font-semibold text-purple-700 hover:underline cursor-pointer"
                    >
                      Terms &amp; Conditions
                    </button>
                    .
                  </p>
                </form>
              ) : (
                <form key="register" onSubmit={handleRegisterSubmit} className="ew-br-reveal space-y-2.5" noValidate>
                  <p className="text-[11px] text-slate-400">
                    Fields marked with <span className="font-bold text-rose-600">*</span> are mandatory.
                  </p>
                  <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                    <div>
                      <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                        Brand Manager / Contact Name <span className="text-rose-600">*</span>
                      </label>
                      <input
                        type="text"
                        value={regName}
                        onChange={(e) => setRegName(e.target.value)}
                        placeholder="Full Name"
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-600 focus:bg-white"
                      />
                    </div>
                    <div>
                      <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                        Brand / Agency Name <span className="text-rose-600">*</span>
                      </label>
                      <input
                        type="text"
                        value={regOrg}
                        onChange={(e) => setRegOrg(e.target.value)}
                        placeholder="Your Brand / Agency Name"
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-600 focus:bg-white"
                      />
                    </div>
                  </div>
                  <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                    <div>
                      <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                        Brand Email <span className="text-rose-600">*</span>
                      </label>
                      <input
                        type="email"
                        value={regEmail}
                        onChange={(e) => setRegEmail(e.target.value)}
                        placeholder="team@brand.com"
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-600 focus:bg-white"
                      />
                    </div>
                    <div>
                      <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                        Mobile Number <span className="text-rose-600">*</span>
                      </label>
                      <input
                        type="tel"
                        value={regPhone}
                        onChange={(e) => setRegPhone(e.target.value)}
                        placeholder="+91 9876543210"
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-600 focus:bg-white"
                      />
                    </div>
                  </div>
                  <div>
                    <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                      Company / Brand Address <span className="text-rose-600">*</span>
                    </label>
                    <input
                      type="text"
                      value={regAddress}
                      onChange={(e) => setRegAddress(e.target.value)}
                      placeholder="Street, city, state, postal code"
                      required
                      className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-600 focus:bg-white"
                    />
                  </div>
                  <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                    <div>
                      <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                        Document Type <span className="text-rose-600">*</span>
                      </label>
                      <select
                        value={regDocType}
                        onChange={(e) => setRegDocType(e.target.value)}
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-600 focus:bg-white"
                      >
                        <option value="">-- Select --</option>
                        <option value="Brand Incorporation">Brand Incorporation</option>
                        <option value="GST / Tax Certificate">GST / Tax Certificate</option>
                        <option value="Agency Authorization Letter">Agency Authorization Letter</option>
                      </select>
                    </div>
                    <div>
                      <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                        Document Number <span className="text-rose-600">*</span>
                      </label>
                      <input
                        type="text"
                        value={regDocNumber}
                        onChange={(e) => setRegDocNumber(e.target.value)}
                        placeholder="BRND-2026-001"
                        required
                        className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-600 focus:bg-white"
                      />
                    </div>
                  </div>
                  <div>
                    <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                      Upload Verification Document (PDF / Image) <span className="text-rose-600">*</span>
                    </label>
                    <input
                      type="file"
                      accept=".pdf,.png,.jpg,.jpeg"
                      onChange={(e) => setRegDocFile(e.target.files?.[0] || null)}
                      required
                      className="w-full rounded-xl border border-dashed border-purple-300 bg-purple-50/40 px-3 py-1.5 text-xs file:mr-2 file:rounded-lg file:border-0 file:bg-purple-700 file:px-2.5 file:py-1 file:text-[11px] file:font-bold file:text-white"
                    />
                  </div>
                  <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                    <div>
                      <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                        Password <span className="text-rose-600">*</span>
                      </label>
                      <div className="relative">
                        <input
                          type={showRegPw ? 'text' : 'password'}
                          value={regPassword}
                          onChange={(e) => setRegPassword(e.target.value)}
                          placeholder="Minimum 6 characters"
                          required
                          className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 pr-12 text-xs outline-none focus:border-purple-600 focus:bg-white"
                        />
                        <button
                          type="button"
                          onClick={() => setShowRegPw((v) => !v)}
                          className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[11px] font-bold text-slate-500 cursor-pointer"
                        >
                          {showRegPw ? 'Hide' : 'Show'}
                        </button>
                      </div>
                    </div>
                    <div>
                      <label className="mb-0.5 block text-[11px] font-bold text-slate-700">
                        Confirm Password <span className="text-rose-600">*</span>
                      </label>
                      <div className="relative">
                        <input
                          type={showRegConfirmPw ? 'text' : 'password'}
                          value={regConfirm}
                          onChange={(e) => setRegConfirm(e.target.value)}
                          placeholder="Re-enter password"
                          required
                          className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 pr-12 text-xs outline-none focus:border-purple-600 focus:bg-white"
                        />
                        <button
                          type="button"
                          onClick={() => setShowRegConfirmPw((v) => !v)}
                          className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[11px] font-bold text-slate-500 cursor-pointer"
                        >
                          {showRegConfirmPw ? 'Hide' : 'Show'}
                        </button>
                      </div>
                    </div>
                  </div>
                  <button
                    type="submit"
                    disabled={busy}
                    className="w-full rounded-xl bg-gradient-to-r from-[#5B21B6] via-[#7C3AED] to-[#EC4899] py-2.5 text-sm font-bold text-white shadow-lg shadow-purple-600/25 transition hover:-translate-y-0.5 cursor-pointer"
                  >
                    {busy ? 'Sending Verification...' : 'Submit for Admin Verification'}
                  </button>
                  <p className="text-center text-xs text-slate-500">
                    By submitting, you agree to the{' '}
                    <button
                      type="button"
                      onClick={() => setTermsOpen(true)}
                      className="font-semibold text-purple-700 hover:underline cursor-pointer"
                    >
                      Terms &amp; Conditions
                    </button>
                    .
                  </p>
                </form>
              )}
            </div>
          )}
        </section>
      </main>

      {/* Video Tour Modal */}
      {tourOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/75 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          onClick={(e) => {
            if (e.target === e.currentTarget) setTourOpen(false);
          }}
        >
          <div className="w-full max-w-2xl rounded-2xl bg-white p-6 shadow-2xl">
            <div className="mb-4 flex items-start justify-between">
              <div>
                <span className="text-[10px] font-extrabold tracking-widest text-purple-700">
                  INTERACTIVE WALKTHROUGH
                </span>
                <h2 className="text-xl font-extrabold text-slate-900">Brand Promotions Video Tour</h2>
              </div>
              <button
                type="button"
                onClick={() => setTourOpen(false)}
                className="grid h-8 w-8 place-items-center rounded-lg border border-slate-200 text-slate-600 cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="relative overflow-hidden rounded-xl bg-slate-900">
              <img
                src={BRAND_SLIDES[tourChapter].image}
                alt={BRAND_SLIDES[tourChapter].tag}
                className="h-64 w-full object-cover opacity-80"
              />
              <div className="absolute inset-0 flex flex-col justify-end bg-gradient-to-t from-slate-950/90 via-slate-950/40 to-transparent p-5 text-white">
                <span className="mb-1 text-[11px] font-bold uppercase tracking-wider text-amber-300">
                  Chapter {tourChapter + 1} of {BRAND_SLIDES.length} &bull; {BRAND_SLIDES[tourChapter].tag}
                </span>
                <h3 className="text-lg font-extrabold">{BRAND_SLIDES[tourChapter].title}</h3>
                <p className="text-xs text-slate-200">{BRAND_SLIDES[tourChapter].description}</p>
              </div>
            </div>
            <div className="mt-4 flex items-center justify-between gap-2">
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setTourChapter((c) => (c - 1 + BRAND_SLIDES.length) % BRAND_SLIDES.length)}
                  className="rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-bold text-slate-700 cursor-pointer"
                >
                  &larr; Prev
                </button>
                <button
                  type="button"
                  onClick={() => setTourChapter((c) => (c + 1) % BRAND_SLIDES.length)}
                  className="rounded-lg bg-purple-700 px-3 py-1.5 text-xs font-bold text-white cursor-pointer"
                >
                  Next &rarr;
                </button>
              </div>
              <button
                type="button"
                onClick={() => {
                  setTourOpen(false);
                  if (stage === 'welcome') triggerRocketLaunch('login');
                }}
                className="rounded-lg bg-rose-600 px-4 py-1.5 text-xs font-bold text-white cursor-pointer"
              >
                Go to Sign In
              </button>
            </div>
          </div>
        </div>
      )}

      {/* OTP Modal */}
      {otpOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-sm">
          <div className="w-full max-w-sm rounded-2xl bg-white p-6 shadow-2xl">
            <h3 className="mb-1 text-lg font-extrabold text-slate-900">Verify Brand Email</h3>
            <p className="mb-4 text-xs text-slate-600">{otpMsg}</p>
            <form onSubmit={handleVerifyOtpAndRegister} className="space-y-3">
              <input
                type="text"
                maxLength={6}
                value={otpCode}
                onChange={(e) => setOtpCode(e.target.value)}
                placeholder="Enter 6-digit OTP"
                className="w-full rounded-xl border border-slate-300 px-4 py-2.5 text-center text-base font-bold tracking-widest outline-none focus:border-purple-600"
              />
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setOtpOpen(false)}
                  className="flex-1 rounded-xl border border-slate-200 py-2 text-xs font-bold text-slate-600 cursor-pointer"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={busy}
                  className="flex-1 rounded-xl bg-purple-700 py-2 text-xs font-bold text-white cursor-pointer"
                >
                  Verify &amp; Submit
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Forgot Password Modal */}
      {fpOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-sm">
          <div className="w-full max-w-sm rounded-2xl bg-white p-6 shadow-2xl">
            <div className="mb-3 flex items-center justify-between">
              <h3 className="text-lg font-extrabold text-slate-900">Reset Password</h3>
              <button
                type="button"
                onClick={() => setFpOpen(false)}
                className="text-xs font-bold text-slate-500 cursor-pointer"
              >
                Close
              </button>
            </div>
            {fpMsg.text && (
              <p className={`mb-3 text-xs font-semibold ${fpMsg.ok ? 'text-emerald-700' : 'text-rose-700'}`}>
                {fpMsg.text}
              </p>
            )}
            {fpStep === 1 && (
              <div className="space-y-3">
                <input
                  type="email"
                  value={fpEmail}
                  onChange={(e) => setFpEmail(e.target.value)}
                  placeholder="Registered Brand Email"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-xs outline-none focus:border-purple-600"
                />
                <button
                  type="button"
                  onClick={handleFpSend}
                  className="w-full rounded-xl bg-purple-700 py-2.5 text-xs font-bold text-white cursor-pointer"
                >
                  Send Reset OTP
                </button>
              </div>
            )}
            {fpStep === 2 && (
              <div className="space-y-3">
                <input
                  type="text"
                  value={fpOtp}
                  onChange={(e) => setFpOtp(e.target.value)}
                  placeholder="Enter OTP"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-xs outline-none focus:border-purple-600"
                />
                <button
                  type="button"
                  onClick={handleFpVerify}
                  className="w-full rounded-xl bg-purple-700 py-2.5 text-xs font-bold text-white cursor-pointer"
                >
                  Verify OTP
                </button>
              </div>
            )}
            {fpStep === 3 && (
              <form onSubmit={handleFpReset} className="space-y-3">
                <input
                  type="password"
                  minLength={6}
                  value={fpNewPw}
                  onChange={(e) => setFpNewPw(e.target.value)}
                  placeholder="New password (min 6 chars)"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-xs outline-none focus:border-purple-600"
                />
                <button
                  type="submit"
                  className="w-full rounded-xl bg-purple-700 py-2.5 text-xs font-bold text-white cursor-pointer"
                >
                  Update Password
                </button>
              </form>
            )}
          </div>
        </div>
      )}

      {/* Terms Modal */}
      {termsOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <h3 className="mb-2 text-lg font-extrabold text-slate-900">Terms &amp; Conditions</h3>
            <p className="mb-4 text-xs leading-relaxed text-slate-600">
              By signing in or registering your Brand / Agency on Entertainment World, you agree to abide by campaign escrow, creator verification, and platform usage policies.
            </p>
            <button
              type="button"
              onClick={() => setTermsOpen(false)}
              className="w-full rounded-xl bg-purple-700 py-2.5 text-xs font-bold text-white cursor-pointer"
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
