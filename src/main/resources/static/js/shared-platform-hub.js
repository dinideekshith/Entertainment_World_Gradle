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

    let me = null;
    let activeTab = 'notifications';
    let activePartnerId = null;
    let hubState = 'CLOSED'; // 'OPEN' | 'MINIMIZED' | 'CLOSED'
    let hasLoadedInitialTab = false;

    function mountLauncherAndDrawer() {
        if (document.getElementById('ew-shared-hub-btn')) return;

        const btn = document.createElement('button');
        btn.id = 'ew-shared-hub-btn';
        btn.type = 'button';
        btn.style.cssText = 'position:fixed;bottom:20px;right:20px;z-index:9990;background:#0f172a;color:#fff;border:none;border-radius:999px;padding:11px 18px;font-weight:700;font-size:13px;cursor:pointer;box-shadow:0 8px 24px rgba(15,23,42,.28);display:flex;align-items:center;gap:8px;';
        btn.innerHTML = 'Platform Hub <span id="ew-hub-badge" style="background:#e11d48;color:#fff;border-radius:999px;padding:2px 7px;font-size:11px;display:none;">0</span>';
        document.body.appendChild(btn);

        const drawer = document.createElement('div');
        drawer.id = 'ew-shared-hub-drawer';
        drawer.hidden = true;
        drawer.dataset.hubState = 'CLOSED';
        drawer.style.cssText = 'position:fixed;bottom:72px;right:20px;z-index:9991;width:min(460px,calc(100vw - 24px));max-height:78vh;background:#fff;border:1px solid #e2e8f0;border-radius:16px;box-shadow:0 16px 44px rgba(15,23,42,.22);display:none;flex-direction:column;overflow:hidden;font-family:inherit;color:#0f172a;';
        drawer.innerHTML = `
            <div style="padding:12px 16px;background:#0f172a;color:#fff;display:flex;justify-content:space-between;align-items:center;">
                <div>
                    <strong style="font-size:14px;">Entertainment World Hub</strong>
                    <div id="ew-hub-user" style="font-size:11px;color:#cbd5e1;"></div>
                </div>
                <div style="display:flex;align-items:center;gap:6px;">
                    <button type="button" id="ew-hub-minimize" title="Minimize" aria-label="Minimize Hub" style="background:rgba(255,255,255,0.12);border:none;color:#fff;width:28px;height:28px;border-radius:8px;font-size:16px;line-height:1;cursor:pointer;display:grid;place-items:center;">&#8722;</button>
                    <button type="button" id="ew-hub-close" title="Close" aria-label="Close Hub" style="background:rgba(255,255,255,0.12);border:none;color:#fff;width:28px;height:28px;border-radius:8px;font-size:18px;line-height:1;cursor:pointer;display:grid;place-items:center;">&times;</button>
                </div>
            </div>
            <div style="display:flex;gap:4px;padding:8px 10px;background:#f8fafc;border-bottom:1px solid #e2e8f0;overflow-x:auto;">
                <button type="button" class="ew-hub-tab" data-tab="notifications" style="padding:6px 10px;border-radius:8px;border:1px solid #cbd5e1;background:#fff;cursor:pointer;font-size:12px;font-weight:600;">Notifications</button>
                <button type="button" class="ew-hub-tab" data-tab="messages" style="padding:6px 10px;border-radius:8px;border:1px solid #cbd5e1;background:#fff;cursor:pointer;font-size:12px;font-weight:600;">Messages</button>
                <button type="button" class="ew-hub-tab" data-tab="support" style="padding:6px 10px;border-radius:8px;border:1px solid #cbd5e1;background:#fff;cursor:pointer;font-size:12px;font-weight:600;">Support</button>
                <button type="button" class="ew-hub-tab" data-tab="subscriptions" style="padding:6px 10px;border-radius:8px;border:1px solid #cbd5e1;background:#fff;cursor:pointer;font-size:12px;font-weight:600;">Plans</button>
                <button type="button" class="ew-hub-tab" data-tab="profile" style="padding:6px 10px;border-radius:8px;border:1px solid #cbd5e1;background:#fff;cursor:pointer;font-size:12px;font-weight:600;">Profile</button>
            </div>
            <div id="ew-hub-status" style="display:none;padding:8px 14px;font-size:12px;font-weight:600;"></div>
            <div id="ew-hub-body" style="padding:14px;overflow-y:auto;flex:1;font-size:13px;"></div>
        `;
        document.body.appendChild(drawer);

        async function setHubState(nextState) {
            const prevState = hubState;
            hubState = nextState;
            drawer.dataset.hubState = nextState;
            if (nextState === 'OPEN') {
                drawer.hidden = false;
                drawer.style.display = 'flex';
                if (prevState !== 'MINIMIZED' || !hasLoadedInitialTab) {
                    hasLoadedInitialTab = true;
                    await loadActiveTab();
                }
            } else {
                drawer.hidden = true;
                drawer.style.display = 'none';
            }
        }

        btn.addEventListener('click', async (e) => {
            e.stopPropagation();
            if (hubState === 'OPEN') {
                await setHubState('MINIMIZED');
            } else {
                await setHubState('OPEN');
            }
        });
        document.getElementById('ew-hub-minimize').addEventListener('click', (e) => {
            e.stopPropagation();
            setHubState('MINIMIZED');
        });
        document.getElementById('ew-hub-close').addEventListener('click', (e) => {
            e.stopPropagation();
            setHubState('CLOSED');
        });
        drawer.querySelectorAll('.ew-hub-tab').forEach(t => {
            t.addEventListener('click', async (e) => {
                e.stopPropagation();
                activeTab = t.dataset.tab;
                hasLoadedInitialTab = true;
                await loadActiveTab();
            });
        });
    }

    function showHubMsg(msg, isErr) {
        const el = document.getElementById('ew-hub-status');
        if (!el) return;
        el.textContent = msg;
        el.style.display = 'block';
        el.style.background = isErr ? '#fee2e2' : '#dcfce7';
        el.style.color = isErr ? '#991b1b' : '#166534';
        setTimeout(() => { el.style.display = 'none'; }, 3500);
    }

    async function refreshBadge() {
        try {
            const [n, m, p] = await Promise.all([
                api('/api/platform/notifications/unread-count'),
                api('/api/platform/messages/unread-count'),
                api('/api/platform/profile')
            ]);
            me = p;
            const userEl = document.getElementById('ew-hub-user');
            if (userEl) userEl.textContent = `${p.fullName} (${p.roleDisplay})`;
            const total = Number(n.unreadCount || 0) + Number(m.unreadCount || 0);
            const badge = document.getElementById('ew-hub-badge');
            if (badge) {
                badge.textContent = String(total);
                badge.style.display = total > 0 ? 'inline-block' : 'none';
            }
        } catch (_) {
            // Not logged in on this page (e.g., login screen)
        }
    }

    async function loadActiveTab() {
        const body = document.getElementById('ew-hub-body');
        if (!body) return;
        document.querySelectorAll('.ew-hub-tab').forEach(t => {
            t.style.background = t.dataset.tab === activeTab ? '#0f172a' : '#fff';
            t.style.color = t.dataset.tab === activeTab ? '#fff' : '#0f172a';
        });
        try {
            if (activeTab === 'notifications') await renderNotifications(body);
            else if (activeTab === 'messages') await renderMessages(body);
            else if (activeTab === 'support') await renderSupport(body);
            else if (activeTab === 'subscriptions') await renderSubscriptions(body);
            else if (activeTab === 'profile') await renderProfile(body);
        } catch (err) {
            body.innerHTML = `<p style="color:#b91c1c;">Sign in to access shared platform features. (${esc(err.message)})</p>`;
        }
    }

    async function renderNotifications(body) {
        const data = await api('/api/platform/notifications?size=25');
        const items = data.items || [];
        body.innerHTML = `
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
                <strong>Unread: ${esc(data.unreadCount)}</strong>
                <button type="button" id="ew-notif-readall" style="padding:5px 10px;border-radius:6px;border:1px solid #cbd5e1;background:#f8fafc;cursor:pointer;font-size:12px;">Mark All Read</button>
            </div>
            ${items.length ? items.map(n => `
                <div style="border:1px solid #e2e8f0;border-radius:8px;padding:8px 10px;margin-bottom:6px;background:${n.read ? '#fff' : '#eff6ff'};">
                    <div style="display:flex;justify-content:space-between;gap:6px;">
                        <strong>${esc(n.title)}</strong>
                        ${n.read ? '<span style="font-size:11px;color:#64748b;">Read</span>' : `<button type="button" class="ew-notif-readone" data-id="${n.id}" style="font-size:11px;padding:2px 6px;border-radius:5px;border:1px solid #93c5fd;background:#dbeafe;cursor:pointer;">Read</button>`}
                    </div>
                    <div style="font-size:12px;color:#475569;margin-top:2px;">${esc(n.message)}</div>
                </div>
            `).join('') : '<p style="color:#64748b;">No notifications yet.</p>'}
        `;
        document.getElementById('ew-notif-readall')?.addEventListener('click', async () => {
            await api('/api/platform/notifications/read-all', { method: 'POST' });
            await refreshBadge();
            await renderNotifications(body);
        });
        body.querySelectorAll('.ew-notif-readone').forEach(b => {
            b.addEventListener('click', async () => {
                await api(`/api/platform/notifications/${b.dataset.id}/read`, { method: 'POST' });
                await refreshBadge();
                await renderNotifications(body);
            });
        });
    }

    async function renderMessages(body) {
        const [convos, contacts] = await Promise.all([
            api('/api/platform/messages/conversations'),
            api('/api/platform/messages/contacts')
        ]);
        if (!activePartnerId && convos.length) activePartnerId = convos[0].partnerId;
        if (!activePartnerId && contacts.length) activePartnerId = contacts[0].id;

        body.innerHTML = `
            <div style="display:flex;gap:6px;margin-bottom:8px;">
                <select id="ew-msg-partner" style="flex:1;padding:7px;border:1px solid #cbd5e1;border-radius:8px;">
                    ${contacts.map(c => `<option value="${c.id}" ${String(c.id) === String(activePartnerId) ? 'selected' : ''}>${esc(c.displayName)} (${esc(c.roleDisplay)})</option>`).join('')}
                </select>
            </div>
            <div id="ew-msg-thread" style="border:1px solid #e2e8f0;border-radius:8px;padding:8px;min-height:140px;max-height:220px;overflow-y:auto;background:#f8fafc;margin-bottom:8px;"></div>
            <form id="ew-msg-form" style="display:flex;gap:6px;">
                <input id="ew-msg-input" required placeholder="Type a message..." style="flex:1;padding:7px;border:1px solid #cbd5e1;border-radius:8px;">
                <button type="submit" style="padding:7px 12px;border-radius:8px;border:none;background:#0f172a;color:#fff;cursor:pointer;">Send</button>
            </form>
        `;
        const sel = document.getElementById('ew-msg-partner');
        sel?.addEventListener('change', async () => {
            activePartnerId = sel.value;
            await loadThread();
        });
        document.getElementById('ew-msg-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            if (!activePartnerId) return;
            const inp = document.getElementById('ew-msg-input');
            await api(`/api/platform/messages/with/${activePartnerId}`, {
                method: 'POST', body: JSON.stringify({ messageText: inp.value })
            });
            inp.value = '';
            await loadThread();
            await refreshBadge();
        });
        await loadThread();
    }

    async function loadThread() {
        const box = document.getElementById('ew-msg-thread');
        if (!box || !activePartnerId) return;
        const msgs = await api(`/api/platform/messages/with/${activePartnerId}`);
        box.innerHTML = msgs.length
            ? msgs.map(m => `<div style="margin-bottom:6px;text-align:${m.mine ? 'right' : 'left'};">
                <span style="display:inline-block;padding:6px 10px;border-radius:10px;background:${m.mine ? '#0f172a' : '#fff'};color:${m.mine ? '#fff' : '#0f172a'};border:1px solid #e2e8f0;">${esc(m.messageText)}</span>
            </div>`).join('')
            : '<p style="color:#64748b;">No messages yet. Say hello!</p>';
        box.scrollTop = box.scrollHeight;
    }

    async function renderSupport(body) {
        const tickets = await api('/api/platform/support/tickets');
        const isAdmin = me && me.role === 'ADMIN';
        body.innerHTML = `
            ${!isAdmin ? `
            <form id="ew-tkt-form" style="display:grid;gap:6px;margin-bottom:12px;border-bottom:1px solid #e2e8f0;padding-bottom:10px;">
                <input id="ew-tkt-sub" required placeholder="Ticket subject" style="padding:7px;border:1px solid #cbd5e1;border-radius:8px;">
                <textarea id="ew-tkt-desc" required rows="2" placeholder="Describe your issue..." style="padding:7px;border:1px solid #cbd5e1;border-radius:8px;"></textarea>
                <div style="display:flex;gap:6px;">
                    <select id="ew-tkt-cat" style="flex:1;padding:6px;border:1px solid #cbd5e1;border-radius:8px;"><option>GENERAL</option><option>BILLING</option><option>BOOKING</option><option>TECHNICAL</option></select>
                    <select id="ew-tkt-pri" style="flex:1;padding:6px;border:1px solid #cbd5e1;border-radius:8px;"><option>MEDIUM</option><option>HIGH</option><option>URGENT</option><option>LOW</option></select>
                    <button type="submit" style="padding:7px 12px;border-radius:8px;border:none;background:#0f172a;color:#fff;cursor:pointer;">Raise Ticket</button>
                </div>
            </form>` : ''}
            <div>${tickets.length ? tickets.map(t => `
                <div style="border:1px solid #e2e8f0;border-radius:8px;padding:8px;margin-bottom:6px;">
                    <strong>${esc(t.ticketCode)}</strong>: ${esc(t.subject)} [<b>${esc(t.status)}</b>]
                    <div style="font-size:12px;color:#475569;">${esc(t.description)}</div>
                    ${t.adminResponse ? `<div style="font-size:12px;color:#0369a1;margin-top:3px;">Admin: ${esc(t.adminResponse)}</div>` : ''}
                    ${isAdmin && t.status !== 'RESOLVED' ? `<button type="button" class="ew-tkt-res" data-id="${t.id}" style="margin-top:5px;padding:4px 8px;border-radius:6px;border:none;background:#16a34a;color:#fff;cursor:pointer;font-size:11px;">Mark Resolved</button>` : ''}
                </div>
            `).join('') : '<p style="color:#64748b;">No support tickets yet.</p>'}</div>
        `;
        document.getElementById('ew-tkt-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            await api('/api/platform/support/tickets', {
                method: 'POST',
                body: JSON.stringify({
                    subject: document.getElementById('ew-tkt-sub').value,
                    description: document.getElementById('ew-tkt-desc').value,
                    category: document.getElementById('ew-tkt-cat').value,
                    priority: document.getElementById('ew-tkt-pri').value
                })
            });
            showHubMsg('Support ticket created!');
            await renderSupport(body);
        });
        body.querySelectorAll('.ew-tkt-res').forEach(btn => {
            btn.addEventListener('click', async () => {
                await api(`/api/platform/support/tickets/${btn.dataset.id}/status`, {
                    method: 'PATCH', body: JSON.stringify({ status: 'RESOLVED', adminResponse: 'Resolved by Admin.' })
                });
                showHubMsg('Ticket resolved!');
                await renderSupport(body);
            });
        });
    }

    async function renderSubscriptions(body) {
        const mySub = await api('/api/subscriptions/my');
        const activeSub = mySub && mySub.activeSubscription;
        const plans = (mySub && mySub.availablePlans) || [];
        const activePlan = activeSub ? activeSub.planName : 'Free / None';
        body.innerHTML = `
            <div style="margin-bottom:10px;padding:8px;background:#f8fafc;border:1px solid #e2e8f0;border-radius:8px;">
                Current Plan: <strong>${esc(activePlan)}</strong>${activeSub && activeSub.endDate ? ` (until ${esc(activeSub.endDate)})` : ''}
            </div>
            ${plans.map(p => {
                const monthly = Number(p.monthlyPrice || 0);
                const taxPct = Number(p.taxPercent != null ? p.taxPercent : 18);
                const totalInclGst = Number((monthly * (1 + taxPct / 100)).toFixed(2));
                return `
                <div style="border:1px solid #e2e8f0;border-radius:8px;padding:8px;margin-bottom:6px;display:flex;justify-content:space-between;align-items:center;gap:8px;">
                    <div><strong>${esc(p.planName)}</strong> (₹${esc(monthly)}/mo${monthly > 0 ? ' + GST' : ''})</div>
                    <button type="button" class="ew-sub-btn" data-id="${p.id}" data-name="${esc(p.planName)}" data-total="${totalInclGst}" style="padding:5px 10px;border-radius:6px;border:none;background:#0f172a;color:#fff;cursor:pointer;font-size:12px;">${monthly > 0 ? 'Pay &amp; Subscribe' : 'Subscribe'}</button>
                </div>`;
            }).join('')}
        `;
        body.querySelectorAll('.ew-sub-btn').forEach(btn => {
            btn.addEventListener('click', async () => {
                const total = Number(btn.dataset.total || 0);
                try {
                    if (total > 0) {
                        if (!window.EWRazorpay) {
                            throw new Error('Razorpay checkout script missing on this page.');
                        }
                        await window.EWRazorpay.checkout({
                            amount: total,
                            currency: 'INR',
                            receipt: `hub_sub_${btn.dataset.id}`,
                            description: `${btn.dataset.name || 'Subscription'} (Monthly incl. GST)`,
                            buttonEl: btn,
                            metadata: {
                                moduleType: 'SUBSCRIPTION',
                                planId: Number(btn.dataset.id),
                                billingCycle: 'MONTHLY'
                            }
                        });
                    } else {
                        await api('/api/subscriptions/subscribe', {
                            method: 'POST', body: JSON.stringify({ planId: Number(btn.dataset.id), billingCycle: 'MONTHLY' })
                        });
                    }
                    showHubMsg('Subscription updated!');
                    await renderSubscriptions(body);
                } catch (err) {
                    if (err && err.cancelled) return;
                    showHubMsg(err.message, true);
                }
            });
        });
    }

    async function renderProfile(body) {
        const p = await api('/api/platform/profile');
        body.innerHTML = `
            <form id="ew-prof-form" style="display:grid;gap:6px;margin-bottom:12px;">
                <label style="font-size:11px;color:#64748b;">Full Name</label>
                <input id="ew-pf-name" value="${esc(p.fullName)}" style="padding:7px;border:1px solid #cbd5e1;border-radius:8px;">
                <label style="font-size:11px;color:#64748b;">City</label>
                <input id="ew-pf-city" value="${esc(p.city || '')}" style="padding:7px;border:1px solid #cbd5e1;border-radius:8px;">
                <label style="font-size:11px;color:#64748b;">Bio</label>
                <textarea id="ew-pf-bio" rows="2" style="padding:7px;border:1px solid #cbd5e1;border-radius:8px;">${esc(p.portfolioOrBio || '')}</textarea>
                <button type="submit" style="padding:7px;border-radius:8px;border:none;background:#0f172a;color:#fff;cursor:pointer;">Save Profile</button>
            </form>
            <form id="ew-pwd-form" style="display:grid;gap:6px;border-top:1px solid #e2e8f0;padding-top:10px;">
                <strong style="font-size:12px;">Change Password</strong>
                <input id="ew-pw-cur" type="password" required placeholder="Current password" style="padding:7px;border:1px solid #cbd5e1;border-radius:8px;">
                <input id="ew-pw-new" type="password" required placeholder="New password (min 6 chars)" style="padding:7px;border:1px solid #cbd5e1;border-radius:8px;">
                <button type="submit" style="padding:7px;border-radius:8px;border:none;background:#be123c;color:#fff;cursor:pointer;">Update Password</button>
            </form>
        `;
        document.getElementById('ew-prof-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            await api('/api/platform/profile', {
                method: 'PUT',
                body: JSON.stringify({
                    fullName: document.getElementById('ew-pf-name').value,
                    city: document.getElementById('ew-pf-city').value,
                    portfolioOrBio: document.getElementById('ew-pf-bio').value
                })
            });
            showHubMsg('Profile updated!');
            await refreshBadge();
        });
        document.getElementById('ew-pwd-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            try {
                await api('/api/platform/profile/change-password', {
                    method: 'POST',
                    body: JSON.stringify({
                        currentPassword: document.getElementById('ew-pw-cur').value,
                        newPassword: document.getElementById('ew-pw-new').value
                    })
                });
                showHubMsg('Password updated!');
                document.getElementById('ew-pwd-form').reset();
            } catch (err) { showHubMsg(err.message, true); }
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        mountLauncherAndDrawer();
        setTimeout(refreshBadge, 600);
    });
})();
