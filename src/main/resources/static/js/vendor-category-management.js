(() => {
    const ALL_META = {
        VENUE: { icon: '🏛️', label: 'Venue & Marriage Hall', theme: '', unitLabel: 'Halls' },
        STUDIO: { icon: '🎬', label: 'Studio & Shooting Location', theme: 'theme-blue', unitLabel: 'Studios' },
        PHOTOGRAPHY: { icon: '📷', label: 'Photography & Videography', theme: 'theme-pink', unitLabel: 'Packages' },
        MAKEUP: { icon: '💄', label: 'Makeup & Beauty Services', theme: 'theme-pink', unitLabel: 'Packages' },
        CATERING: { icon: '🍽️', label: 'Catering Services', theme: 'theme-amber', unitLabel: 'Menus' },
        DECORATION: { icon: '🌸', label: 'Decoration Services', theme: '', unitLabel: 'Themes' },
        SOUND_LIGHTING: { icon: '🔊', label: 'DJ / Sound & Lighting', theme: 'theme-blue', unitLabel: 'Setups' },
        FURNITURE_RENTAL: { icon: '🪑', label: 'Furniture & Equipment Rental', theme: 'theme-amber', unitLabel: 'Items' },
        TRANSPORTATION: { icon: '🚘', label: 'Transportation Services', theme: 'theme-emerald', unitLabel: 'Vehicles' },
        EVENT_PRODUCTION: { icon: '🏗️', label: 'Event Production', theme: '', unitLabel: 'Packages' },
        PRINTING_INVITATIONS: { icon: '🖨️', label: 'Printing & Invitations', theme: 'theme-blue', unitLabel: 'Designs' }
    };

    const CAT_SPEC_FIELDS = {
        STUDIO: [
            { key: 'areaSqft', label: 'Area (Sq.ft)', placeholder: '2400' },
            { key: 'soundproofing', label: 'Soundproofing', placeholder: 'Full Acoustic' },
            { key: 'greenScreen', label: 'Green Screen / Cyclorama', placeholder: 'Yes' }
        ],
        PHOTOGRAPHY: [
            { key: 'cameraGear', label: 'Camera / Lens / Drone', placeholder: 'Sony A7S III + Drone' },
            { key: 'deliverables', label: 'Deliverables', placeholder: '300 Edited Photos + 4K Film' }
        ],
        MAKEUP: [
            { key: 'makeupType', label: 'Style (Bridal/HD/Airbrush)', placeholder: 'Airbrush Bridal' },
            { key: 'artistsCount', label: 'Artists Provided', placeholder: '3' }
        ],
        CATERING: [
            { key: 'dietType', label: 'Veg / Non-Veg / Jain', placeholder: 'Pure Veg & Non-Veg' },
            { key: 'minPlates', label: 'Min Plates', placeholder: '100' }
        ],
        DECORATION: [
            { key: 'decorTheme', label: 'Theme / Floral Style', placeholder: 'Royal Floral Mandap' },
            { key: 'stageSize', label: 'Stage Size', placeholder: '30x20 ft' }
        ],
        SOUND_LIGHTING: [
            { key: 'wattage', label: 'Sound Power / LED Size', placeholder: '10,000W + 12x8 LED' },
            { key: 'djIncluded', label: 'DJ / Operator Included', placeholder: 'Yes' }
        ],
        FURNITURE_RENTAL: [
            { key: 'material', label: 'Material / Finish', placeholder: 'Gold Chiavari / Velvet' },
            { key: 'stockQty', label: 'Total Stock Qty', placeholder: '500' }
        ],
        TRANSPORTATION: [
            { key: 'vehicleModel', label: 'Vehicle Model & Seats', placeholder: 'Mercedes E-Class / 45-Seater' },
            { key: 'acType', label: 'AC / Chauffeur', placeholder: 'AC + Uniformed Driver' }
        ],
        EVENT_PRODUCTION: [
            { key: 'riggingSpec', label: 'Stage / Truss Spec', placeholder: 'Aluminum Box Truss 40ft' },
            { key: 'crewSize', label: 'Crew Members', placeholder: '12' }
        ],
        PRINTING_INVITATIONS: [
            { key: 'paperFinish', label: 'Paper / Print Type', placeholder: '350GSM Foil + Digital Invite' },
            { key: 'turnaroundDays', label: 'Turnaround (Days)', placeholder: '4' }
        ]
    };

    const state = {
        overview: null,
        categories: [],
        activeCategory: null,
        bookings: []
    };

    const $ = (id) => document.getElementById(id);

    function esc(v) {
        return String(v == null ? '' : v)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    function money(v) {
        const n = Number(v || 0);
        return '₹' + n.toLocaleString('en-IN', { maximumFractionDigits: 0 });
    }

    async function api(url, opts = {}) {
        const res = await fetch(url, {
            credentials: 'same-origin',
            headers: { 'Content-Type': 'application/json', ...(opts.headers || {}) },
            ...opts
        });
        const ct = res.headers.get('content-type') || '';
        const data = ct.includes('application/json') ? await res.json().catch(() => ({})) : await res.text().catch(() => '');
        if (!res.ok) {
            const msg = (data && (data.message || data.error)) || `Request failed (${res.status})`;
            throw new Error(msg);
        }
        return data;
    }

    function switchToView(viewName) {
        document.querySelectorAll('.view-section').forEach((sec) => {
            sec.hidden = sec.id !== `view-${viewName}`;
        });
        document.querySelectorAll('#vendor-sidebar .nav-item').forEach((btn) => {
            btn.classList.toggle('active', btn.dataset.view === viewName);
        });
    }

    function renderSparkline(svgId, points, strokeColor, fillColor) {
        const svg = $(svgId);
        if (!svg) return;
        const vals = (points && points.length ? points : [0, 0, 0, 0, 0, 0]).map((v) => Number(v || 0));
        const max = Math.max(...vals, 1);
        const w = 280;
        const h = 76;
        const pad = 8;
        const coords = vals.map((v, i) => {
            const x = pad + (i * (w - pad * 2)) / Math.max(1, vals.length - 1);
            const y = h - pad - ((v / max) * (h - pad * 2));
            return [x, y];
        });
        const linePath = coords.map((p, i) => `${i === 0 ? 'M' : 'L'}${p[0].toFixed(1)},${p[1].toFixed(1)}`).join(' ');
        const areaPath = `${linePath} L${coords[coords.length - 1][0].toFixed(1)},${h} L${coords[0][0].toFixed(1)},${h} Z`;
        const dots = coords.map((p) => `<circle cx="${p[0].toFixed(1)}" cy="${p[1].toFixed(1)}" r="3.2" fill="${strokeColor}" stroke="#fff" stroke-width="1.5"/>`).join('');
        svg.innerHTML = `<path d="${areaPath}" fill="${fillColor}" opacity="0.22"/><path d="${linePath}" fill="none" stroke="${strokeColor}" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/>${dots}`;
    }

    function statusPillClass(st) {
        const s = String(st || '').toUpperCase();
        if (s === 'CONFIRMED' || s === 'COMPLETED' || s === 'ACCEPTED' || s === 'ACTIVE') return 'confirmed';
        if (s === 'IN_PROGRESS' || s === 'QUOTATION_SENT') return 'progress';
        if (s === 'CANCELLED' || s === 'REJECTED') return 'cancelled';
        return 'pending';
    }

    function renderSidebarCategories(categories) {
        const host = $('mc-sidebar-categories');
        if (!host) return;
        host.innerHTML = categories.map((c) => {
            const meta = ALL_META[c.categoryKey] || { icon: '🧩', label: c.displayName };
            const badge = c.active ? '' : ' <small style="opacity:0.65;">(Paused)</small>';
            return `<button type="button" class="nav-item ew-nav-item mc-dyn-cat-btn" data-cat-key="${esc(c.categoryKey)}">
                <span>${meta.icon}</span><span>${esc(c.displayName)}${badge}</span>
            </button>`;
        }).join('');

        host.querySelectorAll('.mc-dyn-cat-btn').forEach((btn) => {
            btn.addEventListener('click', () => openCategoryWorkspace(btn.dataset.catKey));
        });
    }

    function openCategoryWorkspace(categoryKey) {
        if (categoryKey === 'VENUE') {
            switchToView('venues');
            return;
        }
        const cat = state.categories.find((c) => c.categoryKey === categoryKey);
        if (!cat) return;
        state.activeCategory = cat;
        const meta = ALL_META[categoryKey] || { icon: '🧩', label: cat.displayName };
        $('mc-cat-view-title').textContent = `${meta.icon} ${cat.displayName}`;
        $('mc-cat-view-sub').textContent = cat.businessSubName || 'Manage packages, pricing, specs & availability';
        $('mc-cat-subname').value = cat.businessSubName || '';
        $('mc-cat-desc').value = cat.description || '';
        const pill = $('mc-cat-status-pill');
        pill.textContent = cat.active ? 'ACTIVE' : 'PAUSED';
        pill.className = `vp-status-pill ${cat.active ? 'confirmed' : 'pending'}`;
        $('mc-listing-form-card').hidden = true;
        renderDynamicListingSpecFields(categoryKey, {});
        switchToView('category-manager');
        loadCategoryListings(categoryKey);
    }

    function renderDynamicListingSpecFields(categoryKey, existingSpecs) {
        const container = $('mc-l-dynamic-specs');
        if (!container) return;
        const fields = CAT_SPEC_FIELDS[categoryKey] || [];
        container.innerHTML = fields.map((f) => {
            const val = existingSpecs && existingSpecs[f.key] ? existingSpecs[f.key] : '';
            return `<div class="field-group"><label>${esc(f.label)}</label><input type="text" class="mc-spec-input" data-spec-key="${esc(f.key)}" value="${esc(val)}" placeholder="${esc(f.placeholder)}"></div>`;
        }).join('');
    }

    async function loadCategoryListings(categoryKey) {
        const container = $('mc-listings-container');
        if (!container) return;
        container.innerHTML = '<p style="color:#6E6A85;">Loading listings...</p>';
        try {
            const items = await api(`/api/vendor/multi/listings?categoryKey=${encodeURIComponent(categoryKey)}`);
            if (!items.length) {
                container.innerHTML = '<p style="color:#6E6A85;">No listings yet in this category. Click <strong>+ Add Listing</strong> to create your first package.</p>';
                return;
            }
            container.innerHTML = `<table class="vp-table">
                <thead><tr><th>Title</th><th>Sub-Type</th><th>City</th><th>Price</th><th>Unit</th><th>Qty/Cap</th><th>Actions</th></tr></thead>
                <tbody>
                    ${items.map((it) => `<tr>
                        <td><strong>${esc(it.title)}</strong><br><small style="color:#6E6A85;">${esc(it.description || '')}</small></td>
                        <td>${esc(it.subType || 'Standard')}</td>
                        <td>${esc(it.city || '-')}</td>
                        <td><strong>${money(it.price)}</strong></td>
                        <td>${esc(it.pricingUnit || 'PER_DAY')}</td>
                        <td>${esc(it.capacityOrQty || 1)}</td>
                        <td>
                            <button type="button" class="vp-btn-outline mc-del-listing" data-id="${it.id}" style="padding:4px 10px;font-size:0.74rem;color:#EF4444;border-color:#FECACA;">Delete</button>
                        </td>
                    </tr>`).join('')}
                </tbody>
            </table>`;

            container.querySelectorAll('.mc-del-listing').forEach((btn) => {
                btn.addEventListener('click', async () => {
                    if (!confirm('Delete this listing?')) return;
                    await api(`/api/vendor/multi/listings/${btn.dataset.id}`, { method: 'DELETE' });
                    await loadCategoryListings(categoryKey);
                    await loadOverview();
                });
            });
        } catch (err) {
            container.innerHTML = `<p style="color:#EF4444;">${esc(err.message)}</p>`;
        }
    }

    async function loadOverview() {
        const range = $('mc-overview-range')?.value || '30d';
        try {
            const data = await api(`/api/vendor/multi/overview?range=${encodeURIComponent(range)}`);
            state.overview = data;
            state.categories = data.categories || [];

            if ($('mc-sidebar-company')) $('mc-sidebar-company').textContent = data.businessName || 'Vendor Studio';
            if ($('mc-sidebar-avatar')) $('mc-sidebar-avatar').textContent = (data.businessName || 'EW').slice(0, 2).toUpperCase();
            if ($('mc-sidebar-status')) $('mc-sidebar-status').textContent = data.verificationStatus === 'PENDING_APPROVAL' ? 'Pending' : 'Active';
            if ($('mc-sidebar-code-pill')) $('mc-sidebar-code-pill').textContent = `${data.vendorCode || 'VND'} • Multi-Category`;
            if ($('mc-vendor-code-pill')) $('mc-vendor-code-pill').textContent = data.vendorCode || 'VND1001';

            const onboardScreen = $('mc-onboarding-screen');
            const dashContent = $('mc-dashboard-content');
            if (onboardScreen && dashContent) {
                const needsSetup = state.categories.length === 0;
                onboardScreen.hidden = !needsSetup;
                dashContent.hidden = needsSetup;
            }

            renderSidebarCategories(state.categories);

            // Category Overview Cards
            const cardsHost = $('mc-overview-category-cards');
            const stats = data.categoryCards || [];
            if (cardsHost) {
                cardsHost.innerHTML = stats.map((s) => {
                    const meta = ALL_META[s.categoryKey] || { icon: '🧩', theme: '', unitLabel: 'Items' };
                    return `<div class="vp-cat-card ${meta.theme}" data-open-cat="${esc(s.categoryKey)}">
                        <div class="vp-cat-icon">${meta.icon}</div>
                        <h4>${esc(s.displayName)}</h4>
                        <div class="vp-cat-count">${s.listingCount || 0} ${meta.unitLabel} • ${s.pendingCount || 0} Pending</div>
                        <span class="vp-cat-growth">${s.active ? '● Active' : '○ Paused'}</span>
                    </div>`;
                }).join('');
                cardsHost.querySelectorAll('.vp-cat-card').forEach((card) => {
                    card.addEventListener('click', () => openCategoryWorkspace(card.dataset.openCat));
                });
            }

            // KPIs & Trend Sparklines
            if ($('mc-kpi-bookings')) $('mc-kpi-bookings').textContent = data.totalBookings ?? 0;
            if ($('mc-kpi-earnings')) $('mc-kpi-earnings').textContent = money(data.totalEarnings || 0);
            const trends = data.monthlyTrends || [];
            renderSparkline('mc-chart-bookings', trends.map((t) => t.bookings), '#e11d48', '#fda4af');
            renderSparkline('mc-chart-earnings', trends.map((t) => t.earnings), '#10b981', '#6ee7b7');

            // Recent Bookings
            const rbHost = $('mc-recent-bookings-list');
            const recent = data.recentBookings || [];
            if (rbHost) {
                if (!recent.length) {
                    rbHost.innerHTML = '<p style="color:#6E6A85;font-size:0.84rem;">No bookings yet. Your active categories are ready to receive enquiries from Event Organizers.</p>';
                } else {
                    rbHost.innerHTML = `<table class="vp-table">
                        <thead><tr><th>Event / Service</th><th>Category</th><th>Status</th><th>Amount</th></tr></thead>
                        <tbody>
                            ${recent.map((b) => `<tr>
                                <td><strong>${esc(b.serviceTitle)}</strong><br><small style="color:#6E6A85;">${esc(b.customerName)} • ${esc(b.eventDate || '')}</small></td>
                                <td>${esc(b.categoryName)}</td>
                                <td><span class="vp-status-pill ${statusPillClass(b.status)}">${esc(b.status)}</span></td>
                                <td><strong>${money(b.amount)}</strong></td>
                            </tr>`).join('')}
                        </tbody>
                    </table>`;
                }
            }

            // Verification Card
            const ver = data.verificationStatus || 'APPROVED';
            if ($('mc-verification-title')) {
                $('mc-verification-title').textContent = ver === 'APPROVED' ? 'Your Profile is Verified' : `Verification: ${ver}`;
            }
            if ($('mc-verification-sub')) {
                $('mc-verification-sub').textContent = ver === 'APPROVED'
                    ? 'All active categories are visible and ready to receive bookings.'
                    : 'Your account is under Admin review.';
            }

            // Populate Category Filters
            const bkCatFilter = $('mc-bk-cat-filter');
            if (bkCatFilter) {
                const prev = bkCatFilter.value;
                bkCatFilter.innerHTML = '<option value="">All Categories</option>' +
                    state.categories.map((c) => `<option value="${esc(c.categoryKey)}">${esc(c.displayName)}</option>`).join('');
                bkCatFilter.value = prev;
            }
            const allListFilter = $('mc-all-listings-cat-filter');
            if (allListFilter) {
                const prev = allListFilter.value;
                allListFilter.innerHTML = '<option value="">All Categories</option>' +
                    state.categories.map((c) => `<option value="${esc(c.categoryKey)}">${esc(c.displayName)}</option>`).join('');
                allListFilter.value = prev;
            }
        } catch (err) {
            console.warn('Multi-category overview load skipped:', err.message);
        }
    }

    async function loadUnifiedBookings() {
        const host = $('mc-unified-bookings-table');
        if (!host) return;
        const cat = $('mc-bk-cat-filter')?.value || '';
        const st = $('mc-bk-status-filter')?.value || '';
        const q = $('mc-bk-search')?.value || '';
        const params = new URLSearchParams();
        if (cat) params.set('categoryKey', cat);
        if (st) params.set('status', st);
        if (q) params.set('q', q);

        try {
            const rows = await api(`/api/vendor/multi/bookings?${params.toString()}`);
            state.bookings = rows;
            if (!rows.length) {
                host.innerHTML = '<p style="color:#6E6A85;">No bookings match the selected filters.</p>';
                return;
            }
            host.innerHTML = `<table class="vp-table">
                <thead><tr><th>Code</th><th>Category</th><th>Service</th><th>Client</th><th>Event Date</th><th>Amount</th><th>Status</th><th>Update</th></tr></thead>
                <tbody>
                    ${rows.map((r) => `<tr>
                        <td><strong>${esc(r.bookingCode)}</strong></td>
                        <td>${esc(r.categoryName)}</td>
                        <td>${esc(r.serviceTitle)}</td>
                        <td>${esc(r.customerName)}<br><small style="color:#6E6A85;">${esc(r.customerEmail || '')}</small></td>
                        <td>${esc(r.eventDate || '-')}</td>
                        <td><strong>${money(r.amount)}</strong></td>
                        <td><span class="vp-status-pill ${statusPillClass(r.status)}">${esc(r.status)}</span></td>
                        <td>
                            ${(() => {
                                const st = String(r.status || '').toUpperCase();
                                const isTerminal = ['COMPLETED', 'CANCELLED', 'REJECTED', 'DECLINED'].includes(st);
                                const quoteSent = ['QUOTATION_SENT', 'ACCEPTED', 'CONFIRMED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'REJECTED', 'DECLINED'].includes(st);
                                const selHtml = r.source !== 'LEGACY_BOOKING' ? `<select class="vp-range-select mc-bk-status-sel" data-src="${esc(r.source)}" data-id="${r.id}" ${isTerminal ? 'disabled' : ''} style="padding:4px 8px;font-size:0.76rem;">
                                    ${['ENQUIRY','PENDING','QUOTATION_SENT','CONFIRMED','IN_PROGRESS','COMPLETED','CANCELLED'].map((opt) =>
                                        `<option value="${opt}" ${r.status === opt ? 'selected' : ''}>${opt}</option>`
                                    ).join('')}
                                </select>` : '<small>Legacy</small>';
                                const qtnHtml = r.source === 'CATEGORY_BOOKING' ? `<button type="button" class="vp-btn-outline mc-send-cat-quote" data-id="${r.id}" ${quoteSent ? 'disabled' : ''} style="padding:4px 8px;font-size:0.74rem;margin-left:4px;">${quoteSent ? 'Quote Sent' : 'Send Quote'}</button>` : '';
                                return selHtml + qtnHtml;
                            })()}
                        </td>
                    </tr>`).join('')}
                </tbody>
            </table>`;

            host.querySelectorAll('.mc-bk-status-sel').forEach((sel) => {
                sel.addEventListener('change', async () => {
                    try {
                        await api(`/api/vendor/multi/bookings/${sel.dataset.src}/${sel.dataset.id}/status`, {
                            method: 'PATCH',
                            body: JSON.stringify({ status: sel.value })
                        });
                        await loadUnifiedBookings();
                        await loadOverview();
                    } catch (err) {
                        alert(err.message);
                    }
                });
            });

            host.querySelectorAll('.mc-send-cat-quote').forEach((btn) => {
                btn.addEventListener('click', () => {
                    const row = rows.find((x) => String(x.id) === btn.dataset.id && x.source === 'CATEGORY_BOOKING');
                    if (row) openCategoryQuoteModal(row);
                });
            });
        } catch (err) {
            host.innerHTML = `<p style="color:#EF4444;">${esc(err.message)}</p>`;
        }
    }

    async function loadUnifiedQuotations() {
        const host = $('mc-unified-quotations-table');
        if (!host) return;
        try {
            const rows = await api('/api/vendor/multi/quotations');
            if (!rows.length) {
                host.innerHTML = '<p style="color:#6E6A85;">No quotations sent yet.</p>';
                return;
            }
            host.innerHTML = `<table class="vp-table">
                <thead><tr><th>Code</th><th>Category</th><th>Service / Venue</th><th>Client</th><th>Event Date</th><th>Amount</th><th>Status</th></tr></thead>
                <tbody>
                    ${rows.map((q) => `<tr>
                        <td><strong>${esc(q.quotationCode)}</strong></td>
                        <td>${esc(q.categoryName)}</td>
                        <td>${esc(q.serviceName)}</td>
                        <td>${esc(q.customerName)}</td>
                        <td>${esc(q.eventDate || '-')}</td>
                        <td><strong>${money(q.amount)}</strong></td>
                        <td><span class="vp-status-pill ${statusPillClass(q.status)}">${esc(q.status)}</span></td>
                    </tr>`).join('')}
                </tbody>
            </table>`;
        } catch (err) {
            host.innerHTML = `<p style="color:#EF4444;">${esc(err.message)}</p>`;
        }
    }

    async function loadInventory() {
        const host = $('mc-inventory-table');
        if (!host) return;
        const cat = $('mc-inv-cat-filter')?.value || '';
        try {
            const rows = await api(`/api/vendor/multi/inventory${cat ? '?categoryKey=' + encodeURIComponent(cat) : ''}`);
            if (!rows.length) {
                host.innerHTML = '<p style="color:#6E6A85;">No inventory assets tracked yet. Add equipment, furniture, or fleet assets above.</p>';
                return;
            }
            host.innerHTML = `<table class="vp-table">
                <thead><tr><th>Asset</th><th>Category</th><th>Total / Avail / Reserved</th><th>Purchase Cost (Private)</th><th>Condition / Maint</th><th>Action</th></tr></thead>
                <tbody>
                    ${rows.map((i) => `<tr>
                        <td><strong>${esc(i.itemName)}</strong><br><small style="color:#6E6A85;">SKU: ${esc(i.sku || '-')}</small></td>
                        <td>${esc((ALL_META[i.categoryKey] || {}).label || i.categoryKey)}</td>
                        <td>${i.totalQuantity} / <strong style="color:#059669;">${i.availableQuantity}</strong> / ${i.reservedQuantity}</td>
                        <td>${money(i.purchaseCost)}</td>
                        <td>${esc(i.conditionStatus)} • ${esc(i.maintenanceStatus)}<br><small style="color:#6E6A85;">${esc(i.damageNotes || '')}</small></td>
                        <td><button type="button" class="vp-btn-outline mc-del-inv" data-id="${i.id}" style="padding:4px 10px;font-size:0.74rem;color:#EF4444;">Remove</button></td>
                    </tr>`).join('')}
                </tbody>
            </table>`;
            host.querySelectorAll('.mc-del-inv').forEach((btn) => {
                btn.addEventListener('click', async () => {
                    await api(`/api/vendor/multi/inventory/${btn.dataset.id}`, { method: 'DELETE' });
                    await loadInventory();
                });
            });
        } catch (err) {
            host.innerHTML = `<p style="color:#EF4444;">${esc(err.message)}</p>`;
        }
    }

    async function loadPayments() {
        const host = $('mc-payments-summary');
        if (!host) return;
        try {
            const rows = await api('/api/vendor/multi/bookings');
            if (!rows.length) {
                host.innerHTML = '<p style="color:#6E6A85;">No booking payments recorded yet.</p>';
                return;
            }
            host.innerHTML = `<table class="vp-table">
                <thead><tr><th>Booking Code</th><th>Category</th><th>Client</th><th>Amount</th><th>Booking Status</th><th>Payment</th></tr></thead>
                <tbody>
                    ${rows.map((r) => `<tr>
                        <td><strong>${esc(r.bookingCode)}</strong></td>
                        <td>${esc(r.categoryName)}</td>
                        <td>${esc(r.customerName)}</td>
                        <td><strong>${money(r.amount)}</strong></td>
                        <td><span class="vp-status-pill ${statusPillClass(r.status)}">${esc(r.status)}</span></td>
                        <td>${esc(r.paymentStatus || 'PENDING')}</td>
                    </tr>`).join('')}
                </tbody>
            </table>`;
        } catch (err) {
            host.innerHTML = `<p style="color:#EF4444;">${esc(err.message)}</p>`;
        }
    }

    async function loadReviews() {
        const host = $('mc-reviews-list');
        if (!host) return;
        try {
            const rows = await api('/api/vendor/multi/reviews');
            if (!rows.length) {
                host.innerHTML = '<p style="color:#6E6A85;">No client reviews yet.</p>';
                return;
            }
            host.innerHTML = rows.map((r) => `<div style="padding:12px 0;border-bottom:1px solid #F3F0FF;">
                <strong>${'⭐'.repeat(Math.max(1, Math.min(5, r.rating || 5)))} ${esc(r.title || 'Client Review')}</strong>
                <p style="margin:4px 0;color:#4B5563;">${esc(r.comment || '')}</p>
                <small style="color:#6E6A85;">By ${esc(r.reviewerName)}</small>
            </div>`).join('');
        } catch (err) {
            host.innerHTML = `<p style="color:#EF4444;">${esc(err.message)}</p>`;
        }
    }

    function openAddCategoryModal() {
        const modal = $('mc-add-category-modal');
        const grid = $('mc-available-categories-grid');
        const msg = $('mc-add-cat-msg');
        if (!modal || !grid) return;
        msg.textContent = '';
        const existing = new Set((state.categories || []).map((c) => c.categoryKey));
        const remaining = Object.entries(ALL_META).filter(([key]) => !existing.has(key));
        if (!remaining.length) {
            grid.innerHTML = '<p style="color:#059669;font-weight:600;">All 11 business categories are already enabled on your account!</p>';
        } else {
            grid.innerHTML = remaining.map(([key, meta]) => `
                <button type="button" class="vp-quick-btn mc-pick-new-cat" data-key="${key}">
                    <span style="font-size:1.2rem;">${meta.icon}</span>
                    <span>${esc(meta.label)}</span>
                </button>`).join('');
            grid.querySelectorAll('.mc-pick-new-cat').forEach((btn) => {
                btn.addEventListener('click', async () => {
                    msg.textContent = 'Adding category...';
                    try {
                        await api('/api/vendor/multi/categories', {
                            method: 'POST',
                            body: JSON.stringify({ categoryKey: btn.dataset.key })
                        });
                        modal.hidden = true;
                        await loadOverview();
                        openCategoryWorkspace(btn.dataset.key);
                    } catch (err) {
                        msg.style.color = '#EF4444';
                        msg.textContent = err.message;
                    }
                });
            });
        }
        modal.hidden = false;
    }

    function bindEvents() {
        $('mc-overview-range')?.addEventListener('change', loadOverview);
        $('mc-open-add-category-btn')?.addEventListener('click', openAddCategoryModal);
        $('mc-hero-add-cat-btn')?.addEventListener('click', openAddCategoryModal);
        $('mc-promo-add-cat-btn')?.addEventListener('click', openAddCategoryModal);
        $('mc-close-add-cat-modal')?.addEventListener('click', () => { $('mc-add-category-modal').hidden = true; });

        $('mc-qa-add-service')?.addEventListener('click', () => {
            const nonVenue = state.categories.find((c) => c.categoryKey !== 'VENUE');
            if (nonVenue) {
                openCategoryWorkspace(nonVenue.categoryKey);
                $('mc-listing-form-card').hidden = false;
            } else {
                switchToView('venues');
            }
        });

        const triggerCsv = () => { window.location.href = '/api/vendor/multi/analytics/export'; };
        $('mc-qa-download-csv')?.addEventListener('click', triggerCsv);
        $('mc-pay-export-btn')?.addEventListener('click', triggerCsv);

        $('mc-global-search')?.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') {
                e.preventDefault();
                if ($('mc-bk-search')) $('mc-bk-search').value = e.target.value;
                switchToView('unified-bookings');
                loadUnifiedBookings();
            }
        });

        // Category workspace forms
        $('mc-cat-open-add-listing')?.addEventListener('click', () => {
            $('mc-listing-id').value = '';
            $('mc-listing-form').reset();
            $('mc-listing-form-card').hidden = false;
        });
        $('mc-listing-cancel-btn')?.addEventListener('click', () => {
            $('mc-listing-form-card').hidden = true;
        });

        $('mc-cat-details-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            if (!state.activeCategory) return;
            await api(`/api/vendor/multi/categories/${state.activeCategory.id}`, {
                method: 'PUT',
                body: JSON.stringify({
                    businessSubName: $('mc-cat-subname').value.trim(),
                    description: $('mc-cat-desc').value.trim()
                })
            });
            await loadOverview();
            alert('Category details saved.');
        });

        $('mc-cat-toggle-btn')?.addEventListener('click', async () => {
            if (!state.activeCategory) return;
            const updated = await api(`/api/vendor/multi/categories/${state.activeCategory.id}/toggle`, { method: 'PATCH' });
            state.activeCategory = updated;
            await loadOverview();
            openCategoryWorkspace(updated.categoryKey);
        });

        $('mc-listing-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            if (!state.activeCategory) return;
            const specs = {};
            document.querySelectorAll('#mc-l-dynamic-specs .mc-spec-input').forEach((inp) => {
                if (inp.value.trim()) specs[inp.dataset.specKey] = inp.value.trim();
            });
            await api('/api/vendor/multi/listings', {
                method: 'POST',
                body: JSON.stringify({
                    categoryKey: state.activeCategory.categoryKey,
                    title: $('mc-l-title').value.trim(),
                    subType: $('mc-l-subtype').value.trim(),
                    price: Number($('mc-l-price').value || 0),
                    pricingUnit: $('mc-l-unit').value,
                    capacityOrQty: Number($('mc-l-cap').value || 1),
                    city: $('mc-l-city').value.trim(),
                    description: $('mc-l-desc').value.trim(),
                    specsJson: JSON.stringify(specs)
                })
            });
            $('mc-listing-form').reset();
            $('mc-listing-form-card').hidden = true;
            await loadCategoryListings(state.activeCategory.categoryKey);
            await loadOverview();
        });

        // Unified bookings filters
        ['mc-bk-cat-filter', 'mc-bk-status-filter'].forEach((id) => $(id)?.addEventListener('change', loadUnifiedBookings));
        $('mc-bk-search')?.addEventListener('input', loadUnifiedBookings);

        // Inventory form
        $('mc-inv-cat-filter')?.addEventListener('change', loadInventory);
        $('mc-inv-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            await api('/api/vendor/multi/inventory', {
                method: 'POST',
                body: JSON.stringify({
                    categoryKey: $('mc-inv-cat').value,
                    itemName: $('mc-inv-name').value.trim(),
                    sku: $('mc-inv-sku').value.trim(),
                    totalQuantity: Number($('mc-inv-total').value || 1),
                    reservedQuantity: Number($('mc-inv-reserved').value || 0),
                    purchaseCost: Number($('mc-inv-cost').value || 0),
                    conditionStatus: $('mc-inv-cond').value,
                    maintenanceStatus: $('mc-inv-maint').value,
                    damageNotes: $('mc-inv-notes').value.trim()
                })
            });
            $('mc-inv-form').reset();
            await loadInventory();
        });

        // Load view data when clicking sidebar/topbar items
        document.addEventListener('click', (e) => {
            const nav = e.target.closest('[data-view], [data-jump]');
            if (!nav) return;
            const target = nav.dataset.view || nav.dataset.jump;
            if (target === 'unified-bookings') loadUnifiedBookings();
            if (target === 'booking-requests') loadBookingRequests();
            if (target === 'all-listings') loadAllListings();
            if (target === 'unified-quotations') loadUnifiedQuotations();
            if (target === 'inventory') loadInventory();
            if (target === 'payments') loadPayments();
            if (target === 'reviews') loadReviews();
        });

        $('mc-all-listings-cat-filter')?.addEventListener('change', loadAllListings);
        $('mc-sidebar-chat-btn')?.addEventListener('click', () => {
            if (window.EWWorkflowChat && typeof window.EWWorkflowChat.openWith === 'function') {
                window.EWWorkflowChat.openWith();
            } else {
                const btn = document.getElementById('ew-wf-chat-btn');
                if (btn && btn.style.display !== 'none') btn.click();
            }
        });

        // Onboarding multi-category setup
        const onboardGrid = $('mc-onboard-grid');
        const onboardDyn = $('mc-onboard-dynamic-forms');
        if (onboardGrid && onboardDyn) {
            const syncOnboardForms = () => {
                const prev = {};
                onboardDyn.querySelectorAll('.mc-ob-inp').forEach((i) => { prev[`${i.dataset.cat}:${i.dataset.field}`] = i.value; });
                const checked = Array.from(onboardGrid.querySelectorAll('input[name="mcOnboardCat"]:checked')).map((c) => c.value);
                onboardDyn.innerHTML = checked.map((key) => {
                    const meta = ALL_META[key] || { icon: '🧩', label: key };
                    const subPrev = prev[`${key}:subName`] || '';
                    const descPrev = prev[`${key}:desc`] || '';
                    return `<div class="vp-panel-card" style="padding:12px 14px;border-color:rgba(225,29,72,0.25);">
                        <strong style="color:#e11d48;font-size:0.86rem;">${meta.icon} ${esc(meta.label)} Details</strong>
                        <div class="form-grid" style="margin-top:8px;">
                            <div class="field-group" style="margin:0;"><label style="font-size:0.76rem;">Wing / Sub-Business Name</label><input type="text" class="mc-ob-inp" data-cat="${key}" data-field="subName" value="${esc(subPrev)}" placeholder="e.g. Royal ${esc(meta.label)}"></div>
                            <div class="field-group" style="margin:0;"><label style="font-size:0.76rem;">Key Services / Specialties *</label><input type="text" class="mc-ob-inp" data-cat="${key}" data-field="desc" value="${esc(descPrev)}" placeholder="Describe your offerings..."></div>
                        </div>
                    </div>`;
                }).join('');
            };
            onboardGrid.addEventListener('change', syncOnboardForms);
        }

        $('mc-onboard-save-btn')?.addEventListener('click', async () => {
            const errBox = $('mc-onboard-error');
            errBox.hidden = true;
            const checked = Array.from(document.querySelectorAll('input[name="mcOnboardCat"]:checked')).map((c) => c.value);
            if (!checked.length) {
                errBox.textContent = 'Please select at least one business category to continue.';
                errBox.hidden = false;
                return;
            }
            const btn = $('mc-onboard-save-btn');
            btn.disabled = true;
            btn.textContent = 'Saving Categories...';
            try {
                for (const key of checked) {
                    const subName = document.querySelector(`.mc-ob-inp[data-cat="${key}"][data-field="subName"]`)?.value?.trim() || '';
                    const desc = document.querySelector(`.mc-ob-inp[data-cat="${key}"][data-field="desc"]`)?.value?.trim() || '';
                    await api('/api/vendor/multi/categories', {
                        method: 'POST',
                        body: JSON.stringify({ categoryKey: key, businessSubName: subName, description: desc })
                    });
                }
                await loadOverview();
            } catch (err) {
                errBox.textContent = err.message;
                errBox.hidden = false;
            } finally {
                btn.disabled = false;
                btn.textContent = 'Save Categories & Open My Dashboard →';
            }
        });
    }

    async function loadAllListings() {
        const host = $('mc-all-listings-table');
        if (!host) return;
        const cat = $('mc-all-listings-cat-filter')?.value || '';
        try {
            const rows = await api(`/api/vendor/multi/listings${cat ? '?categoryKey=' + encodeURIComponent(cat) : ''}`);
            if (!rows.length) {
                host.innerHTML = '<p style="color:#6E6A85;">No service listings yet. Click any category in MY CATEGORIES to add listings.</p>';
                return;
            }
            host.innerHTML = `<table class="vp-table">
                <thead><tr><th>Category</th><th>Listing Title</th><th>City</th><th>Price</th><th>Unit</th><th>Status</th></tr></thead>
                <tbody>
                    ${rows.map((r) => `<tr>
                        <td><strong>${esc(r.categoryName)}</strong></td>
                        <td>${esc(r.title)}<br><small style="color:#6E6A85;">${esc(r.subType || '')}</small></td>
                        <td>${esc(r.city || '-')}</td>
                        <td><strong>${money(r.price)}</strong></td>
                        <td>${esc(r.pricingUnit || 'PER_DAY')}</td>
                        <td><span class="vp-status-pill ${r.available ? 'confirmed' : 'pending'}">${r.available ? 'AVAILABLE' : 'PAUSED'}</span></td>
                    </tr>`).join('')}
                </tbody>
            </table>`;
        } catch (err) {
            host.innerHTML = `<p style="color:#EF4444;">${esc(err.message)}</p>`;
        }
    }

    async function loadBookingRequests() {
        const host = $('mc-booking-requests-table');
        if (!host) return;
        try {
            const all = await api('/api/vendor/multi/bookings');
            const rows = all.filter((r) => ['NEW_REQUEST', 'PENDING', 'UNDER_REVIEW', 'ENQUIRY'].includes(String(r.status || '').toUpperCase()));
            if (!rows.length) {
                host.innerHTML = '<p style="color:#6E6A85;">No pending booking requests right now.</p>';
                return;
            }
            host.innerHTML = `<table class="vp-table">
                <thead><tr><th>Code</th><th>Category</th><th>Service</th><th>Client</th><th>Event Date</th><th>Amount</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>
                    ${rows.map((r) => `<tr>
                        <td><strong>${esc(r.bookingCode)}</strong></td>
                        <td>${esc(r.categoryName)}</td>
                        <td>${esc(r.serviceTitle)}</td>
                        <td>${esc(r.customerName)}</td>
                        <td>${esc(r.eventDate || '-')}</td>
                        <td><strong>${money(r.amount)}</strong></td>
                        <td><span class="vp-status-pill pending">${esc(r.status)}</span></td>
                        <td>
                            ${r.source === 'CATEGORY_BOOKING' ? `<button type="button" class="vp-btn-primary mc-req-send-quote" data-id="${r.id}" style="padding:5px 10px;font-size:0.76rem;">Send Quote</button>` : `<button type="button" class="vp-btn-outline" data-jump="enquiries" style="padding:5px 10px;font-size:0.76rem;">Venue Enquiry</button>`}
                        </td>
                    </tr>`).join('')}
                </tbody>
            </table>`;

            host.querySelectorAll('.mc-req-send-quote').forEach((btn) => {
                btn.addEventListener('click', () => {
                    const row = rows.find((x) => String(x.id) === btn.dataset.id && x.source === 'CATEGORY_BOOKING');
                    if (row) openCategoryQuoteModal(row);
                });
            });
        } catch (err) {
            host.innerHTML = `<p style="color:#EF4444;">${esc(err.message)}</p>`;
        }
    }

    function openCategoryQuoteModal(row) {
        const modal = $('ew-modal');
        const title = $('ew-modal-title');
        const body = $('ew-modal-body');
        if (!modal || !title || !body) return;
        title.textContent = `Send Quotation — ${row.bookingCode}`;
        const defaultDate = new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10);
        body.innerHTML = `
            <form id="mc-cat-quote-form" class="form-grid">
                <div class="field-group"><label>Client Name</label><input type="text" id="mcq-client" value="${esc(row.customerName)}" required></div>
                <div class="field-group"><label>Service Name</label><input type="text" id="mcq-service" value="${esc(row.serviceTitle)}" required></div>
                <div class="field-group"><label>Quoted Amount (₹) *</label><input type="number" id="mcq-price" min="1" value="${Number(row.amount || 25000)}" required></div>
                <div class="field-group"><label>Valid Until *</label><input type="date" id="mcq-valid" value="${defaultDate}" required></div>
                <div class="field-group full"><label>Notes / Terms</label><input type="text" id="mcq-notes" placeholder="Inclusions, schedule, advance terms..."></div>
                <div class="btn-row full"><button type="submit" class="vp-btn-primary">Send Quotation to Organizer</button></div>
            </form>
        `;
        modal.hidden = false;
        $('mc-cat-quote-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            const submitBtn = e.target.querySelector('button[type="submit"]');
            if (submitBtn) { submitBtn.disabled = true; submitBtn.textContent = 'Sending...'; }
            try {
                await api('/api/category-vendors/quotations', {
                    method: 'POST',
                    body: JSON.stringify({
                        bookingId: row.id,
                        customerName: $('mcq-client').value.trim(),
                        customerEmail: row.customerEmail || '',
                        serviceName: $('mcq-service').value.trim(),
                        serviceDate: row.eventDate || null,
                        quantity: 1,
                        unitPrice: Number($('mcq-price').value || 0),
                        validUntil: $('mcq-valid').value,
                        notes: $('mcq-notes').value.trim(),
                        status: 'SENT'
                    })
                });
                modal.hidden = true;
                await loadUnifiedBookings();
                await loadBookingRequests();
                await loadUnifiedQuotations();
                await loadOverview();
            } catch (err) {
                if (submitBtn) { submitBtn.disabled = false; submitBtn.textContent = 'Send Quotation to Organizer'; }
                alert(err.message);
            }
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        bindEvents();
        loadOverview();
    });
})();
