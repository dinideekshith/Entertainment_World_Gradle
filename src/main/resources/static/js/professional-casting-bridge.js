(() => {
    const esc = (v) => String(v ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

    async function api(url, options = {}) {
        const res = await fetch(url, options);
        const ct = res.headers.get('content-type') || '';
        const data = ct.includes('application/json') ? await res.json().catch(() => ({})) : null;
        if (!res.ok) throw new Error(data?.message || `Request failed (${res.status})`);
        return data ?? res;
    }

    let cachedArtistContracts = [];
    let cachedCastingContracts = [];
    let mcFilter = 'ALL';

    function renderMovieContractsModule() {
        const listEl = document.getElementById('movie-contracts-list');
        const badgeEl = document.getElementById('movie-contracts-nav-badge');
        const allItems = [
            ...cachedArtistContracts.map((c) => {
                const status = String(c.contractStatus || 'SENT').toUpperCase();
                const isSigned = ['SIGNED', 'ACTIVE', 'COMPLETED', 'ACCEPTED'].includes(status);
                return {
                    kind: 'ARTIST',
                    id: c.id,
                    title: c.contractTitle || 'Studio Artist Agreement',
                    subtitle: `${c.companyName || 'Studio'} — ${c.projectTitle || 'Movie Project'}`,
                    companyName: c.companyName || 'Studio',
                    projectTitle: c.projectTitle || 'Movie Project',
                    roleName: c.roleName || 'Artist',
                    paymentTerms: c.paymentTerms || 'Standard terms',
                    shootingDates: c.shootingDates || 'TBD',
                    actorSignedAt: c.actorSignedAt || '',
                    amount: c.compensationAmount,
                    meta: `${c.paymentTerms || 'Standard terms'} • Shoot Dates: ${c.shootingDates || 'TBD'}`,
                    conditions: c.workingConditions || '',
                    signedBy: c.actorSignatureName || '',
                    signedData: c.actorSignatureData || '',
                    documentPath: c.documentPath || '',
                    status,
                    isSigned
                };
            }),
            ...cachedCastingContracts.map((c) => {
                const status = String(c.contractStatus || 'SENT').toUpperCase();
                const isSigned = ['SIGNED', 'ACTIVE', 'COMPLETED', 'ACCEPTED'].includes(status);
                return {
                    kind: 'CASTING',
                    id: c.id,
                    title: c.contractNumber || `Contract #${c.id}`,
                    subtitle: c.serviceDetails || 'Movie / Casting Contract',
                    amount: c.agreedAmount,
                    meta: 'Production agreement & fee terms',
                    conditions: '',
                    signedBy: '',
                    documentPath: '',
                    status,
                    isSigned
                };
            })
        ];

        const pendingCount = allItems.filter((x) => !x.isSigned).length;
        if (badgeEl) badgeEl.textContent = String(pendingCount > 0 ? pendingCount : allItems.length);
        if (!listEl) return;

        const q = (document.getElementById('movie-contracts-search')?.value || '').trim().toLowerCase();
        const filtered = allItems.filter((item) => {
            if (mcFilter === 'PENDING' && item.isSigned) return false;
            if (mcFilter === 'SIGNED' && !item.isSigned) return false;
            if (q && ![item.title, item.subtitle, item.meta, item.conditions, item.status].join(' ').toLowerCase().includes(q)) return false;
            return true;
        });

        if (!filtered.length) {
            listEl.innerHTML = '<div class="ew-panel"><p class="ew-app-meta" style="margin:0;">No movie contracts match your filter yet.</p></div>';
            return;
        }

        listEl.innerHTML = filtered.map((c) => `
            <article class="ew-panel ew-bridge-row">
                <div class="ew-bridge-row-info">
                    <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                        <strong>${esc(c.title)}</strong>
                        <span class="ew-badge ${c.isSigned ? 'shortlisted' : 'audition'}">${esc(c.status)}</span>
                    </div>
                    <div class="ew-app-meta" style="margin-top:4px;"><strong>${esc(c.subtitle)}</strong></div>
                    <div class="ew-app-meta">Fee: ₹${Number(c.amount || 0).toLocaleString('en-IN')} • ${esc(c.meta)}</div>
                    ${c.conditions ? `<div class="ew-app-meta">Working Conditions: ${esc(c.conditions)}</div>` : ''}
                    ${c.signedBy ? `<div class="ew-app-meta" style="color:#059669;font-weight:600;margin-top:4px;">✍ Signed as ${esc(c.signedBy)}</div>` : ''}
                    ${c.signedData ? `<div style="margin-top:6px;"><img src="${esc(c.signedData)}" alt="Digital signature" style="max-height:54px;border:1px solid #e2e8f0;border-radius:6px;background:#fff;padding:4px;"></div>` : ''}
                </div>
                <div class="ew-bridge-row-actions">
                    ${c.documentPath ? `<a href="${esc(c.documentPath)}" target="_blank" class="ew-btn ew-btn-outline ew-btn-sm">View Agreement ↗</a>` : ''}
                    ${c.isSigned && c.kind === 'ARTIST' ? `<button type="button" class="ew-btn ew-btn-outline ew-btn-sm mc-pdf-artist" data-id="${c.id}">⬇ Download Signed PDF</button>` : ''}
                    ${!c.isSigned && c.kind === 'ARTIST' ? `<button type="button" class="ew-btn ew-btn-primary ew-btn-sm mc-sign-artist" data-id="${c.id}">Sign Agreement →</button>` : ''}
                    ${!c.isSigned && c.kind === 'CASTING' ? `<button type="button" class="ew-btn ew-btn-primary ew-btn-sm mc-accept-casting" data-id="${c.id}">Accept Contract</button>` : ''}
                </div>
            </article>
        `).join('');

        listEl.querySelectorAll('.mc-pdf-artist').forEach((b) => b.addEventListener('click', () => {
            const contract = allItems.find((x) => x.kind === 'ARTIST' && String(x.id) === String(b.dataset.id));
            if (contract && window.EWInvoicePdf?.downloadSignedContract) {
                window.EWInvoicePdf.downloadSignedContract(contract);
            }
        }));

        listEl.querySelectorAll('.mc-sign-artist').forEach((b) => b.addEventListener('click', () => {
            const contract = allItems.find((x) => x.kind === 'ARTIST' && String(x.id) === String(b.dataset.id));
            if (contract) openDigitalSignatureModal(contract);
        }));

        listEl.querySelectorAll('.mc-accept-casting').forEach((b) => b.addEventListener('click', async () => {
            await api(`/api/platform/contracts/${b.dataset.id}/status`, {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ status: 'ACCEPTED' })
            });
            await loadLiveAuditionsAndContracts();
        }));
    }

    document.getElementById('movie-contracts-filters')?.addEventListener('click', (e) => {
        const chip = e.target.closest('[data-mc-filter]');
        if (!chip) return;
        document.querySelectorAll('#movie-contracts-filters .ew-chip').forEach((c) => c.classList.remove('active'));
        chip.classList.add('active');
        mcFilter = chip.dataset.mcFilter || 'ALL';
        renderMovieContractsModule();
    });
    document.getElementById('movie-contracts-search')?.addEventListener('input', renderMovieContractsModule);
    document.getElementById('movie-contracts-refresh')?.addEventListener('click', loadLiveAuditionsAndContracts);

    function openDigitalSignatureModal(contract) {
        let backdrop = document.getElementById('ew-digital-sig-backdrop');
        if (!backdrop) {
            backdrop = document.createElement('div');
            backdrop.id = 'ew-digital-sig-backdrop';
            document.body.appendChild(backdrop);
        }
        backdrop.style.cssText = 'position:fixed;inset:0;z-index:9995;background:rgba(15,23,42,0.68);display:flex;align-items:center;justify-content:center;padding:16px;';
        backdrop.innerHTML = `
            <div role="dialog" aria-modal="true" style="width:min(100%,540px);background:#ffffff;color:#0f172a;border-radius:16px;box-shadow:0 24px 60px rgba(15,23,42,0.35);overflow:hidden;max-height:92vh;overflow-y:auto;">
                <div style="display:flex;justify-content:space-between;align-items:center;padding:16px 20px;border-bottom:1px solid #e2e8f0;background:#f8fafc;">
                    <h2 style="margin:0;font-size:18px;font-weight:800;">Digital Contract Signature</h2>
                    <button type="button" id="ew-sig-close" aria-label="Close" style="background:none;border:0;font-size:24px;line-height:1;cursor:pointer;color:#475569;">&times;</button>
                </div>
                <div style="padding:18px 20px;display:grid;gap:12px;">
                    <div style="padding:10px 12px;background:#f8fafc;border:1px solid #e2e8f0;border-radius:10px;font-size:13px;">
                        <strong>${esc(contract.title)}</strong>
                        <div class="ew-app-meta">${esc(contract.subtitle)} • Fee: ₹${Number(contract.amount || 0).toLocaleString('en-IN')}</div>
                    </div>
                    <div>
                        <label style="display:block;font-size:13px;font-weight:700;margin-bottom:4px;">Full Legal Name <span style="color:#be123c;">*</span></label>
                        <input type="text" id="ew-sig-name" class="ew-input" placeholder="Enter your full legal name" required>
                    </div>
                    <div>
                        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;">
                            <label style="font-size:13px;font-weight:700;">Draw Your Signature Below <span style="color:#be123c;">*</span></label>
                            <button type="button" id="ew-sig-clear" class="ew-btn ew-btn-outline ew-btn-sm">Clear Pad</button>
                        </div>
                        <canvas id="ew-sig-canvas" width="480" height="150" style="width:100%;height:150px;border:1.5px dashed #94a3b8;border-radius:10px;background:#fff;cursor:crosshair;touch-action:none;"></canvas>
                    </div>
                    <label style="display:flex;align-items:center;gap:8px;font-size:13px;cursor:pointer;">
                        <input type="checkbox" id="ew-sig-agree">
                        <span>I have read the contract terms and agree to sign digitally.</span>
                    </label>
                    <p id="ew-sig-err" class="ew-app-meta" style="color:#be123c;margin:0;" hidden></p>
                    <div style="display:flex;justify-content:flex-end;gap:8px;">
                        <button type="button" id="ew-sig-cancel" class="ew-btn ew-btn-outline ew-btn-sm">Cancel</button>
                        <button type="button" id="ew-sig-submit" class="ew-btn ew-btn-primary ew-btn-sm">Sign &amp; Submit Contract</button>
                    </div>
                </div>
            </div>`;
        backdrop.hidden = false;

        const canvas = document.getElementById('ew-sig-canvas');
        const ctx = canvas.getContext('2d');
        ctx.strokeStyle = '#0f172a';
        ctx.lineWidth = 2.4;
        ctx.lineCap = 'round';
        ctx.lineJoin = 'round';

        let drawing = false;
        let hasDrawn = false;
        const getPos = (ev) => {
            const rect = canvas.getBoundingClientRect();
            const touch = ev.touches ? ev.touches[0] : ev;
            return {
                x: ((touch.clientX - rect.left) / rect.width) * canvas.width,
                y: ((touch.clientY - rect.top) / rect.height) * canvas.height
            };
        };
        const startDraw = (ev) => {
            ev.preventDefault();
            drawing = true;
            const p = getPos(ev);
            ctx.beginPath();
            ctx.moveTo(p.x, p.y);
        };
        const moveDraw = (ev) => {
            if (!drawing) return;
            ev.preventDefault();
            const p = getPos(ev);
            ctx.lineTo(p.x, p.y);
            ctx.stroke();
            hasDrawn = true;
        };
        const endDraw = () => { drawing = false; };

        canvas.addEventListener('mousedown', startDraw);
        canvas.addEventListener('mousemove', moveDraw);
        window.addEventListener('mouseup', endDraw);
        canvas.addEventListener('touchstart', startDraw, { passive: false });
        canvas.addEventListener('touchmove', moveDraw, { passive: false });
        canvas.addEventListener('touchend', endDraw);

        const closeSigModal = () => {
            backdrop.style.display = 'none';
            backdrop.hidden = true;
        };
        document.getElementById('ew-sig-close').onclick = closeSigModal;
        document.getElementById('ew-sig-cancel').onclick = closeSigModal;
        document.getElementById('ew-sig-clear').onclick = () => {
            ctx.clearRect(0, 0, canvas.width, canvas.height);
            hasDrawn = false;
        };

        document.getElementById('ew-sig-submit').onclick = async () => {
            const errEl = document.getElementById('ew-sig-err');
            const submitBtn = document.getElementById('ew-sig-submit');
            const nameVal = (document.getElementById('ew-sig-name')?.value || '').trim();
            const agreed = Boolean(document.getElementById('ew-sig-agree')?.checked);
            errEl.hidden = true;
            if (!nameVal) {
                errEl.textContent = 'Please enter your full legal name.';
                errEl.hidden = false;
                return;
            }
            if (!hasDrawn) {
                errEl.textContent = 'Please draw your digital signature on the signature pad.';
                errEl.hidden = false;
                return;
            }
            if (!agreed) {
                errEl.textContent = 'Please confirm that you agree to sign the contract.';
                errEl.hidden = false;
                return;
            }
            submitBtn.disabled = true;
            submitBtn.textContent = 'Signing...';
            try {
                const signatureDataUrl = canvas.toDataURL('image/png');
                await api(`/api/professional/casting/artist-contracts/${contract.id}/sign`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ signatureName: nameVal, signatureDataUrl })
                });
                closeSigModal();
                await loadLiveAuditionsAndContracts();
            } catch (err) {
                errEl.textContent = err.message || 'Could not sign contract.';
                errEl.hidden = false;
                submitBtn.disabled = false;
                submitBtn.textContent = 'Sign & Submit Contract';
            }
        };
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
            cachedArtistContracts = artistContracts || [];
            cachedCastingContracts = contracts || [];
            renderMovieContractsModule();
            box.innerHTML = `
                <div class="ew-bridge-stack">
                    <div class="ew-panel ew-bridge-card">
                        <div class="ew-bridge-head">
                            <div>
                                <h2 class="ew-section-title">Role Offers &amp; Agreements (${offers.length})</h2>
                                <span class="ew-bridge-sub">Formal role offers, studio contracts, shoot dates &amp; direct chats</span>
                            </div>
                            <button type="button" id="pro-live-refresh" class="ew-btn ew-btn-outline ew-btn-sm">Refresh</button>
                        </div>
                        ${offers.map((o) => `
                            <div class="ew-panel ew-bridge-row" style="margin-top:8px;">
                                <div class="ew-bridge-row-info">
                                    <strong>${esc(o.projectTitle)} — ${esc(o.roleName)}</strong> (${esc(o.companyName)})
                                    <div class="ew-app-meta">Remuneration: ₹${esc(o.remuneration)} (${esc(o.remunerationBasis)}) • Shoot Dates: ${esc(o.shootingDates || 'TBD')} • Status: <strong>${esc(o.status)}</strong></div>
                                    ${o.roleDetails ? `<div class="ew-app-meta">${esc(o.roleDetails)}</div>` : ''}
                                    ${o.workingConditions ? `<div class="ew-app-meta">Terms: ${esc(o.workingConditions)}</div>` : ''}
                                </div>
                                ${o.status === 'OFFER_SENT' ? `
                                    <div class="ew-bridge-row-actions">
                                        <button type="button" class="ew-btn ew-btn-primary ew-btn-sm po-acc" data-id="${o.id}">Accept Offer</button>
                                        <button type="button" class="ew-btn ew-btn-outline ew-btn-sm po-dec" data-id="${o.id}">Decline</button>
                                    </div>` : `<span class="ew-badge shortlisted">${esc(o.status)}</span>`}
                            </div>`).join('') || '<p class="ew-app-meta">No formal role offers received yet.</p>'}

                        <h3 style="margin-top:16px;">Studio Artist Agreements (${artistContracts.length})</h3>
                        ${artistContracts.map((c) => {
                            const signed = ['SIGNED', 'ACTIVE', 'COMPLETED'].includes(String(c.contractStatus || '').toUpperCase());
                            return `
                            <div class="ew-panel ew-bridge-row" style="margin-top:8px;">
                                <div class="ew-bridge-row-info">
                                    <strong>${esc(c.contractTitle)}</strong> (${esc(c.companyName)} — ${esc(c.projectTitle)})
                                    <div class="ew-app-meta">Fee: ₹${esc(c.compensationAmount)} • ${esc(c.paymentTerms || '')} • Dates: ${esc(c.shootingDates || 'TBD')} [<strong>${esc(c.contractStatus)}</strong>]</div>
                                    ${c.workingConditions ? `<div class="ew-app-meta">Working Conditions: ${esc(c.workingConditions)}</div>` : ''}
                                    ${c.actorSignatureName ? `<div class="ew-app-meta">✍ Signed as ${esc(c.actorSignatureName)}</div>` : ''}
                                </div>
                                <div class="ew-bridge-row-actions">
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
                    </div>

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
