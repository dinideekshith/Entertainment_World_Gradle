(function () {
    'use strict';

    const esc = (v) => String(v == null ? '' : v)
        .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;').replace(/'/g, '&#39;');

    async function api(url, opts) {
        const res = await fetch(url, Object.assign({
            credentials: 'same-origin',
            headers: { 'Content-Type': 'application/json' }
        }, opts || {}));
        const text = await res.text();
        let data = null;
        try { data = text ? JSON.parse(text) : null; } catch (_) { data = text; }
        if (!res.ok) {
            const msg = (data && (data.message || data.error)) || ('Request failed (' + res.status + ')');
            throw new Error(msg);
        }
        return data;
    }

    function showToast(msg, isErr) {
        const banner = document.getElementById('org-banner');
        if (!banner) return;
        banner.textContent = msg;
        banner.className = 'status-banner ' + (isErr ? 'error' : 'success');
        banner.hidden = false;
        setTimeout(() => { banner.hidden = true; }, 4500);
    }

    function ensureContainers() {
        const bookingsSection = document.getElementById('view-prof-bookings');
        if (!bookingsSection || document.getElementById('org-phase6-opp-panel')) return;

        const oppCard = document.createElement('div');
        oppCard.id = 'org-phase6-opp-panel';
        oppCard.className = 'panel-card';
        oppCard.innerHTML = `
            <div class="panel-header">
                <div>
                    <h2>Publish Event Opportunity for Professionals</h2>
                    <span class="brand-subtitle">Open roles to Actors, Singers, Dancers, Musicians, Anchors, Photographers &amp; Crew</span>
                </div>
                <button type="button" id="org-p6-refresh-btn" class="btn-sm btn-secondary">Refresh All</button>
            </div>
            <form id="org-p6-opp-form" class="form-grid" style="margin-bottom:1rem;">
                <div class="field-group"><label for="p6-opp-event">Event *</label><select id="p6-opp-event" required></select></div>
                <div class="field-group"><label for="p6-opp-title">Role / Opportunity Title *</label><input type="text" id="p6-opp-title" placeholder="e.g., Lead Anchor / Live Singer" required></div>
                <div class="field-group"><label for="p6-opp-cat">Category *</label><select id="p6-opp-cat" required>
                    <option>Actor</option><option>Anchor</option><option>Singer</option><option>Musician</option>
                    <option>Dancer</option><option>DJ</option><option>Photographer</option><option>Videographer</option>
                    <option>Makeup Artist</option><option>Influencer</option><option>Director</option>
                </select></div>
                <div class="field-group"><label for="p6-opp-skills">Required Skills</label><input type="text" id="p6-opp-skills" placeholder="Stage hosting, bilingual, live vocals"></div>
                <div class="field-group"><label for="p6-opp-city">City</label><input type="text" id="p6-opp-city" placeholder="Hyderabad"></div>
                <div class="field-group"><label for="p6-opp-bmin">Min Budget (₹)</label><input type="number" id="p6-opp-bmin" min="0" value="15000"></div>
                <div class="field-group"><label for="p6-opp-bmax">Max Budget (₹)</label><input type="number" id="p6-opp-bmax" min="0" value="40000"></div>
                <div class="field-group"><label for="p6-opp-deadline">Application Deadline</label><input type="date" id="p6-opp-deadline"></div>
                <div class="field-group" style="grid-column:1/-1;"><label for="p6-opp-desc">Description</label><input type="text" id="p6-opp-desc" placeholder="Call time, dress code, deliverables..."></div>
                <div style="display:flex;align-items:flex-end;"><button type="submit" class="btn-sm btn-primary">Publish Opportunity</button></div>
            </form>
            <div class="table-wrap">
                <table class="data-table">
                    <thead><tr><th>Code</th><th>Event</th><th>Title</th><th>Category</th><th>Budget</th><th>Apps</th><th>Status</th><th>Action</th></tr></thead>
                    <tbody id="org-p6-opp-tbody"></tbody>
                </table>
            </div>
        `;
        bookingsSection.appendChild(oppCard);

        const appsCard = document.createElement('div');
        appsCard.id = 'org-phase6-apps-panel';
        appsCard.className = 'panel-card';
        appsCard.innerHTML = `
            <div class="panel-header">
                <h2>Professional Applications to Event Opportunities</h2>
                <span class="brand-subtitle">Shortlist, Select (auto-creates confirmed booking &amp; budget item), or Reject</span>
            </div>
            <div class="table-wrap">
                <table class="data-table">
                    <thead><tr><th>Code</th><th>Opportunity</th><th>Professional</th><th>Category</th><th>Proposed Fee</th><th>Status</th><th>Actions</th></tr></thead>
                    <tbody id="org-p6-apps-tbody"></tbody>
                </table>
            </div>
        `;
        bookingsSection.appendChild(appsCard);

        const lifecycleCard = document.createElement('div');
        lifecycleCard.id = 'org-phase6-lifecycle-panel';
        lifecycleCard.className = 'panel-card';
        lifecycleCard.innerHTML = `
            <div class="panel-header">
                <h2>Booking Contracts &amp; Lifecycle Actions</h2>
                <span class="brand-subtitle">Accept counteroffers, issue Event Contracts + Payment Records, or complete/cancel bookings</span>
            </div>
            <div class="table-wrap">
                <table class="data-table">
                    <thead><tr><th>Booking</th><th>Event</th><th>Professional</th><th>Offered / Counter</th><th>Status</th><th>Phase 6 Actions</th></tr></thead>
                    <tbody id="org-p6-bookings-tbody"></tbody>
                </table>
            </div>
        `;
        bookingsSection.appendChild(lifecycleCard);

        document.getElementById('org-p6-refresh-btn').addEventListener('click', loadAll);
        document.getElementById('org-p6-opp-form').addEventListener('submit', handleCreateOpportunity);
    }

    async function loadEventsDropdown() {
        const sel = document.getElementById('p6-opp-event');
        if (!sel) return;
        const events = await api('/api/events');
        if (!Array.isArray(events) || events.length === 0) {
            sel.innerHTML = '<option value="">Create an Event first</option>';
            return;
        }
        sel.innerHTML = events.map(e =>
            `<option value="${e.id}">${esc(e.eventName)} (${esc(e.eventDate)})</option>`
        ).join('');
    }

    async function handleCreateOpportunity(e) {
        e.preventDefault();
        try {
            const payload = {
                eventId: Number(document.getElementById('p6-opp-event').value),
                title: document.getElementById('p6-opp-title').value,
                requiredCategory: document.getElementById('p6-opp-cat').value,
                requiredSkills: document.getElementById('p6-opp-skills').value,
                city: document.getElementById('p6-opp-city').value,
                budgetMin: Number(document.getElementById('p6-opp-bmin').value || 0),
                budgetMax: Number(document.getElementById('p6-opp-bmax').value || 0),
                applicationDeadline: document.getElementById('p6-opp-deadline').value || null,
                description: document.getElementById('p6-opp-desc').value,
                status: 'PUBLISHED'
            };
            await api('/api/organizer/events/opportunities', { method: 'POST', body: JSON.stringify(payload) });
            showToast('Event opportunity published to matching professionals!');
            document.getElementById('p6-opp-title').value = '';
            document.getElementById('p6-opp-desc').value = '';
            await loadAll();
        } catch (err) {
            showToast(err.message, true);
        }
    }

    async function loadOpportunities() {
        const tbody = document.getElementById('org-p6-opp-tbody');
        if (!tbody) return;
        const rows = await api('/api/organizer/events/opportunities');
        if (!rows || rows.length === 0) {
            tbody.innerHTML = '<tr><td colspan="8" style="text-align:center;">No event opportunities published yet.</td></tr>';
            return;
        }
        tbody.innerHTML = rows.map(o => `
            <tr>
                <td><strong>${esc(o.opportunityCode)}</strong></td>
                <td>${esc(o.eventName)}</td>
                <td>${esc(o.title)}</td>
                <td>${esc(o.requiredCategory)}</td>
                <td>₹${esc(o.budgetMin)} - ₹${esc(o.budgetMax)}</td>
                <td>${esc(o.applicationCount)}</td>
                <td><span class="pill pill-${esc(o.status)}">${esc(o.status)}</span></td>
                <td>
                    ${o.status === 'PUBLISHED' ? `<button type="button" class="btn-sm btn-secondary p6-opp-status" data-id="${o.id}" data-status="CLOSED">Close</button>` : ''}
                    ${o.status === 'CLOSED' ? `<button type="button" class="btn-sm btn-primary p6-opp-status" data-id="${o.id}" data-status="PUBLISHED">Reopen</button>` : ''}
                </td>
            </tr>
        `).join('');

        tbody.querySelectorAll('.p6-opp-status').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    await api(`/api/organizer/events/opportunities/${btn.dataset.id}/status`, {
                        method: 'PATCH',
                        body: JSON.stringify({ status: btn.dataset.status })
                    });
                    showToast('Opportunity status updated.');
                    await loadAll();
                } catch (err) { showToast(err.message, true); }
            });
        });
    }

    async function loadApplications() {
        const tbody = document.getElementById('org-p6-apps-tbody');
        if (!tbody) return;
        const rows = await api('/api/organizer/events/applications');
        if (!rows || rows.length === 0) {
            tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;">No professional applications received yet.</td></tr>';
            return;
        }
        tbody.innerHTML = rows.map(a => `
            <tr>
                <td><strong>${esc(a.applicationCode)}</strong></td>
                <td>${esc(a.opportunityTitle)}<br><small>${esc(a.eventName)}</small></td>
                <td>${esc(a.professionalName)}<br><small>${esc(a.professionalCity || '')}</small></td>
                <td>${esc(a.professionalCategory || a.requiredCategory)}</td>
                <td>₹${esc(a.proposedFee)}</td>
                <td><span class="pill pill-${esc(a.status)}">${esc(a.status)}</span></td>
                <td style="display:flex;gap:0.35rem;flex-wrap:wrap;">
                    ${a.status === 'APPLIED' ? `<button type="button" class="btn-sm btn-secondary p6-app-act" data-id="${a.id}" data-status="SHORTLISTED">Shortlist</button>` : ''}
                    ${(a.status === 'APPLIED' || a.status === 'SHORTLISTED') ? `<button type="button" class="btn-sm btn-primary p6-app-act" data-id="${a.id}" data-status="SELECTED" data-fee="${a.proposedFee}">Select &amp; Book</button>` : ''}
                    ${(a.status === 'APPLIED' || a.status === 'SHORTLISTED') ? `<button type="button" class="btn-sm btn-danger p6-app-act" data-id="${a.id}" data-status="REJECTED">Reject</button>` : ''}
                    ${a.professionalId ? `<button type="button" class="btn-sm btn-secondary p6-connect" data-ew-connect-user="${a.professionalId}">🤝 Mutual Connect</button>` : ''}
                </td>
            </tr>
        `).join('');

        tbody.querySelectorAll('.p6-connect').forEach(btn => {
            btn.addEventListener('click', () => {
                window.EWWorkflowChat?.mutualConnect({ targetUserId: Number(btn.dataset.ewConnectUser) }, btn);
            });
        });

        tbody.querySelectorAll('.p6-app-act').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    const body = { status: btn.dataset.status, createSchedule: true };
                    if (btn.dataset.fee) body.agreedFee = Number(btn.dataset.fee);
                    await api(`/api/organizer/events/applications/${btn.dataset.id}/status`, {
                        method: 'PATCH',
                        body: JSON.stringify(body)
                    });
                    showToast(`Application updated to ${btn.dataset.status}.`);
                    await loadAll();
                } catch (err) { showToast(err.message, true); }
            });
        });
    }

    async function loadBookingsLifecycle() {
        const tbody = document.getElementById('org-p6-bookings-tbody');
        if (!tbody) return;
        const rows = await api('/api/organizer/bookings');
        if (!rows || rows.length === 0) {
            tbody.innerHTML = '<tr><td colspan="6" style="text-align:center;">No professional bookings yet.</td></tr>';
            return;
        }
        tbody.innerHTML = rows.map(b => `
            <tr>
                <td><strong>${esc(b.bookingCode)}</strong></td>
                <td>${esc(b.eventName)}<br><small>${esc(b.eventDate)}</small></td>
                <td>${esc(b.professionalName)}<br><small>${esc(b.requiredCategory)}</small></td>
                <td>₹${esc(b.offeredFee)}${b.counterOfferFee ? ` / Counter: ₹${esc(b.counterOfferFee)}` : ''}${b.paymentStatus ? `<br><small class="pill">${esc(b.paymentStatus)}</small>` : ''}</td>
                <td><span class="pill pill-${esc(b.status)}">${esc(b.status)}</span></td>
                <td style="display:flex;gap:0.35rem;flex-wrap:wrap;">
                    ${b.status === 'COUNTEROFFER' ? `<button type="button" class="btn-sm btn-primary p6-bk-act" data-id="${b.id}" data-act="ACCEPT_COUNTEROFFER">Accept Counter</button>` : ''}
                    ${(b.status === 'PENDING' || b.status === 'ACCEPTED') ? `<button type="button" class="btn-sm btn-primary p6-bk-act" data-id="${b.id}" data-act="CONFIRM">Confirm</button>` : ''}
                    ${b.status === 'CONFIRMED' ? `<button type="button" class="btn-sm btn-secondary" disabled style="background:#dcfce7;color:#166534;border-color:#86efac;font-weight:700;cursor:default;">✓ Confirmed</button>` : ''}
                    ${b.status === 'CONFIRMED' && !b.contractStatus ? `<button type="button" class="btn-sm btn-secondary p6-bk-contract" data-id="${b.id}">Issue Contract</button>` : ''}
                    ${b.contractStatus && b.paymentStatus !== 'PAID' ? `<button type="button" class="btn-sm btn-primary p6-bk-pay-link">Pay in Contracts &amp; Payments →</button>` : ''}
                    ${b.paymentStatus === 'PAID' ? `<span class="pill" style="background:#dcfce7;color:#166534;border-color:#86efac;">✓ Paid${b.paymentMode && b.paymentMode !== 'MANUAL_RECORD' ? ' (' + esc(b.paymentMode) + ')' : ''}</span>` : ''}
                    ${b.status === 'CONFIRMED' ? `<button type="button" class="btn-sm btn-secondary p6-bk-act" data-id="${b.id}" data-act="COMPLETE">Complete</button>` : ''}
                    ${(b.status === 'PENDING' || b.status === 'ACCEPTED' || b.status === 'CONFIRMED' || b.status === 'COUNTEROFFER') ? `<button type="button" class="btn-sm btn-danger p6-bk-act" data-id="${b.id}" data-act="CANCEL">Cancel</button>` : ''}
                    ${b.professionalId ? `<button type="button" class="btn-sm btn-secondary p6-connect" data-ew-connect-user="${b.professionalId}">🤝 Mutual Connect</button>` : ''}
                </td>
            </tr>
        `).join('');

        tbody.querySelectorAll('.p6-connect').forEach(btn => {
            btn.addEventListener('click', () => {
                window.EWWorkflowChat?.mutualConnect({ targetUserId: Number(btn.dataset.ewConnectUser) }, btn);
            });
        });

        tbody.querySelectorAll('.p6-bk-act').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    await api(`/api/organizer/events/bookings/${btn.dataset.id}/lifecycle`, {
                        method: 'PATCH',
                        body: JSON.stringify({ action: btn.dataset.act })
                    });
                    showToast(`Booking action ${btn.dataset.act} completed.`);
                    await loadAll();
                } catch (err) { showToast(err.message, true); }
            });
        });

        tbody.querySelectorAll('.p6-bk-pay-link').forEach(btn => {
            btn.addEventListener('click', () => {
                document.querySelector('[data-view="payments"]')?.click();
            });
        });

        tbody.querySelectorAll('.p6-bk-contract').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    await api(`/api/organizer/events/bookings/${btn.dataset.id}/contract`, {
                        method: 'POST',
                        body: JSON.stringify({ createPaymentRecord: true })
                    });
                    showToast('Event Professional Contract & Pending Payment record issued!');
                    await loadAll();
                } catch (err) { showToast(err.message, true); }
            });
        });
    }

    async function loadAll() {
        try {
            ensureContainers();
            await loadEventsDropdown();
            await Promise.all([loadOpportunities(), loadApplications(), loadBookingsLifecycle()]);
        } catch (err) {
            console.warn('Phase 6 organizer bridge error:', err.message);
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        ensureContainers();
        setTimeout(loadAll, 500);
        document.querySelectorAll('[data-view="prof-bookings"]').forEach(el => {
            el.addEventListener('click', () => setTimeout(loadAll, 150));
        });
        window.addEventListener('ew:events-sync', (ev) => {
            if (ev?.detail?.view === 'prof-bookings') loadAll();
        });
        window.addEventListener('ew:organizer-payment-updated', () => {
            loadBookingsLifecycle();
        });
    });
})();
