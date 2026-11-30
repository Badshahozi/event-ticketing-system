'use strict';
/* Event Ticketing - frontend. Talks to the REST API with fetch and a Bearer token.
   No inline scripts or styles (strict CSP). Everything from the server is escaped with esc() before it is shown. */
const $ = id => document.getElementById(id);
const view = $('view');
let current = 'dashboard';
let me = null;          // { username, role }
let token = null;
let openEventId = null; // the event whose seat map is shown
let selected = new Set();
let tickTimer = null;

try { token = sessionStorage.getItem('token'); } catch (e) { /* storage not available */ }

const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const when = t => t ? t.replace('T', ' ').slice(0, 16).replace(/Z$/, '') + ' UTC' : '';
const money = c => (c / 100).toFixed(2);
const isAdmin = () => me && me.role === 'ADMIN';
const isStaff = () => me && (me.role === 'ADMIN' || me.role === 'STAFF');

const ICONS = {
  grid: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
  cal: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/>',
  cart: '<path d="M3 4h2l2.4 11h10.4l2-8H6"/><circle cx="9" cy="19" r="1.4"/><circle cx="17" cy="19" r="1.4"/>',
  ticket: '<path d="M3 7h18v3a2 2 0 0 0 0 4v3H3v-3a2 2 0 0 0 0-4z"/><path d="M14 7v10" stroke-dasharray="2 2"/>',
  door: '<path d="M6 21V4h9v17M3 21h18"/><circle cx="12" cy="13" r=".8"/><path d="M15 6l4 1v14"/>',
  tag: '<path d="M3 12V4h8l10 10-8 8z"/><circle cx="7.5" cy="8.5" r="1.2"/>',
  bell: '<path d="M6 17V11a6 6 0 0 1 12 0v6l2 2H4z"/><path d="M10 21a2 2 0 0 0 4 0"/>',
  key: '<circle cx="8" cy="15" r="4"/><path d="M11 12l9-9M16 7l3 3M14 9l2 2"/>',
  lock: '<rect x="5" y="11" width="14" height="9" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>'
};
const icon = n => `<svg viewBox="0 0 24 24" aria-hidden="true">${ICONS[n] || ''}</svg>`;
document.querySelectorAll('[data-icon]').forEach(el => { el.innerHTML = icon(el.dataset.icon); });

/* ---------- API ---------- */
async function api(method, path, body) {
  const headers = { 'Content-Type': 'application/json' };
  if (token) headers.Authorization = 'Bearer ' + token;
  const res = await fetch('/api' + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  let data = {};
  try { data = await res.json(); } catch (e) { /* empty body */ }
  if (res.status === 401 && path !== '/login') { signOutLocally(); throw new Error('Please sign in again'); }
  if (!res.ok) throw new Error(data.error || ('Request failed (' + res.status + ')'));
  return data;
}

let toastTimer;
function toast(msg, bad) {
  const t = $('toast');
  t.textContent = msg;
  t.className = 'show' + (bad ? ' bad' : '');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { t.className = ''; }, 3600);
}

async function run(fn, okMsg) {
  try { const r = await fn(); if (okMsg) toast(okMsg); await show(current); return r; }
  catch (e) { toast(e.message, true); return null; }
}

/* ---------- modal and dialogs ---------- */
const modal = $('modal');
function openModal(title, bodyHtml, footHtml) {
  $('modal-body').innerHTML = `<div class="modal-head"><h2>${title}</h2><button type="button" class="small" data-action="close-modal" aria-label="Close">&times;</button></div>${bodyHtml}${footHtml || ''}`;
  if (!modal.open) modal.showModal();
}
const closeModal = () => { if (modal.open) modal.close(); };
modal.addEventListener('click', e => { if (e.target === modal) closeModal(); });

function dialog(title, bodyHtml, okLabel, okClass = 'primary') {
  return new Promise(resolve => {
    let answer = null;
    openModal(title, `<form id="f-dialog"><div class="modal-body">${bodyHtml}</div>
      <div class="modal-foot"><button type="button" data-action="close-modal">Cancel</button>
      <button class="${okClass}">${okLabel}</button></div></form>`);
    $('f-dialog').addEventListener('submit', e => { e.preventDefault(); answer = Object.fromEntries(new FormData(e.target).entries()); closeModal(); });
    modal.addEventListener('close', () => resolve(answer), { once: true });
    const first = $('f-dialog').querySelector('input'); if (first) first.focus();
  });
}
const confirmBox = async (title, textHtml, okLabel, okClass = 'danger') =>
  (await dialog(title, `<p>${textHtml}</p>`, okLabel, okClass)) !== null;

