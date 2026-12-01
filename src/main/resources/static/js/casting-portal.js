(() => {
    const esc = (v) => String(v ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

    async function api(url, options = {}) {
        const res = await fetch(url, options);
        const ct = res.headers.get('content-type') || '';
        const data = ct.includes('application/json') ? await res.json().catch(() => ({})) : null;
        if (!res.ok) throw new Error(data?.message || data?.error || `Request failed (${res.status})`);
        return data ?? res;
    }

    async function initCastingWorkspace() {
        const root = document.getElementById('casting-live-workspace');
        if (!root) return;
        let ov;
        try {
            ov = await api('/api/casting/portal/overview');
        } catch {
            root.hidden = true;
            return;
        }
        root.hidden = false;
        root.innerHTML = `
            <div style="background:#fff;border:1px solid #e7e2d9;border-radius:16px;padding:1.5rem;margin:2rem auto;max-width:1180px;color:#1c1917;">
                <div style="display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:1rem;margin-bottom:1rem;">
                    <div>
                        <span style="font-size:0.78rem;font-weight:700;color:#be123c;text-transform:uppercase;">Live Casting Studio Workspace</span>
                        <h2 style="margin:0.2rem 0 0;">${esc(ov.companyName)} — Casting &amp; Talent Operations</h2>
                    </div>
                    <div id="cp-msg" style="font-size:0.88rem;font-weight:600;color:#15803d;"></div>
                </div>
                <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(140px,1fr));gap:10px;margin-bottom:1.25rem;">
                    <div style="background:#faf8f5;padding:10px;border-radius:10px;"><small>Projects</small><div style="font-size:1.3rem;font-weight:700;">${ov.totalProjects}</div></div>
                    <div style="background:#faf8f5;padding:10px;border-radius:10px;"><small>Active Calls</small><div style="font-size:1.3rem;font-weight:700;">${ov.activeCalls}</div></div>
                    <div style="background:#faf8f5;padding:10px;border-radius:10px;"><small>Applications</small><div style="font-size:1.3rem;font-weight:700;">${ov.totalApplications}</div></div>
                    <div style="background:#faf8f5;padding:10px;border-radius:10px;"><small>Shortlisted</small><div style="font-size:1.3rem;font-weight:700;">${ov.shortlistedCount}</div></div>
                    <div style="background:#faf8f5;padding:10px;border-radius:10px;"><small>Auditions</small><div style="font-size:1.3rem;font-weight:700;">${ov.auditionsCount}</div></div>
                    <div style="background:#faf8f5;padding:10px;border-radius:10px;"><small>Selected / Contracts</small><div style="font-size:1.3rem;font-weight:700;">${ov.selectedCount} / ${ov.contractsCount}</div></div>
                </div>

                <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:1rem;">
                    <button type="button" class="btn btn-primary btn-sm cp-tab" data-tab="projects">Projects &amp; Calls</button>
                    <button type="button" class="btn btn-outline-dark btn-sm cp-tab" data-tab="professionals">Discover Professionals</button>
                    <button type="button" class="btn btn-outline-dark btn-sm cp-tab" data-tab="applications">Applications &amp; Selection</button>
                    <button type="button" class="btn btn-outline-dark btn-sm cp-tab" data-tab="auditions">Audition Schedule</button>
                    <button type="button" class="btn btn-outline-dark btn-sm cp-tab" data-tab="contracts">Contracts &amp; Notifications</button>
                    <button type="button" class="btn btn-outline-dark btn-sm cp-tab" data-tab="vendors">Service Vendors</button>
                </div>

                <div id="cp-panel-projects" class="cp-panel">
                    <form id="cp-proj-form" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:10px;margin-bottom:1rem;background:#faf8f5;padding:1rem;border-radius:12px;">
                        <input id="cp-title" placeholder="Project Title *" required style="padding:8px;border:1px solid #d6d3cd;border-radius:8px;">
                        <input id="cp-type" placeholder="Type (Feature Film / Web)" value="Feature Film" style="padding:8px;border:1px solid #d6d3cd;border-radius:8px;">
                        <input id="cp-cat" placeholder="Required Category (Actor)" value="Actor" style="padding:8px;border:1px solid #d6d3cd;border-radius:8px;">
                        <input id="cp-loc" placeholder="Location" value="Hyderabad" style="padding:8px;border:1px solid #d6d3cd;border-radius:8px;">
                        <input id="cp-budget" placeholder="Compensation / Budget" value="₹50,000 / project" style="padding:8px;border:1px solid #d6d3cd;border-radius:8px;">
                        <input id="cp-deadline" type="date" style="padding:8px;border:1px solid #d6d3cd;border-radius:8px;">
                        <input id="cp-desc" placeholder="Project Description" style="padding:8px;border:1px solid #d6d3cd;border-radius:8px;grid-column:span 2;">
                        <button type="submit" class="btn btn-primary btn-sm">Publish Casting Call</button>
                    </form>
                    <div id="cp-proj-list"></div>
                </div>

                <div id="cp-panel-professionals" class="cp-panel" hidden>
                    <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
                        <input id="cp-pro-cat" placeholder="Category (Actor, Singer...)" style="padding:7px;border:1px solid #d6d3cd;border-radius:8px;">
                        <input id="cp-pro-city" placeholder="City" style="padding:7px;border:1px solid #d6d3cd;border-radius:8px;">
                        <input id="cp-pro-q" placeholder="Search name / skills" style="padding:7px;border:1px solid #d6d3cd;border-radius:8px;">
                        <button type="button" id="cp-pro-search" class="btn btn-primary btn-sm">Search Professionals</button>
                    </div>
                    <div id="cp-pro-list"></div>
                </div>

                <div id="cp-panel-applications" class="cp-panel" hidden><div id="cp-app-list"></div></div>
                <div id="cp-panel-auditions" class="cp-panel" hidden><div id="cp-aud-list"></div></div>
                <div id="cp-panel-contracts" class="cp-panel" hidden><div id="cp-ctr-list"></div></div>
                <div id="cp-panel-vendors" class="cp-panel" hidden>
                    <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
                        <input id="cp-ven-cat" placeholder="Vendor Category (Camera, Lighting...)" style="padding:7px;border:1px solid #d6d3cd;border-radius:8px;">
                        <input id="cp-ven-city" placeholder="City" style="padding:7px;border:1px solid #d6d3cd;border-radius:8px;">
                        <button type="button" id="cp-ven-search" class="btn btn-primary btn-sm">Search Service Vendors</button>
                    </div>
                    <div id="cp-ven-list"></div>
                </div>
            </div>`;

        const msgEl = document.getElementById('cp-msg');
        const notify = (m) => { msgEl.textContent = m; setTimeout(() => { msgEl.textContent = ''; }, 3500); };

        const loadProjects = async () => {
            const rows = await api('/api/casting/portal/projects');
            document.getElementById('cp-proj-list').innerHTML = rows.length
                ? rows.map((p) => `<div style="border:1px solid #e7e2d9;padding:10px;border-radius:10px;margin-bottom:8px;display:flex;justify-content:space-between;align-items:center;gap:8px;"><div><strong>${esc(p.projectTitle)}</strong> (${esc(p.projectType)} • ${esc(p.targetCategory)} • ${esc(p.location)}) — <em>${esc(p.status)}</em></div><div style="display:flex;gap:6px;"><button type="button" class="btn btn-outline-dark btn-sm cp-close-p" data-id="${p.id}" data-st="${p.status === 'ACTIVE' ? 'CLOSED' : 'ACTIVE'}">${p.status === 'ACTIVE' ? 'Close' : 'Activate'}</button>${p.status !== 'COMPLETED' ? `<button type="button" class="btn btn-primary btn-sm cp-close-p" data-id="${p.id}" data-st="COMPLETED">Mark Completed</button>` : ''}</div></div>`).join('')
                : '<p>No casting calls yet.</p>';
            document.querySelectorAll('.cp-close-p').forEach((b) => b.addEventListener('click', async () => {
                await api(`/api/casting/portal/projects/${b.dataset.id}/status`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ status: b.dataset.st }) });
                loadProjects();
            }));
        };

        const loadProfessionals = async () => {
            const params = new URLSearchParams();
            const c = document.getElementById('cp-pro-cat').value.trim();
            const l = document.getElementById('cp-pro-city').value.trim();
            const q = document.getElementById('cp-pro-q').value.trim();
            if (c) params.set('category', c);
            if (l) params.set('city', l);
            if (q) params.set('q', q);
            const rows = await api(`/api/casting/portal/professionals?${params.toString()}`);
            document.getElementById('cp-pro-list').innerHTML = rows.length
                ? rows.map((p) => `<div style="border:1px solid #e7e2d9;padding:10px;border-radius:10px;margin-bottom:8px;"><strong>${esc(p.fullName)}</strong> — ${esc(p.category)} (${esc(p.city)}) • ${esc(p.verificationStatus)}<br><small>${esc(p.bio)}</small></div>`).join('')
                : '<p>No matching professionals found.</p>';
        };

        const loadApplications = async () => {
            const rows = await api('/api/casting/portal/applications');
            document.getElementById('cp-app-list').innerHTML = rows.length ? rows.map((a) => `
                <div style="border:1px solid #e7e2d9;padding:10px;border-radius:10px;margin-bottom:8px;display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px;">
                    <div><strong>${esc(a.artistName)}</strong> (${esc(a.artistCategory)} • ${esc(a.artistCity)}) → <em>${esc(a.projectTitle)}</em> [<strong>${esc(a.status)}</strong>]</div>
                    <div style="display:flex;gap:6px;flex-wrap:wrap;">
                        <button type="button" class="btn btn-outline-dark btn-sm cpa-st" data-id="${a.id}" data-st="SHORTLISTED">Shortlist</button>
                        <button type="button" class="btn btn-outline-dark btn-sm cpa-aud" data-id="${a.id}">Schedule Audition</button>
                        <button type="button" class="btn btn-primary btn-sm cpa-sel" data-id="${a.id}">Select &amp; Contract</button>
                        <button type="button" class="btn btn-outline-danger btn-sm cpa-st" data-id="${a.id}" data-st="REJECTED">Reject</button>
                    </div>
                </div>`).join('') : '<p>No applications received yet.</p>';
            document.querySelectorAll('.cpa-st').forEach((b) => b.addEventListener('click', async () => {
                await api(`/api/casting/portal/applications/${b.dataset.id}/status`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ status: b.dataset.st }) });
                notify(`Updated to ${b.dataset.st}`);
                loadApplications();
            }));
            document.querySelectorAll('.cpa-aud').forEach((b) => b.addEventListener('click', async () => {
                const dt = prompt('Audition Date (YYYY-MM-DD):', new Date(Date.now() + 3 * 86400000).toISOString().slice(0, 10));
                if (!dt) return;
                const tm = prompt('Audition Time (e.g. 11:00 AM):', '11:00 AM');
                if (!tm) return;
                await api('/api/casting/portal/auditions', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ applicationId: Number(b.dataset.id), auditionDate: dt, auditionTime: tm, auditionMode: 'Online', locationOrLink: 'https://meet.entertainmentworld.com/audition' }) });
                notify('Audition scheduled and candidate notified.');
                loadApplications();
            }));
            document.querySelectorAll('.cpa-sel').forEach((b) => b.addEventListener('click', async () => {
                const amt = prompt('Agreed Compensation (INR):', '50000');
                if (amt === null) return;
                await api('/api/casting/portal/select', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ applicationId: Number(b.dataset.id), decision: 'SELECTED', createContract: true, agreedAmount: Number(amt || 0) }) });
                notify('Candidate selected and contract sent!');
                loadApplications();
            }));
        };

        const loadAuditions = async () => {
            const rows = await api('/api/casting/portal/auditions');
            document.getElementById('cp-aud-list').innerHTML = rows.length
                ? rows.map((x) => `<div style="border:1px solid #e7e2d9;padding:10px;border-radius:10px;margin-bottom:8px;"><strong>${esc(x.projectTitle)}</strong> — ${esc(x.artistName)} • ${esc(x.auditionDate)} ${esc(x.auditionTime)} (${esc(x.auditionMode)}) [<strong>${esc(x.status)}</strong>]</div>`).join('')
                : '<p>No auditions scheduled yet.</p>';
        };

        const loadContracts = async () => {
            const [ctrs, notifs] = await Promise.all([api('/api/casting/portal/contracts'), api('/api/casting/portal/notifications')]);
            document.getElementById('cp-ctr-list').innerHTML = `
                <h4>Casting Contracts (${ctrs.length})</h4>
                ${ctrs.map((c) => `<div style="border:1px solid #e7e2d9;padding:10px;border-radius:10px;margin-bottom:8px;"><strong>${esc(c.contractNumber)}</strong> — ${esc(c.secondPartyName)} • ₹${c.agreedAmount} [<strong>${esc(c.contractStatus)}</strong>]</div>`).join('') || '<p>No contracts yet.</p>'}
                <h4 style="margin-top:1rem;">Notifications (${notifs.length})</h4>
                ${notifs.map((n) => `<div style="border:1px solid #e7e2d9;padding:8px;border-radius:8px;margin-bottom:6px;"><strong>${esc(n.title)}</strong><br><small>${esc(n.message)}</small></div>`).join('') || '<p>No notifications.</p>'}`;
        };

        const loadVendors = async () => {
            const params = new URLSearchParams();
            const c = document.getElementById('cp-ven-cat').value.trim();
            const l = document.getElementById('cp-ven-city').value.trim();
            if (c) params.set('category', c);
            if (l) params.set('city', l);
            const rows = await api(`/api/casting/portal/vendors/search?${params.toString()}`);
            document.getElementById('cp-ven-list').innerHTML = rows.length
                ? rows.map((v) => `<div style="border:1px solid #e7e2d9;padding:10px;border-radius:10px;margin-bottom:8px;display:flex;justify-content:space-between;align-items:center;"><div><strong>${esc(v.businessName)}</strong> (${esc(v.vendorCategory)} • ${esc(v.city)}) — Starting ₹${v.startingPrice}</div><button type="button" class="btn btn-primary btn-sm cpv-enq" data-id="${v.vendorId}" data-name="${esc(v.businessName)}">Send Enquiry</button></div>`).join('')
                : '<p>No matching service vendors.</p>';
            document.querySelectorAll('.cpv-enq').forEach((b) => b.addEventListener('click', async () => {
                const dt = prompt(`Required Date (YYYY-MM-DD) for ${b.dataset.name}:`, new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10));
                if (!dt) return;
                const req = prompt('Service Requirements:', 'Production equipment / crew requirement');
                if (req === null) return;
                await api(`/api/casting/portal/vendors/${b.dataset.id}/enquiry`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ eventDate: dt, requirements: req, eventName: ov.companyName + ' Production' }) });
                notify('Vendor enquiry sent!');
            }));
        };

        document.querySelectorAll('.cp-tab').forEach((btn) => btn.addEventListener('click', () => {
            document.querySelectorAll('.cp-panel').forEach((p) => { p.hidden = p.id !== `cp-panel-${btn.dataset.tab}`; });
            if (btn.dataset.tab === 'projects') loadProjects();
            if (btn.dataset.tab === 'professionals') loadProfessionals();
            if (btn.dataset.tab === 'applications') loadApplications();
            if (btn.dataset.tab === 'auditions') loadAuditions();
            if (btn.dataset.tab === 'contracts') loadContracts();
            if (btn.dataset.tab === 'vendors') loadVendors();
        }));

        document.getElementById('cp-proj-form').addEventListener('submit', async (e) => {
            e.preventDefault();
            await api('/api/casting/portal/projects', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    projectTitle: document.getElementById('cp-title').value,
                    projectType: document.getElementById('cp-type').value,
                    targetCategory: document.getElementById('cp-cat').value,
                    location: document.getElementById('cp-loc').value,
                    budget: document.getElementById('cp-budget').value,
                    lastDateToApply: document.getElementById('cp-deadline').value || null,
                    projectDetails: document.getElementById('cp-desc').value,
                    status: 'ACTIVE'
                })
            });
            notify('Casting Call published!');
            e.target.reset();
            loadProjects();
        });

        document.getElementById('cp-pro-search').addEventListener('click', loadProfessionals);
        document.getElementById('cp-ven-search').addEventListener('click', loadVendors);
        loadProjects();
    }

    initCastingWorkspace();
})();
