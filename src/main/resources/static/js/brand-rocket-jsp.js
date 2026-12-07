(function () {
    'use strict';

    var authShell = document.querySelector('.pro-auth-shell');
    var rocketFlyer = document.getElementById('ew-br-rocket-flyer');
    var warpGlow = document.getElementById('ew-br-warp-glow');
    var welcomePanel = document.getElementById('ew-br-welcome-panel');
    var authWrapper = document.getElementById('ew-br-auth-wrapper');
    var welcomeSigninBtn = document.getElementById('ew-br-btn-signin');
    var welcomeRegisterBtn = document.getElementById('ew-br-btn-register');
    var moduleTitle = document.getElementById('module-title');
    var moduleSubtitle = document.getElementById('module-subtitle');
    var loginForm = document.getElementById('panel-login');
    var tabLogin = document.getElementById('tab-login');
    var tabRegister = document.getElementById('tab-register');
    var currentView = 'welcome';

    function playOption3RocketSurge(direction) {
        if (warpGlow) {
            warpGlow.classList.add('is-active');
            window.setTimeout(function () {
                warpGlow.classList.remove('is-active');
            }, 850);
        }
        if (rocketFlyer) {
            rocketFlyer.classList.remove('is-flying-right', 'is-flying-left');
            void rocketFlyer.offsetWidth;
            rocketFlyer.classList.add(direction === 'left' ? 'is-flying-left' : 'is-flying-right');
        }
    }

    function openAuthWithRocket(targetTab) {
        if (welcomePanel) welcomePanel.classList.add('ew-br-hidden');
        if (authWrapper) authWrapper.classList.remove('ew-br-hidden');
        if (moduleTitle) moduleTitle.textContent = targetTab === 'register' ? 'Register your brand' : 'Sign in to your workspace';
        if (moduleSubtitle) moduleSubtitle.textContent = 'Access your Brand Promotions Dashboard or register your brand.';
        triggerRocketSlide(targetTab === 'register' ? 'register' : 'login');
        if (targetTab === 'register' && tabRegister) tabRegister.click();
        else if (tabLogin) tabLogin.click();
    }

    function triggerRocketSlide(nextView) {
        if (!authShell || nextView === currentView) return;
        currentView = nextView;

        authShell.setAttribute('data-auth-view', nextView);
        authShell.classList.remove('is-sliding-register', 'is-sliding-login');
        void authShell.offsetWidth;
        authShell.classList.add(nextView === 'register' ? 'is-sliding-register' : 'is-sliding-login');

        playOption3RocketSurge(nextView === 'register' ? 'right' : 'left');
    }

    if (welcomeSigninBtn) {
        welcomeSigninBtn.addEventListener('click', function () {
            openAuthWithRocket('login');
        });
    }
    if (welcomeRegisterBtn) {
        welcomeRegisterBtn.addEventListener('click', function () {
            openAuthWithRocket('register');
        });
    }
    if (loginForm) {
        loginForm.addEventListener('submit', function () {
            playOption3RocketSurge('right');
        });
    }
    if (tabLogin) {
        tabLogin.addEventListener('click', function () {
            if (moduleTitle) moduleTitle.textContent = 'Sign in to your workspace';
            triggerRocketSlide('login');
        });
    }
    if (tabRegister) {
        tabRegister.addEventListener('click', function () {
            if (moduleTitle) moduleTitle.textContent = 'Register your brand';
            triggerRocketSlide('register');
        });
    }

    // Slideshow Logic (preserved from brands-login.html)
    var slideshow = document.getElementById('brand-login-slideshow');
    if (slideshow) {
        var slides = slideshow.querySelectorAll('.pro-slide');
        var dots = slideshow.querySelectorAll('.pro-slide-dot');
        var prevBtn = slideshow.querySelector('#slide-prev');
        var nextBtn = slideshow.querySelector('#slide-next');
        var currentSlide = 0;
        var slideInterval;
        var SLIDE_DURATION = 5000;

        function showSlide(index) {
            slides.forEach(function (slide, i) {
                slide.classList.remove('active', 'prev', 'next');
                if (i === index) slide.classList.add('active');
                else if (i === (index - 1 + slides.length) % slides.length) slide.classList.add('prev');
                else if (i === (index + 1) % slides.length) slide.classList.add('next');
            });
            dots.forEach(function (dot, i) {
                dot.classList.toggle('active', i === index);
            });
            currentSlide = index;
        }
        function nextSlide() { showSlide((currentSlide + 1) % slides.length); }
        function prevSlide() { showSlide((currentSlide - 1 + slides.length) % slides.length); }
        function startAutoSlide() {
            stopAutoSlide();
            slideInterval = window.setInterval(nextSlide, SLIDE_DURATION);
        }
        function stopAutoSlide() {
            if (slideInterval) window.clearInterval(slideInterval);
        }

        if (nextBtn) nextBtn.addEventListener('click', function () { nextSlide(); startAutoSlide(); });
        if (prevBtn) prevBtn.addEventListener('click', function () { prevSlide(); startAutoSlide(); });
        dots.forEach(function (dot, i) {
            dot.addEventListener('click', function () { showSlide(i); startAutoSlide(); });
        });
        slideshow.addEventListener('mouseenter', stopAutoSlide);
        slideshow.addEventListener('mouseleave', startAutoSlide);
        slideshow.addEventListener('keydown', function (e) {
            if (e.key === 'ArrowLeft') { prevSlide(); startAutoSlide(); }
            if (e.key === 'ArrowRight') { nextSlide(); startAutoSlide(); }
        });
        startAutoSlide();
    }
})();
