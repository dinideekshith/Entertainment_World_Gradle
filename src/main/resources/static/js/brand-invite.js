(() => {
    const params = new URLSearchParams(window.location.search);
    const token = (params.get('inviteToken') || '').trim();
    if (!token) return;

    function esc(v) {
        return String(v ?? '').replace(/[&<>"']/g, (m) => ({
            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
        }[m]));
    }

    async function initInviteModal() {
        const overlay = document.createElement('div');
        overlay.id = 'ew-invite-overlay';
        overlay.style.cssText = 'position:fixed;inset:0;z-index:99999;background:rgba(15,23,42,0.72);backdrop-filter:blur(6px);display:flex;align-items:center;justify-content:center;padding:16px;';
        overlay.innerHTML = `
            <div style="width:100%;max-width:440px;background:#ffffff;color:#0f172a;border-radius:16px;padding:24px;box-shadow:0 24px 60px rgba(0,0,0,0.35);font-family:Inter,Segoe UI,Arial,sans-serif;">
                <div style="font-size:12px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;color:#6366f1;margin-bottom:6px;">Workspace Invitation</div>
                <h2 id="ew-inv-title" style="margin:0 0 8px;font-size:20px;">Loading invite...</h2>
                <p id="ew-inv-desc" style="margin:0 0 16px;font-size:13px;color:#475569;line-height:1.5;">Verifying your workspace invitation token.</p>
                <form id="ew-inv-form" style="display:none;flex-direction:column;gap:12px;">
                    <div>
                        <label style="display:block;font-size:12px;font-weight:600;margin-bottom:4px;">Work Email</label>
                        <input id="ew-inv-email" type="email" readonly style="width:100%;box-sizing:border-box;padding:10px 12px;border:1px solid #cbd5e1;border-radius:8px;background:#f8fafc;color:#334155;">
                    </div>
                    <div>
                        <label style="display:block;font-size:12px;font-weight:600;margin-bottom:4px;">Full Name</label>
                        <input id="ew-inv-name" type="text" required placeholder="Your full name" style="width:100%;box-sizing:border-box;padding:10px 12px;border:1px solid #cbd5e1;border-radius:8px;">
                    </div>
                    <div>
                        <label style="display:block;font-size:12px;font-weight:600;margin-bottom:4px;">Create Password (min 6 chars)</label>
                        <input id="ew-inv-pass" type="password" minlength="6" required placeholder="Create your account password" style="width:100%;box-sizing:border-box;padding:10px 12px;border:1px solid #cbd5e1;border-radius:8px;">
                    </div>
                    <div id="ew-inv-err" style="display:none;color:#dc2626;font-size:12px;font-weight:600;"></div>
                    <button id="ew-inv-submit" type="submit" style="margin-top:4px;padding:11px 16px;border:none;border-radius:10px;background:#4f46e5;color:#fff;font-weight:600;font-size:14px;cursor:pointer;">Accept Invite &amp; Open Workspace</button>
                </form>
                <div id="ew-inv-close-wrap" style="margin-top:12px;text-align:right;">
                    <a href="/brands-login.html" style="font-size:12px;color:#64748b;text-decoration:none;">Back to Sign In</a>
                </div>
            </div>
        `;
        document.body.appendChild(overlay);

        const titleEl = document.getElementById('ew-inv-title');
        const descEl = document.getElementById('ew-inv-desc');
        const formEl = document.getElementById('ew-inv-form');
        const emailEl = document.getElementById('ew-inv-email');
        const nameEl = document.getElementById('ew-inv-name');
        const passEl = document.getElementById('ew-inv-pass');
        const errEl = document.getElementById('ew-inv-err');
        const submitBtn = document.getElementById('ew-inv-submit');

        try {
            const res = await fetch(`/api/v1/brand/invites/${encodeURIComponent(token)}`, { credentials: 'same-origin' });
            const data = await res.json().catch(() => ({}));
            if (!res.ok) {
                titleEl.textContent = 'Invitation Unavailable';
                descEl.textContent = data.message || 'This invitation link is invalid or has expired.';
                return;
            }
            titleEl.textContent = `Join ${data.brandName || 'Brand Workspace'}`;
            descEl.innerHTML = `You have been invited as <strong style="color:#4f46e5;">${esc(data.role)}</strong>. Set your password below to activate your seat.`;
            emailEl.value = data.email || '';
            nameEl.value = data.fullName || '';
            formEl.style.display = 'flex';

            formEl.addEventListener('submit', async (e) => {
                e.preventDefault();
                errEl.style.display = 'none';
                submitBtn.disabled = true;
                submitBtn.textContent = 'Activating...';
                try {
                    const accRes = await fetch(`/api/v1/brand/invites/${encodeURIComponent(token)}/accept`, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        credentials: 'same-origin',
                        body: JSON.stringify({
                            fullName: nameEl.value.trim(),
                            password: passEl.value
                        })
                    });
                    const accData = await accRes.json().catch(() => ({}));
                    if (!accRes.ok) {
                        errEl.textContent = accData.message || 'Could not accept invitation.';
                        errEl.style.display = 'block';
                        submitBtn.disabled = false;
                        submitBtn.textContent = 'Accept Invite & Open Workspace';
                        return;
                    }
                    window.location.href = '/dashboards/brands.html';
                } catch {
                    errEl.textContent = 'Network error while accepting invite.';
                    errEl.style.display = 'block';
                    submitBtn.disabled = false;
                    submitBtn.textContent = 'Accept Invite & Open Workspace';
                }
            });
        } catch {
            titleEl.textContent = 'Unable to Load Invite';
            descEl.textContent = 'Please check your connection and try again.';
        }
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initInviteModal);
    } else {
        initInviteModal();
    }
})();
