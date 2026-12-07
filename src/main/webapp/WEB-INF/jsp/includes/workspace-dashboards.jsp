<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<section id="categories" class="overflow-hidden bg-white/70 py-16 sm:py-20">
    <div class="mx-auto max-w-7xl px-4">
        <header class="mx-auto mb-10 max-w-2xl text-center">
            <span class="mb-2 inline-block text-xs font-extrabold tracking-widest text-[#5B21B6]">
                UNIFIED PORTAL DIRECTORY
            </span>
            <h2 class="mb-3 text-3xl font-extrabold text-[#0B132B] sm:text-4xl">
                Choose Your Workspace Dashboard
            </h2>
            <p class="text-slate-600">
                Select your role to sign in, register, or submit verification documents.
            </p>
        </header>

        <div id="jsp-deck-wrap" class="relative mx-auto max-w-6xl select-none" aria-roledescription="carousel" aria-label="Workspace Dashboards 3D Deck">
            <button type="button" id="jsp-deck-prev" aria-label="Previous dashboard"
                class="absolute left-1 top-1/2 z-50 grid h-11 w-11 -translate-y-1/2 place-items-center rounded-full border border-slate-200 bg-white/95 text-slate-700 shadow-lg transition hover:scale-105 hover:border-rose-400 hover:text-rose-600 sm:left-3 cursor-pointer">
                <svg class="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="m15 18-6-6 6-6"/></svg>
            </button>

            <div id="jsp-deck-stage" class="relative mx-auto h-[490px] w-full sm:h-[560px]" style="perspective: 1500px; transform-style: preserve-3d;">
                <!-- Populated & animated by home-jsp.js -->
            </div>

            <button type="button" id="jsp-deck-next" aria-label="Next dashboard"
                class="absolute right-1 top-1/2 z-50 grid h-11 w-11 -translate-y-1/2 place-items-center rounded-full border border-slate-200 bg-white/95 text-slate-700 shadow-lg transition hover:scale-105 hover:border-rose-400 hover:text-rose-600 sm:right-3 cursor-pointer">
                <svg class="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="m9 18 6-6-6-6"/></svg>
            </button>

            <div id="jsp-deck-dots" class="mt-3 flex items-center justify-center gap-2"></div>
        </div>
    </div>
</section>
