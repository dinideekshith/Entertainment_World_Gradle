(() => {
    const reducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    // Configurable Platform Metrics (Update from live backend counts when available)
    const EW_PLATFORM_STATS = {
        professionals: 1250,
        productions: 180,
        vendors: 320,
        events: 95
    };

    // 1. Mobile Navigation Drawer Toggle
    const navToggle = document.getElementById('ew-nav-toggle');
    const navMenu = document.getElementById('ew-nav-menu');
    navToggle?.addEventListener('click', () => {
        const open = navMenu?.classList.toggle('is-open');
        navToggle.setAttribute('aria-expanded', open ? 'true' : 'false');
    });
    navMenu?.querySelectorAll('a').forEach((link) => {
        link.addEventListener('click', () => {
            navMenu.classList.remove('is-open');
            navToggle?.setAttribute('aria-expanded', 'false');
        });
    });

    // 2. Full-Width Automatic Hero Image Slider (4+ Slides, Zero Flicker)
    const slides = Array.from(document.querySelectorAll('#ew-hero-slides .ew-slide'));
    const dotsWrap = document.getElementById('ew-hero-dots');
    const prevBtn = document.getElementById('ew-hero-prev');
    const nextBtn = document.getElementById('ew-hero-next');
    let slideIndex = 0;
    let slideTimer = null;

    function renderHeroSlide(idx) {
        if (!slides.length) return;
        slideIndex = (idx + slides.length) % slides.length;
        slides.forEach((s, i) => s.classList.toggle('is-active', i === slideIndex));
        if (dotsWrap) {
            dotsWrap.querySelectorAll('.ew-slider-dot').forEach((d, i) => {
                d.classList.toggle('is-active', i === slideIndex);
                d.setAttribute('aria-selected', i === slideIndex ? 'true' : 'false');
            });
        }
    }

    if (dotsWrap && slides.length) {
        slides.forEach((_, i) => {
            const dot = document.createElement('button');
            dot.type = 'button';
            dot.className = 'ew-slider-dot' + (i === 0 ? ' is-active' : '');
            dot.setAttribute('aria-label', `Go to slide ${i + 1}`);
            dot.addEventListener('click', () => { renderHeroSlide(i); restartSlider(); });
            dotsWrap.appendChild(dot);
        });
    }

    function restartSlider() {
        if (slideTimer) clearInterval(slideTimer);
        if (!reducedMotion && slides.length > 1) {
            slideTimer = setInterval(() => renderHeroSlide(slideIndex + 1), 5500);
        }
    }

    prevBtn?.addEventListener('click', () => { renderHeroSlide(slideIndex - 1); restartSlider(); });
    nextBtn?.addEventListener('click', () => { renderHeroSlide(slideIndex + 1); restartSlider(); });

    const heroSection = document.querySelector('.ew-hero-slider');
    heroSection?.addEventListener('mouseenter', () => { if (slideTimer) clearInterval(slideTimer); });
    heroSection?.addEventListener('mouseleave', restartSlider);
    restartSlider();

    // 3. Scroll Reveal Animations
    const revealEls = document.querySelectorAll('.ew-reveal');
    if ('IntersectionObserver' in window && !reducedMotion) {
        const revealIO = new IntersectionObserver((entries) => {
            entries.forEach((entry) => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('is-visible');
                    revealIO.unobserve(entry.target);
                }
            });
        }, { threshold: 0.12 });
        revealEls.forEach((el) => revealIO.observe(el));
    } else {
        revealEls.forEach((el) => el.classList.add('is-visible'));
    }

    // 4. Platform Statistics Count-Up Animation
    const statEls = document.querySelectorAll('.ew-stat-num');
    function animateStat(el) {
        const key = el.getAttribute('data-stat-key');
        const suffix = el.getAttribute('data-suffix') || '';
        const target = (key && EW_PLATFORM_STATS[key] != null)
            ? Number(EW_PLATFORM_STATS[key])
            : Number(el.getAttribute('data-target') || 0);

        if (reducedMotion) {
            el.textContent = target.toLocaleString('en-IN') + suffix;
            return;
        }
        const start = performance.now();
        function frame(now) {
            const p = Math.min(1, (now - start) / 1000);
            const eased = 1 - Math.pow(1 - p, 3);
            el.textContent = Math.round(target * eased).toLocaleString('en-IN') + suffix;
            if (p < 1) requestAnimationFrame(frame);
        }
        requestAnimationFrame(frame);
    }

    if ('IntersectionObserver' in window && statEls.length) {
        const statIO = new IntersectionObserver((entries) => {
            entries.forEach((entry) => {
                if (entry.isIntersecting) {
                    animateStat(entry.target);
                    statIO.unobserve(entry.target);
                }
            });
        }, { threshold: 0.25 });
        statEls.forEach((el) => statIO.observe(el));
    } else {
        statEls.forEach(animateStat);
    }

    // 5. Testimonials Carousel
    const testiTrack = document.getElementById('ew-testi-track');
    const testiCards = Array.from(document.querySelectorAll('#ew-testi-track .ew-testi-card'));
    const testiDots = document.getElementById('ew-testi-dots');
    let testiIdx = 0;

    function renderTestimonial(idx) {
        if (!testiTrack || !testiCards.length) return;
        testiIdx = (idx + testiCards.length) % testiCards.length;
        testiTrack.style.transform = `translateX(-${testiIdx * 100}%)`;
        testiDots?.querySelectorAll('.ew-testi-dot').forEach((d, i) => {
            d.classList.toggle('is-active', i === testiIdx);
        });
    }

    if (testiDots && testiCards.length) {
        testiCards.forEach((_, i) => {
            const d = document.createElement('button');
            d.type = 'button';
            d.className = 'ew-testi-dot' + (i === 0 ? ' is-active' : '');
            d.setAttribute('aria-label', `Testimonial ${i + 1}`);
            d.addEventListener('click', () => renderTestimonial(i));
            testiDots.appendChild(d);
        });
    }
    document.getElementById('ew-testi-prev')?.addEventListener('click', () => renderTestimonial(testiIdx - 1));
    document.getElementById('ew-testi-next')?.addEventListener('click', () => renderTestimonial(testiIdx + 1));

    // 6. Portal Role Picker & Contact Enquiry Modals (Preserves Backend Hook)
    const portalModal = document.getElementById('ew-portal-modal');
    const contactModal = document.getElementById('ew-contact-modal');

    document.querySelectorAll('[data-open-portal]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const mode = btn.getAttribute('data-open-portal');
            const title = document.getElementById('ew-portal-modal-title');
            if (title) title.textContent = mode === 'register' ? 'Join Entertainment World' : 'Sign In to Your Portal';
            if (portalModal) portalModal.hidden = false;
        });
    });
    document.getElementById('ew-portal-modal-close')?.addEventListener('click', () => {
        if (portalModal) portalModal.hidden = true;
    });
    portalModal?.addEventListener('click', (e) => {
        if (e.target === portalModal) portalModal.hidden = true;
    });

    document.querySelectorAll('[data-open-contact]').forEach((btn) => {
        btn.addEventListener('click', () => { if (contactModal) contactModal.hidden = false; });
    });
    document.getElementById('ew-contact-modal-close')?.addEventListener('click', () => {
        if (contactModal) contactModal.hidden = true;
    });
    contactModal?.addEventListener('click', (e) => {
        if (e.target === contactModal) contactModal.hidden = true;
    });

    document.getElementById('homeContactForm')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const form = e.currentTarget;
        const status = document.getElementById('homeContactStatus');
        const payload = {
            name: form.elements.name.value.trim(),
            email: form.elements.email.value.trim(),
            message: form.elements.message.value.trim()
        };
        if (!payload.name || !payload.email || !payload.message) {
            if (status) { status.style.color = '#DC2626'; status.textContent = 'Please complete all fields.'; }
            return;
        }
        try {
            const res = await fetch('/api/public/contact-enquiries', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });
            if (!res.ok) throw new Error('Request failed');
            form.reset();
            if (status) { status.style.color = '#059669'; status.textContent = 'Message sent! Our team will reach out shortly.'; }
        } catch (_) {
            if (status) { status.style.color = '#DC2626'; status.textContent = 'Unable to send right now. Please email info@entertainmentworld.com.'; }
        }
    });
})();