/* ---------- small builders ---------- */
const table = (heads, rows) => rows.length
  ? `<div class="table-wrap"><table><thead><tr>${heads.map(h => `<th>${h}</th>`).join('')}</tr></thead><tbody>${rows.join('')}</tbody></table></div>`
  : '<div class="empty">Nothing here yet.</div>';
const btn = (label, action, id, extra = '', cls = '') =>
  `<button type="button" class="small ${cls}" data-action="${action}" data-id="${esc(id)}" ${extra}>${label}</button>`;
const field = (label, name, v, attrs = '') => `<label>${label}<input name="${name}" value="${esc(v)}" ${attrs}></label>`;
const locked = msg => `<div class="locked">${icon('lock').replace('<svg', '<svg width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8"')} ${msg}</div>`;
const badge = s => `<span class="badge ${esc(s)}">${esc(s.replace('_', ' '))}</span>`;
const stateOf = e => e.cancelled ? 'cancelled' : e.onSale ? 'on sale' : 'not on sale';

/* ---------- pages ---------- */
const TITLES = { dashboard: 'Dashboard', events: 'Events', event: 'Choose your seats', bookings: 'My bookings', tickets: 'My tickets',
  gate: 'Gate check-in', promos: 'Promo codes', accounts: 'Accounts', audit: 'Activity log' };
const SUBTITLES = {
  dashboard: 'A quick look at what is happening.',
  events: 'Pick an event, then pick your seats.',
  event: 'Click free seats, then hold them for ten minutes.',
  bookings: 'Held seats must be paid before the timer ends.',
  tickets: 'Show the ticket code at the entrance. Each code works once.',
  gate: 'Check a ticket in when a guest arrives.',
  promos: 'Discount codes customers can use at checkout.',
  accounts: 'Approve staff and organiser requests.',
  audit: 'The most recent actions, newest first.'
};
const greeting = () => { const h = new Date().getHours(); return h < 12 ? 'Good morning' : h < 18 ? 'Good afternoon' : 'Good evening'; };
const ROLE_NOTE = {
  ADMIN: 'You can create events and promo codes, see reports and manage accounts.',
  STAFF: 'You can check tickets in at the gate and look at the seat maps.',
  CUSTOMER: 'You can browse events, pick seats, pay and keep your e-tickets here.'
};

