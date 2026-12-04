(() => {
  'use strict';

  const esc = (v) => window.EW ? window.EW.esc(v) : String(v ?? '');
  const money = (v) => window.EW ? window.EW.formatInr(v) : '₹' + Number(v || 0).toLocaleString('en-IN');

  function avatarHtml(logoUrl, name, size = 48) {
    const label = String(name || 'P').trim();
    const initials = label.split(/\s+/).slice(0, 2).map(w => w[0] || '').join('').toUpperCase() || 'P';
    if (logoUrl) {
      return `<img src="${esc(logoUrl)}" alt="${esc(label)}" style="width:${size}px; height:${size}px; border-radius:12px; object-fit:cover; border:1px solid var(--border-light); flex-shrink:0;" onerror="this.style.display='none'; if(this.nextElementSibling) this.nextElementSibling.style.display='grid';"><div style="display:none; width:${size}px; height:${size}px; border-radius:12px; background:linear-gradient(135deg,var(--crimson),#8B1D3B); color:#fff; font-weight:800; place-items:center; flex-shrink:0; font-size:${Math.round(size * 0.36)}px;">${esc(initials)}</div>`;
    }
    return `<div style="width:${size}px; height:${size}px; border-radius:12px; background:linear-gradient(135deg,var(--crimson),#8B1D3B); color:#fff; font-weight:800; display:grid; place-items:center; flex-shrink:0; font-size:${Math.round(size * 0.36)}px;">${esc(initials)}</div>`;
  }

  function renderVideoPlayerHtml(rawUrl) {
    const url = String(rawUrl || '').trim();
    if (!url) return '';
    const ytMatch = url.match(/(?:youtube\.com\/(?:watch\?v=|embed\/|shorts\/)|youtu\.be\/)([A-Za-z0-9_-]{6,})/i);
    if (ytMatch) {
      return `<iframe src="https://www.youtube.com/embed/${ytMatch[1]}" title="Event Video" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture" allowfullscreen style="width:100%;aspect-ratio:16/9;border:0;border-radius:10px;background:#000;"></iframe>`;
    }
    const vimeoMatch = url.match(/vimeo\.com\/(?:video\/)?(\d+)/i);
    if (vimeoMatch) {
      return `<iframe src="https://player.vimeo.com/video/${vimeoMatch[1]}" title="Event Video" allow="autoplay; fullscreen; picture-in-picture" allowfullscreen style="width:100%;aspect-ratio:16/9;border:0;border-radius:10px;background:#000;"></iframe>`;
    }
    const isDirect = /\.(mp4|webm|ogg|mov|m4v)(\?.*)?$/i.test(url) || url.startsWith('/api/organizer/media/') || url.startsWith('/uploads/');
    if (isDirect) {
      return `<video controls playsinline style="width:100%;max-height:340px;border-radius:10px;background:#000;" src="${esc(url)}"></video>`;
    }
    return `<div style="padding:12px;border-radius:10px;background:var(--bg-ivory);border:1px solid var(--border-light);display:flex;justify-content:space-between;align-items:center;gap:10px;">
      <span>🎬 External Event Video</span>
      <a href="${esc(url)}" target="_blank" rel="noopener noreferrer" class="btn btn-primary btn-sm">Watch Video ↗</a>
    </div>`;
  }

  function openHostedEventMediaModal({ title, subtitle = '', photos = [], videos = [], onBack = null }) {
    const cleanPhotos = (Array.isArray(photos) ? photos : []).filter(Boolean);
    const cleanVideos = (Array.isArray(videos) ? videos : []).filter(Boolean);
    document.getElementById('am-title').textContent = `${title || 'Event Media'} — Photos (${cleanPhotos.length}) & Videos (${cleanVideos.length})`;
    document.getElementById('am-body').innerHTML = `
      ${subtitle ? `<p style="font-size:0.84rem; color:var(--text-muted); margin:0 0 12px;">${esc(subtitle)}</p>` : ''}
      ${onBack ? `<div style="margin-bottom:12px;"><button type="button" id="ew-ev-media-back" class="btn btn-outline-dark btn-sm">← Back to Company Details</button></div>` : ''}
      ${cleanPhotos.length ? `
        <div style="margin-bottom:16px;">
          <h4 style="margin:0 0 8px;">Photos (${cleanPhotos.length})</h4>
          <div style="border-radius:12px; overflow:hidden; background:#14131B; border:1px solid var(--border-light); text-align:center;">
            <img id="ew-ev-active-photo" src="${esc(cleanPhotos[0])}" alt="${esc(title)}" style="width:100%; max-height:360px; object-fit:contain; display:block; margin:0 auto;">
          </div>
          <div style="display:flex; justify-content:space-between; align-items:center; margin:8px 0 6px; gap:8px; flex-wrap:wrap;">
            <span id="ew-ev-photo-counter" style="font-size:0.78rem; color:var(--text-muted); font-weight:600;">Photo 1 of ${cleanPhotos.length}</span>
            <a id="ew-ev-photo-open" href="${esc(cleanPhotos[0])}" target="_blank" rel="noopener noreferrer" class="btn btn-outline-dark btn-sm">Open Full Size ↗</a>
          </div>
          ${cleanPhotos.length > 1 ? `
            <div style="display:flex; gap:8px; overflow-x:auto; padding:4px 0;">
              ${cleanPhotos.map((u, i) => `
                <button type="button" class="ew-ev-thumb-pick" data-idx="${i}" data-url="${esc(u)}" style="padding:0; border:2px solid ${i === 0 ? 'var(--crimson)' : 'var(--border-light)'}; border-radius:8px; overflow:hidden; background:none; cursor:pointer; flex-shrink:0;">
                  <img src="${esc(u)}" alt="Thumb ${i + 1}" style="width:74px; height:56px; object-fit:cover; display:block;">
                </button>`).join('')}
            </div>` : ''}
        </div>` : ''}
      ${cleanVideos.length ? `
        <div>
          <h4 style="margin:0 0 8px;">Videos (${cleanVideos.length})</h4>
          <div style="display:grid; gap:10px;">
            ${cleanVideos.map((vUrl, idx) => `
              <div style="border:1px solid var(--border-light); border-radius:12px; padding:10px; background:var(--bg-ivory);">
                <div style="font-size:0.78rem; font-weight:700; margin-bottom:6px;">🎬 Video ${idx + 1}</div>
                ${renderVideoPlayerHtml(vUrl)}
              </div>`).join('')}
          </div>
        </div>` : ''}
      ${!cleanPhotos.length && !cleanVideos.length ? '<p style="color:var(--text-muted);">No photos or videos uploaded for this event yet.</p>' : ''}
    `;
    document.getElementById('artist-modal').classList.add('open');

    document.getElementById('ew-ev-media-back')?.addEventListener('click', () => {
      if (typeof onBack === 'function') onBack();
    });
    document.querySelectorAll('.ew-ev-thumb-pick').forEach((btn) => {
      btn.addEventListener('click', () => {
        const url = btn.dataset.url;
        const idx = Number(btn.dataset.idx);
        const stage = document.getElementById('ew-ev-active-photo');
        const link = document.getElementById('ew-ev-photo-open');
        const counter = document.getElementById('ew-ev-photo-counter');
        if (stage) stage.src = url;
        if (link) link.href = url;
        if (counter) counter.textContent = `Photo ${idx + 1} of ${cleanPhotos.length}`;
        document.querySelectorAll('.ew-ev-thumb-pick').forEach((x) => {
          x.style.borderColor = x === btn ? 'var(--crimson)' : 'var(--border-light)';
        });
      });
    });
  }

  function linkifyIfUrl(val) {
    const text = String(val || '').trim();
    if (!text) return '';
    const urlMatch = text.match(/https?:\/\/[^\s|]+/i);
    if (!urlMatch) return esc(text);
    const url = urlMatch[0];
    return esc(text).replace(esc(url), `<a href="${esc(url)}" target="_blank" rel="noopener noreferrer" style="color:var(--crimson); font-weight:600; text-decoration:underline;">${esc(url)} ↗</a>`);
  }

  function openAboutEventModal({ ev, companyName, organizerUserId, onCompanyDetails = null, onRequestEvent = null, onBack = null }) {
    const info = ev?.customerUpdateInfo || {};
    const title = ev?.eventName || ev?.title || info.eventNameAndType || 'Event Details';
    const photos = Array.isArray(ev?.photos) && ev.photos.length ? ev.photos : (ev?.imageUrl ? [ev.imageUrl] : []);
    const videos = Array.isArray(ev?.videos) ? ev.videos : [];
    const fields = [
      ['Event / Venue Name & Type', info.eventNameAndType || `${title}${ev?.eventType ? ` (${ev.eventType})` : ''}`],
      ['Date & Timings', info.dateAndTimings || (ev?.eventDate || ev?.date || '')],
      ['Location / Address / Link', info.venueOrLink || ev?.city || ev?.location || ''],
      ['Space & Setup Facilities', info.spaceFacilities],
      ['Technical & AV Facilities', info.technicalAvFacilities],
      ['Food & Hospitality', info.foodHospitality],
      ['Parking & Security', info.parkingSecurity],
      ['Extra Services / Updates', info.extraServicesUpdates],
      ['Contact Details', info.contactPerson],
      ['Tone & Format', info.formatNeeded]
    ].filter(([, val]) => Boolean(String(val || '').trim()));

    document.getElementById('am-title').textContent = `About Event — ${title}`;
    document.getElementById('am-body').innerHTML = `
      <div style="display:grid; gap:12px;">
        ${onBack ? `<div><button type="button" id="ew-about-ev-back" class="btn btn-outline-dark btn-sm">← Back to Company Details</button></div>` : ''}
        <div style="display:flex; gap:12px; align-items:center; flex-wrap:wrap; padding:12px; border-radius:12px; background:var(--bg-ivory); border:1px solid var(--border-light);">
          ${photos[0] ? `<img src="${esc(photos[0])}" alt="${esc(title)}" style="width:84px; height:64px; object-fit:cover; border-radius:8px; flex-shrink:0;">` : ''}
          <div style="flex:1; min-width:200px;">
            <div style="display:flex; gap:6px; align-items:center; flex-wrap:wrap; margin-bottom:4px;">
              ${ev?.eventType || ev?.category ? `<span class="badge badge-neutral">${esc(ev.eventType || ev.category)}</span>` : ''}
              ${ev?.status ? `<span class="badge ${EW_OPS.opBadge(ev.status)}">${esc(ev.status)}</span>` : ''}
              ${info.hasInfo ? `<span class="badge badge-approved">✓ Event &amp; Facility Info Provided</span>` : '<span class="badge badge-neutral">Standard Event Listing</span>'}
            </div>
            <strong style="font-size:1rem;">${esc(title)}</strong>
            <div style="font-size:0.8rem; color:var(--text-muted); margin-top:2px;">
              ${companyName ? `Hosted by <strong>${esc(companyName)}</strong> · ` : ''}📍 ${esc(ev?.city || ev?.location || 'India')} · 📅 ${esc(ev?.eventDate || ev?.date || 'TBD')}
              ${ev?.expectedGuests ? ` · 👥 ${ev.expectedGuests} Guests` : ''}
            </div>
          </div>
        </div>

        ${ev?.description ? `<p style="margin:0; font-size:0.86rem; color:var(--text-body); line-height:1.45;">${esc(ev.description)}</p>` : ''}

        ${info.extraServicesUpdates ? `
          <div style="padding:10px 12px; border-radius:10px; background:#FEF3C7; border:1px solid #F59E0B; font-size:0.84rem; color:#78350F;">
            <strong>🔔 Important Update &amp; Extra Services:</strong> ${esc(info.extraServicesUpdates)}
          </div>` : ''}

        <div style="display:grid; grid-template-columns:repeat(auto-fit, minmax(230px, 1fr)); gap:8px;">
          ${fields.map(([label, val]) => `
            <div style="padding:9px 11px; border:1px solid var(--border-light); border-radius:10px; background:#fff;">
              <div style="font-size:0.7rem; font-weight:700; color:var(--text-muted); text-transform:uppercase;">${esc(label)}</div>
              <div style="font-size:0.84rem; color:var(--text-dark); margin-top:3px; word-break:break-word;">${linkifyIfUrl(val)}</div>
            </div>`).join('')}
        </div>

        ${!info.hasInfo ? `<p style="margin:0; font-size:0.82rem; color:var(--text-muted); font-style:italic;">The event management team has not yet added custom facility or customer update details for this event. Showing standard event listing information above.</p>` : ''}

        ${info.formattedMessage ? `
          <div style="padding:10px 12px; border-radius:10px; background:var(--bg-ivory); border:1px solid var(--border-light);">
            <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; margin-bottom:6px; flex-wrap:wrap;">
              <strong style="font-size:0.82rem;">Customer Brief (${esc(info.formatNeeded || 'WhatsApp Message')})</strong>
              <button type="button" id="ew-about-ev-copy" class="btn btn-outline-dark btn-sm">📋 Copy Brief</button>
            </div>
            <pre style="white-space:pre-wrap; font-family:inherit; font-size:0.8rem; margin:0; color:var(--text-dark);">${esc(info.formattedMessage)}</pre>
          </div>` : ''}

        <div style="display:flex; gap:8px; flex-wrap:wrap; justify-content:flex-end; margin-top:4px;">
          ${(photos.length || videos.length) ? `<button type="button" id="ew-about-ev-media" class="btn btn-outline-dark btn-sm">📷 Photos &amp; Videos (${photos.length}P · ${videos.length}V)</button>` : ''}
          ${onCompanyDetails && organizerUserId ? `<button type="button" id="ew-about-ev-company" class="btn btn-outline-dark btn-sm">Company Details</button>` : ''}
          ${onRequestEvent ? `<button type="button" id="ew-about-ev-req" class="btn btn-primary btn-sm">Send Request to Event →</button>` : ''}
        </div>
      </div>
    `;
    document.getElementById('artist-modal').classList.add('open');

    document.getElementById('ew-about-ev-back')?.addEventListener('click', () => onBack());
    document.getElementById('ew-about-ev-copy')?.addEventListener('click', async () => {
      try { await navigator.clipboard.writeText(info.formattedMessage || ''); EW.toast('Event information copied!'); } catch (_) { EW.toast('Ready to copy'); }
    });
    document.getElementById('ew-about-ev-media')?.addEventListener('click', () => {
      openHostedEventMediaModal({
        title,
        subtitle: `${ev?.eventType || ev?.category || 'Event'} · Hosted by ${companyName || ''}`,
        photos,
        videos,
        onBack: () => openAboutEventModal({ ev, companyName, organizerUserId, onCompanyDetails, onRequestEvent, onBack })
      });
    });
    document.getElementById('ew-about-ev-company')?.addEventListener('click', () => onCompanyDetails());
    document.getElementById('ew-about-ev-req')?.addEventListener('click', () => onRequestEvent());
  }

  async function openExplorePartnerModal(partnerUserId, partnerType, partnerName, onUpdated) {
    if (!partnerUserId) {
      EW.toast('Partner account reference not available.', 'error');
      return;
    }
    document.getElementById('am-title').textContent = `Company Works & Ratings — ${partnerName || 'Partner'}`;
    document.getElementById('am-body').innerHTML = '<p>Loading company profile, works &amp; ratings...</p>';
    document.getElementById('artist-modal').classList.add('open');

    const loadAndRender = async (preselectWork = null) => {
      const data = await EW.api(`/api/dashboard/partners/${partnerUserId}/works?partnerType=${encodeURIComponent(partnerType || '')}`);
      const p = data.profile || {};
      const works = data.works || [];
      const revs = data.reviews || [];

      const workOptions = [
        `<option value="OVERALL::0::${esc(p.companyName || partnerName || 'Company')}">Overall Company (${esc(p.companyName || '')})</option>`,
        ...works.map(w => `<option value="${esc(w.workType)}::${w.workId || 0}::${esc(w.title)}" ${preselectWork && String(preselectWork.workId) === String(w.workId) && preselectWork.workType === w.workType ? 'selected' : ''}>${esc(w.workType)}: ${esc(w.title)}</option>`)
      ].join('');

      document.getElementById('am-body').innerHTML = `
        <div style="padding:14px; border:1px solid var(--border-light); border-radius:14px; background:var(--bg-ivory); margin-bottom:14px;">
          ${p.coverImageUrl ? `<img src="${esc(p.coverImageUrl)}" style="width:100%; height:130px; object-fit:cover; border-radius:10px; margin-bottom:10px;">` : ''}
          <div style="display:flex; gap:12px; align-items:center; flex-wrap:wrap;">
            ${avatarHtml(p.logoUrl, p.companyName || p.fullName, 58)}
            <div style="flex:1; min-width:180px;">
              <div style="display:flex; align-items:center; gap:8px; flex-wrap:wrap;">
                <strong style="font-size:1.08rem;">${esc(p.companyName || p.fullName)}</strong>
                ${p.verified ? '<span class="badge badge-approved">✓ Verified</span>' : ''}
              </div>
              <div style="font-size:0.82rem; color:var(--text-muted);">${esc(p.specialization || '')} · ${esc(p.city || 'India')}</div>
              <div style="font-size:0.82rem; color:#B45309; font-weight:700; margin-top:2px;">★ ${Number(data.avgRating || 0).toFixed(1)} / 5 (${data.ratingCount || 0} ratings · 💬 ${data.commentCount || 0} reviews)</div>
            </div>
          </div>
          ${p.bio ? `<p style="font-size:0.84rem; margin:10px 0 0;">${esc(p.bio)}</p>` : ''}
          ${p.aboutUs && p.aboutUs !== p.bio ? `<p style="font-size:0.82rem; color:var(--text-muted); margin:6px 0 0;">${esc(p.aboutUs)}</p>` : ''}
          <div style="display:grid; grid-template-columns:repeat(auto-fit,minmax(190px,1fr)); gap:6px; margin-top:10px; padding-top:10px; border-top:1px solid var(--border-light); font-size:0.78rem;">
            ${p.fullName ? `<div><strong>Representative:</strong> ${esc(p.fullName)}</div>` : ''}
            ${p.email ? `<div><strong>Email:</strong> ${esc(p.email)}</div>` : ''}
            ${p.phone ? `<div><strong>Contact:</strong> ${esc(p.phone)}</div>` : ''}
            ${(p.address || p.area || p.city) ? `<div><strong>Address:</strong> ${esc([p.address, p.area, p.city, p.state].filter(Boolean).join(', '))}</div>` : ''}
            ${p.socialLinks ? `<div><strong>Social:</strong> ${esc(p.socialLinks)}</div>` : ''}
          </div>
          ${p.website ? `<div style="font-size:0.78rem; margin-top:6px;"><a href="${esc(p.website)}" target="_blank" style="color:var(--crimson); font-weight:700;">${esc(p.website)} ↗</a></div>` : ''}
        </div>

        <h4 style="margin-bottom:8px;">Company Works &amp; Portfolio (${works.length})</h4>
        ${works.length ? `
          <div style="display:grid; grid-template-columns:repeat(auto-fill,minmax(215px,1fr)); gap:10px; margin-bottom:16px;">
            ${works.map((w, wIdx) => {
              const wPhotos = Array.isArray(w.photos) && w.photos.length ? w.photos : (w.imageUrl ? [w.imageUrl] : []);
              const wVideos = Array.isArray(w.videos) && w.videos.length ? w.videos : (w.videoUrl ? [w.videoUrl] : []);
              const hasMedia = wPhotos.length > 0 || wVideos.length > 0;
              return `
              <div style="border:1px solid var(--border-light); border-radius:12px; padding:10px; display:flex; flex-direction:column; gap:4px;">
                ${hasMedia ? `
                  <div class="exp-open-media-btn" data-widx="${wIdx}" title="Click to open photos &amp; videos" style="position:relative; cursor:pointer; border-radius:8px; overflow:hidden; background:#14131B;">
                    ${wPhotos[0] ? `<img src="${esc(wPhotos[0])}" style="width:100%; height:95px; object-fit:cover; display:block;">` : `<div style="width:100%; height:95px; display:grid; place-items:center; color:#fff; font-weight:700; font-size:0.82rem;">🎬 Play Video (${wVideos.length})</div>`}
                    <div style="position:absolute; bottom:5px; right:5px; display:flex; gap:4px;">
                      ${wPhotos.length ? `<span class="badge badge-neutral" style="background:rgba(15,23,42,0.84); color:#fff; font-size:0.66rem;">📷 ${wPhotos.length}</span>` : ''}
                      ${wVideos.length ? `<span class="badge badge-neutral" style="background:rgba(180,28,58,0.9); color:#fff; font-size:0.66rem;">🎬 ${wVideos.length}</span>` : ''}
                    </div>
                  </div>` : ''}
                ${wPhotos.length > 1 ? `<div style="display:flex; gap:4px; overflow-x:auto; margin-top:2px;">${wPhotos.slice(1, 5).map(u => `<img class="exp-open-media-btn" data-widx="${wIdx}" src="${esc(u)}" style="width:40px; height:32px; object-fit:cover; border-radius:5px; border:1px solid var(--border-light); cursor:pointer;">`).join('')}</div>` : ''}
                <div style="display:flex; justify-content:space-between; align-items:center; gap:6px;">
                  <span class="badge badge-neutral" style="font-size:0.68rem;">${esc(w.category || w.workType)}</span>
                  <span style="font-size:0.74rem; color:#B45309; font-weight:700;">★ ${Number(w.avgRating || 0).toFixed(1)} (${w.ratingCount || 0})</span>
                </div>
                <strong style="font-size:0.88rem;">${esc(w.title)}</strong>
                ${w.location || w.date ? `<div style="font-size:0.76rem; color:var(--text-muted);">${esc(w.location || '')} ${w.date ? '· ' + esc(w.date) : ''}</div>` : ''}
                ${w.price ? `<div style="font-size:0.78rem; font-weight:700; color:var(--crimson-dark);">${money(w.price)}</div>` : ''}
                ${w.description ? `<div style="font-size:0.76rem; color:var(--text-body);">${esc(w.description).slice(0, 90)}</div>` : ''}
                <div style="display:flex; gap:4px; margin-top:auto; flex-wrap:wrap;">
                  ${w.workType === 'EVENT' ? `<button type="button" class="btn btn-outline-dark btn-sm exp-about-event-btn" data-widx="${wIdx}" style="flex:1; font-size:0.72rem; padding:4px 8px;">About Event</button>` : ''}
                  <button type="button" class="btn btn-outline-dark btn-sm exp-rate-work-btn" data-wt="${esc(w.workType)}" data-wid="${w.workId || 0}" data-title="${esc(w.title)}" style="flex:1; font-size:0.72rem; padding:4px 8px;">★ Rate This Work</button>
                </div>
              </div>`; }).join('')}
          </div>
        ` : '<p style="color:var(--text-muted); font-size:0.84rem; margin-bottom:14px;">No published venues, events, or project items listed yet — you can still rate &amp; review this company below.</p>'}

        <form id="partner-rate-form" style="padding:12px; background:var(--bg-ivory); border-radius:12px; display:grid; gap:8px; margin-bottom:14px;">
          <strong style="font-size:0.9rem;">Rate &amp; Review Work</strong>
          <div style="display:grid; grid-template-columns:1fr auto; gap:8px; align-items:center; flex-wrap:wrap;">
            <select id="pr-work-target" class="form-select">${workOptions}</select>
            <div style="display:flex; gap:4px;">
              ${[1, 2, 3, 4, 5].map(n => `<button type="button" class="btn btn-outline-dark btn-sm pr-star-btn" data-val="${n}" style="padding:4px 9px;">${n}★</button>`).join('')}
            </div>
          </div>
          <textarea id="pr-comment" class="form-textarea" rows="2" placeholder="Share feedback on this company's venue quality, execution, crew support, or past work..."></textarea>
          <div style="display:flex; justify-content:flex-end;">
            <button type="submit" class="btn btn-primary btn-sm">Submit Rating &amp; Comment</button>
          </div>
        </form>

        <h4 style="margin-bottom:8px;">Casting Reviews &amp; Comments (${revs.length})</h4>
        <div style="max-height:200px; overflow-y:auto; display:grid; gap:8px;">
          ${revs.length ? revs.map(r => `
            <div style="padding:9px 11px; border:1px solid var(--border-light); border-radius:10px; font-size:0.84rem;">
              <div style="display:flex; justify-content:space-between; gap:8px;">
                <strong>${esc(r.reviewerCompanyName)} <small style="color:var(--text-muted);">on ${esc(r.workTitle || r.workType)}</small></strong>
                ${r.rating ? `<span style="color:#B45309; font-weight:700;">${'★'.repeat(r.rating)} (${r.rating}/5)</span>` : ''}
              </div>
              ${r.commentText ? `<div style="margin-top:4px;">${esc(r.commentText)}</div>` : ''}
              <div style="font-size:0.72rem; color:var(--text-muted); margin-top:2px;">${esc(String(r.createdAt || '').replace('T', ' ').slice(0, 16))}</div>
            </div>`).join('') : '<p style="color:var(--text-muted); font-size:0.84rem;">No ratings yet. Be the first Casting Studio to review this partner!</p>'}
        </div>`;

      let selectedStars = 5;
      const paintStars = (val) => {
        selectedStars = val;
        document.querySelectorAll('.pr-star-btn').forEach(b => {
          const active = Number(b.dataset.val) <= val;
          b.style.background = active ? '#F59E0B' : '';
          b.style.color = active ? '#fff' : '';
          b.style.borderColor = active ? '#F59E0B' : '';
        });
      };
      paintStars(5);
      document.querySelectorAll('.pr-star-btn').forEach(b => b.addEventListener('click', () => paintStars(Number(b.dataset.val))));

      document.querySelectorAll('.exp-open-media-btn').forEach(el => el.addEventListener('click', () => {
        const w = works[Number(el.dataset.widx)];
        if (!w) return;
        const wPhotos = Array.isArray(w.photos) && w.photos.length ? w.photos : (w.imageUrl ? [w.imageUrl] : []);
        const wVideos = Array.isArray(w.videos) && w.videos.length ? w.videos : (w.videoUrl ? [w.videoUrl] : []);
        openHostedEventMediaModal({
          title: w.title,
          subtitle: `${w.category || w.workType} · ${p.companyName || partnerName || ''}`,
          photos: wPhotos,
          videos: wVideos,
          onBack: () => loadAndRender()
        });
      }));

      document.querySelectorAll('.exp-about-event-btn').forEach(b => b.addEventListener('click', () => {
        const w = works[Number(b.dataset.widx)];
        if (!w) return;
        openAboutEventModal({
          ev: { ...w, eventId: w.workId, eventName: w.title, eventType: w.category, eventDate: w.date, city: w.location },
          companyName: p.companyName || partnerName || '',
          organizerUserId: partnerUserId,
          onBack: () => loadAndRender()
        });
      }));

      document.querySelectorAll('.exp-rate-work-btn').forEach(b => b.addEventListener('click', () => {
        const sel = document.getElementById('pr-work-target');
        const targetVal = `${b.dataset.wt}::${b.dataset.wid}::${b.dataset.title}`;
        if (sel) sel.value = targetVal;
        document.getElementById('pr-comment')?.focus();
      }));

      document.getElementById('partner-rate-form')?.addEventListener('submit', async (ev) => {
        ev.preventDefault();
        const rawTarget = document.getElementById('pr-work-target')?.value || 'OVERALL::0::Company';
        const [wt, widStr, ...restTitle] = rawTarget.split('::');
        const wTitle = restTitle.join('::');
        await EW.api(`/api/dashboard/partners/${partnerUserId}/works/reviews`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            partnerType,
            workType: wt,
            workId: Number(widStr) > 0 ? Number(widStr) : null,
            workTitle: wTitle,
            rating: selectedStars,
            commentText: document.getElementById('pr-comment')?.value || ''
          })
        });
        EW.toast('Rating & review submitted!');
        await loadAndRender();
        if (typeof onUpdated === 'function') await onUpdated();
      });
    };

    try {
      await loadAndRender();
    } catch (err) {
      document.getElementById('am-body').innerHTML = `<p style="color:#9B1C1C;">${esc(err.message)}</p>`;
    }
  }

  async function loadProjectsDropdown(selectedId = '') {
    const projects = await EW.api('/api/dashboard/projects?filter=ALL');
    return {
      projects,
      optionsHtml: (includeAll = true) =>
        (includeAll ? '<option value="">All Movie Projects</option>' : '') +
        projects.map(p => `<option value="${p.id}" ${String(p.id) === String(selectedId) ? 'selected' : ''}>${esc(p.projectTitle)} (${esc(p.genre || p.projectType)})</option>`).join('')
    };
  }

  // ==================== 10. PRODUCTION & EVENT COORDINATION ====================
  let evCoordState = { dirFilter: 'ALL', companyUserId: '', q: '', city: '', eventType: '' };

  async function renderEventCoordination() {
    const [{ projects, optionsHtml }, managers, hostedEvents, requests] = await Promise.all([
      loadProjectsDropdown(''),
      EW.api('/api/dashboard/event-coordination/managers'),
      EW.api('/api/dashboard/event-coordination/hosted-events'),
      EW.api('/api/dashboard/event-coordination/requests')
    ]);

    const openHostedEventRequestModal = ({ presetEvent = null, manager = null }) => {
      if (!projects.length) { EW.toast('Create a Movie Project first.', 'error'); return; }
      const availableEvents = presetEvent
        ? [presetEvent]
        : (manager && Array.isArray(manager.hostedEvents) ? manager.hostedEvents : []);
      if (!availableEvents.length) {
        EW.toast('This event management company has not published any hosted event yet. Select a hosted event to send a request.', 'error');
        return;
      }
      const targetCompanyName = presetEvent ? presetEvent.companyName : (manager?.companyName || 'Event Manager');
      const targetManagerId = presetEvent ? presetEvent.organizerUserId : manager?.userId;

      document.getElementById('am-title').textContent = presetEvent
        ? `Request Event — ${presetEvent.eventName}`
        : `Select Hosted Event (${targetCompanyName})`;
      document.getElementById('am-body').innerHTML = `
        <form id="ev-coord-form" style="display:grid; grid-template-columns:1fr 1fr; gap:12px;">
          <div style="grid-column:span 2; padding:10px 12px; background:var(--bg-ivory); border:1px solid var(--border-light); border-radius:10px;">
            <label class="form-label" style="margin-bottom:4px;">Targeted Hosted Event * <span style="font-weight:400;color:var(--text-muted);">(Requests are linked strictly to a hosted event, not a bare profile)</span></label>
            ${presetEvent ? `
              <input type="hidden" name="eventId" value="${presetEvent.eventId}">
              <div style="display:flex; align-items:center; gap:10px;">
                ${presetEvent.imageUrl ? `<img src="${esc(presetEvent.imageUrl)}" alt="${esc(presetEvent.eventName)}" style="width:56px;height:44px;object-fit:cover;border-radius:8px;">` : ''}
                <div>
                  <strong>${esc(presetEvent.eventName)}</strong>
                  <div style="font-size:0.78rem; color:var(--text-muted);">${esc(presetEvent.eventType)} · ${esc(presetEvent.city)} · ${esc(presetEvent.eventDate)} · By ${esc(targetCompanyName)}</div>
                </div>
              </div>
            ` : `
              <select name="eventId" class="form-select" required>
                <option value="">-- Choose a Hosted Event --</option>
                ${availableEvents.map(ev => `<option value="${ev.eventId}">${esc(ev.eventName)} (${esc(ev.eventType)} · ${esc(ev.city)} · ${esc(ev.eventDate)})</option>`).join('')}
              </select>
            `}
          </div>
          <div style="grid-column:span 2;">
            <label class="form-label">Your Movie Project *</label>
            <select name="projectId" class="form-select" required>${optionsHtml(false)}</select>
          </div>
          <div>
            <label class="form-label">Request Type *</label>
            <select name="requestType" class="form-select">
              <option>Shooting Arrangement</option>
              <option>Venue Arrangement</option>
              <option>Production Meeting</option>
              <option>Full Event Support</option>
            </select>
          </div>
          <div>
            <label class="form-label">Shooting / Coordination Location</label>
            <input name="location" class="form-control" value="${esc(presetEvent?.city || '')}" placeholder="e.g. Mumbai Film City">
          </div>
          <div>
            <label class="form-label">Shooting Start Date</label>
            <input type="date" name="shootingStartDate" class="form-control" value="${esc(presetEvent?.eventDate || '')}">
          </div>
          <div>
            <label class="form-label">Shooting End Date</label>
            <input type="date" name="shootingEndDate" class="form-control">
          </div>
          <div>
            <label class="form-label">Meeting Date &amp; Time</label>
            <input type="datetime-local" name="meetingScheduledAt" class="form-control">
          </div>
          <div>
            <label class="form-label">Meeting Link / Venue</label>
            <input name="meetingLinkOrPlace" class="form-control" placeholder="Zoom link or office address">
          </div>
          <div style="grid-column:span 2;">
            <label class="form-label">Venue &amp; Arrangement Requirements *</label>
            <textarea name="venueRequirements" class="form-textarea" required placeholder="Describe sets, permits, crowd management, hospitality..."></textarea>
          </div>
          <div style="grid-column:span 2;">
            <label class="form-label">Additional Project Notes</label>
            <textarea name="requirements" class="form-textarea" placeholder="Schedule expectations, safety, unit size..."></textarea>
          </div>
          <div style="grid-column:span 2; display:flex; justify-content:flex-end; gap:8px;">
            <button type="button" onclick="closeArtistModal()" class="btn btn-outline-dark btn-sm">Cancel</button>
            <button type="submit" class="btn btn-primary">Send Request for Hosted Event →</button>
          </div>
        </form>`;
      document.getElementById('artist-modal').classList.add('open');
      document.getElementById('ev-coord-form').addEventListener('submit', async (ev) => {
        ev.preventDefault();
        const payload = Object.fromEntries(new FormData(ev.target).entries());
        payload.eventManagerUserId = Number(targetManagerId);
        payload.projectId = Number(payload.projectId);
        payload.eventId = Number(payload.eventId);
        payload.requireHostedEvent = true;
        if (!payload.eventId) {
          EW.toast('Please select a hosted event first.', 'error');
          return;
        }
        try {
          await EW.api('/api/dashboard/event-coordination/requests', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
          });
          closeArtistModal();
          EW.toast('Hosted event coordination request sent!');
          await renderEventCoordination();
        } catch (err) { EW.toast(err.message, 'error'); }
      });
    };

    const renderManagerCards = (list) => list.length ? list.map(m => {
      const hCount = (m.hostedEvents || []).length;
      return `
      <div class="card" style="padding:16px; display:flex; flex-direction:column; gap:8px;">
        <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:10px;">
          <div style="display:flex; gap:10px; align-items:center; min-width:0;">
            ${avatarHtml(m.logoUrl, m.companyName || m.fullName, 48)}
            <div style="min-width:0;">
              <strong style="display:block; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${esc(m.companyName)}</strong>
              <div style="font-size:0.8rem; color:var(--text-muted);">${esc(m.fullName)} · ${esc(m.city || 'India')}</div>
            </div>
          </div>
          ${m.verified ? '<span class="badge badge-approved">✓ Verified</span>' : '<span class="badge badge-neutral">Active</span>'}
        </div>
        <div style="display:flex; justify-content:space-between; font-size:0.78rem; color:#B45309; font-weight:700;">
          <span>★ ${Number(m.avgRating || 0).toFixed(1)} (${m.ratingCount || 0} ratings)</span>
          <span style="color:var(--crimson);">${hCount} Hosted Event${hCount === 1 ? '' : 's'}</span>
        </div>
        <div style="font-size:0.8rem;"><strong>Specialty:</strong> ${esc(m.specialization)}</div>
        <div style="font-size:0.8rem; color:var(--text-muted);">${esc(m.bio || '')}</div>
        ${hCount ? `<div style="font-size:0.76rem; padding:6px 8px; border-radius:8px; background:var(--bg-ivory); border:1px solid var(--border-light);"><strong>Hosted:</strong> ${(m.hostedEvents || []).slice(0, 2).map(he => esc(he.eventName)).join(', ')}${hCount > 2 ? ` +${hCount - 2} more` : ''}</div>` : `<div style="font-size:0.76rem; color:var(--text-muted); font-style:italic;">No hosted events published yet — profile requests disabled.</div>`}
        <div style="display:flex; gap:6px; margin-top:auto; flex-wrap:wrap;">
          <button type="button" class="btn btn-outline-dark btn-sm ev-explore-btn" data-uid="${m.userId}" data-name="${esc(m.companyName)}" style="flex:1;">Company Details</button>
          ${hCount ? `<button type="button" class="btn btn-primary btn-sm ev-select-event-req-btn" data-uid="${m.userId}" style="flex:1;">Select Event &amp; Request →</button>` : `<span class="badge badge-neutral" style="align-self:center;">0 Hosted Events</span>`}
        </div>
      </div>`;
    }).join('') : '<p style="color:var(--text-muted);">No event management companies matched your filter.</p>';

    const renderHostedEventCards = (list) => list.length ? list.map(ev => {
      const photos = Array.isArray(ev.photos) && ev.photos.length ? ev.photos : (ev.imageUrl ? [ev.imageUrl] : []);
      const videos = Array.isArray(ev.videos) ? ev.videos : [];
      return `
      <div class="card" style="padding:16px; display:flex; flex-direction:column; gap:8px;">
        ${(photos[0] || videos.length) ? `
          <div class="ev-media-open" data-event-id="${ev.eventId}" title="Click on photo to open all photos &amp; videos" style="position:relative; border-radius:10px; overflow:hidden; margin-bottom:2px; cursor:pointer; background:#14131B;">
            ${photos[0]
              ? `<img src="${esc(photos[0])}" alt="${esc(ev.eventName)}" style="width:100%; height:136px; object-fit:cover; display:block;">`
              : `<div style="width:100%; height:136px; display:grid; place-items:center; color:#fff; font-weight:700;">🎬 Click to Play Event Video (${videos.length})</div>`}
            <div style="position:absolute; bottom:6px; right:6px; display:flex; gap:4px;">
              ${photos.length ? `<span class="badge badge-neutral" style="background:rgba(15,23,42,0.85); color:#fff;">📷 ${photos.length} Photo${photos.length > 1 ? 's' : ''}</span>` : ''}
              ${videos.length ? `<span class="badge badge-neutral" style="background:rgba(180,28,58,0.92); color:#fff;">🎬 ${videos.length} Video${videos.length > 1 ? 's' : ''}</span>` : ''}
            </div>
          </div>` : ''}
        <div style="display:flex; justify-content:space-between; gap:6px; align-items:flex-start;">
          <span class="badge badge-neutral">${esc(ev.eventType)}</span>
          <span class="badge ${EW_OPS.opBadge(ev.status)}">${esc(ev.status)}</span>
        </div>
        <strong style="font-size:0.98rem;">${esc(ev.eventName)}</strong>
        <div style="font-size:0.8rem; color:var(--text-muted);">📍 ${esc(ev.city || 'India')} · 📅 ${esc(ev.eventDate || 'TBD')} · 👥 ${ev.expectedGuests || 0} Guests</div>
        <div style="font-size:0.8rem;">Hosted by <strong>${esc(ev.companyName)}</strong> <span style="color:#B45309;">(★ ${Number(ev.avgRating || 0).toFixed(1)})</span></div>
        ${ev.description ? `<div style="font-size:0.78rem; color:var(--text-muted);">${esc(ev.description).slice(0, 110)}</div>` : ''}
        ${ev.customerUpdateInfo?.hasInfo ? `<div style="font-size:0.74rem; color:#065F46; background:#ECFDF5; border:1px solid #A7F3D0; border-radius:8px; padding:4px 8px; font-weight:600;">📋 Facilities &amp; Customer Info Updated ✓</div>` : ''}
        <div style="display:flex; gap:6px; margin-top:auto; flex-wrap:wrap;">
          <button type="button" class="btn btn-outline-dark btn-sm ev-about-event-btn" data-event-id="${ev.eventId}" style="flex:1;">About Event</button>
          <button type="button" class="btn btn-outline-dark btn-sm ev-company-details-btn" data-uid="${ev.organizerUserId}" data-name="${esc(ev.companyName)}" style="flex:1;">Company Details</button>
          <button type="button" class="btn btn-primary btn-sm ev-req-hosted-btn" data-event-id="${ev.eventId}" style="flex:1.3;">Send Request to Event →</button>
        </div>
      </div>`;
    }).join('') : '<p style="color:var(--text-muted);">No hosted events matched your filter.</p>';

    const eventTypes = Array.from(new Set(hostedEvents.map(e => e.eventType).filter(Boolean)));
    const showCompanies = evCoordState.dirFilter === 'ALL' || evCoordState.dirFilter === 'COMPANIES';
    const showEvents = evCoordState.dirFilter === 'ALL' || evCoordState.dirFilter === 'EVENTS';

    document.getElementById('dash-view').innerHTML = `
      <div class="dash-page-head">
        <div>
          <h2>Production &amp; Event Manager Coordination</h2>
          <p class="dash-sub">Filter Event Companies and Hosted Events, select a specific Hosted Event, and send a production/shooting request directly to that event.</p>
        </div>
      </div>

      <div class="card" style="padding:18px; margin-bottom:18px;">
        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px; margin-bottom:12px;">
          <h3 style="margin:0;">Filter Event Companies &amp; Hosted Events</h3>
          <div style="display:flex; gap:6px; flex-wrap:wrap;">
            <button type="button" class="btn btn-sm ${evCoordState.dirFilter === 'ALL' ? 'btn-dark' : 'btn-outline-dark'} ev-dir-tab" data-dir="ALL">All (${managers.length} Companies · ${hostedEvents.length} Events)</button>
            <button type="button" class="btn btn-sm ${evCoordState.dirFilter === 'COMPANIES' ? 'btn-dark' : 'btn-outline-dark'} ev-dir-tab" data-dir="COMPANIES">Event Companies (${managers.length})</button>
            <button type="button" class="btn btn-sm ${evCoordState.dirFilter === 'EVENTS' ? 'btn-dark' : 'btn-outline-dark'} ev-dir-tab" data-dir="EVENTS">Hosted Events (${hostedEvents.length})</button>
          </div>
        </div>
        <div style="display:flex; gap:10px; flex-wrap:wrap; margin-bottom:14px;">
          <select id="ev-dir-filter" class="form-select" style="max-width:210px;">
            <option value="ALL" ${evCoordState.dirFilter === 'ALL' ? 'selected' : ''}>Show: Companies &amp; Events</option>
            <option value="COMPANIES" ${evCoordState.dirFilter === 'COMPANIES' ? 'selected' : ''}>Event Companies Only</option>
            <option value="EVENTS" ${evCoordState.dirFilter === 'EVENTS' ? 'selected' : ''}>Hosted Events Only</option>
          </select>
          <select id="ev-company-filter" class="form-select" style="max-width:220px;">
            <option value="">All Event Companies</option>
            ${managers.map(m => `<option value="${m.userId}" ${String(evCoordState.companyUserId) === String(m.userId) ? 'selected' : ''}>${esc(m.companyName)} (${(m.hostedEvents || []).length})</option>`).join('')}
          </select>
          <select id="ev-type-filter" class="form-select" style="max-width:185px;">
            <option value="">All Event Types</option>
            ${eventTypes.map(t => `<option value="${esc(t)}" ${evCoordState.eventType === t ? 'selected' : ''}>${esc(t)}</option>`).join('')}
          </select>
          <input id="ev-mgr-q" class="form-control" style="max-width:230px;" value="${esc(evCoordState.q)}" placeholder="Company or event name...">
          <input id="ev-mgr-city" class="form-control" style="max-width:150px;" value="${esc(evCoordState.city)}" placeholder="City">
          <button type="button" id="ev-mgr-search-btn" class="btn btn-primary btn-sm">Apply Filter</button>
          <button type="button" id="ev-mgr-reset-btn" class="btn btn-outline-dark btn-sm">Reset</button>
        </div>

        <div id="ev-companies-section" style="margin-bottom:20px; ${showCompanies ? '' : 'display:none;'}">
          <h4 style="margin:0 0 10px;">Event Management Companies (<span id="ev-mgr-count">${managers.length}</span>)</h4>
          <div id="ev-mgr-grid" style="display:grid; grid-template-columns:repeat(auto-fill,minmax(265px,1fr)); gap:12px;">
            ${renderManagerCards(managers)}
          </div>
        </div>

        <div id="ev-hosted-events-section" style="${showEvents ? '' : 'display:none;'}">
          <h4 style="margin:0 0 10px;">Hosted Events (<span id="ev-hosted-count">${hostedEvents.length}</span>)</h4>
          <div id="ev-hosted-grid" style="display:grid; grid-template-columns:repeat(auto-fill,minmax(265px,1fr)); gap:12px;">
            ${renderHostedEventCards(hostedEvents)}
          </div>
        </div>
      </div>

      <div class="card" style="padding:18px;">
        <h3 style="margin-bottom:12px;">Coordination Requests (${requests.length})</h3>
        ${requests.length ? `
          <div style="overflow-x:auto;">
            <table class="ew-table">
              <thead><tr><th>Code</th><th>Movie Project</th><th>Targeted Hosted Event</th><th>Event Manager</th><th>Type / Dates</th><th>Venue &amp; Meeting</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                ${requests.map(r => `
                  <tr>
                    <td class="mono">${esc(r.requestCode)}</td>
                    <td><strong>${esc(r.projectTitle)}</strong><br><small>${esc(r.location)}</small></td>
                    <td>${r.hostedEventName ? `<strong>${esc(r.hostedEventName)}</strong><br><small>${esc(r.hostedEventType || '')} · ${esc(r.hostedEventDate || '')}</small>` : '<span style="color:var(--text-muted);">—</span>'}</td>
                    <td>${esc(r.eventManagerOrg)}<br><small>${esc(r.eventManagerName)}</small></td>
                    <td>${esc(r.requestType)}<br><small>${esc(r.shootingStartDate || 'TBD')} → ${esc(r.shootingEndDate || 'TBD')}</small></td>
                    <td><small>${esc(r.venueRequirements || '—')}${r.requirements ? '<br><em>' + esc(r.requirements) + '</em>' : ''}${r.meetingScheduledAt ? '<br>📅 ' + esc(r.meetingScheduledAt.replace('T', ' ').slice(0, 16)) : ''}${r.meetingLinkOrPlace ? '<br>🔗 ' + (/^https?:\/\//i.test(r.meetingLinkOrPlace) ? `<a href="${esc(r.meetingLinkOrPlace)}" target="_blank" rel="noopener" style="color:var(--crimson);">${esc(r.meetingLinkOrPlace)} ↗</a>` : esc(r.meetingLinkOrPlace)) : ''}</small></td>
                    <td><span class="badge ${EW_OPS.opBadge(r.status)}">${esc(r.status)}</span></td>
                    <td style="display:flex; gap:6px; flex-wrap:wrap;">
                      <button type="button" class="btn btn-dark btn-sm ev-chat-btn" data-id="${r.id}" data-code="${esc(r.requestCode)}">Chat &amp; Docs (${(r.sharedDocuments || []).length})</button>
                      ${r.status !== 'COMPLETED' ? `<button type="button" class="btn btn-outline-dark btn-sm ev-done-btn" data-id="${r.id}">Mark Complete</button>` : ''}
                    </td>
                  </tr>`).join('')}
              </tbody>
            </table>
          </div>
        ` : '<p style="color:var(--text-muted);">No coordination requests sent yet.</p>'}
      </div>`;

    let latestManagers = managers;
    let latestHostedEvents = hostedEvents;

    const bindSendBtns = () => {
      document.querySelectorAll('.ev-media-open').forEach(el => el.addEventListener('click', () => {
        const ev = latestHostedEvents.find(x => Number(x.eventId) === Number(el.dataset.eventId));
        if (!ev) return;
        const photos = Array.isArray(ev.photos) && ev.photos.length ? ev.photos : (ev.imageUrl ? [ev.imageUrl] : []);
        const videos = Array.isArray(ev.videos) ? ev.videos : [];
        openHostedEventMediaModal({
          title: ev.eventName,
          subtitle: `${ev.eventType || 'Event'} · 📍 ${ev.city || 'India'} · 📅 ${ev.eventDate || 'TBD'} · Hosted by ${ev.companyName}`,
          photos,
          videos
        });
      }));
      document.querySelectorAll('.ev-about-event-btn').forEach(b => b.addEventListener('click', () => {
        const ev = latestHostedEvents.find(x => Number(x.eventId) === Number(b.dataset.eventId));
        if (!ev) return;
        openAboutEventModal({
          ev,
          companyName: ev.companyName,
          organizerUserId: ev.organizerUserId,
          onCompanyDetails: () => openExplorePartnerModal(Number(ev.organizerUserId), 'EVENT_MANAGER', ev.companyName, renderEventCoordination),
          onRequestEvent: () => openHostedEventRequestModal({ presetEvent: ev })
        });
      }));
      document.querySelectorAll('.ev-explore-btn, .ev-company-details-btn').forEach(b => b.addEventListener('click', () => {
        openExplorePartnerModal(Number(b.dataset.uid), 'EVENT_MANAGER', b.dataset.name, renderEventCoordination);
      }));
      document.querySelectorAll('.ev-select-event-req-btn').forEach(b => b.addEventListener('click', () => {
        const mgr = latestManagers.find(m => Number(m.userId) === Number(b.dataset.uid));
        openHostedEventRequestModal({ manager: mgr });
      }));
      document.querySelectorAll('.ev-req-hosted-btn').forEach(b => b.addEventListener('click', () => {
        const ev = latestHostedEvents.find(x => Number(x.eventId) === Number(b.dataset.eventId));
        openHostedEventRequestModal({ presetEvent: ev });
      }));
    };
    bindSendBtns();

    const applyDirectoryFilter = async () => {
      evCoordState.dirFilter = document.getElementById('ev-dir-filter')?.value || 'ALL';
      document.querySelectorAll('.ev-dir-tab').forEach(x => {
        x.className = `btn btn-sm ${x.dataset.dir === evCoordState.dirFilter ? 'btn-dark' : 'btn-outline-dark'} ev-dir-tab`;
      });
      evCoordState.companyUserId = document.getElementById('ev-company-filter')?.value || '';
      evCoordState.eventType = document.getElementById('ev-type-filter')?.value || '';
      evCoordState.q = document.getElementById('ev-mgr-q')?.value.trim() || '';
      evCoordState.city = document.getElementById('ev-mgr-city')?.value.trim() || '';

      const mgrQs = new URLSearchParams();
      if (evCoordState.q) mgrQs.set('q', evCoordState.q);
      if (evCoordState.city) mgrQs.set('city', evCoordState.city);
      const evQs = new URLSearchParams();
      if (evCoordState.q) evQs.set('q', evCoordState.q);
      if (evCoordState.city) evQs.set('city', evCoordState.city);
      if (evCoordState.eventType) evQs.set('eventType', evCoordState.eventType);
      if (evCoordState.companyUserId) evQs.set('companyUserId', evCoordState.companyUserId);

      const [mgrRows, evRows] = await Promise.all([
        EW.api(`/api/dashboard/event-coordination/managers?${mgrQs.toString()}`),
        EW.api(`/api/dashboard/event-coordination/hosted-events?${evQs.toString()}`)
      ]);
      latestManagers = evCoordState.companyUserId
        ? mgrRows.filter(m => String(m.userId) === String(evCoordState.companyUserId))
        : mgrRows;
      latestHostedEvents = evRows;

      const compSec = document.getElementById('ev-companies-section');
      const evSec = document.getElementById('ev-hosted-events-section');
      if (compSec) compSec.style.display = (evCoordState.dirFilter === 'ALL' || evCoordState.dirFilter === 'COMPANIES') ? '' : 'none';
      if (evSec) evSec.style.display = (evCoordState.dirFilter === 'ALL' || evCoordState.dirFilter === 'EVENTS') ? '' : 'none';

      document.getElementById('ev-mgr-count').textContent = latestManagers.length;
      document.getElementById('ev-hosted-count').textContent = latestHostedEvents.length;
      document.getElementById('ev-mgr-grid').innerHTML = renderManagerCards(latestManagers);
      document.getElementById('ev-hosted-grid').innerHTML = renderHostedEventCards(latestHostedEvents);
      bindSendBtns();
    };

    document.getElementById('ev-mgr-search-btn')?.addEventListener('click', applyDirectoryFilter);
    document.getElementById('ev-dir-filter')?.addEventListener('change', applyDirectoryFilter);
    document.getElementById('ev-company-filter')?.addEventListener('change', applyDirectoryFilter);
    document.getElementById('ev-type-filter')?.addEventListener('change', applyDirectoryFilter);
    document.querySelectorAll('.ev-dir-tab').forEach(btn => btn.addEventListener('click', () => {
      const sel = document.getElementById('ev-dir-filter');
      if (sel) sel.value = btn.dataset.dir;
      document.querySelectorAll('.ev-dir-tab').forEach(x => {
        x.className = `btn btn-sm ${x.dataset.dir === btn.dataset.dir ? 'btn-dark' : 'btn-outline-dark'} ev-dir-tab`;
      });
      applyDirectoryFilter();
    }));
    document.getElementById('ev-mgr-reset-btn')?.addEventListener('click', () => {
      evCoordState = { dirFilter: 'ALL', companyUserId: '', q: '', city: '', eventType: '' };
      renderEventCoordination();
    });

    document.querySelectorAll('.ev-done-btn').forEach(b => b.addEventListener('click', async () => {
      await EW.api(`/api/dashboard/event-coordination/requests/${b.dataset.id}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: 'COMPLETED' })
      });
      EW.toast('Marked request COMPLETED');
      await renderEventCoordination();
    }));

    const openCoordChat = async (reqId, code) => {
      const [msgs, allReqs] = await Promise.all([
        EW.api(`/api/dashboard/event-coordination/requests/${reqId}/messages`),
        EW.api('/api/dashboard/event-coordination/requests')
      ]);
      const reqObj = allReqs.find(x => String(x.id) === String(reqId));
      const docs = (reqObj && reqObj.sharedDocuments) || [];
      document.getElementById('am-title').textContent = `Coordination Room — ${code}`;
      document.getElementById('am-body').innerHTML = `
        <div style="margin-bottom:12px;">
          <strong>Shared Documents (${docs.length}):</strong>
          <div style="display:flex; gap:8px; flex-wrap:wrap; margin:6px 0;">
            ${docs.map((d, i) => `<a href="${esc(d)}" target="_blank" class="btn btn-outline-dark btn-sm">Document #${i + 1} ↗</a>`).join('') || '<span style="color:var(--text-muted); font-size:0.84rem;">No documents uploaded yet.</span>'}
          </div>
          <form id="ev-doc-upload-form" style="display:flex; gap:8px; margin-top:8px;">
            <input type="file" name="file" class="form-control" required>
            <button type="submit" class="btn btn-dark btn-sm">Upload Doc</button>
          </form>
        </div>
        <div style="max-height:240px; overflow-y:auto; padding:10px; background:#FAF7F2; border-radius:10px; margin-bottom:10px;">
          ${msgs.length ? msgs.map(m => `<div style="padding:8px; background:#fff; border-radius:8px; margin-bottom:6px;"><strong>${esc(m.senderName)}</strong> <span class="badge badge-neutral">${esc(m.senderRole)}</span><div>${esc(m.messageText)}</div></div>`).join('') : '<p style="color:var(--text-muted);">No messages yet.</p>'}
        </div>
        <form id="ev-msg-form" style="display:flex; gap:8px;">
          <input id="ev-msg-inp" class="form-control" required placeholder="Message event manager...">
          <button type="submit" class="btn btn-primary btn-sm">Send</button>
        </form>`;
      document.getElementById('artist-modal').classList.add('open');
      document.getElementById('ev-doc-upload-form').addEventListener('submit', async (ev) => {
        ev.preventDefault();
        await EW.api(`/api/dashboard/event-coordination/requests/${reqId}/documents`, { method: 'POST', body: new FormData(ev.target) });
        EW.toast('Document shared!');
        await openCoordChat(reqId, code);
      });
      document.getElementById('ev-msg-form').addEventListener('submit', async (ev) => {
        ev.preventDefault();
        const txt = document.getElementById('ev-msg-inp').value.trim();
        if (!txt) return;
        await EW.api(`/api/dashboard/event-coordination/requests/${reqId}/messages`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ messageText: txt })
        });
        await openCoordChat(reqId, code);
      });
    };

    document.querySelectorAll('.ev-chat-btn').forEach(b => b.addEventListener('click', () => openCoordChat(b.dataset.id, b.dataset.code)));
  }

  // ==================== 11. VENDOR COORDINATION & VENUES ====================
  async function renderVendorCoordination() {
    const [
      { projects, optionsHtml },
      vendors,
      bookings,
      quotations,
      payments,
      venues,
      venueEnquiries,
      venueQuotations,
      venueBookings
    ] = await Promise.all([
      loadProjectsDropdown(''),
      EW.api('/api/dashboard/vendor-coordination/vendors'),
      EW.api('/api/dashboard/vendor-coordination/bookings'),
      EW.api('/api/dashboard/vendor-coordination/quotations'),
      EW.api('/api/dashboard/vendor-coordination/payments'),
      EW.api('/api/dashboard/vendor-coordination/venues').catch(() => []),
      EW.api('/api/dashboard/vendor-coordination/venues/enquiries').catch(() => []),
      EW.api('/api/dashboard/vendor-coordination/venues/quotations').catch(() => []),
      EW.api('/api/dashboard/vendor-coordination/venues/bookings').catch(() => [])
    ]);

    const renderVendorCards = (list) => list.length ? list.map(v => `
      <div class="card" style="padding:16px; display:flex; flex-direction:column; gap:8px;">
        <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:8px;">
          <div style="display:flex; gap:10px; align-items:center; min-width:0;">
            ${avatarHtml(v.logoUrl, v.businessName, 46)}
            <div style="min-width:0;">
              <strong style="display:block; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${esc(v.businessName)}</strong>
              <div style="font-size:0.8rem; color:var(--text-muted);">${esc(v.vendorCategory)} · ${esc(v.city || 'India')}</div>
            </div>
          </div>
          <span class="badge badge-approved">From ${money(v.startingPrice)}</span>
        </div>
        <div style="display:flex; justify-content:space-between; font-size:0.78rem; color:#B45309; font-weight:700;">
          <span>★ ${Number(v.partnerRating || v.avgRating || 0).toFixed(1)} (${v.partnerRatingCount || v.reviewCount || 0} ratings)</span>
          <span style="color:var(--text-muted);">${(v.services || []).length} Services · ${v.projectsCount || 0} Projects</span>
        </div>
        <div style="font-size:0.8rem; color:var(--text-muted);">${esc(v.aboutBusiness || '')}</div>
        <div style="display:flex; gap:6px; margin-top:auto;">
          <button type="button" class="btn btn-outline-dark btn-sm vnd-explore-btn" data-uid="${v.vendorId}" data-name="${esc(v.businessName)}" style="flex:1;">Explore Works &amp; Rate</button>
          <button type="button" class="btn btn-primary btn-sm vnd-enq-btn" data-id="${v.vendorId}" data-name="${esc(v.businessName)}" data-cat="${esc(v.vendorCategory)}" style="flex:1;">Request Quote →</button>
        </div>
      </div>`).join('') : '<p style="color:var(--text-muted);">No matching service vendors found.</p>';

    const renderVenueCards = (list) => list.length ? list.map(v => {
      const perks = [
        v.parking ? 'Parking' : '',
        v.powerBackup ? 'Power Backup' : '',
        v.airConditioning ? 'AC' : '',
        v.changingRooms ? 'Changing Rooms' : '',
        v.generator ? 'Generator' : ''
      ].filter(Boolean).slice(0, 4);
      return `
        <div class="card" style="padding:16px; display:flex; flex-direction:column; gap:8px;">
          ${v.coverImageUrl ? `<img src="${esc(v.coverImageUrl)}" alt="${esc(v.venueName)}" style="width:100%; height:130px; object-fit:cover; border-radius:10px;">` : ''}
          <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:8px;">
            <div style="display:flex; gap:10px; align-items:center; min-width:0;">
              ${avatarHtml(v.vendorLogoUrl || v.coverImageUrl, v.vendorCompanyName || v.venueName, 44)}
              <div style="min-width:0;">
                <strong>${esc(v.venueName)}</strong>
                <div style="font-size:0.8rem; color:var(--text-muted);">${esc(v.venueType || 'Shooting Location')} · ${esc(v.city || 'India')}</div>
                <div style="font-size:0.76rem; color:var(--text-muted);">Partner: ${esc(v.vendorCompanyName || 'Verified Venue Vendor')}</div>
              </div>
            </div>
            <span class="badge badge-approved">${money(v.pricePerDay || 0)}/day</span>
          </div>
          <div style="display:flex; justify-content:space-between; font-size:0.78rem; color:#B45309; font-weight:700;">
            <span>★ ${Number(v.avgRating || 0).toFixed(1)} (${v.ratingCount || 0} ratings · 💬 ${v.commentCount || 0})</span>
            <span style="color:var(--text-body); font-weight:600;">Cap: ${v.minCapacity || 0}–${v.maxCapacity || 'Flex'}</span>
          </div>
          ${perks.length ? `<div style="font-size:0.75rem; color:var(--text-muted);">${perks.map(p => `✓ ${esc(p)}`).join(' · ')}</div>` : ''}
          <div style="display:flex; gap:6px; margin-top:auto;">
            ${v.vendorUserId ? `<button type="button" class="btn btn-outline-dark btn-sm vnu-explore-btn" data-uid="${v.vendorUserId}" data-name="${esc(v.vendorCompanyName || v.venueName)}" style="flex:1;">Explore Works &amp; Rate</button>` : ''}
            <button type="button" class="btn btn-primary btn-sm vnu-enq-btn" data-id="${v.id}" data-name="${esc(v.venueName)}" data-city="${esc(v.city || '')}" style="flex:1;">Request Quote →</button>
          </div>
        </div>`;
    }).join('') : '<p style="color:var(--text-muted);">No approved vendor venues matched your filters.</p>';

    document.getElementById('dash-view').innerHTML = `
      <div class="dash-page-head">
        <div>
          <h2>Vendor &amp; Venue Coordination</h2>
          <p class="dash-sub">Browse Shooting Locations &amp; Vendor Venues as well as Equipment, Lighting &amp; Camera, Costume &amp; Makeup, Transportation &amp; Accommodation vendors, compare quotes, and confirm bookings.</p>
        </div>
      </div>

      <div class="card" style="padding:18px; margin-bottom:18px;">
        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px; margin-bottom:10px;">
          <h3 style="margin:0;">1. Vendor Venues &amp; Shooting Locations (${venues.length})</h3>
          <span class="badge badge-showcase">Synced with Venue Vendors Portal</span>
        </div>
        <div style="display:flex; gap:10px; flex-wrap:wrap; margin-bottom:14px;">
          <select id="vv-type" class="form-select" style="max-width:210px;">
            <option value="">All Venue Types</option>
            <option>Shooting Location</option>
            <option>Recording Studio</option>
            <option>Photography Studio</option>
            <option>Banquet Hall</option>
            <option>Convention Center</option>
            <option>Auditorium</option>
            <option>Resort</option>
            <option>Outdoor Lawn</option>
            <option>Function Hall</option>
            <option>Party Hall</option>
            <option>Marriage Hall</option>
            <option>Other</option>
          </select>
          <input id="vv-city" class="form-control" style="max-width:160px;" placeholder="City">
          <input id="vv-budget" type="number" min="0" class="form-control" style="max-width:170px;" placeholder="Max Price/Day (₹)">
          <input id="vv-q" class="form-control" style="max-width:210px;" placeholder="Search venue or studio...">
          <button type="button" id="vv-search-btn" class="btn btn-primary btn-sm">Search Venues</button>
        </div>
        <div id="vv-grid" style="display:grid; grid-template-columns:repeat(auto-fill,minmax(260px,1fr)); gap:12px;">
          ${renderVenueCards(venues)}
        </div>
      </div>

      ${(venueEnquiries.length || venueQuotations.length || venueBookings.length) ? `
      <div class="card" style="padding:18px; margin-bottom:18px;">
        <h3 style="margin-bottom:12px;">Venue Enquiries, Quotations &amp; Bookings</h3>
        ${venueQuotations.length ? `
          <h4 style="margin:8px 0;">Venue Quotations (${venueQuotations.length})</h4>
          <div style="overflow-x:auto; margin-bottom:12px;">
            <table class="ew-table">
              <thead><tr><th>Quote Code</th><th>Venue</th><th>Total</th><th>Advance</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                ${venueQuotations.map(q => `
                  <tr>
                    <td class="mono">${esc(q.quotationCode)}</td>
                    <td><strong>${esc(q.venueName)}</strong></td>
                    <td>${money(q.totalAmount || q.grandTotal || 0)}</td>
                    <td>${money(q.advanceAmount || 0)}</td>
                    <td><span class="badge ${EW_OPS.opBadge(q.status)}">${esc(q.status)}</span></td>
                    <td style="display:flex; gap:6px;">
                      ${q.status === 'SENT' ? `
                        <button type="button" class="btn btn-primary btn-sm vv-q-resp" data-id="${q.id}" data-act="ACCEPT">Accept Quote</button>
                        <button type="button" class="btn btn-outline-dark btn-sm vv-q-resp" data-id="${q.id}" data-act="DECLINE">Decline</button>
                      ` : '—'}
                    </td>
                  </tr>`).join('')}
              </tbody>
            </table>
          </div>` : ''}
        <div style="display:grid; grid-template-columns:1fr 1fr; gap:14px;">
          <div>
            <h4 style="margin-bottom:8px;">Venue Enquiries (${venueEnquiries.length})</h4>
            ${venueEnquiries.map(e => `
              <div style="padding:10px; border:1px solid var(--border-light); border-radius:10px; margin-bottom:6px; font-size:0.84rem;">
                <strong>${esc(e.enquiryCode)} — ${esc(e.venueName)}</strong> <span class="badge ${EW_OPS.opBadge(e.status)}">${esc(e.status)}</span>
                <div style="color:var(--text-muted);">${esc(e.eventName || '')} · Date: ${esc(e.eventDate)}</div>
              </div>`).join('') || '<p style="color:var(--text-muted);">No venue enquiries yet.</p>'}
          </div>
          <div>
            <h4 style="margin-bottom:8px;">Venue Bookings (${venueBookings.length})</h4>
            ${venueBookings.map(b => `
              <div style="padding:10px; border:1px solid var(--border-light); border-radius:10px; margin-bottom:6px; font-size:0.84rem; display:flex; justify-content:space-between; align-items:center; gap:8px;">
                <div>
                  <strong>${esc(b.bookingCode)} — ${esc(b.venueName)}</strong> <span class="badge ${EW_OPS.opBadge(b.status)}">${esc(b.status)}</span>
                  <div style="color:var(--text-muted);">${esc(b.eventDate)} · ${money(b.totalAmount || 0)}</div>
                </div>
                ${b.status === 'PENDING' ? `<button type="button" class="btn btn-dark btn-sm vv-bk-confirm" data-id="${b.id}">Confirm</button>` : ''}
              </div>`).join('') || '<p style="color:var(--text-muted);">No venue bookings yet.</p>'}
          </div>
        </div>
      </div>` : ''}

      <div class="card" style="padding:18px; margin-bottom:18px;">
        <h3 style="margin-bottom:10px;">2. Search Production Service Vendors (${vendors.length})</h3>
        <div style="display:flex; gap:10px; flex-wrap:wrap; margin-bottom:14px;">
          <select id="vc-cat" class="form-select" style="max-width:210px;">
            <option value="">All Service Categories</option>
            <option>Equipment</option>
            <option>Lighting</option>
            <option>Camera</option>
            <option>Costume</option>
            <option>Makeup</option>
            <option>Transportation</option>
            <option>Accommodation</option>
            <option>Studio</option>
          </select>
          <input id="vc-city" class="form-control" style="max-width:170px;" placeholder="City">
          <input id="vc-q" class="form-control" style="max-width:220px;" placeholder="Search vendor or gear...">
          <button type="button" id="vc-search-btn" class="btn btn-primary btn-sm">Search Vendors</button>
        </div>
        <div id="vc-grid" style="display:grid; grid-template-columns:repeat(auto-fill,minmax(250px,1fr)); gap:12px;">
          ${renderVendorCards(vendors)}
        </div>
      </div>

      <div class="card" style="padding:18px; margin-bottom:18px;">
        <h3 style="margin-bottom:12px;">Compare Service Vendor Quotations (${quotations.length})</h3>
        ${quotations.length ? `
          <div style="overflow-x:auto;">
            <table class="ew-table">
              <thead><tr><th>Quote Code</th><th>Vendor</th><th>Service</th><th>Subtotal / Tax</th><th>Grand Total</th><th>Advance</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                ${quotations.map(q => `
                  <tr>
                    <td class="mono">${esc(q.quotationCode)}</td>
                    <td><strong>${esc(q.vendorName)}</strong></td>
                    <td>${esc(q.serviceName)}<br><small>${esc(q.termsAndConditions || '')}</small></td>
                    <td>${money(q.subtotal)} + ${money(q.taxAmount)}</td>
                    <td><strong>${money(q.grandTotal)}</strong></td>
                    <td>${money(q.advanceRequired)}</td>
                    <td><span class="badge ${EW_OPS.opBadge(q.status)}">${esc(q.status)}</span></td>
                    <td style="display:flex; gap:6px;">
                      ${q.status === 'SENT' ? `
                        <button type="button" class="btn btn-primary btn-sm vc-q-resp" data-id="${q.id}" data-act="ACCEPT">Confirm Booking</button>
                        <button type="button" class="btn btn-outline-dark btn-sm vc-q-resp" data-id="${q.id}" data-act="DECLINE">Decline</button>
                      ` : '—'}
                    </td>
                  </tr>`).join('')}
              </tbody>
            </table>
          </div>
        ` : '<p style="color:var(--text-muted);">No quotations received yet. Send a vendor enquiry above to receive proposals.</p>'}
      </div>

      <div style="display:grid; grid-template-columns:1fr 1fr; gap:18px;">
        <div class="card" style="padding:18px;">
          <h3 style="margin-bottom:12px;">Service Vendor Enquiries &amp; Bookings (${bookings.length})</h3>
          ${bookings.length ? bookings.map(b => `
            <div style="padding:10px; border:1px solid var(--border-light); border-radius:10px; margin-bottom:8px;">
              <strong>${esc(b.bookingCode)} — ${esc(b.vendorName)}</strong> <span class="badge ${EW_OPS.opBadge(b.status)}">${esc(b.status)}</span>
              <div style="font-size:0.8rem; color:var(--text-muted);">${esc(b.vendorCategory)} · ${esc(b.eventName)} (${esc(b.eventDate)}) · ${money(b.agreedAmount || 0)}</div>
            </div>`).join('') : '<p style="color:var(--text-muted);">No vendor bookings yet.</p>'}
        </div>
        <div class="card" style="padding:18px;">
          <h3 style="margin-bottom:12px;">Vendor Payment Tracking (${payments.length})</h3>
          ${payments.length ? payments.map(p => `
            <div style="padding:10px; border:1px solid var(--border-light); border-radius:10px; margin-bottom:8px; display:flex; justify-content:space-between; align-items:center; gap:8px;">
              <div>
                <strong>${esc(p.transactionReference)}</strong> <span class="badge ${EW_OPS.opBadge(p.paymentStatus)}">${esc(p.paymentStatus)}</span>
                <div style="font-size:0.8rem; color:var(--text-muted);">Paid: ${money(p.paidAmount)} / Total: ${money(p.totalAmount)}</div>
              </div>
              ${p.paymentStatus !== 'PAID' ? `<button type="button" class="btn btn-dark btn-sm vc-pay-btn" data-id="${p.id}" data-amt="${p.totalAmount}">Record Paid</button>` : ''}
            </div>`).join('') : '<p style="color:var(--text-muted);">Confirmed bookings will appear here for payment tracking.</p>'}
        </div>
      </div>`;

    const bindVenueEnq = () => {
      document.querySelectorAll('.vnu-explore-btn').forEach(b => b.addEventListener('click', () => {
        openExplorePartnerModal(Number(b.dataset.uid), 'VENUE_VENDOR', b.dataset.name, renderVendorCoordination);
      }));
      document.querySelectorAll('.vnu-enq-btn').forEach(b => b.addEventListener('click', () => {
        document.getElementById('am-title').textContent = `Request Shooting Venue — ${b.dataset.name}`;
        document.getElementById('am-body').innerHTML = `
          <form id="vv-enq-form" style="display:grid; gap:12px;">
            <div>
              <label class="form-label">Movie Project</label>
              <select name="projectId" class="form-select">${optionsHtml(false)}</select>
            </div>
            <div>
              <label class="form-label">Shoot / Event Date *</label>
              <input type="date" name="eventDate" class="form-control" required value="${new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10)}">
            </div>
            <div>
              <label class="form-label">Expected Crew / Artists Count</label>
              <input type="number" name="guestCount" class="form-control" min="1" value="60">
            </div>
            <div>
              <label class="form-label">Schedule &amp; Space Requirements *</label>
              <textarea name="requirementsNote" class="form-textarea" required placeholder="Mention shift timing, green rooms, generator/parking access, or set construction needs..."></textarea>
            </div>
            <div style="display:flex; justify-content:flex-end; gap:8px;">
              <button type="button" onclick="closeArtistModal()" class="btn btn-outline-dark btn-sm">Cancel</button>
              <button type="submit" class="btn btn-primary">Send Venue Enquiry →</button>
            </div>
          </form>`;
        document.getElementById('artist-modal').classList.add('open');
        document.getElementById('vv-enq-form').addEventListener('submit', async (ev) => {
          ev.preventDefault();
          const payload = Object.fromEntries(new FormData(ev.target).entries());
          try {
            await EW.api(`/api/dashboard/vendor-coordination/venues/${b.dataset.id}/enquiries`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify(payload)
            });
            closeArtistModal();
            EW.toast('Venue enquiry sent! Reflected in the Venue Vendor Dashboard.');
            await renderVendorCoordination();
          } catch (err) { EW.toast(err.message, 'error'); }
        });
      }));
    };
    bindVenueEnq();

    document.getElementById('vv-search-btn')?.addEventListener('click', async () => {
      const qs = new URLSearchParams();
      const vt = document.getElementById('vv-type').value;
      const city = document.getElementById('vv-city').value.trim();
      const mb = document.getElementById('vv-budget').value;
      const q = document.getElementById('vv-q').value.trim();
      if (vt) qs.set('venueType', vt);
      if (city) qs.set('city', city);
      if (mb) qs.set('maxBudget', mb);
      if (q) qs.set('query', q);
      const list = await EW.api(`/api/dashboard/vendor-coordination/venues?${qs.toString()}`);
      document.getElementById('vv-grid').innerHTML = renderVenueCards(list);
      bindVenueEnq();
    });

    document.querySelectorAll('.vv-q-resp').forEach(b => b.addEventListener('click', async () => {
      await EW.api(`/api/dashboard/vendor-coordination/venues/quotations/${b.dataset.id}/respond`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ action: b.dataset.act, note: b.dataset.act === 'ACCEPT' ? 'Accepted by Casting Studio' : 'Declined' })
      });
      EW.toast(`Venue quotation ${b.dataset.act === 'ACCEPT' ? 'accepted' : 'declined'}!`);
      await renderVendorCoordination();
    }));

    document.querySelectorAll('.vv-bk-confirm').forEach(b => b.addEventListener('click', async () => {
      await EW.api(`/api/dashboard/vendor-coordination/venues/bookings/${b.dataset.id}/confirm`, { method: 'POST' });
      EW.toast('Venue booking confirmed!');
      await renderVendorCoordination();
    }));

    const bindVendorEnq = () => {
      document.querySelectorAll('.vnd-explore-btn').forEach(b => b.addEventListener('click', () => {
        openExplorePartnerModal(Number(b.dataset.uid), 'SERVICE_VENDOR', b.dataset.name, renderVendorCoordination);
      }));
      document.querySelectorAll('.vnd-enq-btn').forEach(b => b.addEventListener('click', () => {
        document.getElementById('am-title').textContent = `Request Service — ${b.dataset.name}`;
        document.getElementById('am-body').innerHTML = `
          <form id="vc-enq-form" style="display:grid; gap:12px;">
            <div>
              <label class="form-label">Movie Project</label>
              <select name="projectId" class="form-select">${optionsHtml(false)}</select>
            </div>
            <div>
              <label class="form-label">Service Category Needed *</label>
              <select name="serviceType" class="form-select">
                <option>Equipment Rental</option>
                <option>Lighting &amp; Camera</option>
                <option>Costume &amp; Makeup</option>
                <option>Transportation</option>
                <option>Accommodation</option>
                <option>${esc(b.dataset.cat)}</option>
              </select>
            </div>
            <div>
              <label class="form-label">Required Date *</label>
              <input type="date" name="eventDate" class="form-control" required value="${new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10)}">
            </div>
            <div>
              <label class="form-label">Estimated Budget (₹)</label>
              <input type="number" name="budget" class="form-control" min="0" value="50000">
            </div>
            <div>
              <label class="form-label">Detailed Requirements *</label>
              <textarea name="requirements" class="form-textarea" required placeholder="Specify camera/lighting gear, crew size, transport vehicles, or room count..."></textarea>
            </div>
            <div style="display:flex; justify-content:flex-end; gap:8px;">
              <button type="button" onclick="closeArtistModal()" class="btn btn-outline-dark btn-sm">Cancel</button>
              <button type="submit" class="btn btn-primary">Send Request to Vendor →</button>
            </div>
          </form>`;
        document.getElementById('artist-modal').classList.add('open');
        document.getElementById('vc-enq-form').addEventListener('submit', async (ev) => {
          ev.preventDefault();
          const payload = Object.fromEntries(new FormData(ev.target).entries());
          try {
            await EW.api(`/api/dashboard/vendor-coordination/enquiries/${b.dataset.id}`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify(payload)
            });
            closeArtistModal();
            EW.toast('Vendor request sent! Reflected in Vendor Dashboard.');
            await renderVendorCoordination();
          } catch (err) { EW.toast(err.message, 'error'); }
        });
      }));
    };
    bindVendorEnq();

    document.getElementById('vc-search-btn')?.addEventListener('click', async () => {
      const qs = new URLSearchParams();
      const c = document.getElementById('vc-cat').value;
      const city = document.getElementById('vc-city').value.trim();
      const q = document.getElementById('vc-q').value.trim();
      if (c) qs.set('category', c);
      if (city) qs.set('city', city);
      if (q) qs.set('q', q);
      const list = await EW.api(`/api/dashboard/vendor-coordination/vendors?${qs.toString()}`);
      document.getElementById('vc-grid').innerHTML = renderVendorCards(list);
      bindVendorEnq();
    });

    document.querySelectorAll('.vc-q-resp').forEach(b => b.addEventListener('click', async () => {
      await EW.api(`/api/dashboard/vendor-coordination/quotations/${b.dataset.id}/respond`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ action: b.dataset.act, note: b.dataset.act === 'ACCEPT' ? 'Confirmed by Casting Studio' : 'Declined' })
      });
      EW.toast(`Quotation ${b.dataset.act === 'ACCEPT' ? 'accepted & booking confirmed' : 'declined'}`);
      await renderVendorCoordination();
    }));

    document.querySelectorAll('.vc-pay-btn').forEach(b => b.addEventListener('click', async () => {
      await EW.api(`/api/dashboard/vendor-coordination/payments/${b.dataset.id}/pay`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ paidAmount: Number(b.dataset.amt), paymentStatus: 'PAID', paymentMethod: 'BANK_TRANSFER' })
      });
      EW.toast('Vendor payment recorded!');
      await renderVendorCoordination();
    }));
  }

  // ==================== 12. PRODUCTION SCHEDULING & DAILY UPDATES ====================
  let schedProjFilter = '';
  async function renderProductionSchedule() {
    const [{ projects, optionsHtml }, schedData, availability] = await Promise.all([
      loadProjectsDropdown(schedProjFilter),
      EW.api(`/api/dashboard/production/schedule${schedProjFilter ? `?projectId=${schedProjFilter}` : ''}`),
      EW.api(`/api/dashboard/production/availability${schedProjFilter ? `?projectId=${schedProjFilter}` : ''}`)
    ]);

    const items = schedData.scheduleItems || [];
    const updates = schedData.dailyUpdates || [];

    document.getElementById('dash-view').innerHTML = `
      <div class="dash-page-head">
        <div>
          <h2>Production Scheduling, Locations &amp; Daily Updates</h2>
          <p class="dash-sub">Manage shooting calendar, locations, artist availability, crew coordination, daily progress updates, and completion tracking.</p>
        </div>
        <div style="display:flex; gap:10px; align-items:center;">
          <span class="badge badge-showcase">Overall Completion: ${schedData.overallCompletion || 0}%</span>
          <select id="sched-proj-filter" class="form-select" style="width:220px;">${optionsHtml(true)}</select>
        </div>
      </div>

      <div style="display:grid; grid-template-columns:1fr 1fr; gap:18px; margin-bottom:20px;">
        <div class="card" style="padding:18px;">
          <h3 style="margin-bottom:10px;">+ Add Shoot Schedule &amp; Location</h3>
          ${projects.length ? `
            <form id="prod-sched-form" style="display:grid; grid-template-columns:1fr 1fr; gap:10px;">
              <div style="grid-column:span 2;"><label class="form-label">Movie Project *</label><select name="projectId" class="form-select" required>${optionsHtml(false)}</select></div>
              <div><label class="form-label">Shoot Date *</label><input type="date" name="scheduleDate" class="form-control" required></div>
              <div><label class="form-label">Call / Wrap Time</label><div style="display:grid;grid-template-columns:1fr 1fr;gap:6px;"><input name="callTime" class="form-control" value="07:00 AM"><input name="wrapTime" class="form-control" value="07:00 PM"></div></div>
              <div><label class="form-label">Scene / Sequence *</label><input name="sceneTitle" class="form-control" required placeholder="e.g. Scene 12 — Climax Chase"></div>
              <div><label class="form-label">Location Name *</label><input name="locationName" class="form-control" required placeholder="e.g. Ramoji Stage 4"></div>
              <div style="grid-column:span 2;"><label class="form-label">Crew &amp; Artist Availability Notes</label><input name="crewNotes" class="form-control" placeholder="Unit A + Stunt Crew + Lead Artists confirmed"></div>
              <div style="grid-column:span 2; display:flex; justify-content:flex-end;"><button type="submit" class="btn btn-primary btn-sm">Add Schedule Slot</button></div>
            </form>
          ` : '<p style="color:var(--text-muted);">Create a project first.</p>'}
        </div>

        <div class="card" style="padding:18px;">
          <h3 style="margin-bottom:10px;">+ Post Daily Production Update</h3>
          ${projects.length ? `
            <form id="prod-update-form" style="display:grid; grid-template-columns:1fr 1fr; gap:10px;">
              <div><label class="form-label">Movie Project *</label><select name="projectId" class="form-select" required>${optionsHtml(false)}</select></div>
              <div><label class="form-label">Update Date</label><input type="date" name="updateDate" class="form-control" value="${new Date().toISOString().slice(0, 10)}"></div>
              <div><label class="form-label">Scenes Completed</label><input name="scenesCompleted" class="form-control" placeholder="e.g. Scenes 10, 11, 12"></div>
              <div><label class="form-label">Project Completion %</label><input type="number" name="completionPercent" class="form-control" min="0" max="100" value="25"></div>
              <div><label class="form-label">Crew Attendance</label><input name="crewAttendance" class="form-control" value="100% On Set"></div>
              <div><label class="form-label">Artist Availability</label><input name="artistAvailabilityNotes" class="form-control" placeholder="All leads available"></div>
              <div style="grid-column:span 2;"><label class="form-label">Daily Summary &amp; Blockers</label><textarea name="summaryNotes" class="form-textarea" style="min-height:54px;" placeholder="Dailies logged, weather clear..."></textarea></div>
              <div style="grid-column:span 2; display:flex; justify-content:flex-end;"><button type="submit" class="btn btn-dark btn-sm">Log Daily Update</button></div>
            </form>
          ` : '<p style="color:var(--text-muted);">Create a project first.</p>'}
        </div>
      </div>

      <div class="card" style="padding:18px; margin-bottom:18px;">
        <h3 style="margin-bottom:10px;">Shooting Calendar &amp; Location Sheet (${items.length})</h3>
        ${items.length ? `
          <div style="overflow-x:auto;">
            <table class="ew-table">
              <thead><tr><th>Date &amp; Call</th><th>Movie Project</th><th>Scene &amp; Location</th><th>Crew / Availability</th><th>Completion</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                ${items.map(s => `
                  <tr>
                    <td><strong>${esc(s.scheduleDate)}</strong><br><small>${esc(s.callTime)} – ${esc(s.wrapTime)}</small></td>
                    <td>${esc(s.projectTitle)}</td>
                    <td><strong>${esc(s.sceneTitle)}</strong><br><small>📍 ${esc(s.locationName)}</small></td>
                    <td><small>${esc(s.crewNotes || s.artistAvailabilitySummary || '—')}</small></td>
                    <td class="mono">${s.completionPercentage}%</td>
                    <td><span class="badge ${EW_OPS.opBadge(s.status)}">${esc(s.status)}</span></td>
                    <td>
                      ${s.status !== 'COMPLETED' ? `<button type="button" class="btn btn-primary btn-sm sched-complete-btn" data-id="${s.id}">Complete</button>` : '✓'}
                    </td>
                  </tr>`).join('')}
              </tbody>
            </table>
          </div>` : '<p style="color:var(--text-muted);">No shooting schedule items yet.</p>'}
      </div>

      <div style="display:grid; grid-template-columns:1fr 1fr; gap:18px;">
        <div class="card" style="padding:18px;">
          <h3 style="margin-bottom:10px;">Daily Production Updates (${updates.length})</h3>
          ${updates.map(u => `<div style="padding:10px; border-bottom:1px solid var(--border-light);"><strong>${esc(u.updateDate)} — ${esc(u.projectTitle)}</strong> (${u.completionPercent}%)<br><small>Scenes: ${esc(u.scenesCompleted)} · Crew: ${esc(u.crewAttendance)}</small><div style="font-size:0.84rem; margin-top:4px;">${esc(u.summaryNotes)}</div></div>`).join('') || '<p style="color:var(--text-muted);">No daily updates logged yet.</p>'}
        </div>
        <div class="card" style="padding:18px;">
          <h3 style="margin-bottom:10px;">Cast / Artist Availability (${availability.length})</h3>
          ${availability.map(a => `<div style="padding:8px 0; border-bottom:1px solid var(--border-light); display:flex; justify-content:space-between;"><span><strong>${esc(a.artistName)}</strong> (${esc(a.roleName)})</span><span class="badge ${EW_OPS.opBadge(a.applicationStatus)}">${esc(a.applicationStatus)}</span></div>`).join('') || '<p style="color:var(--text-muted);">Selected &amp; shortlisted cast availability appears here.</p>'}
        </div>
      </div>`;

    document.getElementById('sched-proj-filter')?.addEventListener('change', (e) => {
      schedProjFilter = e.target.value;
      renderProductionSchedule();
    });

    document.getElementById('prod-sched-form')?.addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const payload = Object.fromEntries(new FormData(ev.target).entries());
      payload.projectId = Number(payload.projectId);
      await EW.api('/api/dashboard/production/schedule', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });
      EW.toast('Schedule slot added!');
      await renderProductionSchedule();
    });

    document.getElementById('prod-update-form')?.addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const payload = Object.fromEntries(new FormData(ev.target).entries());
      payload.projectId = Number(payload.projectId);
      payload.completionPercent = Number(payload.completionPercent || 0);
      await EW.api('/api/dashboard/production/updates', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });
      EW.toast('Daily production update logged!');
      await renderProductionSchedule();
    });

    document.querySelectorAll('.sched-complete-btn').forEach(b => b.addEventListener('click', async () => {
      await EW.api(`/api/dashboard/production/schedule/${b.dataset.id}`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: 'COMPLETED', completionPercentage: 100 })
      });
      EW.toast('Scene marked completed');
      await renderProductionSchedule();
    }));
  }

  // ==================== 13. PROJECT BUDGET MANAGEMENT ====================
  let budgetProjFilter = '';
  async function renderBudgetManagement() {
    const [{ projects, optionsHtml }, data] = await Promise.all([
      loadProjectsDropdown(budgetProjFilter),
      EW.api(`/api/dashboard/production/budget${budgetProjFilter ? `?projectId=${budgetProjFilter}` : ''}`)
    ]);

    document.getElementById('dash-view').innerHTML = `
      <div class="dash-page-head">
        <div>
          <h2>Project Budget Management</h2>
          <p class="dash-sub">Plan movie budget breakdowns by department, track allocated vs actual production expenses, and monitor remaining funds.</p>
        </div>
        <select id="bgt-proj-filter" class="form-select" style="width:240px;">${optionsHtml(true)}</select>
      </div>

      <div class="kpi-grid" style="grid-template-columns:repeat(4,1fr);">
        <div class="kpi-card"><div class="kpi-label">Total Estimated Budget</div><div class="kpi-val mono">${money(data.estimatedTotal)}</div></div>
        <div class="kpi-card"><div class="kpi-label">Allocated Breakdown</div><div class="kpi-val mono">${money(data.allocatedTotal)}</div></div>
        <div class="kpi-card"><div class="kpi-label">Actual Spent</div><div class="kpi-val mono" style="color:var(--crimson);">${money(data.spentTotal)}</div></div>
        <div class="kpi-card"><div class="kpi-label">Remaining Variance</div><div class="kpi-val mono" style="color:#0D7F44;">${money(data.remainingBudget)}</div></div>
      </div>

      <div class="card" style="padding:18px; margin-bottom:18px;">
        <h3 style="margin-bottom:10px;">+ Add Budget Line Item</h3>
        ${projects.length ? `
          <form id="bgt-item-form" style="display:grid; grid-template-columns:repeat(auto-fit,minmax(180px,1fr)); gap:10px;">
            <div><label class="form-label">Movie Project *</label><select name="projectId" class="form-select" required>${optionsHtml(false)}</select></div>
            <div><label class="form-label">Category</label><select name="category" class="form-select"><option>Cast</option><option>Crew</option><option>Equipment</option><option>Lighting &amp; Camera</option><option>Costume &amp; Makeup</option><option>Locations</option><option>Travel &amp; Accommodation</option><option>Post-Production</option><option>Marketing</option></select></div>
            <div><label class="form-label">Line Item *</label><input name="lineItemTitle" class="form-control" required placeholder="e.g. ARRI Alexa Mini Package"></div>
            <div><label class="form-label">Allocated (₹) *</label><input type="number" name="allocatedAmount" class="form-control" required min="0"></div>
            <div><label class="form-label">Spent (₹)</label><input type="number" name="spentAmount" class="form-control" min="0" value="0"></div>
            <div><label class="form-label">Notes</label><input name="notes" class="form-control" placeholder="Notes..."></div>
            <div style="grid-column:1/-1; display:flex; justify-content:flex-end;"><button type="submit" class="btn btn-primary btn-sm">Save Budget Item</button></div>
          </form>` : '<p style="color:var(--text-muted);">Create a project first.</p>'}
      </div>

      <div class="card" style="padding:18px;">
        <h3 style="margin-bottom:10px;">Budget Breakdown (${(data.items || []).length})</h3>
        ${(data.items || []).length ? `
          <table class="ew-table">
            <thead><tr><th>Project</th><th>Category</th><th>Line Item</th><th>Allocated</th><th>Spent</th><th>Notes</th><th>Action</th></tr></thead>
            <tbody>
              ${data.items.map(b => `
                <tr>
                  <td>${esc(b.projectTitle)}</td>
                  <td><span class="badge badge-neutral">${esc(b.category)}</span></td>
                  <td><strong>${esc(b.lineItemTitle)}</strong></td>
                  <td class="mono">${money(b.allocatedAmount)}</td>
                  <td class="mono">${money(b.spentAmount)}</td>
                  <td><small>${esc(b.notes)}</small></td>
                  <td><button type="button" class="btn btn-outline-dark btn-sm bgt-del-btn" data-id="${b.id}">Delete</button></td>
                </tr>`).join('')}
            </tbody>
          </table>` : '<p style="color:var(--text-muted);">No budget breakdown items added yet.</p>'}
      </div>`;

    document.getElementById('bgt-proj-filter')?.addEventListener('change', (e) => {
      budgetProjFilter = e.target.value;
      renderBudgetManagement();
    });
    document.getElementById('bgt-item-form')?.addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const payload = Object.fromEntries(new FormData(ev.target).entries());
      payload.projectId = Number(payload.projectId);
      await EW.api('/api/dashboard/production/budget', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });
      EW.toast('Budget line item added!');
      await renderBudgetManagement();
    });
    document.querySelectorAll('.bgt-del-btn').forEach(b => b.addEventListener('click', async () => {
      await EW.api(`/api/dashboard/production/budget/${b.dataset.id}`, { method: 'DELETE' });
      await renderBudgetManagement();
    }));
  }

  // ==================== 15. CENTRALIZED COMMUNICATION CENTER ====================
  let commRoleFilter = '';
  let activePartner = null;
  async function renderCommunicationCenter() {
    const [contacts, conversations] = await Promise.all([
      EW.api(`/api/dashboard/comms/contacts${commRoleFilter ? `?role=${commRoleFilter}` : ''}`),
      EW.api('/api/dashboard/comms/conversations')
    ]);

    document.getElementById('dash-view').innerHTML = `
      <div class="dash-page-head">
        <div>
          <h2>Centralized Communication Center</h2>
          <p class="dash-sub">Message Artists, Event Managers, Vendors, and Investors with attachment support &amp; conversation history.</p>
        </div>
        <button type="button" onclick="EW_OPS.renderMessages()" class="btn btn-outline-dark btn-sm">Open Artist Audition Invites Log</button>
      </div>

      <div style="display:grid; grid-template-columns:320px 1fr; gap:18px; align-items:start;">
        <div class="card" style="padding:16px;">
          <label class="form-label">Filter Role</label>
          <select id="cc-role-filter" class="form-select" style="margin-bottom:10px;">
            <option value="" ${commRoleFilter === '' ? 'selected' : ''}>All Stakeholders</option>
            <option value="ARTIST" ${commRoleFilter === 'ARTIST' ? 'selected' : ''}>Actors &amp; Influencers</option>
            <option value="ACTOR" ${commRoleFilter === 'ACTOR' ? 'selected' : ''}>Actors Only</option>
            <option value="INFLUENCER" ${commRoleFilter === 'INFLUENCER' ? 'selected' : ''}>Influencers Only</option>
            <option value="EVENT_MANAGEMENT" ${commRoleFilter === 'EVENT_MANAGEMENT' ? 'selected' : ''}>Event Managers</option>
            <option value="VENDOR" ${commRoleFilter === 'VENDOR' ? 'selected' : ''}>Vendors</option>
            <option value="INVESTOR" ${commRoleFilter === 'INVESTOR' ? 'selected' : ''}>Investors</option>
          </select>
          <div style="font-size:0.78rem; font-weight:800; color:var(--text-muted); margin-bottom:6px;">RECENT CONVERSATIONS (${conversations.length})</div>
          ${conversations.map(cv => `
            <div class="folder-item cc-pick" data-uid="${cv.partnerId}" data-name="${esc(cv.partnerName)} (${esc(cv.partnerRole)})">
              <div><strong>${esc(cv.partnerName)}</strong><div style="font-size:0.72rem; color:var(--text-muted);">${esc(cv.partnerRole)}</div></div>
              ${cv.unreadCount ? `<span class="badge badge-showcase">${cv.unreadCount}</span>` : ''}
            </div>`).join('')}
          <div style="font-size:0.78rem; font-weight:800; color:var(--text-muted); margin:12px 0 6px;">DIRECTORY (${contacts.length})</div>
          <div style="max-height:280px; overflow-y:auto;">
            ${contacts.map(u => `
              <div class="folder-item cc-pick" data-uid="${u.userId}" data-name="${esc(u.displayName)} (${esc(u.roleDisplay)})">
                <div><strong>${esc(u.displayName)}</strong><div style="font-size:0.72rem; color:var(--text-muted);">${esc(u.roleDisplay)} · ${esc(u.city || 'India')}</div></div>
              </div>`).join('')}
          </div>
        </div>

        <div class="card" style="padding:18px;" id="cc-thread-box">
          <p style="color:var(--text-muted);">Select an Artist, Event Manager, Vendor, or Investor on the left to start or resume a conversation.</p>
        </div>
      </div>`;

    const loadThread = async (uid, label) => {
      activePartner = { uid, label };
      const msgs = await EW.api(`/api/dashboard/comms/threads/${uid}`);
      document.getElementById('cc-thread-box').innerHTML = `
        <h3 style="margin-bottom:10px;">Conversation with ${esc(label)}</h3>
        <div style="max-height:320px; overflow-y:auto; padding:12px; background:#FAF7F2; border-radius:12px; margin-bottom:12px;">
          ${msgs.length ? msgs.map(m => `
            <div style="padding:8px 12px; background:#fff; border-radius:8px; margin-bottom:8px; border:1px solid var(--border-light);">
              <div style="display:flex; justify-content:space-between;"><strong>${esc(m.senderName || 'User')}</strong><small>${esc((m.sentAt || '').replace('T', ' ').slice(0, 16))}</small></div>
              <div style="margin-top:4px;">${esc(m.messageText)}</div>
            </div>`).join('') : '<p style="color:var(--text-muted);">No messages yet.</p>'}
        </div>
        <form id="cc-send-form" style="display:grid; gap:8px;">
          <textarea id="cc-msg-txt" class="form-textarea" style="min-height:60px;" required placeholder="Write message..."></textarea>
          <div style="display:flex; gap:8px; align-items:center; flex-wrap:wrap;">
            <input type="file" id="cc-att-file" class="form-control" style="max-width:260px;">
            <button type="submit" class="btn btn-primary btn-sm" style="margin-left:auto;">Send Message →</button>
          </div>
        </form>`;

      document.getElementById('cc-send-form').addEventListener('submit', async (ev) => {
        ev.preventDefault();
        let txt = document.getElementById('cc-msg-txt').value.trim();
        const fInput = document.getElementById('cc-att-file');
        if (fInput && fInput.files && fInput.files[0]) {
          const fd = new FormData();
          fd.append('file', fInput.files[0]);
          const up = await EW.api('/api/dashboard/comms/attachments', { method: 'POST', body: fd });
          txt += `\n[Attachment: ${up.fileName} -> ${up.url}]`;
        }
        await EW.api(`/api/dashboard/comms/threads/${uid}`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ messageText: txt })
        });
        await loadThread(uid, label);
      });
    };

    document.getElementById('cc-role-filter')?.addEventListener('change', (e) => {
      commRoleFilter = e.target.value;
      renderCommunicationCenter();
    });
    document.querySelectorAll('.cc-pick').forEach(el => el.addEventListener('click', () => loadThread(el.dataset.uid, el.dataset.name)));
    if (activePartner) {
      loadThread(activePartner.uid, activePartner.label).catch(() => {});
    }
  }

  // ==================== 17. NOTIFICATIONS CENTER ====================
  async function renderNotificationsCenter() {
    const ov = await EW.api('/api/dashboard/overview');
    const list = ov.notifications || [];
    document.getElementById('dash-view').innerHTML = `
      <div class="dash-page-head">
        <div>
          <h2>Notifications Center</h2>
          <p class="dash-sub">Real-time alerts across applications, auditions, fundraising approvals, event managers, and vendors.</p>
        </div>
        <button type="button" id="nc-read-all-btn" class="btn btn-outline-dark btn-sm">Mark All Read</button>
      </div>
      <div class="card" style="padding:18px;">
        ${list.length ? list.map(n => `
          <div style="padding:12px; border-bottom:1px solid var(--border-light); display:flex; justify-content:space-between; align-items:center; gap:10px;">
            <div>
              <strong>${esc(n.title)}</strong> ${!n.readFlag ? '<span class="badge badge-showcase">NEW</span>' : ''}
              <div style="font-size:0.86rem; color:var(--text-muted);">${esc(n.message)}</div>
            </div>
            <small>${esc((n.createdAt || '').replace('T', ' ').slice(0, 16))}</small>
          </div>`).join('') : '<p style="color:var(--text-muted);">No notifications yet.</p>'}
      </div>`;
    document.getElementById('nc-read-all-btn')?.addEventListener('click', async () => {
      await EW.api('/api/dashboard/notifications/read-all', { method: 'POST' });
      EW.toast('All notifications marked as read');
      await renderNotificationsCenter();
    });
  }

  // ==================== 19. STUDIO SETTINGS ====================
  async function renderSettingsSection() {
    const data = await EW.api('/api/dashboard/settings');
    const c = data.company || {};
    const prefs = data.preferences || {};

    document.getElementById('dash-view').innerHTML = `
      <div class="dash-page-head">
        <div>
          <h2>Studio Settings &amp; Preferences</h2>
          <p class="dash-sub">Configure Casting Studio defaults, visibility, notifications, and account preferences.</p>
        </div>
        <button type="button" onclick="openEditProfileModal()" class="btn btn-outline-dark btn-sm">✏️ Edit Studio Profile</button>
      </div>

      <div class="card" style="padding:20px; max-width:760px;">
        <form id="studio-settings-form" style="display:grid; gap:14px;">
          <label style="display:flex; align-items:center; gap:10px; font-weight:600;">
            <input type="checkbox" name="autoNotifyApplications" ${prefs.autoNotifyApplications !== false ? 'checked' : ''}>
            Automatically notify studio on new talent applications
          </label>
          <label style="display:flex; align-items:center; gap:10px; font-weight:600;">
            <input type="checkbox" name="publicStudioProfile" ${prefs.publicStudioProfile !== false ? 'checked' : ''}>
            Display verified Casting Studio profile &amp; showreels across partner dashboards
          </label>
          <div>
            <label class="form-label">Default Artist Agreement Payment Terms</label>
            <input name="defaultPaymentTerms" class="form-control" value="${esc(prefs.defaultPaymentTerms || '50% advance, 50% on wrap')}">
          </div>
          <div>
            <label class="form-label">Audition Reminder Lead Time (Hours)</label>
            <input type="number" name="auditionReminderHours" class="form-control" value="${prefs.auditionReminderHours || 24}">
          </div>
          <div style="font-size:0.84rem; color:var(--text-muted);">
            <strong>Verified Studio Email:</strong> ${esc(c.companyEmail)} · <strong>Status:</strong> ${esc(c.accountStatus)} · <strong>Pass:</strong> ${esc(c.activePassName || 'None')}
          </div>
          <div style="display:flex; justify-content:flex-end;">
            <button type="submit" class="btn btn-primary">Save Settings</button>
          </div>
        </form>
      </div>`;

    document.getElementById('studio-settings-form')?.addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const f = ev.target;
      await EW.api('/api/dashboard/settings', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          autoNotifyApplications: f.elements.autoNotifyApplications.checked,
          publicStudioProfile: f.elements.publicStudioProfile.checked,
          defaultPaymentTerms: f.elements.defaultPaymentTerms.value.trim(),
          auditionReminderHours: Number(f.elements.auditionReminderHours.value || 24),
          defaultCurrency: 'INR'
        })
      });
      EW.toast('Studio settings updated!');
    });
  }

  window.EW_CASTING_MODULES = {
    renderEventCoordination,
    renderVendorCoordination,
    renderProductionSchedule,
    renderBudgetManagement,
    renderCommunicationCenter,
    renderNotificationsCenter,
    renderSettingsSection
  };
})();
