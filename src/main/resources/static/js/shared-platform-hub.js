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
                <button type="button" class="ew-hub-tab" data-tab="support" style="padding:6px 10px;border-radius:8px;border:1px solid #cbd5e1;background:#fff;cursor:pointer;font-size:12px;font-weight:600;">Support</button>
                <button type="button" class="ew-hub-tab" data-tab="referral" style="padding:6px 10px;border-radius:8px;border:1px solid #cbd5e1;background:#fff;cursor:pointer;font-size:12px;font-weight:600;">Referral</button>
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
            const [n, p] = await Promise.all([
                api('/api/platform/notifications/unread-count'),
                api('/api/platform/profile')
            ]);
            me = p;
            const userEl = document.getElementById('ew-hub-user');
            if (userEl) userEl.textContent = `${p.fullName} (${p.roleDisplay})`;
            const total = Number(n.unreadCount || 0);
            const badge = document.getElementById('ew-hub-badge');
            const hubBtn = document.getElementById('ew-shared-hub-btn');
            const notifTab = document.querySelector('.ew-hub-tab[data-tab="notifications"]');
            if (badge) {
                badge.textContent = String(total);
                badge.style.display = total > 0 ? 'inline-block' : 'none';
            }
            if (hubBtn) hubBtn.classList.toggle('ew-hub-blinking', total > 0);
            if (notifTab) notifTab.classList.toggle('ew-hub-tab-blinking', total > 0);
            if (!window.__ewHubNotifPoll) {
                window.__ewHubNotifPoll = setInterval(() => {
                    api('/api/platform/notifications/unread-count').then((u) => {
                        const cnt = Number((u && u.unreadCount) || 0);
                        const b = document.getElementById('ew-hub-badge');
                        const hb = document.getElementById('ew-shared-hub-btn');
                        const nt = document.querySelector('.ew-hub-tab[data-tab="notifications"]');
                        if (b) {
                            b.textContent = String(cnt);
                            b.style.display = cnt > 0 ? 'inline-block' : 'none';
                        }
                        if (hb) hb.classList.toggle('ew-hub-blinking', cnt > 0);
                        if (nt) nt.classList.toggle('ew-hub-tab-blinking', cnt > 0);
                    }).catch(() => {});
                }, 8000);
            }
            await mountProfileReferralCards();
            await refreshWorkflowChatWidget();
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
            else if (activeTab === 'support') await renderSupport(body);
            else if (activeTab === 'referral') await renderReferral(body);
        } catch (err) {
            body.innerHTML = `<p style="color:#b91c1c;">Sign in to access shared platform features. (${esc(err.message)})</p>`;
        }
    }

    let cachedReferralData = null;
    let dashViewObserverAttached = false;

    function copyTextWithFeedback(text, onSuccess) {
        if (!text) return;
        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(text).then(onSuccess).catch(() => fallbackCopyText(text, onSuccess));
            return;
        }
        fallbackCopyText(text, onSuccess);
    }

    function fallbackCopyText(text, onSuccess) {
        try {
            const ta = document.createElement('textarea');
            ta.value = text;
            ta.style.position = 'fixed';
            ta.style.opacity = '0';
            document.body.appendChild(ta);
            ta.select();
            document.execCommand('copy');
            ta.remove();
            if (onSuccess) onSuccess();
        } catch (_) {}
    }

    async function renderReferralInto(container, options = {}) {
        if (!container) return;
        const data = options.data || await api('/api/platform/referral');
        cachedReferralData = data;
        const list = data.referredUsers || [];
        const compact = Boolean(options.compact);

        container.innerHTML = `
            <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:10px;">
                <div>
                    <h3 style="margin:0;font-size:${compact ? '14px' : '16px'};color:#0f172a;">Referral Code &amp; Invites</h3>
                    <div style="font-size:12px;color:#64748b;">Share your unique profile referral code across Entertainment World</div>
                </div>
                <span style="padding:4px 10px;border-radius:999px;background:#eef2ff;color:#3730a3;font-size:12px;font-weight:700;">Referrals: ${esc(data.referralCount)}</span>
            </div>
            <div style="margin-bottom:12px;">
                <div style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:10px;padding:12px;">
                    <div style="font-size:11px;font-weight:700;color:#64748b;text-transform:uppercase;">Your Auto-Generated Referral Code</div>
                    <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;margin-top:6px;">
                        <strong class="ew-ref-code-val" style="font-size:18px;letter-spacing:0.06em;color:#0f172a;">${esc(data.referralCode)}</strong>
                        <button type="button" class="ew-copy-ref-btn" style="padding:5px 11px;border-radius:8px;border:1px solid #cbd5e1;background:#fff;font-size:12px;font-weight:600;cursor:pointer;">Copy</button>
                    </div>
                    <div class="ew-ref-inline-msg" style="margin-top:6px;font-size:12px;font-weight:600;display:none;"></div>
                </div>
            </div>
            <div style="font-size:12px;font-weight:700;color:#0f172a;margin-bottom:6px;">People Who Used Your Code (${list.length})</div>
            ${list.length ? `<div style="display:grid;gap:6px;">${list.map(u => `
                <div style="padding:8px 10px;border:1px solid #e2e8f0;border-radius:8px;background:#fff;display:flex;justify-content:space-between;align-items:center;gap:8px;">
                    <span style="font-weight:600;font-size:12px;">${esc(u.fullName)}</span>
                    <span style="font-size:11px;color:#64748b;">${esc(u.role)}</span>
                </div>`).join('')}</div>` : '<div style="font-size:12px;color:#64748b;">No referrals yet. Share your code!</div>'}
        `;

        const inlineMsg = container.querySelector('.ew-ref-inline-msg');
        const showInline = (msg, isErr) => {
            if (options.inHub) showHubMsg(msg, isErr);
            if (!inlineMsg) return;
            inlineMsg.textContent = msg;
            inlineMsg.style.display = 'block';
            inlineMsg.style.color = isErr ? '#b91c1c' : '#15803d';
        };

        container.querySelector('.ew-copy-ref-btn')?.addEventListener('click', () => {
            copyTextWithFeedback(data.referralCode, () => showInline('Referral code copied!', false));
        });
    }

    async function syncAllReferralViews(freshData) {
        const profileCard = document.getElementById('ew-profile-referral-card');
        if (profileCard) {
            await renderReferralInto(profileCard, { data: freshData, compact: false });
        }
        const hubBody = document.getElementById('ew-hub-body');
        if (hubBody && activeTab === 'referral' && hubState === 'OPEN') {
            await renderReferralInto(hubBody, { data: freshData, compact: true, inHub: true });
        }
    }

    async function renderReferral(body) {
        await renderReferralInto(body, { compact: true, inHub: true });
    }

    function resolveProfileReferralHost() {
        const existing = document.getElementById('ew-profile-referral-card');
        if (existing) return existing;

        const createHost = (tag, className, styleText) => {
            const el = document.createElement(tag);
            el.id = 'ew-profile-referral-card';
            if (className) el.className = className;
            if (styleText) el.style.cssText = styleText;
            return el;
        };

        // 1. Actors, Users, Investors (ew-view[data-view-panel="profile"]) & Admin (ew-view[data-view-panel="settings"])
        const ewProfile = document.querySelector('section.ew-view[data-view-panel="profile"]')
            || document.querySelector('section.ew-view[data-view-panel="settings"]');
        if (ewProfile) {
            const firstPanel = ewProfile.querySelector('.ew-panel');
            const host = createHost('div', 'ew-panel ew-section-divider', '');
            if (firstPanel && firstPanel.nextSibling) {
                ewProfile.insertBefore(host, firstPanel.nextSibling);
            } else {
                ewProfile.appendChild(host);
            }
            return host;
        }

        // 2. Vendors, Service Vendors, Events (#view-profile)
        const portalProfile = document.getElementById('view-profile');
        if (portalProfile) {
            const host = createHost('div', 'panel-card', 'margin-top:1.25rem;');
            portalProfile.appendChild(host);
            return host;
        }

        // 3. Brands (#page-company)
        const brandProfile = document.getElementById('page-company');
        if (brandProfile) {
            const host = createHost('div', 'profile-card', 'margin-top:20px;padding:22px;');
            brandProfile.appendChild(host);
            return host;
        }

        // 4. Casting Company Dashboard (#dash-view rendered dynamically by ew-dashboard.js)
        const dashView = document.getElementById('dash-view');
        if (dashView) {
            const cards = Array.from(dashView.querySelectorAll('.card'));
            const companyCard = cards.find((c) => /Company Profile/i.test(c.textContent || ''));
            if (companyCard) {
                const host = createHost('div', 'card', 'padding:22px;margin-bottom:20px;');
                companyCard.insertAdjacentElement('afterend', host);
                return host;
            }
            const hero = dashView.querySelector('.profile-hero');
            if (hero) {
                const host = createHost('div', 'card', 'padding:22px;margin-bottom:20px;');
                hero.insertAdjacentElement('afterend', host);
                return host;
            }
        }

        // 5. Influencer Dashboard (main.dashboard-page without separate #view-profile)
        const infMain = document.querySelector('main.dashboard-page');
        if (infMain && document.body?.dataset?.role === 'INFLUENCER') {
            const topbar = infMain.querySelector('.dashboard-topbar');
            const host = createHost('section', 'panel-card', 'margin-bottom:1.25rem;');
            if (topbar) topbar.insertAdjacentElement('afterend', host);
            else infMain.prepend(host);
            return host;
        }

        // 6. Studio KYC Admin Console (/admin/dashboard.html)
        const adminWrap = document.querySelector('main.admin-wrap');
        if (adminWrap) {
            const host = createHost('section', 'admin-table-card', 'padding:20px;margin-top:20px;');
            adminWrap.appendChild(host);
            return host;
        }

        return null;
    }

    async function mountProfileReferralCards() {
        if (!me) return;
        const dashView = document.getElementById('dash-view');
        if (dashView && !dashViewObserverAttached) {
            dashViewObserverAttached = true;
            const obs = new MutationObserver(() => {
                if (!document.getElementById('ew-profile-referral-card')) {
                    mountProfileReferralCards().catch(() => {});
                }
            });
            obs.observe(dashView, { childList: true });
        }
        const host = resolveProfileReferralHost();
        if (!host) return;
        if (!cachedReferralData) {
            cachedReferralData = await api('/api/platform/referral');
        }
        await renderReferralInto(host, { data: cachedReferralData, compact: false });
    }

    let wfContacts = [];
    let wfChatOpen = false;
    let wfPollTimer = null;
    let wfBgBadgeTimer = null;
    let lastThreadSignature = '';
    let selectedCameraFile = null;

    function injectWorkflowChat3dStyles() {
        if (document.getElementById('ew-wf-chat-3d-styles')) return;
        const st = document.createElement('style');
        st.id = 'ew-wf-chat-3d-styles';
        st.textContent = `
            @keyframes ewChat3dOpen {
                0% { opacity: 0; transform: perspective(1200px) rotateX(18deg) rotateY(-8deg) translateY(28px) scale(0.88); }
                100% { opacity: 1; transform: perspective(1200px) rotateX(0deg) rotateY(0deg) translateY(0) scale(1); }
            }
            @keyframes ewMsgPop {
                0% { opacity: 0; transform: translateY(8px) scale(0.96); }
                100% { opacity: 1; transform: translateY(0) scale(1); }
            }
            @keyframes ewBtnPulse {
                0%, 100% { box-shadow: 0 10px 26px rgba(16,185,129,0.42), 0 0 0 0 rgba(16,185,129,0.45); }
                50% { box-shadow: 0 14px 32px rgba(16,185,129,0.52), 0 0 0 10px rgba(16,185,129,0); }
            }
            #ew-wf-chat-btn {
                transition: transform 0.28s cubic-bezier(0.22,1,0.36,1), box-shadow 0.28s ease !important;
                animation: ewBtnPulse 2.8s infinite;
                transform-style: preserve-3d;
            }
            #ew-wf-chat-btn:hover {
                transform: perspective(600px) translateY(-4px) rotateX(7deg) scale(1.05) !important;
            }
            #ew-wf-chat-btn:active {
                transform: perspective(600px) translateY(1px) scale(0.97) !important;
            }
            #ew-wf-chat-drawer.ew-3d-open {
                animation: ewChat3dOpen 0.36s cubic-bezier(0.22, 1, 0.36, 1) forwards;
                transform-origin: bottom right;
                transform-style: preserve-3d;
            }
            .ew-chat-bubble-row {
                animation: ewMsgPop 0.22s ease-out;
            }
            .ew-emoji-pick:hover {
                transform: scale(1.22);
                background: #e2e8f0 !important;
            }
            .ew-emoji-pick {
                transition: transform 0.14s ease, background 0.14s ease;
            }
            @keyframes ewHubNotifBlink {
                0%, 100% { box-shadow: 0 8px 24px rgba(225,29,72,0.45), 0 0 0 0 rgba(225,29,72,0.65); transform: scale(1); }
                50% { box-shadow: 0 10px 30px rgba(225,29,72,0.75), 0 0 0 10px rgba(225,29,72,0); transform: scale(1.04); background: #be123c !important; }
            }
            @keyframes ewTabNotifBlink {
                0%, 100% { box-shadow: 0 0 0 0 rgba(225,29,72,0.45); }
                50% { box-shadow: 0 0 0 5px rgba(225,29,72,0.18); border-color: #e11d48 !important; }
            }
            #ew-shared-hub-btn.ew-hub-blinking {
                animation: ewHubNotifBlink 1.25s infinite ease-in-out !important;
            }
            .ew-hub-tab.ew-hub-tab-blinking {
                animation: ewTabNotifBlink 1.25s infinite ease-in-out !important;
            }
            .ew-notif-bar-head {
                display: flex;
                justify-content: space-between;
                align-items: center;
                padding: 8px 12px;
                margin-bottom: 10px;
                border-radius: 10px;
                background: #f8fafc;
                border: 1px solid #e2e8f0;
            }
            .ew-notif-unread-pill {
                font-size: 12px;
                font-weight: 700;
                color: #0f172a;
                display: inline-flex;
                align-items: center;
                gap: 6px;
            }
            .ew-notif-unread-pill.has-unread {
                color: #be123c;
            }
            .ew-notif-readall-btn {
                padding: 5px 12px;
                border-radius: 999px;
                border: 1px solid #cbd5e1;
                background: #ffffff;
                color: #0f172a;
                cursor: pointer;
                font-size: 11.5px;
                font-weight: 700;
                transition: all 0.15s ease;
            }
            .ew-notif-readall-btn:hover {
                background: #0f172a;
                color: #ffffff;
                border-color: #0f172a;
            }
            .ew-notif-card {
                display: flex;
                gap: 10px;
                align-items: flex-start;
                border: 1px solid #e2e8f0;
                border-radius: 12px;
                padding: 11px 12px;
                margin-bottom: 8px;
                background: #ffffff;
                transition: transform 0.14s ease, box-shadow 0.14s ease;
            }
            .ew-notif-card:hover {
                transform: translateY(-1px);
                box-shadow: 0 4px 14px rgba(15, 23, 42, 0.06);
            }
            .ew-notif-card.unread {
                background: linear-gradient(135deg, #fff1f2 0%, #ffffff 70%);
                border-color: #fecdd3;
                border-left: 4px solid #e11d48;
            }
            .ew-notif-icon {
                width: 32px;
                height: 32px;
                border-radius: 9px;
                background: #f1f5f9;
                display: flex;
                align-items: center;
                justify-content: center;
                font-size: 15px;
                flex-shrink: 0;
            }
            .ew-notif-card.unread .ew-notif-icon {
                background: #ffe4e6;
            }
            .ew-notif-readone {
                font-size: 11px;
                font-weight: 700;
                padding: 3px 9px;
                border-radius: 999px;
                border: 1px solid #fecdd3;
                background: #fff1f2;
                color: #be123c;
                cursor: pointer;
                flex-shrink: 0;
            }
            .ew-notif-readone:hover {
                background: #e11d48;
                color: #ffffff;
            }
        `;
        document.head.appendChild(st);
    }

    function ensureWorkflowChatWidgets() {
        injectWorkflowChat3dStyles();
        if (document.getElementById('ew-wf-chat-btn')) return;

        const chatBtn = document.createElement('button');
        chatBtn.id = 'ew-wf-chat-btn';
        chatBtn.type = 'button';
        chatBtn.style.cssText = 'position:fixed;bottom:20px;right:176px;z-index:9990;background:linear-gradient(135deg,#059669 0%,#0f766e 100%);color:#fff;border:1px solid rgba(255,255,255,0.25);border-radius:999px;padding:11px 20px;font-weight:700;font-size:13px;cursor:pointer;display:none;align-items:center;gap:8px;backdrop-filter:blur(8px);';
        chatBtn.innerHTML = '<span style="font-size:16px;line-height:1;">💬</span><span>Chat</span><span id="ew-wf-chat-badge" style="background:#e11d48;color:#fff;border-radius:999px;padding:2px 7px;font-size:11px;display:none;">0</span>';
        document.body.appendChild(chatBtn);

        const chatDrawer = document.createElement('div');
        chatDrawer.id = 'ew-wf-chat-drawer';
        chatDrawer.hidden = true;
        chatDrawer.style.cssText = 'position:fixed;bottom:74px;right:20px;z-index:9992;width:min(440px,calc(100vw - 24px));max-height:80vh;background:#fff;border:1px solid rgba(15,23,42,0.12);border-radius:20px;box-shadow:0 24px 60px rgba(15,23,42,0.28),0 6px 18px rgba(7,94,84,0.18);display:none;flex-direction:column;overflow:hidden;font-family:inherit;color:#0f172a;';
        chatDrawer.innerHTML = `
            <div style="padding:13px 16px;background:linear-gradient(135deg,#075e54 0%,#0f766e 100%);color:#fff;display:flex;justify-content:space-between;align-items:center;">
                <div>
                    <strong style="font-size:14px;display:flex;align-items:center;gap:6px;">💬 Workflow Chat <span style="font-size:10px;font-weight:700;background:rgba(187,247,208,0.2);color:#bbf7d0;padding:2px 7px;border-radius:999px;">&bull; LIVE</span></strong>
                    <div id="ew-wf-chat-sender" style="font-size:11px;color:#d1fae5;margin-top:2px;"></div>
                </div>
                <div style="display:flex;align-items:center;gap:6px;">
                    <button type="button" id="ew-wf-chat-minimize" title="Minimize" aria-label="Minimize Chat" style="background:rgba(255,255,255,0.16);border:none;color:#fff;width:28px;height:28px;border-radius:8px;font-size:16px;line-height:1;cursor:pointer;display:grid;place-items:center;">&#8722;</button>
                    <button type="button" id="ew-wf-chat-close" title="Close" aria-label="Close Chat" style="background:rgba(255,255,255,0.16);border:none;color:#fff;width:28px;height:28px;border-radius:8px;font-size:18px;line-height:1;cursor:pointer;display:grid;place-items:center;">&times;</button>
                </div>
            </div>
            <div id="ew-wf-chat-body" style="padding:12px;overflow-y:auto;flex:1;font-size:13px;background:#efeae2;"></div>
        `;
        document.body.appendChild(chatDrawer);

        const setChatOpen = async (open) => {
            wfChatOpen = open;
            chatDrawer.hidden = !open;
            chatDrawer.style.display = open ? 'flex' : 'none';
            if (open) {
                chatDrawer.classList.remove('ew-3d-open');
                void chatDrawer.offsetWidth;
                chatDrawer.classList.add('ew-3d-open');
            } else {
                chatDrawer.classList.remove('ew-3d-open');
            }
            clearInterval(wfPollTimer);
            if (open) {
                lastThreadSignature = '';
                await renderMessages(document.getElementById('ew-wf-chat-body'));
                wfPollTimer = setInterval(() => {
                    if (wfChatOpen && activePartnerId) {
                        loadThread(true).catch(() => {});
                    }
                }, 2500);
            }
        };

        chatBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            setChatOpen(!wfChatOpen);
        });
        document.getElementById('ew-wf-chat-minimize')?.addEventListener('click', (e) => {
            e.stopPropagation();
            setChatOpen(false);
        });
        document.getElementById('ew-wf-chat-close')?.addEventListener('click', (e) => {
            e.stopPropagation();
            setChatOpen(false);
        });

        window.EWWorkflowChat = {
            openWith: async function (partnerId) {
                await refreshWorkflowChatWidget();
                if (!wfContacts.length) return;
                if (partnerId) activePartnerId = partnerId;
                await setChatOpen(true);
            },
            refresh: refreshWorkflowChatWidget
        };
    }

    async function refreshWorkflowChatWidget() {
        ensureWorkflowChatWidgets();
        const chatBtn = document.getElementById('ew-wf-chat-btn');
        const chatDrawer = document.getElementById('ew-wf-chat-drawer');
        const senderEl = document.getElementById('ew-wf-chat-sender');
        const badgeEl = document.getElementById('ew-wf-chat-badge');
        if (!chatBtn || !chatDrawer) return;

        try {
            const [contacts, unread] = await Promise.all([
                api('/api/platform/messages/contacts'),
                api('/api/platform/messages/unread-count')
            ]);
            wfContacts = Array.isArray(contacts) ? contacts : [];
            if (me && senderEl) {
                senderEl.textContent = `Sending as ${me.fullName} (${me.roleDisplay})`;
            }
            const syncTriggerButtons = (enabled, unreadCnt) => {
                document.querySelectorAll('[data-ew-wf-chat-trigger]').forEach((trig) => {
                    trig.disabled = !enabled;
                    trig.style.display = enabled ? '' : 'none';
                    const b = trig.querySelector('.ew-wf-trig-badge');
                    if (b) {
                        b.textContent = String(unreadCnt || 0);
                        b.hidden = !(unreadCnt > 0);
                    }
                });
            };

            const startBgTimer = () => {
                if (wfBgBadgeTimer) return;
                wfBgBadgeTimer = setInterval(() => {
                    Promise.all([
                        api('/api/platform/messages/contacts'),
                        api('/api/platform/messages/unread-count')
                    ]).then(([cList, u]) => {
                        wfContacts = Array.isArray(cList) ? cList : [];
                        const c = Number((u && u.unreadCount) || 0);
                        const hasContacts = wfContacts.length > 0;
                        chatBtn.style.display = hasContacts ? 'flex' : 'none';
                        syncTriggerButtons(hasContacts, c);
                        const b = document.getElementById('ew-wf-chat-badge');
                        if (b) {
                            b.textContent = String(c);
                            b.style.display = c > 0 ? 'inline-block' : 'none';
                        }
                    }).catch(() => {});
                }, 8000);
            };

            if (wfContacts.length === 0) {
                chatBtn.style.display = 'none';
                chatDrawer.hidden = true;
                chatDrawer.style.display = 'none';
                wfChatOpen = false;
                syncTriggerButtons(false, 0);
                startBgTimer();
                return;
            }
            chatBtn.style.display = 'flex';
            const cnt = Number((unread && unread.unreadCount) || 0);
            syncTriggerButtons(true, cnt);
            if (badgeEl) {
                badgeEl.textContent = String(cnt);
                badgeEl.style.display = cnt > 0 ? 'inline-block' : 'none';
            }
            startBgTimer();
        } catch (_) {
            chatBtn.style.display = 'none';
            document.querySelectorAll('[data-ew-wf-chat-trigger]').forEach((trig) => {
                trig.disabled = true;
                trig.style.display = 'none';
            });
        }
    }

    async function renderNotifications(body) {
        const data = await api('/api/platform/notifications?size=25');
        const items = data.items || [];
        const unreadCnt = Number(data.unreadCount || 0);
        const pickIcon = (title = '') => {
            const t = title.toLowerCase();
            if (t.includes('payment') || t.includes('txn')) return '💳';
            if (t.includes('quotation') || t.includes('quote')) return '📄';
            if (t.includes('enquiry') || t.includes('booking')) return '📅';
            if (t.includes('subscription') || t.includes('plan')) return '💎';
            if (t.includes('approved') || t.includes('verified')) return '✅';
            return '🔔';
        };
        body.innerHTML = `
            <div class="ew-notif-bar-head">
                <span class="ew-notif-unread-pill ${unreadCnt > 0 ? 'has-unread' : ''}">
                    <span>${unreadCnt > 0 ? '🔴' : '✅'}</span>
                    <span>Unread: ${esc(unreadCnt)}</span>
                </span>
                <button type="button" id="ew-notif-readall" class="ew-notif-readall-btn">Mark All Read</button>
            </div>
            ${items.length ? items.map(n => `
                <div class="ew-notif-card ${n.read ? 'read' : 'unread'}">
                    <div class="ew-notif-icon">${pickIcon(n.title)}</div>
                    <div style="flex:1;min-width:0;">
                        <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
                            <strong style="font-size:13px;color:#0f172a;">${esc(n.title)}</strong>
                            ${n.read ? '<span style="font-size:11px;color:#64748b;font-weight:600;">Read</span>' : `<button type="button" class="ew-notif-readone" data-id="${n.id}">Mark Read</button>`}
                        </div>
                        <div style="font-size:12px;color:#475569;margin-top:3px;line-height:1.4;">${esc(n.message)}</div>
                    </div>
                </div>
            `).join('') : '<p style="color:#64748b;text-align:center;padding:18px 0;">No workflow notifications yet.</p>'}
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

    const CHAT_EMOJIS = [
        '😀','😃','😄','😁','😆','😅','🤣','😂','🙂','😉','😊','😇','🥰','😍','🤩','😘',
        '😋','😜','🤪','😎','🥳','🤗','🤔','🫡','😴','😌','🥺','😢','😭','😤','🤯','😱',
        '👍','👎','👏','🙌','🤝','🙏','💪','✌️','🤞','👌','🤌','👋','🫶','❤️','🧡','💛',
        '💚','💙','💜','🖤','🤍','💖','💘','🔥','✨','🌟','💯','🎉','🎊','🏆','🥇','🎯',
        '📸','🎥','🎬','🎭','🎤','🎧','🎶','🎹','🎨','📍','📅','⏰','📄','📎','💼','✅'
    ];

    function openCameraCaptureModal(onSendCapturedFile) {
        let camStream = null;
        const modal = document.createElement('div');
        modal.id = 'ew-wf-cam-modal';
        modal.style.cssText = 'position:fixed;inset:0;z-index:10050;background:rgba(15,23,42,0.78);backdrop-filter:blur(6px);display:flex;align-items:center;justify-content:center;padding:16px;';
        modal.innerHTML = `
            <div style="background:#0f172a;color:#fff;border-radius:18px;max-width:420px;width:100%;padding:16px;box-shadow:0 24px 60px rgba(0,0,0,0.45);animation:ewChat3dOpen 0.28s ease-out;">
                <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                    <strong style="font-size:15px;">📷 Camera Photo</strong>
                    <button type="button" class="ew-cam-close" style="background:rgba(255,255,255,0.14);border:none;color:#fff;width:28px;height:28px;border-radius:8px;font-size:18px;cursor:pointer;">&times;</button>
                </div>
                <select class="ew-cam-select" style="display:none;width:100%;margin-bottom:8px;padding:6px 10px;border-radius:8px;border:1px solid #334155;background:#1e293b;color:#fff;font-size:12px;"></select>
                <div class="ew-cam-status" style="font-size:12px;color:#cbd5e1;margin-bottom:8px;">Requesting camera access... Please allow camera permission in your browser.</div>
                <video class="ew-cam-video" autoplay playsinline muted style="width:100%;border-radius:12px;background:#000;max-height:280px;object-fit:cover;"></video>
                <canvas class="ew-cam-canvas" style="display:none;width:100%;border-radius:12px;max-height:280px;object-fit:cover;"></canvas>
                <input type="text" class="ew-cam-caption" placeholder="Add a caption (optional)..." style="display:none;width:100%;box-sizing:border-box;margin-top:10px;padding:8px 10px;border-radius:10px;border:1px solid #334155;background:#1e293b;color:#fff;font-size:13px;">
                <div class="ew-cam-err" style="display:none;color:#fca5a5;font-size:12px;margin-top:8px;"></div>
                <div style="display:flex;gap:8px;justify-content:flex-end;flex-wrap:wrap;margin-top:12px;">
                    <button type="button" class="ew-cam-retry" style="display:none;padding:8px 14px;border-radius:10px;border:1px solid #38bdf8;background:transparent;color:#38bdf8;font-weight:600;cursor:pointer;">Allow Camera</button>
                    <button type="button" class="ew-cam-fallback" style="display:none;padding:8px 14px;border-radius:10px;border:1px solid #475569;background:transparent;color:#e2e8f0;cursor:pointer;">Choose File</button>
                    <button type="button" class="ew-cam-retake" style="display:none;padding:8px 14px;border-radius:10px;border:1px solid #475569;background:transparent;color:#fff;cursor:pointer;">Retake</button>
                    <button type="button" class="ew-cam-snap" style="display:none;padding:8px 16px;border-radius:10px;border:none;background:#10b981;color:#fff;font-weight:700;cursor:pointer;">Capture Photo</button>
                    <button type="button" class="ew-cam-send" style="display:none;padding:8px 18px;border-radius:10px;border:none;background:linear-gradient(135deg,#059669,#0284c7);color:#fff;font-weight:700;cursor:pointer;">Send</button>
                </div>
            </div>
        `;
        document.body.appendChild(modal);

        const statusEl = modal.querySelector('.ew-cam-status');
        const camSelect = modal.querySelector('.ew-cam-select');
        const video = modal.querySelector('.ew-cam-video');
        const canvas = modal.querySelector('.ew-cam-canvas');
        const captionInput = modal.querySelector('.ew-cam-caption');
        const errEl = modal.querySelector('.ew-cam-err');
        const retryBtn = modal.querySelector('.ew-cam-retry');
        const fallbackBtn = modal.querySelector('.ew-cam-fallback');
        const snapBtn = modal.querySelector('.ew-cam-snap');
        const retakeBtn = modal.querySelector('.ew-cam-retake');
        const sendBtn = modal.querySelector('.ew-cam-send');

        function cleanup() {
            if (camStream) camStream.getTracks().forEach(t => t.stop());
            modal.remove();
        }
        modal.querySelector('.ew-cam-close').addEventListener('click', cleanup);

        function stopCurrentStream() {
            if (camStream) {
                camStream.getTracks().forEach(t => t.stop());
                camStream = null;
            }
        }

        async function startCamera(preferredDeviceId) {
            stopCurrentStream();
            errEl.style.display = 'none';
            retryBtn.style.display = 'none';
            fallbackBtn.style.display = 'none';
            snapBtn.style.display = 'none';
            statusEl.textContent = 'Requesting laptop camera access...';

            if (!window.isSecureContext) {
                statusEl.textContent = 'Camera requires localhost or HTTPS.';
                errEl.textContent = `Current URL (${window.location.origin}) is not a secure context. Open http://localhost:8008 to use your laptop camera.`;
                errEl.style.display = 'block';
                fallbackBtn.style.display = 'inline-block';
                return;
            }
            if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
                statusEl.textContent = 'Live camera API is unavailable in this browser.';
                fallbackBtn.style.display = 'inline-block';
                return;
            }

            try {
                const constraints = preferredDeviceId
                    ? { video: { deviceId: { exact: preferredDeviceId } }, audio: false }
                    : { video: true, audio: false };
                camStream = await navigator.mediaDevices.getUserMedia(constraints);
                video.srcObject = camStream;
                await video.play().catch(() => {});
                statusEl.textContent = 'Camera ready. Click Capture Photo when ready.';
                snapBtn.style.display = 'inline-block';

                if (navigator.mediaDevices.enumerateDevices) {
                    const devices = await navigator.mediaDevices.enumerateDevices();
                    const cams = devices.filter(d => d.kind === 'videoinput');
                    if (cams.length > 1) {
                        const activeTrack = camStream.getVideoTracks()[0];
                        const activeId = activeTrack?.getSettings?.().deviceId || preferredDeviceId || '';
                        camSelect.innerHTML = cams.map((c, idx) =>
                            `<option value="${esc(c.deviceId)}" ${c.deviceId === activeId ? 'selected' : ''}>${esc(c.label || `Camera ${idx + 1}`)}</option>`
                        ).join('');
                        camSelect.style.display = 'block';
                    }
                }
            } catch (err) {
                const code = err?.name || 'Error';
                statusEl.textContent = `Camera error (${code}).`;
                if (code === 'NotAllowedError' || code === 'PermissionDeniedError') {
                    errEl.innerHTML = 'Browser or Windows blocked camera access.<br>1) Click the <b>lock/camera icon</b> in the address bar → Allow Camera.<br>2) In Windows: <b>Settings → Privacy &amp; security → Camera</b> → turn ON Camera access &amp; "Let desktop apps access your camera".';
                } else if (code === 'NotReadableError' || code === 'TrackStartError') {
                    errEl.textContent = 'Your laptop camera is currently in use by another app or tab (e.g., Teams, Zoom, Camera app). Close that app and click Allow Camera.';
                } else if (code === 'NotFoundError' || code === 'DevicesNotFoundError') {
                    errEl.textContent = 'No camera device was found on this laptop. Check Device Manager or camera privacy switch/Fn key.';
                } else {
                    errEl.textContent = `${code}: ${err?.message || 'Unable to access camera.'}`;
                }
                errEl.style.display = 'block';
                retryBtn.style.display = 'inline-block';
                fallbackBtn.style.display = 'inline-block';
            }
        }

        camSelect?.addEventListener('change', () => {
            if (camSelect.value) startCamera(camSelect.value);
        });
        retryBtn.addEventListener('click', () => startCamera(camSelect?.value || undefined));
        fallbackBtn.addEventListener('click', () => {
            cleanup();
            const fallback = document.getElementById('ew-msg-camera-fallback');
            if (fallback) fallback.click();
        });

        snapBtn.addEventListener('click', () => {
            if (!video.videoWidth) return;
            canvas.width = video.videoWidth;
            canvas.height = video.videoHeight;
            canvas.getContext('2d').drawImage(video, 0, 0);
            video.style.display = 'none';
            canvas.style.display = 'block';
            captionInput.style.display = 'block';
            snapBtn.style.display = 'none';
            retakeBtn.style.display = 'inline-block';
            sendBtn.style.display = 'inline-block';
            statusEl.textContent = 'Photo captured! Click Send to send it in chat.';
        });

        retakeBtn.addEventListener('click', () => {
            canvas.style.display = 'none';
            captionInput.style.display = 'none';
            video.style.display = 'block';
            snapBtn.style.display = 'inline-block';
            retakeBtn.style.display = 'none';
            sendBtn.style.display = 'none';
            statusEl.textContent = 'Camera ready. Click Capture Photo when ready.';
        });

        sendBtn.addEventListener('click', () => {
            sendBtn.disabled = true;
            sendBtn.textContent = 'Sending...';
            canvas.toBlob(async (blob) => {
                if (!blob) {
                    sendBtn.disabled = false;
                    sendBtn.textContent = 'Send';
                    errEl.textContent = 'Failed to capture image.';
                    errEl.style.display = 'block';
                    return;
                }
                const file = new File([blob], `camera-photo-${Date.now()}.png`, { type: 'image/png' });
                const cap = (captionInput.value || '').trim();
                try {
                    await onSendCapturedFile(file, cap);
                    cleanup();
                } catch (err) {
                    sendBtn.disabled = false;
                    sendBtn.textContent = 'Send';
                    errEl.textContent = err.message || 'Failed to send photo.';
                    errEl.style.display = 'block';
                }
            }, 'image/png');
        });

        startCamera();
    }

    function formatChatTime(iso) {
        if (!iso) return '';
        const d = new Date(iso);
        if (Number.isNaN(d.getTime())) return '';
        return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    }

    async function renderMessages(body) {
        if (!body) return;
        const [convos, contacts] = await Promise.all([
            api('/api/platform/messages/conversations'),
            api('/api/platform/messages/contacts')
        ]);
        wfContacts = Array.isArray(contacts) ? contacts : [];
        if (!wfContacts.length) {
            body.innerHTML = '<p style="color:#64748b;margin:0;background:#fff;padding:12px;border-radius:10px;">Chat is enabled only after you have an active workflow connection (enquiry, quotation, booking, or campaign).</p>';
            return;
        }
        const validIds = new Set(wfContacts.map(c => String(c.id)));
        if (!activePartnerId || !validIds.has(String(activePartnerId))) {
            const firstConvo = convos.find(c => validIds.has(String(c.partnerId)));
            activePartnerId = firstConvo ? firstConvo.partnerId : wfContacts[0].id;
        }

        body.innerHTML = `
            <div style="display:flex;gap:6px;margin-bottom:8px;">
                <select id="ew-msg-partner" style="flex:1;padding:7px 10px;border:1px solid #cbd5e1;border-radius:10px;background:#fff;font-weight:600;">
                    ${wfContacts.map(c => `<option value="${c.id}" ${String(c.id) === String(activePartnerId) ? 'selected' : ''}>${esc(c.displayName)} (${esc(c.roleDisplay)})</option>`).join('')}
                </select>
            </div>
            <div id="ew-msg-thread" style="border:1px solid #e2e8f0;border-radius:12px;padding:10px;min-height:190px;max-height:260px;overflow-y:auto;background:#efeae2;margin-bottom:8px;"></div>
            <div id="ew-msg-attach-preview" style="display:none;align-items:center;justify-content:space-between;background:#fff;border:1px solid #cbd5e1;border-radius:8px;padding:6px 10px;margin-bottom:6px;font-size:12px;">
                <span id="ew-msg-attach-name" style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-weight:600;"></span>
                <button type="button" id="ew-msg-attach-clear" style="border:none;background:transparent;color:#dc2626;font-weight:700;cursor:pointer;">&times;</button>
            </div>
            <div id="ew-msg-emoji-pop" style="display:none;background:#fff;border:1px solid #cbd5e1;border-radius:12px;padding:8px;margin-bottom:6px;flex-wrap:wrap;gap:5px;max-height:135px;overflow-y:auto;box-shadow:0 8px 20px rgba(15,23,42,0.12);">
                ${CHAT_EMOJIS.map(em => `<button type="button" class="ew-emoji-pick" data-emoji="${em}" style="border:none;background:#f8fafc;border-radius:7px;padding:4px 6px;font-size:18px;cursor:pointer;">${em}</button>`).join('')}
            </div>
            <form id="ew-msg-form" style="display:flex;gap:5px;align-items:center;">
                <button type="button" id="ew-msg-emoji-btn" title="Emojis" style="padding:7px 8px;border-radius:10px;border:1px solid #cbd5e1;background:#fff;font-size:16px;cursor:pointer;">😊</button>
                <button type="button" id="ew-msg-cam-btn" title="Take Camera Photo" style="padding:7px 8px;border-radius:10px;border:1px solid #cbd5e1;background:#fff;font-size:16px;cursor:pointer;">📷</button>
                <input id="ew-msg-camera-fallback" type="file" accept="image/*" capture="environment" style="display:none;">
                <label for="ew-msg-file" title="Attach Picture or PDF" style="padding:7px 8px;border-radius:10px;border:1px solid #cbd5e1;background:#fff;font-size:16px;cursor:pointer;margin:0;">📎</label>
                <input id="ew-msg-file" type="file" accept=".jpg,.jpeg,.png,.webp,.gif,.pdf,image/*,application/pdf" style="display:none;">
                <input id="ew-msg-input" placeholder="Type a message..." autocomplete="off" style="flex:1;padding:8px 10px;border:1px solid #cbd5e1;border-radius:10px;background:#fff;">
                <button type="submit" id="ew-msg-send-btn" style="padding:8px 14px;border-radius:10px;border:none;background:linear-gradient(135deg,#075e54,#059669);color:#fff;font-weight:700;cursor:pointer;">Send</button>
            </form>
        `;

        const sel = document.getElementById('ew-msg-partner');
        const fileInput = document.getElementById('ew-msg-file');
        const camFallback = document.getElementById('ew-msg-camera-fallback');
        const previewBox = document.getElementById('ew-msg-attach-preview');
        const previewName = document.getElementById('ew-msg-attach-name');
        const emojiPop = document.getElementById('ew-msg-emoji-pop');
        const textInput = document.getElementById('ew-msg-input');
        selectedCameraFile = null;

        function setPreviewFile(f) {
            if (f && previewBox && previewName) {
                previewName.textContent = `📎 ${f.name} (${Math.max(1, Math.round(f.size / 1024))} KB)`;
                previewBox.style.display = 'flex';
            } else if (previewBox) {
                previewBox.style.display = 'none';
            }
        }

        sel?.addEventListener('change', async () => {
            activePartnerId = sel.value;
            lastThreadSignature = '';
            await loadThread(false);
        });

        document.getElementById('ew-msg-emoji-btn')?.addEventListener('click', () => {
            if (!emojiPop) return;
            emojiPop.style.display = emojiPop.style.display === 'flex' ? 'none' : 'flex';
        });
        body.querySelectorAll('.ew-emoji-pick').forEach((eb) => {
            eb.addEventListener('click', () => {
                if (!textInput) return;
                textInput.value += eb.dataset.emoji || '';
                textInput.focus();
            });
        });

        document.getElementById('ew-msg-cam-btn')?.addEventListener('click', () => {
            openCameraCaptureModal(async (capturedFile, cap) => {
                if (!activePartnerId) throw new Error('Select a recipient first.');
                const fd = new FormData();
                fd.append('file', capturedFile);
                fd.append('messageText', cap || '');
                const res = await fetch(`/api/platform/messages/with/${activePartnerId}/attachment`, {
                    method: 'POST',
                    credentials: 'same-origin',
                    body: fd
                });
                const data = await res.json().catch(() => ({}));
                if (!res.ok) throw new Error(data.message || data.error || 'Failed to send photo.');
                lastThreadSignature = '';
                await loadThread(false);
                await refreshBadge();
            });
        });
        camFallback?.addEventListener('change', () => {
            const f = camFallback.files && camFallback.files[0];
            if (f) {
                selectedCameraFile = f;
                setPreviewFile(f);
            }
        });

        fileInput?.addEventListener('change', () => {
            const f = fileInput.files && fileInput.files[0];
            if (f) selectedCameraFile = null;
            setPreviewFile(f);
        });
        document.getElementById('ew-msg-attach-clear')?.addEventListener('click', () => {
            if (fileInput) fileInput.value = '';
            if (camFallback) camFallback.value = '';
            selectedCameraFile = null;
            setPreviewFile(null);
        });

        document.getElementById('ew-msg-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            if (!activePartnerId) return;
            const selectedFile = selectedCameraFile || (fileInput && fileInput.files ? fileInput.files[0] : null);
            const text = (textInput?.value || '').trim();
            if (!selectedFile && !text) return;

            const sendBtn = document.getElementById('ew-msg-send-btn');
            if (sendBtn) sendBtn.disabled = true;
            if (emojiPop) emojiPop.style.display = 'none';

            try {
                if (selectedFile) {
                    const fd = new FormData();
                    fd.append('file', selectedFile);
                    fd.append('messageText', text);
                    const res = await fetch(`/api/platform/messages/with/${activePartnerId}/attachment`, {
                        method: 'POST',
                        credentials: 'same-origin',
                        body: fd
                    });
                    const data = await res.json().catch(() => ({}));
                    if (!res.ok) throw new Error(data.message || data.error || 'Failed to send file.');
                    if (fileInput) fileInput.value = '';
                    if (camFallback) camFallback.value = '';
                    selectedCameraFile = null;
                    setPreviewFile(null);
                } else {
                    await api(`/api/platform/messages/with/${activePartnerId}`, {
                        method: 'POST', body: JSON.stringify({ messageText: text })
                    });
                }
                if (textInput) textInput.value = '';
                lastThreadSignature = '';
                await loadThread(false);
                await refreshBadge();
            } catch (err) {
                const thread = document.getElementById('ew-msg-thread');
                if (thread) {
                    const warn = document.createElement('div');
                    warn.style.cssText = 'color:#b91c1c;font-size:12px;margin-top:6px;background:#fef2f2;padding:6px 8px;border-radius:8px;';
                    warn.textContent = err.message || 'Unable to send message.';
                    thread.appendChild(warn);
                }
            } finally {
                if (sendBtn) sendBtn.disabled = false;
            }
        });
        await loadThread(false);
    }

    async function loadThread(isPoll) {
        const box = document.getElementById('ew-msg-thread');
        if (!box || !activePartnerId) return;
        const msgs = await api(`/api/platform/messages/with/${activePartnerId}`);
        const sig = JSON.stringify(msgs.map(m => [m.id, m.read]));
        if (isPoll && sig === lastThreadSignature) return;
        lastThreadSignature = sig;

        box.innerHTML = msgs.length
            ? msgs.map(m => {
                const bubbleBg = m.mine ? '#d9fdd3' : '#ffffff';
                let attachHtml = '';
                if (m.attachmentUrl) {
                    if (m.attachmentType === 'IMAGE') {
                        attachHtml = `<div style="margin-bottom:4px;"><a href="${esc(m.attachmentUrl)}" target="_blank" rel="noopener"><img src="${esc(m.attachmentUrl)}" alt="${esc(m.attachmentName || 'Image')}" style="max-width:210px;max-height:180px;border-radius:8px;display:block;object-fit:cover;"></a></div>`;
                    } else if (m.attachmentType === 'PDF') {
                        attachHtml = `<div style="margin-bottom:4px;"><a href="${esc(m.attachmentUrl)}" target="_blank" rel="noopener" style="display:inline-flex;align-items:center;gap:6px;padding:6px 10px;border-radius:8px;background:#f1f5f9;border:1px solid #cbd5e1;color:#0f172a;text-decoration:none;font-weight:600;font-size:12px;">📄 ${esc(m.attachmentName || 'Document.pdf')}</a></div>`;
                    }
                }
                const textHtml = m.messageText ? `<div style="white-space:pre-wrap;word-break:break-word;">${esc(m.messageText)}</div>` : '';
                const ticks = m.mine
                    ? (m.read
                        ? '<span title="Seen by recipient" style="color:#0284c7;font-weight:800;letter-spacing:-1px;">✓✓</span>'
                        : '<span title="Sent (not seen yet)" style="color:#64748b;font-weight:700;">✓</span>')
                    : '';
                const time = formatChatTime(m.sentAt);
                return `<div class="ew-chat-bubble-row" style="margin-bottom:8px;display:flex;justify-content:${m.mine ? 'flex-end' : 'flex-start'};">
                    <div style="max-width:82%;padding:8px 11px;border-radius:12px;background:${bubbleBg};color:#0f172a;box-shadow:0 2px 6px rgba(15,23,42,.1);">
                        ${attachHtml}
                        ${textHtml}
                        <div style="font-size:10px;color:#64748b;text-align:right;margin-top:3px;display:flex;justify-content:flex-end;align-items:center;gap:4px;"><span>${esc(time)}</span>${ticks}</div>
                    </div>
                </div>`;
            }).join('')
            : '<p style="color:#64748b;text-align:center;margin:24px 0;">No messages yet. Say hello! 👋</p>';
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
        if (!window.__ewAiChatbotInitialized && !document.getElementById('ew-ai-chatbot-script')) {
            const aiScript = document.createElement('script');
            aiScript.id = 'ew-ai-chatbot-script';
            aiScript.src = '/js/ai-chatbot.js?v=8';
            document.body.appendChild(aiScript);
        }
    });
})();