const views = {
  async dashboard() {
    const s = await api('GET', '/summary');
    let n = 0;
    const stat = (v, label, ic) => `<div class="stat c${++n}"><span class="ico">${icon(ic)}</span><b>${esc(v)}</b><span>${label}</span></div>`;
    const cards = me.role === 'CUSTOMER'
      ? stat(s.upcomingEvents, 'Upcoming events', 'cal') + stat(s.myBookings, 'Active bookings', 'cart') + stat(s.myTickets, 'Valid tickets', 'ticket')
      : stat(s.upcomingEvents, 'Upcoming events', 'cal') + stat(s.seatsSold + ' / ' + s.seatsTotal, 'Seats sold', 'ticket') + stat(s.seatsHeld, 'Seats on hold', 'cart')
        + stat(s.paidBookings, 'Paid bookings', 'tag') + (isAdmin() ? stat(money(s.revenueCents), 'Revenue', 'grid') : '');
    return `<section class="hero"><div><span class="eyebrow">${greeting()}</span><h2>Welcome, ${esc(me.username)}</h2>
        <p>${ROLE_NOTE[me.role] || ''}</p><div class="row-actions left">${btn('Browse events', 'goto', 'events', '', 'light')}</div></div></section>
      <div class="cards">${cards}</div>`;
  },

  async events() {
    const list = await api('GET', '/events');
    const cards = list.map(e => `<div class="card event-card ${e.cancelled ? 'cancelled' : ''}">
        <span class="eyebrow">${esc(e.venue)}</span><h3>${esc(e.name)}</h3>
        <span class="meta">${when(e.startsAt)}</span>
        <span class="price">from ${money(e.basePriceCents)}</span>
        <span class="meta">${e.available} of ${e.totalSeats} seats free &middot; ${badge(stateOf(e).replace(' ', '_'))}</span>
        <div class="row-actions left">${btn('See seats', 'open-event', e.id, '', 'primary')}</div></div>`);
    const add = isAdmin() ? `<div class="toolbar"><div class="left"></div><div class="right"><button class="primary" type="button" data-action="add-event">+ New event</button></div></div>` : '';
    return `${add}${cards.length ? `<div class="event-grid">${cards.join('')}</div>` : '<div class="card"><div class="empty">No events yet.</div></div>'}`;
  },

  async event() {
    const e = await api('GET', '/events/' + openEventId);
    const section = n => n.type === 'seat' ? seatButton(n) : n.children.every(c => c.type === 'seat')
      ? `<div class="seat-row"><span class="row-label">${esc(n.name.replace('Row ', ''))}</span>${n.children.map(seatButton).join('')}</div>`
      : `<div class="section"><h4>${esc(n.name)}</h4><div class="seat-rows">${n.children.map(section).join('')}</div></div>`;
    const sel = [...selected];
    const seatIndex = {};
    (function walk(n) { if (n.type === 'seat') seatIndex[n.id] = n; else n.children.forEach(walk); })(e.seatMap);
    const picked = sel.filter(id => seatIndex[id] && seatIndex[id].status === 'AVAILABLE').map(id => seatIndex[id]);
    selected = new Set(picked.map(s => s.id));
    const total = picked.reduce((a, s) => a + s.priceCents, 0);
    const canBuy = e.onSale && me.role === 'CUSTOMER';
    const basket = canBuy
      ? `<div class="card basket"><h3>Your seats</h3>
          ${picked.length ? picked.map(s => `<div class="line"><span>${esc(s.name)} <small class="muted">${esc(s.category.toLowerCase())}</small></span><b>${money(s.priceCents)}</b></div>`).join('') : '<p class="muted">Click free seats on the map.</p>'}
          <div class="line total"><span>Total</span><span>${money(total)}</span></div>
          <button class="primary wide" type="button" data-action="hold-seats" ${picked.length ? '' : 'disabled'}>Hold ${picked.length || ''} seat${picked.length === 1 ? '' : 's'}</button>
          <form id="f-best" class="inline-form"><label>Or let us choose the best seats<input name="count" type="number" min="1" max="${e.maxSeatsPerOrder}" value="2" required></label><button class="small">Best available</button></form>
          <p class="hint">Up to ${e.maxSeatsPerOrder} seats per order. Held seats are kept for 10 minutes.</p></div>`
      : `<div class="card basket"><h3>${esc(e.name)}</h3>${me.role === 'CUSTOMER' ? `<p class="muted">Tickets for this event are not on sale (${stateOf(e)}).</p>` : '<p class="muted">Staff and organisers can look at the map but do not book seats.</p>'}</div>`;
    const tools = isAdmin() ? `<div class="row-actions left">${btn('Report CSV', 'report', e.id, 'data-format="csv"')}${btn('Report text', 'report', e.id, 'data-format="text"')}${btn('Report HTML', 'report', e.id, 'data-format="html"')}
        ${!e.cancelled ? btn('Cancel event', 'cancel-event', e.id, '', 'danger') : ''}</div>` : '';
    return `<div class="toolbar"><div class="left"><button type="button" data-action="goto" data-id="events">&larr; All events</button></div></div>
      <div class="card"><span class="eyebrow">${esc(e.venue)}</span><h3>${esc(e.name)} ${badge(stateOf(e).replace(' ', '_'))}</h3>
        <p>${esc(e.description)}</p><p class="muted">${when(e.startsAt)} &middot; sales close ${when(e.saleClosesAt)} &middot; ${e.available} free, ${e.held} held, ${e.sold} sold</p>${tools}</div>
      <div class="event-layout"><div class="card"><div class="stage">Stage</div><div class="seatmap">${section(e.seatMap)}</div>
        <div class="legend"><span><i></i>Standard</span><span><i class="vip"></i>VIP</span><span><i class="acc"></i>Accessible</span>
        <span><i class="sel"></i>Selected</span><span><i class="held"></i>Held</span><span><i class="sold"></i>Sold</span></div></div>${basket}</div>`;
  },

  async bookings() {
    const list = await api('GET', '/bookings');
    const rows = list.slice().reverse().map(b => `<tr><td class="mono">${esc(b.id)}</td><td><b>${esc(b.eventName)}</b></td>
      <td>${b.seats.map(s => `<span class="chip">${esc(s.name)}</span>`).join('')}</td>
      <td>${money(b.totalCents)}${b.promoCode ? ` <small class="muted">(${esc(b.promoCode)})</small>` : ''}</td>
      <td>${badge(b.state)}${b.state === 'HELD' ? ` <span class="countdown" data-expires="${esc(b.holdExpiresAt)}"></span>` : ''}</td>
      <td><div class="row-actions">${b.state === 'HELD' ? btn('Pay', 'open-booking', b.id, '', 'primary') : btn('View', 'open-booking', b.id)}
        ${b.state === 'HELD' || b.state === 'PAID' ? btn('Cancel', 'cancel-booking', b.id, '', 'danger') : ''}</div></td></tr>`);
    return `<div class="card">${table(['Booking', 'Event', 'Seats', 'Total', 'Status', ''], rows)}</div>`;
  },

  async tickets() {
    const list = await api('GET', '/tickets');
    const cards = list.map(t => `<div class="ticket ${t.status === 'USED' ? 'used' : t.status === 'VOIDED' ? 'voided' : ''}">
      <span class="eyebrow">${esc(t.eventName)}</span><b>Seat ${esc(t.seatName)}</b>
      <span class="code">${esc(t.code)}</span><span>${badge(t.status)}</span></div>`);
    return cards.length ? `<div class="ticket-grid">${cards.join('')}</div>` : '<div class="card"><div class="empty">You have no tickets yet. Book seats and pay to get e-tickets.</div></div>';
  },

  async gate() {
    if (!isStaff()) return locked('Only gate staff and organisers can check tickets in.');
    return `<div class="card gate"><h3>Check in a ticket</h3><form id="f-gate" class="inline-form">
      <label>Ticket code<input name="code" placeholder="TKT-XXXXXXXXXX" required maxlength="40" autocomplete="off"></label>
      <button class="primary" type="submit">Check in</button></form><div id="gate-result" class="gate-result" role="status">Enter the code printed on the e-ticket.</div></div>`;
  },

  async promos() {
    if (!isAdmin()) return locked('Only an organiser (administrator) can manage promo codes.');
    const [list, kinds, events] = await Promise.all([api('GET', '/promos'), api('GET', '/promo-kinds'), api('GET', '/events')]);
    const explain = { PERCENT: 'percent off the order', FIXED: 'cents off the order', BUY_N_GET_ONE: 'every Nth seat is free' };
    const rows = list.map(p => `<tr><td><b class="mono">${esc(p.code)}</b></td><td>${esc(p.kind)}</td><td>${p.value}</td>
      <td>${p.eventId ? esc(p.eventId) : 'all events'}</td><td>${p.usedCount}${p.maxUses ? ' / ' + p.maxUses : ''}</td></tr>`);
    return `<div class="card"><h3>New promo code</h3><form class="inline-form" id="f-promo">
        <label>Code<input name="code" required maxlength="20" placeholder="SPRING15"></label>
        <label>Kind<select name="kind">${kinds.slice().sort((a, b) => (b === 'PERCENT') - (a === 'PERCENT')).map(k => `<option value="${esc(k)}">${esc(k)} - ${esc(explain[k] || '')}</option>`).join('')}</select></label>
        <label>Value<input name="value" type="number" min="1" required value="10"></label>
        <label>Max uses (0 = unlimited)<input name="maxUses" type="number" min="0" value="0"></label>
        <label>Only for event<select name="eventId"><option value="">All events</option>${events.map(e => `<option value="${esc(e.id)}">${esc(e.name)}</option>`).join('')}</select></label>
        <button class="primary">Create code</button></form></div>
      <div class="card">${table(['Code', 'Kind', 'Value', 'Applies to', 'Used'], rows)}</div>`;
  },

  async accounts() {
    if (!isAdmin()) return locked('Only an organiser (administrator) can manage accounts.');
    const list = await api('GET', '/accounts');
    updatePending(list);
    const rows = list.map(a => `<tr><td><b>${esc(a.username)}</b></td><td><span class="role-pill">${esc(a.role)}</span></td>
      <td><span class="badge ${a.status === 'ACTIVE' ? 'good' : a.status === 'PENDING' ? 'warn' : 'bad'}">${esc(a.status)}</span></td><td>${when(a.createdAt)}</td>
      <td><div class="row-actions">${a.status === 'PENDING' ? btn('Approve', 'approve', a.username, '', 'primary') + btn('Reject', 'reject', a.username, '', 'danger') : ''}
        ${a.username !== 'admin' && a.status === 'ACTIVE' ? btn('Reset password', 'reset-password', a.username) : ''}</div></td></tr>`);
    return `<div class="card">${table(['Username', 'Role', 'Status', 'Created', ''], rows)}</div>`;
  },

  async audit() {
    if (!isAdmin()) return locked('Only an organiser (administrator) can read the activity log.');
    const list = await api('GET', '/audit');
    return `<div class="card">${list.length ? `<div class="activity">${list.map(e => `<div><span class="tag">${esc(e.type.replace(/_/g, ' '))}</span><span>${esc(e.detail || '')} <small class="muted">${esc(e.customer || '')} &middot; ${when(e.at)}</small></span></div>`).join('')}</div>`
      : '<div class="empty">No activity yet.</div>'}</div>`;
  }
};

