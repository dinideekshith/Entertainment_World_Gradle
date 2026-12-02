(() => {
    const LOGIN_URL = '/investor-login.html';
    const STAGES = [
        { key: 'INTEREST_EXPRESSED', label: '1. Interest Expressed' },
        { key: 'DUE_DILIGENCE', label: '2. Due Diligence' },
        { key: 'TERM_SHEET', label: '3. Term Sheet' },
        { key: 'COMMITTED', label: '4. Committed' }
    ];

    const state = {
        activeView: 'requests',
        kpis: { directRequestsReceived: 0, openProjectsAvailable: 0, activeDeals: 0, totalCommittedCapital: 0 },
        profile: null,
        requests: [],
        marketplace: [],
        deals: [],
        notifications: [],
        openDealThreads: {}
    };

    const $ = (s) => document.querySelector(s);
    const esc = (v) => String(v ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    const inr = (v) => '₹' + Number(v || 0).toLocaleString('en-IN');

    function showToast(msg) {
        const el = document.getElementById('ew-toast');
        if (!el) return;
        el.textContent = msg;
        el.hidden = false;
        clearTimeout(showToast._t);
        showToast._t = setTimeout(() => { el.hidden = true; }, 3200);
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

    function openModal(title, html) {
        $('#inv-modal-title').textContent = title;
        $('#inv-modal-body').innerHTML = html;
        $('#inv-modal-backdrop').hidden = false;
    }
    function closeModal() { $('#inv-modal-backdrop').hidden = true; }
    $('#inv-modal-close')?.addEventListener('click', closeModal);
    $('#inv-modal-backdrop')?.addEventListener('click', (e) => { if (e.target.id === 'inv-modal-backdrop') closeModal(); });

    function switchView(viewId) {
        state.activeView = viewId;
        document.querySelectorAll('.ew-view').forEach((v) => v.classList.toggle('active', v.dataset.viewPanel === viewId));
        document.querySelectorAll('.ew-nav-item').forEach((n) => n.classList.toggle('active', n.dataset.view === viewId));
        $('#ew-sidebar')?.classList.remove('open');
        $('#ew-sidebar-backdrop')?.classList.remove('open');
    }

    document.querySelectorAll('[data-view]').forEach((b) => b.addEventListener('click', () => switchView(b.dataset.view)));
    document.querySelectorAll('[data-goto-view]').forEach((b) => b.addEventListener('click', () => {
        if ($('#user-menu-popover')) $('#user-menu-popover').hidden = true;
        if ($('#notif-popover')) $('#notif-popover').hidden = true;
        switchView(b.dataset.gotoView);
    }));
    $('#ew-menu-toggle')?.addEventListener('click', () => {
        $('#ew-sidebar')?.classList.toggle('open');
        $('#ew-sidebar-backdrop')?.classList.toggle('open');
    });
    $('#ew-sidebar-backdrop')?.addEventListener('click', () => {
        $('#ew-sidebar')?.classList.remove('open');
        $('#ew-sidebar-backdrop')?.classList.remove('open');
    });
    $('#notif-btn')?.addEventListener('click', (e) => {
        e.stopPropagation();
        if ($('#user-menu-popover')) $('#user-menu-popover').hidden = true;
        if ($('#notif-popover')) $('#notif-popover').hidden = !$('#notif-popover').hidden;
    });
    $('#user-menu-btn')?.addEventListener('click', (e) => {
        e.stopPropagation();
        if ($('#notif-popover')) $('#notif-popover').hidden = true;
        if ($('#user-menu-popover')) $('#user-menu-popover').hidden = !$('#user-menu-popover').hidden;
    });
    document.addEventListener('click', () => {
        if ($('#notif-popover')) $('#notif-popover').hidden = true;
        if ($('#user-menu-popover')) $('#user-menu-popover').hidden = true;
    });

    const doSignOut = async () => {
        if (window.EWAuth?.signOut) return window.EWAuth.signOut();
        try { await fetch('/api/auth/logout', { method: 'POST', credentials: 'same-origin' }); } catch (_) {}
        window.location.href = LOGIN_URL;
    };
    $('#signout-btn')?.addEventListener('click', doSignOut);
    $('#topbar-signout-btn')?.addEventListener('click', doSignOut);

    function renderProfileAndHero() {
        const p = state.profile;
        if (!p) return;
        const display = p.firmName ? `${p.investorName} (${p.firmName})` : p.investorName;
        const initials = (p.investorName || 'IN').trim().split(/\s+/).slice(0, 2).map((w) => w[0]?.toUpperCase() || '').join('') || 'IN';
        $('#topbar-avatar-fallback').textContent = initials;
        $('#hero-avatar-fallback').textContent = initials;
        $('#topbar-user-name').textContent = p.investorName || 'Investor';
        $('#user-name').textContent = display;
        $('#user-email').textContent = p.email || '';
        $('#hero-investor-name').textContent = display;
        $('#side-model-pill').textContent = `${p.investmentModel || 'Equity'} Investor`;

        const badge = $('#hero-verified-badge');
        if (badge) {
            badge.className = p.verified ? 'ew-badge-verified' : 'ew-badge-unverified';
            badge.textContent = p.verified ? '✓ Verified Investor' : 'Pending KYC Verification';
        }
        $('#hero-investor-meta').textContent = `Ticket Range: ${inr(p.minTicketSize)} – ${p.maxTicketSize > 0 ? inr(p.maxTicketSize) : 'Flexible'} • Preferred Genres: ${p.preferredGenres || 'All Genres'}`;

        $('#ip-name').value = p.investorName || '';
        $('#ip-firm').value = p.firmName || '';
        $('#ip-min-ticket').value = p.minTicketSize ?? 0;
        $('#ip-max-ticket').value = p.maxTicketSize ?? 0;
        $('#ip-model').value = p.investmentModel || 'Equity';
        $('#ip-city').value = p.city || '';
        $('#ip-genres-text').value = p.preferredGenres || '';
        $('#ip-website').value = p.websiteUrl || '';
        $('#ip-bio').value = p.bio || '';

        const chosen = new Set((p.preferredGenresList || []).map((g) => g.toLowerCase()));
        document.querySelectorAll('#ip-genre-chips input[type="checkbox"]').forEach((cb) => {
            cb.checked = chosen.has(cb.value.toLowerCase());
        });
    }

    function renderKpis() {
        const k = state.kpis || {};
        $('#investor-kpi-strip').innerHTML = [
            { label: 'Direct Requests Received', val: k.directRequestsReceived || 0, view: 'requests' },
            { label: 'Open Projects Available', val: k.openProjectsAvailable || 0, view: 'marketplace' },
            { label: 'Active Deals', val: k.activeDeals || 0, view: 'deals' },
            { label: 'Total Committed Capital', val: inr(k.totalCommittedCapital || 0), view: 'deals' }
        ].map((item) => `
            <article class="ew-stat-card" style="cursor:pointer;" data-kpi-jump="${item.view}">
                <span class="ew-stat-label">${esc(item.label)}</span>
                <strong class="ew-stat-value">${esc(item.val)}</strong>
            </article>`).join('');
        document.querySelectorAll('[data-kpi-jump]').forEach((el) => el.addEventListener('click', () => switchView(el.dataset.kpiJump)));

        $('#badge-requests').textContent = state.requests.filter((r) => r.status === 'PENDING').length;
        $('#badge-marketplace').textContent = state.marketplace.length;
        $('#badge-deals').textContent = state.deals.length;
    }

    function renderNotifications() {
        const unread = state.notifications.filter((n) => !n.readFlag).length;
        $('#notif-dot').style.display = unread > 0 ? 'block' : 'none';
        $('#notif-list').innerHTML = state.notifications.slice(0, 10).map((n) => `
            <div class="ew-notif-item" style="background:${n.readFlag ? '#fff' : '#fff5f7'};cursor:pointer;" data-notif-read="${n.id}">
                <strong>${esc(n.title)}</strong>
                <div class="ew-meta-note">${esc(n.message)}</div>
            </div>`).join('') || '<p class="ew-meta-note" style="padding:10px;">No notifications yet.</p>';
    }

    function renderRequests() {
        const el = $('#inv-requests-list');
        if (!state.requests.length) {
            el.innerHTML = '<article class="ew-panel"><p class="ew-meta-note">No direct investment requests yet. Casting Studios can discover and pitch you from your Investor Profile, or explore open projects in the Live Project Marketplace.</p></article>';
            return;
        }
        el.innerHTML = state.requests.map((r) => `
            <article class="ew-panel">
                <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                    <div>
                        <span class="ew-verified-pill">${esc(r.status)}</span>
                        <h3 style="margin-top:6px;">${esc(r.projectTitle)}</h3>
                        <p class="ew-meta-note">${esc(r.companyName)} ${r.companyVerified ? '✓ Verified Studio' : ''} • ${esc(r.companyCity || '')}</p>
                    </div>
                    <strong style="color:#be123c;font-size:1.05rem;">Ask: ${inr(r.askAmount)}</strong>
                </div>
                <p style="font-size:13px;margin:8px 0;"><strong>Logline:</strong> ${esc(r.logline || '—')}</p>
                <p style="font-size:13px;margin:4px 0;"><strong>Proposed Terms:</strong> ${esc(r.proposedTerms || 'Negotiable')} • <strong>Stage:</strong> ${esc(r.productionStage || '—')}</p>
                ${r.pitchMessage ? `<p style="font-size:13px;margin:6px 0;background:#faf8f5;padding:8px;border-radius:8px;">${esc(r.pitchMessage)}</p>` : ''}
                ${r.investorResponseNote ? `<p class="ew-meta-note"><strong>Your Response Note:</strong> ${esc(r.investorResponseNote)}</p>` : ''}
                <div class="ew-card-actions" style="margin-top:10px;">
                    ${r.status === 'PENDING' || r.status === 'MORE_INFO_REQUESTED' ? `
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-req-act="ACCEPT" data-id="${r.requestId}">Accept &amp; Open Deal Room</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-req-act="REQUEST_INFO" data-id="${r.requestId}">Request More Info</button>
                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm" data-req-act="DECLINE" data-id="${r.requestId}">Decline</button>
                    ` : ''}
                    ${r.pitchDeckUrl ? `<a href="${esc(r.pitchDeckUrl)}" target="_blank" rel="noopener noreferrer" class="ew-btn ew-btn-outline ew-btn-sm">Pitch Deck ↗</a>` : ''}
                </div>
            </article>`).join('');
    }

    function renderMarketplace(items = state.marketplace) {
        const el = $('#inv-marketplace-grid');
        if (!items.length) {
            el.innerHTML = '<article class="ew-panel"><p class="ew-meta-note">No funding-open projects available matching your current filters.</p></article>';
            return;
        }
        el.innerHTML = items.map((p) => {
            const pct = Math.max(0, Math.min(100, Number(p.fundingProgressPct || 0)));
            return `
                <article class="ew-panel">
                    <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                        <div>
                            <span class="ew-verified-pill">${esc(p.productionStage || 'Active')}</span>
                            <h3 style="margin-top:6px;">${esc(p.projectTitle)}</h3>
                            <p class="ew-meta-note">${esc(p.companyName)} ${p.companyVerified ? '✓' : ''} • ${esc(p.projectType)} (${esc(p.projectLanguage || 'Multi')})</p>
                        </div>
                        <strong>${pct}% Funded</strong>
                    </div>
                    <div class="ew-progress-bar"><div class="ew-progress-fill" style="width:${pct}%;"></div></div>
                    <p class="ew-meta-note">Raised <strong>${inr(p.amountRaised)}</strong> of Goal <strong>${inr(p.fundingGoal)}</strong>${p.totalEstimatedBudget ? ` • Total Budget: <strong>${inr(p.totalEstimatedBudget)}</strong>` : ''}</p>
                    <p style="font-size:13px;margin:8px 0;">${esc(p.logline || p.investmentProposal || '')}</p>
                    ${p.investmentPurpose ? `<p class="ew-meta-note"><strong>Purpose:</strong> ${esc(p.investmentPurpose)} ${p.fundingDeadline ? '• <strong>Deadline:</strong> ' + esc(p.fundingDeadline) : ''}</p>` : ''}
                    <p class="ew-meta-note"><strong>Terms:</strong> ${esc(p.equityOrRevShareTerms || 'Negotiable')} ${p.expectedTimeline ? '• <strong>Timeline:</strong> ' + esc(p.expectedTimeline) : ''}</p>
                    ${Array.isArray(p.budgetBreakdown) && p.budgetBreakdown.length ? `
                        <details style="margin:6px 0;font-size:12px;">
                            <summary style="cursor:pointer;font-weight:700;">Budget Breakdown (${p.budgetBreakdown.length} departments)</summary>
                            <div style="margin-top:6px;display:grid;gap:4px;">
                                ${p.budgetBreakdown.map(b => `<div>${esc(b.category)}: Planned ${inr(b.plannedAmount)} / Spent ${inr(b.actualSpent)}</div>`).join('')}
                            </div>
                        </details>` : ''}
                    <div class="ew-card-actions" style="margin-top:10px;">
                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-express-proj="${p.projectId}">Express Interest / Commit Funds</button>
                        ${p.pitchDeckUrl ? `<a href="${esc(p.pitchDeckUrl)}" target="_blank" rel="noopener noreferrer" class="ew-btn ew-btn-outline ew-btn-sm">Pitch Deck ↗</a>` : ''}
                    </div>
                </article>`;
        }).join('');
    }

    async function loadDealThread(dealId) {
        const msgs = await api(`/api/investor/deals/${dealId}/messages`);
        state.openDealThreads[dealId] = msgs;
        const container = document.getElementById(`deal-thread-${dealId}`);
        if (container) {
            container.innerHTML = msgs.length ? msgs.map((m) => `
                <div class="ew-thread-msg">
                    <div style="display:flex;justify-content:space-between;">
                        <strong>${esc(m.senderName)} <small style="color:#be123c;">(${esc(m.senderRoleLabel)})</small></strong>
                        <small class="ew-meta-note">${esc(String(m.createdAt || '').replace('T', ' ').slice(0, 16))}</small>
                    </div>
                    <div style="margin-top:4px;">${esc(m.messageText)}</div>
                </div>`).join('') : '<p class="ew-meta-note">No messages in this Deal Room yet. Start the discussion below.</p>';
            container.scrollTop = container.scrollHeight;
        }
    }

    function renderDeals() {
        const el = $('#inv-deals-grid');
        if (!state.deals.length) {
            el.innerHTML = '<article class="ew-panel"><p class="ew-meta-note">No active deals yet. Accept a pitch from your Direct Requests Inbox or express interest in a project in the Live Project Marketplace.</p></article>';
            return;
        }
        el.innerHTML = state.deals.map((d) => {
            const curIdx = STAGES.findIndex((s) => s.key === d.dealStage);
            return `
                <article class="ew-panel">
                    <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:10px;align-items:center;">
                        <div>
                            <span class="ew-verified-pill">${esc(d.dealCode)}</span>
                            <h3 style="margin-top:6px;">${esc(d.projectTitle)} — ${esc(d.companyName)}</h3>
                            <p class="ew-meta-note">Goal: ${inr(d.fundingGoal)} • Studio Raised: ${inr(d.amountRaised)} • Your Commitment: <strong>${inr(d.committedAmount)}</strong></p>
                        </div>
                        <div style="display:flex;gap:8px;align-items:center;">
                            <input type="number" min="0" id="commit-amt-${d.dealId}" class="ew-input" style="max-width:150px;" value="${Number(d.committedAmount || 0)}" placeholder="Commit Amount">
                            <button type="button" class="ew-btn ew-btn-primary ew-btn-sm" data-commit-deal="${d.dealId}">Commit Funds</button>
                        </div>
                    </div>
                    <div class="ew-stage-track">
                        ${STAGES.map((st, idx) => `
                            <button type="button" class="ew-stage-step ${idx === curIdx ? 'active' : (idx < curIdx ? 'done' : '')}"
                                data-stage-deal="${d.dealId}" data-stage-val="${st.key}">${esc(st.label)}</button>`).join('')}
                    </div>
                    <p class="ew-meta-note"><strong>Agreed Terms:</strong> ${esc(d.agreedTerms || 'Under discussion')}</p>
                    <div class="ew-deal-thread" id="deal-thread-${d.dealId}"><p class="ew-meta-note">Loading Deal Room thread...</p></div>
                    <form class="deal-msg-form" data-deal-id="${d.dealId}" style="display:flex;gap:8px;">
                        <input type="text" class="ew-input" id="deal-msg-inp-${d.dealId}" required placeholder="Write a message or due-diligence note to ${esc(d.companyName)}...">
                        <button type="submit" class="ew-btn ew-btn-primary ew-btn-sm">Send Note</button>
                    </form>
                </article>`;
        }).join('');

        state.deals.forEach((d) => loadDealThread(d.dealId).catch(() => {}));
    }

    async function refreshDashboard() {
        const data = await api('/api/investor/dashboard');
        state.kpis = data.kpis || {};
        state.profile = data.profile;
        state.requests = data.requests || [];
        state.marketplace = data.marketplace || [];
        state.deals = data.deals || [];
        state.notifications = data.notifications || [];
        renderProfileAndHero();
        renderKpis();
        renderNotifications();
        renderRequests();
        renderMarketplace();
        renderDeals();
    }

    document.addEventListener('click', async (e) => {
        const reqBtn = e.target.closest('[data-req-act]');
        if (reqBtn) {
            const action = reqBtn.dataset.reqAct;
            const id = reqBtn.dataset.id;
            const note = action === 'ACCEPT'
                ? (prompt('Optional welcome note for the Deal Room:', 'Interested in reviewing financial breakdown & deck.') ?? '')
                : prompt(`Add a note for ${action === 'REQUEST_INFO' ? 'requesting more details' : 'declining'}:`, '');
            if (note === null && action !== 'ACCEPT') return;
            try {
                await api(`/api/investor/requests/${id}/respond`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ action, note: note || '' })
                });
                showToast(action === 'ACCEPT' ? 'Pitch accepted & Deal Room opened!' : 'Response sent to Casting Company.');
                await refreshDashboard();
                if (action === 'ACCEPT') switchView('deals');
            } catch (err) { showToast(err.message); }
            return;
        }

        const expBtn = e.target.closest('[data-express-proj]');
        if (expBtn) {
            const pid = Number(expBtn.dataset.expressProj);
            const proj = state.marketplace.find((x) => Number(x.projectId) === pid);
            if (!proj) return;
            openModal(`Invest in ${proj.projectTitle}`, `
                <form id="mp-commit-form" class="ew-form-grid">
                    <div class="ew-field full">
                        <p class="ew-meta-note">Studio: <strong>${esc(proj.companyName)}</strong> • Goal: ${inr(proj.fundingGoal)} • Terms: ${esc(proj.equityOrRevShareTerms || 'Negotiable')}</p>
                    </div>
                    <div class="ew-field">
                        <label>Action</label>
                        <select id="mc-mode" class="ew-select">
                            <option value="interest">Express Interest &amp; Open Deal Room</option>
                            <option value="commit">Commit Funds Immediately</option>
                        </select>
                    </div>
                    <div class="ew-field">
                        <label>Amount (INR)</label>
                        <input id="mc-amount" type="number" min="0" class="ew-input" placeholder="e.g. 500000">
                    </div>
                    <div class="ew-field full">
                        <label>Proposed / Agreed Terms</label>
                        <input id="mc-terms" class="ew-input" value="${esc(proj.equityOrRevShareTerms || '')}">
                    </div>
                    <div class="ew-field full">
                        <label>Message to Studio</label>
                        <textarea id="mc-notes" class="ew-textarea" rows="3" placeholder="Share investment questions or tranche details..."></textarea>
                    </div>
                    <div class="ew-field full" style="flex-direction:row;justify-content:flex-end;">
                        <button type="submit" class="ew-btn ew-btn-primary">Confirm Submission</button>
                    </div>
                </form>`);
            document.getElementById('mp-commit-form')?.addEventListener('submit', async (ev) => {
                ev.preventDefault();
                const commit = document.getElementById('mc-mode').value === 'commit';
                const amt = Number(document.getElementById('mc-amount').value || 0);
                const terms = document.getElementById('mc-terms').value;
                const notes = document.getElementById('mc-notes').value;
                const submitBtn = ev.target.querySelector('button[type="submit"]');
                try {
                    if (commit) {
                        if (amt <= 0) {
                            throw new Error('Enter a positive INR amount to commit funds via Razorpay.');
                        }
                        if (!window.EWRazorpay) {
                            throw new Error('Razorpay Checkout utility is not loaded.');
                        }
                        await window.EWRazorpay.checkout({
                            amount: amt,
                            currency: 'INR',
                            receipt: `inv_proj_${pid}`,
                            description: `Capital Commitment: ${proj.projectTitle}`,
                            buttonEl: submitBtn,
                            metadata: {
                                moduleType: 'INVESTOR_COMMITMENT',
                                projectId: pid,
                                agreedTerms: terms,
                                notes
                            }
                        });
                        showToast('Razorpay escrow verified & funds committed live!');
                    } else {
                        await api(`/api/investor/marketplace/${pid}/express-interest`, {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({
                                commitFunds: false,
                                committedAmount: 0,
                                agreedTerms: terms,
                                notes
                            })
                        });
                        showToast('Interest expressed & Deal Room opened!');
                    }
                    closeModal();
                    await refreshDashboard();
                    switchView('deals');
                } catch (err) {
                    if (err && err.cancelled) return;
                    showToast(err.message);
                }
            });
            return;
        }

        const stageBtn = e.target.closest('[data-stage-deal]');
        if (stageBtn) {
            const dealId = stageBtn.dataset.stageDeal;
            const stage = stageBtn.dataset.stageVal;
            const amtEl = document.getElementById(`commit-amt-${dealId}`);
            try {
                await api(`/api/investor/deals/${dealId}/stage`, {
                    method: 'PATCH',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        dealStage: stage,
                        committedAmount: amtEl ? Number(amtEl.value || 0) : undefined
                    })
                });
                showToast(`Deal moved to ${stage.replace('_', ' ')}`);
                await refreshDashboard();
            } catch (err) { showToast(err.message); }
            return;
        }

        const commitBtn = e.target.closest('[data-commit-deal]');
        if (commitBtn) {
            const dealId = Number(commitBtn.dataset.commitDeal);
            const amt = Number(document.getElementById(`commit-amt-${dealId}`)?.value || 0);
            if (amt <= 0) {
                showToast('Enter a positive INR amount to commit funds via Razorpay.');
                return;
            }
            try {
                if (!window.EWRazorpay) {
                    throw new Error('Razorpay Checkout utility is not loaded.');
                }
                const deal = state.deals.find((d) => Number(d.dealId) === dealId);
                await window.EWRazorpay.checkout({
                    amount: amt,
                    currency: 'INR',
                    receipt: `inv_deal_${dealId}`,
                    description: `Deal Room Funding: ${(deal && deal.projectTitle) || 'Production Deal'}`,
                    buttonEl: commitBtn,
                    metadata: {
                        moduleType: 'INVESTOR_COMMITMENT',
                        dealId
                    }
                });
                showToast(`Committed ${inr(amt)} via verified Razorpay transaction!`);
                await refreshDashboard();
            } catch (err) {
                if (err && err.cancelled) return;
                showToast(err.message);
            }
            return;
        }

        const notifItem = e.target.closest('[data-notif-read]');
        if (notifItem) {
            await api(`/api/investor/notifications/${notifItem.dataset.notifRead}/read`, { method: 'POST' });
            await refreshDashboard();
        }
    });

    document.addEventListener('submit', async (e) => {
        const msgForm = e.target.closest('.deal-msg-form');
        if (msgForm) {
            e.preventDefault();
            const dealId = msgForm.dataset.dealId;
            const inp = document.getElementById(`deal-msg-inp-${dealId}`);
            const text = inp?.value.trim();
            if (!text) return;
            try {
                await api(`/api/investor/deals/${dealId}/messages`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ messageText: text })
                });
                inp.value = '';
                await loadDealThread(dealId);
            } catch (err) { showToast(err.message); }
        }
    });

    $('#ip-genre-chips')?.addEventListener('change', () => {
        const checked = Array.from(document.querySelectorAll('#ip-genre-chips input:checked')).map((c) => c.value);
        $('#ip-genres-text').value = checked.join(', ');
    });

    $('#investor-profile-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            await api('/api/investor/profile', {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    investorName: $('#ip-name').value.trim(),
                    firmName: $('#ip-firm').value.trim(),
                    minTicketSize: $('#ip-min-ticket').value || 0,
                    maxTicketSize: $('#ip-max-ticket').value || 0,
                    investmentModel: $('#ip-model').value,
                    city: $('#ip-city').value.trim(),
                    preferredGenres: $('#ip-genres-text').value.trim(),
                    websiteUrl: $('#ip-website').value.trim(),
                    bio: $('#ip-bio').value.trim()
                })
            });
            showToast('Investor profile updated.');
            await refreshDashboard();
        } catch (err) { showToast(err.message); }
    });

    $('#mp-filter-btn')?.addEventListener('click', async () => {
        const p = new URLSearchParams();
        if ($('#mp-search').value.trim()) p.set('q', $('#mp-search').value.trim());
        if ($('#mp-genre').value.trim()) p.set('genre', $('#mp-genre').value.trim());
        if ($('#mp-stage').value) p.set('productionStage', $('#mp-stage').value);
        if ($('#mp-min-ticket').value) p.set('minTicket', $('#mp-min-ticket').value);
        if ($('#mp-max-ticket').value) p.set('maxTicket', $('#mp-max-ticket').value);
        const filtered = await api(`/api/investor/marketplace?${p.toString()}`);
        renderMarketplace(filtered);
    });

    $('#mark-notifs-read')?.addEventListener('click', async () => {
        await api('/api/investor/notifications/read-all', { method: 'POST' });
        await refreshDashboard();
    });
    $('#inv-refresh-btn')?.addEventListener('click', refreshDashboard);

    (async () => {
        if (window.EWAuth?.getReadySession) {
            const sess = await window.EWAuth.getReadySession();
            if (!sess) return;
        }
        try { await refreshDashboard(); } catch (err) { showToast(err.message); }
        setInterval(() => {
            if (document.visibilityState === 'visible') {
                const activeEl = document.activeElement;
                const isTyping = activeEl && (activeEl.tagName === 'INPUT' || activeEl.tagName === 'TEXTAREA' || activeEl.tagName === 'SELECT');
                if (!isTyping && $('#inv-modal-backdrop')?.hidden !== false) {
                    refreshDashboard().catch(() => {});
                }
            }
        }, 20000);
    })();
})();
