<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>Event Management Portal — Entertainment World™</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/tailwind-bundle.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/event-login.css" />
    <style>
        html, body { background: #fffaf5; margin: 0; padding: 0; }
        @media (min-width: 1081px) {
            html, body { height: 100%; overflow: hidden; }
            .ew-ev-page { height: 100vh !important; min-height: 0 !important; padding: 16px 20px !important; overflow: hidden !important; }
            .ew-ev-split-wrap { height: calc(100vh - 32px); max-height: 760px; }
            .ew-ev-side-visual, .ew-ev-card { height: 100% !important; min-height: 0 !important; }
        }
        #ew-rope-stars-canvas { position: fixed; inset: 0; width: 100%; height: 100%; z-index: 1; pointer-events: none; }
        .ew-ev-page {
            background: radial-gradient(circle at 20% 20%, rgba(253, 243, 231, 0.55), rgba(246, 226, 204, 0.35)) !important;
        }
        .ew-ev-split-wrap {
            position: relative;
            z-index: 10;
            width: 100%;
            max-width: 1360px;
            display: grid;
            grid-template-columns: 0.78fr 1.22fr;
            align-items: stretch;
            gap: 28px;
        }
        .ew-ev-side-visual {
            position: relative;
            border-radius: 28px;
            overflow: hidden;
            min-height: 640px;
            border: 1px solid rgba(185, 28, 28, 0.16);
            box-shadow: 0 28px 65px rgba(15, 23, 42, 0.18);
        }
        .ew-ev-side-visual img {
            width: 100%;
            height: 100%;
            object-fit: cover;
            display: block;
        }
        .ew-ev-side-caption {
            position: absolute;
            left: 18px;
            right: 18px;
            bottom: 18px;
            padding: 16px 18px;
            border-radius: 16px;
            background: rgba(11, 19, 43, 0.76);
            backdrop-filter: blur(8px);
            color: #ffffff;
        }
        .ew-ev-side-caption strong {
            display: block;
            color: #f5b841;
            font-size: 11px;
            font-weight: 800;
            letter-spacing: 0.08em;
            margin-bottom: 4px;
        }
        .ew-ev-side-caption span {
            font-size: 13px;
            line-height: 1.45;
            color: #f1f5f9;
        }
        @media (max-width: 1080px) {
            .ew-ev-split-wrap { grid-template-columns: 1fr; max-width: 1040px; }
            .ew-ev-side-visual { display: none; }
        }
        .ew-ev-bg-shape { opacity: 0.35; z-index: 0; }
        .ew-ev-card {
            z-index: 10 !important;
            border-color: rgba(185, 28, 28, 0.16) !important;
            box-shadow: 0 30px 70px rgba(139, 26, 26, 0.14), 0 10px 26px rgba(217, 119, 6, 0.10) !important;
            perspective: 1400px;
        }
        .ew-ev-form-pane {
            padding: 40px 44px !important;
            overflow-y: auto;
        }
        .ew-ev-topbar {
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 12px;
            margin-bottom: 24px;
        }
        .ew-ev-welcome-pill {
            display: inline-flex;
            align-items: center;
            gap: 6px;
            padding: 6px 14px;
            border-radius: 999px;
            background: #fdf2f8;
            color: #be185d;
            font-size: 11px;
            font-weight: 800;
            letter-spacing: 0.06em;
            margin-bottom: 14px;
        }
        .ew-ev-welcome-actions {
            display: flex;
            flex-direction: column;
            gap: 14px;
            margin-top: 24px;
            margin-bottom: 22px;
        }
        .ew-ev-btn-primary {
            width: 100%;
            padding: 14px 20px;
            border-radius: 12px;
            border: none;
            background: linear-gradient(135deg, #991b1b 0%, #dc2626 55%, #f59e0b 100%);
            color: #ffffff;
            font-size: 14px;
            font-weight: 700;
            cursor: pointer;
            box-shadow: 0 10px 24px rgba(185, 28, 28, 0.25);
            transition: transform 0.2s ease, box-shadow 0.2s ease;
        }
        .ew-ev-btn-primary:hover {
            transform: translateY(-2px);
            box-shadow: 0 14px 28px rgba(185, 28, 28, 0.34);
        }
        .ew-ev-btn-secondary {
            width: 100%;
            padding: 13px 20px;
            border-radius: 12px;
            border: 1px solid rgba(185, 28, 28, 0.28);
            background: #fff7ed;
            color: #8b1a1a;
            font-size: 14px;
            font-weight: 700;
            cursor: pointer;
            transition: background 0.2s ease, transform 0.2s ease;
        }
        .ew-ev-btn-secondary:hover {
            background: #ffedd5;
            transform: translateY(-1px);
        }
        .ew-ev-overlay-pane {
            background: linear-gradient(145deg, #f6e2cc 0%, #fdf3e7 48%, #f8d8be 100%) !important;
            color: #8b1a1a !important;
            border-left: 1px solid rgba(185, 28, 28, 0.12);
        }
        .ew-ev-card[data-view='signin'] .ew-ev-overlay-pane,
        .ew-ev-card[data-view='register'] .ew-ev-overlay-pane {
            border-left: none;
            border-right: 1px solid rgba(185, 28, 28, 0.12);
        }
        @keyframes ewEvFloat3D {
            0%, 100% { transform: translate3d(0, 0, 24px) rotateX(0deg); }
            50% { transform: translate3d(0, -12px, 40px) rotateX(10deg); }
        }
        @keyframes ewEvSpinRing3D {
            0% { transform: rotateX(66deg) rotateZ(0deg); }
            100% { transform: rotateX(66deg) rotateZ(360deg); }
        }
        .ew-ev-logo-stage {
            position: relative;
            width: 146px;
            height: 146px;
            margin: 0 auto 18px;
            display: grid;
            place-items: center;
            transform-style: preserve-3d;
        }
        .ew-ev-logo-ring {
            position: absolute;
            inset: 0;
            border-radius: 999px;
            border: 3px dashed rgba(220, 38, 38, 0.42);
            animation: ewEvSpinRing3D 9s linear infinite;
        }
        .ew-ev-brand-badge {
            width: 92px;
            height: 92px;
            border-radius: 26px;
            background: linear-gradient(145deg, #991b1b 0%, #dc2626 55%, #f59e0b 100%);
            border: 3px solid #ffffff;
            box-shadow: 0 20px 36px rgba(153, 27, 27, 0.30);
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            gap: 2px;
            color: #ffffff;
            animation: ewEvFloat3D 3.8s ease-in-out infinite;
        }
        .ew-ev-curtain-sweep {
            position: absolute;
            inset: 0;
            pointer-events: none;
            z-index: 20;
            background: radial-gradient(circle at 50% 45%, rgba(255, 255, 255, 0.85), rgba(246, 226, 204, 0.90) 55%, rgba(220, 38, 38, 0.25) 100%);
            opacity: 0;
            transform: scaleX(0.08);
            transition: transform 520ms cubic-bezier(0.22, 1, 0.36, 1), opacity 420ms ease;
        }
        .ew-ev-card.is-curtain-anim .ew-ev-curtain-sweep {
            opacity: 1;
            transform: scaleX(1.06);
        }
    </style>
</head>
<body>
    <div class="ew-ev-page">
        <div class="pointer-events-none fixed inset-0 z-0 overflow-hidden" aria-hidden="true">
            <canvas id="ew-rope-bg-canvas" class="h-full w-full"></canvas>
        </div>
        <div class="ew-ev-bg-shape is-1" aria-hidden="true"></div>
        <div class="ew-ev-bg-shape is-2" aria-hidden="true"></div>
        <div class="ew-ev-bg-shape is-3" aria-hidden="true"></div>

        <div class="ew-ev-split-wrap">
            <!-- Left Side Option 3 Visual: Award Nights & Red Carpet Gala -->
            <aside class="ew-ev-side-visual" aria-label="Award Nights and Premieres">
                <img src="${pageContext.request.contextPath}/images/home/hero-awards.jpg" alt="Award Nights and Red Carpet Gala" />
                <div class="ew-ev-side-caption">
                    <strong>AWARD NIGHTS &amp; PREMIERES</strong>
                    <span>Manage VIP guest lists, passes, and red carpet production.</span>
                </div>
            </aside>

            <main id="jsp-ev-card" class="ew-ev-card relative z-10" data-view="welcome">
            <div class="ew-ev-curtain-sweep" aria-hidden="true"></div>
            <!-- WHITE FORM / WELCOME PANE -->
            <section class="ew-ev-form-pane" aria-label="Event Management Authentication">
                <div class="ew-ev-topbar">
                    <a href="${pageContext.request.contextPath}/"
                       class="inline-flex items-center gap-1.5 rounded-full border border-amber-900/20 bg-amber-50 px-3 py-1.5 text-xs font-bold text-[#8B1A1A] transition hover:bg-amber-100">
                        &larr; All Modules
                    </a>
                    <span class="text-[11px] font-extrabold tracking-widest text-[#B91C1C]">
                        EVENT MANAGEMENT PORTAL
                    </span>
                </div>

                <div id="jsp-ev-status" role="alert" class="hidden mb-4 rounded-xl border px-3.5 py-2.5 text-xs font-semibold"></div>

                <!-- STATE A: WELCOME SCREEN -->
                <div id="jsp-ev-view-welcome" class="ew-ev-stage-panel">
                    <span class="ew-ev-welcome-pill">
                        &#10024; LIVE SHOWS &bull; PREMIERES &bull; AWARD NIGHTS
                    </span>
                    <h1 style="margin:0 0 10px;font-size:32px;font-weight:900;line-height:1.15;color:#0F172A;">Welcome Back</h1>
                    <p style="margin:0;font-size:14px;line-height:1.6;color:#475569;">
                        Manage your entertainment journey with Entertainment World.
                    </p>
                    <div class="ew-ev-welcome-actions">
                        <button type="button" data-ev-switch="signin" class="ew-ev-btn-primary">
                            Sign In to Organizer Account
                        </button>
                        <button type="button" data-ev-switch="register" class="ew-ev-btn-secondary">
                            Register New Event Agency
                        </button>
                    </div>
                    <p style="margin:0;text-align:center;font-size:12px;line-height:1.5;color:#64748B;">
                        New organizer registrations are verified by Platform Admin before live ticket &amp; casting access.
                    </p>
                </div>

                <!-- STATE B: SIGN IN -->
                <div id="jsp-ev-view-signin" class="hidden ew-ev-stage-panel">
                    <h2 class="mb-1 text-2xl font-extrabold text-[#1E1B4B]">Sign In</h2>
                    <p class="mb-5 text-xs text-slate-600">Access your live event planner, venue bookings, and sponsor pitches.</p>

                    <form id="jsp-ev-signin-form" class="space-y-4">
                        <div>
                            <label class="mb-1 block text-xs font-bold text-slate-700">Work Email</label>
                            <input id="jsp-ev-login-email" type="email" required placeholder="organizer@company.com"
                                class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm outline-none focus:border-purple-500 focus:bg-white" />
                        </div>
                        <div>
                            <label class="mb-1 block text-xs font-bold text-slate-700">Password</label>
                            <div class="relative">
                                <input id="jsp-ev-login-pw" type="password" required placeholder="Enter password"
                                    class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 pr-16 text-sm outline-none focus:border-purple-500 focus:bg-white" />
                                <button type="button" id="jsp-ev-toggle-login-pw" class="absolute right-3 top-1/2 -translate-y-1/2 text-xs font-bold text-slate-500 hover:text-purple-700 cursor-pointer">Show</button>
                            </div>
                        </div>
                        <div class="flex items-center justify-between text-xs">
                            <button type="button" id="jsp-ev-open-fp" class="font-semibold text-pink-600 hover:underline cursor-pointer">Forgot password?</button>
                            <button type="button" data-ev-switch="register" class="font-semibold text-purple-800 hover:underline cursor-pointer">Create account &rarr;</button>
                        </div>
                        <button type="submit" id="jsp-ev-login-btn" class="ew-ev-btn-primary">
                            Sign In &rarr;
                        </button>
                    </form>
                </div>

                <!-- STATE C: REGISTER -->
                <div id="jsp-ev-view-register" class="hidden ew-ev-stage-panel">
                    <h2 class="mb-1 text-2xl font-extrabold text-[#1E1B4B]">Register Event Agency</h2>
                    <p class="mb-4 text-xs text-slate-600">Submit agency details &amp; verification ID for Admin approval.</p>

                    <form id="jsp-ev-reg-form" class="space-y-3">
                        <div class="grid grid-cols-1 gap-3 sm:grid-cols-2">
                            <div>
                                <label class="mb-1 block text-[11px] font-bold text-slate-700">Full Name *</label>
                                <input id="jsp-ev-reg-name" type="text" required placeholder="Meera Nair"
                                    class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-500 focus:bg-white" />
                            </div>
                            <div>
                                <label class="mb-1 block text-[11px] font-bold text-slate-700">Agency / Organization *</label>
                                <input id="jsp-ev-reg-org" type="text" required placeholder="Aura Live Events"
                                    class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-500 focus:bg-white" />
                            </div>
                        </div>
                        <div>
                            <label class="mb-1 block text-[11px] font-bold text-slate-700">Official Email *</label>
                            <input id="jsp-ev-reg-email" type="email" required placeholder="events@agency.com"
                                class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-500 focus:bg-white" />
                        </div>
                        <div class="grid grid-cols-1 gap-3 sm:grid-cols-2">
                            <div>
                                <label class="mb-1 block text-[11px] font-bold text-slate-700">Document Type *</label>
                                <select id="jsp-ev-reg-doctype" required class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-500 focus:bg-white">
                                    <option value="">Select ID</option>
                                    <option value="GST_CERTIFICATE">GST Certificate</option>
                                    <option value="BUSINESS_LICENSE">Business License</option>
                                    <option value="PAN_CARD">PAN Card</option>
                                    <option value="INCORPORATION">Certificate of Incorporation</option>
                                </select>
                            </div>
                            <div>
                                <label class="mb-1 block text-[11px] font-bold text-slate-700">Document Number *</label>
                                <input id="jsp-ev-reg-docnum" type="text" required placeholder="ID / Reg Number"
                                    class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-500 focus:bg-white" />
                            </div>
                        </div>
                        <div>
                            <label class="mb-1 block text-[11px] font-bold text-slate-700">Upload Verification Document (PDF / Image) *</label>
                            <input id="jsp-ev-reg-file" type="file" accept=".pdf,.png,.jpg,.jpeg" required
                                class="w-full rounded-xl border border-dashed border-purple-300 bg-purple-50/40 px-3 py-2 text-xs file:mr-3 file:rounded-lg file:border-0 file:bg-purple-700 file:px-3 file:py-1 file:text-[11px] file:font-bold file:text-white" />
                        </div>
                        <div class="grid grid-cols-1 gap-3 sm:grid-cols-2">
                            <div>
                                <label class="mb-1 block text-[11px] font-bold text-slate-700">Password *</label>
                                <input id="jsp-ev-reg-pw" type="password" required minlength="6" placeholder="Min 6 chars"
                                    class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-500 focus:bg-white" />
                            </div>
                            <div>
                                <label class="mb-1 block text-[11px] font-bold text-slate-700">Confirm Password *</label>
                                <input id="jsp-ev-reg-confirm" type="password" required placeholder="Repeat password"
                                    class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-500 focus:bg-white" />
                            </div>
                        </div>
                        <div>
                            <label class="mb-1 block text-[11px] font-bold text-slate-700">Referral Code (Optional)</label>
                            <input id="jsp-ev-reg-ref" type="text" placeholder="Optional invite code"
                                class="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs outline-none focus:border-purple-500 focus:bg-white" />
                        </div>
                        <button type="submit" id="jsp-ev-reg-btn" class="ew-ev-btn-primary">
                            Verify Email &amp; Submit Registration &rarr;
                        </button>
                        <div class="flex items-center justify-between pt-1 text-xs">
                            <button type="button" data-ev-switch="signin" class="font-semibold text-purple-800 hover:underline cursor-pointer">&larr; Back to Sign In</button>
                            <button type="button" id="jsp-ev-open-terms" class="text-slate-500 hover:underline cursor-pointer">Terms &amp; Policy</button>
                        </div>
                    </form>
                </div>
            </section>

            <!-- ILLUSTRATION PANE (Warm Cream + 3D Rotating Ring + Entertainment World Brand Logo) -->
            <aside class="ew-ev-overlay-pane" aria-label="Entertainment Stage Showcase">
                <div class="ew-ev-deco is-a" aria-hidden="true"></div>
                <div class="ew-ev-deco is-b" aria-hidden="true"></div>
                <div class="relative z-10 my-auto flex flex-col items-center justify-center p-6 text-center">
                    <div class="ew-ev-logo-stage">
                        <div class="ew-ev-logo-ring" aria-hidden="true"></div>
                        <div class="ew-ev-brand-badge" aria-label="Entertainment World Brand Logo">
                            <svg width="34" height="34" viewBox="0 0 24 24" fill="#FDE047" stroke="#FFFFFF" stroke-width="1.2">
                                <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
                            </svg>
                            <span style="font-size:10px;font-weight:900;letter-spacing:0.14em;">EW EVENTS</span>
                        </div>
                    </div>
                    <span class="mb-2 inline-block rounded-full bg-[#FEE2E2] px-3.5 py-1 text-[11px] font-extrabold tracking-widest text-[#B91C1C]">
                        &#9733; ENTERTAINMENT WORLD™
                    </span>
                    <h2 id="jsp-ev-art-title" class="mb-2 text-2xl font-black text-[#8B1A1A]">Live Shows, Concerts &amp; Premieres</h2>
                    <p id="jsp-ev-art-desc" class="max-w-xs text-xs font-medium leading-relaxed text-[#4A2C2A]">
                        Book verified performers, lock shooting &amp; event venues, manage sound &amp; lighting vendors, and issue audience passes in one place.
                    </p>
                </div>
            </aside>
        </main>
        </div>
    </div>

    <!-- OTP Modal -->
    <div id="jsp-ev-otp-modal" class="hidden fixed inset-0 z-50 flex items-center justify-center bg-[#0B132B]/70 p-4 backdrop-blur-sm" role="dialog" aria-modal="true">
        <div class="w-full max-w-sm rounded-2xl bg-white p-6 shadow-2xl">
            <h3 class="mb-1 text-lg font-extrabold text-[#1E1B4B]">Verify Your Email</h3>
            <p id="jsp-ev-otp-msg" class="mb-4 text-xs text-slate-600">Enter the 6-digit verification code sent to your email.</p>
            <form id="jsp-ev-otp-form" class="space-y-3">
                <input id="jsp-ev-otp-code" type="text" maxlength="6" required placeholder="Enter 6-digit OTP"
                    class="w-full rounded-xl border border-slate-300 px-4 py-2.5 text-center text-base font-bold tracking-widest outline-none focus:border-purple-600" />
                <div class="flex gap-2">
                    <button type="button" id="jsp-ev-otp-cancel" class="flex-1 rounded-xl border border-slate-200 py-2.5 text-xs font-bold text-slate-600 cursor-pointer">Cancel</button>
                    <button type="submit" id="jsp-ev-otp-submit" class="flex-1 rounded-xl bg-purple-700 py-2.5 text-xs font-bold text-white cursor-pointer">Verify &amp; Register</button>
                </div>
            </form>
        </div>
    </div>

    <!-- Forgot Password Modal -->
    <div id="jsp-ev-fp-modal" class="hidden fixed inset-0 z-50 flex items-center justify-center bg-[#0B132B]/70 p-4 backdrop-blur-sm" role="dialog" aria-modal="true">
        <div class="w-full max-w-sm rounded-2xl bg-white p-6 shadow-2xl">
            <div class="mb-3 flex items-center justify-between">
                <h3 class="text-lg font-extrabold text-[#1E1B4B]">Reset Password</h3>
                <button type="button" id="jsp-ev-fp-close" class="text-xs font-bold text-slate-500 hover:text-slate-800 cursor-pointer">Close</button>
            </div>
            <p id="jsp-ev-fp-msg" class="hidden mb-3 text-xs font-semibold"></p>
            <div id="jsp-ev-fp-step1" class="space-y-3">
                <input id="jsp-ev-fp-email" type="email" placeholder="Registered email" class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-xs outline-none focus:border-purple-600" />
                <button type="button" id="jsp-ev-fp-send" class="w-full rounded-xl bg-purple-700 py-2.5 text-xs font-bold text-white cursor-pointer">Send Reset OTP</button>
            </div>
            <div id="jsp-ev-fp-step2" class="hidden space-y-3">
                <input id="jsp-ev-fp-otp" type="text" placeholder="Enter OTP" class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-xs outline-none focus:border-purple-600" />
                <button type="button" id="jsp-ev-fp-verify" class="w-full rounded-xl bg-purple-700 py-2.5 text-xs font-bold text-white cursor-pointer">Verify OTP</button>
            </div>
            <form id="jsp-ev-fp-step3" class="hidden space-y-3">
                <input id="jsp-ev-fp-newpw" type="password" minlength="6" placeholder="New password (min 6 chars)" class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-xs outline-none focus:border-purple-600" />
                <button type="submit" class="w-full rounded-xl bg-purple-700 py-2.5 text-xs font-bold text-white cursor-pointer">Update Password</button>
            </form>
        </div>
    </div>

    <!-- Terms Modal -->
    <div id="jsp-ev-terms-modal" class="hidden fixed inset-0 z-50 flex items-center justify-center bg-[#0B132B]/70 p-4 backdrop-blur-sm" role="dialog" aria-modal="true">
        <div class="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <h3 class="mb-2 text-lg font-extrabold text-[#1E1B4B]">Organizer Terms &amp; Verification</h3>
            <p class="mb-4 text-xs leading-relaxed text-slate-600">
                All Event Management agency accounts undergo document verification by the Entertainment World Admin team before publishing paid passes or booking talent.
            </p>
            <button type="button" id="jsp-ev-terms-close" class="w-full rounded-xl bg-purple-700 py-2.5 text-xs font-bold text-white cursor-pointer">Got It</button>
        </div>
    </div>

    <script src="${pageContext.request.contextPath}/js/ew-unified-rope-bg.js"></script>
    <script src="${pageContext.request.contextPath}/js/events-login-jsp.js"></script>
</body>
</html>