function updatePending(list) {
  const n = list.filter(a => a.status === 'PENDING').length;
  $('pending-count').textContent = n;
  $('pending-count').hidden = n === 0;
}

async function show(name) {
  current = name;
  $('page-title').textContent = TITLES[name];
  $('page-sub').textContent = SUBTITLES[name] || '';
  document.querySelectorAll('#nav button').forEach(b => b.classList.toggle('active', b.dataset.view === (name === 'event' ? 'events' : name)));
  try { view.innerHTML = await views[name](); }
  catch (e) { if (me) view.innerHTML = '<div class="card">Could not load data: ' + esc(e.message) + '</div>'; }
  tick();
}

/* seats */
function seatButton(s) {
  const free = s.status === 'AVAILABLE';
  const label = s.name.replace(/^[A-Za-z]+/, '') || s.name;
  return `<button type="button" class="seat cat-${esc(s.category)} st-${esc(s.status)} ${selected.has(s.id) ? 'sel' : ''}" data-action="toggle-seat" data-id="${esc(s.id)}"
    title="${esc(s.name)} - ${esc(s.category.toLowerCase())} - ${money(s.priceCents)}" aria-label="Seat ${esc(s.name)}, ${esc(s.status.toLowerCase())}" ${free ? '' : 'disabled'}>${esc(label)}</button>`;
}

