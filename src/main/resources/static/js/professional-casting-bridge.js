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
            const [auditions, contracts, notifs, offers, artistContracts, studioMessages, shootSchedules] = await Promise.all([
                api('/api/professional/casting/auditions'),
                api('/api/professional/casting/contracts'),
                api('/api/professional/casting/notifications'),
                api('/api/professional/casting/offers').catch(() => []),
                api('/api/professional/casting/artist-contracts').catch(() => []),
                api('/api/professional/casting/studio-messages').catch(() => []),
                api('/api/professional/casting/shoot-schedules').catch(() => [])
            ]);
            box.innerHTML = `
                <div class="ew-panel" style="margin-bottom:16px;">
                    <div class="ew-section-head">
                        <h2 class="ew-section-title">Role Offers &amp; Agreements (${offers.length})</h2>
                        <button type="button" id="pro-live-refresh" class="ew-btn ew-btn-outline ew-btn-sm">Refresh</button>
                    </div>
                    ${offers.map((o) => `
                        <div class="ew-panel" style="padding:12px;margin-top:8px;display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:10px;">
                            <div>
                                <strong>${esc(o.projectTitle)} — ${esc(o.roleName)}</strong> (${esc(o.companyName)})
                                <div class="ew-app-meta">Remuneration: ₹${esc(o.remuneration)} (${esc(o.remunerationBasis)}) • Shoot Dates: ${esc(o.shootingDates || 'TBD')} • Status: <strong>${esc(o.status)}</strong></div>
                                ${o.roleDetails ? `<div class="ew-app-meta">${esc(o.roleDetails)}</div>` : ''}
                                ${o.workingConditions ? `<div class="ew-app-meta">Terms: ${esc(o.workingConditions)}</div>` : ''}
                            </div>
                            ${o.status === 'OFFER_SENT' ? `
                                <div style="display:flex;gap:6px;">
                                    <button type="button" class="ew-btn ew-btn-primary ew-btn-sm po-acc" data-id="${o.id}">Accept Offer</button>
                                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm po-dec" data-id="${o.id}">Decline</button>
                                </div>` : `<span class="ew-badge shortlisted">${esc(o.status)}</span>`}
                        </div>`).join('') || '<p class="ew-app-meta">No formal role offers received yet.</p>'}

                    <h3 style="margin-top:16px;">Studio Artist Agreements (${artistContracts.length})</h3>
                    ${artistContracts.map((c) => {
                        const signed = ['SIGNED', 'ACTIVE', 'COMPLETED'].includes(String(c.contractStatus || '').toUpperCase());
                        return `
                        <div class="ew-panel" style="padding:12px;margin-top:8px;display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:10px;">
                            <div>
                                <strong>${esc(c.contractTitle)}</strong> (${esc(c.companyName)} — ${esc(c.projectTitle)})
                                <div class="ew-app-meta">Fee: ₹${esc(c.compensationAmount)} • ${esc(c.paymentTerms || '')} • Dates: ${esc(c.shootingDates || 'TBD')} [<strong>${esc(c.contractStatus)}</strong>]</div>
                                ${c.workingConditions ? `<div class="ew-app-meta">Working Conditions: ${esc(c.workingConditions)}</div>` : ''}
                                ${c.actorSignatureName ? `<div class="ew-app-meta">✍ Signed as ${esc(c.actorSignatureName)}</div>` : ''}
                            </div>
                            <div style="display:flex;gap:6px;flex-wrap:wrap;">
                                ${c.documentPath ? `<a href="${esc(c.documentPath)}" target="_blank" class="ew-btn ew-btn-outline ew-btn-sm">View Agreement ↗</a>` : ''}
                                ${!signed ? `<button type="button" class="ew-btn ew-btn-primary ew-btn-sm pac-sign" data-id="${c.id}">Sign Agreement →</button>` : ''}
                            </div>
                        </div>`;
                    }).join('') || '<p class="ew-app-meta">No studio agreements issued yet.</p>'}

                    <h3 style="margin-top:16px;">Confirmed Shooting Schedules (${shootSchedules.length})</h3>
                    ${shootSchedules.map((s) => `
                        <div class="ew-panel" style="padding:10px;margin-top:8px;">
                            <strong>${esc(s.projectTitle)}</strong> — ${esc(s.sceneTitle || 'Shoot Day')} • ${esc(s.shootDate)} (${esc(s.callTime)} - ${esc(s.wrapTime)})
                            <div class="ew-app-meta">📍 ${esc(s.location || 'TBD')} • Status: <strong>${esc(s.status)}</strong></div>
                        </div>`).join('') || '<p class="ew-app-meta">No assigned shoot dates scheduled yet.</p>'}

                    <h3 style="margin-top:16px;">Direct Studio Chats &amp; Project Messages (${studioMessages.length})</h3>
                    <div id="pro-studio-chat-list">
                        ${studioMessages.slice(0, 10).map((m) => `
                            <div style="padding:8px 10px;border:1px solid #eee;border-radius:10px;margin-top:6px;">
                                <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
                                    <strong>${esc(m.companyName)} — ${esc(m.subject)}</strong>
                                    <span class="module-tag">${m.senderRole === 'ACTOR' ? 'You Sent' : 'Studio'} • ${esc(m.projectTitle)}</span>
                                </div>
                                <div class="ew-app-meta">${esc(m.messageBody)}</div>
                                ${m.attachmentUrl ? `<div><a href="${esc(m.attachmentUrl)}" target="_blank" class="ew-app-meta">📎 ${esc(m.attachmentName || 'Attachment')} ↗</a></div>` : ''}
                                <div style="margin-top:6px;display:flex;gap:6px;">
                                    <input type="text" class="ew-input pro-reply-input" placeholder="Reply to ${esc(m.companyName)}..." style="flex:1;padding:6px 10px;">
                                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm pro-reply-btn" data-cid="${m.companyId}" data-pid="${m.projectId || ''}" data-subj="Re: ${esc(m.subject)}">Reply</button>
                                </div>
                            </div>`).join('') || '<p class="ew-app-meta">No direct studio messages yet.</p>'}
                    </div>

                    <h3 style="margin-top:16px;">Live Studio Audition Invitations (${auditions.length})</h3>
                    ${auditions.map((a) => `
                        <div class="ew-panel" style="padding:10px;margin-top:8px;display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px;">
                            <div>
                                <strong>${esc(a.projectTitle)}</strong> (${esc(a.companyName)}) — ${esc(a.auditionDate)} ${esc(a.auditionTime)} (${esc(a.auditionMode)})
                                <div class="ew-app-meta">${esc(a.locationOrLink)} • Status: <strong>${esc(a.status)}</strong></div>
                            </div>
                            ${a.status === 'INVITED' || a.status === 'SCHEDULED' ? `
                                <div style="display:flex;gap:6px;">
                                    <button type="button" class="ew-btn ew-btn-primary ew-btn-sm pa-acc" data-id="${a.id}">Accept</button>
                                    <button type="button" class="ew-btn ew-btn-outline ew-btn-sm pa-dec" data-id="${a.id}">Decline</button>
                                </div>` : ''}
                        </div>`).join('') || '<p class="ew-app-meta">No live studio audition invitations yet.</p>'}
                    <h3 style="margin-top:16px;">My Casting Contracts (${contracts.length})</h3>
                    ${contracts.map((c) => `
                        <div class="ew-panel" style="padding:10px;margin-top:8px;display:flex;justify-content:space-between;align-items:center;">
                            <div><strong>${esc(c.contractNumber)}</strong> — ${esc(c.serviceDetails)} • ₹${c.agreedAmount} [<strong>${esc(c.contractStatus)}</strong>]</div>
                            ${c.contractStatus === 'SENT' ? `<button type="button" class="ew-btn ew-btn-primary ew-btn-sm pc-acc" data-id="${c.id}">Accept Contract</button>` : ''}
                        </div>`).join('') || '<p class="ew-app-meta">No casting contracts yet.</p>'}
                    <h3 style="margin-top:16px;">Casting Notifications (${notifs.length})</h3>
                    ${notifs.slice(0, 8).map((n) => `<div style="padding:6px 0;border-bottom:1px solid #eee;"><strong>${esc(n.title)}</strong> — <small>${esc(n.message)}</small></div>`).join('') || '<p class="ew-app-meta">No notifications.</p>'}
                    <h3 style="margin-top:18px;">Discover Service Vendors (Camera, Audio, Makeup, Studio)</h3>
                    <div style="display:flex;gap:8px;flex-wrap:wrap;margin:8px 0;">
                        <input id="pro-ven-cat" class="ew-input" placeholder="Category (Camera, Audio, Makeup...)" style="max-width:220px;">
                        <input id="pro-ven-city" class="ew-input" placeholder="City" style="max-width:160px;">
                        <button type="button" id="pro-ven-search-btn" class="ew-btn ew-btn-primary ew-btn-sm">Search Vendors</button>
                    </div>
                    <div id="pro-ven-results"></div>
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
            box.querySelectorAll('.po-acc').forEach((b) => b.addEventListener('click', async () => {
                await api(`/api/professional/casting/offers/${b.dataset.id}/respond`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'ACCEPT' }) });
                loadLiveAuditionsAndContracts();
            }));
            box.querySelectorAll('.po-dec').forEach((b) => b.addEventListener('click', async () => {
                const note = prompt('Optional decline note:', 'Unavailable for shoot dates') || '';
                await api(`/api/professional/casting/offers/${b.dataset.id}/respond`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'DECLINE', note }) });
                loadLiveAuditionsAndContracts();
            }));
            box.querySelectorAll('.pac-sign').forEach((b) => b.addEventListener('click', async () => {
                const signatureName = prompt('Type your full legal name to digitally sign this agreement:');
                if (!signatureName || !signatureName.trim()) return;
                await api(`/api/professional/casting/artist-contracts/${b.dataset.id}/sign`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ signatureName: signatureName.trim() }) });
                loadLiveAuditionsAndContracts();
            }));
            box.querySelectorAll('.pro-reply-btn').forEach((b) => b.addEventListener('click', async () => {
                const input = b.parentElement.querySelector('.pro-reply-input');
                const messageBody = (input?.value || '').trim();
                if (!messageBody) return;
                await api('/api/professional/casting/studio-messages', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        companyId: Number(b.dataset.cid),
                        projectId: b.dataset.pid ? Number(b.dataset.pid) : null,
                        subject: b.dataset.subj || 'Actor Reply',
                        messageBody
                    })
                });
                loadLiveAuditionsAndContracts();
            }));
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
