(() => {
    const LOGIN_URL = '/users-login.html';

    const state = {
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
        profile: null,
        movies: [],
        promotions: [],
        events: [],
        talent: [],
        managers: [],
        savedItems: [],
        bookings: [],
        notifications: [],
        compareManagers: [],
        recentMovieIds: []
    };

    const $ = (s) => document.querySelector(s);

    function esc(val) {
        return String(val ?? '')
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    function showToast(msg) {
        const el = document.getElementById('ew-toast');
        if (!el) return;
        el.textContent = msg;
        el.hidden = false;
        clearTimeout(showToast._t);
        showToast._t = setTimeout(() => { el.hidden = true; }, 3000);
    }

    async function api(url, options = {}) {
        const res = await fetch(url, { credentials: 'same-origin', ...options });
        if (res.status === 401 || res.status === 403) {
            window.location.href = LOGIN_URL;
            throw new Error('Authentication required');
        }
        const ct = res.headers.get('content-type') || '';
        const data = ct.includes('application/json') ? await res.json().catch(() => ({})) : {};
        if (!res.ok) throw new Error(data.message || data.error || `Request failed (${res.status})`);
        return data;
    }

    function isSaved(itemType, targetId) {
        return state.savedItems.some((s) => s.itemType === itemType && Number(s.targetId) === Number(targetId));
    }

    async function toggleSaved(itemType, targetId, title, subtitle) {
        await api('/api/users/dashboard/wishlist/toggle', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ itemType, targetId: Number(targetId), title: title || 'Item', subtitle: subtitle || '' })
        });
        await loadOverview();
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
        if (backdrop) {
            backdrop.querySelectorAll('video').forEach((v) => v.pause());
            backdrop.hidden = true;
        }
    }

    document.getElementById('user-modal-close')?.addEventListener('click', closeModal);
    document.getElementById('user-modal-backdrop')?.addEventListener('click', (e) => {
        if (e.target.id === 'user-modal-backdrop') closeModal();
    });

    function switchView(viewId) {
        state.activeView = viewId;
        document.querySelectorAll('.ew-view').forEach((v) => v.classList.toggle('active', v.dataset.viewPanel === viewId));
        document.querySelectorAll('.ew-nav-item').forEach((n) => n.classList.toggle('active', n.dataset.view === viewId));
        document.getElementById('ew-sidebar')?.classList.remove('open');
        document.getElementById('ew-sidebar-backdrop')?.classList.remove('open');
        renderAll();
    }

    document.querySelectorAll('[data-view]').forEach((btn) => btn.addEventListener('click', () => switchView(btn.dataset.view)));
    document.querySelectorAll('[data-goto-view]').forEach((btn) => btn.addEventListener('click', () => {
        const np = document.getElementById('notif-popover');
        const up = document.getElementById('user-menu-popover');
        if (np) np.hidden = true;
        if (up) up.hidden = true;
        switchView(btn.dataset.gotoView);
    }));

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
        const up = document.getElementById('user-menu-popover');
        if (up) up.hidden = true;
        const pop = document.getElementById('notif-popover');
        if (pop) pop.hidden = !pop.hidden;
    });
    document.getElementById('user-menu-btn')?.addEventListener('click', (e) => {
        e.stopPropagation();
        const np = document.getElementById('notif-popover');
        if (np) np.hidden = true;
        const pop = document.getElementById('user-menu-popover');
        if (pop) pop.hidden = !pop.hidden;
    });
    document.addEventListener('click', () => {
        const np = document.getElementById('notif-popover');
        const up = document.getElementById('user-menu-popover');
        if (np) np.hidden = true;
        if (up) up.hidden = true;
    });

    async function doSignOut() {
        if (window.EWAuth?.signOut) {
            await window.EWAuth.signOut();
            return;
        }
        try { await fetch('/api/auth/logout', { method: 'POST', credentials: 'same-origin' }); } catch (_) {}
        sessionStorage.removeItem('ew_session_USER');
        window.location.href = LOGIN_URL;
    }
    document.getElementById('signout-btn')?.addEventListener('click', doSignOut);
    document.getElementById('topbar-signout-btn')?.addEventListener('click', doSignOut);

    function syncProfileHeader() {
        const p = state.profile;
        if (!p) return;
        const initials = (p.fullName || 'EW').trim().split(/\s+/).slice(0, 2).map((w) => w[0]?.toUpperCase() || '').join('') || 'EW';
        if ($('#topbar-user-name')) $('#topbar-user-name').textContent = p.fullName || 'Member';
        if ($('#user-name')) $('#user-name').textContent = p.fullName || 'Member';
        if ($('#user-email')) $('#user-email').textContent = p.email || '';
        if ($('#hero-user-name')) $('#hero-user-name').textContent = `Welcome, ${p.fullName || 'Member'}`;
        if ($('#hero-user-meta')) $('#hero-user-meta').textContent = [p.city, p.bio].filter(Boolean).join(' • ') || 'Complete your profile preferences to personalize movies, events & creator discovery.';
        if ($('#profile-view-name')) $('#profile-view-name').textContent = p.fullName || '';
        if ($('#profile-view-email')) $('#profile-view-email').textContent = p.email || '';

        [
            ['topbar-avatar-img', 'topbar-avatar-fallback'],
            ['hero-avatar-img', 'hero-avatar-fallback'],
            ['profile-view-photo', 'profile-view-photo-fallback']
        ].forEach(([imgId, fbId]) => {
            const img = document.getElementById(imgId);
            const fb = document.getElementById(fbId);
            if (fb) fb.textContent = initials;
            if (img && p.photoUrl) {
                img.src = p.photoUrl;
                img.hidden = false;
                if (fb) fb.hidden = true;
            } else if (img && fb) {
                img.hidden = true;
                fb.hidden = false;
            }
        });

        if ($('#up-full-name')) $('#up-full-name').value = p.fullName || '';
        if ($('#up-email')) $('#up-email').value = p.email || '';
        if ($('#up-phone')) $('#up-phone').value = p.phone || '';
        if ($('#up-dob')) $('#up-dob').value = p.dob || '';
        if ($('#up-gender')) $('#up-gender').value = p.gender || '';
        if ($('#up-city')) $('#up-city').value = p.city || '';
        if ($('#up-languages')) $('#up-languages').value = p.bio || '';
        if ($('#up-bio')) $('#up-bio').value = p.bio || '';
        if ($('#priv-public-profile')) $('#priv-public-profile').checked = p.publicProfile !== false;
        if ($('#priv-recommendations')) $('#priv-recommendations').checked = true;
        if ($('#priv-location')) $('#priv-location').checked = true;
        if ($('#acc-movie-alerts')) $('#acc-movie-alerts').checked = p.emailAlerts !== false;
        if ($('#acc-event-reminders')) $('#acc-event-reminders').checked = p.eventReminders !== false;
        if ($('#acc-promo-alerts')) $('#acc-promo-alerts').checked = p.emailAlerts !== false;
    }

    function renderHome() {
        const wishCount = state.savedItems.filter((s) => s.itemType.startsWith('USER_WISHLIST_')).length;
        const followCount = state.savedItems.filter((s) => s.itemType.startsWith('USER_FOLLOW_')).length;
        const activeBookings = state.bookings.filter((b) => b.status !== 'CANCELLED_REFUNDED').length;

        const statsEl = $('#home-stats-grid');
        if (statsEl) {
            statsEl.innerHTML = [
                { label: 'Studio Movies & Reels', val: state.movies.length, view: 'movies' },
                { label: 'Active Events & Shows', val: state.events.length, view: 'events' },
                { label: 'My Bookings', val: activeBookings, view: 'bookings' },
                { label: 'Wishlist / Following', val: `${wishCount} / ${followCount}`, view: 'wishlist' }
            ].map((k) => `<article class="ew-stat-card" style="cursor:pointer;" data-home-jump="${k.view}"><span class="ew-stat-label">${esc(k.label)}</span><strong class="ew-stat-value">${esc(k.val)}</strong></article>`).join('');
            statsEl.querySelectorAll('[data-home-jump]').forEach((el) => el.addEventListener('click', () => switchView(el.dataset.homeJump)));
        }

        const featGrid = $('#home-featured-grid');
        if (featGrid) {
            featGrid.innerHTML = state.movies.length
                ? state.movies.slice(0, 3).map(movieCardHtml).join('')
                : '<p class="ew-meta-note">No movies or casting showreels published by studios yet.</p>';
        }

        const recGrid = $('#home-recommended-grid');
        if (recGrid) {
            recGrid.innerHTML = state.talent.length
                ? state.talent.slice(0, 3).map(talentCardHtml).join('')
                : '<p class="ew-meta-note">No verified actors or influencers registered yet.</p>';
        }

        const trGrid = $('#home-trending-grid');
        if (trGrid) {
            trGrid.innerHTML = state.events.length
                ? state.events.slice(0, 3).map(eventCardHtml).join('')
                : '<p class="ew-meta-note">No live events scheduled yet.</p>';
        }

        const recentGrid = $('#home-recent-grid');
        if (recentGrid) {
            const recentMovies = state.movies.filter((m) => state.recentMovieIds.includes(Number(m.id)));
            recentGrid.innerHTML = recentMovies.length
                ? recentMovies.map(movieCardHtml).join('')
                : '<p class="ew-meta-note">Play a studio movie or trailer to see your recently viewed content here.</p>';
        }
    }

    function movieCardHtml(m) {
        const saved = isSaved('USER_WISHLIST_MOVIE', m.id);
        const avg = Number(m.avgRating || 0).toFixed(1);
        const rCount = Number(m.ratingCount || 0);
        const cCount = Number(m.commentCount || 0);
        return `
            <article class="ew-panel">
                <div class="ew-media-thumb" style="background:linear-gradient(135deg,#0f172a,#312e81); ${m.thumbUrl ? `background-image:linear-gradient(180deg,rgba(15,23,42,0.35),rgba(15,23,42,0.88)),url('${esc(m.thumbUrl)}');background-size:cover;background-position:center;` : ''}">
                    <span class="ew-media-pill">${esc(m.genre || 'Showreel')}${m.format && m.format !== m.genre ? ' · ' + esc(m.format) : ''}</span>
                    <strong>${esc(m.title)}</strong>
                </div>
                <p class="ew-meta-note">${esc(m.studio)} ${m.releaseLabel ? '• ' + esc(m.releaseLabel) : ''}</p>
                <div style="display:flex; gap:10px; align-items:center; font-size:12px; margin-top:4px; color:#b45309; font-weight:700;">
                    <span>★ ${avg} (${rCount} ${rCount === 1 ? 'rating' : 'ratings'})</span>
                    <span style="color:#475569;">💬 ${cCount} ${cCount === 1 ? 'comment' : 'comments'}</span>
                </div>
                <p style="font-size:13px; margin-top:8px;">${esc(m.desc || '')}</p>
                <div class="ew-card-actions">
                    <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-play-movie="${m.id}">Watch</button>
                    ${m.companyId && m.movieId ? `<button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-rate-movie="${m.id}">★ Rate &amp; Comment</button>` : ''}
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-toggle-save="USER_WISHLIST_MOVIE" data-id="${m.id}" data-title="${esc(m.title)}" data-sub="${esc(m.studio)}">${saved ? 'Saved ✓' : 'Save'}</button>
                </div>
            </article>`;
    }

    function renderMovies() {
        const q = ($('#movie-search-input')?.value || '').trim().toLowerCase();
        const genre = ($('#movie-genre-filter')?.value || '').trim().toLowerCase();
        const lang = ($('#movie-language-filter')?.value || '').trim().toLowerCase();
        const kindTab = state.tabs.movie;
        let filtered = state.movies.filter((m) => {
            if (kindTab === 'trailers' && m.kind !== 'trailer') return false;
            if (kindTab === 'history' && !state.recentMovieIds.includes(Number(m.id))) return false;
            if (genre && !`${m.genre || ''} ${m.format || ''} ${m.desc || ''}`.toLowerCase().includes(genre)) return false;
            if (lang && !`${m.language || ''} ${m.releaseLabel || ''} ${m.desc || ''}`.toLowerCase().includes(lang)) return false;
            if (q && ![m.title, m.studio, m.genre, m.format, m.language, m.desc].join(' ').toLowerCase().includes(q)) return false;
            return true;
        });
        if (kindTab === 'top-rated') {
            filtered = [...filtered].sort((a, b) => Number(b.avgRating || 0) - Number(a.avgRating || 0) || Number(b.ratingCount || 0) - Number(a.ratingCount || 0));
        }
        const grid = $('#movies-grid');
        if (grid) {
            grid.innerHTML = filtered.length
                ? filtered.map(movieCardHtml).join('')
                : '<p class="ew-meta-note">No movies or reels match your search criteria yet.</p>';
        }
    }

    function renderPromotions() {
        const tab = state.tabs.promo;
        const followedBrandIds = new Set(state.savedItems.filter((s) => s.itemType === 'USER_FOLLOW_BRAND').map((s) => Number(s.targetId)));
        const items = state.promotions.filter((p) => {
            if (tab === 'followed') return followedBrandIds.has(Number(p.id));
            return true;
        });
        const grid = $('#promotions-grid');
        if (!grid) return;
        grid.innerHTML = items.length ? items.map((p) => {
            const saved = isSaved('USER_WISHLIST_PROMO', p.id);
            const following = isSaved('USER_FOLLOW_BRAND', p.id);
            return `
                <article class="ew-panel">
                    <div class="ew-media-thumb" style="background:linear-gradient(135deg,#059669,#10b981);">
                        <span class="ew-media-pill">${esc(p.brand)}</span>
                        <strong>${esc(p.title)}</strong>
                    </div>
                    <p style="font-size:13px;">${esc(p.desc || '')}</p>
                    <p class="ew-meta-note" style="margin-top:6px;">Code: <strong>${esc(p.offerCode)}</strong> • ${esc(p.targetLocations || '')}</p>
                    <div class="ew-card-actions">
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-toggle-save="USER_FOLLOW_BRAND" data-id="${p.id}" data-title="${esc(p.brand)}" data-sub="${esc(p.title)}">${following ? 'Following Brand' : 'Follow Brand'}</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-toggle-save="USER_WISHLIST_PROMO" data-id="${p.id}" data-title="${esc(p.title)}" data-sub="${esc(p.brand)}">${saved ? 'Saved ✓' : 'Save'}</button>
                    </div>
                </article>`;
        }).join('') : '<p class="ew-meta-note">No active brand promotion campaigns published yet.</p>';
    }

    function eventCardHtml(e) {
        const saved = isSaved('USER_WISHLIST_EVENT', e.id);
        return `
            <article class="ew-panel">
                <div class="ew-media-thumb" style="background:linear-gradient(135deg,#1e1b4b,#6366f1);">
                    <span class="ew-media-pill">${esc(e.city || 'India')} • ${esc(e.date || '')}</span>
                    <strong>${esc(e.title)}</strong>
                </div>
                <p class="ew-meta-note">${esc(e.venue || '')} • Organized by ${esc(e.organizer)}</p>
                <p style="font-size:13px; margin-top:6px;">${esc(e.desc || '')}</p>
                <div class="ew-card-actions">
                    <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-book-event="${e.id}">Book Event Pass</button>
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-toggle-save="USER_WISHLIST_EVENT" data-id="${e.id}" data-title="${esc(e.title)}" data-sub="${esc(e.city)}">${saved ? 'Saved ✓' : 'Save'}</button>
                </div>
            </article>`;
    }

    function renderEvents() {
        const tab = state.tabs.event;
        const grid = $('#events-grid');
        if (!grid) return;
        if (tab === 'tickets') {
            const eventBookings = state.bookings.filter((b) => b.bookingType === 'EVENT_PASS');
            grid.innerHTML = eventBookings.length ? eventBookings.map((b) => `
                <article class="ew-panel">
                    <h3>${esc(b.title)}</h3>
                    <p class="ew-meta-note">${esc(b.venueOrHost)} • ${esc(b.scheduledSlot)}</p>
                    <p style="margin-top:8px;">Ticket Pass: <strong>${esc(b.ticketCode || b.bookingCode)}</strong> • Status: <strong>${esc(b.status)}</strong></p>
                </article>`).join('') : '<p class="ew-meta-note">No event pass bookings yet.</p>';
            return;
        }
        const q = ($('#event-search-input')?.value || '').trim().toLowerCase();
        const filtered = state.events.filter((e) => !q || [e.title, e.city, e.venue, e.organizer].join(' ').toLowerCase().includes(q));
        grid.innerHTML = filtered.length ? filtered.map(eventCardHtml).join('') : '<p class="ew-meta-note">No upcoming public events available yet.</p>';
    }

    function talentCardHtml(t) {
        const followType = t.kind === 'influencer' ? 'USER_FOLLOW_INFLUENCER' : 'USER_FOLLOW_ACTOR';
        const following = isSaved(followType, t.id);
        const saved = isSaved('USER_WISHLIST_TALENT', t.id);
        return `
            <article class="ew-panel">
                <h3>${esc(t.name)} ${t.verified ? '<span class="ew-verified-pill">Verified</span>' : ''}</h3>
                <p class="ew-meta-note">${esc(t.role)} • ${esc(t.city || '')}</p>
                <p style="font-size:13px; margin-top:8px;">${esc(t.bio || 'No bio added yet.')}</p>
                <div class="ew-card-actions">
                    <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-toggle-save="${followType}" data-id="${t.id}" data-title="${esc(t.name)}" data-sub="${esc(t.role)}">${following ? 'Following ✓' : 'Follow'}</button>
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-toggle-save="USER_WISHLIST_TALENT" data-id="${t.id}" data-title="${esc(t.name)}" data-sub="${esc(t.city)}">${saved ? 'Saved ✓' : 'Save'}</button>
                </div>
            </article>`;
    }

    function renderTalent() {
        const tab = state.tabs.talent;
        const q = ($('#talent-search-input')?.value || '').trim().toLowerCase();
        const filtered = state.talent.filter((t) => {
            if (tab === 'actors' && t.kind === 'influencer') return false;
            if (tab === 'influencers' && t.kind !== 'influencer') return false;
            if (q && ![t.name, t.role, t.city, t.bio].join(' ').toLowerCase().includes(q)) return false;
            return true;
        });
        const grid = $('#talent-grid');
        if (grid) {
            grid.innerHTML = filtered.length ? filtered.map(talentCardHtml).join('') : '<p class="ew-meta-note">No registered actors or influencers match your filter.</p>';
        }
    }

    function renderManagers() {
        const tab = state.tabs.manager;
        const grid = $('#managers-grid');
        if (!grid) return;
        const q = ($('#manager-search-input')?.value || '').trim().toLowerCase();
        if (tab === 'compare') {
            const selected = state.managers.filter((m) => state.compareManagers.includes(Number(m.id)));
            grid.innerHTML = selected.length ? `
                <article class="ew-panel" style="grid-column:1 / -1;">
                    <table class="ew-compare-table">
                        <thead><tr><th>Attribute</th>${selected.map((m) => `<th>${esc(m.name)}</th>`).join('')}</tr></thead>
                        <tbody>
                            <tr><td>City</td>${selected.map((m) => `<td>${esc(m.city)}</td>`).join('')}</tr>
                            <tr><td>Specialization</td>${selected.map((m) => `<td>${esc(m.specialization)}</td>`).join('')}</tr>
                        </tbody>
                    </table>
                </article>` : '<p class="ew-meta-note">Select Event Managers using "Compare" in Discover Companies.</p>';
            return;
        }
        const items = state.managers.filter((m) => !q || [m.name, m.city, m.specialization].join(' ').toLowerCase().includes(q));
        grid.innerHTML = items.length ? items.map((m) => {
            const following = isSaved('USER_FOLLOW_MANAGER', m.id);
            const saved = isSaved('USER_WISHLIST_MANAGER', m.id);
            const isComp = state.compareManagers.includes(Number(m.id));
            return `
                <article class="ew-panel">
                    <h3>${esc(m.name)}</h3>
                    <p class="ew-meta-note">${esc(m.city)} • ${esc(m.specialization)}</p>
                    <p style="font-size:13px; margin-top:8px;">${esc(m.desc || '')}</p>
                    <div class="ew-card-actions">
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-enquire-mgr="${m.id}">Send Enquiry</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-compare-mgr="${m.id}">${isComp ? 'Comparing ✓' : 'Compare'}</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-toggle-save="USER_FOLLOW_MANAGER" data-id="${m.id}" data-title="${esc(m.name)}" data-sub="${esc(m.city)}">${following ? 'Following' : 'Follow'}</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-toggle-save="USER_WISHLIST_MANAGER" data-id="${m.id}" data-title="${esc(m.name)}" data-sub="${esc(m.city)}">${saved ? 'Saved ✓' : 'Save'}</button>
                    </div>
                </article>`;
        }).join('') : '<p class="ew-meta-note">No verified event management companies available yet.</p>';
    }

    function renderBookings() {
        const tab = state.tabs.booking;
        const list = $('#bookings-list');
        if (!list) return;
        const items = state.bookings.filter((b) => {
            if (tab === 'refund') return b.status === 'CANCELLED_REFUNDED';
            if (tab === 'event') return b.bookingType === 'EVENT_PASS';
            if (tab === 'enquiry') return b.bookingType === 'MANAGER_ENQUIRY';
            return true;
        });
        list.innerHTML = items.length ? items.map((b) => `
            <article class="ew-panel">
                <h3>${esc(b.title)}</h3>
                <p class="ew-meta-note">${esc(b.bookingCode)} • ${esc(b.venueOrHost)} ${b.scheduledSlot ? '• ' + esc(b.scheduledSlot) : ''}</p>
                <p style="margin-top:8px;">Amount: <strong>₹${Number(b.amount || 0).toLocaleString('en-IN')}</strong> • Status: <strong>${esc(b.status)}</strong></p>
                ${b.ticketCode ? `<p class="ew-meta-note">Ticket Code: <strong>${esc(b.ticketCode)}</strong></p>` : ''}
                ${b.notes ? `<p class="ew-meta-note">${esc(b.notes)}</p>` : ''}
                ${b.refundNote ? `<p class="ew-meta-note">${esc(b.refundNote)}</p>` : ''}
                ${b.status !== 'CANCELLED_REFUNDED' ? `<div class="ew-card-actions"><button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-cancel-booking="${b.id}">Cancel Booking</button></div>` : ''}
            </article>`).join('') : '<p class="ew-meta-note">No bookings or event enquiries in your account yet.</p>';
    }

    function renderSavedTab(gridSel, prefixMap, activeTab) {
        const grid = $(gridSel);
        if (!grid) return;
        const targetType = prefixMap[activeTab];
        const items = state.savedItems.filter((s) => s.itemType === targetType);
        grid.innerHTML = items.length ? items.map((s) => `
            <article class="ew-panel">
                <h3>${esc(s.title)}</h3>
                <p class="ew-meta-note">${esc(s.subtitle)}</p>
                <div class="ew-card-actions">
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-toggle-save="${esc(s.itemType)}" data-id="${s.targetId}" data-title="${esc(s.title)}" data-sub="${esc(s.subtitle)}">Remove</button>
                </div>
            </article>`).join('') : '<p class="ew-meta-note">No saved items in this category yet.</p>';
    }

    function renderNotifications() {
        const unread = state.notifications.filter((n) => !n.read);
        if ($('#notif-nav-badge')) $('#notif-nav-badge').textContent = unread.length;
        if ($('#notif-dot')) $('#notif-dot').style.display = unread.length > 0 ? 'block' : 'none';
        const popList = $('#notif-list');
        if (popList) {
            popList.innerHTML = state.notifications.slice(0, 6).map((n) => `
                <div class="ew-notif-item" style="background:${n.read ? '#fff' : '#fff5f7'};cursor:pointer;" data-mark-notif="${n.id}">
                    <strong>${esc(n.title)}</strong>
                    <div class="ew-meta-note">${esc(n.body)}</div>
                </div>`).join('') || '<p class="ew-meta-note" style="padding:10px;">No notifications yet.</p>';
        }
        const pageList = $('#notifications-page-list');
        if (pageList) {
            pageList.innerHTML = state.notifications.map((n) => `
                <article class="ew-panel" style="border-left:4px solid ${n.read ? '#e2e8f0' : '#be123c'};">
                    <h3>${esc(n.title)}</h3>
                    <p>${esc(n.body)}</p>
                    <p class="ew-meta-note">${esc(n.time)} ${n.read ? '• Read' : '• Unread'}</p>
                </article>`).join('') || '<p class="ew-meta-note">No notifications yet.</p>';
        }
    }

    function renderAll() {
        syncProfileHeader();
        renderHome();
        renderMovies();
        renderPromotions();
        renderEvents();
        renderTalent();
        renderManagers();
        renderBookings();
        renderSavedTab('#wishlist-grid', {
            movies: 'USER_WISHLIST_MOVIE',
            events: 'USER_WISHLIST_EVENT',
            promotions: 'USER_WISHLIST_PROMO',
            talent: 'USER_WISHLIST_TALENT',
            managers: 'USER_WISHLIST_MANAGER'
        }, state.tabs.wish);
        renderSavedTab('#following-grid', {
            actors: 'USER_FOLLOW_ACTOR',
            influencers: 'USER_FOLLOW_INFLUENCER',
            brands: 'USER_FOLLOW_BRAND',
            managers: 'USER_FOLLOW_MANAGER'
        }, state.tabs.follow);
        renderNotifications();
    }

    async function loadOverview() {
        const d = await api('/api/users/dashboard/overview');
        state.profile = d.profile;
        state.movies = d.movies || [];
        state.promotions = d.promotions || [];
        state.events = d.events || [];
        state.talent = d.talent || [];
        state.managers = d.managers || [];
        state.savedItems = d.savedItems || [];
        state.bookings = d.bookings || [];
        state.notifications = d.notifications || [];
        renderAll();
    }

    document.addEventListener('click', async (e) => {
        const sub = e.target.closest('.ew-subtab');
        if (sub) {
            sub.parentElement.querySelectorAll('.ew-subtab').forEach((b) => b.classList.remove('active'));
            sub.classList.add('active');
            if (sub.dataset.promoTab) state.tabs.promo = sub.dataset.promoTab;
            if (sub.dataset.eventTab) state.tabs.event = sub.dataset.eventTab;
            if (sub.dataset.talentTab) state.tabs.talent = sub.dataset.talentTab;
            if (sub.dataset.managerTab) state.tabs.manager = sub.dataset.managerTab;
            if (sub.dataset.bookingTab) state.tabs.booking = sub.dataset.bookingTab;
            if (sub.dataset.wishTab) state.tabs.wish = sub.dataset.wishTab;
            if (sub.dataset.followTab) state.tabs.follow = sub.dataset.followTab;
            if (sub.dataset.notifTab) state.tabs.notif = sub.dataset.notifTab;
            renderAll();
            return;
        }

        const saveBtn = e.target.closest('[data-toggle-save]');
        if (saveBtn) {
            try {
                await toggleSaved(saveBtn.dataset.toggleSave, saveBtn.dataset.id, saveBtn.dataset.title, saveBtn.dataset.sub);
                showToast('Updated saved list.');
            } catch (err) { showToast(err.message); }
            return;
        }

        const playBtn = e.target.closest('[data-play-movie]');
        const rateBtn = e.target.closest('[data-rate-movie]');
        if (playBtn || rateBtn) {
            const targetMovieId = Number((playBtn || rateBtn).dataset.playMovie || (playBtn || rateBtn).dataset.rateMovie);
            const m = state.movies.find((x) => Number(x.id) === targetMovieId);
            if (!m) return;
            if (playBtn) {
                state.recentMovieIds = [Number(m.id), ...state.recentMovieIds.filter((x) => x !== Number(m.id))].slice(0, 6);
                renderHome();
            }
            const url = String(m.videoUrl || '');
            const player = playBtn
                ? (/\.(mp4|webm|ogg|mov)(\?.*)?$/i.test(url) || url.startsWith('/uploads/')
                    ? `<video controls autoplay style="width:100%;max-height:320px;border-radius:12px;background:#000;" src="${esc(url)}"></video>`
                    : `<p>${url ? `<a class="ew-btn ew-btn-primary ew-btn-sm" href="${esc(url)}" target="_blank" rel="noopener noreferrer">Open Video Link ↗</a>` : 'No video URL uploaded.'}</p>`)
                : '';

            const canReview = Boolean(m.companyId && m.movieId);
            const reviewBoxHtml = canReview ? `
                <hr style="margin:14px 0;border:none;border-top:1px solid #e2e8f0;">
                <div id="mv-rev-summary" style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
                    <strong>Audience Rating: ★ <span id="mv-rev-avg">${Number(m.avgRating || 0).toFixed(1)}</span> / 5 (<span id="mv-rev-cnt">${Number(m.ratingCount || 0)}</span> ratings)</strong>
                    <span class="ew-meta-note"><span id="mv-cmt-cnt">${Number(m.commentCount || 0)}</span> comments</span>
                </div>
                <form id="mv-review-form" style="display:grid;gap:8px;margin-bottom:12px;padding:10px;background:#f8fafc;border-radius:10px;">
                    <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
                        <span style="font-size:13px;font-weight:700;">Your Rating:</span>
                        <div id="mv-star-btns" style="display:flex;gap:4px;">
                            ${[1, 2, 3, 4, 5].map(n => `<button type="button" class="ew-btn ew-btn-outline ew-btn-sm mv-star-pick" data-val="${n}" style="padding:4px 9px;">${n} ★</button>`).join('')}
                        </div>
                        <input type="hidden" id="mv-selected-rating" value="5">
                    </div>
                    <textarea id="mv-comment-inp" class="ew-input" rows="2" placeholder="Write your comment or review about this movie..."></textarea>
                    <div style="display:flex;justify-content:flex-end;">
                        <button type="submit" class="ew-btn ew-btn-primary ew-btn-sm">Submit Rating &amp; Comment</button>
                    </div>
                </form>
                <div id="mv-reviews-list" style="max-height:220px;overflow-y:auto;display:grid;gap:8px;"><p class="ew-meta-note">Loading comments...</p></div>
            ` : '';

            openModal(m.title, `${player}<p style="margin-top:10px;"><strong>${esc(m.studio)}</strong> · <span class="ew-meta-note">${esc(m.genre || 'Movie')}</span></p><p>${esc(m.desc || '')}</p>${reviewBoxHtml}`);

            if (canReview) {
                let chosenRating = 5;
                const highlightStars = (val) => {
                    chosenRating = val;
                    document.getElementById('mv-selected-rating').value = String(val);
                    document.querySelectorAll('.mv-star-pick').forEach(btn => {
                        const active = Number(btn.dataset.val) <= val;
                        btn.style.background = active ? '#f59e0b' : '';
                        btn.style.color = active ? '#fff' : '';
                        btn.style.borderColor = active ? '#f59e0b' : '';
                    });
                };
                highlightStars(5);
                document.querySelectorAll('.mv-star-pick').forEach(btn => btn.addEventListener('click', () => highlightStars(Number(btn.dataset.val))));

                const renderReviewsList = (data) => {
                    m.avgRating = data.avgRating || 0;
                    m.ratingCount = data.ratingCount || 0;
                    m.commentCount = data.commentCount || 0;
                    const avgEl = document.getElementById('mv-rev-avg');
                    const cntEl = document.getElementById('mv-rev-cnt');
                    const cmtEl = document.getElementById('mv-cmt-cnt');
                    if (avgEl) avgEl.textContent = Number(m.avgRating).toFixed(1);
                    if (cntEl) cntEl.textContent = String(m.ratingCount);
                    if (cmtEl) cmtEl.textContent = String(m.commentCount);
                    const listBox = document.getElementById('mv-reviews-list');
                    if (listBox) {
                        const revs = data.reviews || [];
                        listBox.innerHTML = revs.length ? revs.map(r => `
                            <div style="padding:8px 10px;border:1px solid #e2e8f0;border-radius:8px;font-size:13px;">
                                <div style="display:flex;justify-content:space-between;gap:8px;">
                                    <strong>${esc(r.reviewerName)} <small style="color:#64748b;">(${esc(r.reviewerRole)})</small></strong>
                                    ${r.rating ? `<span style="color:#b45309;font-weight:700;">${'★'.repeat(r.rating)} (${r.rating}/5)</span>` : ''}
                                </div>
                                ${r.commentText ? `<div style="margin-top:4px;">${esc(r.commentText)}</div>` : ''}
                                <div style="font-size:11px;color:#94a3b8;margin-top:2px;">${esc(String(r.createdAt || '').replace('T', ' ').slice(0, 16))}</div>
                            </div>`).join('') : '<p class="ew-meta-note">No ratings or comments yet. Be the first to rate!</p>';
                    }
                    renderMovies();
                };

                api(`/api/movies/${m.companyId}/${encodeURIComponent(m.movieId)}/reviews`).then(renderReviewsList).catch(() => {});

                document.getElementById('mv-review-form')?.addEventListener('submit', async (ev) => {
                    ev.preventDefault();
                    try {
                        const res = await api(`/api/movies/${m.companyId}/${encodeURIComponent(m.movieId)}/reviews`, {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({
                                rating: chosenRating,
                                commentText: document.getElementById('mv-comment-inp')?.value || '',
                                movieTitle: m.title
                            })
                        });
                        if (document.getElementById('mv-comment-inp')) document.getElementById('mv-comment-inp').value = '';
                        renderReviewsList(res);
                        showToast('Thank you! Your rating and comment have been published.');
                    } catch (err) {
                        showToast(err.message);
                    }
                });
            }
            return;
        }

        const bookBtn = e.target.closest('[data-book-event]');
        if (bookBtn) {
            const ev = state.events.find((x) => Number(x.id) === Number(bookBtn.dataset.bookEvent));
            if (!ev) return;
            const amount = Number(ev.price || 0);
            try {
                if (amount > 0) {
                    if (!window.EWRazorpay) {
                        throw new Error('Razorpay checkout script is not loaded.');
                    }
                    await window.EWRazorpay.checkout({
                        amount,
                        currency: 'INR',
                        receipt: `evt_pass_${ev.id}`,
                        description: `Event Pass: ${ev.title}`,
                        buttonEl: bookBtn,
                        metadata: {
                            moduleType: 'EVENT_PASS',
                            targetId: ev.id,
                            title: ev.title,
                            venueOrHost: `${ev.venue} (${ev.organizer})`,
                            scheduledSlot: `${ev.date} ${ev.time}`.trim()
                        }
                    });
                    showToast('Razorpay payment verified & Event Pass confirmed!');
                } else {
                    await api('/api/users/dashboard/bookings', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({
                            bookingType: 'EVENT_PASS',
                            targetId: ev.id,
                            title: ev.title,
                            venueOrHost: `${ev.venue} (${ev.organizer})`,
                            scheduledSlot: `${ev.date} ${ev.time}`.trim(),
                            amount: 0
                        })
                    });
                    showToast('Free event pass confirmed!');
                }
                await loadOverview();
            } catch (err) {
                if (err && err.cancelled) return;
                showToast(err.message);
            }
            return;
        }

        const enqBtn = e.target.closest('[data-enquire-mgr]');
        if (enqBtn) {
            const m = state.managers.find((x) => Number(x.id) === Number(enqBtn.dataset.enquireMgr));
            if (!m) return;
            const slot = prompt(`Preferred date for ${m.name}:`, new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10));
            if (!slot) return;
            try {
                await api('/api/users/dashboard/bookings', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        bookingType: 'MANAGER_ENQUIRY',
                        targetId: m.id,
                        title: `Event Enquiry — ${m.name}`,
                        venueOrHost: m.name,
                        scheduledSlot: slot,
                        amount: 0
                    })
                });
                showToast('Event manager enquiry sent!');
                await loadOverview();
            } catch (err) { showToast(err.message); }
            return;
        }

        const cmpBtn = e.target.closest('[data-compare-mgr]');
        if (cmpBtn) {
            const id = Number(cmpBtn.dataset.compareMgr);
            state.compareManagers = state.compareManagers.includes(id)
                ? state.compareManagers.filter((x) => x !== id)
                : [...state.compareManagers.slice(-2), id];
            renderManagers();
            return;
        }

        const cancelBtn = e.target.closest('[data-cancel-booking]');
        if (cancelBtn) {
            try {
                await api(`/api/users/dashboard/bookings/${cancelBtn.dataset.cancelBooking}/cancel`, { method: 'POST' });
                showToast('Booking cancelled.');
                await loadOverview();
            } catch (err) { showToast(err.message); }
            return;
        }

        const notifItem = e.target.closest('[data-mark-notif]');
        if (notifItem) {
            await api(`/api/users/dashboard/notifications/${notifItem.dataset.markNotif}/read`, { method: 'POST' });
            await loadOverview();
        }
    });

    ['movie-view-select', 'movie-genre-filter', 'movie-language-filter'].forEach((id) => document.getElementById(id)?.addEventListener('change', (e) => {
        if (id === 'movie-view-select') state.tabs.movie = e.target.value;
        renderMovies();
    }));
    document.getElementById('movie-search-input')?.addEventListener('input', renderMovies);
    document.getElementById('event-search-input')?.addEventListener('input', renderEvents);
    document.getElementById('talent-search-input')?.addEventListener('input', renderTalent);
    document.getElementById('manager-search-input')?.addEventListener('input', renderManagers);

    document.getElementById('clear-recent-btn')?.addEventListener('click', () => {
        state.recentMovieIds = [];
        renderHome();
    });

    ['mark-notifs-read', 'notifs-page-mark-read'].forEach((id) => document.getElementById(id)?.addEventListener('click', async () => {
        await api('/api/users/dashboard/notifications/read-all', { method: 'POST' });
        await loadOverview();
    }));

    document.getElementById('profile-photo-upload')?.addEventListener('change', async (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        const fd = new FormData();
        fd.append('photo', file);
        try {
            await api('/api/users/dashboard/profile/photo', { method: 'POST', body: fd });
            showToast('Profile photo updated.');
            await loadOverview();
        } catch (err) { showToast(err.message); }
    });

    document.getElementById('user-profile-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await api('/api/users/dashboard/profile', {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    fullName: document.getElementById('up-full-name')?.value,
                    phone: document.getElementById('up-phone')?.value,
                    dateOfBirth: document.getElementById('up-dob')?.value,
                    gender: document.getElementById('up-gender')?.value,
                    city: document.getElementById('up-city')?.value,
                    bio: document.getElementById('up-bio')?.value || document.getElementById('up-languages')?.value,
                    publicProfile: document.getElementById('priv-public-profile')?.checked,
                    emailAlerts: document.getElementById('acc-movie-alerts')?.checked,
                    eventReminders: document.getElementById('acc-event-reminders')?.checked
                })
            });
            showToast('Profile saved.');
            await loadOverview();
        } catch (err) { showToast(err.message); }
    });

    (async () => {
        if (window.EWAuth?.getReadySession) {
            const session = await window.EWAuth.getReadySession();
            if (!session) return;
        }
        try {
            await loadOverview();
        } catch (err) {
            showToast(err.message);
        }
    })();
})();