/* countdown for held bookings: updates text only, no inline styles */
function tick() {
  clearInterval(tickTimer);
  const update = () => {
    let expired = false;
    document.querySelectorAll('[data-expires]').forEach(el => {
      const left = Math.floor((new Date(el.dataset.expires) - Date.now()) / 1000);
      if (left <= 0) { el.textContent = 'expired'; el.classList.add('late'); expired = true; return; }
      el.textContent = Math.floor(left / 60) + ':' + String(left % 60).padStart(2, '0');
      el.classList.toggle('late', left < 60);
    });
    if (expired) { clearInterval(tickTimer); setTimeout(() => { if (me && (current === 'bookings' || !modal.open)) show(current); }, 1200); }
  };
  if (document.querySelector('[data-expires]')) { update(); tickTimer = setInterval(update, 1000); }
}

/* ---------- booking window ---------- */
async function bookingWindow(id) {
  const b = await api('GET', '/bookings/' + id);
  const seats = b.seats.map(s => `<div class="line"><span>${esc(s.name)}</span><b>${money(s.priceCents)}</b></div>`).join('');
  const held = b.state === 'HELD';
  const promo = held ? `<form id="f-promo-apply" class="inline-form" data-id="${esc(b.id)}"><label>Promo code<input name="code" maxlength="20" placeholder="WELCOME10"></label><button class="small">Apply</button></form>` : '';
  const pay = held ? `<form id="f-pay" data-id="${esc(b.id)}"><label>Test card
      <select name="cardToken"><option value="tok_visa">Visa ending 4242 (approved)</option><option value="tok_declined">Card that is declined</option><option value="tok_broke">Card without funds</option><option value="tok_error">Gateway error</option></select></label>
      <p class="hint">This is a practice shop: no real card is used.</p><div class="form-error" id="pay-error" role="alert"></div>
      <div class="modal-foot"><button type="button" class="danger" data-action="cancel-booking" data-id="${esc(b.id)}">Release seats</button><button class="primary">Pay ${money(b.totalCents)}</button></div></form>` : '';
  openModal('Booking ' + esc(b.id), `<div class="modal-body"><p><b>${esc(b.eventName)}</b> ${badge(b.state)} ${held ? '<span class="countdown" data-expires="' + esc(b.holdExpiresAt) + '"></span>' : ''}</p>
    <div class="basket">${seats}
    ${b.discountCents ? `<div class="line"><span>Discount ${esc(b.promoCode || '')}</span><b>-${money(b.discountCents)}</b></div>` : ''}
    <div class="line total"><span>Total</span><span>${money(b.totalCents)}</span></div></div>${promo}</div>${pay}`,
    held ? '' : '<div class="modal-foot"><button class="primary" data-action="close-modal">Close</button></div>');
  tick();
}

