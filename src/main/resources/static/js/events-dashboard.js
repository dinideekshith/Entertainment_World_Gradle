(() => {
    const banner = document.getElementById('org-banner');
    const navItems = document.querySelectorAll('.nav-item[data-view]');
    const views = document.querySelectorAll('.view-section');
    const sidebar = document.getElementById('org-sidebar');
    let eventsCache = [];

    function notify(msg, type = 'success') {
        banner.textContent = msg;
        banner.className = `status-banner ${type}`;
        banner.hidden = false;
        window.scrollTo({ top: 0, behavior: 'smooth' });
    }
    function esc(v) {
        return String(v ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }
    async function api(url, options = {}) {
        const res = await fetch(url, { credentials: 'same-origin', ...options });
        if (res.status === 401 || res.status === 403) {
            window.location.href = document.body.dataset.login || '/events-login.html';
            throw new Error('Authentication required');
        }
        const ct = res.headers.get('content-type') || '';
        const data = ct.includes('application/json') ? await res.json().catch(() => ({})) : null;
        if (!res.ok) throw new Error(data?.message || `Request failed (${res.status})`);
        return data ?? res;
    }
    function openModal(title, html) {
        document.getElementById('org-modal-title').textContent = title;
        document.getElementById('org-modal-body').innerHTML = html;
        document.getElementById('org-modal').hidden = false;
    }
    document.getElementById('org-modal-close')?.addEventListener('click', () => { document.getElementById('org-modal').hidden = true; });
    document.getElementById('org-mobile-menu-btn')?.addEventListener('click', () => sidebar.classList.toggle('open'));

    function switchView(target) {
        banner.hidden = true;
        navItems.forEach((b) => b.classList.toggle('active', b.dataset.view === target));
        views.forEach((v) => { v.hidden = v.id !== `view-${target}`; });
        if (sidebar) sidebar.classList.remove('open');
    }
    function openSection(view) {
        switchView(view);
        if (view === 'overview') loadOverview();
        if (view === 'profile') loadProfile();
        if (view === 'posts') loadPosts();
        if (view === 'manage-events') loadEvents();
        if (view === 'organizer-passes') loadOrganizerPasses();
        if (view === 'professionals') loadProfessionals();
        if (view === 'casting-studios') loadCastingStudios(true);
        if (view === 'prof-bookings') loadProfBookings();
        if (view === 'client-enquiries') loadClientEnquiries();
        if (view === 'shortlist') loadShortlist();
        if (view === 'venues') loadVenuesWorkflow();
        if (view === 'service-vendors') loadServiceVendorsWorkflow();
        if (view === 'wishlist') loadWishlist();
        if (view === 'team-builder') loadTeamBuilder();
        if (view === 'budget') loadBudgetView();
        if (view === 'schedule') loadScheduleView();
        if (view === 'reviews') loadReviews();
        if (view === 'payments') loadPayments();
        if (view === 'reports') loadReports();
        if (view === 'settings') loadSettings();
    }
    navItems.forEach((b) => b.addEventListener('click', () => openSection(b.dataset.view)));
    document.querySelectorAll('[data-jump]').forEach((el) => el.addEventListener('click', (e) => { e.preventDefault(); openSection(el.dataset.jump); }));

    async function refreshEventsCache() {
        eventsCache = await api('/api/events');
        ['tb-event', 'bg-event', 'sc-event'].forEach((id) => {
            const sel = document.getElementById(id);
            if (!sel) return;
            const cur = sel.value;
            sel.innerHTML = eventsCache.map((e) => `<option value="${e.id}">${esc(e.eventName)} (${esc(e.eventDate)})</option>`).join('');
            if (cur) sel.value = cur;
        });
        return eventsCache;
    }

    // 1. OVERVIEW
    async function loadOverview() {
        try {
            const d = await api('/api/organizer/dashboard');
            document.getElementById('org-plan-badge').textContent = d.planLimits?.planName || 'Free Plan';
            document.getElementById('k-total-events').textContent = d.totalEvents;
            document.getElementById('k-upcoming').textContent = d.upcomingEvents;
            document.getElementById('k-completed').textContent = d.completedEvents;
            document.getElementById('k-pend-prof').textContent = d.pendingProfessionalRequests;
            document.getElementById('k-conf-prof').textContent = d.confirmedProfessionalBookings;
            document.getElementById('k-pend-ven').textContent = d.pendingVenueEnquiries;
            document.getElementById('k-conf-ven').textContent = d.confirmedVenueBookings;
            document.getElementById('k-budget').textContent = `₹${Number(d.totalEventBudget || 0).toLocaleString('en-IN')}`;

            const nb = document.getElementById('org-notif-badge');
            if (d.unreadNotifications > 0) { nb.textContent = d.unreadNotifications; nb.hidden = false; } else nb.hidden = true;
            const pbBadge = document.getElementById('org-prof-resp-badge');
            if (pbBadge) {
                const pCnt = Number(d.pendingProfessionalRequests || 0);
                pbBadge.textContent = String(pCnt);
                pbBadge.hidden = pCnt <= 0;
            }
            api('/api/organizer/client-enquiries').then((enqs) => {
                const pendingCount = (enqs || []).filter((q) => String(q.status || '').toUpperCase() === 'ENQUIRY_SENT').length;
                const ceBadge = document.getElementById('org-client-enq-badge');
                if (ceBadge) {
                    ceBadge.textContent = String(pendingCount);
                    ceBadge.hidden = pendingCount <= 0;
                }
            }).catch(() => {});

            document.getElementById('ov-events').innerHTML = (d.upcomingEventsList || []).map((e) => `<p><strong>${esc(e.eventName)}</strong> (${esc(e.eventDate)}) <span class="pill">${esc(e.status)}</span></p>`).join('') || '<p class="brand-subtitle">No upcoming events.</p>';
            document.getElementById('ov-requests').innerHTML = (d.pendingRequests || []).map((r) => `<p><strong>${esc(r.professionalName)}</strong> for ${esc(r.eventName)}${r.counterOfferFee ? ` — <strong style="color:#b45309;">Counter: ₹${Number(r.counterOfferFee).toLocaleString('en-IN')}</strong>` : ''} <span class="pill pill-${esc(r.status)}">${esc(r.status)}</span></p>`).join('') || '<p class="brand-subtitle">No pending requests.</p>';
            document.getElementById('ov-schedule').innerHTML = (d.upcomingSchedule || []).map((s) => `<p><strong>${esc(s.scheduleDate)} ${esc(s.startTime)}</strong> — ${esc(s.title)}</p>`).join('') || '<p class="brand-subtitle">No schedule entries.</p>';
            document.getElementById('ov-payments').innerHTML = (d.recentPayments || []).map((p) => `<p><strong>${esc(p.bookingReference)}</strong> — ${esc(p.payeeName)} (₹${p.bookingAmount}) <span class="pill">${esc(p.paymentStatus)}</span></p>`).join('') || '<p class="brand-subtitle">No payment records.</p>';
            loadCastingStudiosOverview();
        } catch (err) { notify(err.message, 'error'); }
    }

    function loadCastingStudiosOverview() {
        const box = document.getElementById('ov-casting-studios');
        if (box && window.EWCastingShowcase) {
            window.EWCastingShowcase.renderStudiosGrid(box, { limit: 3, forceRefresh: true });
        }
    }

    async function loadCastingRequests() {
        const reqBox = document.getElementById('org-casting-requests-list');
        if (!reqBox) return;
        try {
            const reqs = await api('/api/organizer/casting-requests');
            reqBox.innerHTML = reqs.length ? reqs.map(r => `
                <div class="panel-card" style="padding:14px; margin-bottom:10px; border:1px solid #e5e0d5;">
                    <div style="display:flex; justify-content:space-between; gap:10px; flex-wrap:wrap; align-items:center;">
                        <div>
                            <strong>${esc(r.projectTitle)}</strong> <small>(${esc(r.requestCode)})</small>
                            <div style="font-size:0.85rem; color:#555;">From: <strong>${esc(r.castingCompanyName)}</strong> · Type: ${esc(r.serviceCategory)} · Status: <strong>${esc(r.status)}</strong></div>
                            <div style="font-size:0.84rem; margin-top:4px;">${esc(r.requestDetails || '')}</div>
                            ${r.shootingDates ? `<div style="font-size:0.8rem; color:#666;">Shoot Dates: ${esc(r.shootingDates)} · Budget: ₹${Number(r.proposedBudget || 0).toLocaleString('en-IN')}</div>` : ''}
                        </div>
                        <div style="display:flex; gap:6px; flex-wrap:wrap;">
                            ${r.status === 'PENDING' ? `
                                <button type="button" class="btn-sm btn-primary org-cr-act" data-id="${r.id}" data-act="ACCEPTED">Accept</button>
                                <button type="button" class="btn-sm btn-secondary org-cr-act" data-id="${r.id}" data-act="REJECTED">Reject</button>
                            ` : ''}
                            <button type="button" class="btn-sm btn-secondary org-cr-chat" data-id="${r.id}" data-title="${esc(r.projectTitle)}">Chat / Send Doc</button>
                        </div>
                    </div>
                </div>`).join('') : '<p style="color:#666;">No incoming requests from Casting Companies yet.</p>';
            reqBox.querySelectorAll('.org-cr-act').forEach(b => b.addEventListener('click', async () => {
                const note = prompt(`Optional response note (${b.dataset.act}):`, b.dataset.act === 'ACCEPTED' ? 'Confirmed for production support' : 'Unable to accommodate dates');
                if (note === null) return;
                await api(`/api/organizer/casting-requests/${b.dataset.id}/respond`, {
                    method: 'POST', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ action: b.dataset.act, responseNote: note })
                });
                notify(`Request ${b.dataset.act.toLowerCase()}.`);
                loadCastingRequests();
            }));
            reqBox.querySelectorAll('.org-cr-chat').forEach(b => b.addEventListener('click', async () => {
                const msgs = await api(`/api/organizer/casting-requests/${b.dataset.id}/messages`).catch(() => []);
                const history = msgs.map(m => `${m.senderName} (${m.senderRole}): ${m.messageText}`).join('\n') || 'No messages yet.';
                const txt = prompt(`Messages for ${b.dataset.title}:\n\n${history}\n\nWrite a reply to Casting Studio:`, '');
                if (!txt || !txt.trim()) return;
                await api(`/api/organizer/casting-requests/${b.dataset.id}/messages`, {
                    method: 'POST', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ messageText: txt.trim() })
                });
                notify('Message sent to Casting Company.');
                loadCastingRequests();
            }));
        } catch (err) {
            reqBox.innerHTML = `<p style="color:#991b1b;">${esc(err.message)}</p>`;
        }
    }
    document.getElementById('org-casting-req-refresh')?.addEventListener('click', loadCastingRequests);

    function loadCastingStudios(forceRefresh = false) {
        loadCastingRequests();
        const box = document.getElementById('org-casting-studios-list');
        if (box && window.EWCastingShowcase) {
            window.EWCastingShowcase.renderStudiosGrid(box, {
                forceRefresh,
                searchQuery: document.getElementById('org-studio-search')?.value || ''
            });
        }
    }
    document.getElementById('org-studio-refresh')?.addEventListener('click', () => loadCastingStudios(true));
    document.getElementById('org-studio-search')?.addEventListener('input', () => loadCastingStudios(false));

    // 2. PROFILE
    async function loadProfile() {
        const p = await api('/api/organizer/profile');
        document.getElementById('op-company').value = p.companyName || '';
        document.getElementById('op-spec').value = p.specialization || '';
        document.getElementById('op-email').value = p.email || '';
        document.getElementById('op-phone').value = p.contactNumber || '';
        document.getElementById('op-country').value = p.country || 'India';
        document.getElementById('op-state').value = p.state || '';
        document.getElementById('op-city').value = p.city || '';
        document.getElementById('op-area').value = p.area || '';
        document.getElementById('op-address').value = p.address || '';
        document.getElementById('op-web').value = p.website || '';
        document.getElementById('op-social').value = p.socialLinks || '';
        document.getElementById('op-budget-min').value = p.budgetMin ?? '';
        document.getElementById('op-budget-max').value = p.budgetMax ?? '';
        document.getElementById('op-bio').value = p.bio || '';
        document.getElementById('op-about').value = p.aboutUs || '';
        document.getElementById('op-ver-badge').textContent = p.verificationStatus || 'APPROVED';
        document.getElementById('op-ver-info').textContent = `${p.organizationName || ''} • ${p.documentType || 'Verified'} (${p.documentNumber || 'N/A'})`;
    }
    document.getElementById('org-profile-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const minVal = document.getElementById('op-budget-min').value;
        const maxVal = document.getElementById('op-budget-max').value;
        const budgetMin = minVal !== '' ? Number(minVal) : null;
        const budgetMax = maxVal !== '' ? Number(maxVal) : null;
        if (budgetMin !== null && budgetMax !== null && budgetMax < budgetMin) {
            notify('Maximum event budget must be greater than or equal to minimum budget.', 'error');
            return;
        }
        try {
            await api('/api/organizer/profile', {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    companyName: document.getElementById('op-company').value,
                    specialization: document.getElementById('op-spec').value,
                    email: document.getElementById('op-email').value,
                    contactNumber: document.getElementById('op-phone').value,
                    country: document.getElementById('op-country').value,
                    state: document.getElementById('op-state').value,
                    city: document.getElementById('op-city').value,
                    area: document.getElementById('op-area').value,
                    address: document.getElementById('op-address').value,
                    website: document.getElementById('op-web').value,
                    socialLinks: document.getElementById('op-social').value,
                    budgetMin,
                    budgetMax,
                    bio: document.getElementById('op-bio').value,
                    aboutUs: document.getElementById('op-about').value
                })
            });
            notify('Organizer profile saved.');
        } catch (err) { notify(err.message, 'error'); }
    });

    // 3. POSTS
    async function loadPosts() {
        const posts = await api('/api/organizer/posts');
        const el = document.getElementById('posts-list');
        el.innerHTML = '';
        if (!posts.length) { el.innerHTML = '<p class="brand-subtitle">No posts yet.</p>'; return; }
        posts.forEach((p) => {
            const c = document.createElement('article');
            c.className = 'studio-work-card';
            c.innerHTML = `
                <span class="module-tag">${esc(p.postType)}</span>
                <h3>${esc(p.title || 'Event Post')}</h3>
                <p>${esc(p.description)}</p>
                <small>By ${esc(p.organizerName)} • Likes: ${p.likesCount}</small>
                <div class="btn-row" style="margin-top:0.5rem;">
                    <button type="button" class="btn-sm btn-secondary p-like">👍 Like</button>
                    <button type="button" class="btn-sm btn-danger p-del">Delete</button>
                </div>
            `;
            c.querySelector('.p-like').addEventListener('click', async () => { await api(`/api/organizer/posts/${p.id}/like`, { method: 'POST' }); loadPosts(); });
            c.querySelector('.p-del').addEventListener('click', async () => {
                try { await api(`/api/organizer/posts/${p.id}`, { method: 'DELETE' }); loadPosts(); } catch (err) { notify(err.message, 'error'); }
            });
            el.appendChild(c);
        });
    }
    document.getElementById('post-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await api('/api/organizer/posts', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ title: document.getElementById('ps-title').value, postType: document.getElementById('ps-type').value, description: document.getElementById('ps-desc').value })
            });
            notify('Post published.');
            document.getElementById('post-form').reset();
            loadPosts();
        } catch (err) { notify(err.message, 'error'); }
    });

    // 4 & 5. CREATE & MANAGE EVENTS
    const EVENT_TYPE_CONFIG = {
        'Wedding': {
            namePlaceholder: 'Grand Royal Wedding Celebration',
            guestsLabel: 'Expected Guests *',
            guestsDefault: 500, budgetMin: 500000, budgetMax: 1500000,
            descPlaceholder: 'Describe wedding rituals, decor theme, and hospitality flow...',
            reqPlaceholder: 'Mandap decor, sangeet stage, catering, bridal entry...',
            fields: [
                { id: 'ceremony', label: 'Ceremony Type', type: 'select', options: ['Traditional Wedding', 'Reception', 'Haldi & Sangeet', 'Destination Wedding'] },
                { id: 'catering', label: 'Catering Style', type: 'select', options: ['Pure Veg', 'Veg & Non-Veg', 'Live Counters', 'Custom Menu'] },
                { id: 'decor', label: 'Mandap / Floral Setup', type: 'select', options: ['Required', 'Venue Provided', 'Not Required'] }
            ]
        },
        'Birthday': {
            namePlaceholder: 'Milestone Birthday Bash',
            guestsLabel: 'Expected Guests *',
            guestsDefault: 120, budgetMin: 50000, budgetMax: 200000,
            descPlaceholder: 'Describe party vibe, age group, and celebration highlights...',
            reqPlaceholder: 'Theme balloons, custom cake table, DJ / magician...',
            fields: [
                { id: 'ageGroup', label: 'Celebrant Age Group', type: 'select', options: ['Kids (1-12)', 'Teens (13-19)', 'Adults (20-49)', 'Milestone (50+)'] },
                { id: 'theme', label: 'Party Theme', type: 'text', placeholder: 'e.g., Neon Glow, Bollywood, Minimal Gold' },
                { id: 'entertainment', label: 'Entertainment', type: 'select', options: ['DJ & Host', 'Magician / Games', 'Live Acoustic', 'Photo Booth Only'] }
            ]
        },
        'Corporate Event': {
            namePlaceholder: 'Annual Leadership Summit 2026',
            guestsLabel: 'Expected Attendees *',
            guestsDefault: 300, budgetMin: 250000, budgetMax: 800000,
            descPlaceholder: 'Outline conference agenda, keynote speakers, and networking...',
            reqPlaceholder: 'LED wall, wireless mics, registration desk, gala dinner...',
            fields: [
                { id: 'company', label: 'Company / Organization', type: 'text', placeholder: 'e.g., Acme Corp India' },
                { id: 'format', label: 'Event Format', type: 'select', options: ['Conference / Summit', 'Annual Day', 'Team Offsite', 'Gala Dinner'] },
                { id: 'avSetup', label: 'AV & Streaming', type: 'select', options: ['LED Wall + Live Stream', 'Projector & PA System', 'Standard Audio'] }
            ]
        },
        'Concert': {
            namePlaceholder: 'Live Arena Music Concert',
            guestsLabel: 'Expected Attendees *',
            guestsDefault: 2000, budgetMin: 800000, budgetMax: 2500000,
            descPlaceholder: 'Describe performing artists, gates open time, and stage experience...',
            reqPlaceholder: 'Line array sound rig, truss lighting, barricading, green rooms...',
            fields: [
                { id: 'headliner', label: 'Headliner / Artist', type: 'text', placeholder: 'Main performing artist or band' },
                { id: 'stageRig', label: 'Stage & Sound Rig', type: 'select', options: ['Outdoor Festival Rig', 'Indoor Arena Sound', 'Club / Amphitheatre'] },
                { id: 'ticketing', label: 'Ticketing Mode', type: 'select', options: ['Paid Passes (VIP + GA)', 'Paid General Entry', 'Invite / Free Entry'] }
            ]
        },
        'College Event': {
            namePlaceholder: 'Annual Cultural & Tech Fest',
            guestsLabel: 'Expected Students / Attendees *',
            guestsDefault: 1500, budgetMin: 150000, budgetMax: 600000,
            descPlaceholder: 'Describe fest competitions, pro-night concert, and campus schedule...',
            reqPlaceholder: 'Main stage sound, DJ night, stall tents, campus security...',
            fields: [
                { id: 'college', label: 'College / University Name', type: 'text', placeholder: 'e.g., IIT / NIT / Symbiosis' },
                { id: 'festType', label: 'Fest Category', type: 'select', options: ['Cultural Fest', 'Tech Fest', 'Freshers / Farewell', 'Sports & Music Night'] },
                { id: 'coordinator', label: 'Student Coordinator', type: 'text', placeholder: 'Coordinator name & contact' }
            ]
        },
        'Exhibition': {
            namePlaceholder: 'Design & Lifestyle Expo',
            guestsLabel: 'Expected Visitors *',
            guestsDefault: 1000, budgetMin: 200000, budgetMax: 700000,
            descPlaceholder: 'Describe exhibitor categories, visitor flow, and showcase zones...',
            reqPlaceholder: 'Octanorm stalls, booth power supply, registration badges...',
            fields: [
                { id: 'stalls', label: 'Number of Stalls / Booths', type: 'number', placeholder: 'e.g., 40' },
                { id: 'expoCat', label: 'Exhibition Category', type: 'select', options: ['Lifestyle & Fashion', 'Art & Craft', 'Tech & Auto', 'B2B Trade Expo'] },
                { id: 'power', label: 'Stall Power & Partitioning', type: 'select', options: ['Full Octanorm + Power', 'Open Floor Space', 'Custom Pavilions'] }
            ]
        },
        'Award Function': {
            namePlaceholder: 'Excellence & Cinema Awards Night',
            guestsLabel: 'Expected Guests *',
            guestsDefault: 600, budgetMin: 500000, budgetMax: 1800000,
            descPlaceholder: 'Describe award categories, celebrity guests, and red carpet schedule...',
            reqPlaceholder: 'Red carpet media wall, teleprompter, spotlight stage, trophies...',
            fields: [
                { id: 'showTitle', label: 'Award Show Title', type: 'text', placeholder: 'e.g., Golden Stage Awards' },
                { id: 'redCarpet', label: 'Red Carpet & Press Zone', type: 'select', options: ['Yes — Full Press Wall', 'VIP Photo Booth Only', 'Not Required'] },
                { id: 'production', label: 'Stage Production', type: 'select', options: ['Broadcast LED Stage', 'Ballroom Award Setup', 'Auditorium'] }
            ]
        },
        'Fashion Show': {
            namePlaceholder: 'Autumn Couture Runway Show',
            guestsLabel: 'Expected Guests *',
            guestsDefault: 400, budgetMin: 350000, budgetMax: 1200000,
            descPlaceholder: 'Describe designer collections, runway format, and VIP seating...',
            reqPlaceholder: 'Elevated ramp, runway lighting, backstage makeup & changing rooms...',
            fields: [
                { id: 'ramp', label: 'Runway / Ramp Length', type: 'text', placeholder: 'e.g., 60 ft T-ramp' },
                { id: 'designers', label: 'Designer / Sequence Count', type: 'number', placeholder: 'e.g., 6' },
                { id: 'backstage', label: 'Backstage Hair & Makeup', type: 'select', options: ['Included by Organizer', 'Agency Managed', 'Designer Managed'] }
            ]
        },
        'Music Event': {
            namePlaceholder: 'Indie & Sufi Live Night',
            guestsLabel: 'Expected Attendees *',
            guestsDefault: 500, budgetMin: 150000, budgetMax: 500000,
            descPlaceholder: 'Describe lineup, acoustic/band setup, and audience seating...',
            reqPlaceholder: 'Backline instruments, stage monitors, mood lighting...',
            fields: [
                { id: 'genre', label: 'Music Genre', type: 'select', options: ['Live Band / Indie', 'Classical / Sufi', 'Electronic / DJ', 'Acoustic Unplugged'] },
                { id: 'backline', label: 'Backline & Sound', type: 'select', options: ['Full Band Backline', 'DJ Console + Subwoofers', 'Acoustic PA'] }
            ]
        },
        'Product Launch': {
            namePlaceholder: 'Next-Gen Brand Product Launch',
            guestsLabel: 'Expected Invitees *',
            guestsDefault: 250, budgetMin: 300000, budgetMax: 900000,
            descPlaceholder: 'Describe product reveal moment, media brief, and demo experience...',
            reqPlaceholder: 'Reveal stage mechanism, influencer zone, press kits, LED backdrop...',
            fields: [
                { id: 'brandProduct', label: 'Brand & Product Name', type: 'text', placeholder: 'e.g., Nova X1 Launch' },
                { id: 'media', label: 'Media & Influencer Invites', type: 'select', options: ['Press + Influencers', 'Dealers & Partners', 'Invite-Only VIP'] },
                { id: 'demoZone', label: 'Interactive Demo Zone', type: 'select', options: ['Yes — Experience Booths', 'Stage Reveal Only'] }
            ]
        },
        'Private Party': {
            namePlaceholder: 'Exclusive Rooftop Soiree',
            guestsLabel: 'Expected Guests *',
            guestsDefault: 80, budgetMin: 75000, budgetMax: 250000,
            descPlaceholder: 'Describe party theme, music vibe, and hospitality preferences...',
            reqPlaceholder: 'DJ console, cocktail bar setup, lounge seating, valet...',
            fields: [
                { id: 'dressCode', label: 'Theme / Dress Code', type: 'text', placeholder: 'e.g., All White, Cocktail Chic' },
                { id: 'vibe', label: 'Music & Bar Setup', type: 'select', options: ['DJ + Mocktail/Cocktail Bar', 'Live Acoustic + Dinner', 'Poolside Lounge'] }
            ]
        },
        'Other': {
            namePlaceholder: 'Custom Special Event',
            guestsLabel: 'Expected Guests *',
            guestsDefault: 200, budgetMin: 100000, budgetMax: 400000,
            descPlaceholder: 'Describe your custom event format, timeline, and goals...',
            reqPlaceholder: 'Specify stage, seating, vendor, or logistics requirements...',
            fields: [
                { id: 'customCat', label: 'Custom Event Category', type: 'text', placeholder: 'e.g., Charity Gala, Film Screening' },
                { id: 'logistics', label: 'Special Logistics Notes', type: 'text', placeholder: 'Any special permits or equipment' }
            ]
        }
    };

    function applyEventTypeForm(preserveDefaults) {
        const typeEl = document.getElementById('ev-type');
        const box = document.getElementById('ev-type-specific-fields');
        if (!typeEl || !box) return;
        const cfg = EVENT_TYPE_CONFIG[typeEl.value] || EVENT_TYPE_CONFIG['Other'];
        const nameEl = document.getElementById('ev-name');
        const guestsEl = document.getElementById('ev-guests');
        const guestsLbl = document.querySelector('label[for="ev-guests"]');
        const minEl = document.getElementById('ev-budget-min');
        const maxEl = document.getElementById('ev-budget-max');
        const descEl = document.getElementById('ev-desc');
        const reqEl = document.getElementById('ev-req');
        if (nameEl) nameEl.placeholder = cfg.namePlaceholder;
        if (guestsLbl) guestsLbl.textContent = cfg.guestsLabel;
        if (descEl) descEl.placeholder = cfg.descPlaceholder;
        if (reqEl) reqEl.placeholder = cfg.reqPlaceholder;
        if (!preserveDefaults && !document.getElementById('ev-id')?.value) {
            if (guestsEl) guestsEl.value = cfg.guestsDefault;
            if (minEl) minEl.value = cfg.budgetMin;
            if (maxEl) maxEl.value = cfg.budgetMax;
        }
        box.innerHTML = (cfg.fields || []).map((f) => {
            if (f.type === 'select') {
                return `<div class="field-group"><label for="ev-dyn-${f.id}">${esc(f.label)}</label><select id="ev-dyn-${f.id}" data-dyn-label="${esc(f.label)}">${f.options.map((o) => `<option value="${esc(o)}">${esc(o)}</option>`).join('')}</select></div>`;
            }
            return `<div class="field-group"><label for="ev-dyn-${f.id}">${esc(f.label)}</label><input type="${f.type || 'text'}" id="ev-dyn-${f.id}" data-dyn-label="${esc(f.label)}" placeholder="${esc(f.placeholder || '')}"></div>`;
        }).join('');
    }
    document.getElementById('ev-type')?.addEventListener('change', () => applyEventTypeForm(false));
    applyEventTypeForm(true);

    async function saveEventWithStatus(status) {
        const id = document.getElementById('ev-id').value;
        const budgetMin = Number(document.getElementById('ev-budget-min').value);
        const budgetMax = Number(document.getElementById('ev-budget-max').value);
        if (budgetMax < budgetMin) {
            showToast('Maximum budget must be greater than or equal to minimum budget', true);
            return;
        }
        const evType = document.getElementById('ev-type').value;
        const dynParts = Array.from(document.querySelectorAll('#ev-type-specific-fields [data-dyn-label]'))
            .map((el) => el.value && el.value.trim() ? `${el.dataset.dynLabel}: ${el.value.trim()}` : '')
            .filter(Boolean);
        const baseReq = document.getElementById('ev-req').value.trim();
        const combinedReq = dynParts.length
            ? (baseReq ? `${baseReq}\n[${evType} Specs] ${dynParts.join(' | ')}` : `[${evType} Specs] ${dynParts.join(' | ')}`)
            : baseReq;
        try {
            await api(id ? `/api/events/${id}` : '/api/events', {
                method: id ? 'PUT' : 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    eventName: document.getElementById('ev-name').value,
                    eventType: evType,
                    eventDate: document.getElementById('ev-date').value,
                    startTime: document.getElementById('ev-start').value,
                    endTime: document.getElementById('ev-end').value,
                    expectedGuests: Number(document.getElementById('ev-guests').value),
                    budgetMin,
                    budgetMax,
                    budget: budgetMax,
                    country: document.getElementById('ev-country').value,
                    state: document.getElementById('ev-state').value,
                    city: document.getElementById('ev-city').value,
                    area: document.getElementById('ev-area').value,
                    address: document.getElementById('ev-addr').value,
                    mapLink: document.getElementById('ev-map').value,
                    description: document.getElementById('ev-desc').value,
                    requirements: combinedReq,
                    status
                })
            });
            notify(`Event saved (${status}).`);
            document.getElementById('event-form').reset();
            document.getElementById('ev-id').value = '';
            applyEventTypeForm(false);
            openSection('manage-events');
        } catch (err) { notify(err.message, 'error'); }
    }
    document.getElementById('event-form')?.addEventListener('submit', (e) => { e.preventDefault(); saveEventWithStatus('PUBLISHED'); });
    document.getElementById('ev-save-draft')?.addEventListener('click', () => saveEventWithStatus('DRAFT'));
    document.getElementById('ev-cancel-btn')?.addEventListener('click', () => { document.getElementById('event-form').reset(); openSection('manage-events'); });

    async function loadEvents() {
        const list = await refreshEventsCache();
        const grid = document.getElementById('manage-events-grid');
        grid.innerHTML = '';
        if (!list.length) { grid.innerHTML = '<p class="brand-subtitle">No events created yet.</p>'; return; }
        list.forEach((ev) => {
            const c = document.createElement('article');
            c.className = 'studio-work-card';
            c.innerHTML = `
                <span class="module-tag">${esc(ev.eventType)} • ${esc(ev.status)}</span>
                <h3>${esc(ev.eventName)}</h3>
                <p>${esc(ev.city)} • ${esc(ev.eventDate)} • Guests: ${ev.expectedGuests}</p>
                <p><strong>Budget Range: ₹${Number(ev.budgetMin || ev.budget || 0).toLocaleString('en-IN')} – ₹${Number(ev.budgetMax || ev.budget || 0).toLocaleString('en-IN')}</strong></p>
                <div class="btn-row">
                    <button type="button" class="btn-sm btn-primary ev-det">Details</button>
                    ${ev.status === 'DRAFT' ? '<button type="button" class="btn-sm btn-secondary ev-pub">Publish</button>' : ''}
                    ${(ev.status !== 'COMPLETED' && ev.status !== 'CANCELLED') ? '<button type="button" class="btn-sm btn-success ev-comp">Complete</button>' : ''}
                    <button type="button" class="btn-sm btn-danger ev-del">Delete</button>
                </div>
            `;
            c.querySelector('.ev-det').addEventListener('click', async () => {
                const [det, vs] = await Promise.all([
                    api(`/api/events/${ev.id}`),
                    api(`/api/organizer/events/${ev.id}/vendor-summary`).catch(() => null)
                ]);
                const vbHtml = (det.venueBookings || []).map((b) => `<li>${esc(b.bookingCode)} — ${esc(b.venueName)} (${esc(b.eventDate)}) <strong>${esc(b.status)}</strong> ₹${b.totalAmount}</li>`).join('') || '<li>No venue bookings yet.</li>';
                const svbHtml = (det.serviceVendorBookings || []).map((b) => `<li>${esc(b.bookingCode)} — ${esc(b.vendorName)} (${esc(b.vendorCategory)} / ${esc(b.serviceName)}) (${esc(b.eventDate)}) <strong>${esc(b.status)}</strong> ₹${b.quotedAmount || 0}</li>`).join('') || '<li>No service vendor bookings yet.</li>';
                const pbHtml = (det.professionalBookings || []).map((b) => `<li>${esc(b.bookingCode)} — ${esc(b.professionalName)} (${esc(b.requiredCategory)}) <strong>${esc(b.status)}</strong></li>`).join('') || '<li>No professional bookings yet.</li>';
                const sumHtml = vs ? `<div style="background:#faf8f5;border:1px solid #e7e2d9;border-radius:10px;padding:0.75rem;margin:0.75rem 0;"><strong>Event Vendor Summary:</strong> Enquiries: ${vs.totalVendorEnquiries} | Pending Quotes: ${vs.pendingQuotations} | Accepted: ${vs.acceptedQuotations} | Confirmed: ${vs.confirmedVendorBookings} | Completed: ${vs.completedVendorServices} | Pending Pay: ₹${Number(vs.pendingPayments || 0).toLocaleString('en-IN')}</div>` : '';
                openModal(det.eventName, `
                    <p><strong>Date:</strong> ${esc(det.eventDate)} | <strong>City:</strong> ${esc(det.city)} | <strong>Budget Range:</strong> ₹${Number(det.budgetMin || det.budget || 0).toLocaleString('en-IN')} – ₹${Number(det.budgetMax || det.budget || 0).toLocaleString('en-IN')}</p>
                    ${sumHtml}
                    <h4>Venue Bookings</h4><ul>${vbHtml}</ul>
                    <h4>Service Vendor Bookings</h4><ul>${svbHtml}</ul>
                    <h4>Professional Bookings</h4><ul>${pbHtml}</ul>
                `);
            });
            c.querySelector('.ev-pub')?.addEventListener('click', async () => {
                try {
                    await api(`/api/events/${ev.id}/status`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ status: 'PUBLISHED' }) });
                    notify('Event published.');
                    await loadEvents();
                    loadOverview();
                } catch (err) { notify(err.message, 'error'); }
            });
            c.querySelector('.ev-comp')?.addEventListener('click', async () => {
                try {
                    await api(`/api/events/${ev.id}/status`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ status: 'COMPLETED' }) });
                    notify('Event marked as Completed.');
                    await loadEvents();
                    loadOverview();
                } catch (err) { notify(err.message, 'error'); }
            });
            c.querySelector('.ev-del')?.addEventListener('click', async () => {
                if (!confirm(`Delete event "${ev.eventName}"?`)) return;
                try {
                    await api(`/api/events/${ev.id}`, { method: 'DELETE' });
                    notify('Event deleted.');
                    await loadEvents();
                    loadOverview();
                } catch (err) { notify(err.message, 'error'); }
            });
            grid.appendChild(c);
        });
    }

    async function loadOrganizerPasses() {
        const list = await refreshEventsCache();
        const grid = document.getElementById('organizer-passes-grid');
        if (!grid) return;
        grid.innerHTML = '';
        if (!list.length) {
            grid.innerHTML = '<p class="brand-subtitle">No saved events yet. Create an event first, then publish passes for it here.</p>';
            return;
        }
        list.forEach((ev) => {
            const published = Boolean(ev.passesPublished);
            const c = document.createElement('article');
            c.className = 'studio-work-card';
            c.innerHTML = `
                <span class="module-tag">${esc(ev.eventType)} • ${published ? 'Passes Published ✓' : 'Not Published'}</span>
                <h3>${esc(ev.eventName)}</h3>
                <p>${esc(ev.city)} • ${esc(ev.eventDate)} • Status: <strong>${esc(ev.status)}</strong></p>
                <div class="form-grid" style="margin:10px 0;">
                    <div class="field-group">
                        <label>Pass Price (₹)</label>
                        <input type="number" min="0" step="1" class="op-price" value="${Number(ev.passPrice || 0)}">
                    </div>
                    <div class="field-group">
                        <label>Total Passes</label>
                        <input type="number" min="1" step="1" class="op-qty" value="${Number(ev.passTotalQuantity || ev.expectedGuests || 100)}">
                    </div>
                </div>
                <div class="btn-row">
                    <button type="button" class="btn-sm btn-primary op-pub">${published ? 'Update &amp; Republish Passes' : 'Publish Passes to Users'}</button>
                    ${published ? '<button type="button" class="btn-sm btn-secondary op-unpub">Unpublish Passes</button>' : ''}
                </div>
            `;
            c.querySelector('.op-pub')?.addEventListener('click', async () => {
                const passPrice = Number(c.querySelector('.op-price')?.value || 0);
                const totalQuantity = Number(c.querySelector('.op-qty')?.value || 100);
                try {
                    await api(`/api/events/${ev.id}/passes/publish`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ passPrice, totalQuantity, published: true })
                    });
                    notify(`Passes published for "${ev.eventName}" — now bookable in User Dashboard!`);
                    await loadOrganizerPasses();
                } catch (err) {
                    notify(err.message, 'error');
                }
            });
            c.querySelector('.op-unpub')?.addEventListener('click', async () => {
                try {
                    await api(`/api/events/${ev.id}/passes/publish`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ published: false })
                    });
                    notify(`Passes unpublished for "${ev.eventName}".`);
                    await loadOrganizerPasses();
                } catch (err) {
                    notify(err.message, 'error');
                }
            });
            grid.appendChild(c);
        });
    }

    // 6, 7, 8. PROFESSIONALS, HIRE & SHORTLIST
    async function loadProfessionals() {
        await refreshEventsCache();
        const params = new URLSearchParams();
        const q = document.getElementById('pr-q').value.trim();
        const cat = document.getElementById('pr-cat').value;
        const city = document.getElementById('pr-city').value.trim();
        if (q) params.set('query', q); if (cat) params.set('category', cat); if (city) params.set('city', city);
        const list = await api(`/api/organizer/professionals?${params.toString()}`);
        const grid = document.getElementById('professionals-grid');
        grid.innerHTML = '';
        if (!list.length) { grid.innerHTML = '<p class="brand-subtitle">No approved professionals found.</p>'; return; }
        list.forEach((p) => {
            const c = document.createElement('article');
            c.className = 'studio-work-card';
            c.innerHTML = `
                <span class="module-tag">${esc(p.category)}</span>
                <h3>${esc(p.fullName)}</h3>
                <p>${esc(p.city)} • ★ ${p.rating || 'New'} (${p.reviewsCount})</p>
                <p><small>${esc(p.bio)}</small></p>
                <div class="btn-row">
                    <button type="button" class="btn-sm btn-primary p-hire">Send Booking Request</button>
                    <button type="button" class="btn-sm btn-secondary p-short">Shortlist</button>
                    <button type="button" class="btn-sm btn-secondary p-wish">Wishlist</button>
                </div>
            `;
            c.querySelector('.p-hire').addEventListener('click', async () => {
                await refreshEventsCache().catch(() => {});
                if (!eventsCache.length) {
                    notify('Create an event first in Manage Events before sending a booking request!', 'error');
                    openModal('No Events Found', `
                        <p>You need at least one event before sending a booking request to <strong>${esc(p.fullName)}</strong>.</p>
                        <button type="button" id="hire-go-events" class="btn-sm btn-primary">Go to Manage Events</button>
                    `);
                    document.getElementById('hire-go-events')?.addEventListener('click', () => {
                        document.getElementById('org-modal').hidden = true;
                        openSection('manage-events');
                    });
                    return;
                }
                openModal(`Send Booking Request — ${p.fullName}`, `
                    <form id="hire-prof-form" class="form-grid">
                        <label class="field-group full">Select Event
                            <select id="hire-event-id" required>
                                ${eventsCache.map((ev) => `<option value="${ev.id}">${esc(ev.eventName)} (${esc(ev.eventDate || 'TBD')})</option>`).join('')}
                            </select>
                        </label>
                        <label class="field-group">Offered Fee (₹)
                            <input type="number" id="hire-fee" min="1" step="1" value="25000" required>
                        </label>
                        <label class="field-group">Category
                            <input type="text" id="hire-cat" value="${esc(p.category || 'Entertainment Professional')}" required>
                        </label>
                        <label class="field-group full">Message
                            <textarea id="hire-msg" rows="3" placeholder="Share event timing, deliverables, or expectations...">Looking forward to working together.</textarea>
                        </label>
                        <div id="hire-err" class="status-banner error full" hidden></div>
                        <div class="btn-row full">
                            <button type="submit" id="hire-submit-btn" class="btn-sm btn-primary">Send Booking Request</button>
                        </div>
                    </form>
                `);
                document.getElementById('hire-prof-form')?.addEventListener('submit', async (e) => {
                    e.preventDefault();
                    const errEl = document.getElementById('hire-err');
                    const btn = document.getElementById('hire-submit-btn');
                    errEl.hidden = true;
                    const eventId = Number(document.getElementById('hire-event-id').value);
                    const fee = Number(document.getElementById('hire-fee').value || '0');
                    const requiredCategory = document.getElementById('hire-cat').value.trim() || p.category;
                    const message = document.getElementById('hire-msg').value.trim();
                    if (!eventId || fee <= 0) {
                        errEl.textContent = 'Please select an event and enter a valid offered fee.';
                        errEl.hidden = false;
                        return;
                    }
                    btn.disabled = true;
                    try {
                        await api('/api/organizer/bookings', {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ eventId, professionalId: p.id, requiredCategory, offeredFee: fee, message })
                        });
                        document.getElementById('org-modal').hidden = true;
                        notify(`Booking request sent to ${p.fullName}!`);
                    } catch (err) {
                        errEl.textContent = err.message || 'Could not send booking request.';
                        errEl.hidden = false;
                    } finally {
                        btn.disabled = false;
                    }
                });
            });
            c.querySelector('.p-short').addEventListener('click', async () => {
                try {
                    await api('/api/organizer/shortlist', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ professionalId: p.id, eventId: eventsCache[0]?.id || null, quotedCharge: 25000 }) });
                    notify(`${p.fullName} shortlisted.`);
                } catch (err) { notify(err.message, 'error'); }
            });
            c.querySelector('.p-wish').addEventListener('click', async () => {
                try {
                    await api('/api/organizer/wishlist', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ itemType: 'PROFESSIONAL', targetId: p.id, title: p.fullName, subtitle: p.category }) });
                    notify('Added to wishlist.');
                } catch (err) { notify(err.message, 'error'); }
            });
            grid.appendChild(c);
        });
    }

    async function loadOrganizerPasses() {
        const list = await refreshEventsCache();
        const grid = document.getElementById('organizer-passes-grid');
        if (!grid) return;
        grid.innerHTML = '';
        if (!list.length) {
            grid.innerHTML = '<p class="brand-subtitle">No saved events yet. Create an event first, then publish passes for it here.</p>';
            return;
        }
        list.forEach((ev) => {
            const published = Boolean(ev.passesPublished);
            const c = document.createElement('article');
            c.className = 'studio-work-card';
            c.innerHTML = `
                <span class="module-tag">${esc(ev.eventType)} • ${published ? 'Passes Published ✓' : 'Not Published'}</span>
                <h3>${esc(ev.eventName)}</h3>
                <p>${esc(ev.city)} • ${esc(ev.eventDate)} • Status: <strong>${esc(ev.status)}</strong></p>
                <div class="form-grid" style="margin:10px 0;">
                    <div class="field-group">
                        <label>Pass Price (₹)</label>
                        <input type="number" min="0" step="1" class="op-price" value="${Number(ev.passPrice || 0)}">
                    </div>
                    <div class="field-group">
                        <label>Total Passes</label>
                        <input type="number" min="1" step="1" class="op-qty" value="${Number(ev.passTotalQuantity || ev.expectedGuests || 100)}">
                    </div>
                </div>
                <div class="btn-row">
                    <button type="button" class="btn-sm btn-primary op-pub">${published ? 'Update &amp; Republish Passes' : 'Publish Passes to Users'}</button>
                    ${published ? '<button type="button" class="btn-sm btn-secondary op-unpub">Unpublish Passes</button>' : ''}
                </div>
            `;
            c.querySelector('.op-pub')?.addEventListener('click', async () => {
                const passPrice = Number(c.querySelector('.op-price')?.value || 0);
                const totalQuantity = Number(c.querySelector('.op-qty')?.value || 100);
                try {
                    await api(`/api/events/${ev.id}/passes/publish`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ passPrice, totalQuantity, published: true })
                    });
                    notify(`Passes published for "${ev.eventName}" — now bookable in User Dashboard!`);
                    await loadOrganizerPasses();
                } catch (err) {
                    notify(err.message, 'error');
                }
            });
            c.querySelector('.op-unpub')?.addEventListener('click', async () => {
                try {
                    await api(`/api/events/${ev.id}/passes/publish`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ published: false })
                    });
                    notify(`Passes unpublished for "${ev.eventName}".`);
                    await loadOrganizerPasses();
                } catch (err) {
                    notify(err.message, 'error');
                }
            });
            grid.appendChild(c);
        });
    }
    document.getElementById('pr-search-btn')?.addEventListener('click', loadProfessionals);
    document.getElementById('pr-clear-btn')?.addEventListener('click', () => { document.getElementById('pr-q').value = ''; document.getElementById('pr-cat').value = ''; document.getElementById('pr-city').value = ''; loadProfessionals(); });

    function formatBookingConnectLabel(status) {
        const s = String(status || '').toUpperCase();
        if (s === 'ACCEPTED') return '🤝 Connected';
        if (s === 'PENDING_SENT') return '✓ Request Sent';
        if (s === 'PENDING_RECEIVED') return '🤝 Accept Connect';
        return '🤝 Mutual Connect';
    }

    async function loadProfBookings() {
        const rows = await api('/api/organizer/bookings');
        const grid = document.getElementById('prof-bookings-grid');
        if (!grid) return;
        grid.innerHTML = rows.length ? '' : '<p style="color:#6b6878;">No professional bookings yet.</p>';
        rows.forEach((b) => {
            const card = document.createElement('div');
            card.className = 'card';
            const isCounter = String(b.status || '').toUpperCase() === 'COUNTEROFFER';
            const connStatus = String(b.connectionStatus || 'NONE').toUpperCase();
            const isConnected = connStatus === 'ACCEPTED';
            const isPendingSent = connStatus === 'PENDING_SENT';
            const offeredStr = `₹${Number(b.offeredFee || 0).toLocaleString('en-IN')}`;
            const counterStr = b.counterOfferFee ? `<div style="margin-top:4px;color:#b45309;font-weight:700;">Counter Offer: ₹${Number(b.counterOfferFee).toLocaleString('en-IN')}</div>` : '';
            const timeLoc = [b.eventDate, b.startTime, b.eventLocation].filter(Boolean).join(' • ');
            card.innerHTML = `
                <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;margin-bottom:6px;">
                    <div>
                        <div style="font-size:0.78rem;color:#6b6878;font-weight:600;">${esc(b.bookingCode)} • ${esc(b.eventName)}</div>
                        <h3 style="margin:2px 0 0;">${esc(b.professionalName)}</h3>
                        <div style="font-size:0.82rem;color:#5c5966;">${esc(b.requiredCategory || 'Professional')}</div>
                    </div>
                    <span class="pill pill-${esc(b.status)}" ${isCounter ? 'style="background:#fef3c7;color:#b45309;"' : ''}>${esc(b.status)}</span>
                </div>
                <div style="font-size:0.84rem;color:#4a4754;margin-bottom:6px;">${esc(timeLoc || 'Date TBD')}</div>
                <div style="font-size:0.86rem;margin-bottom:6px;"><strong>Offered Fee:</strong> ${offeredStr}${counterStr}</div>
                ${b.message ? `<p style="font-size:0.82rem;color:#5c5966;margin:0 0 8px;">${esc(b.message)}</p>` : ''}
                <div class="btn-row" style="margin-top:10px;display:flex;flex-wrap:wrap;gap:8px;">
                    ${isCounter ? '<button type="button" class="btn-sm btn-primary pb-acc-counter">Accept Counter</button>' : '<button type="button" class="btn-sm btn-primary pb-conf">Confirm</button>'}
                    <button type="button" class="btn-sm btn-secondary pb-comp">Complete</button>
                    ${b.professionalId ? `<button type="button" class="btn-sm ${isConnected ? 'btn-primary' : 'btn-secondary'} pb-connect" data-ew-connect-user="${b.professionalId}" ${isPendingSent ? 'disabled' : ''}>${formatBookingConnectLabel(connStatus)}</button>` : ''}
                </div>
            `;
            card.querySelector('.pb-connect')?.addEventListener('click', async (e) => {
                const btn = e.currentTarget;
                btn.disabled = true;
                try {
                    const res = await api(`/api/organizer/bookings/${b.id}/mutual-connect`, { method: 'POST' });
                    const nextStatus = String(res.connectionStatus || 'PENDING_SENT').toUpperCase();
                    btn.textContent = formatBookingConnectLabel(nextStatus);
                    btn.classList.toggle('btn-primary', nextStatus === 'ACCEPTED');
                    btn.classList.toggle('btn-secondary', nextStatus !== 'ACCEPTED');
                    btn.disabled = nextStatus === 'PENDING_SENT';
                    if (nextStatus === 'ACCEPTED') {
                        notify(`Connected with ${b.professionalName}!`);
                        window.EWWorkflowChat?.openWith?.({ id: Number(b.professionalId), name: b.professionalName });
                    } else {
                        notify(`Mutual Connect request sent to ${b.professionalName}.`);
                    }
                    window.EWWorkflowChat?.syncConnectButtons?.();
                } catch (err) {
                    btn.disabled = false;
                    notify(err.message, 'error');
                }
            });
            card.querySelector('.pb-acc-counter')?.addEventListener('click', async () => {
                try {
                    await api(`/api/organizer/events/bookings/${b.id}/lifecycle`, {
                        method: 'PATCH', headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ action: 'ACCEPT_COUNTEROFFER' })
                    });
                    notify(`Accepted counter offer (₹${Number(b.counterOfferFee || b.offeredFee || 0).toLocaleString('en-IN')}) for ${b.professionalName}.`);
                    await loadProfBookings();
                    loadOverview();
                } catch (err) { notify(err.message, 'error'); }
            });
            card.querySelector('.pb-conf')?.addEventListener('click', async () => {
                try {
                    await api(`/api/organizer/bookings/${b.id}`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ status: 'CONFIRMED' }) });
                    await loadProfBookings();
                    loadOverview();
                } catch (err) { notify(err.message, 'error'); }
            });
            card.querySelector('.pb-comp')?.addEventListener('click', async () => {
                try {
                    await api(`/api/organizer/bookings/${b.id}`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ status: 'COMPLETED' }) });
                    await loadProfBookings();
                    loadOverview();
                } catch (err) { notify(err.message, 'error'); }
            });
            grid.appendChild(card);
        });
    }

    async function loadClientEnquiries() {
        const rows = await api('/api/organizer/client-enquiries').catch(() => []);
        const pendingCount = rows.filter((q) => String(q.status || '').toUpperCase() === 'ENQUIRY_SENT').length;
        const ceBadge = document.getElementById('org-client-enq-badge');
        if (ceBadge) {
            ceBadge.textContent = String(pendingCount);
            ceBadge.hidden = pendingCount <= 0;
        }
        const tbody = document.getElementById('client-enquiries-tbody');
        if (!tbody) return;
        tbody.innerHTML = rows.length ? '' : '<tr><td colspan="8">No client enquiries received yet.</td></tr>';
        rows.forEach((q) => {
            const tr = document.createElement('tr');
            const st = String(q.status || 'ENQUIRY_SENT').toUpperCase();
            const budget = Number(q.amount || 0) > 0 ? `₹${Number(q.amount).toLocaleString('en-IN')}` : 'On Enquiry';
            const locMatch = String(q.notes || '').match(/Location URL:\s*(https?:\/\/[^\s|]+)/i);
            const locLinkHtml = locMatch ? `<div style="margin-top:4px;"><a href="${esc(locMatch[1])}" target="_blank" rel="noopener noreferrer" style="color:#be123c;font-weight:700;">📍 Open Location Link ↗</a></div>` : '';
            tr.innerHTML = `
                <td><strong>${esc(q.bookingCode)}</strong></td>
                <td><div><strong>${esc(q.clientName)}</strong></div><div style="font-size:0.78rem;color:var(--text-muted);">${esc(q.clientPhone || '')}${q.clientEmail ? ' • ' + esc(q.clientEmail) : ''}</div></td>
                <td><div><strong>${esc(q.title)}</strong></div><div style="font-size:0.78rem;color:var(--text-muted);">${esc(q.venueOrHost || '')}</div></td>
                <td>${esc(q.scheduledSlot || 'TBD')}</td>
                <td>${budget}</td>
                <td style="max-width:260px;font-size:0.82rem;">${esc(q.notes || '—')}${locLinkHtml}</td>
                <td><span class="pill">${esc(st)}</span></td>
                <td>
                    <button type="button" class="btn-sm btn-primary ce-act" data-st="CONFIRMED">Confirm</button>
                    <button type="button" class="btn-sm btn-secondary ce-act" data-st="REVIEWED">Reviewed</button>
                    <button type="button" class="btn-sm btn-danger ce-act" data-st="DECLINED">Decline</button>
                    ${q.clientUserId ? `<button type="button" class="btn-sm btn-secondary ce-connect" data-ew-connect-user="${q.clientUserId}">🤝 Mutual Connect</button>` : ''}
                </td>`;
            tr.querySelector('.ce-connect')?.addEventListener('click', (e) => {
                window.EWWorkflowChat?.mutualConnect({ targetUserId: Number(q.clientUserId) }, e.currentTarget);
            });
            tr.querySelectorAll('.ce-act').forEach((btn) => {
                btn.addEventListener('click', async () => {
                    btn.disabled = true;
                    try {
                        await api(`/api/organizer/client-enquiries/${q.id}`, {
                            method: 'PATCH',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ status: btn.dataset.st })
                        });
                        notify(`Enquiry ${q.bookingCode} marked ${btn.dataset.st}`);
                        await loadClientEnquiries();
                    } catch (err) {
                        btn.disabled = false;
                        notify(err.message || 'Could not update enquiry', 'error');
                    }
                });
            });
            tbody.appendChild(tr);
        });
    }

    async function loadShortlist() {
        const rows = await api('/api/organizer/shortlist');
        const tbody = document.getElementById('shortlist-tbody');
        tbody.innerHTML = rows.length ? '' : '<tr><td colspan="6">No shortlisted professionals.</td></tr>';
        rows.forEach((s) => {
            const tr = document.createElement('tr');
            tr.innerHTML = `<td>${esc(s.eventName)}</td><td><strong>${esc(s.professionalName)}</strong></td><td>${esc(s.category)}</td><td>${esc(s.city)}</td><td>₹${s.quotedCharge}</td><td><button type="button" class="btn-sm btn-danger sl-del">Remove</button></td>`;
            tr.querySelector('.sl-del').addEventListener('click', async () => { await api(`/api/organizer/shortlist/${s.id}`, { method: 'DELETE' }); loadShortlist(); });
            tbody.appendChild(tr);
        });
    }

    // 9. VENUE SEARCH & BOOKING WORKFLOW
    async function loadVenuesWorkflow() {
        await refreshEventsCache();
        const params = new URLSearchParams();
        const c = document.getElementById('vs-city').value.trim();
        const t = document.getElementById('vs-type').value;
        const cat = document.getElementById('vs-cat').value;
        const cap = document.getElementById('vs-cap').value;
        const max = document.getElementById('vs-max').value;
        if (c) params.set('city', c); if (t) params.set('venueType', t); if (cat) params.set('venueCategory', cat);
        if (cap) params.set('guests', cap); if (max) params.set('maxBudget', max);

        const [venues, enquiries, quotations, bookings] = await Promise.all([
            api(`/api/organizer/venues/search?${params.toString()}`),
            api('/api/organizer/venues/enquiries'),
            api('/api/organizer/venues/quotations'),
            api('/api/organizer/venues/bookings')
        ]);

        const terminalStatuses = new Set(['CANCELLED', 'REJECTED', 'DECLINED']);
        const grid = document.getElementById('org-venues-grid');
        grid.innerHTML = '';
        if (!venues.length) grid.innerHTML = '<p class="brand-subtitle">No approved venues match your filters.</p>';
        venues.forEach((v) => {
            const activeBk = bookings.find((b) => (b.venueId === v.id || b.venueName === v.venueName) && !terminalStatuses.has(String(b.status || '').toUpperCase()));
            const activeEnq = enquiries.find((e) => (e.venueId === v.id || e.venueName === v.venueName) && !terminalStatuses.has(String(e.status || '').toUpperCase()));
            const enqDone = Boolean(activeBk || activeEnq);
            const enqLabel = activeBk ? 'Booked' : (activeEnq ? 'Enquiry Sent' : 'Send Enquiry');
            const card = document.createElement('article');
            card.className = 'studio-work-card';
            card.innerHTML = `
                <img class="work-card-img" src="${v.coverImageUrl || '/images/vendor-slide-2.jpg'}" alt="${esc(v.venueName)}">
                <span class="module-tag">${esc(v.venueType)} • ${esc(v.venueCategory || 'Indoor')}</span>
                <h3>${esc(v.venueName)}</h3>
                <p>${esc(v.areaLocality ? v.areaLocality + ', ' : '')}${esc(v.city)} • Cap: ${v.minCapacity}-${v.maxCapacity}</p>
                <p><strong>₹${Number(v.pricePerDay || 0).toLocaleString('en-IN')}/day</strong></p>
                <div class="btn-row">
                    <button type="button" class="btn-sm ${enqDone ? 'btn-secondary' : 'btn-primary'} v-enq" ${enqDone ? 'disabled' : ''}>${enqLabel}</button>
                    <button type="button" class="btn-sm btn-secondary v-wish">Wishlist</button>
                </div>
            `;
            card.querySelector('.v-enq').addEventListener('click', async (evClick) => {
                const btn = evClick.currentTarget;
                if (btn.disabled) return;
                const ev = eventsCache[0];
                const d = prompt(`Booking Date (YYYY-MM-DD) for ${v.venueName}:`, ev?.eventDate || new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10));
                if (!d) return;
                btn.disabled = true;
                btn.textContent = 'Sending...';
                try {
                    const res = await api(`/api/organizer/venues/${v.id}/enquiries`, {
                        method: 'POST', headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ eventId: ev?.id || null, eventName: ev?.eventName || 'Event', eventType: ev?.eventType || 'Wedding', eventDate: d, guestCount: ev?.expectedGuests || 300, budget: v.pricePerDay, message: 'Venue enquiry from Event Management Dashboard' })
                    });
                    notify(`Enquiry ${res.enquiryCode} sent to ${v.venueName}!`);
                    loadVenuesWorkflow();
                } catch (err) {
                    btn.disabled = false;
                    btn.textContent = 'Send Enquiry';
                    notify(err.message, 'error');
                }
            });
            card.querySelector('.v-wish').addEventListener('click', async () => {
                try {
                    await api('/api/organizer/wishlist', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ itemType: 'VENUE', targetId: v.id, title: v.venueName, subtitle: `${v.venueType} • ${v.city}` }) });
                    notify('Venue saved to wishlist.');
                } catch (err) { notify(err.message, 'error'); }
            });
            grid.appendChild(card);
        });

        document.getElementById('org-ven-enq-tbody').innerHTML = enquiries.length
            ? enquiries.map((e) => `<tr><td><strong>${esc(e.enquiryCode)}</strong></td><td>${esc(e.eventName || e.eventType)}</td><td>${esc(e.venueName)}</td><td>${esc(e.eventDate)}</td><td><span class="pill">${esc(e.status)}</span></td></tr>`).join('')
            : '<tr><td colspan="5">No venue enquiries sent yet.</td></tr>';

        const qBody = document.getElementById('org-ven-qtn-tbody');
        qBody.innerHTML = quotations.length ? '' : '<tr><td colspan="6">No quotations received yet.</td></tr>';
        quotations.forEach((q) => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td><strong>${esc(q.quotationCode)}</strong></td><td>${esc(q.venueName)}</td><td>${esc(q.eventDate)}</td>
                <td>₹${q.totalAmount} (Adv ₹${q.advanceAmount})</td><td><span class="pill">${esc(q.status)}</span></td>
                <td class="btn-row">
                    ${q.status === 'SENT'
                        ? '<button type="button" class="btn-sm btn-primary q-acc">Accept</button><button type="button" class="btn-sm btn-danger q-rej">Reject</button>'
                        : `<button type="button" class="btn-sm btn-secondary" disabled>${esc(q.status)}</button>`}
                </td>
            `;
            const lockVenueQtnBtns = (busy) => tr.querySelectorAll('.q-acc, .q-rej').forEach((b) => { b.disabled = busy; });
            tr.querySelector('.q-acc')?.addEventListener('click', async () => {
                lockVenueQtnBtns(true);
                try {
                    await api(`/api/organizer/venues/quotations/${q.id}/respond`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'ACCEPT' }) });
                    notify('Quotation accepted! Confirm booking in My Venue Bookings below.');
                    loadVenuesWorkflow();
                } catch (err) { lockVenueQtnBtns(false); notify(err.message, 'error'); }
            });
            tr.querySelector('.q-rej')?.addEventListener('click', async () => {
                lockVenueQtnBtns(true);
                try {
                    await api(`/api/organizer/venues/quotations/${q.id}/respond`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'REJECT' }) });
                    loadVenuesWorkflow();
                } catch (err) { lockVenueQtnBtns(false); notify(err.message, 'error'); }
            });
            qBody.appendChild(tr);
        });

        const bBody = document.getElementById('org-ven-bk-tbody');
        bBody.innerHTML = bookings.length ? '' : '<tr><td colspan="7">No venue bookings yet.</td></tr>';
        bookings.forEach((b) => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td><strong>${esc(b.bookingCode)}</strong></td><td>${esc(b.eventName || b.eventType)}</td><td>${esc(b.venueName)}</td>
                <td>${esc(b.eventDate)}</td><td>₹${b.totalAmount}</td><td><span class="pill">${esc(b.status)}</span></td>
                <td>${b.status === 'PENDING'
                    ? '<button type="button" class="btn-sm btn-primary vb-conf">Confirm Booking</button>'
                    : `<button type="button" class="btn-sm btn-secondary" disabled>${esc(b.status)}</button>`}</td>
            `;
            tr.querySelector('.vb-conf')?.addEventListener('click', async (evClick) => {
                const btn = evClick.currentTarget;
                btn.disabled = true;
                btn.textContent = 'Confirming...';
                try {
                    await api(`/api/organizer/venues/bookings/${b.id}/confirm`, { method: 'POST' });
                    notify(`Booking ${b.bookingCode} CONFIRMED and venue date blocked!`);
                    loadVenuesWorkflow();
                } catch (err) {
                    btn.disabled = false;
                    btn.textContent = 'Confirm Booking';
                    notify(err.message, 'error');
                }
            });
            bBody.appendChild(tr);
        });
    }
    document.getElementById('vs-btn')?.addEventListener('click', loadVenuesWorkflow);
    document.getElementById('vs-clear')?.addEventListener('click', () => { ['vs-city', 'vs-type', 'vs-cat', 'vs-cap', 'vs-max'].forEach((id) => { document.getElementById(id).value = ''; }); loadVenuesWorkflow(); });

    // 10. WISHLIST
    async function loadWishlist() {
        const items = await api('/api/platform/wishlist');
        const el = document.getElementById('org-wishlist-list');
        el.innerHTML = '';
        if (!items.length) { el.innerHTML = '<p class="brand-subtitle">Wishlist is empty.</p>'; return; }
        items.forEach((w) => {
            const c = document.createElement('article');
            c.className = 'studio-work-card';
            c.innerHTML = `<span class="module-tag">${esc(w.itemType)}</span><h3>${esc(w.title)}</h3><p>${esc(w.subtitle || '')}</p><button type="button" class="btn-sm btn-danger w-del">Remove</button>`;
            c.querySelector('.w-del').addEventListener('click', async () => { await api(`/api/platform/wishlist/${w.id}`, { method: 'DELETE' }); loadWishlist(); });
            el.appendChild(c);
        });
    }

    // 11. TEAM BUILDER
    async function loadTeamBuilder() {
        await refreshEventsCache();
        const sub = await api('/api/organizer/subscription');
        document.getElementById('tb-gate-msg').textContent = sub.limits?.allowTeamBuilder ? 'Event Team Builder unlocked!' : 'Upgrade to Premium (₹799) or Pro (₹1,999) to use Event Team Builder.';
        const evId = document.getElementById('tb-event').value;
        const tbody = document.getElementById('tb-tbody');
        if (!evId) { tbody.innerHTML = '<tr><td colspan="6">Create an event first.</td></tr>'; return; }
        const rows = await api(`/api/organizer/team/${evId}`);
        tbody.innerHTML = rows.length ? '' : '<tr><td colspan="6">No team members added to this event.</td></tr>';
        rows.forEach((m) => {
            const tr = document.createElement('tr');
            tr.innerHTML = `<td>${esc(m.memberType)}</td><td><strong>${esc(m.memberName)}</strong></td><td>${esc(m.assignedRole)}</td><td>₹${m.charges}</td><td>${esc(m.bookingStatus)}</td><td><button type="button" class="btn-sm btn-danger tb-del">Remove</button></td>`;
            tr.querySelector('.tb-del').addEventListener('click', async () => { await api(`/api/organizer/team/member/${m.id}`, { method: 'DELETE' }); loadTeamBuilder(); });
            tbody.appendChild(tr);
        });
    }
    document.getElementById('tb-event')?.addEventListener('change', loadTeamBuilder);
    document.getElementById('tb-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await api(`/api/organizer/team/${document.getElementById('tb-event').value}`, {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ memberType: document.getElementById('tb-type').value, memberName: document.getElementById('tb-name').value, assignedRole: document.getElementById('tb-role').value, charges: Number(document.getElementById('tb-charges').value || 0) })
            });
            notify('Team member added.');
            document.getElementById('tb-form').reset();
            loadTeamBuilder();
        } catch (err) { notify(err.message, 'error'); }
    });

    // 12. BUDGET
    async function loadBudgetView() {
        await refreshEventsCache();
        const evId = document.getElementById('bg-event').value;
        if (!evId) return;
        const d = await api(`/api/organizer/budget/${evId}`);
        document.getElementById('bg-total').textContent = `₹${Number(d.eventBudget || 0).toLocaleString('en-IN')}`;
        document.getElementById('bg-est').textContent = `₹${Number(d.totalEstimated || 0).toLocaleString('en-IN')}`;
        document.getElementById('bg-act').textContent = `₹${Number(d.totalActual || 0).toLocaleString('en-IN')}`;
        document.getElementById('bg-rem').textContent = `₹${Number(d.remainingBudget || 0).toLocaleString('en-IN')}`;
        const tbody = document.getElementById('bg-tbody');
        tbody.innerHTML = d.expenses.length ? '' : '<tr><td colspan="5">No expenses recorded yet.</td></tr>';
        d.expenses.forEach((x) => {
            const tr = document.createElement('tr');
            tr.innerHTML = `<td>${esc(x.category)}</td><td>${esc(x.title)}</td><td>₹${x.estimatedAmount}</td><td>₹${x.actualAmount}</td><td><button type="button" class="btn-sm btn-danger bg-del">Delete</button></td>`;
            tr.querySelector('.bg-del').addEventListener('click', async () => { await api(`/api/organizer/budget/expense/${x.id}`, { method: 'DELETE' }); loadBudgetView(); });
            tbody.appendChild(tr);
        });
    }
    document.getElementById('bg-event')?.addEventListener('change', loadBudgetView);
    document.getElementById('bg-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await api(`/api/organizer/budget/${document.getElementById('bg-event').value}`, {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ category: document.getElementById('bg-cat').value, title: document.getElementById('bg-title').value, estimatedAmount: Number(document.getElementById('bg-est-in').value), actualAmount: Number(document.getElementById('bg-act-in').value) })
            });
            document.getElementById('bg-form').reset();
            loadBudgetView();
        } catch (err) { notify(err.message, 'error'); }
    });

    // 13. SCHEDULE
    async function loadScheduleView() {
        await refreshEventsCache();
        const evId = document.getElementById('sc-event').value;
        if (!evId) return;
        const rows = await api(`/api/organizer/schedule/${evId}`);
        const tbody = document.getElementById('sc-tbody');
        tbody.innerHTML = rows.length ? '' : '<tr><td colspan="6">No schedule slots yet.</td></tr>';
        rows.forEach((s) => {
            const tr = document.createElement('tr');
            tr.innerHTML = `<td>${esc(s.scheduleDate)}</td><td>${esc(s.startTime)} - ${esc(s.endTime)}</td><td><strong>${esc(s.title)}</strong></td><td>${esc(s.assignedProfessionalName || '-')}</td><td>${esc(s.status)}</td><td><button type="button" class="btn-sm btn-danger sc-del">Delete</button></td>`;
            tr.querySelector('.sc-del').addEventListener('click', async () => { await api(`/api/organizer/schedule/item/${s.id}`, { method: 'DELETE' }); loadScheduleView(); });
            tbody.appendChild(tr);
        });
    }
    document.getElementById('sc-event')?.addEventListener('change', loadScheduleView);
    document.getElementById('sc-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await api(`/api/organizer/schedule/${document.getElementById('sc-event').value}`, {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ title: document.getElementById('sc-title').value, scheduleDate: document.getElementById('sc-date').value, startTime: document.getElementById('sc-start').value, endTime: document.getElementById('sc-end').value, assignedProfessionalName: document.getElementById('sc-prof').value })
            });
            document.getElementById('sc-form').reset();
            loadScheduleView();
        } catch (err) { notify(err.message, 'error'); }
    });

    // 14, 15, 17, 18. REVIEWS, PAYMENTS, REPORTS, SETTINGS
    async function loadReviews() {
        const rows = await api('/api/organizer/reviews');
        document.getElementById('rv-list').innerHTML = rows.length ? rows.map((r) => `<p><strong>${esc(r.title)}</strong> (${r.rating}/5) — ${esc(r.description)}</p>`).join('') : '<p class="brand-subtitle">No reviews submitted yet.</p>';
    }
    document.getElementById('rv-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await api('/api/organizer/reviews', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ targetType: document.getElementById('rv-type').value, targetId: Number(document.getElementById('rv-target').value), bookingId: Number(document.getElementById('rv-booking').value), rating: Number(document.getElementById('rv-rating').value), title: document.getElementById('rv-title').value, description: document.getElementById('rv-desc').value })
            });
            notify('Review submitted.');
            document.getElementById('rv-form').reset();
            loadReviews();
        } catch (err) { notify(err.message, 'error'); }
    });

    async function loadPayments() {
        const rows = await api('/api/organizer/payments');
        const tbody = document.getElementById('pay-tbody');
        tbody.innerHTML = rows.length ? '' : '<tr><td colspan="8">No payment records yet.</td></tr>';
        rows.forEach((p) => {
            const tr = document.createElement('tr');
            const due = Number(p.remainingBalance != null ? p.remainingBalance : p.bookingAmount || 0);
            const totalPay = due > 0 ? due : Number(p.bookingAmount || 0);
            tr.innerHTML = `<td><strong>${esc(p.bookingReference)}</strong></td><td>${esc(p.eventName)}</td><td>${esc(p.payeeName)}</td><td>₹${p.bookingAmount}</td><td>₹${p.paidAmount}</td><td>₹${p.remainingBalance}</td><td><span class="pill">${esc(p.paymentStatus)}</span></td><td>${totalPay > 0 && p.paymentStatus !== 'PAID' ? '<button type="button" class="btn-sm btn-primary pay-rec">Pay via Razorpay</button>' : '<span class="pill">Settled</span>'}</td>`;
            const payBtn = tr.querySelector('.pay-rec');
            if (payBtn) {
                payBtn.addEventListener('click', async () => {
                    try {
                        if (!window.EWRazorpay) {
                            throw new Error('Razorpay Checkout utility is not loaded.');
                        }
                        await window.EWRazorpay.checkout({
                            amount: totalPay,
                            currency: 'INR',
                            receipt: `org_pay_${p.id}`,
                            description: `Organizer Payout: ${p.payeeName} (${p.bookingReference})`,
                            buttonEl: payBtn,
                            metadata: {
                                moduleType: 'ORGANIZER_PAYMENT',
                                paymentRecordId: p.id,
                                bookingReference: p.bookingReference
                            }
                        });
                        notify('Razorpay payment verified and ledger updated.');
                        loadPayments();
                    } catch (err) {
                        if (err && err.cancelled) return;
                        notify(err.message, 'error');
                    }
                });
            }
            tbody.appendChild(tr);
        });
    }

    async function loadReports() {
        const r = await api('/api/organizer/reports');
        document.getElementById('reports-grid').innerHTML = `
            <div class="kpi-card"><span>Total Events</span><strong>${r.totalEvents}</strong></div>
            <div class="kpi-card"><span>Upcoming</span><strong>${r.upcomingEvents}</strong></div>
            <div class="kpi-card"><span>Completed</span><strong>${r.completedEvents}</strong></div>
            <div class="kpi-card"><span>Cancelled</span><strong>${r.cancelledEvents}</strong></div>
            <div class="kpi-card"><span>Total Budget</span><strong>₹${Number(r.totalBudget || 0).toLocaleString('en-IN')}</strong></div>
            <div class="kpi-card"><span>Actual Cost</span><strong>₹${Number(r.totalActualCost || 0).toLocaleString('en-IN')}</strong></div>
            <div class="kpi-card"><span>Venue Bookings</span><strong>${r.venueBookingsCount}</strong></div>
            <div class="kpi-card"><span>Prof Bookings</span><strong>${r.professionalBookingsCount}</strong></div>
        `;
    }

    async function loadSettings() {
        const [team, sub, notifs] = await Promise.all([api('/api/organizer/team-accounts'), api('/api/organizer/subscription'), api('/api/organizer/notifications')]);
        document.getElementById('org-tm-limit').textContent = `Used: ${team.length} / ${sub.limits?.maxTeamAccounts || 1}`;
        document.getElementById('org-tm-list').innerHTML = team.map((t) => `<p><strong>${esc(t.fullName)}</strong> (${esc(t.email)}) — ${esc(t.role)}</p>`).join('') || '<p class="brand-subtitle">No team members added.</p>';
        document.getElementById('org-notif-list').innerHTML = notifs.map((n) => `<p><strong>${esc(n.title)}</strong>: ${esc(n.message)}</p>`).join('') || '<p class="brand-subtitle">No notifications.</p>';
    }
    document.getElementById('org-tm-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await api('/api/organizer/team-accounts', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ fullName: document.getElementById('otm-name').value, email: document.getElementById('otm-email').value, role: document.getElementById('otm-role').value }) });
            notify('Team account added.');
            document.getElementById('org-tm-form').reset();
            loadSettings();
        } catch (err) { notify(err.message, 'error'); }
    });

    // 9B. SERVICE VENDORS DISCOVERY, ENQUIRIES, QUOTATIONS & BOOKINGS
    async function openServiceChatModal(booking) {
        const renderMessages = async () => {
            const msgs = await api(`/api/organizer/service-vendors/bookings/${booking.id}/messages`);
            openModal(`Messages — ${booking.bookingCode} (${booking.vendorName})`, `
                <div style="max-height:260px;overflow-y:auto;border:1px solid #e7e2d9;border-radius:10px;padding:0.75rem;margin-bottom:0.75rem;background:#faf8f5;">
                    ${msgs.length ? msgs.map((m) => `<p style="margin:0.35rem 0;"><strong>${esc(m.senderName)}:</strong> ${esc(m.messageText)}</p>`).join('') : '<p class="brand-subtitle">No messages yet. Start the conversation below.</p>'}
                </div>
                <form id="org-sv-chat-form" style="display:flex;gap:0.5rem;">
                    <input type="text" id="org-sv-chat-input" placeholder="Write message to vendor..." required style="flex:1;padding:0.55rem;border:1px solid #d6d3cd;border-radius:8px;">
                    <button type="submit" class="btn-sm btn-primary">Send</button>
                </form>
            `);
            document.getElementById('org-sv-chat-form').addEventListener('submit', async (e) => {
                e.preventDefault();
                await api(`/api/organizer/service-vendors/bookings/${booking.id}/messages`, {
                    method: 'POST', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ message: document.getElementById('org-sv-chat-input').value })
                });
                renderMessages();
            });
        };
        await renderMessages();
    }

    async function loadServiceVendorsWorkflow() {
        await refreshEventsCache();
        const params = new URLSearchParams();
        const cat = document.getElementById('sv-cat')?.value || '';
        const city = document.getElementById('sv-city')?.value.trim() || '';
        const max = document.getElementById('sv-max')?.value || '';
        const q = document.getElementById('sv-q')?.value.trim() || '';
        if (cat) params.set('category', cat);
        if (city) params.set('city', city);
        if (max) params.set('maxPrice', max);
        if (q) params.set('q', q);

        const [vendors, quotations, bookings] = await Promise.all([
            api(`/api/organizer/service-vendors/search?${params.toString()}`),
            api('/api/organizer/service-vendors/quotations'),
            api('/api/organizer/service-vendors/bookings')
        ]);

        const terminalStatuses = new Set(['CANCELLED', 'REJECTED', 'DECLINED']);
        const grid = document.getElementById('org-sv-grid');
        grid.innerHTML = '';
        if (!vendors.length) grid.innerHTML = '<p class="brand-subtitle">No service vendors match your filters.</p>';
        const today = new Date().toISOString().slice(0, 10);

        vendors.forEach((v) => {
            const activeSvBk = bookings.find((b) => (b.vendorId === v.vendorId || b.vendorName === v.businessName) && !terminalStatuses.has(String(b.status || '').toUpperCase()));
            const svDone = Boolean(activeSvBk);
            const svDoneLabel = activeSvBk && ['CONFIRMED', 'IN_PROGRESS', 'COMPLETED'].includes(String(activeSvBk.status || '').toUpperCase()) ? 'Booked' : 'Enquiry Sent';
            const card = document.createElement('article');
            card.className = 'studio-work-card';
            const svcList = (v.services || []).slice(0, 3).map((s) => `${esc(s.serviceName)} (₹${Number(s.price || 0).toLocaleString('en-IN')})`).join(' • ') || 'Custom Packages';
            card.innerHTML = `
                ${v.logoUrl ? `<img class="work-card-img" src="${v.logoUrl}" alt="${esc(v.businessName)}">` : ''}
                <span class="module-tag">${esc(v.vendorCategory)}</span>
                <h3>${esc(v.businessName)}</h3>
                <p>${esc(v.areaLocality ? v.areaLocality + ', ' : '')}${esc(v.city || '')} ${v.reviewCount ? `• ★ ${v.avgRating} (${v.reviewCount})` : ''}</p>
                <p><small>${svcList}</small></p>
                <p><strong>Starting ₹${Number(v.startingPrice || 0).toLocaleString('en-IN')}</strong></p>
                <div class="btn-row">
                    <button type="button" class="btn-sm ${svDone ? 'btn-secondary' : 'btn-primary'} sv-enq" ${svDone ? 'disabled' : ''}>${svDone ? svDoneLabel : 'Send Enquiry'}</button>
                    <button type="button" class="btn-sm btn-secondary sv-wish">Wishlist</button>
                </div>
            `;
            card.querySelector('.sv-enq').addEventListener('click', () => {
                if (svDone) return;
                const evOpts = eventsCache.map((ev) => `<option value="${ev.id}" data-date="${ev.eventDate}" data-city="${esc(ev.city || '')}">${esc(ev.eventName)} (${esc(ev.eventDate)})</option>`).join('');
                const svcOpts = `<option value="">Custom Package / General</option>` + (v.services || []).map((s) => `<option value="${s.id}">${esc(s.serviceName)} — ₹${s.price}</option>`).join('');
                const defEv = eventsCache[0];
                openModal(`Send Enquiry — ${v.businessName}`, `
                    <form id="sv-enq-modal-form" class="form-grid">
                        <div class="field-group"><label for="m-sv-ev">Select Event</label><select id="m-sv-ev">${evOpts || '<option value="">General Event</option>'}</select></div>
                        <div class="field-group"><label for="m-sv-svc">Requested Service</label><select id="m-sv-svc">${svcOpts}</select></div>
                        <div class="field-group"><label for="m-sv-date">Event Date *</label><input type="date" id="m-sv-date" min="${today}" value="${defEv?.eventDate || today}" required></div>
                        <div class="field-group"><label for="m-sv-loc">Event Location</label><input type="text" id="m-sv-loc" value="${esc(defEv?.city || v.city || '')}"></div>
                        <div class="field-group"><label for="m-sv-qty">Quantity</label><input type="number" id="m-sv-qty" min="1" value="1"></div>
                        <div class="field-group"><label for="m-sv-budget">Expected Budget (₹)</label><input type="number" id="m-sv-budget" min="0" value="${v.startingPrice || 25000}"></div>
                        <div class="field-group" style="grid-column:1/-1;"><label for="m-sv-req">Requirements / Notes *</label><textarea id="m-sv-req" rows="2" required placeholder="Describe your service requirements..."></textarea></div>
                        <div style="grid-column:1/-1;"><button type="submit" class="btn-sm btn-primary">Submit Enquiry</button></div>
                    </form>
                `);
                document.getElementById('sv-enq-modal-form').addEventListener('submit', async (e) => {
                    e.preventDefault();
                    const submitBtn = e.target.querySelector('button[type="submit"]');
                    if (submitBtn) { submitBtn.disabled = true; submitBtn.textContent = 'Sending...'; }
                    try {
                        const evSel = document.getElementById('m-sv-ev');
                        const res = await api(`/api/organizer/service-vendors/${v.vendorId}/enquiries`, {
                            method: 'POST', headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({
                                eventId: evSel.value ? Number(evSel.value) : null,
                                eventName: evSel.value ? evSel.options[evSel.selectedIndex].text.split(' (')[0] : 'Event',
                                serviceItemId: document.getElementById('m-sv-svc').value ? Number(document.getElementById('m-sv-svc').value) : null,
                                eventDate: document.getElementById('m-sv-date').value,
                                eventLocation: document.getElementById('m-sv-loc').value,
                                requiredQuantity: Number(document.getElementById('m-sv-qty').value || 1),
                                expectedBudget: Number(document.getElementById('m-sv-budget').value || 0),
                                requirements: document.getElementById('m-sv-req').value
                            })
                        });
                        document.getElementById('org-modal').hidden = true;
                        notify(`Enquiry ${res.bookingCode} sent to ${v.businessName}!`);
                        loadServiceVendorsWorkflow();
                    } catch (err) {
                        if (submitBtn) { submitBtn.disabled = false; submitBtn.textContent = 'Submit Enquiry'; }
                        notify(err.message, 'error');
                    }
                });
            });
            card.querySelector('.sv-wish').addEventListener('click', async () => {
                try {
                    await api('/api/organizer/wishlist', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ itemType: 'SERVICE_VENDOR', targetId: v.vendorId, title: v.businessName, subtitle: `${v.vendorCategory} • ${v.city || ''}` }) });
                    notify('Service vendor added to wishlist.');
                } catch (err) { notify(err.message, 'error'); }
            });
            grid.appendChild(card);
        });

        const qBody = document.getElementById('org-sv-qtn-tbody');
        qBody.innerHTML = quotations.length ? '' : '<tr><td colspan="8">No service vendor quotations received yet.</td></tr>';
        quotations.forEach((q) => {
            const tr = document.createElement('tr');
            const canRespond = q.status === 'SENT' || q.status === 'VIEWED' || q.status === 'REVISION_REQUESTED';
            tr.innerHTML = `
                <td><strong>${esc(q.quotationCode)}</strong></td>
                <td>${esc(q.vendorName)}</td>
                <td>${esc(q.serviceName)} (x${q.quantity})</td>
                <td><small>Unit ₹${q.unitPrice} + Add ₹${q.additionalCharges || 0} - Disc ₹${q.discount || 0} + Tax ₹${q.taxAmount || 0}</small></td>
                <td><strong>₹${q.grandTotal}</strong><br><small>Adv ₹${q.advanceAmount || 0}</small></td>
                <td><small>${esc(q.deliveryTimeline || 'Standard')}<br>${esc(q.termsAndConditions || '')}</small></td>
                <td><span class="pill">${esc(q.status)}</span></td>
                <td class="btn-row">
                    ${canRespond
                        ? '<button type="button" class="btn-sm btn-primary svq-acc">Accept</button><button type="button" class="btn-sm btn-secondary svq-rev">Revision</button><button type="button" class="btn-sm btn-danger svq-rej">Reject</button>'
                        : `<button type="button" class="btn-sm btn-secondary" disabled>${esc(q.status)}</button>`}
                    <a href="${q.pdfUrl}" target="_blank" class="btn-sm btn-secondary">PDF</a>
                </td>
            `;
            const lockSvQtnBtns = (busy) => tr.querySelectorAll('.svq-acc, .svq-rev, .svq-rej').forEach((b) => { b.disabled = busy; });
            tr.querySelector('.svq-acc')?.addEventListener('click', async () => {
                lockSvQtnBtns(true);
                try {
                    await api(`/api/organizer/service-vendors/quotations/${q.id}/respond`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'ACCEPT' }) });
                    notify(`Quotation ${q.quotationCode} accepted! Booking confirmed and added to Event Budget.`);
                    loadServiceVendorsWorkflow();
                } catch (err) { lockSvQtnBtns(false); notify(err.message, 'error'); }
            });
            tr.querySelector('.svq-rev')?.addEventListener('click', async () => {
                const note = prompt('Enter revision note for vendor:', 'Please review pricing / delivery terms');
                if (note === null) return;
                lockSvQtnBtns(true);
                try {
                    await api(`/api/organizer/service-vendors/quotations/${q.id}/respond`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'REVISION', note }) });
                    notify('Revision request sent.');
                    loadServiceVendorsWorkflow();
                } catch (err) { lockSvQtnBtns(false); notify(err.message, 'error'); }
            });
            tr.querySelector('.svq-rej')?.addEventListener('click', async () => {
                lockSvQtnBtns(true);
                try {
                    await api(`/api/organizer/service-vendors/quotations/${q.id}/respond`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'REJECT' }) });
                    notify('Quotation rejected.');
                    loadServiceVendorsWorkflow();
                } catch (err) { lockSvQtnBtns(false); notify(err.message, 'error'); }
            });
            qBody.appendChild(tr);
        });

        const bBody = document.getElementById('org-sv-bk-tbody');
        bBody.innerHTML = bookings.length ? '' : '<tr><td colspan="8">No service vendor enquiries or bookings yet.</td></tr>';
        bookings.forEach((b) => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td><strong>${esc(b.bookingCode)}</strong></td>
                <td>${esc(b.vendorName)}<br><small>${esc(b.vendorCategory)}</small></td>
                <td>${esc(b.serviceName)}</td>
                <td>${esc(b.eventName)}</td>
                <td>${esc(b.eventDate)}</td>
                <td>₹${b.quotedAmount || 0}<br><small>${esc(b.paymentStatus || 'NOT_PAID')}</small></td>
                <td><span class="pill">${esc(b.status)}</span></td>
                <td class="btn-row">
                    <button type="button" class="btn-sm btn-secondary svb-msg" data-ew-connect-booking="${b.id}">🤝 Mutual Connect</button>
                    ${b.status === 'COMPLETED' ? '<button type="button" class="btn-sm btn-primary svb-rev">Review</button>' : ''}
                </td>
            `;
            tr.querySelector('.svb-msg').addEventListener('click', (e) => {
                if (window.EWWorkflowChat?.mutualConnect) {
                    window.EWWorkflowChat.mutualConnect({ categoryVendorBookingId: b.id }, e.currentTarget);
                } else {
                    openServiceChatModal(b);
                }
            });
            tr.querySelector('.svb-rev')?.addEventListener('click', () => {
                openModal(`Review ${b.vendorName}`, `
                    <form id="sv-rev-form" class="form-grid">
                        <div class="field-group"><label for="m-rv-r">Rating (1-5)</label><input type="number" id="m-rv-r" min="1" max="5" value="5" required></div>
                        <div class="field-group"><label for="m-rv-t">Title *</label><input type="text" id="m-rv-t" required placeholder="Excellent service"></div>
                        <div class="field-group" style="grid-column:1/-1;"><label for="m-rv-d">Review</label><textarea id="m-rv-d" rows="3"></textarea></div>
                        <div style="grid-column:1/-1;"><button type="submit" class="btn-sm btn-primary">Submit Review</button></div>
                    </form>
                `);
                document.getElementById('sv-rev-form').addEventListener('submit', async (e) => {
                    e.preventDefault();
                    try {
                        await api(`/api/organizer/service-vendors/bookings/${b.id}/review`, {
                            method: 'POST', headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ rating: Number(document.getElementById('m-rv-r').value), title: document.getElementById('m-rv-t').value, description: document.getElementById('m-rv-d').value })
                        });
                        document.getElementById('org-modal').hidden = true;
                        notify('Review submitted!');
                    } catch (err) { notify(err.message, 'error'); }
                });
            });
            bBody.appendChild(tr);
        });
    }
    document.getElementById('sv-btn')?.addEventListener('click', loadServiceVendorsWorkflow);
    document.getElementById('sv-clear')?.addEventListener('click', () => { ['sv-cat', 'sv-city', 'sv-max', 'sv-q'].forEach((id) => { const el = document.getElementById(id); if (el) el.value = ''; }); loadServiceVendorsWorkflow(); });

    (() => {
        const now = new Date();
        const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
        ['ev-date', 'sc-date'].forEach((id) => { const el = document.getElementById(id); if (el) el.min = today; });
        function refreshActiveView() {
            const modal = document.getElementById('org-modal');
            if (modal && !modal.hidden) return;
            const active = document.querySelector('.nav-item.active')?.dataset?.view || 'overview';
            if (active === 'overview') loadOverview();
            else if (active === 'posts') loadPosts();
            else if (active === 'manage-events') loadEvents();
            else if (active === 'organizer-passes') loadOrganizerPasses();
            else if (active === 'casting-studios') loadCastingRequests();
            else if (active === 'prof-bookings') loadProfBookings();
            else if (active === 'client-enquiries') loadClientEnquiries();
            else if (active === 'venues') loadVenuesWorkflow();
            else if (active === 'service-vendors') loadServiceVendorsWorkflow();
            else if (active === 'reviews') loadReviews();
            else if (active === 'payments') loadPayments();
            else if (active === 'reports') loadReports();
            else if (active === 'settings') loadSettings();

            if (active !== 'overview') {
                api('/api/organizer/dashboard').then((d) => {
                    const nb = document.getElementById('org-notif-badge');
                    if (nb) {
                        if (d.unreadNotifications > 0) { nb.textContent = d.unreadNotifications; nb.hidden = false; }
                        else nb.hidden = true;
                    }
                    const pbBadge = document.getElementById('org-prof-resp-badge');
                    if (pbBadge) {
                        const pCnt = Number(d.pendingProfessionalRequests || 0);
                        pbBadge.textContent = String(pCnt);
                        pbBadge.hidden = pCnt <= 0;
                    }
                }).catch(() => {});
                api('/api/organizer/client-enquiries').then((enqs) => {
                    const pendingCount = (enqs || []).filter((q) => String(q.status || '').toUpperCase() === 'ENQUIRY_SENT').length;
                    const ceBadge = document.getElementById('org-client-enq-badge');
                    if (ceBadge) {
                        ceBadge.textContent = String(pendingCount);
                        ceBadge.hidden = pendingCount <= 0;
                    }
                }).catch(() => {});
            }
            window.dispatchEvent(new CustomEvent('ew:events-sync', { detail: { view: active } }));
        }

        setInterval(() => {
            if (document.hidden) return;
            refreshActiveView();
        }, 5000);
        window.addEventListener('focus', () => { if (!document.hidden) refreshActiveView(); });
        document.addEventListener('visibilitychange', () => { if (!document.hidden) refreshActiveView(); });
    })();

    loadOverview();
})();
