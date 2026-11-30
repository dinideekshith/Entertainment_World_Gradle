(function () {
    'use strict';

    const esc = (v) => String(v == null ? '' : v)
        .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    const money = (v) => '₹' + Number(v || 0).toLocaleString('en-IN');

    async function api(url, opts) {
        const res = await fetch(url, Object.assign({
            credentials: 'same-origin',
            headers: { 'Content-Type': 'application/json' }
        }, opts || {}));
        const text = await res.text();
        let data = null;
        try { data = text ? JSON.parse(text) : null; } catch (_) { data = text; }
        if (!res.ok) {
            throw new Error((data && (data.message || data.error)) || ('Request failed (' + res.status + ')'));
        }
        return data;
    }

    function showMsg(msg, isErr) {
        const el = document.getElementById('p7-brand-status');
        if (!el) return;
        el.textContent = msg;
        el.style.display = 'block';
        el.style.background = isErr ? '#fee2e2' : '#dcfce7';
        el.style.color = isErr ? '#991b1b' : '#166534';
        setTimeout(() => { el.style.display = 'none'; }, 4500);
    }

    function mountHub() {
        const main = document.getElementById('workspaceMain');
        if (!main || document.getElementById('p7-brand-hub')) return;

        const hub = document.createElement('section');
        hub.id = 'p7-brand-hub';
        hub.style.cssText = 'margin-top:28px;background:#fff;border:1px solid #e8e2d9;border-radius:16px;padding:22px;box-shadow:0 4px 18px rgba(17,24,39,.05);';
        hub.innerHTML = `
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;margin-bottom:14px;">
                <div>
                    <div style="font-size:11px;font-weight:800;letter-spacing:.12em;color:#be123c;">LIVE CAMPAIGN OPERATIONS</div>
                    <h2 style="margin:4px 0 0;">Brand Campaigns, Creators, Deliverables &amp; Vendors</h2>
                </div>
                <button type="button" id="p7-refresh-btn" class="button secondary">Refresh Live Data</button>
            </div>
            <div id="p7-brand-status" style="display:none;padding:10px 14px;border-radius:10px;font-weight:600;margin-bottom:12px;"></div>
            <div id="p7-reports-kpis" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:10px;margin-bottom:18px;"></div>

            <div style="border-top:1px solid #eee6dc;padding-top:16px;margin-top:16px;">
                <h3 style="margin:0 0 10px;">1. Create &amp; Manage Brand Campaigns</h3>
                <form id="p7-camp-form" class="form-grid" style="margin-bottom:14px;">
                    <label class="field">Campaign Title *<input id="p7-c-title" required placeholder="Festive Launch Reels Campaign"></label>
                    <label class="field">Objective<input id="p7-c-obj" placeholder="Brand Awareness / Product Launch"></label>
                    <label class="field">Target Categories<input id="p7-c-cats" placeholder="Influencer, Actor, Singer"></label>
                    <label class="field">Target Platforms<input id="p7-c-plats" placeholder="Instagram, YouTube"></label>
                    <label class="field">Target Locations<input id="p7-c-locs" placeholder="Hyderabad, Mumbai"></label>
                    <label class="field">Total Budget (₹)<input id="p7-c-budget" type="number" min="0" value="100000"></label>
                    <label class="field">Min Fee / Talent (₹)<input id="p7-c-bmin" type="number" min="0" value="15000"></label>
                    <label class="field">Max Fee / Talent (₹)<input id="p7-c-bmax" type="number" min="0" value="40000"></label>
                    <label class="field">Application Deadline<input id="p7-c-deadline" type="date"></label>
                    <label class="field">Initial Status<select id="p7-c-status"><option value="PUBLISHED">PUBLISHED</option><option value="DRAFT">DRAFT</option></select></label>
                    <label class="field full">Campaign Brief / Deliverables<textarea id="p7-c-desc" rows="2" placeholder="Describe deliverables, usage rights, and campaign brief..."></textarea></label>
                    <div><button type="submit" class="button">Save Campaign</button></div>
                </form>
                <div id="p7-camp-list"></div>
            </div>

            <div style="border-top:1px solid #eee6dc;padding-top:16px;margin-top:18px;">
                <h3 style="margin:0 0 10px;">2. Discover Professionals / Influencers &amp; Send Invitations</h3>
                <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
                    <select id="p7-inv-camp" style="padding:8px;border:1px solid #d1d5db;border-radius:8px;min-width:210px;"></select>
                    <input id="p7-prof-q" placeholder="Search name, category, city..." style="padding:8px;border:1px solid #d1d5db;border-radius:8px;min-width:200px;">
                    <button type="button" id="p7-prof-search-btn" class="button secondary">Search Creators</button>
                </div>
                <div id="p7-prof-list" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:10px;"></div>
            </div>

            <div style="border-top:1px solid #eee6dc;padding-top:16px;margin-top:18px;">
                <h3 style="margin:0 0 10px;">3. Applications, Participants &amp; Deliverables</h3>
                <div id="p7-apps-list" style="margin-bottom:14px;"></div>
                <form id="p7-deliv-form" class="form-grid" style="margin-bottom:12px;">
                    <label class="field">Participant *<select id="p7-d-part" required></select></label>
                    <label class="field">Deliverable Title *<input id="p7-d-title" required placeholder="Instagram Launch Reel"></label>
                    <label class="field">Platform<select id="p7-d-plat"><option>Instagram</option><option>YouTube</option><option>Event Appearance</option><option>Photoshoot</option></select></label>
                    <label class="field">Due Date<input id="p7-d-due" type="date"></label>
                    <div><button type="submit" class="button">Assign Deliverable</button></div>
                </form>
                <div id="p7-deliv-list"></div>
            </div>

            <div style="border-top:1px solid #eee6dc;padding-top:16px;margin-top:18px;">
                <h3 style="margin:0 0 10px;">4. Service Vendors, Quotations, Contracts &amp; Payments</h3>
                <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
                    <input id="p7-vnd-q" placeholder="Search production, camera, lighting, makeup vendors..." style="padding:8px;border:1px solid #d1d5db;border-radius:8px;min-width:240px;">
                    <button type="button" id="p7-vnd-search-btn" class="button secondary">Find Vendors</button>
                </div>
                <div id="p7-vnd-list" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:10px;margin-bottom:12px;"></div>
                <div id="p7-vnd-quotes-list" style="margin-bottom:12px;"></div>
                <div id="p7-contracts-payments-list"></div>
            </div>
        `;
        main.appendChild(hub);

        document.getElementById('p7-refresh-btn').addEventListener('click', loadAll);
        document.getElementById('p7-camp-form').addEventListener('submit', createCampaign);
        document.getElementById('p7-prof-search-btn').addEventListener('click', loadProfessionals);
        document.getElementById('p7-deliv-form').addEventListener('submit', assignDeliverable);
        document.getElementById('p7-vnd-search-btn').addEventListener('click', loadVendors);
    }

    async function createCampaign(e) {
        e.preventDefault();
        try {
            await api('/api/v1/brand/campaigns', {
                method: 'POST',
                body: JSON.stringify({
                    title: document.getElementById('p7-c-title').value,
                    brandObjective: document.getElementById('p7-c-obj').value,
                    targetCategories: document.getElementById('p7-c-cats').value,
                    targetPlatforms: document.getElementById('p7-c-plats').value,
                    targetLocations: document.getElementById('p7-c-locs').value,
                    totalBudget: Number(document.getElementById('p7-c-budget').value || 0),
                    budgetMin: Number(document.getElementById('p7-c-bmin').value || 0),
                    budgetMax: Number(document.getElementById('p7-c-bmax').value || 0),
                    applicationDeadline: document.getElementById('p7-c-deadline').value || null,
                    description: document.getElementById('p7-c-desc').value,
                    status: document.getElementById('p7-c-status').value
                })
            });
            showMsg('Brand campaign saved!');
            document.getElementById('p7-c-title').value = '';
            document.getElementById('p7-c-desc').value = '';
            await loadAll();
        } catch (err) { showMsg(err.message, true); }
    }

    async function loadSummary() {
        const box = document.getElementById('p7-reports-kpis');
        if (!box) return;
        const r = await api('/api/v1/brand/reports/summary');
        const cards = [
            ['Total Campaigns', r.totalCampaigns],
            ['Active Campaigns', r.activeCampaigns],
            ['Planned Budget', money(r.totalPlannedBudget)],
            ['Committed Spend', money(r.committedAmount)],
            ['Actual Paid', money(r.actualPaidAmount)],
            ['Pending Payments', money(r.pendingPayments)],
            ['Remaining Budget', money(r.remainingBudget)],
            ['Deliverables Approved', r.deliverablesApproved]
        ];
        box.innerHTML = cards.map(([k, v]) => `
            <div style="background:#faf7f2;border:1px solid #e8e2d9;border-radius:10px;padding:10px;">
                <div style="font-size:11px;color:#6b7280;font-weight:700;">${esc(k)}</div>
                <div style="font-size:18px;font-weight:800;margin-top:4px;">${esc(v)}</div>
            </div>
        `).join('');
    }

    async function loadCampaigns() {
        const list = document.getElementById('p7-camp-list');
        const sel = document.getElementById('p7-inv-camp');
        if (!list) return;
        const rows = await api('/api/v1/brand/campaigns');
        if (sel) {
            sel.innerHTML = rows.length
                ? rows.map(c => `<option value="${c.id}">${esc(c.campaignCode)} - ${esc(c.title)} (${esc(c.status)})</option>`).join('')
                : '<option value="">Create a campaign first</option>';
        }
        if (!rows.length) {
            list.innerHTML = '<p class="muted">No campaigns created yet.</p>';
            return;
        }
        list.innerHTML = rows.map(c => `
            <div style="border:1px solid #e8e2d9;border-radius:10px;padding:10px 12px;margin-bottom:8px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                <div>
                    <strong>${esc(c.campaignCode)} &mdash; ${esc(c.title)}</strong>
                    <div class="muted" style="font-size:12px;">Budget: ${money(c.totalBudget)} &bull; Apps: ${esc(c.applicationCount)} &bull; Participants: ${esc(c.participantCount)} &bull; Status: <b>${esc(c.status)}</b></div>
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;">
                    ${c.status === 'DRAFT' ? `<button type="button" class="button p7-camp-st" data-id="${c.id}" data-st="PUBLISHED">Publish</button>` : ''}
                    ${c.status === 'PUBLISHED' ? `<button type="button" class="button secondary p7-camp-st" data-id="${c.id}" data-st="PAUSED">Pause</button>` : ''}
                    ${c.status === 'PAUSED' ? `<button type="button" class="button p7-camp-st" data-id="${c.id}" data-st="PUBLISHED">Resume</button>` : ''}
                    ${(c.status === 'PUBLISHED' || c.status === 'IN_PROGRESS') ? `<button type="button" class="button secondary p7-camp-st" data-id="${c.id}" data-st="COMPLETED">Complete</button>` : ''}
                </div>
            </div>
        `).join('');

        list.querySelectorAll('.p7-camp-st').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    await api(`/api/v1/brand/campaigns/${btn.dataset.id}/status`, {
                        method: 'PATCH', body: JSON.stringify({ status: btn.dataset.st })
                    });
                    showMsg(`Campaign updated to ${btn.dataset.st}.`);
                    await loadAll();
                } catch (err) { showMsg(err.message, true); }
            });
        });
    }

    async function loadProfessionals() {
        const box = document.getElementById('p7-prof-list');
        if (!box) return;
        const q = encodeURIComponent(document.getElementById('p7-prof-q')?.value || '');
        const rows = await api(`/api/v1/brand/professionals/discover?q=${q}`);
        if (!rows.length) {
            box.innerHTML = '<p class="muted">No matching professionals found.</p>';
            return;
        }
        box.innerHTML = rows.slice(0, 8).map(p => `
            <div style="border:1px solid #e8e2d9;border-radius:10px;padding:10px;">
                <strong>${esc(p.fullName)}</strong>
                <div class="muted" style="font-size:12px;">${esc(p.professionalCategory)} &bull; ${esc(p.city)}</div>
                <button type="button" class="button p7-inv-btn" data-prof="${p.id}" style="margin-top:8px;padding:6px 10px;">Invite to Selected Campaign</button>
            </div>
        `).join('');

        box.querySelectorAll('.p7-inv-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                const campId = document.getElementById('p7-inv-camp')?.value;
                if (!campId) return showMsg('Select a campaign first.', true);
                try {
                    await api(`/api/v1/brand/campaigns/${campId}/invitations`, {
                        method: 'POST', body: JSON.stringify({ professionalId: Number(btn.dataset.prof), proposedCompensation: 20000 })
                    });
                    showMsg('Campaign invitation sent!');
                    await loadAll();
                } catch (err) { showMsg(err.message, true); }
            });
        });
    }

    async function loadAppsAndParticipants() {
        const appsBox = document.getElementById('p7-apps-list');
        const partSel = document.getElementById('p7-d-part');
        const [apps, parts] = await Promise.all([
            api('/api/v1/brand/applications'),
            api('/api/v1/brand/participants')
        ]);
        if (partSel) {
            partSel.innerHTML = parts.length
                ? parts.map(p => `<option value="${p.campaignId}:${p.professionalId}">${esc(p.professionalName)} (${esc(p.campaignTitle)})</option>`).join('')
                : '<option value="">No active participants yet</option>';
        }
        if (!appsBox) return;
        if (!apps.length) {
            appsBox.innerHTML = '<p class="muted">No creator applications received yet.</p>';
            return;
        }
        appsBox.innerHTML = apps.map(a => `
            <div style="border:1px solid #e8e2d9;border-radius:10px;padding:10px;margin-bottom:6px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                <div><strong>${esc(a.applicationCode)}</strong>: ${esc(a.professionalName)} &rarr; ${esc(a.campaignTitle)} (${money(a.expectedCompensation)}) [<b>${esc(a.status)}</b>]</div>
                <div style="display:flex;gap:6px;">
                    ${a.status === 'APPLIED' ? `<button type="button" class="button secondary p7-app-st" data-id="${a.id}" data-st="SHORTLISTED">Shortlist</button>` : ''}
                    ${(a.status === 'APPLIED' || a.status === 'SHORTLISTED') ? `<button type="button" class="button p7-app-st" data-id="${a.id}" data-st="SELECTED" data-fee="${a.expectedCompensation}">Select</button>` : ''}
                    ${(a.status === 'APPLIED' || a.status === 'SHORTLISTED') ? `<button type="button" class="button secondary p7-app-st" data-id="${a.id}" data-st="REJECTED">Reject</button>` : ''}
                </div>
            </div>
        `).join('');

        appsBox.querySelectorAll('.p7-app-st').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    const body = { status: btn.dataset.st };
                    if (btn.dataset.fee) body.agreedCompensation = Number(btn.dataset.fee);
                    await api(`/api/v1/brand/applications/${btn.dataset.id}/status`, {
                        method: 'PATCH', body: JSON.stringify(body)
                    });
                    showMsg(`Application ${btn.dataset.st}.`);
                    await loadAll();
                } catch (err) { showMsg(err.message, true); }
            });
        });
    }

    async function assignDeliverable(e) {
        e.preventDefault();
        const val = document.getElementById('p7-d-part')?.value || '';
        if (!val.includes(':')) return showMsg('Select an active participant first.', true);
        const [campId, profId] = val.split(':').map(Number);
        try {
            await api(`/api/v1/brand/campaigns/${campId}/deliverables`, {
                method: 'POST',
                body: JSON.stringify({
                    professionalId: profId,
                    title: document.getElementById('p7-d-title').value,
                    platform: document.getElementById('p7-d-plat').value,
                    dueDate: document.getElementById('p7-d-due').value || null
                })
            });
            showMsg('Deliverable assigned!');
            document.getElementById('p7-d-title').value = '';
            await loadAll();
        } catch (err) { showMsg(err.message, true); }
    }

    async function loadDeliverables() {
        const box = document.getElementById('p7-deliv-list');
        if (!box) return;
        const rows = await api('/api/v1/brand/deliverables');
        if (!rows.length) {
            box.innerHTML = '<p class="muted">No deliverables assigned yet.</p>';
            return;
        }
        box.innerHTML = rows.map(d => `
            <div style="border:1px solid #e8e2d9;border-radius:10px;padding:10px;margin-bottom:6px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                <div>
                    <strong>${esc(d.deliverableCode)}</strong>: ${esc(d.title)} (${esc(d.professionalName)}) [<b>${esc(d.submissionStatus)}</b>]
                    ${d.submittedContentUrl ? `<div class="muted" style="font-size:12px;">Submitted URL: <a href="${esc(d.submittedContentUrl)}" target="_blank">${esc(d.submittedContentUrl)}</a></div>` : ''}
                </div>
                <div style="display:flex;gap:6px;">
                    ${d.submissionStatus === 'SUBMITTED' ? `
                        <button type="button" class="button p7-deliv-rev" data-id="${d.id}" data-st="APPROVED">Approve</button>
                        <button type="button" class="button secondary p7-deliv-rev" data-id="${d.id}" data-st="REVISION_REQUESTED">Request Revision</button>
                    ` : ''}
                </div>
            </div>
        `).join('');

        box.querySelectorAll('.p7-deliv-rev').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    await api(`/api/v1/brand/deliverables/${btn.dataset.id}/review`, {
                        method: 'PATCH',
                        body: JSON.stringify({ status: btn.dataset.st, reviewComments: btn.dataset.st === 'REVISION_REQUESTED' ? 'Please refine framing and brand tag.' : 'Approved for campaign release.' })
                    });
                    showMsg(`Deliverable marked ${btn.dataset.st}.`);
                    await loadAll();
                } catch (err) { showMsg(err.message, true); }
            });
        });
    }

    async function loadVendors() {
        const box = document.getElementById('p7-vnd-list');
        if (!box) return;
        const q = encodeURIComponent(document.getElementById('p7-vnd-q')?.value || '');
        const rows = await api(`/api/v1/brand/vendors/discover?q=${q}`);
        if (!rows.length) {
            box.innerHTML = '<p class="muted">No service vendors found.</p>';
            return;
        }
        box.innerHTML = rows.slice(0, 6).map(v => `
            <div style="border:1px solid #e8e2d9;border-radius:10px;padding:10px;">
                <strong>${esc(v.businessName || v.vendorName)}</strong>
                <div class="muted" style="font-size:12px;">${esc(v.vendorCategory)} &bull; ${esc(v.city)}</div>
                <button type="button" class="button secondary p7-vnd-enq" data-vid="${v.vendorId}" style="margin-top:8px;padding:6px 10px;">Send Campaign Enquiry</button>
            </div>
        `).join('');

        box.querySelectorAll('.p7-vnd-enq').forEach(btn => {
            btn.addEventListener('click', async () => {
                const campId = document.getElementById('p7-inv-camp')?.value;
                const d = new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10);
                try {
                    await api(`/api/v1/brand/vendors/${btn.dataset.vid}/enquiries`, {
                        method: 'POST',
                        body: JSON.stringify({ campaignId: campId ? Number(campId) : null, eventDate: d, expectedBudget: 30000, requirements: 'Brand campaign production support' })
                    });
                    showMsg('Vendor enquiry sent!');
                    await loadVendorQuotesAndContracts();
                } catch (err) { showMsg(err.message, true); }
            });
        });
    }

    async function loadVendorQuotesAndContracts() {
        const qBox = document.getElementById('p7-vnd-quotes-list');
        const cpBox = document.getElementById('p7-contracts-payments-list');
        const [quotes, contracts, payments] = await Promise.all([
            api('/api/v1/brand/vendors/quotations'),
            api('/api/v1/brand/contracts'),
            api('/api/v1/brand/payments')
        ]);
        if (qBox) {
            qBox.innerHTML = quotes.length
                ? quotes.map(q => `<div style="padding:8px;border:1px solid #e8e2d9;border-radius:8px;margin-bottom:6px;display:flex;justify-content:space-between;align-items:center;">
                    <span><b>${esc(q.quotationCode)}</b>: ${esc(q.serviceName)} &mdash; ${money(q.grandTotal)} [${esc(q.status)}]</span>
                    ${q.status === 'SENT' ? `<button type="button" class="button p7-q-acc" data-id="${q.id}">Accept Quote</button>` : ''}
                </div>`).join('')
                : '<p class="muted">No vendor quotations yet.</p>';
            qBox.querySelectorAll('.p7-q-acc').forEach(btn => {
                btn.addEventListener('click', async () => {
                    try {
                        await api(`/api/v1/brand/vendors/quotations/${btn.dataset.id}/respond`, {
                            method: 'POST', body: JSON.stringify({ action: 'ACCEPT' })
                        });
                        showMsg('Vendor quotation accepted & booking confirmed!');
                        await loadAll();
                    } catch (err) { showMsg(err.message, true); }
                });
            });
        }
        if (cpBox) {
            cpBox.innerHTML = `<div class="muted" style="font-size:13px;">Contracts: <b>${contracts.length}</b> &bull; Payment Records: <b>${payments.length}</b></div>`;
        }
    }

    async function loadAll() {
        try {
            mountHub();
            await Promise.all([
                loadSummary(),
                loadCampaigns(),
                loadProfessionals(),
                loadAppsAndParticipants(),
                loadDeliverables(),
                loadVendors(),
                loadVendorQuotesAndContracts()
            ]);
        } catch (err) {
            console.warn('Phase 7 brand bridge:', err.message);
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        mountHub();
        setTimeout(loadAll, 600);
    });
})();