/* ---------- actions ---------- */
const actions = {
  'close-modal': closeModal,
  goto: d => { selected.clear(); show(d.id); },
  'open-event': d => { openEventId = d.id; selected.clear(); show('event'); },
  'toggle-seat': d => { if (selected.has(d.id)) selected.delete(d.id); else selected.add(d.id); show('event'); },
  'hold-seats': async () => {
    try {
      const b = await api('POST', '/bookings', { eventId: openEventId, seatIds: [...selected] });
      selected.clear();
      await show('event');
      await bookingWindow(b.id);
    } catch (e) { toast(e.message, true); await show('event'); }
  },
  'open-booking': d => bookingWindow(d.id).catch(e => toast(e.message, true)),
  'cancel-booking': async d => {
    if (!(await confirmBox('Cancel booking', 'Cancel booking <b>' + esc(d.id) + '</b>? Held seats are released; paid bookings are refunded and the tickets stop working.', 'Cancel booking'))) return;
    run(() => api('POST', '/bookings/' + d.id + '/cancel'), 'Booking cancelled');
  },
  'add-event': async () => {
    const layouts = await api('GET', '/layouts');
    const a = await dialog('New event', `<div class="grid2">${field('Name', 'name', '', 'required maxlength="80"')}${field('Venue name', 'venue', '', 'required maxlength="80"')}
      <label class="span2">Description<input name="description" maxlength="300"></label>
      <label>Starts (UTC)<input name="startsAt" type="datetime-local" required></label>
      <label>Sales close (empty = at start)<input name="saleClosesAt" type="datetime-local"></label>
      ${field('Base price (cents)', 'basePriceCents', '2500', 'type="number" min="0" required')}
      <label>Seat layout<select name="layout">${layouts.map(l => `<option>${esc(l)}</option>`).join('')}</select></label>
      ${field('Max seats per order', 'maxSeatsPerOrder', '6', 'type="number" min="1" max="20" required')}</div>`, 'Create event');
    if (!a) return;
    a.basePriceCents = Number(a.basePriceCents); a.maxSeatsPerOrder = Number(a.maxSeatsPerOrder);
    if (!a.saleClosesAt) delete a.saleClosesAt;
    run(() => api('POST', '/events', a), 'Event created');
  },
  'cancel-event': async d => {
    if (await confirmBox('Cancel event', 'Cancel <b>this event</b>? Every booking is cancelled and refunded, and every ticket is voided.', 'Cancel event'))
      run(() => api('POST', '/events/' + d.id + '/cancel'), 'Event cancelled');
  },
  report: async d => {
    try {
      const r = await api('GET', '/events/' + d.id + '/report/' + d.format);
      window.lastReport = r;
      openModal('Sales report', `<div class="modal-body"><pre class="report-view" id="report-text"></pre></div>
        <div class="modal-foot"><button type="button" data-action="download-report">Download ${esc(r.filename)}</button><button class="primary" data-action="close-modal">Close</button></div>`);
      $('report-text').textContent = r.content;   // shown as plain text, never as HTML
    } catch (e) { toast(e.message, true); }
  },
  'download-report': () => {
    const r = window.lastReport; if (!r) return;
    const a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob([r.content], { type: r.contentType }));
    a.download = r.filename; document.body.appendChild(a); a.click(); a.remove();
  },
  approve: d => run(() => api('POST', '/accounts/' + encodeURIComponent(d.id) + '/approve'), 'Account approved'),
  reject: d => run(() => api('POST', '/accounts/' + encodeURIComponent(d.id) + '/reject'), 'Account rejected'),
  'reset-password': async d => {
    if (!(await confirmBox('Reset password', 'Reset the password of <b>' + esc(d.id) + '</b>? A temporary password is shown once.', 'Reset', 'primary'))) return;
    try {
      const r = await api('POST', '/accounts/' + encodeURIComponent(d.id) + '/reset-password');
      openModal('Temporary password', `<div class="modal-body"><p>Give this to <b>${esc(r.username)}</b>. It is shown only once.</p><p><code class="temp-password">${esc(r.temporaryPassword)}</code></p></div>
        <div class="modal-foot"><button class="primary" data-action="close-modal">Done</button></div>`);
    } catch (e) { toast(e.message, true); }
  },
  'change-password': () => openModal('Change password', `<form id="f-password"><div class="modal-body">
    ${field('Current password', 'oldPassword', '', 'type="password" required autocomplete="current-password"')}
    ${field('New password (8 characters or more)', 'newPassword', '', 'type="password" required minlength="8" maxlength="128" autocomplete="new-password"')}
    ${field('Repeat the new password', 'confirmPassword', '', 'type="password" required minlength="8" maxlength="128" autocomplete="new-password"')}
    </div><div class="modal-foot"><span class="form-error" id="password-error"></span>
      <button type="button" data-action="close-modal">Cancel</button><button class="primary">Change password</button></div></form>`),
  'show-signin': () => authTab('signin'),
  'show-signup': () => authTab('signup')
};

