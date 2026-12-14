(() => {
  const appEl = document.getElementById('app');

  const store = {
    route: 'landing', // landing | login-choice | login-doctor | login-patient | doctor | patient | donors
    lang: localStorage.getItem('mb_lang') || 'en',
    largerText: localStorage.getItem('mb_large') === '1',
    session: JSON.parse(localStorage.getItem('mb_session') || 'null'),
    state: null,
    addon: null,
    donorState: null,
    selectedPatientId: 'pat-1',
    doctorSection: 'dashboard', // dashboard | alerts
    doctorTab: 'overview', // overview | orders | appointments | simple-preview
    patientTab: 'today', // today | meds | checkin | health | roadmap | visits | vault | alerts
    healthViewMode: 'simple', // simple | detailed
    donorTab: 'requests', // requests | need-blood | register | organ
    aiSummaryCache: {},
    simpleExpCache: {},
    decodedRx: null,
    decodingRx: false,
    rxText: '',
    rxImageName: '',
    rxImageBase64: null,
    rxImageMimeType: null,
    healthStatus: null,
    donorMatches: null,
    toast: null,
    modal: null,
  };

  if (store.largerText) {
    document.documentElement.classList.add('larger-text');
  }
  if (store.session?.role === 'doctor') store.route = 'doctor';
  if (store.session?.role === 'patient') store.route = 'patient';

  function t(key) {
    return window.MB_I18N.t(store.lang, key);
  }

  function showToast(msg) {
    store.toast = msg;
    render();
    setTimeout(() => {
      if (store.toast === msg) {
        store.toast = null;
        render();
      }
    }, 3600);
  }

  async function api(url, method = 'GET', body = null) {
    const opts = { method, headers: {} };
    if (body !== null) {
      opts.headers['Content-Type'] = 'application/json';
      opts.body = JSON.stringify(body);
    }
    const res = await fetch(url, opts);
    const data = await res.json();
    if (!res.ok) {
      throw new Error(data.error || 'Request failed');
    }
    return data;
  }

  async function refreshAll() {
    const [st, ad, dn, hl] = await Promise.all([
      api('/api/state'),
      api('/api/alerts/state'),
      api('/api/donors'),
      api('/api/health').catch(() => null),
    ]);
    store.state = st;
    store.addon = ad;
    store.donorState = dn;
    store.healthStatus = hl;
    if (!store.state.patients.find((p) => p.id === store.selectedPatientId) && store.state.patients.length) {
      store.selectedPatientId = store.state.patients[0].id;
    }
    render();
  }

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function speakText(text) {
    if (!('speechSynthesis' in window)) {
      showToast('Read-aloud is not supported in this browser.');
      return;
    }
    window.speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    const langMap = { en: 'en-IN', hi: 'hi-IN', kn: 'kn-IN', ta: 'ta-IN', te: 'te-IN' };
    u.lang = langMap[store.lang] || 'en-IN';
    window.speechSynthesis.speak(u);
  }

  function renderSparkline(vitals, field, color) {
    if (!vitals || vitals.length < 2) return '<span class="muted">Not enough readings</span>';
    const vals = vitals.map((v) => Number(v[field] || 0));
    const min = Math.min(...vals);
    const max = Math.max(...vals);
    const span = max - min || 1;
    const w = 220;
    const h = 48;
    const pts = vals
      .map((v, i) => {
        const x = (i / (vals.length - 1)) * (w - 16) + 8;
        const y = h - 8 - ((v - min) / span) * (h - 16);
        return `${x.toFixed(1)},${y.toFixed(1)}`;
      })
      .join(' ');
    return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" style="display:block;max-width:100%">
      <polyline fill="none" stroke="${color}" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" points="${pts}" />
    </svg>`;
  }

  function renderTopBar() {
    const langOpts = Object.entries(window.MB_I18N.labels)
      .map(([code, label]) => `<option value="${code}" ${store.lang === code ? 'selected' : ''}>${label}</option>`)
      .join('');

    return `
      <header class="topbar">
        <div class="topbar-inner">
          <div class="brand" data-nav="${store.session ? store.session.role : 'landing'}">
            <div class="brand-logo">M</div>
            <div>
              <div class="brand-title">MediBridge <span class="badge badge-teal" style="font-size:10px">Java OOP</span></div>
              <div class="brand-sub">${esc(t('tagline'))}</div>
            </div>
          </div>
          <div class="controls">
            <select id="lang-select" class="select select-inline" aria-label="Language">${langOpts}</select>
            <button id="toggle-text-btn" class="btn btn-sm ${store.largerText ? 'btn-soft' : ''}">Aa ${esc(t('largerText'))}</button>
            ${
              store.session
                ? `<button class="btn btn-sm" data-nav="donors">🩸 ${esc(t('emergencyHub'))}</button>
                   <button id="signout-btn" class="btn btn-sm">${esc(t('signOut'))}</button>`
                : `<button class="btn btn-sm" data-nav="donors">🩸 ${esc(t('emergencyHub'))}</button>
                   <button class="btn btn-sm btn-primary" data-nav="login-choice">${esc(t('getStarted'))}</button>`
            }
          </div>
        </div>
      </header>
    `;
  }

  function renderLanding() {
    const chw = store.state?.villageHealthWorker;
    return `
      <main class="container" style="padding-bottom:48px">
        <section class="hero">
          <div>
            <span class="badge badge-teal">Pure Java OOP Backend + Web UI</span>
            <h1 style="font-size:clamp(28px,4vw,42px);line-height:1.15;margin:14px 0 12px">${esc(t('tagline'))}</h1>
            <p style="font-size:16px;color:var(--muted);margin-bottom:22px">${esc(t('heroSub'))}</p>
            <div class="controls">
              <button class="btn btn-primary" data-nav="login-choice">${esc(t('getStarted'))}</button>
              <button class="btn btn-soft" data-nav="donors">🩸 ${esc(t('emergencyHub'))}</button>
            </div>
          </div>
          <div>
            <img src="/assets/images/medibridge_telehealth_hero_1796461964097.jpg" alt="MediBridge Telehealth Care" class="hero-img" />
          </div>
        </section>

        <section class="grid grid-4" style="margin-top:12px">
          <div class="card"><span class="badge badge-teal">1. Connect</span><h3>Dual Portals</h3><p class="muted">Doctor and Patient log into separate portals backed by one shared Java OOP clinical state.</p></div>
          <div class="card"><span class="badge badge-blue">2. Understand</span><h3>Plain Language + AI</h3><p class="muted">Prescription decoder & Simple Health View in English, Hindi, Kannada, Tamil, and Telugu.</p></div>
          <div class="card"><span class="badge badge-amber">3. Follow</span><h3>WhatsApp & SMS</h3><p class="muted">Consent-first reminders, quiet hours, and automatic SMS fallback when WhatsApp fails.</p></div>
          <div class="card"><span class="badge badge-red">4. Respond</span><h3>Auto-Escalation & SOS</h3><p class="muted">Threshold crossings and 2 missed doses automatically move patients to Critical Care.</p></div>
        </section>

        ${
          chw
            ? `<section class="card row" style="margin-top:20px">
                <div style="display:flex;align-items:center;gap:14px">
                  <img src="${esc(chw.photoUrl)}" alt="${esc(chw.name)}" class="avatar" />
                  <div>
                    <div style="font-weight:700">${esc(chw.name)} · <span class="badge badge-teal">${esc(chw.roleTitle)}</span></div>
                    <div class="muted">${esc(chw.villageCluster)} · ${esc(chw.phone)}</div>
                  </div>
                </div>
                <div class="muted">Assigned rural patients: ${(chw.assignedPatientIds || []).length}</div>
              </section>`
            : ''
        }
      </main>
    `;
  }

  function renderLoginChoice() {
    return `
      <main class="container" style="padding:36px 16px;max-width:860px">
        <button class="btn btn-sm" data-nav="landing">← Back Home</button>
        <h2 style="margin:18px 0 6px">Choose Your MediBridge Portal</h2>
        <p class="muted">Doctor and Patient portals are strictly separated by role.</p>
        <div class="grid grid-3" style="margin-top:18px">
          <div class="card">
            <span class="badge badge-teal">Clinician</span>
            <h3>${esc(t('doctorPortal'))}</h3>
            <p class="muted">Priority critical-care queue, AI patient summaries, prescriptions, supplies & alerts.</p>
            <button class="btn btn-primary" style="width:100%" data-nav="login-doctor">Sign in as Doctor</button>
          </div>
          <div class="card">
            <span class="badge badge-blue">Patient / Family</span>
            <h3>${esc(t('patientPortal'))}</h3>
            <p class="muted">Simple Health View, pill schedule, prescription decoder, daily check-ins, SOS & visits.</p>
            <button class="btn btn-primary" style="width:100%" data-nav="login-patient">Sign in as Patient</button>
          </div>
          <div class="card">
            <span class="badge badge-red">Community Public Hub</span>
            <h3>${esc(t('emergencyHub'))}</h3>
            <p class="muted">Find compatible blood donors nearby, register as a donor, or pledge organs (no login needed).</p>
            <button class="btn btn-danger" style="width:100%" data-nav="donors">Open Donor Hub</button>
          </div>
        </div>
      </main>
    `;
  }

  function renderAuthScreen(role) {
    const isDoc = role === 'doctor';
    return `
      <main class="container" style="padding:32px 16px;max-width:520px">
        <button class="btn btn-sm" data-nav="login-choice">← Back</button>
        <div class="card" style="margin-top:14px">
          <span class="badge ${isDoc ? 'badge-teal' : 'badge-blue'}">${isDoc ? 'Doctor Portal' : 'Patient Portal'}</span>
          <h2 style="margin:10px 0">${isDoc ? 'Doctor Sign In' : 'Patient Sign In'}</h2>
          <form id="auth-form" data-role="${role}">
            <label class="muted">Email or 10-digit Phone</label>
            <input id="auth-id" class="input" style="margin:4px 0 12px" value="${isDoc ? 'priya.nair@medibridge.org' : 'ramesh.gowda@patient.in'}" required />
            <label class="muted">Password</label>
            <input id="auth-pw" type="password" class="input" style="margin:4px 0 14px" value="${isDoc ? 'demo-doctor-123' : 'demo-patient-123'}" required />
            <button type="submit" class="btn btn-primary" style="width:100%">Sign In with Password</button>
          </form>

          ${
            !isDoc
              ? `<hr style="margin:18px 0;border:none;border-top:1px solid var(--border)">
                 <form id="otp-form">
                   <div style="font-weight:700;font-size:13px;margin-bottom:8px">Or Quick Phone OTP Login (Demo OTP: <code>1234</code>)</div>
                   <div class="row">
                     <input id="otp-phone" class="input" style="flex:1" value="+91 99001 22334" placeholder="Phone" />
                     <input id="otp-code" class="input" style="width:110px" value="1234" placeholder="OTP" />
                     <button type="submit" class="btn btn-soft">Verify OTP</button>
                   </div>
                 </form>`
              : ''
          }
          <div class="muted" style="margin-top:14px;font-size:12px">
            Demo ${isDoc ? 'Doctors: priya.nair@medibridge.org / rohan.sharma@medibridge.org (demo-doctor-123)' : 'Patients: ramesh.gowda@patient.in / aravind.k@patient.in (demo-patient-123)'}
          </div>
        </div>
      </main>
    `;
  }

  function renderDoctorPortal() {
    const doc = store.state.doctors.find((d) => d.id === store.session.userId) || store.state.doctors[0];
    const patients = [...store.state.patients].sort((a, b) => Number(b.isCritical) - Number(a.isCritical));
    const patient = patients.find((p) => p.id === store.selectedPatientId) || patients[0];
    const unackedEsc = store.state.escalations.filter((e) => !e.acknowledged);

    return `
      <main class="container" style="padding:20px 16px 48px">
        <div class="row" style="margin-bottom:14px">
          <div style="display:flex;align-items:center;gap:12px">
            <img src="${esc(doc.photoUrl)}" alt="${esc(doc.name)}" class="avatar" />
            <div>
              <h2 style="margin:0">${esc(doc.name)}</h2>
              <div class="muted">${esc(doc.specialty)} · ${esc(doc.hospital)}</div>
            </div>
          </div>
          <div class="tabs" style="margin:0">
            <button class="tab-btn ${store.doctorSection === 'dashboard' ? 'active' : ''}" data-doc-sec="dashboard">Clinical Dashboard</button>
            <button class="tab-btn ${store.doctorSection === 'alerts' ? 'active' : ''}" data-doc-sec="alerts">Alerts & Messaging (${store.addon.alertLogs.length})</button>
          </div>
        </div>

        ${
          store.doctorSection === 'alerts'
            ? renderAlertsPanel('doctor', doc.id)
            : `
          ${
            unackedEsc.length
              ? `<div class="banner-danger">
                  <strong>Active Escalations (${unackedEsc.length}):</strong>
                  ${unackedEsc
                    .map(
                      (e) => `<div class="row" style="margin-top:6px">
                        <span><strong>${esc(e.patientName)}</strong> (${esc(e.severity.toUpperCase())}) — ${esc(e.reason)}</span>
                        <button class="btn btn-sm" data-ack-esc="${esc(e.id)}">Acknowledge</button>
                      </div>`
                    )
                    .join('')}
                </div>`
              : ''
          }

          <div class="split">
            <aside class="card">
              <div class="row" style="margin-bottom:10px">
                <strong>Patients (${patients.length})</strong>
                <span class="badge badge-red">${patients.filter((p) => p.isCritical).length} Critical</span>
              </div>
              ${patients
                .map(
                  (p) => `<button class="patient-item ${p.id === patient.id ? 'active' : ''}" data-sel-pat="${esc(p.id)}">
                    <div class="row">
                      <strong>${esc(p.name)}</strong>
                      <span class="badge ${p.isCritical ? 'badge-red' : p.riskLevel === 'moderate' ? 'badge-amber' : 'badge-green'}">${esc(p.riskLevel)}</span>
                    </div>
                    <div class="muted">${p.age}y · ${esc(p.villageOrCity)}</div>
                    <div class="muted" style="font-size:12px">${esc(p.diagnosis)}</div>
                  </button>`
                )
                .join('')}
            </aside>

            <section>
              <div class="card" style="margin-bottom:14px">
                <div class="row">
                  <div>
                    <h3 style="margin:0">${esc(patient.name)} <span class="badge ${patient.isCritical ? 'badge-red' : 'badge-green'}">${esc(patient.riskLevel.toUpperCase())}</span></h3>
                    <div class="muted">${patient.age}y ${esc(patient.gender)} · ${esc(patient.villageOrCity)} · Preferred: ${esc(patient.preferredChannel.toUpperCase())}</div>
                  </div>
                  <div class="controls">
                    <button id="ai-summary-btn" class="btn btn-soft btn-sm">✨ AI Summary</button>
                    <button id="open-send-alert-btn" class="btn btn-primary btn-sm">📲 Send WhatsApp/SMS</button>
                  </div>
                </div>

                ${
                  store.aiSummaryCache[patient.id]
                    ? `<div class="banner-warn" style="margin-top:12px;background:var(--teal-soft);border-color:#99f6e4;color:var(--teal-dark)">
                        <strong>AI Clinical Summary (${esc(store.aiSummaryCache[patient.id].trendFlag)}):</strong>
                        <p style="margin:4px 0">${esc(store.aiSummaryCache[patient.id].summary)}</p>
                        <div style="font-size:12px"><strong>Risks:</strong> ${(store.aiSummaryCache[patient.id].keyRisks || []).map(esc).join(' · ')}</div>
                        <div style="font-size:12px"><strong>Next Actions:</strong> ${(store.aiSummaryCache[patient.id].nextActions || []).map(esc).join(' · ')}</div>
                      </div>`
                    : ''
                }

                <div class="tabs">
                  <button class="tab-btn ${store.doctorTab === 'overview' ? 'active' : ''}" data-doc-tab="overview">Vitals & Meds</button>
                  <button class="tab-btn ${store.doctorTab === 'simple-preview' ? 'active' : ''}" data-doc-tab="simple-preview">Simple View & Custom Ranges</button>
                  <button class="tab-btn ${store.doctorTab === 'orders' ? 'active' : ''}" data-doc-tab="orders">Prescribe & Supplies (${store.state.orders.length})</button>
                  <button class="tab-btn ${store.doctorTab === 'appointments' ? 'active' : ''}" data-doc-tab="appointments">Appointments (${store.state.appointments.length})</button>
                </div>

                ${renderDoctorPatientTab(doc, patient)}
              </div>
            </section>
          </div>`
        }
      </main>
    `;
  }

  function renderDoctorPatientTab(doc, patient) {
    if (store.doctorTab === 'simple-preview') {
      return `
        <div id="doc-simple-preview" data-pid="${esc(patient.id)}">
          <div class="row" style="margin-bottom:10px">
            <p class="muted" style="margin:0">Preview how ${esc(patient.name)} sees their health numbers, and customize target BP/Sugar thresholds.</p>
            <button id="load-simple-preview-btn" class="btn btn-sm btn-soft">Refresh Java Evaluation</button>
          </div>
          <div id="simple-preview-list">${renderSimpleParamsList(patient.id, true)}</div>
        </div>
      `;
    }

    if (store.doctorTab === 'orders') {
      return `
        <form id="order-form" class="grid grid-3" style="margin-bottom:16px">
          <select id="ord-type" class="select">
            <option value="medicine">Medicine</option>
            <option value="lab_test">Lab Test</option>
            <option value="equipment">Equipment</option>
          </select>
          <input id="ord-name" class="input" placeholder="Item name (e.g., Pulse Oximeter)" required />
          <input id="ord-inst" class="input" placeholder="Instructions for patient / ASHA" required />
          <button type="submit" class="btn btn-primary">Create Supply Order</button>
        </form>
        ${store.state.orders
          .map(
            (o) => `<div class="row" style="padding:10px 0;border-top:1px solid var(--border)">
              <div>
                <strong>${esc(o.itemName)}</strong> <span class="badge badge-slate">${esc(o.itemType)}</span>
                <div class="muted">${esc(o.instructions)} (Patient: ${esc(o.patientId)})</div>
              </div>
              <div class="controls">
                <span class="badge ${o.status === 'Delivered' ? 'badge-green' : o.status === 'Dispatched' ? 'badge-blue' : 'badge-amber'}">${esc(o.status)}</span>
                ${o.status !== 'Delivered' ? `<button class="btn btn-sm" data-adv-ord="${esc(o.id)}">Advance Status →</button>` : ''}
              </div>
            </div>`
          )
          .join('')}
      `;
    }

    if (store.doctorTab === 'appointments') {
      return store.state.appointments
        .map(
          (a) => `<div class="row" style="padding:10px 0;border-top:1px solid var(--border)">
            <div>
              <strong>${esc(a.date)} · ${esc(a.slot)}</strong> — Patient ${esc(a.patientId)} (${esc(a.channel)})
              <div class="muted">${esc(a.reason)}</div>
            </div>
            <span class="badge ${a.status === 'scheduled' ? 'badge-blue' : a.status === 'completed' ? 'badge-green' : 'badge-slate'}">${esc(a.status)}</span>
          </div>`
        )
        .join('');
    }

    // Overview
    const latest = patient.vitalsHistory[patient.vitalsHistory.length - 1];
    return `
      <div class="grid grid-3" style="margin-bottom:14px">
        <div class="card">
          <div class="muted">Latest BP</div>
          <strong style="font-size:20px">${latest ? `${latest.systolicBP}/${latest.diastolicBP} mmHg` : '—'}</strong>
          ${renderSparkline(patient.vitalsHistory, 'systolicBP', '#0f766e')}
        </div>
        <div class="card">
          <div class="muted">Blood Sugar</div>
          <strong style="font-size:20px">${latest ? `${latest.bloodSugar} mg/dL` : '—'}</strong>
          ${renderSparkline(patient.vitalsHistory, 'bloodSugar', '#d97706')}
        </div>
        <div class="card">
          <div class="muted">SpO2 & Temp</div>
          <strong style="font-size:20px">${latest ? `${latest.spo2}% · ${latest.temperatureF}°F` : '—'}</strong>
          ${renderSparkline(patient.vitalsHistory, 'spo2', '#2563eb')}
        </div>
      </div>

      <form id="doc-notes-form" style="margin-bottom:14px">
        <label class="muted">Doctor Care Notes</label>
        <div class="row" style="margin-top:4px">
          <input id="doc-notes-input" class="input" style="flex:1" value="${esc(patient.doctorNotes)}" />
          <button type="submit" class="btn btn-sm btn-primary">Save Notes</button>
        </div>
      </form>

      <div class="grid grid-2">
        <div>
          <h4>Medications & Adherence</h4>
          ${patient.medications
            .map(
              (m) => `<div style="padding:8px 0;border-top:1px solid var(--border)">
                <strong>${esc(m.name)} ${esc(m.dose)}</strong> (${esc(m.timing)} · ${esc(m.timingDetail)})
                <div class="muted">Streak: ${m.streakDays}d · Missed consecutive: ${m.missedConsecutive}</div>
              </div>`
            )
            .join('')}
        </div>
        <div>
          <h4>Recent Check-ins & Shared Records</h4>
          ${patient.checkIns
            .slice(0, 3)
            .map(
              (c) => `<div style="padding:8px 0;border-top:1px solid var(--border)">
                <span class="badge ${c.flagged ? 'badge-red' : 'badge-slate'}">${esc(c.channel)} · ${esc(c.mood)}</span>
                <div>${esc(c.symptoms)}</div>
              </div>`
            )
            .join('')}
          ${patient.records
            .filter((r) => r.sharedWithDoctor)
            .map(
              (r) => `<div style="padding:8px 0;border-top:1px solid var(--border)">
                <strong>📄 ${esc(r.title)}</strong> <span class="muted">(${esc(r.date)})</span>
                <div class="muted">${esc(r.summary)}</div>
              </div>`
            )
            .join('')}
        </div>
      </div>
    `;
  }

  function renderSimpleParamsList(patientId, allowOverride = false) {
    const cache = store.simpleExpCache[patientId];
    if (!cache || !cache.params) {
      return `<p class="muted">Loading health numbers from Java evaluator...</p>`;
    }
    return cache.params
      .map((p) => {
        const badgeClass = p.status === 'green' ? 'badge-green' : p.status === 'amber' ? 'badge-amber' : 'badge-red';
        const exp = cache.explanations?.[p.key];
        return `
          <div class="card" style="margin-bottom:12px">
            <div class="row">
              <div>
                <div style="font-weight:700">${esc(p.medicalName)}</div>
                <div class="muted">${esc(p.sourceLabel)} · Normal: ${esc(p.plainNormalRange)}</div>
              </div>
              <div style="text-align:right">
                <div style="font-size:20px;font-weight:800">${esc(p.displayValue)}</div>
                <span class="badge ${badgeClass}">${esc(p.statusLabel)}</span>
              </div>
            </div>
            <div class="scale-track"><div class="scale-marker" style="left:${p.markerPercent}%"></div></div>
            ${
              exp
                ? `<div style="margin-top:8px">
                    <div style="font-weight:600">${esc(exp.oneLiner)}</div>
                    <div class="muted" style="margin:4px 0">${esc(exp.whatItMeans)}</div>
                    <ul style="margin:4px 0 0 18px;font-size:13px">${(exp.whatToDo || []).map((w) => `<li>${esc(w)}</li>`).join('')}</ul>
                    <button class="btn btn-sm btn-soft" style="margin-top:8px" data-speak="${esc(exp.oneLiner + '. ' + exp.whatItMeans)}">🔊 Read Aloud</button>
                  </div>`
                : `<button class="btn btn-sm btn-soft" style="margin-top:8px" data-explain-param="${esc(p.key)}">Explain in Simple Words</button>`
            }
            ${
              allowOverride
                ? `<div class="row" style="margin-top:10px;padding-top:8px;border-top:1px dashed var(--border)">
                    <span class="muted">Custom Doctor Target (${esc(p.key)}):</span>
                    <button class="btn btn-sm" data-override-param="${esc(p.key)}">Set Custom Range</button>
                  </div>`
                : ''
            }
          </div>
        `;
      })
      .join('');
  }

  function renderPatientPortal() {
    const patient = store.state.patients.find((p) => p.id === store.session.userId) || store.state.patients[0];
    const latest = patient.vitalsHistory[patient.vitalsHistory.length - 1];
    const nextMed = patient.medications.find((m) => !m.takenToday) || patient.medications[0];
    const nextAppt = store.state.appointments.find((a) => a.patientId === patient.id && a.status === 'scheduled');
    const myLogs = store.addon.alertLogs.filter((l) => l.recipientId === patient.id);

    const tabs = [
      ['today', t('todayTab')],
      ['health', t('healthTab')],
      ['meds', t('medsTab')],
      ['checkin', t('checkinTab')],
      ['roadmap', t('roadmapTab')],
      ['visits', t('visitsTab')],
      ['vault', t('vaultTab')],
      ['alerts', `${t('alertsTab')} (${myLogs.length})`],
    ];

    return `
      <main class="container" style="padding:20px 16px 48px">
        <div class="card row" style="margin-bottom:12px">
          <div>
            <h2 style="margin:0">Welcome, ${esc(patient.name)}</h2>
            <div class="muted">${esc(patient.diagnosis)} · ${esc(patient.villageOrCity)}</div>
          </div>
          <button id="sos-btn" class="btn btn-danger">🚨 ${esc(t('sosBtn'))}</button>
        </div>

        <div class="tabs">
          ${tabs.map(([id, label]) => `<button class="tab-btn ${store.patientTab === id ? 'active' : ''}" data-pat-tab="${id}">${esc(label)}</button>`).join('')}
        </div>

        ${
          store.patientTab === 'today'
            ? `<div class="grid grid-3">
                <div class="card">
                  <span class="badge badge-teal">Next Medicine</span>
                  <h3>${nextMed ? `${esc(nextMed.name)} (${esc(nextMed.dose)})` : 'All caught up!'}</h3>
                  <p class="muted">${nextMed ? `${esc(nextMed.timing)} · ${esc(nextMed.timingDetail)}` : ''}</p>
                  ${
                    nextMed && !nextMed.takenToday
                      ? `<div class="controls">
                          <button class="btn btn-primary btn-sm" data-dose-taken="${esc(nextMed.id)}">✓ Mark Taken</button>
                          <button class="btn btn-sm" data-dose-missed="${esc(nextMed.id)}">Missed</button>
                        </div>`
                      : '<span class="badge badge-green">Taken Today</span>'
                  }
                </div>
                <div class="card">
                  <span class="badge badge-blue">Next Doctor Visit</span>
                  <h3>${nextAppt ? `${esc(nextAppt.date)} · ${esc(nextAppt.slot)}` : 'No upcoming visit'}</h3>
                  <p class="muted">${nextAppt ? esc(nextAppt.reason) : 'Book a follow-up in Visits tab.'}</p>
                  <button class="btn btn-soft btn-sm" data-pat-tab="visits">Manage Visits</button>
                </div>
                <div class="card">
                  <span class="badge badge-amber">Latest Readings</span>
                  <h3>${latest ? `BP ${latest.systolicBP}/${latest.diastolicBP} · Sugar ${latest.bloodSugar}` : 'No readings'}</h3>
                  <p class="muted">Doctor Notes: ${esc(patient.doctorNotes)}</p>
                  <button class="btn btn-soft btn-sm" data-pat-tab="health">Open Simple View</button>
                </div>
              </div>`
            : ''
        }

        ${
          store.patientTab === 'health'
            ? `<div class="card">
                <div class="row" style="margin-bottom:12px">
                  <div>
                    <h3 style="margin:0">My Health Numbers</h3>
                    <div class="muted">Colours are calculated safely from medical reference ranges in Java.</div>
                  </div>
                  <div class="controls">
                    <button class="btn btn-sm ${store.healthViewMode === 'simple' ? 'btn-primary' : ''}" data-hmode="simple">${esc(t('simpleView'))}</button>
                    <button class="btn btn-sm ${store.healthViewMode === 'detailed' ? 'btn-primary' : ''}" data-hmode="detailed">${esc(t('detailedView'))}</button>
                  </div>
                </div>
                ${
                  store.healthViewMode === 'simple'
                    ? renderSimpleParamsList(patient.id, false)
                    : `<table style="width:100%;border-collapse:collapse;font-size:14px">
                        <thead><tr style="text-align:left;border-bottom:2px solid var(--border)"><th>Date</th><th>BP</th><th>Sugar</th><th>SpO2</th><th>Temp</th><th>Source</th></tr></thead>
                        <tbody>
                          ${patient.vitalsHistory
                            .map(
                              (v) => `<tr style="border-bottom:1px solid var(--border)">
                                <td style="padding:8px 4px">${esc(v.timestamp.slice(0, 10))}</td>
                                <td>${v.systolicBP}/${v.diastolicBP}</td>
                                <td>${v.bloodSugar} mg/dL</td>
                                <td>${v.spo2}%</td>
                                <td>${v.temperatureF}°F</td>
                                <td>${esc(v.source)}</td>
                              </tr>`
                            )
                            .join('')}
                        </tbody>
                      </table>`
                }
              </div>`
            : ''
        }

        ${
          store.patientTab === 'meds'
            ? `<div class="grid grid-2">
                <div class="card">
                  <h3>Daily Pill Schedule</h3>
                  ${patient.medications
                    .map(
                      (m) => `<div class="row" style="padding:10px 0;border-top:1px solid var(--border)">
                        <div>
                          <strong>${esc(m.name)} (${esc(m.dose)})</strong>
                          <div class="muted">${esc(m.timing)} · ${esc(m.timingDetail)} · Streak ${m.streakDays}d</div>
                        </div>
                        <div class="controls">
                          <button class="btn btn-sm ${m.takenToday ? 'btn-primary' : ''}" data-dose-taken="${esc(m.id)}">✓ Taken</button>
                          <button class="btn btn-sm ${m.missedToday ? 'btn-danger' : ''}" data-dose-missed="${esc(m.id)}">Missed</button>
                        </div>
                      </div>`
                    )
                    .join('')}
                </div>
                <div class="card">
                  <div class="row" style="margin-bottom:8px">
                    <h3 style="margin:0">✨ Prescription Decoder (AI + Plain Language)</h3>
                    <span class="badge ${store.healthStatus?.geminiConfigured ? 'badge-green' : 'badge-amber'}">
                      ${store.healthStatus?.geminiConfigured ? 'Live Gemini Vision AI' : 'Offline Text Mode'}
                    </span>
                  </div>
                  ${
                    !store.healthStatus?.geminiConfigured
                      ? `<div class="banner-warn" style="margin-bottom:10px">Note: <code>GEMINI_API_KEY</code> is not set on this server, so handwritten prescription image OCR is disabled. Paste prescription text below or add a Gemini key on the server.</div>`
                      : ''
                  }
                  <form id="rx-decode-form">
                    <textarea id="rx-text" class="textarea" rows="3" placeholder="Paste doctor prescription note (e.g., Tab Metformin 500mg BD after meals x 30 days)">${esc(store.rxText)}</textarea>
                    <label class="muted" style="display:block;margin:8px 0 4px">Optional Prescription Image (requires Live Gemini AI)${store.rxImageName ? ` — Selected: <strong>${esc(store.rxImageName)}</strong>` : ''}</label>
                    <input id="rx-file" type="file" accept="image/*" style="margin-bottom:10px" />
                    <button type="submit" class="btn btn-primary" ${store.decodingRx ? 'disabled' : ''}>${store.decodingRx ? 'Decoding Prescription...' : 'Decode Prescription'}</button>
                  </form>
                  ${
                    store.decodedRx
                      ? `<div class="banner-warn" style="margin-top:12px;background:${store.decodedRx.fromAi === false ? '#fffbeb' : 'var(--teal-soft)'};border-color:${store.decodedRx.fromAi === false ? '#fde68a' : '#99f6e4'};color:${store.decodedRx.fromAi === false ? '#92400e' : 'var(--teal-dark)'}">
                          ${store.decodedRx.warning ? `<p style="margin:0 0 8px;font-weight:700">⚠️ ${esc(store.decodedRx.warning)}</p>` : ''}
                          ${store.decodedRx.patientIssue ? `<p style="margin:0 0 6px"><strong>Patient Issue / Diagnosis:</strong> ${esc(store.decodedRx.patientIssue)}</p>` : ''}
                          <p style="margin:0 0 8px"><strong>Plain Explanation:</strong> ${esc(store.decodedRx.plainExplanation)}</p>
                          ${
                            (store.decodedRx.medicines || []).length
                              ? `<div style="margin-bottom:8px"><strong>Prescribed Medicines:</strong>
                                  ${store.decodedRx.medicines.map((m) => `<div>• <strong>${esc(m.name)}</strong> ${esc(m.dose)} — ${esc(m.timing)} (${esc(m.timingDetail)}, ${m.durationDays || 7}d)</div>`).join('')}
                                 </div>`
                              : ''
                          }
                          ${
                            (store.decodedRx.advisedTestsAndCare || []).length
                              ? `<div style="margin-bottom:8px"><strong>Advised Tests &amp; Care:</strong>
                                  ${store.decodedRx.advisedTestsAndCare.map((a) => `<div>• ${esc(a)}</div>`).join('')}
                                 </div>`
                              : ''
                          }
                          ${
                            (store.decodedRx.precautions || []).length
                              ? `<div style="margin-bottom:8px"><strong>Precautions:</strong>
                                  ${store.decodedRx.precautions.map((pr) => `<div>• ${esc(pr)}</div>`).join('')}
                                 </div>`
                              : ''
                          }
                          <div class="controls" style="margin-top:8px">
                            ${(store.decodedRx.medicines || []).length ? `<button id="import-rx-btn" class="btn btn-sm btn-primary">+ Add to My Medicines</button>` : ''}
                            <button class="btn btn-sm btn-soft" data-speak="${esc((store.decodedRx.patientIssue ? store.decodedRx.patientIssue + '. ' : '') + store.decodedRx.plainExplanation)}">🔊 Read Aloud</button>
                          </div>
                        </div>`
                      : ''
                  }
                </div>
              </div>`
            : ''
        }

        ${
          store.patientTab === 'checkin'
            ? `<div class="card" style="max-width:640px">
                <h3>Daily Health Check-In</h3>
                <p class="muted">Crossed safety thresholds automatically alert your doctor in Critical Care.</p>
                <form id="checkin-form">
                  <div class="grid grid-2" style="margin-bottom:10px">
                    <div><label class="muted">Systolic BP (Top)</label><input id="ci-sbp" type="number" class="input" value="128" required /></div>
                    <div><label class="muted">Diastolic BP (Bottom)</label><input id="ci-dbp" type="number" class="input" value="82" required /></div>
                    <div><label class="muted">Blood Sugar (mg/dL)</label><input id="ci-sugar" type="number" class="input" value="135" required /></div>
                    <div><label class="muted">Temperature (°F)</label><input id="ci-temp" type="number" step="0.1" class="input" value="98.4" required /></div>
                  </div>
                  <label class="muted">How do you feel today?</label>
                  <select id="ci-mood" class="select" style="margin:4px 0 10px">
                    <option value="good">Good</option>
                    <option value="fair">Fair</option>
                    <option value="unwell">Unwell</option>
                  </select>
                  <label class="muted">Symptoms</label>
                  <div class="row" style="margin:4px 0 12px">
                    <input id="ci-sym" class="input" style="flex:1" placeholder="e.g., Mild headache or feeling fine" />
                    <button type="button" id="voice-sym-btn" class="btn btn-soft btn-sm">🎤 Speak</button>
                  </div>
                  <button type="submit" class="btn btn-primary">Submit Check-In</button>
                </form>
              </div>`
            : ''
        }

        ${
          store.patientTab === 'roadmap'
            ? `<div class="card">
                <div class="row" style="margin-bottom:12px">
                  <div>
                    <h3 style="margin:0">Recovery Roadmap (${patient.recoveryProgressPercent || 0}%)</h3>
                    <div class="progress-track" style="width:260px;margin-top:6px"><div class="progress-fill" style="width:${patient.recoveryProgressPercent || 0}%"></div></div>
                  </div>
                  <button id="ai-roadmap-btn" class="btn btn-soft btn-sm">✨ Regenerate AI Roadmap</button>
                </div>
                ${patient.recoveryRoadmap
                  .map(
                    (m) => `<div class="row" style="padding:10px 0;border-top:1px solid var(--border)">
                      <div>
                        <strong>${esc(m.title)}</strong> <span class="badge badge-slate">${esc(m.timeframe)}</span>
                        <div class="muted">${esc(m.description)}</div>
                      </div>
                      <button class="btn btn-sm ${m.completed ? 'btn-primary' : ''}" data-toggle-rm="${esc(m.id)}">${m.completed ? '✓ Completed' : 'Mark Done'}</button>
                    </div>`
                  )
                  .join('')}
              </div>`
            : ''
        }

        ${
          store.patientTab === 'visits'
            ? `<div class="grid grid-2">
                <div class="card">
                  <h3>Book Doctor Visit</h3>
                  <form id="book-appt-form">
                    <label class="muted">Date</label>
                    <input id="ap-date" type="date" class="input" style="margin:4px 0 10px" value="${new Date().toISOString().slice(0, 10)}" required />
                    <label class="muted">Time Slot</label>
                    <select id="ap-slot" class="select" style="margin:4px 0 10px">
                      <option>09:30 AM</option><option>11:00 AM</option><option>02:30 PM</option><option>04:00 PM</option>
                    </select>
                    <label class="muted">Channel</label>
                    <select id="ap-chan" class="select" style="margin:4px 0 10px">
                      <option value="video">Video Consult</option><option value="clinic">Clinic Visit</option><option value="chw_assisted">ASHA Assisted</option>
                    </select>
                    <label class="muted">Reason</label>
                    <input id="ap-reason" class="input" style="margin:4px 0 12px" placeholder="Follow-up consultation" required />
                    <button type="submit" class="btn btn-primary">Book Appointment</button>
                  </form>
                </div>
                <div class="card">
                  <h3>My Appointments</h3>
                  ${store.state.appointments
                    .filter((a) => a.patientId === patient.id)
                    .map(
                      (a) => `<div style="padding:10px 0;border-top:1px solid var(--border)">
                        <div class="row">
                          <strong>${esc(a.date)} · ${esc(a.slot)}</strong>
                          <span class="badge ${a.status === 'scheduled' ? 'badge-blue' : 'badge-slate'}">${esc(a.status)}</span>
                        </div>
                        <div class="muted">${esc(a.reason)} (${esc(a.channel)})</div>
                        ${
                          a.status === 'scheduled'
                            ? `<div class="controls" style="margin-top:6px">
                                <button class="btn btn-sm" data-resched-appt="${esc(a.id)}">Reschedule</button>
                                <button class="btn btn-sm btn-danger" data-cancel-appt="${esc(a.id)}">Cancel</button>
                              </div>`
                            : ''
                        }
                      </div>`
                    )
                    .join('')}
                </div>
              </div>`
            : ''
        }

        ${
          store.patientTab === 'vault'
            ? `<div class="grid grid-2">
                <div class="card">
                  <h3>Add Health Record</h3>
                  <form id="record-form">
                    <input id="rec-title" class="input" style="margin-bottom:8px" placeholder="Report title (e.g., Blood Sugar Lab)" required />
                    <select id="rec-cat" class="select" style="margin-bottom:8px">
                      <option value="reports">Lab Report</option><option value="prescriptions">Prescription</option><option value="scans">Scan / X-Ray</option>
                    </select>
                    <textarea id="rec-sum" class="textarea" rows="2" style="margin-bottom:8px" placeholder="Key values (e.g., HbA1c 7.1%, Hemoglobin 12.4 g/dL)" required></textarea>
                    <button type="submit" class="btn btn-primary">Save to Vault</button>
                  </form>
                </div>
                <div class="card">
                  <h3>My Health Vault</h3>
                  ${patient.records
                    .map(
                      (r) => `<div class="row" style="padding:10px 0;border-top:1px solid var(--border)">
                        <div>
                          <strong>${esc(r.title)}</strong> <span class="badge badge-slate">${esc(r.category)}</span>
                          <div class="muted">${esc(r.date)} · ${esc(r.summary)}</div>
                        </div>
                        <button class="btn btn-sm ${r.sharedWithDoctor ? 'btn-soft' : ''}" data-toggle-rec="${esc(r.id)}">${r.sharedWithDoctor ? 'Shared ✓' : 'Private'}</button>
                      </div>`
                    )
                    .join('') || '<p class="muted">No records yet.</p>'}
                </div>
              </div>`
            : ''
        }

        ${store.patientTab === 'alerts' ? renderAlertsPanel('patient', patient.id) : ''}
      </main>
    `;
  }

  function renderAlertsPanel(role, userId) {
    const profile = store.addon.profiles[userId];
    const settings = store.addon.settings;
    const logs = role === 'doctor' ? store.addon.alertLogs : store.addon.alertLogs.filter((l) => l.recipientId === userId);
    return `
      <div class="grid grid-2">
        <div class="card">
          <h3>Messaging Preferences & Safety Rules</h3>
          ${
            profile
              ? `<div style="margin-bottom:14px">
                  <div class="muted">Recipient: <strong>${esc(profile.name)}</strong> (${esc(profile.countryCode + profile.phoneNumber)})</div>
                  <div class="controls" style="margin-top:8px">
                    <select id="pref-channel" class="select select-inline">
                      <option value="whatsapp" ${profile.preferredChannel === 'whatsapp' ? 'selected' : ''}>WhatsApp</option>
                      <option value="sms" ${profile.preferredChannel === 'sms' ? 'selected' : ''}>SMS</option>
                      <option value="both" ${profile.preferredChannel === 'both' ? 'selected' : ''}>Both</option>
                    </select>
                    <label><input id="pref-consent" type="checkbox" ${profile.consentGiven ? 'checked' : ''} /> Alert Consent Given</label>
                    <button id="save-profile-btn" class="btn btn-sm btn-primary">Save</button>
                  </div>
                </div>`
              : ''
          }
          <div style="border-top:1px solid var(--border);padding-top:12px">
            <strong>Delivery Mode & Safeguards</strong>
            <div class="controls" style="margin-top:8px">
              <select id="msg-mode" class="select select-inline">
                <option value="demo" ${settings.mode === 'demo' ? 'selected' : ''}>Demo Preview Mode</option>
                <option value="phone" ${settings.mode === 'phone' ? 'selected' : ''}>Send From My Phone (wa.me/sms:)</option>
                <option value="provider" ${settings.mode === 'provider' ? 'selected' : ''}>Provider API Mode</option>
              </select>
              <label><input id="msg-quiet" type="checkbox" ${settings.quietHoursEnabled ? 'checked' : ''} /> Quiet Hours (10 PM–7 AM)</label>
              <label><input id="msg-fb" type="checkbox" ${settings.fallbackToSms ? 'checked' : ''} /> SMS Fallback</label>
              <button id="save-settings-btn" class="btn btn-sm btn-soft">Apply Settings</button>
            </div>
          </div>
        </div>
        <div class="card">
          <h3>Alert & Message Log</h3>
          ${
            logs
              .map(
                (l) => `<div style="padding:10px 0;border-top:1px solid var(--border)">
                  <div class="row">
                    <span class="badge ${l.isCritical ? 'badge-red' : 'badge-teal'}">${esc(l.effectiveChannel.toUpperCase())} · ${esc(l.status)}</span>
                    <span class="muted">${esc(l.language.toUpperCase())} · ${esc(l.timestamp.slice(0, 16))}</span>
                  </div>
                  <div style="margin:6px 0">${esc(l.messageBody)}</div>
                  <div class="controls">
                    ${!l.acknowledged ? `<button class="btn btn-sm" data-ack-log="${esc(l.id)}">Acknowledge</button>` : '<span class="badge badge-green">Acknowledged</span>'}
                    <button class="btn btn-sm" data-del-log="${esc(l.id)}">Clear</button>
                  </div>
                </div>`
              )
              .join('') || '<p class="muted">No alerts logged.</p>'
          }
        </div>
      </div>
    `;
  }

  function renderDonorHub() {
    const ds = store.donorState;
    return `
      <main class="container" style="padding:20px 16px 48px">
        <div class="row">
          <div>
            <button class="btn btn-sm" data-nav="${store.session ? store.session.role : 'landing'}">← Back</button>
            <h2 style="margin:10px 0 4px">🩸 Emergency Blood & Organ Donor Hub</h2>
            <div class="muted">Phone numbers remain masked until a donor confirms. Powered by Java blood compatibility & weighted distance ranking.</div>
          </div>
        </div>

        <div class="tabs">
          <button class="tab-btn ${store.donorTab === 'requests' ? 'active' : ''}" data-dtab="requests">Active Requests (${ds.requests.length})</button>
          <button class="tab-btn ${store.donorTab === 'need-blood' ? 'active' : ''}" data-dtab="need-blood">Need Blood & Find Donors</button>
          <button class="tab-btn ${store.donorTab === 'register' ? 'active' : ''}" data-dtab="register">Register Blood Donor (${ds.donors.length})</button>
          <button class="tab-btn ${store.donorTab === 'organ' ? 'active' : ''}" data-dtab="organ">Organ Donor Pledge (${ds.organPledges.length})</button>
        </div>

        ${
          store.donorTab === 'requests'
            ? `<div class="grid grid-2">
                ${ds.requests
                  .map(
                    (r) => `<div class="card">
                      <div class="row">
                        <strong>${esc(r.patientName)} — Needs ${esc(r.bloodGroupNeeded)} (${r.unitsNeeded}u)</strong>
                        <span class="badge ${r.urgency === 'critical' ? 'badge-red' : 'badge-amber'}">${esc(r.urgency)} · ${esc(r.status)}</span>
                      </div>
                      <div class="muted">${esc(r.hospitalName)}, ${esc(r.city)} (${esc(r.pinCode)})</div>
                      <p style="font-size:13px;margin:6px 0">${esc(r.note)}</p>
                      <div class="controls">
                        <button class="btn btn-sm btn-soft" data-match-req="${esc(r.bloodGroupNeeded)}|${esc(r.city)}|${esc(r.pinCode)}">Find Compatible Donors</button>
                        ${r.status !== 'Fulfilled' ? `<button class="btn btn-sm btn-primary" data-fulfill-req="${esc(r.id)}">Mark Fulfilled</button>` : ''}
                      </div>
                    </div>`
                  )
                  .join('')}
              </div>`
            : ''
        }

        ${
          store.donorTab === 'need-blood'
            ? `<div class="grid grid-2">
                <div class="card">
                  <h3>Post Emergency Blood Request</h3>
                  <form id="blood-req-form">
                    <input id="br-pat" class="input" style="margin-bottom:8px" placeholder="Patient name" required />
                    <div class="grid grid-2" style="margin-bottom:8px">
                      <select id="br-bg" class="select">
                        <option>O-</option><option>O+</option><option>A+</option><option>A-</option><option>B+</option><option>B-</option><option>AB+</option><option>AB-</option>
                      </select>
                      <select id="br-urg" class="select">
                        <option value="critical">Critical</option><option value="urgent">Urgent</option><option value="planned">Planned</option>
                      </select>
                    </div>
                    <input id="br-hosp" class="input" style="margin-bottom:8px" placeholder="Hospital name" required />
                    <div class="grid grid-2" style="margin-bottom:8px">
                      <input id="br-city" class="input" value="Bengaluru" placeholder="City" required />
                      <input id="br-pin" class="input" value="560038" placeholder="6-digit PIN" required />
                    </div>
                    <input id="br-mob" class="input" style="margin-bottom:10px" placeholder="Requester 10-digit mobile" required />
                    <button type="submit" class="btn btn-danger">Submit Request & Rank Donors</button>
                  </form>
                </div>
                <div class="card">
                  <h3>Smart Ranked Compatible Donors</h3>
                  ${
                    store.donorMatches
                      ? store.donorMatches
                          .map(
                            (m) => `<div class="row" style="padding:10px 0;border-top:1px solid var(--border)">
                              <div>
                                <strong>${esc(m.donor.firstName)} (${esc(m.donor.bloodGroup)})</strong>
                                <div class="muted">${esc(m.donor.area)}, ${esc(m.donor.city)} · ~${m.approximateDistanceKm} km · Match: ${esc(m.matchType)}</div>
                              </div>
                              <span class="badge ${m.eligibilityStatus === 'eligible' ? 'badge-green' : 'badge-amber'}">${esc(m.eligibilityStatus)}</span>
                            </div>`
                          )
                          .join('')
                      : '<p class="muted">Submit a request or click "Find Compatible Donors" on an active request.</p>'
                  }
                </div>
              </div>`
            : ''
        }

        ${
          store.donorTab === 'register'
            ? `<div class="grid grid-2">
                <div class="card">
                  <h3>Register as Blood Donor</h3>
                  <form id="donor-reg-form">
                    <input id="dr-name" class="input" style="margin-bottom:8px" placeholder="Full Name" required />
                    <div class="grid grid-3" style="margin-bottom:8px">
                      <input id="dr-age" type="number" class="input" value="28" placeholder="Age" required />
                      <select id="dr-sex" class="select"><option value="male">Male</option><option value="female">Female</option><option value="other">Other</option></select>
                      <input id="dr-wt" type="number" class="input" value="65" placeholder="Weight kg" required />
                    </div>
                    <div class="grid grid-3" style="margin-bottom:8px">
                      <select id="dr-bg" class="select"><option>O+</option><option>O-</option><option>A+</option><option>A-</option><option>B+</option><option>B-</option><option>AB+</option><option>AB-</option></select>
                      <input id="dr-city" class="input" value="Bengaluru" placeholder="City" required />
                      <input id="dr-pin" class="input" value="560038" placeholder="PIN" required />
                    </div>
                    <input id="dr-last" type="date" class="input" style="margin-bottom:10px" />
                    <button type="submit" class="btn btn-primary">Register & Check Eligibility</button>
                  </form>
                </div>
                <div class="card">
                  <h3>Registered Community Donors</h3>
                  ${ds.donors
                    .map(
                      (d) => `<div class="row" style="padding:8px 0;border-top:1px solid var(--border)">
                        <div>
                          <strong>${esc(d.firstName)} (${esc(d.bloodGroup)})</strong>
                          <div class="muted">${esc(d.area)}, ${esc(d.city)} (${esc(d.pinCode)})</div>
                        </div>
                        <button class="btn btn-sm ${d.availableNow ? 'btn-soft' : ''}" data-toggle-donor="${esc(d.id)}|${!d.availableNow}">${d.availableNow ? 'Available ✓' : 'Paused'}</button>
                      </div>`
                    )
                    .join('')}
                </div>
              </div>`
            : ''
        }

        ${
          store.donorTab === 'organ'
            ? `<div class="grid grid-2">
                <div class="card">
                  <h3>Voluntary Organ Donor Pledge</h3>
                  <form id="organ-form">
                    <input id="op-name" class="input" style="margin-bottom:8px" placeholder="Full Name" required />
                    <div class="grid grid-2" style="margin-bottom:8px">
                      <input id="op-age" type="number" class="input" value="28" placeholder="Age (18+)" required />
                      <input id="op-city" class="input" value="Bengaluru" placeholder="City" required />
                    </div>
                    <input id="op-mob" class="input" style="margin-bottom:8px" placeholder="10-digit Mobile" required />
                    <input id="op-kin" class="input" style="margin-bottom:8px" placeholder="Next of Kin Full Name" required />
                    <div class="grid grid-2" style="margin-bottom:8px">
                      <input id="op-rel" class="input" placeholder="Relationship" required />
                      <input id="op-kmob" class="input" placeholder="Next of Kin Mobile" required />
                    </div>
                    <label style="display:block;font-size:13px;margin-bottom:6px"><input id="op-fam" type="checkbox" checked /> I have informed my family</label>
                    <label style="display:block;font-size:13px;margin-bottom:10px"><input id="op-con" type="checkbox" checked /> Voluntary consent</label>
                    <button type="submit" class="btn btn-primary">Generate Pledge Card</button>
                  </form>
                </div>
                <div class="card">
                  <h3>Active Organ Pledges & Directories</h3>
                  ${ds.organPledges
                    .map(
                      (p) => `<div class="row" style="padding:10px 0;border-top:1px solid var(--border)">
                        <div>
                          <strong>${esc(p.fullName)}</strong> · <code>${esc(p.pledgeCode)}</code>
                          <div class="muted">${esc(p.city)} · ${esc(p.status)}</div>
                        </div>
                        ${p.status === 'active' ? `<button class="btn btn-sm" data-withdraw-pledge="${esc(p.id)}">Withdraw</button>` : ''}
                      </div>`
                    )
                    .join('')}
                  <div class="muted" style="margin-top:12px;font-size:12px">
                    Official links: <a href="https://notto.mohfw.gov.in/" target="_blank">NOTTO</a> ·
                    <a href="https://jeevasarthakathe.karnataka.gov.in/" target="_blank">Jeevasarthakathe</a> ·
                    <a href="https://eraktkosh.mohfw.gov.in/" target="_blank">e-RaktKosh</a>
                  </div>
                </div>
              </div>`
            : ''
        }
      </main>
    `;
  }

  function renderModal() {
    if (!store.modal) return '';
    if (store.modal.type === 'send-alert') {
      const p = store.state.patients.find((x) => x.id === store.selectedPatientId);
      return `
        <div class="modal-backdrop">
          <div class="modal">
            <div class="row"><h3>Send WhatsApp / SMS Alert to ${esc(p.name)}</h3><button id="close-modal-btn" class="btn btn-sm">✕</button></div>
            <form id="send-alert-modal-form" style="margin-top:12px">
              <label class="muted">Channel</label>
              <select id="sa-chan" class="select" style="margin:4px 0 10px">
                <option value="whatsapp">WhatsApp</option><option value="sms">SMS</option><option value="both">Both</option>
              </select>
              <label class="muted">Message</label>
              <textarea id="sa-msg" class="textarea" rows="3" style="margin:4px 0 10px" placeholder="Type alert or draft with Gemini AI..."></textarea>
              <div class="controls">
                <button type="button" id="draft-ai-alert-btn" class="btn btn-soft">✨ Draft with AI</button>
                <button type="submit" class="btn btn-primary">Send Alert</button>
              </div>
            </form>
          </div>
        </div>
      `;
    }
    return '';
  }

  async function loadHealthView(patientId) {
    const hv = await api(`/api/health-view?patientId=${encodeURIComponent(patientId)}`);
    const explanations = {};
    for (const param of hv.parameters) {
      try {
        const exp = await api('/api/ai/simple-explanation', 'POST', {
          medicalName: param.medicalName,
          displayValue: param.displayValue,
          status: param.status,
          plainNormalRange: param.plainNormalRange,
          targetLanguage: store.lang,
        });
        if (exp.oneLiner) {
          explanations[param.key] = exp;
        }
      } catch {
        // Fallback handled if needed
      }
    }
    store.simpleExpCache[patientId] = { params: hv.parameters, explanations };
    render();
  }

  function render() {
    if (!store.state || !store.addon || !store.donorState) {
      appEl.innerHTML = `<div class="container" style="padding:60px 16px;text-align:center">Loading MediBridge Java OOP Backend...</div>`;
      return;
    }

    let body = '';
    if (store.route === 'landing') body = renderLanding();
    else if (store.route === 'login-choice') body = renderLoginChoice();
    else if (store.route === 'login-doctor') body = renderAuthScreen('doctor');
    else if (store.route === 'login-patient') body = renderAuthScreen('patient');
    else if (store.route === 'doctor' && store.session?.role === 'doctor') body = renderDoctorPortal();
    else if (store.route === 'patient' && store.session?.role === 'patient') body = renderPatientPortal();
    else if (store.route === 'donors') body = renderDonorHub();
    else body = renderLanding();

    appEl.innerHTML = renderTopBar() + body + renderModal() + (store.toast ? `<div class="toast">${esc(store.toast)}</div>` : '');
    bindEvents();
  }

  function bindEvents() {
    document.querySelectorAll('[data-nav]').forEach((el) => {
      el.addEventListener('click', () => {
        store.route = el.getAttribute('data-nav');
        render();
      });
    });

    document.getElementById('lang-select')?.addEventListener('change', (e) => {
      store.lang = e.target.value;
      localStorage.setItem('mb_lang', store.lang);
      store.simpleExpCache = {};
      render();
      if (store.route === 'patient' && store.patientTab === 'health') loadHealthView(store.session.userId);
    });

    document.getElementById('toggle-text-btn')?.addEventListener('click', () => {
      store.largerText = !store.largerText;
      localStorage.setItem('mb_large', store.largerText ? '1' : '0');
      document.documentElement.classList.toggle('larger-text', store.largerText);
      render();
    });

    document.getElementById('signout-btn')?.addEventListener('click', () => {
      store.session = null;
      localStorage.removeItem('mb_session');
      store.route = 'landing';
      render();
    });

    document.getElementById('auth-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const role = e.target.getAttribute('data-role');
      try {
        const res = await api('/api/auth/login', 'POST', {
          role,
          mode: 'password',
          identifier: document.getElementById('auth-id').value,
          password: document.getElementById('auth-pw').value,
        });
        store.session = { role: res.role, userId: res.userId };
        localStorage.setItem('mb_session', JSON.stringify(store.session));
        store.route = res.role;
        await refreshAll();
        if (res.role === 'patient') loadHealthView(res.userId);
      } catch (err) {
        showToast(err.message);
      }
    });

    document.getElementById('otp-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const res = await api('/api/auth/login', 'POST', {
          role: 'patient',
          mode: 'otp',
          identifier: document.getElementById('otp-phone').value,
          otpCode: document.getElementById('otp-code').value,
        });
        store.session = { role: 'patient', userId: res.userId };
        localStorage.setItem('mb_session', JSON.stringify(store.session));
        store.route = 'patient';
        await refreshAll();
        loadHealthView(res.userId);
      } catch (err) {
        showToast(err.message);
      }
    });

    document.querySelectorAll('[data-doc-sec]').forEach((b) =>
      b.addEventListener('click', () => {
        store.doctorSection = b.getAttribute('data-doc-sec');
        render();
      })
    );

    document.querySelectorAll('[data-doc-tab]').forEach((b) =>
      b.addEventListener('click', () => {
        store.doctorTab = b.getAttribute('data-doc-tab');
        render();
        if (store.doctorTab === 'simple-preview') loadHealthView(store.selectedPatientId);
      })
    );

    document.querySelectorAll('[data-sel-pat]').forEach((b) =>
      b.addEventListener('click', () => {
        store.selectedPatientId = b.getAttribute('data-sel-pat');
        render();
        if (store.doctorTab === 'simple-preview') loadHealthView(store.selectedPatientId);
      })
    );

    document.querySelectorAll('[data-ack-esc]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/escalations/acknowledge', 'POST', { escalationId: b.getAttribute('data-ack-esc') });
        showToast('Escalation acknowledged.');
        refreshAll();
      })
    );

    document.getElementById('ai-summary-btn')?.addEventListener('click', async () => {
      const p = store.state.patients.find((x) => x.id === store.selectedPatientId);
      try {
        showToast('Generating clinical summary...');
        const res = await api('/api/ai/summarise-patient', 'POST', {
          patientName: p.name, age: p.age, diagnosis: p.diagnosis,
          chronicConditions: p.chronicConditions, vitalsHistory: p.vitalsHistory,
          medications: p.medications, checkIns: p.checkIns, records: p.records, language: store.lang,
        });
        store.aiSummaryCache[p.id] = res;
        render();
      } catch (err) {
        showToast(err.message);
      }
    });

    document.getElementById('doc-notes-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      await api('/api/patients/notes', 'POST', {
        patientId: store.selectedPatientId,
        doctorNotes: document.getElementById('doc-notes-input').value,
      });
      showToast('Care notes saved.');
      refreshAll();
    });

    document.getElementById('order-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      await api('/api/orders', 'POST', {
        patientId: store.selectedPatientId,
        doctorId: store.session.userId,
        itemType: document.getElementById('ord-type').value,
        itemName: document.getElementById('ord-name').value,
        instructions: document.getElementById('ord-inst').value,
      });
      showToast('Supply order created.');
      refreshAll();
    });

    document.querySelectorAll('[data-adv-ord]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/orders', 'POST', { action: 'advance', orderId: b.getAttribute('data-adv-ord') });
        showToast('Order status advanced.');
        refreshAll();
      })
    );

    document.getElementById('load-simple-preview-btn')?.addEventListener('click', () => loadHealthView(store.selectedPatientId));

    document.querySelectorAll('[data-override-param]').forEach((b) =>
      b.addEventListener('click', async () => {
        const key = b.getAttribute('data-override-param');
        const nMax = Number(prompt(`Enter custom normal upper limit for ${key}:`, '140'));
        if (!Number.isFinite(nMax)) return;
        await api('/api/health-view/override', 'POST', {
          patientId: store.selectedPatientId, key, normalMin: 60, normalMax: nMax, amberHighMax: nMax + 25,
        });
        showToast('Custom range saved.');
        loadHealthView(store.selectedPatientId);
      })
    );

    document.getElementById('open-send-alert-btn')?.addEventListener('click', () => {
      store.modal = { type: 'send-alert' };
      render();
    });

    document.getElementById('close-modal-btn')?.addEventListener('click', () => {
      store.modal = null;
      render();
    });

    document.getElementById('draft-ai-alert-btn')?.addEventListener('click', async () => {
      const p = store.state.patients.find((x) => x.id === store.selectedPatientId);
      const doc = store.state.doctors.find((d) => d.id === store.session.userId);
      try {
        const res = await api('/api/ai/draft-alert', 'POST', {
          patientName: p.name, doctorName: doc.name,
          reason: `Check on ${p.diagnosis} readings and medicines`,
          channel: document.getElementById('sa-chan').value, targetLanguage: store.lang,
        });
        document.getElementById('sa-msg').value = res.messageText;
      } catch (err) {
        showToast(err.message);
      }
    });

    document.getElementById('send-alert-modal-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const res = await api('/api/alerts/send', 'POST', {
        recipientId: store.selectedPatientId,
        channel: document.getElementById('sa-chan').value,
        language: store.lang,
        message: document.getElementById('sa-msg').value,
        senderId: store.session.userId,
        senderName: 'Doctor',
      });
      store.modal = null;
      if (res.whatsappUrl && store.addon.settings.mode === 'phone') {
        window.open(res.whatsappUrl, '_blank');
      }
      showToast(res.sentOrLogged ? 'Alert logged / sent!' : `Blocked: ${res.blockedReason}`);
      refreshAll();
    });

    // Patient events
    document.querySelectorAll('[data-pat-tab]').forEach((b) =>
      b.addEventListener('click', () => {
        store.patientTab = b.getAttribute('data-pat-tab');
        render();
        if (store.patientTab === 'health' && !store.simpleExpCache[store.session.userId]) {
          loadHealthView(store.session.userId);
        }
      })
    );

    document.querySelectorAll('[data-hmode]').forEach((b) =>
      b.addEventListener('click', () => {
        store.healthViewMode = b.getAttribute('data-hmode');
        render();
      })
    );

    document.querySelectorAll('[data-speak]').forEach((b) =>
      b.addEventListener('click', () => speakText(b.getAttribute('data-speak')))
    );

    document.getElementById('sos-btn')?.addEventListener('click', async () => {
      await api('/api/sos', 'POST', { patientId: store.session.userId, note: 'Patient pressed Emergency SOS button' });
      showToast('🚨 Emergency SOS triggered! Doctor alerted.');
      refreshAll();
    });

    document.querySelectorAll('[data-dose-taken]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/medications/dose', 'POST', {
          patientId: store.session.userId, medId: b.getAttribute('data-dose-taken'), action: 'taken',
        });
        showToast('Dose marked taken!');
        refreshAll();
      })
    );

    document.querySelectorAll('[data-dose-missed]').forEach((b) =>
      b.addEventListener('click', async () => {
        const res = await api('/api/medications/dose', 'POST', {
          patientId: store.session.userId, medId: b.getAttribute('data-dose-missed'), action: 'missed',
        });
        showToast(res.escalated ? '2 missed doses — Doctor alerted!' : 'Dose marked missed.');
        refreshAll();
      })
    );

    document.getElementById('rx-decode-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const textNote = document.getElementById('rx-text').value;
      store.rxText = textNote;
      const file = document.getElementById('rx-file').files?.[0];
      let imageBase64 = null;
      let imageMimeType = null;
      if (file) {
        store.rxImageName = file.name;
        imageMimeType = file.type || 'image/jpeg';
        imageBase64 = await new Promise((resolve) => {
          const r = new FileReader();
          r.onload = () => resolve(String(r.result).split(',')[1]);
          r.readAsDataURL(file);
        });
        store.rxImageBase64 = imageBase64;
        store.rxImageMimeType = imageMimeType;
      } else if (store.rxImageBase64) {
        imageBase64 = store.rxImageBase64;
        imageMimeType = store.rxImageMimeType || 'image/jpeg';
      }
      store.decodingRx = true;
      render();
      try {
        store.decodedRx = await api('/api/ai/decode-prescription', 'POST', {
          textNote, imageBase64, imageMimeType, targetLanguage: store.lang,
        });
      } catch (err) {
        showToast(err.message);
      } finally {
        store.decodingRx = false;
        render();
      }
    });

    document.getElementById('import-rx-btn')?.addEventListener('click', async () => {
      await api('/api/medications/import', 'POST', {
        patientId: store.session.userId, medicines: store.decodedRx.medicines || [],
      });
      showToast('Medicines added to your daily schedule!');
      refreshAll();
    });

    document.getElementById('voice-sym-btn')?.addEventListener('click', () => {
      const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
      if (!SR) return showToast('Voice input not supported in this browser.');
      const rec = new SR();
      rec.onresult = (ev) => {
        document.getElementById('ci-sym').value = ev.results[0][0].transcript;
      };
      rec.start();
    });

    document.getElementById('checkin-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const res = await api('/api/check-ins', 'POST', {
        patientId: store.session.userId,
        systolicBP: Number(document.getElementById('ci-sbp').value),
        diastolicBP: Number(document.getElementById('ci-dbp').value),
        bloodSugar: Number(document.getElementById('ci-sugar').value),
        temperatureF: Number(document.getElementById('ci-temp').value),
        mood: document.getElementById('ci-mood').value,
        symptoms: document.getElementById('ci-sym').value,
        channel: 'app',
      });
      store.simpleExpCache = {};
      showToast(res.escalated ? `⚠️ Escalated to Doctor: ${res.reasons.join(', ')}` : 'Daily check-in recorded!');
      refreshAll();
    });

    document.getElementById('ai-roadmap-btn')?.addEventListener('click', async () => {
      const p = store.state.patients.find((x) => x.id === store.session.userId);
      const res = await api('/api/ai/recovery-roadmap', 'POST', {
        patientName: p.name, age: p.age, diagnosis: p.diagnosis, doctorNotes: p.doctorNotes, targetLanguage: store.lang,
      });
      await api('/api/roadmap/replace', 'POST', { patientId: p.id, milestones: res.milestones });
      showToast('Recovery roadmap updated!');
      refreshAll();
    });

    document.querySelectorAll('[data-toggle-rm]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/roadmap/toggle', 'POST', {
          patientId: store.session.userId, milestoneId: b.getAttribute('data-toggle-rm'),
        });
        refreshAll();
      })
    );

    document.getElementById('book-appt-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const p = store.state.patients.find((x) => x.id === store.session.userId);
      await api('/api/appointments', 'POST', {
        action: 'book', patientId: p.id, doctorId: p.assignedDoctorId,
        date: document.getElementById('ap-date').value,
        slot: document.getElementById('ap-slot').value,
        channel: document.getElementById('ap-chan').value,
        reason: document.getElementById('ap-reason').value,
      });
      showToast('Appointment booked!');
      refreshAll();
    });

    document.querySelectorAll('[data-resched-appt]').forEach((b) =>
      b.addEventListener('click', async () => {
        const d = prompt('New Date (YYYY-MM-DD):', new Date().toISOString().slice(0, 10));
        if (!d) return;
        await api('/api/appointments', 'POST', {
          action: 'reschedule', appointmentId: b.getAttribute('data-resched-appt'), date: d, slot: '04:00 PM',
        });
        showToast('Appointment rescheduled.');
        refreshAll();
      })
    );

    document.querySelectorAll('[data-cancel-appt]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/appointments', 'POST', { action: 'cancel', appointmentId: b.getAttribute('data-cancel-appt') });
        showToast('Appointment cancelled.');
        refreshAll();
      })
    );

    document.getElementById('record-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      await api('/api/records', 'POST', {
        patientId: store.session.userId,
        title: document.getElementById('rec-title').value,
        category: document.getElementById('rec-cat').value,
        summary: document.getElementById('rec-sum').value,
        sharedWithDoctor: true,
      });
      store.simpleExpCache = {};
      showToast('Record added to vault.');
      refreshAll();
    });

    document.querySelectorAll('[data-toggle-rec]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/records/toggle-share', 'POST', {
          patientId: store.session.userId, recordId: b.getAttribute('data-toggle-rec'),
        });
        refreshAll();
      })
    );

    // Alerts panel
    document.getElementById('save-profile-btn')?.addEventListener('click', async () => {
      await api('/api/alerts/profile', 'POST', {
        userId: store.session.userId,
        preferredChannel: document.getElementById('pref-channel').value,
        consentGiven: document.getElementById('pref-consent').checked,
        preferredLanguage: store.lang,
      });
      showToast('Messaging profile updated.');
      refreshAll();
    });

    document.getElementById('save-settings-btn')?.addEventListener('click', async () => {
      await api('/api/alerts/settings', 'POST', {
        mode: document.getElementById('msg-mode').value,
        quietHoursEnabled: document.getElementById('msg-quiet').checked,
        fallbackToSms: document.getElementById('msg-fb').checked,
      });
      showToast('Messaging settings saved.');
      refreshAll();
    });

    document.querySelectorAll('[data-ack-log]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/alerts/acknowledge', 'POST', { logId: b.getAttribute('data-ack-log') });
        refreshAll();
      })
    );

    document.querySelectorAll('[data-del-log]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/alerts/clear', 'POST', { logId: b.getAttribute('data-del-log') });
        refreshAll();
      })
    );

    // Donor Hub events
    document.querySelectorAll('[data-dtab]').forEach((b) =>
      b.addEventListener('click', () => {
        store.donorTab = b.getAttribute('data-dtab');
        render();
      })
    );

    document.querySelectorAll('[data-match-req]').forEach((b) =>
      b.addEventListener('click', async () => {
        const [bg, city, pin] = b.getAttribute('data-match-req').split('|');
        const res = await api(`/api/requests/match?bloodGroup=${encodeURIComponent(bg)}&city=${encodeURIComponent(city)}&pinCode=${encodeURIComponent(pin)}`);
        store.donorMatches = res.matches;
        store.donorTab = 'need-blood';
        render();
      })
    );

    document.querySelectorAll('[data-fulfill-req]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/requests/fulfill', 'POST', { requestId: b.getAttribute('data-fulfill-req') });
        showToast('Blood request marked fulfilled!');
        refreshAll();
      })
    );

    document.getElementById('blood-req-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const bg = document.getElementById('br-bg').value;
        const city = document.getElementById('br-city').value;
        const pin = document.getElementById('br-pin').value;
        await api('/api/requests', 'POST', {
          patientName: document.getElementById('br-pat').value,
          bloodGroupNeeded: bg,
          urgency: document.getElementById('br-urg').value,
          hospitalName: document.getElementById('br-hosp').value,
          city, pinCode: pin,
          requesterMobile: document.getElementById('br-mob').value,
        });
        const matchRes = await api(`/api/requests/match?bloodGroup=${encodeURIComponent(bg)}&city=${encodeURIComponent(city)}&pinCode=${encodeURIComponent(pin)}`);
        store.donorMatches = matchRes.matches;
        showToast('Request posted & compatible donors ranked!');
        refreshAll();
      } catch (err) {
        showToast(err.message);
      }
    });

    document.getElementById('donor-reg-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const res = await api('/api/donors', 'POST', {
        fullName: document.getElementById('dr-name').value,
        age: Number(document.getElementById('dr-age').value),
        sex: document.getElementById('dr-sex').value,
        weightKg: Number(document.getElementById('dr-wt').value),
        bloodGroup: document.getElementById('dr-bg').value,
        city: document.getElementById('dr-city').value,
        pinCode: document.getElementById('dr-pin').value,
        lastDonationDate: document.getElementById('dr-last').value || null,
      });
      showToast(`Donor registered! Eligibility: ${res.eligibilityStatus}`);
      refreshAll();
    });

    document.querySelectorAll('[data-toggle-donor]').forEach((b) =>
      b.addEventListener('click', async () => {
        const [donorId, avail] = b.getAttribute('data-toggle-donor').split('|');
        await api('/api/donors/toggle-availability', 'POST', { donorId, availableNow: avail === 'true' });
        refreshAll();
      })
    );

    document.getElementById('organ-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const res = await api('/api/organ-pledges', 'POST', {
          fullName: document.getElementById('op-name').value,
          age: Number(document.getElementById('op-age').value),
          city: document.getElementById('op-city').value,
          mobile: document.getElementById('op-mob').value,
          nextOfKinName: document.getElementById('op-kin').value,
          nextOfKinRelationship: document.getElementById('op-rel').value,
          nextOfKinMobile: document.getElementById('op-kmob').value,
          familyInformedConfirmed: document.getElementById('op-fam').checked,
          consentChecked: document.getElementById('op-con').checked,
          typedSignature: document.getElementById('op-name').value,
          allSuitableOrgans: true,
          organs: ['kidneys', 'liver', 'corneas', 'heart'],
        });
        showToast(`Organ pledge registered! Code: ${res.pledge.pledgeCode}`);
        refreshAll();
      } catch (err) {
        showToast(err.message);
      }
    });

    document.querySelectorAll('[data-withdraw-pledge]').forEach((b) =>
      b.addEventListener('click', async () => {
        await api('/api/organ-pledges/withdraw', 'POST', { pledgeId: b.getAttribute('data-withdraw-pledge') });
        showToast('Organ pledge withdrawn.');
        refreshAll();
      })
    );
  }

  refreshAll().then(() => {
    if (store.route === 'patient' && store.patientTab === 'health' && store.session?.userId) {
      loadHealthView(store.session.userId);
    }
  });
})();
