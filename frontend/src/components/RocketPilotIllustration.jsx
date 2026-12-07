export default function RocketPilotIllustration({ launching = false }) {
  return (
    <div className="relative flex min-h-[340px] w-full items-center justify-center overflow-visible py-4">
      {/* Soft purple/pink atmospheric glow behind rocket */}
      <div
        className="pointer-events-none absolute h-64 w-64 rounded-full bg-fuchsia-400/25 blur-3xl"
        aria-hidden="true"
      />

      {/* Floating decorative stars */}
      <svg
        className="pointer-events-none absolute inset-0 h-full w-full"
        viewBox="0 0 420 340"
        aria-hidden="true"
      >
        <g style={{ animation: 'ewStarTwinkle 2.6s ease-in-out infinite' }}>
          <polygon points="56,52 60,62 70,64 62,71 64,81 56,76 48,81 50,71 42,64 52,62" fill="#FDE68A" />
        </g>
        <g style={{ animation: 'ewStarTwinkle 3.2s ease-in-out 0.7s infinite' }}>
          <polygon points="354,44 357,51 364,53 359,58 360,65 354,61 348,65 349,58 344,53 351,51" fill="#F9A8D4" />
        </g>
        <circle cx="96" cy="240" r="3.5" fill="#E9D5FF" style={{ animation: 'ewStarTwinkle 2.2s ease-in-out 0.3s infinite' }} />
        <circle cx="348" cy="196" r="4" fill="#FDE68A" style={{ animation: 'ewStarTwinkle 2.9s ease-in-out 1s infinite' }} />
        <circle cx="290" cy="48" r="3" fill="#FFFFFF" style={{ animation: 'ewStarTwinkle 2.4s ease-in-out 0.5s infinite' }} />
      </svg>

      {/* Soft drifting clouds */}
      <div
        className="pointer-events-none absolute bottom-4 left-4 right-4 flex justify-between opacity-85"
        style={{ animation: 'ewCloudDrift 5.4s ease-in-out infinite' }}
        aria-hidden="true"
      >
        <svg className="h-16 w-40 drop-shadow-lg" viewBox="0 0 180 70" fill="none">
          <path d="M25 58h128c14 0 24-9 24-21s-10-21-23-21c-3-12-14-20-28-20-12 0-23 7-28 17-4-3-9-4-15-4-12 0-22 9-24 20-11 2-19 10-19 20 0 5 2 9 5 9Z" fill="url(#cloudGradL)" />
          <defs>
            <linearGradient id="cloudGradL" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.92" />
              <stop offset="100%" stopColor="#E9D5FF" stopOpacity="0.55" />
            </linearGradient>
          </defs>
        </svg>
        <svg className="h-14 w-36 drop-shadow-lg" viewBox="0 0 180 70" fill="none">
          <path d="M22 58h132c13 0 22-8 22-19s-9-19-21-20c-3-11-13-19-26-19-12 0-22 7-26 16-4-2-8-3-13-3-11 0-21 8-23 19-10 2-17 9-17 18 0 4 2 8 4 8Z" fill="url(#cloudGradR)" />
          <defs>
            <linearGradient id="cloudGradR" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#FDF2F8" stopOpacity="0.9" />
              <stop offset="100%" stopColor="#C4B5FD" stopOpacity="0.5" />
            </linearGradient>
          </defs>
        </svg>
      </div>

      {/* Motion trail during diagonal flight */}
      <div className={`ew-rocket-trail ${launching ? 'is-active' : ''}`} aria-hidden="true" />

      {/* 3D Cartoon Suited Character + Metallic Purple Rocket moving together as ONE object */}
      <div className={`ew-rocket-actor ${launching ? 'is-launching' : 'is-floating'}`}>
        <svg
          className="h-64 w-72 drop-shadow-[0_24px_34px_rgba(30,10,60,0.45)] sm:h-72 sm:w-80"
          viewBox="0 0 320 280"
          fill="none"
          role="img"
          aria-label="3D professional character riding a metallic purple rocket"
        >
          <defs>
            <linearGradient id="rocketMetal" x1="40" y1="90" x2="250" y2="210" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stopColor="#E9D5FF" />
              <stop offset="28%" stopColor="#A855F7" />
              <stop offset="68%" stopColor="#6D28D9" />
              <stop offset="100%" stopColor="#3B0764" />
            </linearGradient>
            <linearGradient id="rocketNose" x1="215" y1="95" x2="278" y2="135" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stopColor="#F472B6" />
              <stop offset="100%" stopColor="#BE185D" />
            </linearGradient>
            <linearGradient id="rocketExhaust" x1="48" y1="185" x2="8" y2="230" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stopColor="#FFFFFF" />
              <stop offset="35%" stopColor="#F472B6" />
              <stop offset="75%" stopColor="#A855F7" />
              <stop offset="100%" stopColor="#7C3AED" stopOpacity="0" />
            </linearGradient>
            <linearGradient id="suitGrad" x1="120" y1="85" x2="175" y2="155" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stopColor="#1E293B" />
              <stop offset="100%" stopColor="#0F172A" />
            </linearGradient>
            <linearGradient id="skinGrad" x1="138" y1="36" x2="168" y2="76" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stopColor="#FDE2C8" />
              <stop offset="100%" stopColor="#F5BA8C" />
            </linearGradient>
          </defs>

          {/* Glowing Rocket Exhaust */}
          <g className="ew-rocket-exhaust">
            <path d="M84 190 C52 210, 26 225, 10 236 C32 232, 60 220, 92 204 Z" fill="url(#rocketExhaust)" />
            <ellipse cx="64" cy="204" rx="20" ry="11" transform="rotate(-26 64 204)" fill="#F9A8D4" opacity="0.85" />
          </g>

          {/* Rocket Tail Fins */}
          <path d="M88 158 L54 140 L76 184 Z" fill="#EC4899" />
          <path d="M108 190 L98 228 L136 202 Z" fill="#9D174D" />

          {/* Metallic Purple Rocket Body (tilted diagonally up-right) */}
          <g transform="rotate(-26 165 155)">
            <ellipse cx="165" cy="155" rx="92" ry="38" fill="url(#rocketMetal)" />
            {/* Specular 3D metallic highlight */}
            <ellipse cx="160" cy="136" rx="64" ry="11" fill="#FFFFFF" opacity="0.28" />
            {/* Nose cone */}
            <path d="M232 124 C264 134, 274 148, 274 155 C274 162, 264 176, 232 186 Z" fill="url(#rocketNose)" />
            {/* Thruster ring */}
            <rect x="66" y="135" width="16" height="40" rx="6" fill="#1E1B4B" />
            {/* Porthole window */}
            <circle cx="194" cy="155" r="14" fill="#38BDF8" stroke="#F5D0FE" strokeWidth="4" />
            <circle cx="190" cy="150" r="4" fill="#FFFFFF" opacity="0.8" />
          </g>

          {/* Professional Cartoon Character in Suit sitting naturally on the rocket */}
          <g>
            {/* Legs straddling rocket */}
            <path d="M150 132 L176 158 L166 172 L138 144 Z" fill="#0F172A" />
            <ellipse cx="172" cy="172" rx="11" ry="6" fill="#1E293B" />
            {/* Torso / Suit Jacket */}
            <path d="M126 88 C126 78, 162 78, 164 90 L166 134 L126 134 Z" fill="url(#suitGrad)" />
            {/* White shirt collar & Pink/Gold tie */}
            <polygon points="141,84 151,84 146,104" fill="#FFFFFF" />
            <polygon points="144,90 148,90 149,116 146,120 143,116" fill="#EC4899" />
            {/* Arm reaching forward holding rocket */}
            <path d="M158 96 L192 108 L188 118 L152 108 Z" fill="#1E293B" />
            <circle cx="191" cy="113" r="6" fill="#F5BA8C" />
            {/* Head */}
            <circle cx="146" cy="58" r="21" fill="url(#skinGrad)" />
            {/* Stylish Hair */}
            <path d="M125 54 C124 34, 152 28, 167 42 C170 46, 168 53, 164 52 C158 43, 137 43, 129 55 Z" fill="#1E1B4B" />
            {/* Friendly Eyes & Confident Smile */}
            <circle cx="152" cy="57" r="2.2" fill="#0F172A" />
            <circle cx="161" cy="57" r="2.2" fill="#0F172A" />
            <path d="M150 66 Q156 71 162 65" stroke="#9A3412" strokeWidth="2" strokeLinecap="round" fill="none" />
          </g>
        </svg>
      </div>
    </div>
  );
}