document.addEventListener('click', e => {
  const b = e.target.closest('[data-action]');
  if (b && actions[b.dataset.action]) actions[b.dataset.action](b.dataset);
});

const form = f => Object.fromEntries(new FormData(f).entries());
document.addEventListener('submit', async e => {
  e.preventDefault();
  const f = e.target;
  const fid = f.getAttribute('id');
  try {
    if (fid === 'login-form') await login(f);
    else if (fid === 'signup-form') await signUp(f);
    else if (fid === 'f-best') {
      const b = await api('POST', '/bookings', { eventId: openEventId, count: Number(form(f).count) });
      selected.clear(); await show('event'); await bookingWindow(b.id);
    } else if (fid === 'f-promo-apply') {
      await api('POST', '/bookings/' + f.dataset.id + '/promo', { code: form(f).code });
      toast('Promo code applied'); await bookingWindow(f.dataset.id);
    } else if (fid === 'f-pay') {
      try {
        const b = await api('POST', '/bookings/' + f.dataset.id + '/pay', { cardToken: form(f).cardToken });
        closeModal(); toast('Payment accepted. Your e-tickets are ready.'); await show(current === 'event' ? 'tickets' : current);
        return b;
      } catch (err) { $('pay-error').textContent = err.message; }
    } else if (fid === 'f-promo') {
      const d = form(f);
      run(() => api('POST', '/promos', { code: d.code, kind: d.kind, value: Number(d.value), maxUses: Number(d.maxUses), eventId: d.eventId || null }), 'Promo code created');
    } else if (fid === 'f-gate') {
      const out = $('gate-result');
      try {
        const t = await api('POST', '/tickets/' + encodeURIComponent(form(f).code.trim()) + '/check-in');
        out.className = 'gate-result ok'; out.textContent = 'Welcome! ' + t.eventName + ', seat ' + t.seatName + ' (' + t.owner + ').'; f.reset();
      } catch (err) { out.className = 'gate-result bad'; out.textContent = err.message; }
    } else if (fid === 'f-password') {
      const data = form(f);
      if (data.newPassword !== data.confirmPassword) { $('password-error').textContent = 'The two new passwords do not match'; return; }
      try {
        await api('POST', '/me/password', { oldPassword: data.oldPassword, newPassword: data.newPassword });
        closeModal(); toast('Password changed. Your other sessions were signed out.');
      } catch (err) { $('password-error').textContent = err.message; }
    }
  } catch (err) { toast(err.message, true); }
});

