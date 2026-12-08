(() => {
    const API_ROOT = '/api/v1/brand';
    let brandId = null;

    const plans = [
        { code: 'FREE', name: 'Free', price: 0, highlight: 'A simple way to get started', features: ['Basic filters', '1 active campaign', 'Locked', 'Views & applicants', '1 seat', 'Locked'] },
        { code: 'PREMIUM_1499', name: 'Premium', price: 1499, highlight: 'For brands ready to grow', features: ['Advanced filters', '5 active campaigns', 'Top 5 matches / campaign', 'ROI, reach & engagement', 'Up to 3 seats', 'Locked'] },
        { code: 'PRO_3999', name: 'Pro', price: 3999, highlight: 'For teams building at scale', features: ['Advanced filters', '20 active campaigns', 'Unlimited matches', 'Benchmarks included', 'Up to 10 seats', 'Creator team builder'] }
    ];
    const featureNames = ['Influencer search', 'Active campaigns', 'AI matching', 'Campaign analytics', 'Team seats', 'Influencer team builder'];
    const seatLimits = { FREE: 1, PREMIUM_1499: 3, PRO_3999: 10 };

    let current = 'FREE';
    let allTalents = [];
    let allCampaigns = [];
    let activeChatId = '';
    let editingCampaignId = null;
    let teamTalents = [];

    const $ = (s) => document.querySelector(s);
    const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
    const money = (v) => '₹' + Number(v || 0).toLocaleString('en-IN');

    async function rootApi(path, options = {}) {
        const res = await fetch(API_ROOT + path, {
            credentials: 'same-origin',
            headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
            ...options
        });
        if (res.status === 401 || res.status === 403) {
            window.location.href = '/brands-login.html';
            throw new Error('Authentication required');
        }
        if (!res.ok) {
            let reason = `Request failed (${res.status})`;
            try {
                const d = await res.json();
                reason = d.detail || d.message || d.error || reason;
            } catch {}
            throw new Error(reason);
        }
        if (res.status === 204) return null;
        return res.json();
    }

    async function api(path, options = {}) {
        if (!brandId) throw new Error('Brand workspace is not initialized.');
        return rootApi(`/${brandId}${path}`, options);
    }

    function setPage(page) {
        document.querySelectorAll('main section[id^="page-"]').forEach((s) => { s.hidden = s.id !== 'page-' + page; });
        document.querySelectorAll('.nav').forEach((n) => n.classList.toggle('active', n.dataset.page === page));
        const labels = {
            subscription: 'My subscription',
            company: 'Company details',
            talents: 'Discover talent',
            wishlist: 'Wishlist',
            campaigns: 'Project posts',
            'promotional-posts': 'Promotional posts',
            messages: 'Messages',
            reviews: 'Creator reviews',
            requests: 'Requests & alerts',
            billing: 'Payments & invoices',
            'team-builder': 'Influencer Team Builder',
            'team-seats': 'Team seats'
        };
        const title = labels[page] || labels.subscription;
        $('#crumb').textContent = title;
        $('#pageTitle').textContent = title;
        if (page === 'company') loadCompany();
        if (page === 'talents') searchTalents();
        if (page === 'wishlist') loadWishlist();
        if (page === 'campaigns') loadCampaigns();
        if (page === 'promotional-posts') loadPromotionalPosts();
        if (page === 'messages') loadMessageContacts();
        if (page === 'reviews') loadReviews();
        if (page === 'requests') loadRequestsAndNotifications();
        if (page === 'billing') loadInvoices();
        if (page === 'team-builder') loadTeamBuilder();
        if (page === 'team-seats') loadTeamSeats();
    }

    document.querySelectorAll('[data-page]').forEach((n) => n.addEventListener('click', () => setPage(n.dataset.page)));

    function renderPlans() {
        const list = $('#plans');
        if (!list) return;
        list.innerHTML = plans.map((p) => `
            <article class="plan ${current === p.code ? 'current' : ''}">
                <div style="display:flex;justify-content:space-between;align-items:center">
                    <h2 style="margin:0;font-size:20px">${p.name}</h2>
                    ${current === p.code ? '<span class="badge">CURRENT PLAN</span>' : ''}
                </div>
                <div class="price">${money(p.price)} <small>/ month</small></div>
                <div class="muted">${p.highlight}</div>
                <ul class="list">${featureNames.map((f, i) => `<li><span>${f}</span><b>${p.features[i]}</b></li>`).join('')}</ul>
                <button class="button" ${current === p.code ? 'disabled' : ''} data-plan="${p.code}">
                    ${current === p.code ? 'Your current plan' : 'Choose ' + p.name}
                </button>
            </article>
        `).join('');
        $('#currentPlan').textContent = (plans.find((p) => p.code === current) || plans[0]).name;
        list.querySelectorAll('[data-plan]').forEach((b) => {
            b.onclick = async () => {
                try {
                    const p = await api('/subscription', { method: 'PUT', body: JSON.stringify({ planType: b.dataset.plan }) });
                    current = p.planType;
                    renderPlans();
                    $('#subscriptionMessage').textContent = `Plan updated to ${current}. Payment gateway integration is managed externally.`;
                } catch (e) {
                    $('#subscriptionMessage').textContent = e.message;
                }
            };
        });
    }

    function refreshCompanyLogo() {
        const form = $('#companyForm');
        if (!form) return;
        const input = form.elements.logoUrl;
        const preview = $('#companyLogoPreview');
        const url = input.value.trim();
        preview.hidden = !url;
        if (url) {
            preview.onerror = () => { preview.hidden = true; };
            preview.src = url;
        } else {
            preview.removeAttribute('src');
        }
    }

    function setCompanyEditing(enabled) {
        const form = $('#companyForm');
        if (!form) return;
        form.querySelectorAll('input,select,textarea').forEach((el) => { el.disabled = !enabled; });
        $('#editCompany').hidden = enabled;
        $('#saveCompany').hidden = !enabled;
    }

    async function loadCompany() {
        try {
            const p = await api('/profile');
            const form = $('#companyForm');
            form.reset();
            Object.entries(p).forEach(([k, v]) => {
                const el = form.elements.namedItem(k);
                if (!el || v == null) return;
                if (el.tagName === 'SELECT' && ![...el.options].some((o) => o.value === String(v))) {
                    const option = document.createElement('option');
                    option.value = v;
                    option.textContent = v;
                    el.add(option);
                }
                el.value = v;
            });
            refreshCompanyLogo();
            updateBrandHeaderLabels(p.brandName, p.accountEmail);
            $('#companyMessage').textContent = '';
            $('#goDiscover').hidden = false;
            setCompanyEditing(![p.brandName, p.companyType, p.industryCategory].every((v) => String(v || '').trim()));
        } catch (e) {
            $('#companyMessage').textContent = 'Could not load profile: ' + e.message;
            setCompanyEditing(true);
        }
    }

    $('#companyForm')?.elements.logoUrl?.addEventListener('input', refreshCompanyLogo);
    $('#editCompany')?.addEventListener('click', () => {
        setCompanyEditing(true);
        $('#companyMessage').textContent = 'Edit your company information, then save your changes.';
    });

    $('#companyForm')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const b = $('#saveCompany');
        b.disabled = true;
        b.textContent = 'Saving…';
        const data = Object.fromEntries(new FormData(e.currentTarget).entries());
        data.establishedYear = data.establishedYear ? Number(data.establishedYear) : null;
        try {
            const p = await api('/profile', { method: 'PUT', body: JSON.stringify(data) });
            updateBrandHeaderLabels(p.brandName || data.brandName, p.accountEmail);
            $('#companyMessage').textContent = 'Company details saved.';
            $('#goDiscover').hidden = false;
            setCompanyEditing(false);
        } catch (err) {
            $('#companyMessage').textContent = 'Could not save details: ' + err.message;
        } finally {
            b.disabled = false;
            b.textContent = 'Save company details';
        }
    });

    $('#goDiscover')?.addEventListener('click', () => {
        setPage('talents');
        $('#searchForm [name=q]')?.focus();
    });

    function renderTalent(t) {
        return `
            <article class="card">
                <div class="card-top">
                    <div>
                        <h3>${esc(t.fullName)}</h3>
                        <div class="muted">${esc(t.category)} · ${esc(t.city || 'Location not listed')}</div>
                    </div>
                    <div class="rate">★ ${Number(t.averageRating || 0).toFixed(1)}</div>
                </div>
                <div style="margin-top:12px">
                    <span class="tag">${esc(t.specialty || t.category || 'Creator')}</span>
                    <span class="tag">${esc(t.gender || 'Talent')}</span>
                    <span class="tag">${t.verified ? 'Verified' : 'Community profile'}</span>
                    <span class="tag">${esc(t.languages || 'Languages not listed')}</span>
                </div>
                <p class="sub" style="margin:13px 0 0">Base rate: <b>${money(t.baseRate)}</b> · Engagement ${Number(t.engagementRate || 0).toFixed(1)}%</p>
                <div class="card-actions">
                    <button class="button light" data-wishlist="${t.id}">♡ Add to wishlist</button>
                    <button class="button secondary" data-invite="${t.id}">Send Collaboration Request</button>
                    <button class="button" data-message="${t.id}" data-ew-connect-talent="${t.id}">🤝 Mutual Connect</button>
                </div>
            </article>
        `;
    }

    function bindTalentActions(root) {
        root.querySelectorAll('[data-wishlist]').forEach((b) => {
            b.onclick = async () => {
                try {
                    await api('/wishlist', { method: 'POST', body: JSON.stringify({ talentId: Number(b.dataset.wishlist), folderName: 'My shortlist' }) });
                    b.textContent = '♥ Added to wishlist';
                    b.disabled = true;
                } catch (e) {
                    b.textContent = e.message.includes('already') ? '♥ Already saved' : 'Could not save';
                }
            };
        });
        root.querySelectorAll('[data-invite]').forEach((b) => {
            b.onclick = async () => {
                b.disabled = true;
                try {
                    if (!allCampaigns.length) {
                        allCampaigns = await api('/campaigns').catch(() => []);
                    }
                    const latestCampaign = allCampaigns[0] || null;
                    await api('/requests', {
                        method: 'POST',
                        body: JSON.stringify({
                            talentId: Number(b.dataset.invite),
                            campaignId: latestCampaign ? latestCampaign.id : null,
                            campaignTitle: latestCampaign ? latestCampaign.title : 'Direct Brand Collaboration',
                            message: latestCampaign ? `Collaboration invitation for ${latestCampaign.title}` : 'Direct brand collaboration inquiry'
                        })
                    });
                    b.textContent = '✓ Request Sent';
                } catch (e) {
                    b.disabled = false;
                    b.textContent = e.message || 'Retry';
                }
            };
        });
        root.querySelectorAll('[data-message]').forEach((b) => {
            b.onclick = () => window.EWWorkflowChat?.mutualConnect({ talentId: Number(b.dataset.message) }, b);
        });
    }

    async function searchTalents(e) {
        if (e) e.preventDefault();
        const f = new FormData($('#searchForm'));
        const params = new URLSearchParams();
        if (f.get('q')) params.set('q', f.get('q'));
        if (f.get('category')) params.set('category', f.get('category'));
        if (f.get('specialty')) params.set('specialty', f.get('specialty'));
        const box = $('#talentResults');
        box.innerHTML = '<div class="empty">Searching creators…</div>';
        try {
            const onlyWishlisted = f.get('wishlistFilter') === 'wishlisted';
            const [talents, wishlistItems] = await Promise.all([
                api('/talents?' + params.toString()),
                onlyWishlisted ? api('/wishlist') : Promise.resolve(null)
            ]);
            allTalents = talents;
            if (onlyWishlisted && Array.isArray(wishlistItems)) {
                const wishIds = new Set(wishlistItems.map((w) => Number(w.talentId)));
                allTalents = allTalents.filter((t) => wishIds.has(Number(t.id)));
            }
            if (f.get('specialty')) allTalents = allTalents.filter((t) => (t.specialty || '').toLowerCase().includes(f.get('specialty').toLowerCase()));
            if (f.get('city')) allTalents = allTalents.filter((t) => (t.city || '').toLowerCase().includes(f.get('city').toLowerCase()));
            if (f.get('language')) allTalents = allTalents.filter((t) => (t.languages || '').toLowerCase().includes(f.get('language').toLowerCase()));
            if (f.get('minFollowers')) allTalents = allTalents.filter((t) => Number(t.followerCount || 0) >= Number(f.get('minFollowers')));
            if (f.get('minEngagement')) allTalents = allTalents.filter((t) => Number(t.engagementRate || 0) >= Number(f.get('minEngagement')));
            if (f.get('minRating')) allTalents = allTalents.filter((t) => Number(t.averageRating || 0) >= Number(f.get('minRating')));
            if (f.get('maxBudget')) allTalents = allTalents.filter((t) => Number(t.baseRate || 0) <= Number(f.get('maxBudget')));
            box.innerHTML = allTalents.length
                ? allTalents.map(renderTalent).join('')
                : `<div class="empty">${onlyWishlisted ? 'No wishlisted creators matched these filters.' : 'No registered creators matched these filters yet.'}</div>`;
            bindTalentActions(box);
            await loadMessageContacts(false);
        } catch (err) {
            box.innerHTML = `<div class="empty">${esc(err.message)}</div>`;
        }
    }

    $('#searchForm')?.addEventListener('submit', searchTalents);

    async function loadWishlist() {
        const box = $('#wishlistResults');
        box.innerHTML = '<div class="empty">Loading your shortlist…</div>';
        try {
            const [items, talents] = await Promise.all([api('/wishlist'), api('/talents')]);
            allTalents = talents;
            const byId = new Map(talents.map((t) => [t.id, t]));
            box.innerHTML = items.length ? items.map((i) => {
                const t = byId.get(i.talentId);
                if (!t) return `<article class="card"><p>Saved creator #${i.talentId}</p><button class="button secondary" data-remove="${i.id}">Remove</button></article>`;
                return renderTalent(t).replace('</article>', `<div class="card-actions"><button class="button secondary" data-remove="${i.id}">Remove from wishlist</button></div></article>`);
            }).join('') : '<div class="empty">Your wishlist is empty. Search talent and add creators you want to revisit.</div>';
            bindTalentActions(box);
            box.querySelectorAll('[data-remove]').forEach((b) => {
                b.onclick = async () => {
                    try {
                        await api('/wishlist/' + b.dataset.remove, { method: 'DELETE' });
                        loadWishlist();
                    } catch (e) {
                        $('#companyMessage').textContent = e.message;
                    }
                };
            });
            await loadMessageContacts(false);
        } catch (e) {
            box.innerHTML = `<div class="empty">${esc(e.message)}</div>`;
        }
    }

    async function openChat(id) {
        activeChatId = String(id);
        setPage('messages');
        await loadMessageContacts();
        $('#chatTalent').value = activeChatId;
        await loadChat();
        $('#chatText')?.focus();
    }

    async function loadMessageContacts() {
        try {
            if (!allTalents.length) allTalents = await api('/talents');
            const select = $('#chatTalent');
            const previous = activeChatId || select.value;
            select.innerHTML = '<option value="">Select a creator to open chat</option>' +
                allTalents.map((t) => `<option value="${t.id}">${esc(t.fullName)} · ${esc(t.category)}</option>`).join('');
            if (previous && allTalents.some((t) => String(t.id) === String(previous))) select.value = previous;
            if (select.value) {
                activeChatId = select.value;
                await loadChat();
            } else {
                $('#chatMessages').innerHTML = '<div class="empty">Choose a creator to start or view a collaboration conversation.</div>';
                $('#chatText').disabled = true;
                $('#sendChat').disabled = true;
            }
        } catch (e) {
            $('#chatMessages').innerHTML = `<div class="empty">${esc(e.message)}</div>`;
        }
    }

    async function loadChat() {
        const id = $('#chatTalent').value;
        if (!id) {
            $('#chatText').disabled = true;
            $('#sendChat').disabled = true;
            return;
        }
        activeChatId = id;
        $('#chatText').disabled = false;
        $('#sendChat').disabled = false;
        try {
            const messages = await api('/chat/' + id);
            const box = $('#chatMessages');
            box.innerHTML = messages.length
                ? messages.map((m) => `<div class="bubble ${m.senderType === 'BRAND' ? 'brand-msg' : ''}">${esc(m.message)}<small>${m.senderType === 'BRAND' ? 'You' : 'Creator'} · ${esc((m.sentAt || '').replace('T', ' ').slice(0, 16))}</small></div>`).join('')
                : '<div class="empty">No messages yet. Start the conversation with your project details.</div>';
            box.scrollTop = box.scrollHeight;
        } catch (e) {
            $('#chatMessage').textContent = e.message;
        }
    }

    $('#chatTalent')?.addEventListener('change', loadChat);
    $('#chatForm')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const text = $('#chatText').value.trim();
        const id = $('#chatTalent').value;
        if (!text || !id) return;
        $('#sendChat').disabled = true;
        try {
            await api('/chat/' + id, { method: 'POST', body: JSON.stringify({ message: text }) });
            $('#chatText').value = '';
            $('#chatMessage').textContent = 'Message sent.';
            await loadChat();
        } catch (err) {
            $('#chatMessage').textContent = 'Could not send message: ' + err.message;
        } finally {
            $('#sendChat').disabled = false;
        }
    });

    async function loadCampaigns() {
        try {
            const [items, viewData] = await Promise.all([
                api('/campaigns'),
                api('/promo-views').catch(() => ({ byCampaignId: {}, totalViews: 0 }))
            ]);
            const viewsByCampaign = viewData?.byCampaignId || {};
            allCampaigns = items;
            const box = $('#campaignResults');
            box.innerHTML = items.length ? items.map((c) => {
                const vw = viewsByCampaign[String(c.id)] || { views: 0, uniqueViewers: 0 };
                return `
                <article class="card">
                    <div class="card-top">
                        <div><h3>${esc(c.title)}</h3><div class="muted">${esc(c.shootType || 'Collaboration')} · ${esc(c.shootCity || 'Remote')}</div></div>
                        <span class="badge">${esc(c.status || 'ACTIVE')}</span>
                    </div>
                    <p class="sub">${esc(c.brief)}</p>
                    <div>
                        <span class="tag">${esc(c.deliverables || 'Deliverables to discuss')}</span>
                        <span class="tag">${money(c.budgetPerTalent)} / talent</span>
                        <span class="tag" style="background:#ecfdf5;color:#065f46;font-weight:700;">👁 ${Number(vw.views || 0)} views (${Number(vw.uniqueViewers || 0)} unique)</span>
                        ${c.usageRightsDuration ? `<span class="tag">${esc(c.usageRightsDuration)} usage rights</span>` : ''}
                    </div>
                    <p class="muted" style="font-size:12px">Posted ${esc((c.createdAt || '').replace('T', ' ').slice(0, 16))}</p>
                    <div class="card-actions"><button class="button secondary" data-edit-campaign="${c.id}">Edit post</button></div>
                </article>`;
            }).join('') : '<div class="empty">No project posts yet. Use the form to post an upcoming ad or collaboration.</div>';
            const byId = new Map(items.map((c) => [String(c.id), c]));
            box.querySelectorAll('[data-edit-campaign]').forEach((b) => {
                b.onclick = () => beginCampaignEdit(byId.get(String(b.dataset.editCampaign)));
            });
        } catch (e) {
            $('#campaignResults').innerHTML = `<div class="empty">${esc(e.message)}</div>`;
        }
    }

    async function loadPromotionalPosts() {
        const box = $('#promoPostResults');
        if (!box) return;
        try {
            const posts = await api('/promotional-posts');
            box.innerHTML = posts.length ? posts.map((p) => {
                const isDirect = /\.(mp4|webm|ogg|mov|m4v)(\?.*)?$/i.test(p.videoUrl || '') || String(p.videoUrl || '').startsWith('/uploads/');
                const mediaPreview = isDirect
                    ? `<video controls playsinline style="width:100%;max-height:190px;border-radius:10px;background:#000;margin:8px 0;" src="${esc(p.videoUrl)}"${p.thumbUrl ? ` poster="${esc(p.thumbUrl)}"` : ''}></video>`
                    : `<p style="margin:8px 0;"><a class="button secondary" href="${esc(p.videoUrl)}" target="_blank" rel="noopener noreferrer">Open Video Link ↗</a></p>`;
                return `
                    <article class="card">
                        <div class="card-top">
                            <div><h3>${esc(p.title)}</h3><div class="muted">${esc(p.platforms || 'Entertainment World')} · ${esc(p.targetLocations || 'Pan-India')}</div></div>
                            <span class="badge">${esc(p.status || 'ACTIVE')}</span>
                        </div>
                        ${mediaPreview}
                        <p class="sub">${esc(p.description || '')}</p>
                        <div>
                            <span class="tag" style="background:#ecfdf5;color:#065f46;font-weight:700;">👁 ${Number(p.views || 0)} views (${Number(p.uniqueViewers || 0)} unique)</span>
                            ${p.offerCode ? `<span class="tag">Code: ${esc(p.offerCode)}</span>` : ''}
                        </div>
                        <p class="muted" style="font-size:12px">Published ${esc((p.createdAt || '').replace('T', ' ').slice(0, 16))}</p>
                        <div class="card-actions"><button type="button" class="button secondary" data-delete-promo-post="${p.id}">Delete</button></div>
                    </article>`;
            }).join('') : '<div class="empty">No promotional video posts published yet. Use the form above to upload your first promotional video.</div>';

            box.querySelectorAll('[data-delete-promo-post]').forEach((btn) => {
                btn.onclick = async () => {
                    try {
                        await api(`/promotional-posts/${btn.dataset.deletePromoPost}`, { method: 'DELETE' });
                        await loadPromotionalPosts();
                    } catch (err) {
                        const msg = $('#promoPostMessage');
                        if (msg) msg.textContent = err.message;
                    }
                };
            });
        } catch (e) {
            box.innerHTML = `<div class="empty">${esc(e.message)}</div>`;
        }
    }

    $('#promoPostForm')?.addEventListener('submit', async (ev) => {
        ev.preventDefault();
        const form = ev.target;
        const msg = $('#promoPostMessage');
        const submitBtn = $('#publishPromoPost');
        if (msg) msg.textContent = '';
        if (submitBtn) submitBtn.disabled = true;
        try {
            const fd = new FormData(form);
            const res = await fetch('/api/v1/brand/promotional-posts', {
                method: 'POST',
                credentials: 'same-origin',
                body: fd
            });
            const data = await res.json().catch(() => ({}));
            if (!res.ok) throw new Error(data.message || data.error || 'Could not publish promotional video.');
            form.reset();
            if (msg) msg.textContent = 'Promotional video published to User Dashboard!';
            await loadPromotionalPosts();
        } catch (err) {
            if (msg) msg.textContent = err.message;
        } finally {
            if (submitBtn) submitBtn.disabled = false;
        }
    });

    function beginCampaignEdit(c) {
        if (!c) return;
        const f = $('#campaignForm');
        editingCampaignId = c.id;
        ['title', 'shootType', 'shootCity', 'budgetPerTalent', 'deliverables', 'usageRightsDuration', 'brief'].forEach((k) => {
            f.elements[k].value = c[k] ?? '';
        });
        f.elements.productShippingRequired.checked = Boolean(c.productShippingRequired);
        $('#postCampaign').textContent = 'Save project changes';
        $('#cancelCampaignEdit').hidden = false;
        $('#campaignMessage').textContent = 'Editing ' + c.title + '.';
        f.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }

    function resetCampaignEdit() {
        editingCampaignId = null;
        $('#campaignForm').reset();
        $('#postCampaign').textContent = 'Post upcoming project';
        $('#cancelCampaignEdit').hidden = true;
    }

    $('#cancelCampaignEdit')?.addEventListener('click', () => {
        resetCampaignEdit();
        $('#campaignMessage').textContent = 'Edit cancelled.';
    });

    $('#campaignForm')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const b = $('#postCampaign');
        const f = e.currentTarget;
        const wasEditing = editingCampaignId !== null;
        b.disabled = true;
        b.textContent = wasEditing ? 'Saving…' : 'Posting…';
        const data = Object.fromEntries(new FormData(f).entries());
        data.budgetPerTalent = Number(data.budgetPerTalent || 0);
        data.productShippingRequired = f.elements.productShippingRequired.checked;
        try {
            await api(wasEditing ? '/campaigns/' + editingCampaignId : '/campaigns', {
                method: wasEditing ? 'PUT' : 'POST',
                body: JSON.stringify(data)
            });
            resetCampaignEdit();
            $('#campaignMessage').textContent = wasEditing ? 'Project post updated.' : 'Your upcoming project was posted.';
            await loadCampaigns();
        } catch (err) {
            $('#campaignMessage').textContent = 'Could not ' + (wasEditing ? 'save changes: ' : 'post the project: ') + err.message;
        } finally {
            b.disabled = false;
            b.textContent = editingCampaignId !== null ? 'Save project changes' : 'Post upcoming project';
        }
    });

    async function loadRequestsAndNotifications() {
        const requestBox = $('#requestResults');
        const noticeBox = $('#notificationResults');
        requestBox.innerHTML = '<div class="empty">Loading requests…</div>';
        noticeBox.innerHTML = '<div class="empty">Loading notifications…</div>';
        try {
            const [requests, notifications, talents] = await Promise.all([api('/requests'), api('/notifications'), api('/talents')]);
            const names = new Map(talents.map((t) => [String(t.id), t.fullName]));
            requestBox.innerHTML = requests.length ? requests.slice().sort((a, b) => String(b.sentAt).localeCompare(String(a.sentAt))).map((r) => {
                const status = String(r.status || '').replaceAll('_', ' ');
                const expiry = r.expiresAt ? new Date(r.expiresAt) : null;
                let timing = '';
                if (r.status === 'PENDING_RESPONSE' && expiry && !Number.isNaN(expiry.valueOf())) {
                    const ms = expiry - Date.now();
                    timing = ms > 0 ? ` · Expires in ${Math.ceil(ms / 86400000)} day(s)` : ' · Withdrawal is being processed';
                }
                return `<article class="card"><div class="card-top"><div><h3>${esc(names.get(String(r.talentId)) || 'Creator #' + r.talentId)}</h3><div class="muted">${esc(r.campaignTitle || 'Campaign request #' + r.id)}</div></div><span class="badge">${esc(status)}</span></div><p class="sub">Sent ${esc((r.sentAt || '').replace('T', ' ').slice(0, 16))}${esc(timing)}</p></article>`;
            }).join('') : '<div class="empty">No campaign requests yet. Send a collaboration request to a creator to track it here.</div>';
            noticeBox.innerHTML = notifications.length ? notifications.map((n) => `
                <article class="card">
                    <div class="card-top">
                        <div><h3>${esc(String(n.type || 'Notification').replaceAll('_', ' '))}</h3><p class="sub">${esc(n.message)}</p><div class="muted">${esc((n.createdAt || '').replace('T', ' ').slice(0, 16))}</div></div>
                        <span class="badge">${n.read ? 'Read' : 'New'}</span>
                    </div>
                    ${n.read ? '' : `<div class="card-actions"><button class="button secondary" data-read="${n.id}">Mark as read</button></div>`}
                </article>
            `).join('') : '<div class="empty">No notifications yet.</div>';
            noticeBox.querySelectorAll('[data-read]').forEach((b) => {
                b.onclick = async () => {
                    b.disabled = true;
                    try {
                        await api('/notifications/' + b.dataset.read + '/read', { method: 'PATCH' });
                        await loadRequestsAndNotifications();
                    } catch {
                        b.disabled = false;
                        b.textContent = 'Could not mark as read';
                    }
                };
            });
        } catch (e) {
            requestBox.innerHTML = `<div class="empty">Could not load requests: ${esc(e.message)}</div>`;
            noticeBox.innerHTML = `<div class="empty">Could not load notifications: ${esc(e.message)}</div>`;
        }
    }

    async function loadInvoices() {
        const box = $('#invoiceResults');
        box.innerHTML = '<div class="empty">Loading invoices…</div>';
        try {
            const invoices = await api('/invoices');
            box.innerHTML = invoices.length ? invoices.map((i) => `
                <article class="card">
                    <div class="card-top"><div><h3>${esc(i.invoiceNumber || 'Invoice #' + i.id)}</h3><div class="muted">Issued ${esc((i.createdAt || '').replace('T', ' ').slice(0, 16))}</div></div><span class="badge">${esc(i.status || 'PENDING')}</span></div>
                    <p class="sub">Subtotal ${money(i.subtotal)} · GST ${money(i.gstAmount)} · TDS ${money(i.tdsAmount)}</p>
                    <p><b>Total due: ${money(i.totalAmount)}</b></p>
                    ${i.status === 'PAID' ? '<p class="status">Payment recorded.</p>' : `<div class="card-actions"><button class="button light" data-paid="${i.id}">Record payment received</button></div>`}
                </article>
            `).join('') : '<div class="empty">No invoices yet. Enter an amount above to create one.</div>';
            box.querySelectorAll('[data-paid]').forEach((b) => {
                b.onclick = async () => {
                    b.disabled = true;
                    try {
                        await api('/invoices/' + b.dataset.paid + '/paid', { method: 'PATCH' });
                        await loadInvoices();
                    } catch (e) {
                        b.disabled = false;
                        b.textContent = 'Could not record payment: ' + e.message;
                    }
                };
            });
        } catch (e) {
            box.innerHTML = `<div class="empty">Could not load invoices: ${esc(e.message)}</div>`;
        }
    }

    $('#invoiceForm')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const message = $('#invoiceMessage');
        const btn = e.currentTarget.querySelector('button');
        const subtotal = Number(new FormData(e.currentTarget).get('subtotal'));
        btn.disabled = true;
        message.textContent = 'Creating invoice…';
        try {
            await api('/invoices', { method: 'POST', body: JSON.stringify({ subtotal }) });
            e.currentTarget.reset();
            message.textContent = 'Invoice created.';
            await loadInvoices();
        } catch (err) {
            message.textContent = 'Could not create invoice: ' + err.message;
        } finally {
            btn.disabled = false;
        }
    });

    async function loadTeamBuilder() {
        const creatorBox = $('#teamCreatorList');
        const savedBox = $('#squadResults');
        creatorBox.innerHTML = '<div class="empty">Loading creators…</div>';
        $('#teamMessage').textContent = '';
        try {
            const [talents, campaigns] = await Promise.all([api('/talents'), api('/campaigns')]);
            teamTalents = talents;
            $('#teamCampaign').innerHTML = '<option value="">No linked project</option>' +
                campaigns.map((c) => `<option value="${c.id}">${esc(c.title)}</option>`).join('');
            creatorBox.innerHTML = talents.length ? talents.map((t) => `
                <label class="team-choice">
                    <input type="checkbox" name="talentIds" value="${t.id}" data-rate="${Number(t.baseRate || 0)}">
                    <span>
                        <strong>${esc(t.fullName)}</strong>
                        <span class="muted">${esc(t.category)} · ${esc(t.specialty || 'Creator')} · ${esc(t.city || 'Location not listed')}</span>
                        <span class="muted" style="display:block;font-size:12px;margin-top:5px">Estimated base rate ${money(t.baseRate)}</span>
                    </span>
                </label>
            `).join('') : '<div class="empty">No registered creators are available yet.</div>';
            creatorBox.querySelectorAll('input[type="checkbox"]').forEach((input) => input.addEventListener('change', renderTeamBudget));
            renderTeamBudget();
            const pro = current === 'PRO_3999';
            $('#teamPlanNotice').hidden = pro;
            $('#saveTeam').disabled = !pro;
            $('#saveTeam').textContent = pro ? 'Save creator team' : 'Pro plan required to save';
            if (pro) {
                await loadSavedTeams();
            } else {
                savedBox.innerHTML = '<div class="empty">Saved teams are available on the Pro plan.</div>';
            }
        } catch (e) {
            creatorBox.innerHTML = `<div class="empty">Could not load creators: ${esc(e.message)}</div>`;
            savedBox.innerHTML = '';
        }
    }

    function renderTeamBudget() {
        const chosen = [...document.querySelectorAll('#teamCreatorList input[type="checkbox"]:checked')];
        const total = chosen.reduce((sum, input) => sum + Number(input.dataset.rate || 0), 0);
        $('#selectedTalentCount').textContent = `${chosen.length} ${chosen.length === 1 ? 'creator' : 'creators'} selected`;
        $('#teamTotal').textContent = money(total);
    }

    async function loadSavedTeams() {
        const box = $('#squadResults');
        try {
            const squads = await api('/squads');
            box.innerHTML = squads.length ? squads.map((s) => {
                const names = (s.talentIds || '').split(',').map((id) => teamTalents.find((t) => String(t.id) === id.trim())?.fullName).filter(Boolean);
                return `<article class="card"><div class="card-top"><div><h3>${esc(s.squadName || 'Creator team')}</h3><div class="muted">${names.length ? names.map(esc).join(' · ') : 'Creators selected'}</div></div><strong>${money(s.combinedBudget)}</strong></div></article>`;
            }).join('') : '<div class="empty">No teams saved yet. Select creators above to create your first campaign team.</div>';
        } catch (e) {
            box.innerHTML = `<div class="empty">Could not load saved teams: ${esc(e.message)}</div>`;
        }
    }

    $('#teamUpgrade')?.addEventListener('click', () => setPage('subscription'));
    $('#teamForm')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        if (current !== 'PRO_3999') return;
        const form = e.currentTarget;
        const chosen = [...form.querySelectorAll('input[name="talentIds"]:checked')];
        const message = $('#teamMessage');
        const button = $('#saveTeam');
        if (chosen.length < 2) {
            message.textContent = 'Select at least two creators to build a team.';
            return;
        }
        const campaignId = $('#teamCampaign').value;
        const body = { squadName: form.elements.squadName.value.trim(), talentIds: chosen.map((input) => input.value).join(','), campaignId: campaignId ? Number(campaignId) : null };
        button.disabled = true;
        message.textContent = 'Saving team…';
        try {
            await api('/squads', { method: 'POST', body: JSON.stringify(body) });
            message.textContent = 'Creator team saved.';
            form.reset();
            renderTeamBudget();
            await loadSavedTeams();
        } catch (err) {
            message.textContent = 'Could not save team: ' + err.message;
        } finally {
            button.disabled = false;
        }
    });

    async function loadTeamSeats() {
        const box = $('#teamSeatResults');
        const message = $('#teamSeatMessage');
        const form = $('#teamSeatForm');
        const limit = seatLimits[current] || 1;
        message.textContent = '';
        try {
            const [members, profile] = await Promise.all([api('/team-members'), api('/profile')]);
            const used = members.length + 1;
            const available = Math.max(0, limit - used);
            $('#seatUsage').textContent = `${used} of ${limit} seats used` + (available ? ` · ${available} available` : ' · plan limit reached');
            box.innerHTML = `<article class="card"><h3>Brand owner</h3><div class="muted">${esc($('#brandLabel').textContent)} · ${esc($('#accountEmailLabel').textContent || 'Owner account')}</div><div class="muted">${esc(profile.contactDesignation || 'Owner')}</div><span class="tag">1 seat</span></article>` +
                (members.length ? members.map((m) => `<article class="card"><div class="card-top"><div><h3>${esc(m.fullName || 'Teammate')}</h3><div class="muted">${esc(m.email || 'No email')}</div><div class="muted">${esc(m.designation || 'Designation not provided')}</div></div><span class="tag">${esc(m.role || 'MEMBER')}</span></div></article>`).join('') : '<div class="empty">No teammate records yet.</div>');
            const canAdd = available > 0;
            form.querySelectorAll('input').forEach((input) => { input.disabled = !canAdd; });
            $('#addTeamSeat').disabled = !canAdd;
            $('#addTeamSeat').textContent = canAdd ? 'Add teammate record' : 'No seats available';
            if (!canAdd) message.textContent = 'Your current plan has no available seats. The owner is counted as one seat.';
        } catch (e) {
            box.innerHTML = `<div class="empty">Could not load team seats: ${esc(e.message)}</div>`;
            $('#seatUsage').textContent = 'Seat usage unavailable';
        }
    }

    $('#seatPlanLink')?.addEventListener('click', () => setPage('subscription'));
    $('#teamSeatForm')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const form = e.currentTarget;
        const button = $('#addTeamSeat');
        const message = $('#teamSeatMessage');
        const data = Object.fromEntries(new FormData(form).entries());
        button.disabled = true;
        message.textContent = 'Adding teammate record...';
        try {
            await api('/team-members', { method: 'POST', body: JSON.stringify(data) });
            form.reset();
            await loadTeamSeats();
            message.textContent = 'Teammate record added.';
        } catch (err) {
            message.textContent = 'Could not add teammate: ' + err.message;
            button.disabled = false;
        }
    });

    async function loadReviews() {
        const box = $('#reviewResults');
        box.innerHTML = '<div class="empty">Loading completed collaborations…</div>';
        try {
            const [items, submitted, talents] = await Promise.all([api('/requests'), api('/reviews'), api('/talents')]);
            const byId = new Map(talents.map((t) => [String(t.id), t]));
            const reviewed = new Set(submitted.map((r) => String(r.hireRequestId)));
            const completed = items.filter((r) => String(r.status).toUpperCase() === 'COMPLETED');
            box.innerHTML = completed.length ? completed.map((r) => {
                const t = byId.get(String(r.talentId));
                const name = t ? t.fullName : 'Creator #' + r.talentId;
                return `
                    <article class="card">
                        <div class="card-top"><div><h3>${esc(name)}</h3><div class="muted">Completed collaboration · Request #${r.id}</div></div><div class="rate">${reviewed.has(String(r.id)) ? '✓ Reviewed' : 'Ready to review'}</div></div>
                        ${reviewed.has(String(r.id)) ? '<p class="sub">Your review has been submitted for this completed collaboration.</p>' : `
                            <form class="review-form" data-review="${r.id}">
                                <label>Overall rating<select name="overallRating" required><option value="">Choose 1–5</option><option value="5">5 — Excellent</option><option value="4">4 — Great</option><option value="3">3 — Good</option><option value="2">2 — Fair</option><option value="1">1 — Poor</option></select></label>
                                <label>Content quality<select name="qualityRating" required><option value="">Choose 1–5</option><option value="5">5 — Excellent</option><option value="4">4 — Great</option><option value="3">3 — Good</option><option value="2">2 — Fair</option><option value="1">1 — Poor</option></select></label>
                                <label>Punctuality<select name="punctualityRating" required><option value="">Choose 1–5</option><option value="5">5 — Excellent</option><option value="4">4 — Great</option><option value="3">3 — Good</option><option value="2">2 — Fair</option><option value="1">1 — Poor</option></select></label>
                                <label>Communication<select name="communicationRating" required><option value="">Choose 1–5</option><option value="5">5 — Excellent</option><option value="4">4 — Great</option><option value="3">3 — Good</option><option value="2">2 — Fair</option><option value="1">1 — Poor</option></select></label>
                                <label class="full">Review<textarea name="reviewComment" maxlength="2000" placeholder="Share details about working with this creator"></textarea></label>
                                <label class="full" style="flex-direction:row;align-items:center"><input type="checkbox" name="wouldHireAgain"> I would work with this creator again</label>
                                <button class="button" type="submit">Submit review</button><span class="status" role="status"></span>
                            </form>
                        `}
                    </article>
                `;
            }).join('') : '<div class="empty">No completed collaborations to review yet. Once a project is marked complete, you can leave a rating here.</div>';
            box.querySelectorAll('form[data-review]').forEach((form) => {
                form.addEventListener('submit', async (e) => {
                    e.preventDefault();
                    const btn = form.querySelector('button');
                    const status = form.querySelector('[role="status"]');
                    const data = Object.fromEntries(new FormData(form).entries());
                    data.hireRequestId = Number(form.dataset.review);
                    ['overallRating', 'qualityRating', 'punctualityRating', 'communicationRating'].forEach((k) => { data[k] = Number(data[k]); });
                    data.wouldHireAgain = form.elements.wouldHireAgain.checked;
                    btn.disabled = true;
                    status.textContent = 'Submitting…';
                    try {
                        await api('/reviews', { method: 'POST', body: JSON.stringify(data) });
                        status.textContent = 'Review submitted. Thank you for sharing your experience.';
                        await loadReviews();
                    } catch (err) {
                        status.textContent = 'Could not submit review: ' + err.message;
                        btn.disabled = false;
                    }
                });
            });
        } catch (e) {
            box.innerHTML = `<div class="empty">Could not load completed collaborations: ${esc(e.message)}</div>`;
        }
    }

    function updateBrandHeaderLabels(brandName, email) {
        const displayName = brandName || 'Brand Workspace';
        $('#brandLabel').textContent = displayName;
        if (email !== undefined) $('#accountEmailLabel').textContent = email || '';
        const initialsEl = $('#brandAvatarInitials');
        if (initialsEl) {
            const parts = String(displayName).trim().split(/\s+/);
            initialsEl.textContent = parts.slice(0, 2).map((p) => p[0] || '').join('').toUpperCase() || 'BR';
        }
    }

    async function initPortal() {
        const profile = await rootApi('/me');
        brandId = Number(profile.brandId);
        current = profile.planType || 'FREE';
        allTalents = [];
        activeChatId = '';
        editingCampaignId = null;
        updateBrandHeaderLabels(profile.brandName, profile.accountEmail);
        $('#workspaceSide').hidden = false;
        $('#workspaceMain').hidden = false;
        renderPlans();
        setPage('subscription');
        try {
            const overview = await api('/overview');
            if (overview.planType) {
                current = overview.planType;
                renderPlans();
            }
        } catch {
            // ignore secondary overview error
        }
    }

    $('#signOut')?.addEventListener('click', () => {
        if (window.EWAuth) {
            window.EWAuth.signOut();
        } else {
            fetch('/api/auth/logout', { method: 'POST' }).finally(() => { window.location.href = '/brands-login.html'; });
        }
    });

    if (window.EWAuth) {
        window.EWAuth.getReadySession().then((user) => {
            if (user) initPortal().catch(() => { window.location.href = '/brands-login.html'; });
        });
    } else {
        initPortal().catch(() => { window.location.href = '/brands-login.html'; });
    }

    let _brandSyncBusy = false;
    async function syncActiveBrandPage() {
        if (document.hidden || !brandId || _brandSyncBusy) return;
        const isEditing = ['INPUT', 'TEXTAREA', 'SELECT'].includes(document.activeElement?.tagName || '');
        if (isEditing) return;
        const activeNav = document.querySelector('.nav.active')?.dataset?.page || '';
        if (!['campaigns', 'promotional-posts', 'requests', 'messages', 'billing'].includes(activeNav)) return;
        _brandSyncBusy = true;
        try {
            if (activeNav === 'campaigns') await loadCampaigns();
            else if (activeNav === 'promotional-posts') await loadPromotionalPosts();
            else if (activeNav === 'requests') await loadRequestsAndNotifications();
            else if (activeNav === 'messages') await loadMessageContacts();
            else if (activeNav === 'billing') await loadInvoices();
        } catch {
            // ignore background sync errors
        } finally {
            _brandSyncBusy = false;
        }
    }
    setInterval(syncActiveBrandPage, 15000);
    window.addEventListener('focus', syncActiveBrandPage);
    document.addEventListener('visibilitychange', () => { if (!document.hidden) syncActiveBrandPage(); });
})();
