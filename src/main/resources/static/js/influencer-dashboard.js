(() => {
    const castingBox = document.getElementById('inf-casting-opps');
    const studiosBox = document.getElementById('inf-casting-studios');
    const brandBox = document.getElementById('inf-brand-invites');
    const eventBox = document.getElementById('inf-event-invites');
    const refreshBtn = document.getElementById('inf-refresh-btn');

    function esc(t) {
        const d = document.createElement('div');
        d.textContent = t ?? '';
        return d.innerHTML;
    }

    async function api(url, options = {}) {
        const res = await fetch(url, { credentials: 'same-origin', ...options });
        if (res.status === 401 || res.status === 403) {
            window.location.href = '/influencer-login.html';
            throw new Error('Authentication required');
        }
        const data = await res.json().catch(() => ({}));
        if (!res.ok) throw new Error(data.message || data.error || 'Request failed');
        return data;
    }

    async function loadInvitations() {
        try {
            const [opps, apps, brands, events] = await Promise.all([
                api('/api/workflow/opportunities').catch(() => []),
                api('/api/workflow/professional/applications').catch(() => []),
                api('/api/professional/brand-invitations').catch(() => []),
                api('/api/professional/event-invitations').catch(() => [])
            ]);

            if (castingBox) {
                const castingOpps = (opps || []).filter((o) => o.sourceType === 'CASTING');
                const appliedIds = new Set((apps || []).map((a) => String(a.backendProjectId)));
                castingBox.innerHTML = castingOpps.length ? castingBoxHtml(castingOpps, appliedIds)
                    : '<p class="brand-subtitle">No active casting calls posted yet.</p>';

                castingBox.querySelectorAll('[data-cast-apply]').forEach((btn) => {
                    btn.addEventListener('click', async () => {
                        btn.disabled = true;
                        try {
                            await api('/api/workflow/professional/apply', {
                                method: 'POST',
                                headers: { 'Content-Type': 'application/json' },
                                body: JSON.stringify({
                                    projectId: Number(btn.dataset.castApply),
                                    roleName: btn.dataset.role || 'Influencer'
                                })
                            });
                            await loadInvitations();
                        } catch {
                            btn.disabled = false;
                        }
                    });
                });
            }

            if (studiosBox && window.EWCastingShowcase) {
                const appliedIds = new Set((apps || []).map((a) => String(a.backendProjectId)));
                window.EWCastingShowcase.renderStudiosGrid(studiosBox, {
                    allowApply: true,
                    appliedProjectIds: appliedIds,
                    forceRefresh: true,
                    onApplied: loadInvitations
                });
            }

            if (brandBox) {
                brandBox.innerHTML = brands.length ? brands.map((b) => `
                    <div class="verification-item" style="margin-bottom:0.65rem;">
                        <div class="verification-meta">
                            <h3>${esc(b.campaignTitle)} <span class="module-tag">${esc(b.brandName)}</span></h3>
                            <p>${esc(b.shootType)} &bull; ${esc(b.city)} &bull; Budget: INR ${Number(b.budgetPerTalent || 0).toLocaleString('en-IN')}</p>
                            ${b.message ? `<p>${esc(b.message)}</p>` : ''}
                        </div>
                        <div class="verification-actions">
                            <span class="pill pill-${esc(b.status)}">${esc(b.status)}</span>
                            ${b.status === 'PENDING_RESPONSE' ? `
                                <button type="button" class="btn-sm btn-primary" data-brand-resp="ACCEPTED" data-id="${b.id}">Accept</button>
                                <button type="button" class="btn-sm btn-danger" data-brand-resp="DECLINED" data-id="${b.id}">Decline</button>
                            ` : ''}
                        </div>
                    </div>
                `).join('') : '<p class="brand-subtitle">No brand collaboration invitations yet.</p>';

                brandBox.querySelectorAll('[data-brand-resp]').forEach((btn) => {
                    btn.addEventListener('click', async () => {
                        await api(`/api/professional/brand-invitations/${btn.dataset.id}/respond`, {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ status: btn.dataset.brandResp })
                        });
                        loadInvitations();
                    });
                });
            }

            if (eventBox) {
                eventBox.innerHTML = events.length ? events.map((e) => `
                    <div class="verification-item" style="margin-bottom:0.65rem;">
                        <div class="verification-meta">
                            <h3>${esc(e.eventName)} <span class="module-tag">${esc(e.organizerName)}</span></h3>
                            <p>${esc(e.eventDate)} &bull; ${esc(e.location)} &bull; Fee: INR ${Number(e.offeredFee || 0).toLocaleString('en-IN')}</p>
                        </div>
                        <div class="verification-actions">
                            <span class="pill pill-${esc(e.status)}">${esc(e.status)}</span>
                            ${e.status === 'PENDING' ? `
                                <button type="button" class="btn-sm btn-primary" data-event-resp="ACCEPTED" data-id="${e.id}">Accept</button>
                                <button type="button" class="btn-sm btn-danger" data-event-resp="REJECTED" data-id="${e.id}">Decline</button>
                            ` : ''}
                        </div>
                    </div>
                `).join('') : '<p class="brand-subtitle">No event invitations yet.</p>';

                eventBox.querySelectorAll('[data-event-resp]').forEach((btn) => {
                    btn.addEventListener('click', async () => {
                        await api(`/api/professional/event-invitations/${btn.dataset.id}/respond`, {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ status: btn.dataset.eventResp })
                        });
                        loadInvitations();
                    });
                });
            }
        } catch {
            // handled cleanly
        }
    }

    function castingBoxHtml(castingOpps, appliedIds) {
        return castingOpps.map((o) => {
            const isApplied = appliedIds.has(String(o.backendProjectId));
            return `
                <div class="verification-item" style="margin-bottom:0.65rem;">
                    <div class="verification-meta">
                        <h3>${esc(o.title)} <span class="module-tag">${esc(o.category)} &bull; ${esc(o.projectType || 'Casting Call')}</span></h3>
                        <p>${esc(o.company)} &bull; ${esc(o.location || 'India')} &bull; ${esc(o.language || '')} &bull; ${esc(o.budget || 'Paid')}</p>
                        ${o.description ? `<p>${esc(o.description)}</p>` : ''}
                    </div>
                    <div class="verification-actions">
                        ${isApplied
                            ? '<span class="pill pill-ACCEPTED">Applied ✓</span>'
                            : `<button type="button" class="btn-sm btn-primary" data-cast-apply="${o.backendProjectId}" data-role="${esc(o.roleName || o.category)}">Apply Now</button>`}
                    </div>
                </div>
            `;
        }).join('');
    }

    refreshBtn?.addEventListener('click', loadInvitations);
    if (window.EWAuth) {
        window.EWAuth.getReadySession().then((u) => { if (u) loadInvitations(); });
    } else {
        loadInvitations();
    }
})();