$('nav').addEventListener('click', e => {
  const b = e.target.closest('button');
  if (b && b.dataset.view) { selected.clear(); show(b.dataset.view); }
});

/* ---------- sign in / out ---------- */
function showApp() {
  $('login-screen').hidden = true;
  $('app').hidden = false;
  $('who-name').textContent = me.username;
  $('who-role').textContent = me.role;
  $('who-avatar').textContent = me.username[0].toUpperCase();
  const customer = me.role === 'CUSTOMER';
  $('nav-bookings').hidden = !customer;
  $('nav-tickets').hidden = !customer;
  $('nav-gate').hidden = !isStaff();
  $('nav-promos').hidden = !isAdmin();
  $('nav-accounts').hidden = !isAdmin();
  $('nav-audit').hidden = !isAdmin();
  if (isAdmin()) api('GET', '/accounts').then(updatePending).catch(() => {});
  if (['bookings', 'tickets'].includes(current) && !customer) current = 'dashboard';
  if (['gate'].includes(current) && !isStaff()) current = 'dashboard';
  if (['promos', 'accounts', 'audit'].includes(current) && !isAdmin()) current = 'dashboard';
  if (current === 'event') current = 'events';
  $('today').textContent = new Date().toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
  show(current);
}

function signOutLocally() {
  token = null; me = null; selected.clear(); openEventId = null; current = 'dashboard';
  clearInterval(tickTimer);
  try { sessionStorage.removeItem('token'); } catch (e) { /* ignore */ }
  closeModal();
  view.innerHTML = '';   // never leave the previous user's data in the page
  $('modal-body').innerHTML = '';
  $('app').hidden = true;
  $('login-screen').hidden = false;
  authTab('signin');
}

function authTab(which) {
  const up = which === 'signup';
  $('login-form').hidden = up;
  $('signup-form').hidden = !up;
  $('tab-signin').classList.toggle('active', !up);
  $('tab-signup').classList.toggle('active', up);
  $('login-error').textContent = '';
  $('signup-error').textContent = '';
  $('signup-ok').textContent = '';
}

$('signup-role').addEventListener('change', e => {
  $('signup-hint').textContent = e.target.value === 'CUSTOMER'
    ? 'Customer accounts are ready immediately.'
    : 'Staff and organiser accounts must be approved by the administrator before you can sign in.';
});

async function signUp(f) {
  $('signup-error').textContent = '';
  $('signup-ok').textContent = '';
  const data = form(f);
  if (data.password !== data.confirm) { $('signup-error').textContent = 'The two passwords are not the same'; return; }
  delete data.confirm;
  $('signup-btn').disabled = true;
  try {
    const r = await api('POST', '/signup', data);
    f.reset();
    if (r.status === 'ACTIVE') { authTab('signin'); $('login-user').value = r.username; toast(r.message); }
    else $('signup-ok').textContent = r.message;
  } catch (err) { $('signup-error').textContent = err.message; }
  $('signup-btn').disabled = false;
}

async function login(f) {
  $('login-error').textContent = '';
  $('login-btn').disabled = true;
  try {
    const r = await api('POST', '/login', form(f));
    token = r.token; me = { username: r.username, role: r.role };
    try { sessionStorage.setItem('token', token); } catch (e) { /* ignore */ }
    f.reset();
    showApp();
  } catch (err) { $('login-error').textContent = err.message; }
  $('login-btn').disabled = false;
}

$('logout').addEventListener('click', async () => {
  try { await api('POST', '/logout'); } catch (e) { /* already signed out */ }
  signOutLocally();
});

(async function start() {
  if (token) {
    try { const r = await api('GET', '/me'); me = { username: r.username, role: r.role }; showApp(); return; }
    catch (e) { /* token expired */ }
  }
  signOutLocally();
})();
