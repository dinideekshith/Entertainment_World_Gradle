(() => {
    const state = {
        user: null,
        overview: { applicationsCount: 0, shortlistedCount: 0, auditionsCount: 0, earningsInr: 0, videosCount: 0 },
        opportunities: [],
        applications: [],
        auditionInvitations: [],
        eventInvitations: [],
        brandInvitations: [],
        wishlist: [],
        directory: [],
        videos: [],
        availabilityDates: [],
        notifications: [],
        announcements: [],
        complaints: [],
        subData: { activeSubscription: null, availablePlans: [], history: [] },
        filters: {
            appStatus: 'All',
            auditionStatus: 'All',
            eventStatus: 'All',
            brandStatus: 'All',
            calMonthOffset: 0
        },
        activeInvRef: null,
        activeChatPerson: null,
        compareTrack: 'professional'
    };

    const $ = (s) => document.querySelector(s);
    const escapeHtml = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

    let toastTimer = null;
    function showToast(message) {
        const el = $('#ew-toast');
        if (!el) return;
        el.textContent = message;
        el.hidden = false;
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => { el.hidden = true; }, 2800);
    }

    async function api(url, options = {}) {
        const res = await fetch(url, { credentials: 'same-origin', ...options });
        if (res.status === 401 || res.status === 403) {
            window.location.href = document.body.dataset.login || '/actors-login.html';
            throw new Error('Authentication required');
        }
        const ct = res.headers.get('content-type') || '';
        const data = ct.includes('application/json') ? await res.json().catch(() => ({})) : {};
        if (!res.ok) {
            throw new Error(data.message || data.error || `Request failed (${res.status})`);
        }
        return data;
    }

    function activeLimits() {
        const active = state.subData?.activeSubscription;
        const tier = String(active?.tier || 'FREE').toUpperCase();
        const planName = active?.planName || 'Professional Free';
        const videoLimit = Number(active?.usageLimit || (tier === 'PRO' ? 50 : tier === 'PREMIUM' ? 20 : 5));
        const appLimit = tier === 'PRO' ? 'Unlimited' : tier === 'PREMIUM' ? 25 : 5;
        return { tier, planName, videoLimit, appLimit };
    }

    // ==================== SHELL & NAVIGATION ====================
    const sidebar = $('#ew-sidebar');
    const backdrop = $('#ew-sidebar-backdrop');
    const menuToggle = $('#ew-menu-toggle');
    const notifBtn = $('#notif-btn');
    const notifPopover = $('#notif-popover');
    const userMenuBtn = $('#user-menu-btn');
    const userMenuPopover = $('#user-menu-popover');

    function closeMobileSidebar() {
        sidebar?.classList.remove('open');
        backdrop?.classList.remove('open');
    }

    function closePopovers() {
        if (notifPopover) notifPopover.hidden = true;
        if (userMenuPopover) userMenuPopover.hidden = true;
    }

    function switchView(viewName) {
        document.querySelectorAll('.ew-nav-item[data-view]').forEach((btn) => {
            btn.classList.toggle('active', btn.dataset.view === viewName);
        });
        document.querySelectorAll('.ew-view[data-view-panel]').forEach((panel) => {
            panel.classList.toggle('active', panel.dataset.viewPanel === viewName);
        });
        closeMobileSidebar();
        closePopovers();
        window.scrollTo({ top: 0, behavior: 'smooth' });
        if (['opportunities', 'applications', 'dashboard', 'audition-invitations', 'event-invitations', 'brand-invitations', 'casting-studios'].includes(viewName)) {
            refreshLiveWorkflow().catch(() => {});
        }
    }

    menuToggle?.addEventListener('click', () => {
        sidebar?.classList.toggle('open');
        backdrop?.classList.toggle('open');
    });
    backdrop?.addEventListener('click', closeMobileSidebar);
    notifBtn?.addEventListener('click', (e) => {
        e.stopPropagation();
        if (notifPopover) {
            const next = notifPopover.hidden;
            closePopovers();
            notifPopover.hidden = !next;
        }
    });
    userMenuBtn?.addEventListener('click', (e) => {
        e.stopPropagation();
        if (userMenuPopover) {
            const next = userMenuPopover.hidden;
            closePopovers();
            userMenuPopover.hidden = !next;
        }
    });

    document.addEventListener('click', (e) => {
        if (!e.target.closest('.ew-topbar-right')) closePopovers();
        const goto = e.target.closest('[data-view], [data-goto-view]');
        if (goto) {
            const target = goto.dataset.view || goto.dataset.gotoView;
            if (target) switchView(target);
        }
        const appChip = e.target.closest('[data-app-filter]');
        if (appChip) {
            document.querySelectorAll('[data-app-filter]').forEach((c) => c.classList.remove('active'));
            appChip.classList.add('active');
            state.filters.appStatus = appChip.dataset.appFilter;
            renderAllApplications();
        }
        const audChip = e.target.closest('[data-audition-inv-filter]');
        if (audChip) {
            document.querySelectorAll('[data-audition-inv-filter]').forEach((c) => c.classList.remove('active'));
            audChip.classList.add('active');
            state.filters.auditionStatus = audChip.dataset.auditionInvFilter;
            renderAuditionInvitations();
        }
        const evChip = e.target.closest('[data-event-inv-filter]');
        if (evChip) {
            document.querySelectorAll('[data-event-inv-filter]').forEach((c) => c.classList.remove('active'));
            evChip.classList.add('active');
            state.filters.eventStatus = evChip.dataset.eventInvFilter;
            renderEventInvitations();
        }
        const brChip = e.target.closest('[data-brand-inv-filter]');
        if (brChip) {
            document.querySelectorAll('[data-brand-inv-filter]').forEach((c) => c.classList.remove('active'));
            brChip.classList.add('active');
            state.filters.brandStatus = brChip.dataset.brandInvFilter;
            renderBrandInvitations();
        }
        const cmpChip = e.target.closest('[data-compare-track]');
        if (cmpChip) {
            document.querySelectorAll('[data-compare-track]').forEach((c) => c.classList.remove('active'));
            cmpChip.classList.add('active');
            state.compareTrack = cmpChip.dataset.compareTrack || 'professional';
            renderPlanComparison();
        }
    });

    // ==================== HEADER, PROFILE & PHOTO ====================
    function syncProfileToUi() {
        const u = state.user || {};
        const name = u.fullName || 'Professional';
        const initials = name.split(/\s+/).slice(0, 2).map((p) => p[0] || '').join('').toUpperCase() || 'PR';

        $('#topbar-user-name') && ($('#topbar-user-name').textContent = name);
        $('#hero-user-name') && ($('#hero-user-name').textContent = `Welcome back, ${name}!`);
        $('#user-name') && ($('#user-name').textContent = name);
        $('#user-email') && ($('#user-email').textContent = u.email || '');
        $('#hero-avatar-fallback') && ($('#hero-avatar-fallback').textContent = initials);
        $('#professional-category') && ($('#professional-category').textContent = u.professionalCategory || 'Professional');
        $('#profile-view-name') && ($('#profile-view-name').textContent = name);
        $('#profile-view-category') && ($('#profile-view-category').textContent = u.professionalCategory || 'Professional');

        const photoUrl = u.profilePhotoUrl || '';
        [
            ['#topbar-avatar-img', '#topbar-avatar-fallback'],
            ['#hero-avatar-img', '#hero-avatar-fallback'],
            ['#profile-view-photo', '#profile-view-photo-fallback'],
            ['#profile-photo', null]
        ].forEach(([imgSel, fallbackSel]) => {
            const img = $(imgSel);
            const fb = fallbackSel ? $(fallbackSel) : null;
            if (!img) return;
            if (photoUrl) {
                img.src = photoUrl;
                img.hidden = false;
                if (fb) fb.hidden = true;
            } else {
                img.hidden = true;
                img.removeAttribute('src');
                if (fb) fb.hidden = false;
            }
        });

        $('#profile-full-name') && ($('#profile-full-name').value = name);
        $('#profile-email') && ($('#profile-email').value = u.email || '');
        $('#profile-category-input') && ($('#profile-category-input').value = u.professionalCategory || '');
        $('#profile-phone') && ($('#profile-phone').value = u.phone || '');
        $('#profile-city') && ($('#profile-city').value = u.city || '');
        $('#profile-dob') && ($('#profile-dob').value = u.dateOfBirth || '');
        $('#profile-gender') && ($('#profile-gender').value = u.gender || '');
        $('#profile-experience') && ($('#profile-experience').value = u.experienceCategory || '');
        $('#profile-availability') && ($('#profile-availability').value = u.availabilityLabel || 'Available immediately');
        $('#profile-bio') && ($('#profile-bio').value = u.portfolioOrBio || '');

        $('#setting-email-alerts') && ($('#setting-email-alerts').checked = Boolean(u.emailAlerts));
        $('#setting-audition-reminders') && ($('#setting-audition-reminders').checked = Boolean(u.auditionReminders));
        $('#setting-public-profile') && ($('#setting-public-profile').checked = Boolean(u.publicProfile));
    }

    function renderKpisAndUsage() {
        const ov = state.overview || {};
        $('#kpi-applications') && ($('#kpi-applications').textContent = String(ov.applicationsCount ?? state.applications.length));
        $('#kpi-shortlisted') && ($('#kpi-shortlisted').textContent = String(ov.shortlistedCount ?? 0));
        $('#kpi-auditions') && ($('#kpi-auditions').textContent = String(ov.auditionsCount ?? state.auditionInvitations.length));
        const earn = Number(ov.earningsInr || 0);
        $('#kpi-earnings') && ($('#kpi-earnings').textContent = `₹${earn.toLocaleString('en-IN')}`);

        const lim = activeLimits();
        $('#header-plan-label') && ($('#header-plan-label').textContent = `Plan: ${lim.planName}`);
        $('#profile-plan-badge') && ($('#profile-plan-badge').textContent = lim.planName);
        $('#plan-nav-badge') && ($('#plan-nav-badge').textContent = lim.tier);
        $('#usage-videos') && ($('#usage-videos').textContent = `${state.videos.length} / ${lim.videoLimit} Used`);
        $('#video-quota-pill') && ($('#video-quota-pill').textContent = `${state.videos.length} / ${lim.videoLimit} Videos`);
        const appUsed = state.applications.length;
        $('#usage-apps') && ($('#usage-apps').textContent = lim.appLimit === 'Unlimited' ? `${appUsed} / Unlimited` : `${appUsed} / ${lim.appLimit} Used`);
        $('#usage-perks') && ($('#usage-perks').textContent = lim.tier === 'PRO' ? 'Priority Verified & 50 Videos' : lim.tier === 'PREMIUM' ? 'Enhanced Analytics & 20 Videos' : 'Standard Profile');

        const overLimit = state.videos.length >= lim.videoLimit;
        $('#profile-video-limit-alert') && ($('#profile-video-limit-alert').hidden = !overLimit);
        $('#profile-video-submit') && ($('#profile-video-submit').disabled = overLimit);
    }

    $('#profile-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const payload = {
            fullName: $('#profile-full-name').value.trim(),
            professionalCategory: $('#profile-category-input').value.trim(),
            phone: $('#profile-phone').value.trim(),
            city: $('#profile-city').value.trim(),
            dateOfBirth: $('#profile-dob').value,
            gender: $('#profile-gender').value,
            experienceCategory: $('#profile-experience').value,
            availabilityLabel: $('#profile-availability').value,
            portfolioOrBio: $('#profile-bio').value.trim()
        };
        try {
            state.user = await api('/api/professional/profile', {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });
            syncProfileToUi();
            showToast('Profile saved and synced to Casting & Brand directories');
        } catch (err) {
            showToast(err.message);
        }
    });

    $('#profile-photo-upload')?.addEventListener('change', async (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        const fd = new FormData();
        fd.append('file', file);
        try {
            const res = await api('/api/professional/profile/photo', { method: 'POST', body: fd });
            state.user = res.profile || state.user;
            syncProfileToUi();
            showToast('Profile photo updated');
        } catch (err) {
            showToast(err.message);
        }
    });

    // Photo lightbox
    document.querySelectorAll('.ew-photo-clickable').forEach((img) => {
        img.addEventListener('click', () => {
            if (!img.src) return;
            $('#ew-photo-modal-img').src = img.src;
            $('#ew-photo-modal-caption').textContent = state.user?.fullName || 'Profile Photo';
            $('#ew-photo-modal').hidden = false;
        });
    });
    $('#ew-photo-modal-close')?.addEventListener('click', () => { $('#ew-photo-modal').hidden = true; });
    $('#ew-photo-modal')?.addEventListener('click', (e) => { if (e.target === $('#ew-photo-modal')) $('#ew-photo-modal').hidden = true; });

    // ==================== AVAILABILITY CALENDAR ====================
    function renderAvailabilityCalendar() {
        const base = new Date();
        base.setDate(1);
        base.setMonth(base.getMonth() + state.filters.calMonthOffset);
        const year = base.getFullYear();
        const month = base.getMonth();
        const label = base.toLocaleString('en-IN', { month: 'long', year: 'numeric' });
        $('#avail-cal-month-label') && ($('#avail-cal-month-label').textContent = label);

        const byDate = new Map(state.availabilityDates.map((d) => [d.date, d]));
        const availCount = state.availabilityDates.filter((d) => d.status === 'AVAILABLE').length;
        const blockedCount = state.availabilityDates.filter((d) => d.status === 'BUSY' || d.status === 'BLOCKED').length;
        $('#availability-summary-pill') && ($('#availability-summary-pill').textContent = `${availCount} Available • ${blockedCount} Blocked`);

        const grid = $('#avail-calendar-grid');
        if (grid) {
            grid.innerHTML = '';
            const firstWeekday = new Date(year, month, 1).getDay();
            const daysInMonth = new Date(year, month + 1, 0).getDate();
            for (let i = 0; i < firstWeekday; i++) {
                const blank = document.createElement('div');
                blank.className = 'ew-cal-day empty';
                grid.appendChild(blank);
            }
            for (let d = 1; d <= daysInMonth; d++) {
                const iso = `${year}-${String(month + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
                const entry = byDate.get(iso);
                const btn = document.createElement('button');
                btn.type = 'button';
                const statusClass = !entry ? '' : entry.status === 'AVAILABLE' ? ' available' : ' blocked';
                btn.className = `ew-cal-day${statusClass}`;
                btn.textContent = String(d);
                btn.title = entry ? `${entry.status}${entry.note ? ': ' + entry.note : ''}` : 'Click to mark Available';
                btn.addEventListener('click', async () => {
                    try {
                        if (!entry) {
                            await api('/api/professional/availability', {
                                method: 'PUT',
                                headers: { 'Content-Type': 'application/json' },
                                body: JSON.stringify({ date: iso, status: 'AVAILABLE', note: 'Available for bookings' })
                            });
                        } else if (entry.status === 'AVAILABLE') {
                            await api('/api/professional/availability', {
                                method: 'PUT',
                                headers: { 'Content-Type': 'application/json' },
                                body: JSON.stringify({ date: iso, status: 'BLOCKED', note: entry.note || 'Busy' })
                            });
                        } else {
                            await api(`/api/professional/availability/${iso}`, { method: 'DELETE' });
                        }
                        await loadAvailability();
                    } catch (err) {
                        showToast(err.message);
                    }
                });
                grid.appendChild(btn);
            }
        }

        const availList = $('#avail-dates-list');
        const blockedList = $('#blocked-dates-list');
        if (availList) {
            const list = state.availabilityDates.filter((d) => d.status === 'AVAILABLE');
            availList.innerHTML = list.length ? list.map((d) => `<span class="ew-date-pill available">${escapeHtml(d.date)}${d.note ? ' · ' + escapeHtml(d.note) : ''}</span>`).join('') : '<span class="ew-app-meta">None marked</span>';
        }
        if (blockedList) {
            const list = state.availabilityDates.filter((d) => d.status !== 'AVAILABLE');
            blockedList.innerHTML = list.length ? list.map((d) => `<span class="ew-date-pill blocked">${escapeHtml(d.date)}${d.note ? ' · ' + escapeHtml(d.note) : ''}</span>`).join('') : '<span class="ew-app-meta">None blocked</span>';
        }
    }

    $('#avail-cal-prev')?.addEventListener('click', () => { state.filters.calMonthOffset -= 1; renderAvailabilityCalendar(); });
    $('#avail-cal-next')?.addEventListener('click', () => { state.filters.calMonthOffset += 1; renderAvailabilityCalendar(); });

    $('#avail-date-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const date = $('#avail-date-input').value;
        const statusRaw = $('#avail-date-status').value;
        const note = $('#avail-date-note').value.trim();
        if (!date) return;
        try {
            await api('/api/professional/availability', {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ date, status: statusRaw.toUpperCase(), note })
            });
            e.target.reset();
            await loadAvailability();
            showToast('Availability saved');
        } catch (err) {
            showToast(err.message);
        }
    });

    async function loadAvailability() {
        state.availabilityDates = await api('/api/professional/availability');
        renderAvailabilityCalendar();
    }

    // ==================== VIDEOS ====================
    function renderVideos() {
        const grid = $('#profile-videos-grid');
        renderKpisAndUsage();
        if (!grid) return;
        if (!state.videos.length) {
            grid.innerHTML = '<div class="ew-panel"><p>No videos uploaded yet. Add your showreel or audition clips above.</p></div>';
            return;
        }
        grid.innerHTML = '';
        state.videos.forEach((v) => {
            const card = document.createElement('article');
            card.className = 'ew-video-card';
            card.innerHTML = `
                <video src="${escapeHtml(v.videoUrl)}" controls preload="metadata" style="width:100%;border-radius:10px;background:#111;max-height:190px;"></video>
                <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;margin-top:8px;">
                    <div>
                        <strong style="font-size:0.95rem;">${escapeHtml(v.title)}</strong>
                        <div class="ew-app-meta">${escapeHtml(v.category)} • ${escapeHtml(v.durationLabel || '')} • ${escapeHtml(v.uploadedAt || '')}</div>
                    </div>
                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm">Delete</button>
                </div>
            `;
            card.querySelector('button').addEventListener('click', async () => {
                try {
                    await api(`/api/professional/videos/${v.id}`, { method: 'DELETE' });
                    state.videos = await api('/api/professional/videos');
                    renderVideos();
                    showToast('Video removed');
                } catch (err) {
                    showToast(err.message);
                }
            });
            grid.appendChild(card);
        });
    }

    $('#profile-video-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const title = $('#profile-video-title').value.trim();
        const category = $('#profile-video-category').value;
        const file = $('#profile-video-file').files?.[0];
        if (!title || !file) return;
        const submitBtn = $('#profile-video-submit');
        submitBtn.disabled = true;
        try {
            const fd = new FormData();
            fd.append('title', title);
            fd.append('category', category);
            fd.append('file', file);
            await api('/api/professional/videos', { method: 'POST', body: fd });
            e.target.reset();
            state.videos = await api('/api/professional/videos');
            renderVideos();
            showToast('Showreel uploaded successfully');
        } catch (err) {
            showToast(err.message);
        } finally {
            renderKpisAndUsage();
        }
    });

    // ==================== OPPORTUNITIES & APPLICATIONS ====================
    function matchesCategoryFilter(opp, cat) {
        if (!cat || cat === 'All') return true;
        if (cat === 'Brand Collab') return opp.sourceType === 'BRAND';
        const c = cat.toLowerCase();
        const hay = [opp.category, opp.projectType, opp.roleName, opp.tags].join(' ').toLowerCase();
        if (c === 'acting') {
            return ['actor', 'actress', 'child artist', 'supporting artist', 'acting', 'movie', 'web series', 'tv serial', 'short film']
                .some((kw) => hay.includes(kw));
        }
        return hay.includes(c);
    }

    async function applyToOpportunity(opp, extras = {}) {
        const latestVideo = state.videos && state.videos.length ? state.videos[0] : null;
        const res = await api('/api/workflow/professional/apply', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                projectId: opp.backendProjectId,
                actingRequirementId: opp.actingRequirementId || null,
                roleName: opp.roleName || opp.category,
                coverMessage: extras.coverMessage || '',
                portfolioUrl: extras.portfolioUrl || '',
                additionalPhotos: extras.additionalPhotos || [],
                auditionSubmissionTitle: extras.auditionSubmissionTitle || (latestVideo ? latestVideo.title : ''),
                auditionVideoUrl: extras.auditionVideoUrl || (latestVideo ? latestVideo.videoUrl : '')
            })
        });
        showToast(res.message || 'Application submitted');
        await Promise.all([loadApplications(), loadOverview()]);
        renderOpportunities();
        renderOverviewOpportunities();
        renderAuditionCastingCalls();
    }

    function openApplyCastingModal(opp) {
        state.activeInvRef = null;
        const latestVideo = state.videos && state.videos.length ? state.videos[0] : null;
        $('#ew-inv-modal-badge').textContent = `Apply for ${opp.roleName || opp.category || 'Role'}`;
        $('#ew-inv-modal-title').textContent = `${opp.title || 'Casting Call'} — ${opp.roleName || opp.category || 'Role'}`;
        $('#ew-inv-modal-subtitle').textContent = `${opp.company || 'Studio'} • ${opp.location || 'India'} • ${opp.budget || 'Negotiable'}`;
        $('#ew-inv-negotiate-form').hidden = true;

        $('#ew-inv-modal-body').innerHTML = `
            <form id="ew-pro-apply-form" style="display:flex;flex-direction:column;gap:10px;">
                <div>
                    <label style="font-weight:700;font-size:0.84rem;">Application Message / Why you fit this role</label>
                    <textarea id="apply-cover-msg" class="ew-input" rows="3" placeholder="Share relevant acting credits, availability, or language fluency..."></textarea>
                </div>
                <div>
                    <label style="font-weight:700;font-size:0.84rem;">Portfolio / Showreel Link (Optional)</label>
                    <input type="url" id="apply-portfolio-url" class="ew-input" placeholder="https://..." value="${escapeHtml(state.profile?.portfolioUrl || '')}">
                </div>
                <div>
                    <label style="font-weight:700;font-size:0.84rem;">Audition / Intro Video URL</label>
                    <input type="url" id="apply-video-url" class="ew-input" placeholder="Existing reel URL or upload below..." value="${escapeHtml(latestVideo ? latestVideo.videoUrl : '')}">
                </div>
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
                    <div>
                        <label style="font-weight:700;font-size:0.8rem;">Upload Additional Photos</label>
                        <input type="file" id="apply-extra-photos" class="ew-input" accept="image/*" multiple>
                    </div>
                    <div>
                        <label style="font-weight:700;font-size:0.8rem;">Or Upload Audition Self-Tape</label>
                        <input type="file" id="apply-video-file" class="ew-input" accept="video/*">
                    </div>
                </div>
            </form>`;

        const actions = $('#ew-inv-modal-actions');
        actions.innerHTML = '';
        const submitBtn = document.createElement('button');
        submitBtn.type = 'button';
        submitBtn.className = 'ew-btn ew-btn-primary ew-btn-sm';
        submitBtn.textContent = 'Submit Application →';
        submitBtn.addEventListener('click', async () => {
            submitBtn.disabled = true;
            submitBtn.textContent = 'Submitting...';
            try {
                const additionalPhotos = [];
                const photoInput = document.getElementById('apply-extra-photos');
                if (photoInput && photoInput.files && photoInput.files.length) {
                    for (const file of photoInput.files) {
                        const fd = new FormData();
                        fd.append('file', file);
                        const upRes = await fetch('/api/workflow/professional/apply/upload', { method: 'POST', credentials: 'include', body: fd });
                        const upData = await upRes.json();
                        if (!upRes.ok) throw new Error(upData.message || upData.error || 'Photo upload failed');
                        if (upData.fileUrl) additionalPhotos.push(upData.fileUrl);
                    }
                }
                let videoUrl = (document.getElementById('apply-video-url')?.value || '').trim();
                const vidInput = document.getElementById('apply-video-file');
                if (vidInput && vidInput.files && vidInput.files[0]) {
                    const fd = new FormData();
                    fd.append('file', vidInput.files[0]);
                    const upRes = await fetch('/api/workflow/professional/apply/upload', { method: 'POST', credentials: 'include', body: fd });
                    const upData = await upRes.json();
                    if (!upRes.ok) throw new Error(upData.message || upData.error || 'Video upload failed');
                    if (upData.fileUrl) videoUrl = upData.fileUrl;
                }
                await applyToOpportunity(opp, {
                    coverMessage: (document.getElementById('apply-cover-msg')?.value || '').trim(),
                    portfolioUrl: (document.getElementById('apply-portfolio-url')?.value || '').trim(),
                    additionalPhotos,
                    auditionVideoUrl: videoUrl,
                    auditionSubmissionTitle: videoUrl ? `${opp.roleName || opp.category} Self-Tape` : ''
                });
                $('#ew-inv-modal').hidden = true;
            } catch (err) {
                submitBtn.disabled = false;
                submitBtn.textContent = 'Submit Application →';
                showToast(err.message);
            }
        });
        actions.appendChild(submitBtn);
        $('#ew-inv-modal').hidden = false;
    }

    function isOpportunityApplied(opp) {
        const activeApps = state.applications.filter((a) => String(a.status || '').toUpperCase() !== 'WITHDRAWN');
        if (opp.actingRequirementId) {
            return activeApps.some((a) => String(a.actingRequirementId) === String(opp.actingRequirementId));
        }
        return activeApps.some((a) => String(a.backendProjectId) === String(opp.backendProjectId));
    }

    function openOpportunityBriefModal(opp) {
        state.activeInvRef = null;
        const isBrand = opp.sourceType === 'BRAND';
        const isApplied = !isBrand && isOpportunityApplied(opp);

        $('#ew-inv-modal-badge').textContent = isBrand ? 'Brand Campaign' : `${opp.category || 'Casting Call'} • ${opp.projectType || 'Project'}`;
        $('#ew-inv-modal-title').textContent = opp.title || 'Casting Call';
        $('#ew-inv-modal-subtitle').textContent = `${opp.company || 'Studio'}${opp.companyVerified ? ' ✓ Verified' : ''} • ${opp.location || 'India'} • Posted ${opp.postedAt || ''}`;
        $('#ew-inv-negotiate-form').hidden = true;

        $('#ew-inv-modal-body').innerHTML = `
            ${opp.projectPosterPath ? `<img src="${escapeHtml(opp.projectPosterPath)}" alt="Project Poster" style="width:100%;max-height:220px;object-fit:cover;border-radius:12px;margin-bottom:12px;">` : ''}
            <p>${escapeHtml(opp.description || '')}</p>
            ${opp.roleDescription ? `<p><strong>Role Details:</strong> ${escapeHtml(opp.roleDescription)}</p>` : ''}
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;font-size:0.86rem;margin-top:10px;">
                <div><strong>Role / Character:</strong> ${escapeHtml(opp.roleName || opp.category || 'Open')}</div>
                <div><strong>Gender &amp; Age:</strong> ${escapeHtml(opp.targetGender || 'Any')} · ${escapeHtml(opp.ageRange || 'Open')}</div>
                <div><strong>Language:</strong> ${escapeHtml(opp.language || 'Flexible')}</div>
                <div><strong>Compensation:</strong> ${escapeHtml(opp.budget || opp.paymentType || 'Paid')} ${opp.paymentBasis ? '(' + escapeHtml(opp.paymentBasis) + ')' : ''}</div>
                <div><strong>Audition Mode:</strong> ${escapeHtml(opp.auditionType || 'Online')} ${opp.auditionDate ? '· ' + escapeHtml(opp.auditionDate) : ''}</div>
                <div><strong>Deadline:</strong> ${escapeHtml(opp.lastDateToApply || 'Open')}</div>
            </div>
            ${opp.auditionLocation ? `<p style="margin-top:8px;"><strong>Audition Venue/Link:</strong> ${escapeHtml(opp.auditionLocation)}</p>` : ''}
            ${opp.auditionProcess ? `<p><strong>Process:</strong> ${escapeHtml(opp.auditionProcess)}</p>` : ''}
            ${opp.auditionInstructions ? `<p><strong>Instructions:</strong> ${escapeHtml(opp.auditionInstructions)}</p>` : ''}
            ${opp.auditionScript ? `<div style="padding:10px;border-radius:10px;background:#faf6ee;margin-top:8px;"><strong>Audition Script / Lines:</strong><div style="white-space:pre-wrap;margin-top:4px;">${escapeHtml(opp.auditionScript)}</div></div>` : ''}
            ${opp.castingDirectorName || opp.contactEmail ? `<p style="margin-top:10px;font-size:0.84rem;color:#666;">Contact: ${escapeHtml(opp.castingDirectorName || '')} ${opp.contactEmail ? '· ' + escapeHtml(opp.contactEmail) : ''} ${opp.contactNumber ? '· ' + escapeHtml(opp.contactNumber) : ''}</p>` : ''}
        `;

        const actions = $('#ew-inv-modal-actions');
        actions.innerHTML = '';
        if (!isBrand) {
            const applyBtn = document.createElement('button');
            applyBtn.type = 'button';
            applyBtn.className = `ew-btn ${isApplied ? 'ew-btn-outline' : 'ew-btn-primary'} ew-btn-sm`;
            applyBtn.disabled = isApplied;
            applyBtn.textContent = isApplied ? 'Already Applied ✓' : 'Apply for This Role →';
            applyBtn.addEventListener('click', () => openApplyCastingModal(opp));
            actions.appendChild(applyBtn);
            if (opp.companyId && window.EWCastingShowcase) {
                const studioBtn = document.createElement('button');
                studioBtn.type = 'button';
                studioBtn.className = 'ew-btn ew-btn-outline ew-btn-sm';
                studioBtn.textContent = 'View Studio Profile & Movies';
                studioBtn.addEventListener('click', () => {
                    $('#ew-inv-modal').hidden = true;
                    window.EWCastingShowcase.openStudioProfileById(opp.companyId, {
                        allowApply: true,
                        appliedProjectIds: new Set(state.applications.map((a) => String(a.backendProjectId))),
                        onApplied: async () => {
                            await Promise.all([loadApplications(), loadOverview()]);
                            renderOpportunities();
                            renderOverviewOpportunities();
                        }
                    });
                });
                actions.appendChild(studioBtn);
            }
        }
        $('#ew-inv-modal').hidden = false;
    }

    function buildOpportunityCard(opp, appliedProjectIds, wishKeys) {
        const isBrand = opp.sourceType === 'BRAND';
        const isApplied = !isBrand && (opp.actingRequirementId
            ? isOpportunityApplied(opp)
            : appliedProjectIds.has(String(opp.backendProjectId)));
        const targetId = isBrand ? opp.campaignId : opp.backendProjectId;
        const itemType = isBrand ? 'BRAND_CAMPAIGN' : 'CASTING_PROJECT';
        const saved = wishKeys.has(`${itemType}:${targetId}`);

        const card = document.createElement('article');
        card.className = 'ew-opp-card';
        card.innerHTML = `
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                <span class="module-tag">${escapeHtml(isBrand ? 'Brand Campaign' : `${opp.category || 'Casting Call'}${opp.projectType ? ' • ' + opp.projectType : ''}`)}</span>
                <span class="ew-app-meta">${escapeHtml(opp.postedAt || '')}</span>
            </div>
            <h3>${escapeHtml(opp.title)}</h3>
            <div class="ew-app-meta">${escapeHtml(opp.company)}${opp.companyVerified ? ' ✓' : ''} • ${escapeHtml(opp.location || 'India')}${opp.language ? ' • ' + escapeHtml(opp.language) : ''} • ${escapeHtml(opp.budget || 'Negotiable')}</div>
            <p class="ew-app-note">${escapeHtml(opp.description || '')}</p>
            <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:auto;">
                ${!isBrand ? `<button type="button" class="ew-btn ${isApplied ? 'ew-btn-outline' : 'ew-btn-primary'} ew-btn-sm apply-btn" ${isApplied ? 'disabled' : ''}>${isApplied ? 'Applied ✓' : 'Apply Now'}</button>` : '<span class="ew-app-meta">Direct invitation via Brand Portal</span>'}
                ${!isBrand ? `<button type="button" class="ew-btn ew-btn-outline ew-btn-sm brief-btn">View Brief</button>` : ''}
                ${!isBrand && opp.companyId ? `<button type="button" class="ew-btn ew-btn-outline ew-btn-sm studio-btn">Studio Profile${opp.studioMoviesCount ? ` (${opp.studioMoviesCount} Reels)` : ''}</button>` : ''}
                <button type="button" class="ew-btn ew-btn-outline ew-btn-sm save-wish-btn" ${saved ? 'disabled' : ''}>${saved ? 'Saved in Wishlist ✓' : 'Save to Wishlist'}</button>
            </div>
        `;
        card.querySelector('.apply-btn')?.addEventListener('click', () => openApplyCastingModal(opp));
        card.querySelector('.brief-btn')?.addEventListener('click', () => openOpportunityBriefModal(opp));
        card.querySelector('.studio-btn')?.addEventListener('click', () => {
            window.EWCastingShowcase?.openStudioProfileById(opp.companyId, {
                allowApply: true,
                appliedProjectIds: new Set(state.applications.map((a) => String(a.backendProjectId))),
                onApplied: async () => {
                    await Promise.all([loadApplications(), loadOverview()]);
                    renderOpportunities();
                    renderOverviewOpportunities();
                    renderAuditionCastingCalls();
                }
            }).catch((err) => showToast(err.message));
        });
        card.querySelector('.save-wish-btn')?.addEventListener('click', async () => {
            try {
                await api('/api/platform/wishlist', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        itemType,
                        targetId,
                        title: opp.title,
                        subtitle: `${opp.company} • ${opp.location || 'India'}`
                    })
                });
                state.wishlist = await api('/api/platform/wishlist');
                renderWishlist();
                renderOpportunities();
                renderOverviewOpportunities();
                renderAuditionCastingCalls();
                showToast('Saved to wishlist');
            } catch (err) {
                showToast(err.message);
            }
        });
        return card;
    }

    function renderOverviewOpportunities() {
        const box = $('#overview-opportunities-list');
        if (!box) return;
        const appliedProjectIds = new Set(state.applications.map((a) => String(a.backendProjectId)));
        const wishKeys = new Set(state.wishlist.map((w) => `${w.itemType}:${w.targetId}`));
        const top = (state.opportunities || []).filter((o) => o.sourceType === 'CASTING').slice(0, 4);
        if (!top.length) {
            box.innerHTML = '<div class="ew-panel"><p>No active casting calls posted yet. New calls from verified casting studios will appear here automatically.</p></div>';
            return;
        }
        box.innerHTML = '';
        top.forEach((opp) => box.appendChild(buildOpportunityCard(opp, appliedProjectIds, wishKeys)));
    }

    function ensureOpportunityExtraFilters() {
        const advEl = document.getElementById('opp-advanced-filter');
        if (!advEl || !advEl.parentElement) return;
        if (!document.getElementById('opp-language-filter')) {
            const langInput = document.createElement('input');
            langInput.id = 'opp-language-filter';
            langInput.className = 'ew-input';
            langInput.placeholder = 'Language (e.g. Hindi, Kannada)';
            langInput.style.maxWidth = '190px';
            langInput.addEventListener('input', renderOpportunities);
            advEl.parentElement.appendChild(langInput);
        }
        if (!document.getElementById('opp-sort-filter')) {
            const sortSel = document.createElement('select');
            sortSel.id = 'opp-sort-filter';
            sortSel.className = 'ew-select';
            sortSel.innerHTML = `
                <option value="newest">Sort: Newest</option>
                <option value="deadline">Sort: Deadline Soonest</option>
                <option value="remuneration">Sort: Highest Remuneration</option>`;
            sortSel.addEventListener('change', renderOpportunities);
            advEl.parentElement.appendChild(sortSel);
        }
    }

    function renderOpportunities() {
        const list = $('#opportunities-list');
        if (!list) return;
        ensureOpportunityExtraFilters();
        const q = ($('#opp-search')?.value || '').trim().toLowerCase();
        const cat = $('#opp-category')?.value || 'All';
        const adv = $('#opp-advanced-filter')?.value || 'All';
        const langQ = ($('#opp-language-filter')?.value || '').trim().toLowerCase();
        const sortBy = $('#opp-sort-filter')?.value || 'newest';

        const appliedProjectIds = new Set(
            state.applications.filter((a) => String(a.status || '').toUpperCase() !== 'WITHDRAWN').map((a) => String(a.backendProjectId))
        );
        const wishKeys = new Set(state.wishlist.map((w) => `${w.itemType}:${w.targetId}`));

        const filtered = state.opportunities.filter((o) => {
            const mQ = !q || [o.title, o.company, o.location, o.description, o.roleName, o.projectType, o.language, o.tags].join(' ').toLowerCase().includes(q);
            const mCat = matchesCategoryFilter(o, cat);
            const mLang = !langQ || String(o.language || '').toLowerCase().includes(langQ);
            const mAdv = adv === 'All'
                || (adv === 'remote' && (String(o.location || '').toLowerCase().includes('remote') || String(o.auditionType || '').toLowerCase().includes('online')))
                || (adv === 'high' && /\d{2,}/.test(String(o.budget || '')));
            return mQ && mCat && mLang && mAdv;
        });

        if (sortBy === 'deadline') {
            filtered.sort((a, b) => String(a.lastDateToApply || '9999-99-99').localeCompare(String(b.lastDateToApply || '9999-99-99')));
        } else if (sortBy === 'remuneration') {
            filtered.sort((a, b) => Number(b.remunerationNumeric || 0) - Number(a.remunerationNumeric || 0));
        }

        if (!filtered.length) {
            list.innerHTML = '<div class="ew-panel"><p>No approved casting calls or brand campaigns match your filter right now.</p></div>';
            return;
        }

        list.innerHTML = '';
        filtered.forEach((opp) => list.appendChild(buildOpportunityCard(opp, appliedProjectIds, wishKeys)));
    }

    $('#opp-refresh-btn')?.addEventListener('click', async () => {
        try {
            await refreshLiveWorkflow();
            showToast('Casting calls refreshed');
        } catch (err) {
            showToast(err.message);
        }
    });

    ['opp-search', 'opp-category', 'opp-advanced-filter'].forEach((id) => {
        const el = document.getElementById(id);
        el?.addEventListener(el.tagName === 'SELECT' ? 'change' : 'input', renderOpportunities);
    });

    function renderApplicationsLists() {
        const recentBox = $('#recent-applications-list');
        if (recentBox) {
            const top = state.applications.slice(0, 4);
            recentBox.innerHTML = top.length ? top.map((a) => `
                <article class="ew-app-card">
                    <div class="ew-app-info">
                        <h3>${escapeHtml(a.title)} <span class="module-tag">${escapeHtml(a.category)}</span></h3>
                        <div class="ew-app-meta">${escapeHtml(a.company)} • ${escapeHtml(a.location)} • Applied ${escapeHtml(a.appliedAt)}</div>
                    </div>
                    <span class="ew-badge shortlisted">${escapeHtml(a.status)}</span>
                </article>
            `).join('') : '<div class="ew-panel"><p>No casting applications yet. Browse live opportunities to apply.</p></div>';
        }
        renderAllApplications();
    }

    function renderAllApplications() {
        const box = $('#all-applications-list');
        if (!box) return;
        const filter = state.filters.appStatus || 'All';
        const filtered = filter === 'All'
            ? state.applications
            : state.applications.filter((a) => String(a.status || '').toLowerCase().includes(filter.toLowerCase()));
        box.innerHTML = filtered.length ? filtered.map((a) => {
            const st = String(a.status || '').toUpperCase();
            const canWithdraw = !['CONFIRMED', 'CONTRACT_SIGNED', 'WITHDRAWN', 'REJECTED', 'OFFER_DECLINED'].includes(st);
            return `
            <article class="ew-app-card">
                <div class="ew-app-info" style="display:flex;gap:12px;align-items:center;">
                    ${a.projectPosterPath ? `<img src="${escapeHtml(a.projectPosterPath)}" alt="Poster" style="width:48px;height:48px;border-radius:10px;object-fit:cover;">` : ''}
                    <div>
                        <h3>${escapeHtml(a.title)} <span class="module-tag">${escapeHtml(a.roleName || a.category)}</span></h3>
                        <div class="ew-app-meta">${escapeHtml(a.company)} • ${escapeHtml(a.location || 'India')} • Applied ${escapeHtml(a.appliedAt || '')}${a.updatedAt ? ' • Updated ' + escapeHtml(a.updatedAt) : ''}</div>
                        ${a.coverMessage ? `<div class="ew-app-meta" style="margin-top:3px;">Note: "${escapeHtml(a.coverMessage)}"</div>` : ''}
                    </div>
                </div>
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                    <span class="ew-badge shortlisted">${escapeHtml(a.status)}</span>
                    ${canWithdraw ? `<button type="button" class="ew-btn ew-btn-outline ew-btn-sm withdraw-app-btn" data-app-id="${a.applicationId}">Withdraw</button>` : ''}
                </div>
            </article>`;
        }).join('') : '<div class="ew-panel"><p>No applications match this filter.</p></div>';

        box.querySelectorAll('.withdraw-app-btn').forEach((btn) => {
            btn.addEventListener('click', async () => {
                btn.disabled = true;
                try {
                    await api(`/api/workflow/professional/applications/${btn.dataset.appId}/withdraw`, { method: 'POST' });
                    showToast('Application withdrawn');
                    await Promise.all([loadApplications(), loadOverview()]);
                    renderOpportunities();
                    renderOverviewOpportunities();
                } catch (err) {
                    btn.disabled = false;
                    showToast(err.message || 'Could not withdraw application');
                }
            });
        });
    }

    // ==================== INVITATIONS (AUDITION, EVENT, BRAND) ====================
    function updateInvitationBadges() {
        const pendingAud = state.auditionInvitations.filter((i) => String(i.status || '').toUpperCase() === 'SCHEDULED').length;
        const pendingEv = state.eventInvitations.filter((i) => String(i.status || '').toUpperCase() === 'PENDING').length;
        const pendingBr = state.brandInvitations.filter((i) => String(i.status || '').toUpperCase() === 'PENDING_RESPONSE').length;

        $('#audition-inv-nav-badge') && ($('#audition-inv-nav-badge').textContent = String(pendingAud));
        $('#audition-inv-header-meta') && ($('#audition-inv-header-meta').textContent = `${pendingAud} Scheduled Auditions`);
        $('#event-inv-nav-badge') && ($('#event-inv-nav-badge').textContent = String(pendingEv));
        $('#event-inv-header-meta') && ($('#event-inv-header-meta').textContent = `${pendingEv} Pending RSVPs`);
        $('#brand-inv-nav-badge') && ($('#brand-inv-nav-badge').textContent = String(pendingBr));
        $('#brand-inv-header-meta') && ($('#brand-inv-header-meta').textContent = `${pendingBr} Pending Offers`);
    }

    function renderAuditionInvitations() {
        const box = $('#audition-invitations-list');
        if (!box) return;
        const q = ($('#audition-inv-search')?.value || '').trim().toLowerCase();
        const mode = $('#audition-inv-mode')?.value || 'All';
        const statusFilter = state.filters.auditionStatus || 'All';

        const filtered = state.auditionInvitations.filter((i) => {
            const mQ = !q || [i.title, i.studioName, i.roleName, i.locationOrLink].join(' ').toLowerCase().includes(q);
            const mM = mode === 'All' || String(i.auditionMode || '').toLowerCase().includes(mode.toLowerCase());
            const mS = statusFilter === 'All'
                || (statusFilter === 'Pending' && i.status === 'SCHEDULED')
                || (statusFilter === 'Accepted' && i.status === 'CONFIRMED')
                || (statusFilter === 'Negotiating' && i.status === 'RESCHEDULED')
                || (statusFilter === 'Declined' && i.status === 'CANCELLED');
            return mQ && mM && mS;
        });

        box.innerHTML = filtered.length ? '' : '<div class="ew-panel"><p>No studio audition invitations scheduled yet.</p></div>';
        filtered.forEach((item) => {
            const loc = String(item.locationOrLink || '');
            const isOnlineLink = /^https?:\/\//i.test(loc);
            const card = document.createElement('article');
            card.className = 'ew-opp-card';
            card.innerHTML = `
                <div style="display:flex;justify-content:space-between;align-items:center;">
                    <span class="module-tag">${escapeHtml(item.auditionMode || 'Audition')}</span>
                    <span class="ew-badge audition">${escapeHtml(item.status)}</span>
                </div>
                <h3>${escapeHtml(item.title)} — ${escapeHtml(item.roleName)}</h3>
                <div class="ew-app-meta">${escapeHtml(item.studioName)} • ${escapeHtml(item.auditionDate)} at ${escapeHtml(item.auditionTime)}</div>
                ${loc ? `<div class="ew-app-meta">Location / Link: ${isOnlineLink ? `<a href="${escapeHtml(loc)}" target="_blank" rel="noopener">Join Online Audition ↗</a>` : escapeHtml(loc)}</div>` : ''}
                ${item.message ? `<p class="ew-app-note">${escapeHtml(item.message)}</p>` : ''}
                ${item.auditionVideoUrl ? `<div class="ew-app-meta">✓ Self-Tape Uploaded: <a href="${escapeHtml(item.auditionVideoUrl)}" target="_blank" rel="noopener">Watch Self-Tape ↗</a></div>` : ''}
                ${item.rescheduleRequestedDate || item.rescheduleReason ? `<div class="ew-app-meta">🔄 Reschedule Requested: ${escapeHtml(item.rescheduleRequestedDate || '')} ${escapeHtml(item.rescheduleRequestedTime || '')}</div>` : ''}
                ${(item.rating || item.feedback) ? `<div style="padding:8px 10px;border-radius:10px;background:#faf6ee;margin-top:6px;font-size:0.84rem;">${item.rating ? `<strong>Panel Rating: ${'★'.repeat(item.rating)} (${item.rating}/5)</strong> ` : ''}${item.feedback ? `<div>"${escapeHtml(item.feedback)}"</div>` : ''}</div>` : ''}
                <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:auto;">
                    ${['SCHEDULED', 'INVITED', 'RESCHEDULED', 'RESCHEDULE_REQUESTED'].includes(String(item.status || '').toUpperCase()) ? `
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-aud-act="CONFIRMED">Confirm Slot</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-aud-resched="${item.id}">Request Reschedule</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-aud-act="CANCELLED">Decline</button>` : ''}
                    ${String(item.status || '').toUpperCase() !== 'CANCELLED' ? `<button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-aud-selftape="${item.id}">Upload Self-Tape</button>` : ''}
                </div>
            `;
            card.querySelectorAll('[data-aud-act]').forEach((btn) => {
                btn.addEventListener('click', async () => {
                    const allBtns = card.querySelectorAll('[data-aud-act]');
                    allBtns.forEach((b) => { b.disabled = true; });
                    try {
                        await api(`/api/professional/audition-invitations/${item.id}/respond`, {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ status: btn.dataset.audAct })
                        });
                        state.auditionInvitations = await api('/api/professional/audition-invitations');
                        updateInvitationBadges();
                        renderAuditionInvitations();
                        showToast('Audition response sent to casting studio');
                    } catch (err) {
                        allBtns.forEach((b) => { b.disabled = false; });
                        showToast(err.message || 'Could not update audition invitation');
                    }
                });
            });
            card.querySelector('[data-aud-resched]')?.addEventListener('click', () => openAuditionRescheduleModal(item));
            card.querySelector('[data-aud-selftape]')?.addEventListener('click', () => openAuditionSelfTapeModal(item));
            box.appendChild(card);
        });
        renderAuditionCastingCalls();
    }

    function openAuditionRescheduleModal(item) {
        state.activeInvRef = null;
        $('#ew-inv-modal-badge').textContent = 'Request Audition Reschedule';
        $('#ew-inv-modal-title').textContent = `${item.title} — ${item.roleName}`;
        $('#ew-inv-modal-subtitle').textContent = `Current slot: ${item.auditionDate} at ${item.auditionTime}`;
        $('#ew-inv-negotiate-form').hidden = true;
        $('#ew-inv-modal-body').innerHTML = `
            <div style="display:flex;flex-direction:column;gap:10px;">
                <div><label style="font-weight:700;font-size:0.84rem;">Preferred Date *</label><input type="date" id="aud-resched-date" class="ew-input" value="${escapeHtml(item.auditionDate || '')}"></div>
                <div><label style="font-weight:700;font-size:0.84rem;">Preferred Time *</label><input id="aud-resched-time" class="ew-input" placeholder="e.g. 03:30 PM" value="${escapeHtml(item.auditionTime || '')}"></div>
                <div><label style="font-weight:700;font-size:0.84rem;">Reason</label><textarea id="aud-resched-reason" class="ew-input" rows="2" placeholder="Conflict with shoot / travel..."></textarea></div>
            </div>`;
        const actions = $('#ew-inv-modal-actions');
        actions.innerHTML = '';
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'ew-btn ew-btn-primary ew-btn-sm';
        btn.textContent = 'Send Reschedule Request';
        btn.addEventListener('click', async () => {
            btn.disabled = true;
            try {
                await api(`/api/professional/audition-invitations/${item.id}/respond`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        status: 'RESCHEDULE_REQUESTED',
                        requestedDate: document.getElementById('aud-resched-date')?.value || '',
                        requestedTime: document.getElementById('aud-resched-time')?.value || '',
                        reason: document.getElementById('aud-resched-reason')?.value || ''
                    })
                });
                state.auditionInvitations = await api('/api/professional/audition-invitations');
                updateInvitationBadges();
                renderAuditionInvitations();
                $('#ew-inv-modal').hidden = true;
                showToast('Reschedule request sent to casting studio');
            } catch (err) {
                btn.disabled = false;
                showToast(err.message || 'Could not request reschedule');
            }
        });
        actions.appendChild(btn);
        $('#ew-inv-modal').hidden = false;
    }

    function openAuditionSelfTapeModal(item) {
        state.activeInvRef = null;
        $('#ew-inv-modal-badge').textContent = 'Upload Audition Self-Tape';
        $('#ew-inv-modal-title').textContent = `${item.title} — ${item.roleName}`;
        $('#ew-inv-modal-subtitle').textContent = `${item.studioName} • ${item.auditionMode || 'Online'}`;
        $('#ew-inv-negotiate-form').hidden = true;
        $('#ew-inv-modal-body').innerHTML = `
            <div style="display:flex;flex-direction:column;gap:10px;">
                <div><label style="font-weight:700;font-size:0.84rem;">Upload Self-Tape Video (MP4 / WebM / MOV)</label><input type="file" id="aud-selftape-file" class="ew-input" accept="video/*"></div>
                <div><label style="font-weight:700;font-size:0.84rem;">Or Self-Tape Video URL</label><input type="url" id="aud-selftape-url" class="ew-input" placeholder="https://..." value="${escapeHtml(item.auditionVideoUrl || '')}"></div>
                <div><label style="font-weight:700;font-size:0.84rem;">Actor Notes for Casting Panel</label><textarea id="aud-selftape-notes" class="ew-input" rows="2" placeholder="Optional take notes or slate details..."></textarea></div>
            </div>`;
        const actions = $('#ew-inv-modal-actions');
        actions.innerHTML = '';
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'ew-btn ew-btn-primary ew-btn-sm';
        btn.textContent = 'Submit Self-Tape →';
        btn.addEventListener('click', async () => {
            btn.disabled = true;
            try {
                const fd = new FormData();
                const fileInput = document.getElementById('aud-selftape-file');
                if (fileInput && fileInput.files && fileInput.files[0]) {
                    fd.append('file', fileInput.files[0]);
                }
                const videoUrl = (document.getElementById('aud-selftape-url')?.value || '').trim();
                const notes = (document.getElementById('aud-selftape-notes')?.value || '').trim();
                if (videoUrl) fd.append('videoUrl', videoUrl);
                if (notes) fd.append('notes', notes);
                const res = await fetch(`/api/professional/audition-invitations/${item.id}/self-tape`, {
                    method: 'POST',
                    credentials: 'include',
                    body: fd
                });
                const data = await res.json().catch(() => ({}));
                if (!res.ok) throw new Error(data.message || data.error || 'Self-tape upload failed');
                state.auditionInvitations = await api('/api/professional/audition-invitations');
                await loadApplications();
                updateInvitationBadges();
                renderAuditionInvitations();
                $('#ew-inv-modal').hidden = true;
                showToast('Self-tape submitted & casting studio notified');
            } catch (err) {
                btn.disabled = false;
                showToast(err.message || 'Self-tape submission failed');
            }
        });
        actions.appendChild(btn);
        $('#ew-inv-modal').hidden = false;
    }

    function renderAuditionCastingCalls() {
        const box = $('#audition-casting-calls-list');
        if (!box) return;
        const q = ($('#audition-inv-search')?.value || '').trim().toLowerCase();
        const mode = $('#audition-inv-mode')?.value || 'All';
        const appliedProjectIds = new Set(state.applications.map((a) => String(a.backendProjectId)));
        const wishKeys = new Set(state.wishlist.map((w) => `${w.itemType}:${w.targetId}`));

        const calls = (state.opportunities || []).filter((o) => {
            if (o.sourceType !== 'CASTING') return false;
            const mQ = !q || [o.title, o.company, o.roleName, o.location, o.description, o.projectType, o.language].join(' ').toLowerCase().includes(q);
            const mM = mode === 'All' || String(o.auditionType || o.auditionMode || '').toLowerCase().includes(mode.toLowerCase());
            return mQ && mM;
        });

        const countEl = $('#audition-casting-calls-count');
        if (countEl) countEl.textContent = `${calls.length} Casting Call${calls.length === 1 ? '' : 's'}`;

        if (!calls.length) {
            box.innerHTML = '<div class="ew-panel"><p>No active casting calls posted yet. New calls from verified casting studios will appear here automatically.</p></div>';
            return;
        }
        box.innerHTML = '';
        calls.forEach((opp) => box.appendChild(buildOpportunityCard(opp, appliedProjectIds, wishKeys)));
    }

    function renderEventInvitations() {
        const box = $('#event-invitations-list');
        if (!box) return;
        const q = ($('#event-inv-search')?.value || '').trim().toLowerCase();
        const type = $('#event-inv-type')?.value || 'All';
        const statusFilter = state.filters.eventStatus || 'All';

        const filtered = state.eventInvitations.filter((i) => {
            const mQ = !q || [i.eventName, i.organizerName, i.location].join(' ').toLowerCase().includes(q);
            const mT = type === 'All' || String(i.eventType || '').toLowerCase().includes(type.toLowerCase());
            const mS = statusFilter === 'All'
                || (statusFilter === 'Pending' && i.status === 'PENDING')
                || (statusFilter === 'Accepted' && (i.status === 'ACCEPTED' || i.status === 'CONFIRMED'))
                || (statusFilter === 'Negotiating' && i.status === 'COUNTEROFFER')
                || (statusFilter === 'Declined' && i.status === 'REJECTED');
            return mQ && mT && mS;
        });

        box.innerHTML = filtered.length ? '' : '<div class="ew-panel"><p>No event booking invitations received yet.</p></div>';
        filtered.forEach((item) => {
            const card = document.createElement('article');
            card.className = 'ew-opp-card';
            const fee = item.counterOfferFee != null ? item.counterOfferFee : item.offeredFee;
            card.innerHTML = `
                <div style="display:flex;justify-content:space-between;align-items:center;">
                    <span class="module-tag">${escapeHtml(item.eventType)} • ${escapeHtml(item.bookingCode)}</span>
                    <span class="ew-badge review">${escapeHtml(item.status)}</span>
                </div>
                <h3>${escapeHtml(item.eventName)}</h3>
                <div class="ew-app-meta">${escapeHtml(item.organizerName)} • ${escapeHtml(item.eventDate)} • ${escapeHtml(item.location)}</div>
                <div class="ew-app-meta">Offered Fee: <strong>₹${Number(fee || 0).toLocaleString('en-IN')}</strong></div>
                ${item.requirements ? `<p class="ew-app-note">${escapeHtml(item.requirements)}</p>` : ''}
                ${item.message ? `<p class="ew-app-note">${escapeHtml(item.message)}</p>` : ''}
                ${item.status === 'PENDING' ? `
                    <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:auto;">
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-ev-act="ACCEPTED">Accept</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-ev-neg>Counteroffer</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-ev-act="REJECTED">Decline</button>
                    </div>
                ` : ''}
            `;
            card.querySelectorAll('[data-ev-act]').forEach((btn) => {
                btn.addEventListener('click', async () => {
                    await api(`/api/professional/event-invitations/${item.id}/respond`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ status: btn.dataset.evAct })
                    });
                    state.eventInvitations = await api('/api/professional/event-invitations');
                    updateInvitationBadges();
                    renderEventInvitations();
                    await loadOverview();
                    showToast('Event booking response updated');
                });
            });
            card.querySelector('[data-ev-neg]')?.addEventListener('click', () => openNegotiateModal(item));
            box.appendChild(card);
        });
    }

    function renderBrandInvitations() {
        const box = $('#brand-invitations-list');
        if (!box) return;
        const q = ($('#brand-inv-search')?.value || '').trim().toLowerCase();
        const statusFilter = state.filters.brandStatus || 'All';

        const filtered = state.brandInvitations.filter((i) => {
            const mQ = !q || [i.brandName, i.campaignTitle, i.city, i.deliverables].join(' ').toLowerCase().includes(q);
            const mS = statusFilter === 'All'
                || (statusFilter === 'Pending' && i.status === 'PENDING_RESPONSE')
                || (statusFilter === 'Accepted' && (i.status === 'ACCEPTED' || i.status === 'COMPLETED' || i.status === 'HIRED_IN_ESCROW'))
                || (statusFilter === 'Declined' && i.status === 'DECLINED');
            return mQ && mS;
        });

        box.innerHTML = filtered.length ? '' : '<div class="ew-panel"><p>No brand collaboration invitations received yet.</p></div>';
        filtered.forEach((item) => {
            const card = document.createElement('article');
            card.className = 'ew-opp-card';
            card.innerHTML = `
                <div style="display:flex;justify-content:space-between;align-items:center;">
                    <span class="module-tag">${escapeHtml(item.shootType)}</span>
                    <span class="ew-badge shortlisted">${escapeHtml(item.status)}</span>
                </div>
                <h3>${escapeHtml(item.campaignTitle)}</h3>
                <div class="ew-app-meta">${escapeHtml(item.brandName)} • ${escapeHtml(item.city)} • Budget: ₹${Number(item.budgetPerTalent || 0).toLocaleString('en-IN')}</div>
                ${item.message ? `<p class="ew-app-note">${escapeHtml(item.message)}</p>` : ''}
                ${item.status === 'PENDING_RESPONSE' ? `
                    <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:auto;">
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-br-act="ACCEPTED">Accept Offer</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-br-act="DECLINED">Decline</button>
                    </div>
                ` : ''}
            `;
            card.querySelectorAll('[data-br-act]').forEach((btn) => {
                btn.addEventListener('click', async () => {
                    await api(`/api/professional/brand-invitations/${item.id}/respond`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ status: btn.dataset.brAct })
                    });
                    state.brandInvitations = await api('/api/professional/brand-invitations');
                    updateInvitationBadges();
                    renderBrandInvitations();
                    showToast('Brand collaboration response sent');
                });
            });
            box.appendChild(card);
        });
    }

    function openNegotiateModal(eventItem) {
        state.activeInvRef = eventItem;
        $('#ew-inv-modal-badge').textContent = eventItem.status;
        $('#ew-inv-modal-title').textContent = eventItem.eventName;
        $('#ew-inv-modal-subtitle').textContent = `${eventItem.organizerName} • ${eventItem.eventDate}`;
        $('#ew-inv-modal-body').innerHTML = `<p>Offered Fee: ₹${Number(eventItem.offeredFee || 0).toLocaleString('en-IN')}</p>`;
        $('#ew-inv-counter-fee').value = String(eventItem.offeredFee || '');
        $('#ew-inv-counter-note').value = '';
        $('#ew-inv-negotiate-form').hidden = false;
        $('#ew-inv-modal-actions').innerHTML = '';
        $('#ew-inv-modal').hidden = false;
    }

    $('#ew-inv-modal-close')?.addEventListener('click', () => { $('#ew-inv-modal').hidden = true; });
    $('#ew-inv-cancel-negotiate')?.addEventListener('click', () => { $('#ew-inv-modal').hidden = true; });
    $('#ew-inv-negotiate-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        if (!state.activeInvRef) return;
        const feeVal = Number(String($('#ew-inv-counter-fee').value).replace(/[^0-9.]/g, '')) || 0;
        const note = $('#ew-inv-counter-note').value.trim();
        await api(`/api/professional/event-invitations/${state.activeInvRef.id}/respond`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ status: 'COUNTEROFFER', counterOfferFee: feeVal, note })
        });
        $('#ew-inv-modal').hidden = true;
        state.eventInvitations = await api('/api/professional/event-invitations');
        updateInvitationBadges();
        renderEventInvitations();
        showToast('Counteroffer sent to organizer');
    });

    ['audition-inv-search', 'audition-inv-mode'].forEach((id) => {
        const el = document.getElementById(id);
        el?.addEventListener(el.tagName === 'SELECT' ? 'change' : 'input', renderAuditionInvitations);
    });
    ['event-inv-search', 'event-inv-type'].forEach((id) => {
        const el = document.getElementById(id);
        el?.addEventListener(el.tagName === 'SELECT' ? 'change' : 'input', renderEventInvitations);
    });
    ['brand-inv-search', 'brand-inv-format'].forEach((id) => {
        const el = document.getElementById(id);
        el?.addEventListener(el.tagName === 'SELECT' ? 'change' : 'input', renderBrandInvitations);
    });

    // ==================== WISHLIST, DIRECTORY, NETWORK & CHAT ====================
    function renderWishlist() {
        const box = $('#wishlist-list');
        const badge = $('#wishlist-nav-badge');
        if (badge) badge.textContent = String(state.wishlist.length);
        if (!box) return;
        if (!state.wishlist.length) {
            box.innerHTML = '<div class="ew-panel"><p>Your wishlist is empty. Save casting calls or brand campaigns from Opportunities.</p></div>';
            return;
        }
        box.innerHTML = '';
        state.wishlist.forEach((item) => {
            const card = document.createElement('article');
            card.className = 'ew-app-card';
            card.innerHTML = `
                <div class="ew-app-info">
                    <h3>${escapeHtml(item.title)} <span class="module-tag">${escapeHtml(item.itemType)}</span></h3>
                    <div class="ew-app-meta">${escapeHtml(item.subtitle || '')}</div>
                </div>
                <button type="button" class="ew-btn ew-btn-outline ew-btn-sm">Remove</button>
            `;
            card.querySelector('button').addEventListener('click', async () => {
                await api(`/api/platform/wishlist/${item.id}`, { method: 'DELETE' });
                state.wishlist = await api('/api/platform/wishlist');
                renderWishlist();
                renderOpportunities();
            });
            box.appendChild(card);
        });
    }

    function renderDirectoryAndNetwork() {
        const followingPeople = state.directory.filter((d) => d.following);
        const talentDirectory = state.directory.filter((d) => d.role === 'ACTOR' || d.role === 'INFLUENCER');

        $('#network-nav-badge') && ($('#network-nav-badge').textContent = String(followingPeople.length));
        $('#network-connections-summary') && ($('#network-connections-summary').textContent = `${followingPeople.length} Connected`);
        $('#categories-nav-badge') && ($('#categories-nav-badge').textContent = String(talentDirectory.length));
        $('#categories-following-summary') && ($('#categories-following-summary').textContent = `Following ${followingPeople.length} members`);

        const netBox = $('#network-list');
        if (netBox) {
            const displayList = followingPeople.length ? followingPeople : state.directory.slice(0, 12);
            netBox.innerHTML = displayList.length ? '' : '<div class="ew-panel"><p>No other registered users on the platform yet.</p></div>';
            displayList.forEach((p) => {
                const card = document.createElement('article');
                card.className = 'ew-app-card';
                card.innerHTML = `
                    <div class="ew-app-info">
                        <h3>${escapeHtml(p.fullName)} <span class="module-tag">${escapeHtml(p.roleDisplayName || p.role)}</span></h3>
                        <div class="ew-app-meta">${escapeHtml(p.organizationName || p.professionalCategory || '')}${p.city ? ' • ' + escapeHtml(p.city) : ''} • ${p.followersCount} followers</div>
                    </div>
                    <div style="display:flex;gap:8px;">
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm follow-btn">${p.following ? 'Unfollow' : 'Follow'}</button>
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm chat-btn">Message</button>
                    </div>
                `;
                card.querySelector('.follow-btn').addEventListener('click', () => toggleFollow(p));
                card.querySelector('.chat-btn').addEventListener('click', () => openChatModal(p));
                netBox.appendChild(card);
            });
        }

        const catBox = $('#categories-grid');
        if (catBox) {
            const q = ($('#category-search')?.value || '').trim().toLowerCase();
            const city = $('#actor-dir-city-filter')?.value || 'all';
            const filtered = talentDirectory.filter((d) => {
                const mQ = !q || [d.fullName, d.professionalCategory, d.city, d.bio].join(' ').toLowerCase().includes(q);
                const mC = city === 'all' || String(d.city || '').toLowerCase().includes(city.toLowerCase());
                return mQ && mC;
            });
            catBox.innerHTML = filtered.length ? '' : '<div class="ew-panel"><p>No other registered professionals found yet.</p></div>';
            filtered.forEach((p) => {
                const card = document.createElement('article');
                card.className = 'ew-app-card';
                card.innerHTML = `
                    <div class="ew-app-info">
                        <h3>${escapeHtml(p.fullName)} <span class="module-tag">${escapeHtml(p.professionalCategory || p.roleDisplayName)}</span></h3>
                        <div class="ew-app-meta">${escapeHtml(p.city || 'India')} • ${p.followersCount} followers</div>
                        ${p.bio ? `<p class="ew-app-note">${escapeHtml(p.bio)}</p>` : ''}
                    </div>
                    <div style="display:flex;gap:8px;">
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm follow-btn">${p.following ? 'Following ✓' : 'Follow'}</button>
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm chat-btn">Message</button>
                    </div>
                `;
                card.querySelector('.follow-btn').addEventListener('click', () => toggleFollow(p));
                card.querySelector('.chat-btn').addEventListener('click', () => openChatModal(p));
                catBox.appendChild(card);
            });
        }
    }

    async function toggleFollow(person) {
        const method = person.following ? 'DELETE' : 'POST';
        await api(`/api/platform/follow/${person.id}`, { method });
        state.directory = await api('/api/platform/directory');
        renderDirectoryAndNetwork();
    }

    ['category-search', 'actor-dir-city-filter'].forEach((id) => {
        const el = document.getElementById(id);
        el?.addEventListener(el.tagName === 'SELECT' ? 'change' : 'input', renderDirectoryAndNetwork);
    });

    async function openChatModal(person) {
        state.activeChatPerson = person;
        $('#ew-chat-name').textContent = person.fullName;
        $('#ew-chat-role').textContent = `${person.roleDisplayName || person.role}${person.city ? ' • ' + person.city : ''}`;
        $('#ew-chat-modal').hidden = false;
        await refreshActiveChat();
    }

    async function refreshActiveChat() {
        if (!state.activeChatPerson) return;
        const msgs = await api(`/api/platform/chat/${state.activeChatPerson.id}`);
        const box = $('#ew-chat-messages');
        box.innerHTML = msgs.length ? msgs.map((m) => `
            <div class="ew-chat-msg ${m.senderId === state.user?.id ? 'mine' : ''}">
                <strong>${escapeHtml(m.senderName)}</strong>
                <div>${escapeHtml(m.messageText)}</div>
                <small>${escapeHtml((m.sentAt || '').replace('T', ' ').slice(0, 16))}</small>
            </div>
        `).join('') : '<p class="ew-app-meta">No messages yet. Say hello to start the conversation.</p>';
        box.scrollTop = box.scrollHeight;
    }

    $('#ew-chat-modal-close')?.addEventListener('click', () => { $('#ew-chat-modal').hidden = true; });
    $('#ew-chat-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const text = $('#ew-chat-input').value.trim();
        if (!text || !state.activeChatPerson) return;
        await api('/api/platform/chat', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                recipientId: state.activeChatPerson.id,
                messageText: text,
                contextType: $('#ew-chat-context-select')?.value || 'GENERAL'
            })
        });
        $('#ew-chat-input').value = '';
        await refreshActiveChat();
    });

    // ==================== NOTIFICATIONS & ANNOUNCEMENTS ====================
    function renderNotifications() {
        const unread = state.notifications.filter((n) => !n.readFlag).length;
        $('#notif-dot') && ($('#notif-dot').hidden = unread === 0);
        const list = $('#notif-list');
        if (!list) return;
        const combined = [
            ...state.announcements.map((a) => ({ id: 'ann-' + a.id, title: 'Announcement: ' + a.title, message: a.message, readFlag: true, isAnnouncement: true })),
            ...state.notifications
        ];
        list.innerHTML = combined.length ? '' : '<p class="ew-app-meta">No notifications yet.</p>';
        combined.forEach((n) => {
            const row = document.createElement('div');
            row.className = `ew-notif-item ${n.readFlag ? '' : 'unread'}`;
            row.innerHTML = `<strong>${escapeHtml(n.title)}</strong><div>${escapeHtml(n.message)}</div>`;
            if (!n.isAnnouncement && !n.readFlag) {
                row.style.cursor = 'pointer';
                row.addEventListener('click', async () => {
                    await api(`/api/module-notifications/${n.id}/read`, { method: 'POST' });
                    state.notifications = await api('/api/module-notifications');
                    renderNotifications();
                });
            }
            list.appendChild(row);
        });
    }

    $('#mark-notifs-read')?.addEventListener('click', async () => {
        const unread = state.notifications.filter((n) => !n.readFlag);
        await Promise.all(unread.map((n) => api(`/api/module-notifications/${n.id}/read`, { method: 'POST' })));
        state.notifications = await api('/api/module-notifications');
        renderNotifications();
    });

    // ==================== PLANS, CAREER & SUPPORT ====================
    function renderPlans() {
        const plans = state.subData?.availablePlans || [];
        const active = state.subData?.activeSubscription;
        const history = state.subData?.history || [];

        const bannerTitle = $('#plans-banner-title');
        const activeStatus = $('#plans-active-status');
        if (bannerTitle && active) bannerTitle.textContent = `You are on ${active.planName}`;
        if (activeStatus && active) activeStatus.textContent = `Active: ${active.planName}`;

        const renderGrid = (container) => {
            if (!container) return;
            container.innerHTML = '';
            plans.forEach((p) => {
                const isCurrent = active && active.planId === p.id && active.status === 'ACTIVE';
                const monthly = Number(p.monthlyPrice || 0);
                const taxPct = Number(p.taxPercent != null ? p.taxPercent : 18);
                const totalInclGst = Number((monthly * (1 + taxPct / 100)).toFixed(2));
                const card = document.createElement('article');
                card.className = `ew-plan-card ${isCurrent ? 'current' : ''}`;
                card.innerHTML = `
                    <span class="module-tag">${escapeHtml(p.tier)}</span>
                    <h3>${escapeHtml(p.planName)}</h3>
                    <div class="ew-plan-price">₹${monthly.toLocaleString('en-IN')} <span>/ month${monthly > 0 ? ' + GST' : ''}</span></div>
                    <ul class="ew-plan-features">${(p.features || []).map((f) => `<li>${escapeHtml(f)}</li>`).join('')}</ul>
                    <button type="button" class="ew-btn ${isCurrent ? 'ew-btn-outline' : 'ew-btn-primary'} ew-btn-sm" ${isCurrent ? 'disabled' : ''}>
                        ${isCurrent ? 'Current Plan' : (monthly > 0 ? `Pay ₹${totalInclGst.toLocaleString('en-IN')} via Razorpay` : 'Activate Plan')}
                    </button>
                `;
                const btn = card.querySelector('button');
                btn.addEventListener('click', async () => {
                    try {
                        if (totalInclGst > 0) {
                            if (!window.EWRazorpay) {
                                throw new Error('Razorpay Checkout utility is not loaded.');
                            }
                            await window.EWRazorpay.checkout({
                                amount: totalInclGst,
                                currency: 'INR',
                                receipt: `pro_sub_${p.id}`,
                                description: `${p.planName} (Monthly incl. GST)`,
                                buttonEl: btn,
                                metadata: {
                                    moduleType: 'SUBSCRIPTION',
                                    planId: p.id,
                                    billingCycle: 'MONTHLY'
                                }
                            });
                        } else {
                            await api('/api/subscriptions/subscribe', {
                                method: 'POST',
                                headers: { 'Content-Type': 'application/json' },
                                body: JSON.stringify({ planId: p.id, billingCycle: 'MONTHLY' })
                            });
                        }
                        state.subData = await api('/api/subscriptions/my');
                        renderPlans();
                        renderKpisAndUsage();
                        renderCareerTools();
                        showToast(`Switched to ${p.planName}`);
                    } catch (err) {
                        if (err && err.cancelled) return;
                        showToast(err.message);
                    }
                });
                container.appendChild(card);
            });
        };
        renderGrid($('#dashboard-plans-preview'));
        renderGrid($('#plans-full-grid'));

        const histBody = $('#plan-history-tbody');
        const histCount = $('#plan-history-count');
        if (histCount) histCount.textContent = `${history.length} records`;
        if (histBody) {
            histBody.innerHTML = history.length ? history.map((h) => `
                <tr>
                    <td><strong>${escapeHtml(h.planName)}</strong></td>
                    <td>₹${Number(h.totalPaid || 0).toLocaleString('en-IN')}</td>
                    <td>${escapeHtml(h.startDate)} → ${escapeHtml(h.endDate)}</td>
                    <td>${escapeHtml(h.invoiceNumber)}</td>
                    <td><span class="ew-badge shortlisted">${escapeHtml(h.status)}</span></td>
                </tr>
            `).join('') : '<tr><td colspan="5">No billing history yet.</td></tr>';
        }
        renderPlanComparison();
    }

    function renderPlanComparison() {
        const tbody = $('#plan-compare-tbody');
        if (!tbody) return;
        const rows = state.compareTrack === 'influencer'
            ? [
                ['Profile & Media Kit', '✓ Standard', '✓ Verified Kit', '✓ Priority Verified'],
                ['Brand Collaboration Invites', 'Unlimited', 'Unlimited', 'Priority Placement'],
                ['Showreel Uploads', '5 Clips', '20 Clips', '50 Clips']
            ]
            : [
                ['Audition Applications', '5 / mo', '25 / mo', 'Unlimited'],
                ['Showreel Uploads', '5 Videos', '20 Videos', '50 Videos'],
                ['Priority Casting Boost', '—', '✓', '✓ Top Placement']
            ];
        tbody.innerHTML = rows.map((r) => `<tr>${r.map((c) => `<td>${escapeHtml(c)}</td>`).join('')}</tr>`).join('');
    }

    function renderCareerTools() {
        const box = $('#career-plan-tools');
        if (!box) return;
        const u = state.user || {};
        const completedFields = [u.fullName, u.professionalCategory, u.city, u.phone, u.portfolioOrBio, u.profilePhotoUrl].filter(Boolean).length;
        const pct = Math.round((completedFields / 6) * 100);
        const lim = activeLimits();
        box.innerHTML = `
            <article class="ew-panel">
                <span class="module-tag">PROFILE READINESS</span>
                <h3>${pct}% Profile Complete</h3>
                <p>Casting Directors &amp; Brands see your verified profile directly from your synced record (${completedFields}/6 sections complete).</p>
                <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-goto-view="profile">Update Profile</button>
            </article>
            <article class="ew-panel">
                <span class="module-tag">PORTFOLIO STORAGE</span>
                <h3>${state.videos.length} / ${lim.videoLimit} Videos Uploaded</h3>
                <p>Active Tier: ${escapeHtml(lim.planName)}. Upload audition clips or showreels directly in My Profile.</p>
                <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-goto-view="profile">Manage Videos</button>
            </article>
            <article class="ew-panel">
                <span class="module-tag">CROSS-PORTAL INVITES</span>
                <h3>${state.auditionInvitations.length + state.eventInvitations.length + state.brandInvitations.length} Total Invites</h3>
                <p>Live invitations synced across Casting Studios, Event Organizers, and Brand Campaigns.</p>
                <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-goto-view="opportunities">Explore Opportunities</button>
            </article>
        `;
    }

    function renderComplaints() {
        const list = $('#complaints-list');
        const badge = $('#support-nav-badge');
        const countLabel = $('#complaints-count-label');
        const openCount = state.complaints.filter((c) => String(c.status || '').toUpperCase() !== 'RESOLVED').length;
        if (badge) badge.textContent = String(openCount);
        if (countLabel) countLabel.textContent = `${state.complaints.length} tickets`;
        if (!list) return;
        list.innerHTML = state.complaints.length ? state.complaints.map((c) => `
            <article class="ew-app-card">
                <div class="ew-app-info">
                    <h3>${escapeHtml(c.subject)}</h3>
                    <div class="ew-app-meta">Submitted ${escapeHtml((c.createdAt || '').replace('T', ' ').slice(0, 16))}</div>
                    <p class="ew-app-note">${escapeHtml(c.description || '')}</p>
                    ${c.adminResponse ? `<div class="ew-app-meta">Admin Response: ${escapeHtml(c.adminResponse)}</div>` : ''}
                </div>
                <span class="ew-badge ${c.status === 'RESOLVED' ? 'shortlisted' : 'audition'}">${escapeHtml(c.status)}</span>
            </article>
        `).join('') : '<div class="ew-panel"><p>No support tickets submitted yet.</p></div>';
    }

    $('#complaint-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const cat = $('#complaint-category').value;
        const pri = $('#complaint-priority').value;
        const subj = $('#complaint-subject').value.trim();
        const desc = $('#complaint-description').value.trim();
        await api('/api/platform/support', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ subject: `[${cat} · ${pri}] ${subj}`, description: desc })
        });
        e.target.reset();
        state.complaints = await api('/api/platform/support');
        renderComplaints();
        showToast('Support ticket submitted to Super Admin');
    });

    ['setting-email-alerts', 'setting-audition-reminders', 'setting-public-profile'].forEach((id) => {
        document.getElementById(id)?.addEventListener('change', async () => {
            try {
                state.user = await api('/api/professional/settings', {
                    method: 'PUT',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        emailAlerts: Boolean($('#setting-email-alerts')?.checked),
                        auditionReminders: Boolean($('#setting-audition-reminders')?.checked),
                        publicProfile: Boolean($('#setting-public-profile')?.checked)
                    })
                });
                showToast('Preferences saved');
            } catch (err) {
                showToast(err.message);
            }
        });
    });

    // ==================== INITIAL DATA HYDRATION ====================
    async function loadOverview() {
        state.overview = await api('/api/professional/overview');
        renderKpisAndUsage();
    }

    async function loadApplications() {
        state.applications = await api('/api/workflow/professional/applications');
        renderApplicationsLists();
    }

    function renderCastingStudiosShowcase(forceRefresh = false) {
        if (!window.EWCastingShowcase) return;
        const appliedIds = new Set(state.applications.map((a) => String(a.backendProjectId)));
        const sharedOpts = {
            allowApply: true,
            appliedProjectIds: appliedIds,
            forceRefresh,
            onApplied: async () => {
                await Promise.all([loadApplications(), loadOverview()]);
                renderOpportunities();
                renderOverviewOpportunities();
                showToast('Application submitted to casting studio');
            }
        };
        const ovBox = $('#overview-casting-studios');
        if (ovBox) {
            window.EWCastingShowcase.renderStudiosGrid(ovBox, { ...sharedOpts, limit: 4 });
        }
        const fullBox = $('#casting-studios-list');
        if (fullBox) {
            window.EWCastingShowcase.renderStudiosGrid(fullBox, {
                ...sharedOpts,
                forceRefresh: false,
                searchQuery: $('#studios-search')?.value || ''
            });
        }
    }

    $('#studios-refresh-btn')?.addEventListener('click', async () => {
        await refreshLiveWorkflow();
        showToast('Studios & movies refreshed');
    });
    $('#studios-search')?.addEventListener('input', () => renderCastingStudiosShowcase(false));

    async function refreshLiveWorkflow() {
        const [ov, opps, apps, auds, evs, brs] = await Promise.all([
            api('/api/professional/overview'),
            api('/api/workflow/opportunities').catch(() => state.opportunities || []),
            api('/api/workflow/professional/applications').catch(() => state.applications || []),
            api('/api/professional/audition-invitations').catch(() => state.auditionInvitations || []),
            api('/api/professional/event-invitations').catch(() => state.eventInvitations || []),
            api('/api/professional/brand-invitations').catch(() => state.brandInvitations || [])
        ]);
        state.overview = ov;
        state.opportunities = opps;
        state.applications = apps;
        state.auditionInvitations = auds;
        state.eventInvitations = evs;
        state.brandInvitations = brs;
        renderKpisAndUsage();
        renderOverviewOpportunities();
        renderOpportunities();
        renderCastingStudiosShowcase(true);
        renderApplicationsLists();
        updateInvitationBadges();
        renderAuditionInvitations();
        renderEventInvitations();
        renderBrandInvitations();
    }

    async function loadAllData() {
        const [ov, opps, apps, auds, evs, brs, wish, dir, vids, avail, notifs, anns, tix, subs] = await Promise.all([
            api('/api/professional/overview'),
            api('/api/workflow/opportunities').catch(() => []),
            api('/api/workflow/professional/applications').catch(() => []),
            api('/api/professional/audition-invitations').catch(() => []),
            api('/api/professional/event-invitations').catch(() => []),
            api('/api/professional/brand-invitations').catch(() => []),
            api('/api/platform/wishlist').catch(() => []),
            api('/api/platform/directory').catch(() => []),
            api('/api/professional/videos').catch(() => []),
            api('/api/professional/availability').catch(() => []),
            api('/api/module-notifications').catch(() => []),
            api('/api/platform/announcements').catch(() => []),
            api('/api/platform/support').catch(() => []),
            api('/api/subscriptions/my').catch(() => ({}))
        ]);

        state.overview = ov;
        if (ov.profile) state.user = ov.profile;
        state.opportunities = opps;
        state.applications = apps;
        state.auditionInvitations = auds;
        state.eventInvitations = evs;
        state.brandInvitations = brs;
        state.wishlist = wish;
        state.directory = dir;
        state.videos = vids;
        state.availabilityDates = avail;
        state.notifications = notifs;
        state.announcements = anns;
        state.complaints = tix;
        state.subData = subs;

        syncProfileToUi();
        renderPlans();
        renderKpisAndUsage();
        renderApplicationsLists();
        renderOverviewOpportunities();
        renderOpportunities();
        renderCastingStudiosShowcase(true);
        updateInvitationBadges();
        renderAuditionInvitations();
        renderEventInvitations();
        renderBrandInvitations();
        renderWishlist();
        renderDirectoryAndNetwork();
        renderAvailabilityCalendar();
        renderVideos();
        renderNotifications();
        renderComplaints();
        renderCareerTools();
    }

    if (window.EWAuth) {
        window.EWAuth.getReadySession().then((user) => {
            if (user) {
                state.user = user;
                loadAllData().catch((err) => showToast(err.message));
            }
        });
    } else {
        loadAllData().catch((err) => showToast(err.message));
    }
})();
