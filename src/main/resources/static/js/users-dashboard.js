(() => {
    const SESSION_KEY = 'ew_session_USER';
    const LOGIN_URL = '/users-login.html';

    function getSessionUser() {
        try {
            const raw = sessionStorage.getItem(SESSION_KEY);
            return raw ? JSON.parse(raw) : null;
        } catch {
            return null;
        }
    }

    const sessionUser = getSessionUser();
    if (!sessionUser) {
        window.location.href = LOGIN_URL;
        return;
    }

    const STORAGE_KEY = `ew_user_dashboard_${(sessionUser.email || 'guest').toLowerCase()}`;

    const CATALOG = {
        movies: [
            { id: 'mov-1', kind: 'movie', title: 'Midnight Monsoon', studio: 'Apex Casting Studio', genre: 'Thriller • Drama', language: 'Hindi', duration: '2h 14m', rating: '8.7', releaseDate: '2026-11-24', releaseLabel: 'Nov 2026', recentRelease: true, views: 148200, likes: 1240, featured: true, trending: true, recommended: true, progress: 65, videoUrl: '/assets/video/entertainment-world-intro.mp4', grad: 'linear-gradient(135deg,#0f172a,#312e81)', desc: 'A Mumbai investigative journalist uncovers a high-stakes film syndicate.' },
            { id: 'mov-2', kind: 'movie', title: 'Echoes of Stage', studio: 'Starlight Productions', genre: 'Musical • Romance', language: 'English', duration: '1h 58m', rating: '8.4', releaseDate: '2026-11-15', releaseLabel: 'Nov 2026', recentRelease: true, views: 94500, likes: 890, featured: true, trending: false, recommended: true, progress: 0, videoUrl: '/assets/video/audition-1.mp4', grad: 'linear-gradient(135deg,#7c2d12,#db2777)', desc: 'Two theatre performers chase Broadway dreams across Mumbai and London.' },
            { id: 'mov-3', kind: 'series', title: 'Backstage Chronicles (S1)', studio: 'Nova Studio Films', genre: 'Web Series • 8 Episodes', language: 'Hindi', duration: '45m/ep', rating: '8.9', releaseDate: '2026-10-28', releaseLabel: 'Oct 2026', recentRelease: true, views: 215800, likes: 2110, featured: true, trending: true, recommended: true, progress: 40, videoUrl: '/assets/video/audition-2.mp4', grad: 'linear-gradient(135deg,#1e3a8a,#0284c7)', desc: 'Behind-the-scenes drama of India’s biggest award show production.' },
            { id: 'mov-4', kind: 'series', title: 'The Last Audition', studio: 'Apex Casting Studio', genre: 'Short Film', language: 'Marathi', duration: '24m', rating: '8.2', releaseDate: '2026-10-12', releaseLabel: 'Oct 2026', recentRelease: false, views: 61400, likes: 540, featured: false, trending: true, recommended: false, progress: 0, videoUrl: '/assets/video/audition-3.mp4', grad: 'linear-gradient(135deg,#065f46,#10b981)', desc: 'A poignant 24-minute short film about a veteran stage actor’s final call.' },
            { id: 'mov-5', kind: 'trailer', title: 'Cyber Horizon — Official Trailer', studio: 'Vanguard Motion Pictures', genre: 'Sci-Fi Action • Trailer', language: 'Tamil', duration: '2m 35s', rating: '9.1', releaseDate: '2026-11-28', releaseLabel: 'Nov 2026', recentRelease: true, views: 312000, likes: 4320, featured: false, trending: true, recommended: true, progress: 0, videoUrl: '/assets/video/entertainment-world-intro.mp4', grad: 'linear-gradient(135deg,#4c1d95,#9333ea)', desc: 'First-look teaser of the upcoming pan-India sci-fi spectacle.' },
            { id: 'mov-6', kind: 'trailer', title: 'Royal Heritage — Teaser', studio: 'Starlight Productions', genre: 'Period Drama • Trailer', language: 'Hindi', duration: '1m 52s', rating: '8.5', releaseDate: '2026-11-20', releaseLabel: 'Nov 2026', recentRelease: true, views: 127600, likes: 1580, featured: false, trending: false, recommended: true, progress: 0, videoUrl: '/assets/video/audition-1.mp4', grad: 'linear-gradient(135deg,#78350f,#d97706)', desc: 'Grand premiere trailer uploaded by the production house.' }
        ],
        promotions: [
            { id: 'pro-1', brand: 'Nova Brand House', title: 'Festive Cinema & Fashion Drop', type: 'featured', hasVideo: true, offerCode: 'NOVA25', discount: '25% OFF Event Merch', likes: 342, grad: 'linear-gradient(135deg,#059669,#10b981)', desc: 'Exclusive red-carpet collection with behind-the-scenes promo film.' },
            { id: 'pro-2', brand: 'Aura Audio Labs', title: 'Studio Pro Earbuds Launch', type: 'offers', hasVideo: true, offerCode: 'AURA500', discount: '₹500 Instant Cashback', likes: 218, grad: 'linear-gradient(135deg,#2563eb,#06b6d4)', desc: 'Watch the spatial-audio showcase video and unlock an instant member deal.' },
            { id: 'pro-3', brand: 'Luxe Lifestyle Co.', title: 'Premiere Night VIP Lounge', type: 'featured', hasVideo: false, offerCode: 'LUXEVIP', discount: '2-for-1 VIP Lounge Pass', likes: 189, grad: 'linear-gradient(135deg,#be185d,#f43f5e)', desc: 'Complimentary lounge access for Entertainment World members.' }
        ],
        events: [
            { id: 'evt-1', title: 'EW Film & Music Awards 2026', city: 'Mumbai', venue: 'Jio World Convention Centre', date: '2026-12-18', time: '7:00 PM', price: 1499, upcoming: true, trending: true, grad: 'linear-gradient(135deg,#1e1b4b,#6366f1)', desc: 'Red carpet walk, live orchestral performances, and awards ceremony.' },
            { id: 'evt-2', title: 'Indie Short Film Premiere Night', city: 'Bengaluru', venue: 'Prestige Centre for Performing Arts', date: '2026-12-10', time: '6:30 PM', price: 699, upcoming: true, trending: false, grad: 'linear-gradient(135deg,#0f766e,#14b8a6)', desc: 'Screening of 6 award-winning short films followed by director Q&A.' },
            { id: 'evt-3', title: 'Creators & Influencers Summit', city: 'Delhi', venue: 'Pragati Maidan Auditorium', date: '2026-12-24', time: '11:00 AM', price: 999, upcoming: true, trending: true, grad: 'linear-gradient(135deg,#9a3412,#f97316)', desc: 'Meet top creators, live podcast stage, and brand collaboration booths.' }
        ],
        talent: [
            { id: 'tal-1', kind: 'actor', name: 'Alex Rivera', role: 'Lead Actor', city: 'Mumbai', followers: 128400, popular: true, languages: 'Hindi, English', bio: 'Feature film and theatre actor known for Midnight Monsoon & stage dramas.', latestPost: 'Wrapped dubbing for Midnight Monsoon! Trailer drops Friday.' },
            { id: 'tal-2', kind: 'actor', name: 'Ananya Verma', role: 'Actress & Dancer', city: 'Mumbai', followers: 214900, popular: true, languages: 'Hindi, Marathi, English', bio: 'Award-winning screen actress and classical Kathak performer.', latestPost: 'Rehearsals underway for the EW Film & Music Awards opening act!' },
            { id: 'tal-3', kind: 'influencer', name: 'Priya Sharma', role: 'Lifestyle & Film Creator', city: 'Bengaluru', followers: 482000, popular: true, languages: 'English, Hindi, Kannada', bio: 'Film reviewer, red-carpet host, and brand storyteller.', latestPost: 'Top 5 indie films to stream this weekend — full reel live now.' },
            { id: 'tal-4', kind: 'influencer', name: 'Kabir Malhotra', role: 'Tech & Audio Creator', city: 'Delhi', followers: 319000, popular: false, languages: 'Hindi, English', bio: 'Home theatre, cinema sound, and creator gear specialist.', latestPost: 'Testing Aura Audio Labs spatial earbuds at the Creators Summit.' }
        ],
        managers: [
            { id: 'mgr-1', name: 'Starlight Event Management', city: 'Mumbai', rating: '4.9', eventsDone: 140, startingPrice: '₹1,50,000', services: ['Award Nights', 'Movie Premieres', 'Live Concerts', 'Corporate Galas'], portfolio: 'Produced 140+ red-carpet premieres and national music festivals.', desc: 'Full-service entertainment & live production agency.' },
            { id: 'mgr-2', name: 'Velvet Stage Productions', city: 'Bengaluru', rating: '4.8', eventsDone: 95, startingPrice: '₹95,000', services: ['Brand Launches', 'College Fests', 'Private Parties', 'Stage Design'], portfolio: 'Specialized in immersive lighting, LED stage setups, and artist curation.', desc: 'Creative experiential event management studio.' },
            { id: 'mgr-3', name: 'Crown Gala Planners', city: 'Delhi', rating: '4.7', eventsDone: 112, startingPrice: '₹1,20,000', services: ['Celebrity Weddings', 'VIP Summits', 'Fashion Shows', 'Hospitality'], portfolio: 'End-to-end VIP hospitality, security, and celebrity talent booking.', desc: 'Luxury event orchestration across North India.' }
        ]
    };

    const DEFAULT_STATE = {
        activeView: 'home',
        tabs: {
            movie: 'explore',
            promo: 'all',
            event: 'explore',
            talent: 'actors',
            manager: 'discover',
            booking: 'all',
            wish: 'movies',
            follow: 'actors',
            notif: 'all'
        },
        recentIds: ['mov-1', 'evt-1'],
        watchHistory: [
            { id: 'mov-1', title: 'Midnight Monsoon', watchedAt: 'Yesterday, 9:20 PM', progress: 65 },
            { id: 'mov-3', title: 'Backstage Chronicles (S1)', watchedAt: '2 days ago', progress: 40 }
        ],
        likedPromos: [],
        likedMovies: [],
        movieViews: {},
        wishlist: {
            movies: ['mov-2'],
            events: ['evt-1'],
            promotions: ['pro-1'],
            talent: ['tal-1'],
            managers: ['mgr-1']
        },
        following: {
            actors: ['tal-1'],
            influencers: ['tal-3'],
            brands: ['Nova Brand House'],
            managers: ['Starlight Event Management']
        },
        compareManagers: ['mgr-1', 'mgr-2'],
        bookings: [
            { id: 'BK-2026-101', type: 'movie', title: 'Midnight Monsoon (IMAX 2D)', venue: 'PVR Icon, Mumbai', date: '2026-12-04 • 7:30 PM', amount: '₹680', status: 'Confirmed', refundNote: '' },
            { id: 'BK-2026-102', type: 'event', title: 'EW Film & Music Awards 2026', venue: 'Jio World Convention Centre, Mumbai', date: '2026-12-18 • 7:00 PM', amount: '₹1,499', status: 'Confirmed', ticketCode: 'EW-PASS-88412', refundNote: '' },
            { id: 'ENQ-2026-045', type: 'enquiry', title: 'Private Premiere Screening Setup', venue: 'Starlight Event Management', date: '2026-12-22', amount: 'Quote Pending', status: 'Enquiry Sent', refundNote: '' }
        ],
        notifications: [
            { id: 'n-1', category: 'movie', title: 'New Release: Midnight Monsoon', body: 'Now streaming in Hindi with English subtitles.', time: '1h ago', read: false },
            { id: 'n-2', category: 'brand', title: 'Brand Deal from Nova Brand House', body: 'Use code NOVA25 for 25% off festive merch.', time: '3h ago', read: false },
            { id: 'n-3', category: 'event', title: 'Upcoming Event Reminder', body: 'EW Film & Music Awards 2026 is coming up on Dec 18.', time: '1d ago', read: false },
            { id: 'n-4', category: 'post', title: 'New Post from Alex Rivera', body: 'Wrapped dubbing for Midnight Monsoon! Trailer drops Friday.', time: '1d ago', read: true },
            { id: 'n-5', category: 'booking', title: 'Booking Confirmed: BK-2026-102', body: 'Your pass for EW Film & Music Awards 2026 is ready to download.', time: '2d ago', read: true }
        ],
        profile: {
            fullName: sessionUser.fullName || 'Rohan Mehta',
            email: sessionUser.email || 'user@entertainmentworld.com',
            phone: '+91 98201 55443',
            dob: '',
            gender: '',
            city: 'Mumbai',
            languages: 'English, Hindi, Marathi',
            bio: 'Cinema enthusiast, live concert regular, and supporter of indie creators.',
            photoUrl: sessionUser.profilePhotoUrl || ''
        },
        privacy: {
            publicProfile: true,
            recommendations: true,
            location: true
        },
        accountSettings: {
            movieAlerts: true,
            eventReminders: true,
            promoAlerts: true
        }
    };

    function loadState() {
        try {
            const raw = localStorage.getItem(STORAGE_KEY);
            if (!raw) return structuredClone(DEFAULT_STATE);
            const parsed = JSON.parse(raw);
            return {
                ...structuredClone(DEFAULT_STATE),
                ...parsed,
                tabs: { ...DEFAULT_STATE.tabs, ...(parsed.tabs || {}) },
                wishlist: { ...DEFAULT_STATE.wishlist, ...(parsed.wishlist || {}) },
                following: { ...DEFAULT_STATE.following, ...(parsed.following || {}) },
                profile: { ...DEFAULT_STATE.profile, ...(parsed.profile || {}) },
                privacy: { ...DEFAULT_STATE.privacy, ...(parsed.privacy || {}) },
                accountSettings: { ...DEFAULT_STATE.accountSettings, ...(parsed.accountSettings || {}) }
            };
        } catch {
            return structuredClone(DEFAULT_STATE);
        }
    }

    let state = loadState();

    function saveState() {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    }

    function escapeHtml(val) {
        return String(val ?? '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function showToast(msg) {
        const el = document.getElementById('ew-toast');
        if (!el) return;
        el.textContent = msg;
        el.hidden = false;
        clearTimeout(showToast._t);
        showToast._t = setTimeout(() => { el.hidden = true; }, 2800);
    }

    function openModal(title, html) {
        const backdrop = document.getElementById('user-modal-backdrop');
        const titleEl = document.getElementById('user-modal-title');
        const bodyEl = document.getElementById('user-modal-body');
        if (!backdrop || !titleEl || !bodyEl) return;
        titleEl.textContent = title;
        bodyEl.innerHTML = html;
        backdrop.hidden = false;
    }

    function closeModal() {
        const backdrop = document.getElementById('user-modal-backdrop');
        if (backdrop) backdrop.hidden = true;
    }

    document.getElementById('user-modal-close')?.addEventListener('click', closeModal);
    document.getElementById('user-modal-backdrop')?.addEventListener('click', (e) => {
        if (e.target.id === 'user-modal-backdrop') closeModal();
    });

    function switchView(viewId) {
        state.activeView = viewId;
        saveState();
        document.querySelectorAll('.ew-view').forEach((v) => v.classList.toggle('active', v.dataset.viewPanel === viewId));
        document.querySelectorAll('.ew-nav-item').forEach((n) => n.classList.toggle('active', n.dataset.view === viewId));
        document.getElementById('ew-sidebar')?.classList.remove('open');
        document.getElementById('ew-sidebar-backdrop')?.classList.remove('open');
        renderAll();
    }

    document.querySelectorAll('[data-view]').forEach((btn) => {
        btn.addEventListener('click', () => switchView(btn.dataset.view));
    });
    document.querySelectorAll('[data-goto-view]').forEach((btn) => {
        btn.addEventListener('click', () => {
            document.getElementById('notif-popover').hidden = true;
            document.getElementById('user-menu-popover').hidden = true;
            switchView(btn.dataset.gotoView);
        });
    });

    document.getElementById('ew-menu-toggle')?.addEventListener('click', () => {
        document.getElementById('ew-sidebar')?.classList.toggle('open');
        document.getElementById('ew-sidebar-backdrop')?.classList.toggle('open');
    });
    document.getElementById('ew-sidebar-backdrop')?.addEventListener('click', () => {
        document.getElementById('ew-sidebar')?.classList.remove('open');
        document.getElementById('ew-sidebar-backdrop')?.classList.remove('open');
    });

    document.getElementById('notif-btn')?.addEventListener('click', (e) => {
        e.stopPropagation();
        document.getElementById('user-menu-popover').hidden = true;
        const pop = document.getElementById('notif-popover');
        pop.hidden = !pop.hidden;
    });
    document.getElementById('user-menu-btn')?.addEventListener('click', (e) => {
        e.stopPropagation();
        document.getElementById('notif-popover').hidden = true;
        const pop = document.getElementById('user-menu-popover');
        pop.hidden = !pop.hidden;
    });
    document.addEventListener('click', () => {
        const np = document.getElementById('notif-popover');
        const up = document.getElementById('user-menu-popover');
        if (np) np.hidden = true;
        if (up) up.hidden = true;
    });

    function signOut() {
        sessionStorage.removeItem(SESSION_KEY);
        window.location.href = LOGIN_URL;
    }
    document.getElementById('signout-btn')?.addEventListener('click', signOut);
    document.getElementById('topbar-signout-btn')?.addEventListener('click', signOut);

    function addRecent(id) {
        state.recentIds = [id, ...state.recentIds.filter((x) => x !== id)].slice(0, 6);
        saveState();
    }

    function pushNotification(category, title, body) {
        state.notifications.unshift({
            id: `n-${Date.now()}`,
            category,
            title,
            body,
            time: 'Just now',
            read: false
        });
        saveState();
        renderNotifications();
    }

    function toggleWishlist(bucket, id, label) {
        const list = state.wishlist[bucket] || [];
        const idx = list.indexOf(id);
        if (idx >= 0) {
            list.splice(idx, 1);
            showToast(`Removed ${label} from Wishlist`);
        } else {
            list.push(id);
            showToast(`Saved ${label} to Wishlist`);
        }
        state.wishlist[bucket] = list;
        saveState();
        renderAll();
    }

    function toggleFollow(bucket, id, label) {
        const list = state.following[bucket] || [];
        const idx = list.indexOf(id);
        if (idx >= 0) {
            list.splice(idx, 1);
            showToast(`Unfollowed ${label}`);
        } else {
            list.push(id);
            showToast(`Following ${label}`);
        }
        state.following[bucket] = list;
        saveState();
        renderAll();
    }

    function syncHeaderAndProfile() {
        const p = state.profile;
        const initials = (p.fullName || 'US').split(' ').map((w) => w[0]).join('').slice(0, 2).toUpperCase();
        document.getElementById('topbar-user-name').textContent = p.fullName || 'User';
        document.getElementById('user-name').textContent = p.fullName || 'User';
        document.getElementById('user-email').textContent = p.email || '';
        document.getElementById('hero-user-name').textContent = `Welcome, ${p.fullName || 'User'}!`;
        document.getElementById('hero-user-meta').textContent = `${p.city || 'Mumbai'} • Languages: ${p.languages || 'English, Hindi'}`;
        document.getElementById('profile-view-name').textContent = p.fullName || 'User';
        document.getElementById('profile-view-email').textContent = p.email || '';

        const photoPairs = [
            ['topbar-avatar-img', 'topbar-avatar-fallback'],
            ['hero-avatar-img', 'hero-avatar-fallback'],
            ['profile-view-photo', 'profile-view-photo-fallback']
        ];
        photoPairs.forEach(([imgId, fbId]) => {
            const img = document.getElementById(imgId);
            const fb = document.getElementById(fbId);
            if (!img || !fb) return;
            fb.textContent = initials || 'US';
            if (p.photoUrl) {
                img.src = p.photoUrl;
                img.hidden = false;
                fb.hidden = true;
            } else {
                img.hidden = true;
                fb.hidden = false;
            }
        });

        document.getElementById('up-full-name').value = p.fullName || '';
        document.getElementById('up-email').value = p.email || '';
        document.getElementById('up-phone').value = p.phone || '';
        document.getElementById('up-dob').value = p.dob || '';
        document.getElementById('up-gender').value = p.gender || '';
        document.getElementById('up-city').value = p.city || '';
        document.getElementById('up-languages').value = p.languages || '';
        document.getElementById('up-bio').value = p.bio || '';

        document.getElementById('priv-public-profile').checked = Boolean(state.privacy.publicProfile);
        document.getElementById('priv-recommendations').checked = Boolean(state.privacy.recommendations);
        document.getElementById('priv-location').checked = Boolean(state.privacy.location);
        document.getElementById('acc-movie-alerts').checked = Boolean(state.accountSettings.movieAlerts);
        document.getElementById('acc-event-reminders').checked = Boolean(state.accountSettings.eventReminders);
        document.getElementById('acc-promo-alerts').checked = Boolean(state.accountSettings.promoAlerts);
    }

    function renderHome() {
        const statsEl = document.getElementById('home-stats-grid');
        if (statsEl) {
            const totalFollowing = Object.values(state.following).reduce((acc, arr) => acc + arr.length, 0);
            const totalWishlist = Object.values(state.wishlist).reduce((acc, arr) => acc + arr.length, 0);
            const activeBookings = state.bookings.filter((b) => b.status === 'Confirmed' || b.status === 'Enquiry Sent').length;
            statsEl.innerHTML = `
                <article class="ew-stat-card"><span>Active Bookings</span><strong>${activeBookings}</strong></article>
                <article class="ew-stat-card"><span>Saved in Wishlist</span><strong>${totalWishlist}</strong></article>
                <article class="ew-stat-card"><span>Profiles Following</span><strong>${totalFollowing}</strong></article>
                <article class="ew-stat-card"><span>Unread Alerts</span><strong>${state.notifications.filter((n) => !n.read).length}</strong></article>
            `;
        }

        const movieCardHtml = (m) => `
            <article class="ew-panel">
                <div class="ew-media-thumb" style="background: ${m.grad};">
                    <span class="ew-media-pill">${escapeHtml(m.language)} • ★ ${escapeHtml(m.rating)}</span>
                    <strong>${escapeHtml(m.title)}</strong>
                </div>
                <p style="font-size: 13px; color: #475569;">${escapeHtml(m.genre)} • ${escapeHtml(m.duration)}</p>
                <div class="ew-card-actions">
                    <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-watch-movie="${m.id}">Watch Now</button>
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-movie="${m.id}">${state.wishlist.movies.includes(m.id) ? 'Saved' : 'Save'}</button>
                </div>
            </article>
        `;

        document.getElementById('home-featured-grid').innerHTML = CATALOG.movies.filter((m) => m.featured).map(movieCardHtml).join('');
        const prefs = (state.profile.languages || '').toLowerCase();
        const recMovies = CATALOG.movies.filter((m) => m.recommended || prefs.includes(m.language.toLowerCase())).slice(0, 3);
        document.getElementById('home-recommended-grid').innerHTML = recMovies.map(movieCardHtml).join('');

        const trendingHtml = [
            ...CATALOG.movies.filter((m) => m.trending).slice(0, 2).map(movieCardHtml),
            ...CATALOG.events.filter((e) => e.trending).slice(0, 1).map((ev) => `
                <article class="ew-panel">
                    <div class="ew-media-thumb" style="background: ${ev.grad};">
                        <span class="ew-media-pill">Trending Event • ${escapeHtml(ev.city)}</span>
                        <strong>${escapeHtml(ev.title)}</strong>
                    </div>
                    <p style="font-size: 13px; color: #475569;">${escapeHtml(ev.date)} • ₹${ev.price}</p>
                    <div class="ew-card-actions">
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-book-event="${ev.id}">Book Pass</button>
                    </div>
                </article>
            `)
        ].join('');
        document.getElementById('home-trending-grid').innerHTML = trendingHtml;

        const recentItems = state.recentIds.map((rid) => {
            const m = CATALOG.movies.find((x) => x.id === rid);
            if (m) return movieCardHtml(m);
            const ev = CATALOG.events.find((x) => x.id === rid);
            if (ev) {
                return `<article class="ew-panel"><strong>${escapeHtml(ev.title)}</strong><p style="font-size:13px;color:#475569;">${escapeHtml(ev.city)} • ${escapeHtml(ev.date)}</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-view-event="${ev.id}">View Event</button></div></article>`;
            }
            return '';
        }).join('');
        document.getElementById('home-recent-grid').innerHTML = recentItems || '<p class="ew-meta-note">No recently viewed content yet.</p>';
    }

    function getMovieViews(m) {
        return (m.views || 0) + ((state.movieViews && state.movieViews[m.id]) || 0);
    }

    function formatViews(n) {
        if (n >= 100000) return `${(n / 1000).toFixed(0)}K views`;
        if (n >= 1000) return `${(n / 1000).toFixed(1)}K views`;
        return `${n} views`;
    }

    function renderMovies() {
        const tab = state.tabs.movie;
        const viewSelect = document.getElementById('movie-view-select');
        if (viewSelect) viewSelect.value = tab;
        const q = (document.getElementById('movie-search-input')?.value || '').trim().toLowerCase();
        const genre = (document.getElementById('movie-genre-filter')?.value || '').toLowerCase();
        const lang = document.getElementById('movie-language-filter')?.value || '';
        const grid = document.getElementById('movies-grid');
        if (!grid) return;

        if (tab === 'history') {
            grid.innerHTML = state.watchHistory.length
                ? state.watchHistory.map((h) => `
                    <article class="ew-panel">
                        <h3>${escapeHtml(h.title)}</h3>
                        <p class="ew-meta-note">Watched: ${escapeHtml(h.watchedAt)} • Progress: ${h.progress}%</p>
                        <div class="ew-progress-bar"><div class="ew-progress-fill" style="width:${h.progress}%;"></div></div>
                        <div class="ew-card-actions">
                            <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-watch-movie="${h.id}">Rewatch</button>
                        </div>
                    </article>
                `).join('')
                : '<p class="ew-meta-note">Your watch history is empty.</p>';
            return;
        }

        let items = CATALOG.movies.filter((m) => {
            if (tab === 'recent-releases') return Boolean(m.recentRelease);
            if (tab === 'most-watched' || tab === 'top-rated') return true;
            if (tab === 'series') return m.kind === 'series';
            if (tab === 'trailers') return m.kind === 'trailer';
            if (tab === 'continue') return m.progress > 0;
            return m.kind === 'movie' || m.kind === 'series';
        });

        items = items.filter((m) => {
            const matchQ = !q || m.title.toLowerCase().includes(q) || (m.studio || '').toLowerCase().includes(q) || m.genre.toLowerCase().includes(q) || m.language.toLowerCase().includes(q);
            const matchG = !genre || m.genre.toLowerCase().includes(genre);
            const matchL = !lang || m.language === lang;
            return matchQ && matchG && matchL;
        });

        if (tab === 'recent-releases') {
            items.sort((a, b) => String(b.releaseDate || '').localeCompare(String(a.releaseDate || '')));
        } else if (tab === 'most-watched') {
            items.sort((a, b) => getMovieViews(b) - getMovieViews(a));
        } else if (tab === 'top-rated') {
            items.sort((a, b) => Number(b.rating) - Number(a.rating));
        }

        grid.innerHTML = items.length ? items.map((m) => {
            const liked = (state.likedMovies || []).includes(m.id);
            const viewsLabel = formatViews(getMovieViews(m));
            return `
            <article class="ew-panel">
                <div class="ew-media-thumb" style="background: ${m.grad};">
                    <span class="ew-media-pill">${m.recentRelease ? 'NEW • ' : ''}${escapeHtml(m.language)} • ★ ${escapeHtml(m.rating)}</span>
                    <strong>${escapeHtml(m.title)}</strong>
                </div>
                <p style="font-size: 12.5px; font-weight: 600; color: #0f172a;">Production: ${escapeHtml(m.studio || 'Production Studio')}</p>
                <p style="font-size: 13px; color: #475569;">${escapeHtml(m.genre)} • ${escapeHtml(m.duration)} • ${escapeHtml(viewsLabel)}</p>
                <p style="font-size: 12px; color: #64748b; margin-top: 2px;">Released: ${escapeHtml(m.releaseLabel || '2026')}</p>
                <p style="font-size: 13px; margin-top: 6px;">${escapeHtml(m.desc)}</p>
                ${m.progress > 0 ? `<div class="ew-progress-bar"><div class="ew-progress-fill" style="width:${m.progress}%;"></div></div>` : ''}
                <div class="ew-card-actions">
                    <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-watch-movie="${m.id}">${m.progress > 0 ? 'Resume Watching' : 'Watch Movie'}</button>
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-like-movie="${m.id}">${liked ? 'Liked' : 'Like'} (${(m.likes || 0) + (liked ? 1 : 0)})</button>
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-movie="${m.id}">${state.wishlist.movies.includes(m.id) ? 'Saved' : 'Save to Wishlist'}</button>
                </div>
            </article>
        `;
        }).join('') : '<p class="ew-meta-note">No matching titles found.</p>';
    }

    function renderPromotions() {
        const tab = state.tabs.promo;
        const grid = document.getElementById('promotions-grid');
        if (!grid) return;

        const items = CATALOG.promotions.filter((p) => {
            if (tab === 'videos') return p.hasVideo;
            if (tab === 'featured') return p.type === 'featured';
            if (tab === 'offers') return Boolean(p.offerCode);
            if (tab === 'followed') return state.following.brands.includes(p.brand);
            return true;
        });

        grid.innerHTML = items.length ? items.map((p) => {
            const liked = state.likedPromos.includes(p.id);
            const saved = state.wishlist.promotions.includes(p.id);
            const followed = state.following.brands.includes(p.brand);
            return `
                <article class="ew-panel">
                    <div class="ew-media-thumb" style="background: ${p.grad};">
                        <span class="ew-media-pill">${escapeHtml(p.brand)}</span>
                        <strong>${escapeHtml(p.title)}</strong>
                    </div>
                    <p style="font-size: 13px; color: #475569;">${escapeHtml(p.desc)}</p>
                    <p style="margin-top: 8px; font-size: 13px;"><strong>Offer:</strong> ${escapeHtml(p.discount)} • Code: <code>${escapeHtml(p.offerCode)}</code></p>
                    <div class="ew-card-actions">
                        ${p.hasVideo ? `<button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-watch-promo="${p.id}">Watch Video</button>` : ''}
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-like-promo="${p.id}">${liked ? 'Liked' : 'Like'} (${p.likes + (liked ? 1 : 0)})</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-share-promo="${p.id}">Share</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-promo="${p.id}">${saved ? 'Saved' : 'Save'}</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-follow-brand="${escapeHtml(p.brand)}">${followed ? 'Following' : 'Follow Brand'}</button>
                    </div>
                </article>
            `;
        }).join('') : '<p class="ew-meta-note">No promotions in this view yet.</p>';
    }

    function renderEvents() {
        const tab = state.tabs.event;
        const q = (document.getElementById('event-search-input')?.value || '').trim().toLowerCase();
        const grid = document.getElementById('events-grid');
        if (!grid) return;

        if (tab === 'tickets') {
            const tickets = state.bookings.filter((b) => b.type === 'event' && b.status === 'Confirmed');
            grid.innerHTML = tickets.length ? tickets.map((t) => `
                <article class="ew-panel">
                    <span class="ew-badge shortlisted">Ticket Ready</span>
                    <h3 style="margin-top: 8px;">${escapeHtml(t.title)}</h3>
                    <p style="font-size: 13px; color: #475569;">${escapeHtml(t.venue)} • ${escapeHtml(t.date)}</p>
                    <p style="font-size: 13px; margin-top: 6px;">Pass Code: <code>${escapeHtml(t.ticketCode || t.id)}</code></p>
                    <div class="ew-card-actions">
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-download-ticket="${t.id}">Download Ticket</button>
                    </div>
                </article>
            `).join('') : '<p class="ew-meta-note">No active event tickets yet. Book an event pass to generate your ticket.</p>';
            return;
        }

        const items = CATALOG.events.filter((ev) => {
            const matchTab = tab === 'upcoming' ? ev.upcoming : true;
            const matchQ = !q || ev.title.toLowerCase().includes(q) || ev.city.toLowerCase().includes(q) || ev.venue.toLowerCase().includes(q);
            return matchTab && matchQ;
        });

        grid.innerHTML = items.length ? items.map((ev) => `
            <article class="ew-panel">
                <div class="ew-media-thumb" style="background: ${ev.grad};">
                    <span class="ew-media-pill">${escapeHtml(ev.city)} • ₹${ev.price}</span>
                    <strong>${escapeHtml(ev.title)}</strong>
                </div>
                <p style="font-size: 13px; color: #475569;">${escapeHtml(ev.venue)}</p>
                <p style="font-size: 13px;">${escapeHtml(ev.date)} at ${escapeHtml(ev.time)}</p>
                <div class="ew-card-actions">
                    <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-book-event="${ev.id}">Book Pass</button>
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-view-event="${ev.id}">Details</button>
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-event="${ev.id}">${state.wishlist.events.includes(ev.id) ? 'Saved' : 'Save'}</button>
                </div>
            </article>
        `).join('') : '<p class="ew-meta-note">No events matched your search.</p>';
    }

    function renderTalent() {
        const tab = state.tabs.talent;
        const q = (document.getElementById('talent-search-input')?.value || '').trim().toLowerCase();
        const grid = document.getElementById('talent-grid');
        if (!grid) return;

        if (tab === 'updates') {
            grid.innerHTML = CATALOG.talent.map((t) => `
                <article class="ew-panel">
                    <div style="display:flex;justify-content:space-between;align-items:center;">
                        <strong>${escapeHtml(t.name)}</strong>
                        <span class="ew-badge review">${escapeHtml(t.role)}</span>
                    </div>
                    <p style="margin-top: 8px; font-size: 14px;">"${escapeHtml(t.latestPost)}"</p>
                    <div class="ew-card-actions">
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-view-talent="${t.id}">View Profile</button>
                    </div>
                </article>
            `).join('');
            return;
        }

        if (tab === 'network') {
            const followedIds = [...state.following.actors, ...state.following.influencers];
            const followedList = CATALOG.talent.filter((t) => followedIds.includes(t.id));
            grid.innerHTML = `
                <article class="ew-panel" style="grid-column: 1 / -1;">
                    <h3>Followers &amp; Following Summary</h3>
                    <p style="font-size: 13.5px; color: #475569; margin-top: 6px;">
                        You are following <strong>${state.following.actors.length}</strong> Actors and <strong>${state.following.influencers.length}</strong> Influencers.
                    </p>
                </article>
                ${followedList.map((t) => `
                    <article class="ew-panel">
                        <h3>${escapeHtml(t.name)}</h3>
                        <p class="ew-meta-note">${escapeHtml(t.role)} • ${t.followers.toLocaleString()} followers</p>
                        <div class="ew-card-actions">
                            <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-follow-talent="${t.id}">Unfollow</button>
                        </div>
                    </article>
                `).join('')}
            `;
            return;
        }

        const items = CATALOG.talent.filter((t) => {
            const matchTab = tab === 'popular' ? t.popular : tab === 'influencers' ? t.kind === 'influencer' : t.kind === 'actor';
            const matchQ = !q || t.name.toLowerCase().includes(q) || t.city.toLowerCase().includes(q) || t.role.toLowerCase().includes(q);
            return matchTab && matchQ;
        });

        grid.innerHTML = items.length ? items.map((t) => {
            const bucket = t.kind === 'actor' ? 'actors' : 'influencers';
            const isFollowing = state.following[bucket].includes(t.id);
            const isSaved = state.wishlist.talent.includes(t.id);
            return `
                <article class="ew-panel">
                    <h3>${escapeHtml(t.name)}</h3>
                    <p class="ew-meta-note">${escapeHtml(t.role)} • ${escapeHtml(t.city)} • ${t.followers.toLocaleString()} followers</p>
                    <p style="font-size: 13px; margin-top: 8px;">${escapeHtml(t.bio)}</p>
                    <div class="ew-card-actions">
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-view-talent="${t.id}">View Profile</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-follow-talent="${t.id}">${isFollowing ? 'Following' : 'Follow'}</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-talent="${t.id}">${isSaved ? 'Saved' : 'Save'}</button>
                    </div>
                </article>
            `;
        }).join('') : '<p class="ew-meta-note">No matching profiles found.</p>';
    }

    function renderManagers() {
        const tab = state.tabs.manager;
        const q = (document.getElementById('manager-search-input')?.value || '').trim().toLowerCase();
        const grid = document.getElementById('managers-grid');
        if (!grid) return;

        if (tab === 'compare') {
            const selected = CATALOG.managers.filter((m) => state.compareManagers.includes(m.id));
            grid.innerHTML = `
                <article class="ew-panel" style="grid-column: 1 / -1; overflow-x: auto;">
                    <h3 style="margin-bottom: 10px;">Compare Event Managers</h3>
                    ${selected.length ? `
                        <table class="ew-compare-table">
                            <thead><tr><th>Feature</th>${selected.map((m) => `<th>${escapeHtml(m.name)}</th>`).join('')}</tr></thead>
                            <tbody>
                                <tr><td>City</td>${selected.map((m) => `<td>${escapeHtml(m.city)}</td>`).join('')}</tr>
                                <tr><td>Rating</td>${selected.map((m) => `<td>★ ${escapeHtml(m.rating)}</td>`).join('')}</tr>
                                <tr><td>Events Completed</td>${selected.map((m) => `<td>${m.eventsDone}+</td>`).join('')}</tr>
                                <tr><td>Starting Package</td>${selected.map((m) => `<td>${escapeHtml(m.startingPrice)}</td>`).join('')}</tr>
                                <tr><td>Services</td>${selected.map((m) => `<td>${escapeHtml(m.services.join(', '))}</td>`).join('')}</tr>
                            </tbody>
                        </table>
                    ` : '<p class="ew-meta-note">Select at least 1 event manager using "Compare" in Discover Companies.</p>'}
                </article>
            `;
            return;
        }

        if (tab === 'services') {
            grid.innerHTML = CATALOG.managers.map((m) => `
                <article class="ew-panel">
                    <h3>${escapeHtml(m.name)}</h3>
                    <p class="ew-meta-note">${escapeHtml(m.city)} • Starting ${escapeHtml(m.startingPrice)}</p>
                    <p style="font-size: 13px; margin-top: 8px;"><strong>Services:</strong> ${escapeHtml(m.services.join(' • '))}</p>
                    <div class="ew-card-actions">
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-enquire-mgr="${m.id}">Request Event Services</button>
                    </div>
                </article>
            `).join('');
            return;
        }

        const items = CATALOG.managers.filter((m) => !q || m.name.toLowerCase().includes(q) || m.city.toLowerCase().includes(q) || m.services.join(' ').toLowerCase().includes(q));
        grid.innerHTML = items.map((m) => {
            const isFollowing = state.following.managers.includes(m.name);
            const isCompared = state.compareManagers.includes(m.id);
            const isSaved = state.wishlist.managers.includes(m.id);
            return `
                <article class="ew-panel">
                    <h3>${escapeHtml(m.name)}</h3>
                    <p class="ew-meta-note">${escapeHtml(m.city)} • ★ ${escapeHtml(m.rating)} • ${m.eventsDone}+ events</p>
                    <p style="font-size: 13px; margin-top: 8px;">${escapeHtml(m.desc)}</p>
                    <div class="ew-card-actions">
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-enquire-mgr="${m.id}">Send Enquiry</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-portfolio-mgr="${m.id}">View Portfolio</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-compare-mgr="${m.id}">${isCompared ? 'Comparing ✓' : 'Compare'}</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-follow-mgr="${escapeHtml(m.name)}">${isFollowing ? 'Following' : 'Follow'}</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-mgr="${m.id}">${isSaved ? 'Saved' : 'Save'}</button>
                    </div>
                </article>
            `;
        }).join('');
    }

    function renderBookings() {
        const tab = state.tabs.booking;
        const list = document.getElementById('bookings-list');
        if (!list) return;

        const items = state.bookings.filter((b) => {
            if (tab === 'refund') return b.status === 'Cancelled & Refunded';
            if (tab === 'all') return true;
            return b.type === tab;
        });

        list.innerHTML = items.length ? items.map((b) => `
            <article class="ew-panel">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                    <strong>${escapeHtml(b.title)}</strong>
                    <span class="ew-badge ${b.status === 'Cancelled & Refunded' ? 'closed' : 'shortlisted'}">${escapeHtml(b.status)}</span>
                </div>
                <p class="ew-meta-note" style="margin-top:6px;">Ref: ${escapeHtml(b.id)} • ${escapeHtml(b.venue)} • ${escapeHtml(b.date)}</p>
                <p style="font-size:13px;margin-top:6px;">Amount: <strong>${escapeHtml(b.amount)}</strong>${b.refundNote ? ` • ${escapeHtml(b.refundNote)}` : ''}</p>
                <div class="ew-card-actions">
                    ${b.type === 'event' && b.status === 'Confirmed' ? `<button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-download-ticket="${b.id}">Download Ticket</button>` : ''}
                    ${b.status !== 'Cancelled & Refunded' ? `<button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-cancel-booking="${b.id}">Cancel &amp; Refund</button>` : ''}
                </div>
            </article>
        `).join('') : '<p class="ew-meta-note">No bookings in this category.</p>';
    }

    function renderWishlist() {
        const tab = state.tabs.wish;
        const grid = document.getElementById('wishlist-grid');
        if (!grid) return;

        let html = '';
        if (tab === 'movies') {
            html = CATALOG.movies.filter((m) => state.wishlist.movies.includes(m.id)).map((m) => `
                <article class="ew-panel"><h3>${escapeHtml(m.title)}</h3><p class="ew-meta-note">${escapeHtml(m.genre)}</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-watch-movie="${m.id}">Watch</button><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-movie="${m.id}">Remove</button></div></article>
            `).join('');
        } else if (tab === 'events') {
            html = CATALOG.events.filter((e) => state.wishlist.events.includes(e.id)).map((e) => `
                <article class="ew-panel"><h3>${escapeHtml(e.title)}</h3><p class="ew-meta-note">${escapeHtml(e.city)} • ${escapeHtml(e.date)}</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-book-event="${e.id}">Book Pass</button><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-event="${e.id}">Remove</button></div></article>
            `).join('');
        } else if (tab === 'promotions') {
            html = CATALOG.promotions.filter((p) => state.wishlist.promotions.includes(p.id)).map((p) => `
                <article class="ew-panel"><h3>${escapeHtml(p.title)}</h3><p class="ew-meta-note">${escapeHtml(p.brand)} • ${escapeHtml(p.discount)}</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-promo="${p.id}">Remove</button></div></article>
            `).join('');
        } else if (tab === 'talent') {
            html = CATALOG.talent.filter((t) => state.wishlist.talent.includes(t.id)).map((t) => `
                <article class="ew-panel"><h3>${escapeHtml(t.name)}</h3><p class="ew-meta-note">${escapeHtml(t.role)}</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-talent="${t.id}">Remove</button></div></article>
            `).join('');
        } else if (tab === 'managers') {
            html = CATALOG.managers.filter((m) => state.wishlist.managers.includes(m.id)).map((m) => `
                <article class="ew-panel"><h3>${escapeHtml(m.name)}</h3><p class="ew-meta-note">${escapeHtml(m.city)}</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-wish-mgr="${m.id}">Remove</button></div></article>
            `).join('');
        }
        grid.innerHTML = html || '<p class="ew-meta-note">No saved items in this wishlist category.</p>';
    }

    function renderFollowing() {
        const tab = state.tabs.follow;
        const grid = document.getElementById('following-grid');
        if (!grid) return;

        let html = '';
        if (tab === 'actors' || tab === 'influencers') {
            const ids = state.following[tab] || [];
            html = CATALOG.talent.filter((t) => ids.includes(t.id)).map((t) => `
                <article class="ew-panel"><h3>${escapeHtml(t.name)}</h3><p class="ew-meta-note">${escapeHtml(t.role)} • ${escapeHtml(t.city)}</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-view-talent="${t.id}">View Profile</button><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-follow-talent="${t.id}">Unfollow</button></div></article>
            `).join('');
        } else if (tab === 'brands') {
            html = (state.following.brands || []).map((b) => `
                <article class="ew-panel"><h3>${escapeHtml(b)}</h3><p class="ew-meta-note">Followed Brand</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-follow-brand="${escapeHtml(b)}">Unfollow</button></div></article>
            `).join('');
        } else if (tab === 'managers') {
            html = (state.following.managers || []).map((mName) => `
                <article class="ew-panel"><h3>${escapeHtml(mName)}</h3><p class="ew-meta-note">Followed Event Manager</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-follow-mgr="${escapeHtml(mName)}">Unfollow</button></div></article>
            `).join('');
        }
        grid.innerHTML = html || '<p class="ew-meta-note">You are not following anyone in this category yet.</p>';
    }

    function renderNotifications() {
        const unread = state.notifications.filter((n) => !n.read).length;
        const dot = document.getElementById('notif-dot');
        if (dot) dot.style.display = unread > 0 ? 'block' : 'none';
        const navBadge = document.getElementById('notif-nav-badge');
        if (navBadge) navBadge.textContent = String(unread);

        const popList = document.getElementById('notif-list');
        if (popList) {
            popList.innerHTML = state.notifications.slice(0, 5).map((n) => `
                <div class="ew-notif-item ${n.read ? '' : 'unread'}">
                    <strong>${escapeHtml(n.title)}</strong>
                    <p>${escapeHtml(n.body)}</p>
                    <small>${escapeHtml(n.time)}</small>
                </div>
            `).join('');
        }

        const tab = state.tabs.notif;
        const pageList = document.getElementById('notifications-page-list');
        if (pageList) {
            const items = state.notifications.filter((n) => tab === 'all' || n.category === tab);
            pageList.innerHTML = items.length ? items.map((n) => `
                <article class="ew-panel">
                    <div style="display:flex;justify-content:space-between;align-items:center;">
                        <strong>${escapeHtml(n.title)}</strong>
                        <span class="ew-badge ${n.read ? 'closed' : 'shortlisted'}">${n.read ? 'Read' : 'New'}</span>
                    </div>
                    <p style="font-size:13.5px;margin-top:6px;">${escapeHtml(n.body)}</p>
                    <small class="ew-meta-note">${escapeHtml(n.time)}</small>
                </article>
            `).join('') : '<p class="ew-meta-note">No notifications in this category.</p>';
        }
    }

    function renderAll() {
        syncHeaderAndProfile();
        renderHome();
        renderMovies();
        renderPromotions();
        renderEvents();
        renderTalent();
        renderManagers();
        renderBookings();
        renderWishlist();
        renderFollowing();
        renderNotifications();
    }

    function bindSubtabs(containerId, key, renderFn) {
        const el = document.getElementById(containerId);
        if (!el) return;
        el.addEventListener('click', (e) => {
            const btn = e.target.closest('.ew-subtab');
            if (!btn) return;
            const tabVal = Object.values(btn.dataset)[0];
            state.tabs[key] = tabVal;
            el.querySelectorAll('.ew-subtab').forEach((b) => b.classList.toggle('active', b === btn));
            saveState();
            renderFn();
        });
    }

    document.getElementById('movie-view-select')?.addEventListener('change', (e) => {
        state.tabs.movie = e.target.value;
        saveState();
        renderMovies();
    });
    bindSubtabs('promo-subtabs', 'promo', renderPromotions);
    bindSubtabs('events-subtabs', 'event', renderEvents);
    bindSubtabs('talent-subtabs', 'talent', renderTalent);
    bindSubtabs('managers-subtabs', 'manager', renderManagers);
    bindSubtabs('bookings-subtabs', 'booking', renderBookings);
    bindSubtabs('wishlist-subtabs', 'wish', renderWishlist);
    bindSubtabs('following-subtabs', 'follow', renderFollowing);
    bindSubtabs('notif-subtabs', 'notif', renderNotifications);

    document.getElementById('movie-search-input')?.addEventListener('input', renderMovies);
    document.getElementById('movie-genre-filter')?.addEventListener('change', renderMovies);
    document.getElementById('movie-language-filter')?.addEventListener('change', renderMovies);
    document.getElementById('event-search-input')?.addEventListener('input', renderEvents);
    document.getElementById('talent-search-input')?.addEventListener('input', renderTalent);
    document.getElementById('manager-search-input')?.addEventListener('input', renderManagers);

    document.getElementById('clear-recent-btn')?.addEventListener('click', () => {
        state.recentIds = [];
        saveState();
        renderHome();
        showToast('Cleared recently viewed content');
    });

    function markAllRead() {
        state.notifications.forEach((n) => { n.read = true; });
        saveState();
        renderNotifications();
        showToast('All notifications marked as read');
    }
    document.getElementById('mark-notifs-read')?.addEventListener('click', markAllRead);
    document.getElementById('notifs-page-mark-read')?.addEventListener('click', markAllRead);

    // Global delegated clicks for dynamic cards
    document.addEventListener('click', (e) => {
        const t = e.target;

        const watchMovieId = t.closest('[data-watch-movie]')?.dataset.watchMovie;
        if (watchMovieId) {
            const m = CATALOG.movies.find((x) => x.id === watchMovieId);
            if (!m) return;
            addRecent(m.id);
            state.movieViews = state.movieViews || {};
            state.movieViews[m.id] = (state.movieViews[m.id] || 0) + 1;
            state.watchHistory = [{ id: m.id, title: m.title, watchedAt: 'Just now', progress: m.progress || 25 }, ...state.watchHistory.filter((x) => x.id !== m.id)];
            saveState();
            const videoSrc = m.videoUrl || '/assets/video/entertainment-world-intro.mp4';
            openModal(`Now Streaming — ${m.title}`, `
                <div class="ew-video-stage" style="padding: 12px;">
                    <video controls autoplay style="width: 100%; max-height: 340px; border-radius: 10px; background: #000;" src="${escapeHtml(videoSrc)}">
                        Your browser does not support HTML5 video playback.
                    </video>
                </div>
                <p style="font-size:13px;font-weight:600;color:#0f172a;">Uploaded by: ${escapeHtml(m.studio || 'Production Studio')}</p>
                <p style="font-size:13px;color:#475569;margin-top:4px;">${escapeHtml(m.language)} • ${escapeHtml(m.genre)} • ${escapeHtml(m.duration)} • ${escapeHtml(formatViews(getMovieViews(m)))}</p>
                <p style="font-size:13.5px;margin-top:8px;">${escapeHtml(m.desc)}</p>
            `);
            renderHome();
            renderMovies();
            return;
        }

        const likeMovieId = t.closest('[data-like-movie]')?.dataset.likeMovie;
        if (likeMovieId) {
            state.likedMovies = state.likedMovies || [];
            const idx = state.likedMovies.indexOf(likeMovieId);
            if (idx >= 0) state.likedMovies.splice(idx, 1);
            else state.likedMovies.push(likeMovieId);
            saveState();
            renderMovies();
            return;
        }

        const wishMovieId = t.closest('[data-wish-movie]')?.dataset.wishMovie;
        if (wishMovieId) {
            const m = CATALOG.movies.find((x) => x.id === wishMovieId);
            toggleWishlist('movies', wishMovieId, m?.title || 'Movie');
            return;
        }

        const watchPromoId = t.closest('[data-watch-promo]')?.dataset.watchPromo;
        if (watchPromoId) {
            const p = CATALOG.promotions.find((x) => x.id === watchPromoId);
            if (p) openModal(p.title, `<div class="ew-video-stage"><h3>▶ Promotional Video — ${escapeHtml(p.brand)}</h3><p style="margin-top:8px;">${escapeHtml(p.desc)}</p></div><p>Use code <code>${escapeHtml(p.offerCode)}</code> for ${escapeHtml(p.discount)}</p>`);
            return;
        }

        const likePromoId = t.closest('[data-like-promo]')?.dataset.likePromo;
        if (likePromoId) {
            const idx = state.likedPromos.indexOf(likePromoId);
            if (idx >= 0) state.likedPromos.splice(idx, 1);
            else state.likedPromos.push(likePromoId);
            saveState();
            renderPromotions();
            return;
        }

        const sharePromoId = t.closest('[data-share-promo]')?.dataset.sharePromo;
        if (sharePromoId) {
            const p = CATALOG.promotions.find((x) => x.id === sharePromoId);
            if (p) {
                navigator.clipboard?.writeText(`${p.title} — Code: ${p.offerCode}`).catch(() => {});
                showToast(`Copied promo share link & code (${p.offerCode})`);
            }
            return;
        }

        const wishPromoId = t.closest('[data-wish-promo]')?.dataset.wishPromo;
        if (wishPromoId) {
            const p = CATALOG.promotions.find((x) => x.id === wishPromoId);
            toggleWishlist('promotions', wishPromoId, p?.title || 'Promotion');
            return;
        }

        const followBrand = t.closest('[data-follow-brand]')?.dataset.followBrand;
        if (followBrand) {
            toggleFollow('brands', followBrand, followBrand);
            return;
        }

        const viewEventId = t.closest('[data-view-event]')?.dataset.viewEvent;
        if (viewEventId) {
            const ev = CATALOG.events.find((x) => x.id === viewEventId);
            if (ev) {
                addRecent(ev.id);
                openModal(ev.title, `<p><strong>Venue:</strong> ${escapeHtml(ev.venue)}, ${escapeHtml(ev.city)}</p><p><strong>Date:</strong> ${escapeHtml(ev.date)} at ${escapeHtml(ev.time)}</p><p style="margin-top:8px;">${escapeHtml(ev.desc)}</p><div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-book-event="${ev.id}">Book Pass (₹${ev.price})</button></div>`);
            }
            return;
        }

        const bookEventId = t.closest('[data-book-event]')?.dataset.bookEvent;
        if (bookEventId) {
            const ev = CATALOG.events.find((x) => x.id === bookEventId);
            if (!ev) return;
            const ref = `BK-${Date.now().toString().slice(-6)}`;
            const code = `EW-PASS-${Date.now().toString().slice(-5)}`;
            state.bookings.unshift({ id: ref, type: 'event', title: ev.title, venue: `${ev.venue}, ${ev.city}`, date: `${ev.date} • ${ev.time}`, amount: `₹${ev.price}`, status: 'Confirmed', ticketCode: code, refundNote: '' });
            pushNotification('booking', `Event Pass Booked: ${ev.title}`, `Ticket ${code} is ready in Events & Passes.`);
            closeModal();
            showToast(`Booked event pass (${code})`);
            renderAll();
            return;
        }

        const wishEventId = t.closest('[data-wish-event]')?.dataset.wishEvent;
        if (wishEventId) {
            const ev = CATALOG.events.find((x) => x.id === wishEventId);
            toggleWishlist('events', wishEventId, ev?.title || 'Event');
            return;
        }

        const dlTicketId = t.closest('[data-download-ticket]')?.dataset.downloadTicket;
        if (dlTicketId) {
            const b = state.bookings.find((x) => x.id === dlTicketId);
            if (b) {
                const txt = `ENTERTAINMENT WORLD - EVENT PASS\nBooking Ref: ${b.id}\nEvent: ${b.title}\nVenue: ${b.venue}\nDate: ${b.date}\nPass Code: ${b.ticketCode || b.id}\nHolder: ${state.profile.fullName}\nStatus: ${b.status}\n`;
                const blob = new Blob([txt], { type: 'text/plain' });
                const a = document.createElement('a');
                a.href = URL.createObjectURL(blob);
                a.download = `${b.id}-ticket.txt`;
                a.click();
                showToast(`Downloaded ticket for ${b.title}`);
            }
            return;
        }

        const viewTalentId = t.closest('[data-view-talent]')?.dataset.viewTalent;
        if (viewTalentId) {
            const tal = CATALOG.talent.find((x) => x.id === viewTalentId);
            if (tal) openModal(`${tal.name} — ${tal.role}`, `<p><strong>City:</strong> ${escapeHtml(tal.city)} • <strong>Languages:</strong> ${escapeHtml(tal.languages)}</p><p><strong>Followers:</strong> ${tal.followers.toLocaleString()}</p><p style="margin-top:8px;">${escapeHtml(tal.bio)}</p><p style="margin-top:8px;"><strong>Latest Update:</strong> "${escapeHtml(tal.latestPost)}"</p>`);
            return;
        }

        const followTalentId = t.closest('[data-follow-talent]')?.dataset.followTalent;
        if (followTalentId) {
            const tal = CATALOG.talent.find((x) => x.id === followTalentId);
            if (tal) toggleFollow(tal.kind === 'actor' ? 'actors' : 'influencers', tal.id, tal.name);
            return;
        }

        const wishTalentId = t.closest('[data-wish-talent]')?.dataset.wishTalent;
        if (wishTalentId) {
            const tal = CATALOG.talent.find((x) => x.id === wishTalentId);
            toggleWishlist('talent', wishTalentId, tal?.name || 'Profile');
            return;
        }

        const portfolioMgrId = t.closest('[data-portfolio-mgr]')?.dataset.portfolioMgr;
        if (portfolioMgrId) {
            const m = CATALOG.managers.find((x) => x.id === portfolioMgrId);
            if (m) openModal(`${m.name} — Portfolio`, `<p><strong>City:</strong> ${escapeHtml(m.city)} • <strong>Rating:</strong> ★ ${escapeHtml(m.rating)}</p><p><strong>Services:</strong> ${escapeHtml(m.services.join(', '))}</p><p style="margin-top:8px;">${escapeHtml(m.portfolio)}</p>`);
            return;
        }

        const compareMgrId = t.closest('[data-compare-mgr]')?.dataset.compareMgr;
        if (compareMgrId) {
            const idx = state.compareManagers.indexOf(compareMgrId);
            if (idx >= 0) state.compareManagers.splice(idx, 1);
            else state.compareManagers.push(compareMgrId);
            saveState();
            renderManagers();
            return;
        }

        const followMgrName = t.closest('[data-follow-mgr]')?.dataset.followMgr;
        if (followMgrName) {
            toggleFollow('managers', followMgrName, followMgrName);
            return;
        }

        const wishMgrId = t.closest('[data-wish-mgr]')?.dataset.wishMgr;
        if (wishMgrId) {
            const m = CATALOG.managers.find((x) => x.id === wishMgrId);
            toggleWishlist('managers', wishMgrId, m?.name || 'Event Manager');
            return;
        }

        const enquireMgrId = t.closest('[data-enquire-mgr]')?.dataset.enquireMgr;
        if (enquireMgrId) {
            const m = CATALOG.managers.find((x) => x.id === enquireMgrId);
            if (!m) return;
            openModal(`Send Enquiry — ${m.name}`, `
                <form id="mgr-enquiry-form" class="ew-form-grid">
                    <div class="ew-field full">
                        <label for="enq-service">Event Type / Service</label>
                        <select id="enq-service" class="ew-select">${m.services.map((s) => `<option value="${escapeHtml(s)}">${escapeHtml(s)}</option>`).join('')}</select>
                    </div>
                    <div class="ew-field full">
                        <label for="enq-date">Preferred Event Date</label>
                        <input id="enq-date" class="ew-input" type="date" required>
                    </div>
                    <div class="ew-field full">
                        <label for="enq-notes">Requirements</label>
                        <textarea id="enq-notes" class="ew-textarea" rows="3" placeholder="Guest count, venue preference, budget..."></textarea>
                    </div>
                    <div class="ew-field full"><button type="submit" class="ew-btn ew-btn-primary">Submit Enquiry</button></div>
                </form>
            `);
            document.getElementById('mgr-enquiry-form')?.addEventListener('submit', (ev) => {
                ev.preventDefault();
                const srv = document.getElementById('enq-service').value;
                const dt = document.getElementById('enq-date').value;
                const ref = `ENQ-${Date.now().toString().slice(-5)}`;
                state.bookings.unshift({ id: ref, type: 'enquiry', title: `${srv} Enquiry`, venue: m.name, date: dt || 'TBD', amount: 'Quote Pending', status: 'Enquiry Sent', refundNote: '' });
                pushNotification('booking', `Enquiry Sent to ${m.name}`, `Reference ${ref} for ${srv}.`);
                closeModal();
                showToast(`Enquiry sent to ${m.name}`);
                renderAll();
            });
            return;
        }

        const cancelBookingId = t.closest('[data-cancel-booking]')?.dataset.cancelBooking;
        if (cancelBookingId) {
            const b = state.bookings.find((x) => x.id === cancelBookingId);
            if (b) {
                b.status = 'Cancelled & Refunded';
                b.refundNote = b.amount.startsWith('₹') ? `Refunded ${b.amount} to original method` : 'Enquiry cancelled';
                pushNotification('booking', `Booking Cancelled: ${b.id}`, b.refundNote);
                showToast(`Booking ${b.id} cancelled & refunded`);
                renderAll();
            }
        }
    });

    // Profile & Settings handlers
    document.getElementById('profile-photo-upload')?.addEventListener('change', (e) => {
        const file = e.target.files && e.target.files[0];
        if (!file) return;
        const reader = new FileReader();
        reader.onload = () => {
            if (typeof reader.result === 'string') {
                state.profile.photoUrl = reader.result;
                saveState();
                syncHeaderAndProfile();
                showToast('Profile photo updated');
            }
        };
        reader.readAsDataURL(file);
    });

    document.getElementById('user-profile-form')?.addEventListener('submit', (e) => {
        e.preventDefault();
        state.profile.fullName = document.getElementById('up-full-name').value.trim() || state.profile.fullName;
        state.profile.phone = document.getElementById('up-phone').value.trim();
        state.profile.dob = document.getElementById('up-dob').value;
        state.profile.gender = document.getElementById('up-gender').value;
        state.profile.city = document.getElementById('up-city').value.trim();
        state.profile.languages = document.getElementById('up-languages').value.trim();
        state.profile.bio = document.getElementById('up-bio').value.trim();
        saveState();
        renderAll();
        showToast('Profile & preferences saved');
    });

    [
        ['priv-public-profile', 'privacy', 'publicProfile'],
        ['priv-recommendations', 'privacy', 'recommendations'],
        ['priv-location', 'privacy', 'location'],
        ['acc-movie-alerts', 'accountSettings', 'movieAlerts'],
        ['acc-event-reminders', 'accountSettings', 'eventReminders'],
        ['acc-promo-alerts', 'accountSettings', 'promoAlerts']
    ].forEach(([id, group, key]) => {
        document.getElementById(id)?.addEventListener('change', (e) => {
            state[group][key] = e.target.checked;
            saveState();
            showToast('Settings updated');
        });
    });

    renderAll();
})();
