(function () {
    'use strict';

    const root = document.getElementById('brand-pitch-root');
    if (!root) return;

    const esc = (v) => String(v == null ? '' : v)
        .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;').replace(/'/g, '&#39;');

    root.innerHTML = `
        <div class="panel-card">
            <div class="panel-header" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
                <div>
                    <h2 style="margin:0;">Brand Sponsorships &amp; Ad Campaigns</h2>
                    <span class="brand-subtitle">Browse open brand campaigns and click Apply / Pitch to send your portfolio and quote to the Brand's Applicant Inbox.</span>
                </div>
                <button type="button" id="bp-refresh-btn" class="btn-sm btn-secondary">Refresh Campaigns</button>
            </div>
            <div id="bp-status" style="display:none;padding:10px 14px;border-radius:10px;margin:12px 0;font-weight:600;font-size:13px;"></div>
            <div id="bp-list" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(280px,1fr));gap:14px;margin-top:14px;"></div>
        </div>
    `;

    function showStatus(msg, isErr) {
        const box = document.getElementById('bp-status');
        if (!box) return;
        box.textContent = msg;
        box.style.display = 'block';
        box.style.background = isErr ? '#fee2e2' : '#dcfce7';
        box.style.color = isErr ? '#991b1b' : '#166534';
        setTimeout(() => { box.style.display = 'none'; }, 4500);
    }

    async function loadBrandCampaigns() {
        const list = document.getElementById('bp-list');
        if (!list) return;
        list.innerHTML = '<p class="brand-subtitle">Loading brand campaigns...</p>';
        try {
            const res = await fetch('/api/workflow/brand-campaigns', { credentials: 'same-origin' });
            if (!res.ok) throw new Error('Could not load brand campaigns (' + res.status + ')');
            const items = await res.json();
            if (!items.length) {
                list.innerHTML = '<p class="brand-subtitle">No open brand campaigns posted right now.</p>';
                return;
            }
            list.innerHTML = items.map(c => `
                <article style="background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;padding:18px;display:flex;flex-direction:column;gap:10px;">
                    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                        <span class="module-tag">${esc(c.shootType || 'Brand Campaign')}</span>
                        <span style="font-size:12px;color:#64748b;">${esc(c.location || 'Remote')}</span>
                    </div>
                    <h3 style="margin:0;font-size:16px;color:#0f172a;">${esc(c.title)}</h3>
                    <div style="font-size:13px;color:#475569;"><strong>${esc(c.brandName)}</strong> &bull; Budget ₹${Number(c.budgetPerTalent || 0).toLocaleString('en-IN')}</div>
                    <p style="margin:0;font-size:13px;color:#64748b;line-height:1.5;">${esc(c.brief || '')}</p>
                    ${c.deliverables ? `<div style="font-size:12px;color:#334155;"><strong>Deliverables:</strong> ${esc(c.deliverables)}</div>` : ''}
                    <div style="margin-top:auto;padding-top:6px;">
                        ${c.alreadyPitched
                            ? '<button type="button" class="btn-sm btn-secondary" disabled>Pitched ✓</button>'
                            : `<button type="button" class="btn-sm btn-primary bp-pitch-btn" data-id="${c.id}" data-title="${esc(c.title)}" data-budget="${c.budgetPerTalent || 0}">Apply / Pitch</button>`}
                    </div>
                </article>
            `).join('');

            list.querySelectorAll('.bp-pitch-btn').forEach(btn => {
                btn.addEventListener('click', async () => {
                    const portfolioUrl = window.prompt('Enter your Portfolio / Proposal URL:', 'https://entertainmentworld.in/portfolio');
                    if (portfolioUrl === null) return;
                    const quoteStr = window.prompt('Enter your Quote (₹ INR):', String(btn.dataset.budget || '25000'));
                    if (quoteStr === null) return;
                    const pitchMessage = window.prompt('Short pitch message for the Brand:', 'We would love to collaborate on "' + btn.dataset.title + '".');
                    if (pitchMessage === null) return;
                    btn.disabled = true;
                    try {
                        const r = await fetch('/api/workflow/brand-campaigns/' + btn.dataset.id + '/pitch', {
                            method: 'POST',
                            credentials: 'same-origin',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({
                                portfolioUrl: portfolioUrl.trim(),
                                quoteInr: Number(quoteStr || 0),
                                pitchMessage: pitchMessage.trim()
                            })
                        });
                        const data = await r.json().catch(() => ({}));
                        if (!r.ok) throw new Error(data.message || 'Pitch failed');
                        btn.textContent = 'Pitched ✓';
                        showStatus(data.message || 'Pitch sent to Brand Applicant Inbox!');
                    } catch (err) {
                        btn.disabled = false;
                        showStatus(err.message, true);
                    }
                });
            });
        } catch (err) {
            list.innerHTML = `<p class="brand-subtitle">${esc(err.message)}</p>`;
        }
    }

    document.getElementById('bp-refresh-btn')?.addEventListener('click', loadBrandCampaigns);
    document.querySelectorAll('[data-view="brand-campaigns"]').forEach(btn => {
        btn.addEventListener('click', loadBrandCampaigns);
    });
    window.addEventListener('ew:events-sync', (ev) => {
        if (ev?.detail?.view === 'brand-campaigns') loadBrandCampaigns();
    });
    loadBrandCampaigns();
})();
