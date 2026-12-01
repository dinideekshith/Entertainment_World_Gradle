(() => {
    const esc = (v) => String(v ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

    async function api(url, options = {}) {
        const res = await fetch(url, options);
        const ct = res.headers.get('content-type') || '';
        const data = ct.includes('application/json') ? await res.json().catch(() => ({})) : null;
        if (!res.ok) throw new Error(data?.message || `Request failed (${res.status})`);
        return data ?? res;
    }

    async function loadLiveAuditionsAndContracts() {
        const box = document.getElementById('pro-live-casting-panel');
        if (!box) return;
        try {
            const [auditions, contracts, notifs] = await Promise.all([
                api('/api/professional/casting/auditions'),
                api('/api/professional/casting/contracts'),
                api('/api/professional/casting/notifications')
            ]);
            box.innerHTML = `
                <div class="ew-bridge-stack">
                    <div class="ew-panel ew-bridge-card">
                        <div class="ew-bridge-head">
                            <div>
                                <h2 class="ew-section-title">Live Studio Audition Invitations</h2>
                                <span class="ew-bridge-sub">Direct audition slots &amp; schedules from casting studios</span>
                            </div>
                            <div class="ew-bridge-head-actions">
                                <span class="ew-bridge-count">${auditions.length}</span>
                                <button type="button" id="pro-live-refresh" class="ew-btn ew-btn-outline ew-btn-sm">Refresh</button>
                            </div>
                        </div>
                        <div class="ew-bridge-list">
                            ${auditions.map((a) => `
                                <div class="ew-panel ew-bridge-row">
                                    <div class="ew-bridge-row-info">
                                        <strong>${esc(a.projectTitle)}</strong>
                                        <span class="ew-app-meta">${esc(a.companyName)} • ${esc(a.auditionDate)} ${esc(a.auditionTime)} • ${esc(a.auditionMode)}</span>
                                        <div class="ew-app-meta">${esc(a.locationOrLink || 'Studio / Online')} • <span class="ew-badge audition">${esc(a.status)}</span></div>
                                    </div>
                                    ${a.status === 'INVITED' || a.status === 'SCHEDULED' ? `
                                        <div class="ew-bridge-row-actions">
                                            <button type="button" class="ew-btn ew-btn-primary ew-btn-sm pa-acc" data-id="${a.id}">Accept</button>
                                            <button type="button" class="ew-btn ew-btn-outline ew-btn-sm pa-dec" data-id="${a.id}">Decline</button>
                                        </div>` : ''}
                                </div>`).join('') || '<div class="ew-bridge-empty">No live studio audition invitations yet.</div>'}
                        </div>
                    </div>

                    <div class="ew-bridge-grid-2">
                        <div class="ew-panel ew-bridge-card">
                            <div class="ew-bridge-head">
                                <div>
                                    <h3>My Casting Contracts</h3>
                                    <span class="ew-bridge-sub">Production agreements &amp; fee terms</span>
                                </div>
                                <span class="ew-bridge-count">${contracts.length}</span>
                            </div>
                            <div class="ew-bridge-list">
                                ${contracts.map((c) => `
                                    <div class="ew-panel ew-bridge-row">
                                        <div class="ew-bridge-row-info">
                                            <strong>${esc(c.contractNumber)}</strong>
                                            <span class="ew-app-meta">${esc(c.serviceDetails)} • ₹${Number(c.agreedAmount || 0).toLocaleString('en-IN')}</span>
                                            <div><span class="ew-badge ${c.contractStatus === 'ACCEPTED' ? 'shortlisted' : 'audition'}">${esc(c.contractStatus)}</span></div>
                                        </div>
                                        ${c.contractStatus === 'SENT' ? `<button type="button" class="ew-btn ew-btn-primary ew-btn-sm pc-acc" data-id="${c.id}">Accept Contract</button>` : ''}
                                    </div>`).join('') || '<div class="ew-bridge-empty">No casting contracts yet.</div>'}
                            </div>
                        </div>

                        <div class="ew-panel ew-bridge-card">
                            <div class="ew-bridge-head">
                                <div>
                                    <h3>Casting Notifications</h3>
                                    <span class="ew-bridge-sub">Audition schedules, casting application updates &amp; contract alerts</span>
                                </div>
                                <span class="ew-bridge-count">${notifs.length}</span>
                            </div>
                            <div class="ew-bridge-notif-list">
                                ${notifs.slice(0, 8).map((n) => `
                                    <div class="ew-bridge-notif-item">
                                        <strong>${esc(n.title)}</strong>
                                        <p>${esc(n.message)}</p>
                                    </div>`).join('') || '<div class="ew-bridge-empty">No notifications yet.</div>'}
                            </div>
                        </div>
                    </div>

                    <div class="ew-panel ew-bridge-card">
                        <div class="ew-bridge-head">
                            <div>
                                <h3>Discover Service Vendors</h3>
                                <span class="ew-bridge-sub">Book Camera, Audio, Makeup, Lighting &amp; Studio partners for self-tapes or shoots</span>
                            </div>
                        </div>
                        <div class="ew-bridge-search-bar">
                            <input id="pro-ven-cat" class="ew-input" placeholder="Category (Camera, Audio, Makeup...)">
                            <input id="pro-ven-city" class="ew-input" placeholder="City">
                            <button type="button" id="pro-ven-search-btn" class="ew-btn ew-btn-primary ew-btn-sm">Search Vendors</button>
                        </div>
                        <div id="pro-ven-results"></div>
                    </div>
                </div>`;
            document.getElementById('pro-ven-search-btn')?.addEventListener('click', async () => {
                const params = new URLSearchParams();
                const c = document.getElementById('pro-ven-cat').value.trim();
                const l = document.getElementById('pro-ven-city').value.trim();
                if (c) params.set('category', c);
                if (l) params.set('city', l);
                const [vendors, myEnqs] = await Promise.all([
                    api(`/api/professional/vendors/search?${params.toString()}`),
                    api('/api/professional/vendors/enquiries')
                ]);
                const rEl = document.getElementById('pro-ven-results');
                rEl.innerHTML = (vendors.map((v) => `
                    <div class="ew-panel" style="padding:10px;margin-top:8px;display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px;">
                        <div><strong>${esc(v.businessName)}</strong> (${esc(v.vendorCategory)} • ${esc(v.city || '')}) — Starting ₹${v.startingPrice}</div>
                        <div style="display:flex;gap:6px;">
                            <button type="button" class="ew-btn ew-btn-primary ew-btn-sm pv-enq" data-id="${v.vendorId}" data-name="${esc(v.businessName)}">Send Enquiry</button>
                            <button type="button" class="ew-btn ew-btn-outline ew-btn-sm pv-wish" data-id="${v.vendorId}" data-name="${esc(v.businessName)}" data-sub="${esc(v.vendorCategory)}">Shortlist</button>
                        </div>
                    </div>`).join('') || '<p class="ew-app-meta">No vendors matched.</p>')
                    + `<h4 style="margin-top:12px;">My Vendor Enquiries (${myEnqs.length})</h4>`
                    + (myEnqs.map((e) => `<div style="padding:4px 0;"><small><strong>${esc(e.bookingCode)}</strong> — ${esc(e.vendorName)} (${esc(e.eventDate)}) [${esc(e.status)}]</small></div>`).join('') || '<p class="ew-app-meta">No enquiries sent yet.</p>');
                rEl.querySelectorAll('.pv-enq').forEach((b) => b.addEventListener('click', async () => {
                    const dt = prompt(`Required Date (YYYY-MM-DD) for ${b.dataset.name}:`, new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10));
                    if (!dt) return;
                    const req = prompt('Service Requirements:', 'Portfolio / shoot support');
                    if (req === null) return;
                    await api(`/api/professional/vendors/${b.dataset.id}/enquiry`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ eventDate: dt, requirements: req, eventName: 'Professional Shoot' }) });
                    document.getElementById('pro-ven-search-btn').click();
                }));
                rEl.querySelectorAll('.pv-wish').forEach((b) => b.addEventListener('click', async () => {
                    try {
                        await api('/api/professional/vendors/wishlist', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ targetId: Number(b.dataset.id), title: b.dataset.name, subtitle: b.dataset.sub }) });
                        alert('Shortlisted!');
                    } catch (err) { alert(err.message); }
                }));
            });
            document.getElementById('pro-live-refresh')?.addEventListener('click', loadLiveAuditionsAndContracts);
            box.querySelectorAll('.pa-acc').forEach((b) => b.addEventListener('click', async () => {
                await api(`/api/professional/casting/auditions/${b.dataset.id}/respond`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'ACCEPT' }) });
                loadLiveAuditionsAndContracts();
            }));
            box.querySelectorAll('.pa-dec').forEach((b) => b.addEventListener('click', async () => {
                const reason = prompt('Optional decline reason:', 'Schedule conflict') || '';
                await api(`/api/professional/casting/auditions/${b.dataset.id}/respond`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'DECLINE', reason }) });
                loadLiveAuditionsAndContracts();
            }));
            box.querySelectorAll('.pc-acc').forEach((b) => b.addEventListener('click', async () => {
                await api(`/api/platform/contracts/${b.dataset.id}/status`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ status: 'ACCEPTED' }) });
                loadLiveAuditionsAndContracts();
            }));
        } catch {
            // Ignore if not signed in as ACTOR
        }
    }

    loadLiveAuditionsAndContracts();
})();
