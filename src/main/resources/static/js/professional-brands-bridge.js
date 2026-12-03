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
            throw new Error((data && (data.message || data.error)) || ('Request failed (' + res.status + ')'));
        }
        return data;
    }

    function showMsg(msg, isErr) {
        const box = document.getElementById('pro-brands-status');
        if (!box) return;
        box.textContent = msg;
        box.style.display = 'block';
        box.style.background = isErr ? '#fee2e2' : '#dcfce7';
        box.style.color = isErr ? '#991b1b' : '#166534';
        setTimeout(() => { box.style.display = 'none'; }, 4500);
    }

    function renderShell() {
        const root = document.getElementById('pro-live-brands-panel');
        if (!root || root.dataset.initialized === '1') return;
        root.dataset.initialized = '1';
        root.className = 'panel-card';
        root.innerHTML = `
            <div class="panel-header" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.75rem;">
                <div>
                    <h2 style="margin:0;">Brand Campaigns, Invitations &amp; Deliverables</h2>
                    <span style="font-size:0.88rem;color:#64748b;">Apply to brand promotions, submit deliverables, track approvals, contracts &amp; payments</span>
                </div>
                <button type="button" id="pro-br-refresh-btn" class="btn-sm btn-secondary">Refresh Brand Campaigns</button>
            </div>
            <div id="pro-brands-status" style="display:none;padding:0.65rem 0.9rem;border-radius:8px;margin:0.75rem 0;font-weight:600;"></div>
            <div id="pro-br-kpis" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(135px,1fr));gap:0.75rem;margin:0.85rem 0;"></div>

            <div style="margin-top:1rem;">
                <h3 style="margin:0 0 0.5rem;">1. Discover Published Brand Campaigns</h3>
                <div id="pro-br-opps-list" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:0.75rem;"></div>
            </div>
            <div style="margin-top:1.25rem;">
                <h3 style="margin:0 0 0.5rem;">2. Brand Campaign Invitations</h3>
                <div id="pro-br-invites-list"></div>
            </div>
            <div style="margin-top:1.25rem;">
                <h3 style="margin:0 0 0.5rem;">3. Assigned Campaign Deliverables</h3>
                <div id="pro-br-delivs-list"></div>
            </div>
            <div style="margin-top:1.25rem;">
                <h3 style="margin:0 0 0.5rem;">4. Campaign Contracts &amp; Payments</h3>
                <div id="pro-br-contracts-list"></div>
            </div>
            <div style="margin-top:1.25rem;">
                <h3 style="margin:0 0 0.5rem;">5. Brand Promotional Videos</h3>
                <div id="pro-br-videos-list" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:0.75rem;"></div>
            </div>
        `;
        document.getElementById('pro-br-refresh-btn').addEventListener('click', loadAll);
    }

    async function loadSummary() {
        const box = document.getElementById('pro-br-kpis');
        if (!box) return;
        const s = await api('/api/professional/campaigns/summary');
        const items = [
            ['Open Campaigns', s.openCampaigns],
            ['My Applications', s.myApplications],
            ['Pending Invites', s.pendingInvitations],
            ['Active Campaigns', s.activeParticipations],
            ['Deliverables', s.assignedDeliverables],
            ['Contracts', s.campaignContracts]
        ];
        box.innerHTML = items.map(([k, v]) => `
            <div style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:10px;padding:0.7rem;">
                <div style="font-size:0.78rem;color:#64748b;">${esc(k)}</div>
                <div style="font-size:1.25rem;font-weight:700;">${esc(v)}</div>
            </div>
        `).join('');
    }

    async function loadCampaigns() {
        const box = document.getElementById('pro-br-opps-list');
        if (!box) return;
        const rows = await api('/api/professional/campaigns/discover');
        if (!rows.length) {
            box.innerHTML = '<p style="color:#64748b;">No open brand campaigns available right now.</p>';
            return;
        }
        box.innerHTML = rows.map(c => `
            <div style="border:1px solid #e2e8f0;border-radius:10px;padding:0.85rem;background:#fff;">
                <strong>${esc(c.title)}</strong>
                <div style="font-size:0.84rem;color:#475569;margin:0.35rem 0;">
                    ${esc(c.brandName)} &bull; ${esc(c.targetPlatforms || 'Social')} &bull; ₹${esc(c.budgetMin)} - ₹${esc(c.budgetMax)}
                </div>
                ${c.alreadyApplied
                    ? `<span style="font-size:0.82rem;font-weight:600;color:#0369a1;">Applied (${esc(c.myApplicationStatus)})</span>`
                    : `<button type="button" class="btn-sm btn-primary pro-br-apply" data-id="${c.id}" data-fee="${c.budgetMin}">Apply</button>`}
            </div>
        `).join('');

        box.querySelectorAll('.pro-br-apply').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    await api(`/api/professional/campaigns/${btn.dataset.id}/apply`, {
                        method: 'POST',
                        body: JSON.stringify({ expectedCompensation: Number(btn.dataset.fee || 0), coverMessage: 'Available for this brand campaign.' })
                    });
                    showMsg('Applied to brand campaign!');
                    await loadAll();
                } catch (err) { showMsg(err.message, true); }
            });
        });
    }

    async function loadInvitations() {
        const box = document.getElementById('pro-br-invites-list');
        if (!box) return;
        const rows = await api('/api/professional/campaigns/invitations');
        if (!rows.length) {
            box.innerHTML = '<p style="color:#64748b;">No brand campaign invitations yet.</p>';
            return;
        }
        box.innerHTML = rows.map(i => `
            <div style="border:1px solid #e2e8f0;border-radius:8px;padding:0.65rem;margin-bottom:0.5rem;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.5rem;">
                <span><strong>${esc(i.invitationCode)}</strong>: ${esc(i.campaignTitle)} (${esc(i.brandName)}) &mdash; ₹${esc(i.proposedCompensation)} [<b>${esc(i.status)}</b>]</span>
                ${i.status === 'PENDING' ? `<div style="display:flex;gap:0.35rem;">
                    <button type="button" class="btn-sm btn-primary pro-br-inv" data-id="${i.id}" data-act="ACCEPT">Accept</button>
                    <button type="button" class="btn-sm btn-danger pro-br-inv" data-id="${i.id}" data-act="DECLINE">Decline</button>
                </div>` : ''}
            </div>
        `).join('');

        box.querySelectorAll('.pro-br-inv').forEach(btn => {
            btn.addEventListener('click', async () => {
                try {
                    await api(`/api/professional/campaigns/invitations/${btn.dataset.id}/respond`, {
                        method: 'POST', body: JSON.stringify({ action: btn.dataset.act })
                    });
                    showMsg(`Invitation ${btn.dataset.act.toLowerCase()}ed.`);
                    await loadAll();
                } catch (err) { showMsg(err.message, true); }
            });
        });
    }

    async function loadDeliverables() {
        const box = document.getElementById('pro-br-delivs-list');
        if (!box) return;
        const rows = await api('/api/professional/campaigns/deliverables');
        if (!rows.length) {
            box.innerHTML = '<p style="color:#64748b;">No deliverables assigned yet.</p>';
            return;
        }
        box.innerHTML = rows.map(d => `
            <div style="border:1px solid #e2e8f0;border-radius:8px;padding:0.65rem;margin-bottom:0.5rem;">
                <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.5rem;">
                    <span><strong>${esc(d.deliverableCode)}</strong>: ${esc(d.title)} (${esc(d.campaignTitle)}) [<b>${esc(d.submissionStatus)}</b>]</span>
                    ${(d.submissionStatus === 'PENDING' || d.submissionStatus === 'IN_PROGRESS' || d.submissionStatus === 'REVISION_REQUESTED' || d.submissionStatus === 'REJECTED')
                        ? `<button type="button" class="btn-sm btn-primary pro-br-sub" data-id="${d.id}">Submit Content URL</button>` : ''}
                </div>
                ${d.reviewComments ? `<div style="font-size:0.82rem;color:#b45309;margin-top:0.3rem;">Review: ${esc(d.reviewComments)}</div>` : ''}
            </div>
        `).join('');

        box.querySelectorAll('.pro-br-sub').forEach(btn => {
            btn.addEventListener('click', async () => {
                const url = window.prompt('Enter submitted content URL (e.g. https://instagram.com/reel/xyz):');
                if (!url) return;
                try {
                    await api(`/api/professional/campaigns/deliverables/${btn.dataset.id}/submit`, {
                        method: 'POST', body: JSON.stringify({ submittedContentUrl: url, submissionNotes: 'Submitted via Professional Portal' })
                    });
                    showMsg('Deliverable submitted for Brand review!');
                    await loadAll();
                } catch (err) { showMsg(err.message, true); }
            });
        });
    }

    async function loadContractsAndPayments() {
        const box = document.getElementById('pro-br-contracts-list');
        if (!box) return;
        const [contracts, payments] = await Promise.all([
            api('/api/professional/campaigns/contracts'),
            api('/api/professional/campaigns/payments')
        ]);
        if (!contracts.length && !payments.length) {
            box.innerHTML = '<p style="color:#64748b;">No brand campaign contracts or payment records yet.</p>';
            return;
        }
        box.innerHTML = `<div>Contracts: <b>${contracts.length}</b> &bull; Payment Records: <b>${payments.length}</b></div>`;
    }

    function renderVideoEmbed(rawUrl) {
        const url = String(rawUrl || '').trim();
        if (!url) return '';
        const yt = url.match(/(?:youtube\.com\/(?:watch\?v=|embed\/|shorts\/)|youtu\.be\/)([A-Za-z0-9_-]{6,})/i);
        if (yt) return `<iframe src="https://www.youtube.com/embed/${yt[1]}" title="Brand Promotional Video" allowfullscreen style="width:100%;aspect-ratio:16/9;border:0;border-radius:8px;background:#000;margin-top:0.5rem;"></iframe>`;
        const vm = url.match(/vimeo\.com\/(?:video\/)?(\d+)/i);
        if (vm) return `<iframe src="https://player.vimeo.com/video/${vm[1]}" title="Brand Promotional Video" allowfullscreen style="width:100%;aspect-ratio:16/9;border:0;border-radius:8px;background:#000;margin-top:0.5rem;"></iframe>`;
        return `<video controls preload="metadata" style="width:100%;max-height:220px;border-radius:8px;background:#000;margin-top:0.5rem;" src="${esc(url)}"></video>`;
    }

    async function loadBrandVideos() {
        const box = document.getElementById('pro-br-videos-list');
        if (!box) return;
        const rows = await api('/api/public/brand-videos').catch(() => []);
        if (!rows.length) {
            box.innerHTML = '<p style="color:#64748b;">No brand promotional videos published yet.</p>';
            return;
        }
        box.innerHTML = rows.map(v => `
            <div style="border:1px solid #e2e8f0;border-radius:10px;padding:0.85rem;background:#fff;">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                    <strong>${esc(v.title)}</strong>
                    <span style="font-size:0.75rem;color:#be123c;font-weight:700;">${esc(v.brandName || 'Brand')}</span>
                </div>
                <div style="font-size:0.78rem;color:#64748b;margin-top:2px;">${esc(v.category || 'Brand Promo')}</div>
                ${v.description ? `<p style="font-size:0.83rem;color:#475569;margin:0.4rem 0 0;">${esc(v.description)}</p>` : ''}
                ${renderVideoEmbed(v.videoUrl)}
            </div>
        `).join('');
    }

    async function loadAll() {
        try {
            renderShell();
            await Promise.all([loadSummary(), loadCampaigns(), loadInvitations(), loadDeliverables(), loadContractsAndPayments(), loadBrandVideos()]);
        } catch (err) {
            console.warn('Phase 7 pro brands bridge:', err.message);
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        renderShell();
        setTimeout(loadAll, 600);
    });
})();
