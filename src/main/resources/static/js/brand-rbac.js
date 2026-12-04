(() => {
    if (window.__ewBrandRbacInit) return;
    window.__ewBrandRbacInit = true;

    let me = null;

    function esc(v) {
        return String(v ?? '').replace(/[&<>"']/g, (m) => ({
            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
        }[m]));
    }

    async function api(url, opts = {}) {
        const res = await fetch(url, { credentials: 'same-origin', ...opts });
        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            throw new Error(data.message || data.error || `Request failed (${res.status})`);
        }
        return data;
    }

    function roleColor(role) {
        switch (role) {
            case 'ADMIN': return { bg: 'rgba(99,102,241,0.16)', fg: '#a5b4fc', border: 'rgba(99,102,241,0.45)' };
            case 'EDITOR': return { bg: 'rgba(16,185,129,0.16)', fg: '#6ee7b7', border: 'rgba(16,185,129,0.45)' };
            case 'APPROVER': return { bg: 'rgba(245,158,11,0.16)', fg: '#fcd34d', border: 'rgba(245,158,11,0.45)' };
            case 'CAMPAIGN_MANAGER': return { bg: 'rgba(14,165,233,0.16)', fg: '#7dd3fc', border: 'rgba(14,165,233,0.45)' };
            case 'FINANCE_MANAGER': return { bg: 'rgba(168,85,247,0.16)', fg: '#d8b4fe', border: 'rgba(168,85,247,0.45)' };
            case 'TALENT_SCOUT': return { bg: 'rgba(236,72,153,0.16)', fg: '#f9a8d4', border: 'rgba(236,72,153,0.45)' };
            case 'CONTENT_REVIEWER': return { bg: 'rgba(249,115,22,0.16)', fg: '#fdba74', border: 'rgba(249,115,22,0.45)' };
            default: return { bg: 'rgba(148,163,184,0.18)', fg: '#cbd5e1', border: 'rgba(148,163,184,0.45)' };
        }
    }

    function applyUiGuardrails(role) {
        const isAdmin = role === 'ADMIN';
        const isEditor = role === 'EDITOR';
        const isApprover = role === 'APPROVER';
        const isViewer = role === 'VIEWER';
        const isFinanceManager = role === 'FINANCE_MANAGER';
        const isContentReviewer = role === 'CONTENT_REVIEWER';

        const hideSelectors = [];
        if (!isAdmin) {
            hideSelectors.push(
                '[data-page="team-seats"]',
                '[data-page="subscription"]',
                '#editCompanyNav',
                '.brand-pass-pill'
            );
        }
        if (isViewer || isApprover || isFinanceManager || isContentReviewer) {
            hideSelectors.push('[data-page="messages"]');
        }

        hideSelectors.forEach((sel) => {
            document.querySelectorAll(sel).forEach((el) => {
                el.style.display = 'none';
            });
        });

        const header = document.querySelector('header.top');
        const c = roleColor(role);
        if (header && !document.getElementById('ew-rbac-badge')) {
            const badge = document.createElement('span');
            badge.id = 'ew-rbac-badge';
            badge.style.cssText = `display:inline-flex;align-items:center;gap:6px;padding:5px 11px;border-radius:999px;font-size:12px;font-weight:700;background:${c.bg};color:${c.fg};border:1px solid ${c.border};margin-left:10px;`;
            badge.textContent = `Role: ${role}`;
            const target = header.querySelector('div') || header;
            target.appendChild(badge);
        }
        const heroRoleBadge = document.getElementById('ovHeroRoleBadge');
        if (heroRoleBadge) {
            heroRoleBadge.textContent = `Role: ${role}`;
            heroRoleBadge.style.background = c.bg;
            heroRoleBadge.style.color = c.fg;
            heroRoleBadge.style.borderColor = c.border;
        }

        const main = document.getElementById('workspaceMain');
        if (main && isViewer && !document.getElementById('ew-viewer-banner')) {
            const banner = document.createElement('div');
            banner.id = 'ew-viewer-banner';
            banner.style.cssText = 'margin:10px 0 14px;padding:10px 14px;border-radius:10px;background:rgba(148,163,184,0.14);border:1px solid rgba(148,163,184,0.35);font-size:13px;color:#e2e8f0;';
            banner.innerHTML = '<strong>Viewer Mode (Read-Only):</strong> You can monitor Dashboard KPIs, Analytics, Campaign Status, and Invoices. Editing, messaging, and approvals are disabled.';
            header?.insertAdjacentElement('afterend', banner);
        }

        if (main && isAdmin && (!me.isProfileComplete || !me.subscriptionSelected) && !document.getElementById('ew-onboarding-banner')) {
            const ob = document.createElement('div');
            ob.id = 'ew-onboarding-banner';
            ob.style.cssText = 'margin:10px 0 14px;padding:12px 16px;border-radius:12px;background:rgba(99,102,241,0.14);border:1px solid rgba(99,102,241,0.4);font-size:13px;color:#e0e7ff;display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap;';
            ob.innerHTML = `
                <div><strong>Workspace Onboarding:</strong> Complete your Company Profile and select a Subscription Plan to unlock full team &amp; campaign capacity.</div>
                <div style="display:flex;gap:8px;">
                    ${!me.isProfileComplete ? '<button type="button" onclick="setPage(\'company\')" style="padding:6px 12px;border-radius:8px;border:none;background:#4f46e5;color:#fff;font-weight:600;cursor:pointer;">Setup Company</button>' : ''}
                    ${!me.subscriptionSelected ? '<button type="button" onclick="setPage(\'subscription\')" style="padding:6px 12px;border-radius:8px;border:1px solid #818cf8;background:transparent;color:#c7d2fe;font-weight:600;cursor:pointer;">Choose Plan</button>' : ''}
                </div>
            `;
            header?.insertAdjacentElement('afterend', ob);
        }

        if (!isAdmin) {
            const companySection = document.querySelector('[data-section="company"], #page-company');
            if (companySection) {
                companySection.querySelectorAll('button[type="submit"], input, select, textarea').forEach((el) => {
                    el.disabled = true;
                });
            }
        }
        if (isViewer || isApprover || isFinanceManager || isContentReviewer) {
            document.querySelectorAll('#postCampaignForm button[type="submit"], #uploadPromoVideoBtn, #addPromoVideoBtn').forEach((el) => {
                el.disabled = true;
                el.style.opacity = '0.45';
                el.title = `Blocked for ${role} role`;
            });
        }
    }

    function workflowStatusBadge(status) {
        const s = String(status || 'DRAFT').toUpperCase();
        const map = {
            DRAFT: '#64748b',
            IN_REVIEW: '#d97706',
            CHANGES_REQUESTED: '#dc2626',
            APPROVED: '#0284c7',
            LIVE: '#16a34a',
            COMPLETED_PAID: '#7c3aed'
        };
        const color = map[s] || '#475569';
        return `<span style="display:inline-block;padding:3px 9px;border-radius:999px;font-size:11px;font-weight:700;background:${color}22;color:${color};border:1px solid ${color}66;">${esc(s)}</span>`;
    }

    async function renderCampaignWorkflowPanel() {
        const container = document.getElementById('page-campaigns')
            || document.querySelector('[data-section="campaigns"]')
            || document.querySelector('.campaigns-section');
        if (!container || !me) return;

        let panel = document.getElementById('ew-campaign-workflow-panel');
        if (!panel) {
            panel = document.createElement('div');
            panel.id = 'ew-campaign-workflow-panel';
            panel.style.cssText = 'margin-top:18px;padding:18px;border-radius:14px;background:rgba(15,23,42,0.75);border:1px solid rgba(148,163,184,0.22);color:#f8fafc;';
            container.prepend(panel);
        }

        panel.innerHTML = `<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;">
            <div>
                <h3 style="margin:0;font-size:16px;">Campaign Approval Workflow</h3>
                <div style="font-size:12px;color:#94a3b8;">Draft (Editor) → In Review (Approver) → Changes Requested / Approved → Live (Admin) → Completed / Paid (Admin)</div>
            </div>
            <button type="button" id="ew-wf-refresh" style="padding:6px 12px;border-radius:8px;border:1px solid #475569;background:transparent;color:#e2e8f0;cursor:pointer;font-size:12px;">Refresh</button>
        </div>
        <div id="ew-wf-list" style="display:grid;gap:10px;">Loading campaigns...</div>`;

        document.getElementById('ew-wf-refresh')?.addEventListener('click', renderCampaignWorkflowPanel);

        try {
            const list = await api(`/api/v1/brand/${me.brandId}/campaigns`);
            const listEl = document.getElementById('ew-wf-list');
            if (!list.length) {
                listEl.innerHTML = '<div style="font-size:13px;color:#94a3b8;">No campaigns yet.</div>';
                return;
            }
            const role = me.workspaceRole;
            listEl.innerHTML = list.map((c) => {
                const st = String(c.status || 'DRAFT').toUpperCase();
                const btns = [];
                if ((st === 'DRAFT' || st === 'CHANGES_REQUESTED') && (role === 'EDITOR' || role === 'CAMPAIGN_MANAGER' || role === 'ADMIN')) {
                    btns.push(`<button data-wf-action="submit-review" data-id="${c.id}" style="padding:6px 11px;border-radius:8px;border:none;background:#f59e0b;color:#0f172a;font-weight:700;font-size:12px;cursor:pointer;">Submit for Review</button>`);
                }
                if (st === 'IN_REVIEW' && (role === 'APPROVER' || role === 'CONTENT_REVIEWER' || role === 'ADMIN')) {
                    btns.push(`<button data-wf-action="request-changes" data-id="${c.id}" style="padding:6px 11px;border-radius:8px;border:1px solid #ef4444;background:transparent;color:#fca5a5;font-weight:600;font-size:12px;cursor:pointer;">Request Changes</button>`);
                    if (role === 'APPROVER' || role === 'ADMIN') {
                        btns.push(`<button data-wf-action="approve" data-id="${c.id}" style="padding:6px 11px;border-radius:8px;border:none;background:#0ea5e9;color:#fff;font-weight:700;font-size:12px;cursor:pointer;">Approve</button>`);
                    }
                }
                if (st === 'APPROVED' && role === 'ADMIN') {
                    btns.push(`<button data-wf-action="publish" data-id="${c.id}" style="padding:6px 11px;border-radius:8px;border:none;background:#16a34a;color:#fff;font-weight:700;font-size:12px;cursor:pointer;">Final Publish (Live)</button>`);
                }
                if ((st === 'LIVE' || st === 'ACCEPTING_APPLICATIONS') && (role === 'ADMIN' || role === 'FINANCE_MANAGER')) {
                    btns.push(`<button data-wf-action="release-payout" data-id="${c.id}" style="padding:6px 11px;border-radius:8px;border:none;background:#7c3aed;color:#fff;font-weight:700;font-size:12px;cursor:pointer;">Release Payout (Razorpay)</button>`);
                }
                return `<div style="padding:12px 14px;border-radius:10px;background:rgba(30,41,59,0.75);border:1px solid rgba(148,163,184,0.18);display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;">
                    <div>
                        <div style="font-weight:700;font-size:14px;">${esc(c.title || 'Untitled Campaign')} ${workflowStatusBadge(st)}</div>
                        <div style="font-size:12px;color:#94a3b8;margin-top:4px;">Budget/Talent: ₹${esc(c.budgetPerTalent || 0)} • ${esc(c.shootCity || 'Remote')}</div>
                        ${c.reviewNotes ? `<div style="font-size:12px;color:#fcd34d;margin-top:4px;">Review Note: ${esc(c.reviewNotes)}</div>` : ''}
                    </div>
                    <div style="display:flex;gap:8px;flex-wrap:wrap;">${btns.join('') || '<span style="font-size:11px;color:#64748b;">No workflow actions for your role</span>'}</div>
                </div>`;
            }).join('');

            listEl.querySelectorAll('[data-wf-action]').forEach((btn) => {
                btn.addEventListener('click', async () => {
                    const id = btn.getAttribute('data-id');
                    const action = btn.getAttribute('data-wf-action');
                    let body = undefined;
                    if (action === 'request-changes') {
                        const notes = prompt('Enter revision notes for the Editor:');
                        if (notes === null) return;
                        body = JSON.stringify({ notes });
                    }
                    try {
                        await api(`/api/v1/brand/${me.brandId}/campaigns/${id}/${action}`, {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/json' },
                            body
                        });
                        renderCampaignWorkflowPanel();
                        if (me.workspaceRole === 'ADMIN') renderAdminGovernancePanel();
                    } catch (err) {
                        alert(err.message);
                    }
                });
            });
        } catch (err) {
            const listEl = document.getElementById('ew-wf-list');
            if (listEl) listEl.innerHTML = `<div style="color:#f87171;font-size:13px;">${esc(err.message)}</div>`;
        }
    }

    async function renderAdminGovernancePanel() {
        if (!me || me.workspaceRole !== 'ADMIN') return;
        const container = document.getElementById('page-team-seats')
            || document.querySelector('[data-section="team-seats"]');
        if (!container) return;

        let panel = document.getElementById('ew-admin-governance-panel');
        if (!panel) {
            panel = document.createElement('div');
            panel.id = 'ew-admin-governance-panel';
            panel.style.cssText = 'margin-bottom:18px;padding:18px;border-radius:14px;background:rgba(15,23,42,0.8);border:1px solid rgba(99,102,241,0.35);color:#f8fafc;';
            container.prepend(panel);
        }

        panel.innerHTML = `
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:14px;">
                <div>
                    <h3 style="margin:0;font-size:17px;">Team &amp; Permissions (Admin Only)</h3>
                    <div id="ew-admin-seat-meta" style="font-size:12px;color:#a5b4fc;margin-top:2px;">Loading seats...</div>
                </div>
            </div>
            <form id="ew-invite-form" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:10px;margin-bottom:16px;padding:12px;border-radius:10px;background:rgba(30,41,59,0.75);">
                <input id="ew-invite-email" type="email" required placeholder="Teammate Email" style="padding:8px 10px;border-radius:8px;border:1px solid #475569;background:#0f172a;color:#fff;">
                <input id="ew-invite-name" type="text" placeholder="Full Name" style="padding:8px 10px;border-radius:8px;border:1px solid #475569;background:#0f172a;color:#fff;">
                <select id="ew-invite-role" style="padding:8px 10px;border-radius:8px;border:1px solid #475569;background:#0f172a;color:#fff;">
                    <option value="EDITOR">Editor</option>
                    <option value="APPROVER">Approver</option>
                    <option value="VIEWER">Viewer</option>
                    <option value="CAMPAIGN_MANAGER">Campaign Manager</option>
                    <option value="FINANCE_MANAGER">Finance Manager</option>
                    <option value="TALENT_SCOUT">Talent Scout</option>
                    <option value="CONTENT_REVIEWER">Content Reviewer</option>
                    <option value="ADMIN">Admin (max 2)</option>
                </select>
                <button type="submit" style="padding:8px 14px;border-radius:8px;border:none;background:#4f46e5;color:#fff;font-weight:700;cursor:pointer;">Invite Member</button>
            </form>
            <div id="ew-invite-result" style="display:none;margin-bottom:14px;padding:10px 12px;border-radius:8px;background:rgba(16,185,129,0.14);border:1px solid rgba(16,185,129,0.4);font-size:12px;"></div>
            <div id="ew-team-table" style="margin-bottom:18px;">Loading team...</div>
            <h4 style="margin:0 0 8px;font-size:14px;color:#cbd5e1;">Workspace Audit Trail</h4>
            <div id="ew-audit-table" style="max-height:240px;overflow:auto;">Loading audit logs...</div>
        `;

        document.getElementById('ew-invite-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            const resBox = document.getElementById('ew-invite-result');
            resBox.style.display = 'none';
            try {
                const payload = {
                    email: document.getElementById('ew-invite-email').value.trim(),
                    fullName: document.getElementById('ew-invite-name').value.trim(),
                    role: document.getElementById('ew-invite-role').value
                };
                const resp = await api(`/api/v1/brand/${me.brandId}/team-invites`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(payload)
                });
                const fullUrl = `${window.location.origin}${resp.inviteUrl}`;
                resBox.innerHTML = `Invite created! Share link: <code style="user-select:all;">${esc(fullUrl)}</code>`;
                resBox.style.display = 'block';
                e.target.reset();
                renderAdminGovernancePanel();
            } catch (err) {
                alert(err.message);
            }
        });

        try {
            const [team, logs] = await Promise.all([
                api(`/api/v1/brand/${me.brandId}/team-members`),
                api(`/api/v1/brand/${me.brandId}/audit-logs`)
            ]);
            const activeAdmins = team.filter((m) => m.status !== 'REVOKED' && String(m.role).toUpperCase() === 'ADMIN').length;
            const meta = document.getElementById('ew-admin-seat-meta');
            if (meta) meta.textContent = `Admin Seats: ${activeAdmins} / 2 max • Total Members: ${team.filter((m) => m.status !== 'REVOKED').length}`;

            const teamEl = document.getElementById('ew-team-table');
            teamEl.innerHTML = team.map((m) => `
                <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;padding:8px 10px;border-bottom:1px solid rgba(148,163,184,0.15);font-size:13px;flex-wrap:wrap;">
                    <div>
                        <strong>${esc(m.fullName || m.email)}</strong> <span style="color:#94a3b8;">(${esc(m.email)})</span>
                        <span style="margin-left:6px;font-size:11px;padding:2px 7px;border-radius:999px;background:rgba(148,163,184,0.2);">${esc(m.status || 'ACTIVE')}</span>
                    </div>
                    ${m.status === 'REVOKED' ? '' : `
                    <div style="display:flex;gap:8px;align-items:center;">
                        <select data-role-member="${m.id}" style="padding:4px 8px;border-radius:6px;background:#0f172a;color:#fff;border:1px solid #475569;font-size:12px;">
                            ${['ADMIN', 'EDITOR', 'APPROVER', 'VIEWER', 'CAMPAIGN_MANAGER', 'FINANCE_MANAGER', 'TALENT_SCOUT', 'CONTENT_REVIEWER'].map((r) => `<option value="${r}" ${String(m.role).toUpperCase() === r ? 'selected' : ''}>${r}</option>`).join('')}
                        </select>
                        <button type="button" data-revoke-member="${m.id}" style="padding:4px 9px;border-radius:6px;border:1px solid #ef4444;background:transparent;color:#fca5a5;font-size:12px;cursor:pointer;">Revoke</button>
                    </div>`}
                </div>
            `).join('');

            teamEl.querySelectorAll('[data-role-member]').forEach((sel) => {
                sel.addEventListener('change', async () => {
                    try {
                        await api(`/api/v1/brand/${me.brandId}/team-members/${sel.getAttribute('data-role-member')}/role`, {
                            method: 'PATCH',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify({ role: sel.value })
                        });
                        renderAdminGovernancePanel();
                    } catch (err) {
                        alert(err.message);
                        renderAdminGovernancePanel();
                    }
                });
            });

            teamEl.querySelectorAll('[data-revoke-member]').forEach((btn) => {
                btn.addEventListener('click', async () => {
                    if (!confirm('Revoke this member’s workspace access?')) return;
                    try {
                        await api(`/api/v1/brand/${me.brandId}/team-members/${btn.getAttribute('data-revoke-member')}`, {
                            method: 'DELETE'
                        });
                        renderAdminGovernancePanel();
                    } catch (err) {
                        alert(err.message);
                    }
                });
            });

            const auditEl = document.getElementById('ew-audit-table');
            auditEl.innerHTML = logs.length ? logs.map((l) => `
                <div style="padding:6px 8px;border-bottom:1px solid rgba(148,163,184,0.12);font-size:12px;color:#cbd5e1;">
                    <span style="color:#94a3b8;">${esc(String(l.createdAt || '').replace('T', ' ').slice(0, 19))}</span> •
                    <strong>${esc(l.action)}</strong> by ${esc(l.actorEmail)} [${esc(l.actorRole)}] — ${esc(l.details)}
                </div>
            `).join('') : '<div style="font-size:12px;color:#94a3b8;">No audit events recorded yet.</div>';
        } catch (err) {
            const teamEl = document.getElementById('ew-team-table');
            if (teamEl) teamEl.innerHTML = `<div style="color:#f87171;font-size:13px;">${esc(err.message)}</div>`;
        }
    }

    async function boot() {
        try {
            me = await api('/api/v1/brand/me');
            applyUiGuardrails(me.workspaceRole || 'VIEWER');
            renderCampaignWorkflowPanel();
            if (me.workspaceRole === 'ADMIN') {
                renderAdminGovernancePanel();
            }
        } catch {
            // User not signed in yet
        }
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', boot);
    } else {
        setTimeout(boot, 250);
    }
})();
