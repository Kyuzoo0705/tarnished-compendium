/* Tarnished Compendium — application logic (vanilla JS, no dependencies) */
(function () {
  'use strict';

  const DATA = window.ER_DATA;
  if (!DATA) return;

  const { bosses, tabs, regions, meta } = DATA;
  const masters = DATA.masters || [];
  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  const STORAGE_KEY = 'er-boss-compendium-v1';
  const DEATH_KEY = 'er-boss-compendium-deaths-v1';
  const TITLE_KEY = 'er-boss-compendium-titles-v1';
  const OTHER_DEATH = 'other';
  const TITLES = [
    { pct: 0, name: 'Tarnished' },
    { pct: 10, name: 'A Tarnished Rising' },
    { pct: 25, name: 'Blood on the Grace' },
    { pct: 50, name: 'The Lands Between Tremble' },
    { pct: 75, name: 'The Elden Throne Awaits' },
    { pct: 100, name: 'Elden Lord' }
  ];
  const titleNeed = (pct, total) => pct === 0 ? 0 : Math.ceil((total * pct) / 100);
  const titleIndex = (killed, total) => {
    let idx = 0;
    TITLES.forEach((t, i) => { if (killed >= titleNeed(t.pct, total)) idx = i; });
    return idx;
  };
  const ROMAN = ['0', 'I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X', 'XI', 'XII', 'XIII', 'XIV', 'XV'];
  const TAB_SHORT = {
    1: 'Limgrave', 2: 'Liurnia', 3: 'Caelid', 4: 'Altus & Gelmir', 5: 'Leyndell',
    6: 'Mountaintops', 7: 'Farum Azula', 8: 'Siofra & Nokron', 9: 'Ainsel & Rot',
    10: 'Deeproot', 11: 'Gravesite & Ensis', 12: 'Rauh', 13: 'Scadu Altus',
    14: 'Cerulean Coast', 15: 'Abyss & Peak'
  };

  const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const norm = (s) => String(s).normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
  const pad3 = (n) => String(n).padStart(3, '0');
  const fmt = (n) => Number(n).toLocaleString('en-US');
  const tabUrl = (id) => `assets/maps/tabs/tab-${String(id).padStart(2, '0')}.webp`;

  /* ---------------------------------------------------------------- indexes */
  const bossById = new Map(bosses.map((b) => [b.id, b]));
  const tabById = new Map(tabs.map((t) => [t.id, t]));
  const regionById = new Map(regions.map((r) => [r.id, r]));
  const regionIndex = new Map(regions.map((r, i) => [r.id, i]));
  const tabBosses = new Map(tabs.map((t) => [t.id, bosses.filter((b) => b.tab === t.id)]));
  const masterById = new Map(masters.map((m) => [m.id, m]));
  const masterBosses = new Map(masters.map((m) => [m.id, bosses.filter((b) => b.master === m.id)]));
  const REALM_BLURB = {
    M00: 'Every corner of the Lands Between on one canvas — from Limgrave to the Mountaintops in a single view.',
    M01: 'The starry caverns and buried cities beneath the surface — Siofra, Ainsel, Nokron, Nokstella, Deeproot and Mohgwyn.',
    M10: 'All of the Realm of Shadow in one view — from Gravesite Plain and Belurat to Enir-Ilim and the Jagged Peak.'
  };
  bosses.forEach((b) => {
    b._hay = norm([b.name, b.location, regionById.get(b.region).name, b.type, b.tags.join(' '), b.master === 'M10' ? 'dlc shadow of the erdtree' : 'base game', 'boss ' + b.n].join(' | '));
  });

  /* ---------------------------------------------------------------- storage */
  const storage = {
    ok: true,
    read() {
      try {
        const raw = localStorage.getItem(STORAGE_KEY);
        const arr = raw ? JSON.parse(raw) : [];
        return Array.isArray(arr) ? arr : [];
      } catch (e) { this.ok = false; return []; }
    },
    write(ids) {
      try { localStorage.setItem(STORAGE_KEY, JSON.stringify(ids)); return true; }
      catch (e) { this.ok = false; return false; }
    }
  };
  const titleStorage = {
    read() {
      try {
        const raw = localStorage.getItem(TITLE_KEY);
        const n = raw === null ? null : Number(raw);
        return Number.isInteger(n) && n >= 0 && n < TITLES.length ? n : null;
      } catch (e) { storage.ok = false; return null; }
    },
    write(idx) {
      try { localStorage.setItem(TITLE_KEY, String(idx)); }
      catch (e) { storage.ok = false; }
    }
  };
  let announcedTitle = titleStorage.read();
  const deathStorage = {
    read() {
      try {
        const raw = localStorage.getItem(DEATH_KEY);
        const obj = raw ? JSON.parse(raw) : {};
        const out = {};
        if (obj && typeof obj === 'object' && !Array.isArray(obj)) {
          Object.keys(obj).forEach((id) => {
            const n = Math.floor(Number(obj[id]));
            if ((id === OTHER_DEATH || bossById.has(id)) && n > 0) out[id] = n;
          });
        }
        return out;
      } catch (e) { storage.ok = false; return {}; }
    },
    write(deaths) {
      try { localStorage.setItem(DEATH_KEY, JSON.stringify(deaths)); return true; }
      catch (e) { storage.ok = false; return false; }
    }
  };
  let warnedNoStorage = false;
  function warnNoStorage() {
    if (warnedNoStorage) return;
    warnedNoStorage = true;
    toast('This browser is blocking local storage — your slain marks and death counts will last for this session only.', 'warn');
  }

  const state = {
    killed: new Set(),
    deaths: {},
    mode: 'all', diff: 0, area: 0, sort: 'progression', query: '',
    page: 1, perPage: 24,
    tab: 1, whole: false, master: 'M00', selected: null
  };
  const PER_PAGE_OPTIONS = [12, 24, 48, 96];

  storage.read().forEach((id) => { if (bossById.has(id)) state.killed.add(id); });
  state.deaths = deathStorage.read();

  /* ---------------------------------------------------------------- elements */
  const listEl = $('#boss-list');
  const emptyEl = $('#empty-state');
  const resultLine = $('#result-line');
  const clearBtn = $('#clear-filters');
  const pagerEls = [$('#pager'), $('#pager-bottom')].filter(Boolean);
  const pagePrevEls = [$('#page-prev'), $('#page-prev-bottom')].filter(Boolean);
  const pageNextEls = [$('#page-next'), $('#page-next-bottom')].filter(Boolean);
  const pageNumsEls = [$('#page-nums'), $('#page-nums-bottom')].filter(Boolean);
  const perPageSelect = $('#perpage-select');
  const chipsEl = $('#mode-chips');
  const searchWrap = $('.search');
  const searchInput = $('#search-input');
  const searchClear = $('#search-clear');
  const filtersEl = $('#filters');
  const mapRowsEl = $('#map-rows');
  const tabsEl = $('#map-tabs');
  const realmBar = $('#realm-bar');
  const realmBtns = $('#realm-btns');
  const atlasEl = $('#atlas');
  const atlasHead = $('.atlas-head');
  const mapCard = $('.map-card');
  const viewport = $('#map-viewport');
  const layer = $('#map-layer');
  const mapImg = $('#map-img');
  const loadingEl = $('#map-loading');
  const hintEl = $('#map-hint');
  const markersEl = $('#markers');
  const pinCard = $('#pin-card');
  const modal = $('#modal');
  const modalBody = $('#modal-body');
  const modalPanel = $('.modal-panel', modal);
  const exportModal = $('#export-modal');
  const exportPanel = $('.export-panel', exportModal);
  const deathModal = $('#death-modal');
  const deathPanel = $('.death-panel', deathModal);
  const deathList = $('#death-list');
  const deathSearch = $('#death-search');
  const deathClear = $('#death-clear');
  const deathOther = $('#death-other');
  const logDeathBtn = $('#log-death-btn');
  const slainBanner = $('#slain-banner');
  const slainBannerKicker = $('#slain-banner-kicker');
  const slainBannerName = $('#slain-banner-name');
  const slainBannerReward = $('#slain-banner-reward');

  mapCard.id = 'map-panel';
  mapCard.setAttribute('role', 'tabpanel');

  const numState = new WeakMap();
  function setNum(el, value, animate) {
    const prev = numState.has(el) ? numState.get(el) : null;
    numState.set(el, value);
    if (!animate || prev === null || prev === value || reduceMotion.matches) { el.textContent = fmt(value); return; }
    const my = (el._tok = (el._tok || 0) + 1);
    const t0 = performance.now(), dur = 520;
    const tick = (now) => {
      if (el._tok !== my) return;
      const t = Math.min(1, (now - t0) / dur), e = 1 - Math.pow(1 - t, 3);
      el.textContent = fmt(Math.round(prev + (value - prev) * e));
      if (t < 1) requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  }
  function setPct(value) {
    const el = $('#stat-pct');
    const prev = numState.has(el) ? numState.get(el) : null;
    numState.set(el, value);
    if (prev === null || prev === value || reduceMotion.matches) { el.textContent = value + '%'; return; }
    const my = (el._tok = (el._tok || 0) + 1);
    const t0 = performance.now(), dur = 560;
    const tick = (now) => {
      if (el._tok !== my) return;
      const t = Math.min(1, (now - t0) / dur), e = 1 - Math.pow(1 - t, 3);
      el.textContent = Math.round(prev + (value - prev) * e) + '%';
      if (t < 1) requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  }
  function bump(sel) {
    const cell = $(sel);
    if (!cell) return;
    cell.classList.remove('is-bumped');
    void cell.offsetWidth;
    cell.classList.add('is-bumped');
  }

  /* ---------------------------------------------------------------- toasts */
  const toastBox = $('#toasts');
  function toast(msg, kind, iconId) {
    const el = document.createElement('div');
    el.className = 'toast' + (kind === 'warn' ? ' toast--warn' : '') + (iconId ? ' toast--icon' : '');
    el.setAttribute('role', 'status');
    if (iconId) {
      const use = document.createElementNS('http://www.w3.org/2000/svg', 'use');
      const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
      svg.setAttribute('class', 'toast-ic');
      svg.setAttribute('aria-hidden', 'true');
      use.setAttribute('href', '#' + iconId);
      svg.appendChild(use);
      const span = document.createElement('span');
      span.textContent = msg;
      el.append(svg, span);
    } else {
      el.textContent = msg;
    }
    toastBox.appendChild(el);
    while (toastBox.children.length > 3) toastBox.firstElementChild.remove();
    setTimeout(() => {
      el.classList.add('is-leaving');
      const done = () => el.remove();
      el.addEventListener('animationend', done, { once: true });
      setTimeout(done, 500);
    }, 3200);
  }

  /* ================================================================ STATS */
  const RING_C = 2 * Math.PI * 82;
  const ringFill = $('#ring-fill');
  ringFill.style.strokeDasharray = RING_C.toFixed(2);

  function renderStats(animate) {
    const total = bosses.length;
    const killed = state.killed.size;
    const left = total - killed;
    const pct = total ? Math.floor((killed / total) * 100 + 1e-9) : 0;
    let mainK = 0, miniK = 0, dlcK = 0, mainLeft = 0, miniLeft = 0;
    let runes = 0, runeCount = 0;
    bosses.forEach((b) => {
      const k = state.killed.has(b.id);
      if (b.rank === 'main') { if (k) mainK++; else mainLeft++; } else if (k) miniK++;
      if (k) {
        if (b.rank !== 'main') miniLeft++;
        if (b.master === 'M10') dlcK++;
        if (b.runes) { runes += b.runes; runeCount++; }
      }
    });

    setNum($('#stat-total'), total, false);
    setNum($('#stat-mains'), meta.mains, false);
    setNum($('#stat-minis'), meta.minis, false);
    setNum($('#stat-dlc'), meta.dlc, false);
    setNum($('#stat-killed'), killed, animate);
    setNum($('#stat-left'), left, animate);
    setPct(pct);
    $('#stat-killed-main').textContent = mainK;
    $('#stat-killed-mini').textContent = miniK;
    $('#stat-dlc-killed').textContent = dlcK;

    const leftSub = $('#stat-left-sub');
    if (killed === 0) leftSub.textContent = 'The hunt has not yet begun';
    else if (left === 0) leftSub.textContent = 'The hunt is complete — every foe has fallen';
    else if (mainLeft > 0) leftSub.textContent = mainLeft + ' main boss' + (mainLeft === 1 ? '' : 'es') + ' still stand';
    else leftSub.textContent = miniLeft + ' lesser foe' + (miniLeft === 1 ? '' : 's') + ' still stand';

    ringFill.style.strokeDashoffset = String(RING_C * (1 - (total ? killed / total : 0)));
    ringFill.classList.toggle('is-zero', killed === 0);
    ringFill.classList.toggle('is-full', killed === total && total > 0);

    const idx = titleIndex(killed, total);
    const cur = TITLES[idx], next = TITLES[idx + 1];
    $('#hunt-title-name').textContent = cur.name;
    const nextLabel = $('#hunt-title-next-label');
    const nextProgress = $('#hunt-title-next-progress');
    const barFill = $('#hunt-title-bar-fill');
    if (next) {
      const curNeed = titleNeed(cur.pct, total), nextNeed = titleNeed(next.pct, total);
      nextLabel.textContent = 'Next title: ' + next.name;
      nextProgress.textContent = `${killed} / ${nextNeed} bosses`;
      barFill.style.width = Math.max(0, Math.min(100, ((killed - curNeed) / (nextNeed - curNeed)) * 100)) + '%';
    } else {
      nextLabel.textContent = 'All titles earned';
      nextProgress.textContent = `${killed} / ${total} bosses`;
      barFill.style.width = '100%';
    }

    setNum($('#stat-runes'), runes, animate);
    $('#stat-runes-count').textContent = runeCount;

    if (animate) { bump('#stat-killed'); bump('#stat-left'); }
  }

  function maybeAnnounceTitle() {
    const idx = titleIndex(state.killed.size, bosses.length);
    if (announcedTitle === null) {
      announcedTitle = idx;
      titleStorage.write(idx);
      return;
    }
    if (idx > announcedTitle) {
      announcedTitle = idx;
      titleStorage.write(idx);
      toast(`Title unlocked — ${TITLES[idx].name}`, null, 'i-skull');
    }
  }

  /* ================================================================ LIST */
  const DMG_ICON = {
    physical: 'i-dmg-physical', slash: 'i-dmg-slash', pierce: 'i-dmg-pierce', strike: 'i-dmg-strike',
    magic: 'i-dmg-magic', fire: 'i-dmg-fire', lightning: 'i-dmg-lightning', holy: 'i-dmg-holy',
    bleed: 'i-dmg-bleed', frostbite: 'i-dmg-frostbite', poison: 'i-dmg-poison', 'scarlet rot': 'i-dmg-scarlet-rot',
    sleep: 'i-dmg-sleep', madness: 'i-dmg-madness', death: 'i-skull'
  };
  const dmgIcon = (v) => DMG_ICON[String(v).toLowerCase()] || 'i-dmg-physical';

  function pipsHtml(diff) {
    let h = `<span class="pips" role="img" aria-label="Difficulty ${diff} of 5" title="Difficulty ${diff} of 5">`;
    for (let i = 1; i <= 5; i++) {
      const on = i <= diff;
      h += `<svg class="pip-ic${on ? ' is-on' : ''}${on && diff >= 4 ? ' pip-ic--high' : ''}" aria-hidden="true"><use href="#i-skull"/></svg>`;
    }
    return h + '</span>';
  }

  function cardHtml(b) {
    const killed = state.killed.has(b.id);
    const reg = regionById.get(b.region);
    return `<article class="boss-card${killed ? ' is-killed' : ''}" data-id="${b.id}" data-rank="${b.rank}">
      <button type="button" class="boss-check" role="checkbox" aria-checked="${killed}" aria-label="Mark ${esc(b.name)} as slain" data-act="toggle"><svg aria-hidden="true"><use href="#i-check"/></svg></button>
      <span class="boss-num" aria-hidden="true">${pad3(b.n)}</span>
      <div class="boss-main">
        <button type="button" class="boss-open" data-act="open" aria-haspopup="dialog">
          <span class="boss-name">${esc(b.name)}<span class="boss-stamp" aria-hidden="true">Slain</span></span>
        </button>
        <p class="boss-meta"><span class="boss-type">${esc(b.type)}</span>${b.master === 'M10' ? '<span class="badge badge--dlc">DLC</span>' : ''}<i class="boss-dot" aria-hidden="true"></i><span class="boss-loc">${esc(b.location)}</span><i class="boss-dot" aria-hidden="true"></i><span>${esc(reg.name)}</span></p>
      </div>
      <div class="boss-side">${state.deaths[b.id] ? deathChipHtml(b.id, state.deaths[b.id]) : ''}${pipsHtml(b.diff)}<button type="button" class="boss-map-btn" data-act="map" aria-label="Show ${esc(b.name)} on the area map" title="Show on map"><svg aria-hidden="true"><use href="#i-pin"/></svg></button></div>
    </article>`;
  }

  function isFiltered() {
    return state.mode !== 'all' || state.diff !== 0 || state.area !== 0 || state.query.trim() !== '';
  }

  function filtered() {
    const tokens = state.query.trim() ? norm(state.query.trim()).split(/\s+/).filter(Boolean) : [];
    const list = bosses.filter((b) => {
      if (state.mode === 'main' && b.rank !== 'main') return false;
      if (state.mode === 'mini' && b.rank !== 'mini') return false;
      if (state.mode === 'checked' && !state.killed.has(b.id)) return false;
      if (state.mode === 'unchecked' && state.killed.has(b.id)) return false;
      if (state.diff && b.diff !== state.diff) return false;
      if (state.area && b.tab !== state.area) return false;
      if (tokens.length) { for (const t of tokens) if (!b._hay.includes(t)) return false; }
      return true;
    });
    switch (state.sort) {
      case 'diff-desc': list.sort((a, b) => b.diff - a.diff || a.order - b.order); break;
      case 'diff-asc': list.sort((a, b) => a.diff - b.diff || a.order - b.order); break;
      case 'region': list.sort((a, b) => regionIndex.get(a.region) - regionIndex.get(b.region) || a.order - b.order); break;
      case 'name': list.sort((a, b) => a.name.localeCompare(b.name, 'en', { sensitivity: 'base' }) || a.order - b.order); break;
      default: list.sort((a, b) => a.order - b.order);
    }
    return list;
  }

  function captureList() {
    const map = new Map();
    $$('.boss-card', listEl).forEach((el) => {
      map.set(el.dataset.id, { rect: el.getBoundingClientRect(), html: el.outerHTML });
    });
    return map;
  }

  let currentList = [];

  function updateChips() {
    const k = state.killed.size, total = bosses.length;
    const counts = { all: total, main: meta.mains, mini: meta.minis, checked: k, unchecked: total - k };
    $$('.chip', chipsEl).forEach((ch) => {
      const on = state.mode === ch.dataset.mode;
      ch.classList.toggle('is-active', on);
      ch.setAttribute('aria-pressed', on ? 'true' : 'false');
      const c = $('.chip-count', ch);
      if (c) c.textContent = counts[ch.dataset.mode];
    });
  }

  function pageTokens(current, pages) {
    const set = new Set([1, pages]);
    for (let i = current - 1; i <= current + 1; i++) if (i >= 1 && i <= pages) set.add(i);
    if (current <= 3) for (let i = 2; i <= 4; i++) if (i < pages) set.add(i);
    if (current >= pages - 2) for (let i = pages - 3; i < pages; i++) if (i > 1) set.add(i);
    const sorted = [...set].filter((p) => p >= 1 && p <= pages).sort((a, b) => a - b);
    const out = [];
    sorted.forEach((p, i) => {
      if (i > 0 && p - sorted[i - 1] > 1) out.push('gap');
      out.push(p);
    });
    return out;
  }

  function renderPager(pages) {
    const show = currentList.length > 0 && pages > 1;
    pagerEls.forEach((el) => { el.hidden = !show; });
    pagePrevEls.forEach((el) => { el.disabled = state.page <= 1; });
    pageNextEls.forEach((el) => { el.disabled = state.page >= pages; });
    if (!show) { pageNumsEls.forEach((el) => { el.innerHTML = ''; }); return; }
    const pagerHtml = pageTokens(state.page, pages).map((t) =>
      t === 'gap'
        ? '<span class="pager-gap" aria-hidden="true">&hellip;</span>'
        : `<button type="button" class="pager-num${t === state.page ? ' is-active' : ''}" data-page="${t}" aria-label="Page ${t} of ${pages}"${t === state.page ? ' aria-current="page"' : ''}>${t}</button>`
    ).join('');
    pageNumsEls.forEach((el) => { el.innerHTML = pagerHtml; });
  }

  function scrollToLedgerTop() {
    const sec = $('#ledger-sec');
    if (!sec) return;
    const dock = $('#toolbar-dock');
    const sticky = dock && getComputedStyle(dock).position === 'sticky';
    const offset = (sticky ? dock.offsetHeight : 0) + 14;
    const top = Math.max(0, window.scrollY + sec.getBoundingClientRect().top - offset);
    try { window.scrollTo({ top, behavior: reduceMotion.matches ? 'auto' : 'smooth' }); }
    catch (e) { window.scrollTo(0, top); }
  }

  function goToPage(page, source) {
    const pages = Math.max(1, Math.ceil(currentList.length / state.perPage));
    const next = Math.min(pages, Math.max(1, page));
    if (next === state.page) return false;
    state.page = next;
    renderList(new Map());
    if (source === 'num') {
      const active = pageNumsEls[0] && pageNumsEls[0].querySelector('.pager-num[aria-current="page"]');
      if (active) active.focus({ preventScroll: true });
    } else if (source === 'prev' || source === 'next') {
      const target = source === 'prev'
        ? (pagePrevEls.find((el) => !el.disabled) || pagePrevEls[0])
        : (pageNextEls.find((el) => !el.disabled) || pageNextEls[0]);
      if (target) target.focus({ preventScroll: true });
    }
    scrollToLedgerTop();
    return true;
  }

  function renderList(prev) {
    currentList = filtered();
    const total = currentList.length;
    const pages = Math.max(1, Math.ceil(total / state.perPage));
    if (state.page > pages) state.page = pages;
    if (state.page < 1) state.page = 1;
    const start = (state.page - 1) * state.perPage;
    const visible = currentList.slice(start, start + state.perPage);
    listEl.innerHTML = visible.map(cardHtml).join('');
    const empty = total === 0;
    emptyEl.hidden = !empty;
    listEl.hidden = empty;

    if (empty) {
      resultLine.innerHTML = 'Showing <b>0</b> of ' + bosses.length + ' bosses';
    } else if (pages > 1) {
      resultLine.innerHTML = 'Showing <b>' + fmt(start + 1) + '&ndash;' + fmt(start + visible.length) + '</b> of <b>' + fmt(total) + '</b> bosses';
    } else if (isFiltered()) {
      resultLine.innerHTML = 'Showing <b>' + total + '</b> of ' + bosses.length + ' bosses';
    } else {
      resultLine.innerHTML = 'Showing all <b>' + bosses.length + '</b> bosses';
    }
    clearBtn.hidden = !isFiltered();
    renderPager(pages);
    updateChips();

    if (prev && !reduceMotion.matches) animateListDiff(prev);
  }

  function animateListDiff(prev) {
    const cards = $$('.boss-card', listEl);
    const newIds = new Set(cards.map((el) => el.dataset.id));
    const ghostBox = $('#flip-ghosts');

    const removed = [];
    prev.forEach((v, id) => { if (!newIds.has(id)) removed.push(v); });
    if (removed.length && removed.length <= 30) {
      removed.forEach((v) => {
        const tmp = document.createElement('div');
        tmp.innerHTML = v.html;
        const g = tmp.firstElementChild;
        if (!g) return;
        g.classList.add('flip-ghost');
        g.removeAttribute('data-id');
        g.style.left = v.rect.left + 'px';
        g.style.top = v.rect.top + 'px';
        g.style.width = v.rect.width + 'px';
        g.style.height = v.rect.height + 'px';
        ghostBox.appendChild(g);
        g.animate(
          [{ opacity: 1, transform: 'translateY(0) scale(1)' }, { opacity: 0, transform: 'translateY(-6px) scale(.985)' }],
          { duration: 280, easing: 'cubic-bezier(.2,.8,.2,1)', fill: 'forwards' }
        ).onfinish = () => g.remove();
      });
    }

    let enterIdx = 0;
    cards.forEach((el) => {
      const p = prev.get(el.dataset.id);
      const r = el.getBoundingClientRect();
      if (p) {
        const dx = p.rect.left - r.left, dy = p.rect.top - r.top;
        if (Math.abs(dx) > 0.5 || Math.abs(dy) > 0.5) {
          el.animate(
            [{ transform: `translate(${dx}px, ${dy}px)` }, { transform: 'translate(0, 0)' }],
            { duration: 440, easing: 'cubic-bezier(.2,.8,.2,1)' }
          );
        }
      } else {
        const delay = Math.min(enterIdx, 12) * 26;
        enterIdx++;
        el.animate(
          [{ opacity: 0, transform: 'translateY(14px) scale(.985)' }, { opacity: 1, transform: 'translateY(0) scale(1)' }],
          { duration: 380, delay, easing: 'cubic-bezier(.2,.8,.2,1)', fill: 'backwards' }
        );
      }
    });
  }

  /* ================================================================ STATE CHANGES */
  function persist() { if (!storage.write([...state.killed])) warnNoStorage(); }

  let slainFxTimer = 0, slainBannerTimer = 0;

  function clearSlainFx() {
    $$('.just-slain, .is-slain-fx').forEach((el) => el.classList.remove('just-slain', 'is-slain-fx'));
  }

  function playSlainFx(b) {
    clearTimeout(slainFxTimer);
    clearTimeout(slainBannerTimer);
    clearSlainFx();
    if (slainBanner) { slainBanner.hidden = true; slainBanner.classList.remove('is-showing'); }
    if (!b) return;

    const card = listEl.querySelector(`.boss-card[data-id="${b.id}"]`);
    if (card) card.classList.add('just-slain');
    const mk = markerEls.get(b.id);
    if (mk) mk.classList.add('just-slain');
    if (!modal.hidden && modalBossId === b.id) {
      const art = $('.md-art', modal), btn = $('.md-actions [data-modal-act="toggle"]', modal);
      if (art) art.classList.add('is-slain-fx');
      if (btn) btn.classList.add('is-slain-fx');
    }
    const pinBtn = $('#pin-toggle');
    if (pinBtn && state.selected === b.id) pinBtn.classList.add('is-slain-fx');

    if (slainBanner && !reduceMotion.matches) {
      slainBannerKicker.textContent = b.rank === 'main' ? 'Great Enemy Felled' : 'Enemy Felled';
      slainBannerName.textContent = b.name;
      if (slainBannerReward) {
        if (b.runes) {
          slainBannerReward.textContent = `+${fmt(b.runes)} runes`;
          slainBannerReward.hidden = false;
        } else {
          slainBannerReward.textContent = '';
          slainBannerReward.hidden = true;
        }
      }
      slainBanner.hidden = false;
      void slainBanner.offsetWidth;
      slainBanner.classList.add('is-showing');
      slainBannerTimer = setTimeout(() => {
        slainBanner.hidden = true;
        slainBanner.classList.remove('is-showing');
      }, 1760);
    }
    slainFxTimer = setTimeout(clearSlainFx, 1000);
  }

  function toggleKilled(id) {
    const b = bossById.get(id);
    if (!b) return;
    const was = state.killed.has(id);
    const now = !was;
    const needsRerender = state.mode === 'checked' || state.mode === 'unchecked';
    const prev = needsRerender ? captureList() : null;
    if (now) state.killed.add(id); else state.killed.delete(id);
    persist();

    if (needsRerender) {
      renderList(prev);
    } else {
      const card = listEl.querySelector(`.boss-card[data-id="${id}"]`);
      if (card) {
        card.classList.toggle('is-killed', now);
        const chk = $('.boss-check', card);
        if (chk) chk.setAttribute('aria-checked', now ? 'true' : 'false');
      }
      updateChips();
    }
    renderStats(true);
    updateMarkersState();
    refreshPin();
    if (!modal.hidden && modalBossId === id) refreshModal(true);
    updateTabsProgress();
    updateMapRows();
    updateAtlasCount();
    maybeAnnounceTitle();
    playSlainFx(now ? b : null);
  }

  function setKilled(ids) {
    const prev = captureList();
    state.killed = new Set(ids);
    persist();
    renderList(prev);
    renderStats(true);
    updateMarkersState();
    refreshPin();
    if (!modal.hidden && modalBossId) refreshModal(true);
    updateTabsProgress();
    updateMapRows();
    updateAtlasCount();
    maybeAnnounceTitle();
  }

  function resetFilters() {
    if (!isFiltered()) return;
    const prev = captureList();
    state.mode = 'all'; state.diff = 0; state.area = 0; state.query = ''; state.page = 1;
    searchInput.value = '';
    searchClear.hidden = true;
    searchWrap.classList.remove('has-value');
    updateDropdowns();
    renderList(prev);
  }

  /* ================================================================ DEATHS */
  const deathTotal = () => Object.values(state.deaths).reduce((a, n) => a + n, 0);

  function persistDeaths() { if (!deathStorage.write(state.deaths)) warnNoStorage(); }

  function deathChipHtml(id, n) {
    const b = bossById.get(id);
    return `<span class="boss-death" title="${n} death${n === 1 ? '' : 's'} to ${esc(b ? b.name : id)}"><svg aria-hidden="true"><use href="#i-tomb"/></svg><b>${n}</b></span>`;
  }

  function refreshCardDeaths(id) {
    const card = listEl.querySelector(`.boss-card[data-id="${id}"]`);
    if (!card) return;
    const side = $('.boss-side', card);
    if (!side) return;
    const old = $('.boss-death', side);
    if (old) old.remove();
    const n = state.deaths[id] || 0;
    if (n > 0) side.insertAdjacentHTML('afterbegin', deathChipHtml(id, n));
  }

  function renderDeaths(animate) {
    const total = deathTotal();
    const other = state.deaths[OTHER_DEATH] || 0;
    const bossTotal = total - other;
    const foes = Object.keys(state.deaths).filter((id) => id !== OTHER_DEATH && state.deaths[id] > 0).length;
    setNum($('#stat-deaths'), total, animate);
    const sub = $('#stat-deaths-sub');
    if (sub) {
      if (total === 0) {
        sub.textContent = 'No deaths recorded yet';
      } else {
        let worstBoss = null, worst = 0;
        bosses.forEach((b) => { const n = state.deaths[b.id] || 0; if (n > worst) { worst = n; worstBoss = b; } });
        const parts = [];
        if (worst > 0) parts.push('Worst foe: ' + worstBoss.name + ' · ' + worst + ' death' + (worst === 1 ? '' : 's'));
        if (other > 0) parts.push(other + ' other cause' + (other === 1 ? '' : 's'));
        if (worst > 0 && other === 0) parts.push(foes + ' boss' + (foes === 1 ? '' : 'es'));
        sub.textContent = parts.join(' · ');
      }
    }
    const logBtn = $('#log-death-btn');
    if (logBtn) {
      let worstBoss = null, worst = 0;
      bosses.forEach((b) => { const n = state.deaths[b.id] || 0; if (n > worst) { worst = n; worstBoss = b; } });
      logBtn.setAttribute('aria-label', `Death log — ${total} death${total === 1 ? '' : 's'} logged`);
      logBtn.title = total
        ? `Death log — worst foe: ${worstBoss ? worstBoss.name : 'none'}${worst ? ' (' + worst + ')' : ''}`
        : 'Open the death log — pick which boss killed you';
      const countEl = $('#log-death-count');
      if (countEl) countEl.textContent = fmt(total);
    }
    const kicker = $('#death-total-kicker');
    if (kicker) kicker.textContent = total + ' death' + (total === 1 ? '' : 's');
    const note = $('#death-foot-note');
    if (note) {
      if (total === 0) note.textContent = 'No deaths recorded yet';
      else {
        let txt = total + ' death' + (total === 1 ? '' : 's') + ' logged';
        if (bossTotal > 0) txt += ' · ' + bossTotal + ' to boss' + (bossTotal === 1 ? '' : 'es');
        if (other > 0) txt += ' · ' + other + ' other cause' + (other === 1 ? '' : 's');
        note.textContent = txt;
      }
    }
    if (animate) {
      const cell = $('.stat-cell--deaths');
      if (cell) { cell.classList.remove('is-bumped'); void cell.offsetWidth; cell.classList.add('is-bumped'); }
    }
  }

  function changeDeath(id, delta) {
    const isOther = id === OTHER_DEATH;
    const b = isOther ? null : bossById.get(id);
    if (!isOther && !b) return false;
    const cur = state.deaths[id] || 0;
    const next = cur + delta;
    if (next < 0 || next === cur) return false;
    if (next === 0) delete state.deaths[id]; else state.deaths[id] = next;
    persistDeaths();
    renderDeaths(true);
    if (!isOther) refreshCardDeaths(id);
    updateDeathSteppers(id);
    if (!modal.hidden && modalBossId === id) {
      refreshModal(false);
      let btn = modalBody.querySelector(delta > 0 ? '[data-modal-act="death-inc"]' : '[data-modal-act="death-dec"]');
      if (!btn || btn.disabled) btn = modalBody.querySelector(delta > 0 ? '[data-modal-act="death-dec"]' : '[data-modal-act="death-inc"]');
      if (btn && !btn.disabled) btn.focus({ preventScroll: true });
    }
    if (delta > 0) {
      const total = deathTotal();
      if (isOther) {
        toast(`Other cause logged · ${next} non-boss death${next === 1 ? '' : 's'}, ${total} in all`, null, 'i-tomb');
      } else {
        toast(`${b.name} has claimed you · ${next} death${next === 1 ? '' : 's'} to this foe, ${total} in all`, null, 'i-tomb');
      }
    }
    return next;
  }

  function addDeath(id) { return changeDeath(id, 1); }

  function setDeaths(deaths) {
    const prev = Object.keys(state.deaths);
    const next = Object.keys(deaths);
    state.deaths = deaths;
    persistDeaths();
    renderDeaths(true);
    new Set([...prev, ...next]).forEach((id) => { if (id !== OTHER_DEATH) refreshCardDeaths(id); });
    updateAllDeathSteppers();
    if (!modal.hidden && modalBossId) refreshModal(false);
  }

  function clearDeaths() {
    if (deathTotal() === 0) return;
    setDeaths({});
    toast('Death log cleared.');
  }

  /* ---------------------------------------------------------------- death picker */
  let deathTrigger = null;
  let deathClearTimer = 0;

  function deathStepperHtml(id, label, n, withTomb = true) {
    return `<span class="death-stepper${n ? ' has-deaths' : ''}" data-stepper="${id}" role="group" aria-label="Deaths to ${esc(label)}">
      ${withTomb ? '<svg class="step-ic" aria-hidden="true"><use href="#i-tomb"/></svg>' : ''}
      <button type="button" class="step-btn" data-death-dec="${id}" aria-label="Remove one death to ${esc(label)}"${n > 0 ? '' : ' disabled'}><svg aria-hidden="true"><use href="#i-minus"/></svg></button>
      <b class="step-count">${n}</b>
      <button type="button" class="step-btn step-btn--plus" data-death-inc="${id}" aria-label="Add one death to ${esc(label)}"><svg aria-hidden="true"><use href="#i-plus"/></svg></button>
    </span>`;
  }

  function deathRowHtml(b) {
    const n = state.deaths[b.id] || 0;
    const reg = regionById.get(b.region);
    return `<div class="death-row${n ? ' has-deaths' : ''}" data-death-id="${b.id}">
      <span class="death-row-num" aria-hidden="true">${pad3(b.n)}</span>
      <span class="death-row-main"><span class="death-row-name">${esc(b.name)}</span><span class="death-row-meta">${esc(b.type)} · ${esc(reg.name)} · Difficulty ${b.diff}/5</span></span>
      ${deathStepperHtml(b.id, b.name, n)}
    </div>`;
  }

  function otherDeathHtml() {
    const n = state.deaths[OTHER_DEATH] || 0;
    return `<div class="death-row death-row--other${n ? ' has-deaths' : ''}" data-death-id="${OTHER_DEATH}">
      <span class="death-row-num" aria-hidden="true"><svg><use href="#i-tomb"/></svg></span>
      <span class="death-row-main"><span class="death-row-name">Other cause</span><span class="death-row-meta">Not a boss — falls, traps, ambushes, anything else</span></span>
      ${deathStepperHtml(OTHER_DEATH, 'non-boss causes', n, false)}
    </div>`;
  }

  function updateDeathSteppers(id) {
    if (!id) return;
    const n = state.deaths[id] || 0;
    $$(`.death-stepper[data-stepper="${id}"]`).forEach((st) => {
      const c = $('.step-count', st);
      if (c) c.textContent = n;
      const dec = $('[data-death-dec]', st);
      if (dec) dec.disabled = n <= 0;
      st.classList.toggle('has-deaths', n > 0);
      const row = st.closest('.death-row');
      if (row) row.classList.toggle('has-deaths', n > 0);
    });
  }

  function updateAllDeathSteppers() {
    const ids = new Set([...Object.keys(state.deaths), OTHER_DEATH, ...$$('.death-stepper').map((s) => s.dataset.stepper)]);
    ids.forEach(updateDeathSteppers);
  }

  function renderDeathList() {
    if (!deathList) return;
    const q = deathSearch.value.trim();
    const tokens = q ? norm(q).split(/\s+/).filter(Boolean) : [];
    const list = bosses
      .filter((b) => { for (const t of tokens) if (!b._hay.includes(t)) return false; return true; })
      .sort((a, b) => (state.deaths[b.id] || 0) - (state.deaths[a.id] || 0) || a.order - b.order);
    deathList.innerHTML = list.length
      ? list.map(deathRowHtml).join('')
      : '<p class="death-empty">No boss answers that name.</p>';
  }

  function openDeathModal(trigger) {
    if (!deathModal || !deathModal.hidden) return;
    deathTrigger = trigger || document.activeElement;
    deathSearch.value = '';
    if (deathOther) deathOther.innerHTML = otherDeathHtml();
    renderDeathList();
    renderDeaths(false);
    deathModal.hidden = false;
    document.body.classList.add('modal-open');
    deathSearch.focus({ preventScroll: true });
  }

  function revertDeathClear() {
    clearTimeout(deathClearTimer);
    if (!deathClear) return;
    deathClear.classList.remove('is-confirming');
    deathClear.textContent = 'Clear death log';
  }

  function closeDeathModal() {
    if (!deathModal || deathModal.hidden) return;
    deathModal.hidden = true;
    revertDeathClear();
    if (modal.hidden) document.body.classList.remove('modal-open');
    const back = deathTrigger;
    deathTrigger = null;
    if (back && back.isConnected && !back.closest('[hidden]')) back.focus({ preventScroll: true });
    else searchInput.focus({ preventScroll: true });
  }

  /* ================================================================ ATLAS TABS + MAP */
  let markerEls = new Map();
  let markerPos = new Map();
  let currentImg = null;
  let headTimer = 0;
  let view = { s: 1, tx: 0, ty: 0 };

  function updateTabsProgress() {
    let allK = 0;
    bosses.forEach((b) => { if (state.killed.has(b.id)) allK++; });
    tabs.forEach((t) => {
      const members = tabBosses.get(t.id);
      let k = 0;
      members.forEach((b) => { if (state.killed.has(b.id)) k++; });
      const btn = tabsEl.querySelector(`.tab-btn[data-tab="${t.id}"] .tab-prog i`);
      if (btn) btn.style.width = (members.length ? (k / members.length) * 100 : 0) + '%';
    });
    const wholeProg = tabsEl.querySelector('[data-whole] .tab-prog i');
    if (wholeProg) wholeProg.style.width = (bosses.length ? (allK / bosses.length) * 100 : 0) + '%';
  }

  function updateAtlasCount() {
    const members = state.whole ? (masterBosses.get(state.master) || []) : (tabBosses.get(state.tab) || []);
    let k = 0;
    members.forEach((b) => { if (state.killed.has(b.id)) k++; });
    const kEl = $('#atlas-count-killed'), tEl = $('#atlas-count-total');
    if (kEl) kEl.textContent = k;
    if (tEl) tEl.textContent = members.length;
  }

  function updateMapRows() {
    $$('.map-row', mapRowsEl).forEach((row) => {
      const tid = Number(row.dataset.tab);
      const t = tabById.get(tid), members = tabBosses.get(tid);
      let k = 0;
      members.forEach((b) => { if (state.killed.has(b.id)) k++; });
      const pct = members.length ? (k / members.length) * 100 : 0;
      $('b', row).textContent = k;
      const bar = $('.map-row-bar i', row);
      if (bar) bar.style.width = pct + '%';
      row.setAttribute('aria-label', `${t.name}: ${k} of ${members.length} slain. Open this map.`);
    });
  }

  function hideHint() { if (hintEl) hintEl.classList.add('is-hidden'); }

  function buildMarkers(plate) {
    const members = plate.members;
    const fit = plate.fit || null;
    const fx = fit ? fit.left : 0, fy = fit ? fit.top : 0, fw = fit ? fit.width : 100, fh = fit ? fit.height : 100;
    markersEl.innerHTML = '';
    markerEls = new Map();
    markerPos = new Map();
    const placed = [];
    const sep = plate.whole ? 1.4 : 1.9;
    const step = plate.whole ? 0.9 : 1.15;
    members.forEach((b, idx) => {
      const { u: baseU, v: baseV } = plate.norm(b);
      let u = baseU, v = baseV;
      const collide = (uu, vv) => placed.some((p) => Math.hypot(p.u - uu, (p.v - vv) * 0.75) < sep);
      let k = 0;
      while (k < 40 && collide(u, v)) {
        k++;
        const ringN = Math.ceil(k / 6), slot = (k - 1) % 6;
        const ang = (slot * 60 + ringN * 27) * Math.PI / 180;
        const rad = step * ringN;
        u = baseU + Math.cos(ang) * rad;
        v = baseV + Math.sin(ang) * rad / 0.75;
      }
      u = Math.min(96.5, Math.max(3.5, u));
      v = Math.min(95, Math.max(5, v));
      placed.push({ u, v });

      const killed = state.killed.has(b.id);
      const el = document.createElement('button');
      el.type = 'button';
      el.className = 'marker' + (killed ? ' is-killed' : '');
      el.dataset.id = b.id;
      el.dataset.rank = b.rank;
      el.style.left = u.toFixed(3) + '%';
      el.style.top = v.toFixed(3) + '%';
      el.style.setProperty('--i', String(Math.min(idx, 20)));
      el.setAttribute('aria-label', `${b.name} — ${b.type}, difficulty ${b.diff} of 5, ${killed ? 'slain' : 'not slain'}. ${b.location}`);
      el.innerHTML = `<span class="marker-pin"><span class="marker-burst" aria-hidden="true"></span><span class="marker-tip" aria-hidden="true">${esc(b.name)}<em>${'◆'.repeat(b.diff)}</em></span></span>`;
      markersEl.appendChild(el);
      markerEls.set(b.id, el);
      markerPos.set(b.id, { u: fx + u * fw / 100, v: fy + v * fh / 100 });
    });
  }

  function updateMarkersState() {
    markerEls.forEach((el, id) => {
      const b = bossById.get(id); if (!b) return;
      const killed = state.killed.has(id);
      el.classList.toggle('is-killed', killed);
      el.setAttribute('aria-label', `${b.name} — ${b.type}, difficulty ${b.diff} of 5, ${killed ? 'slain' : 'not slain'}. ${b.location}`);
    });
  }

  function switchTab(tabId) {
    const t = tabById.get(tabId);
    if (!t) return;
    state.whole = false;
    state.tab = tabId;
    state.master = t.master;
    renderPlate();
  }

  function switchWhole(masterId) {
    const m = masterById.get(masterId) || masters[0];
    if (!m) return;
    state.whole = true;
    state.master = m.id;
    renderPlate();
  }

  function wholeFit(m) {
    const ar = m.w / m.h, vp = 4 / 3;
    if (ar >= vp) {
      const h = (vp / ar) * 100;
      return { left: 0, top: (100 - h) / 2, width: 100, height: h };
    }
    const w = (ar / vp) * 100;
    return { left: (100 - w) / 2, top: 0, width: w, height: 100 };
  }

  function currentPlate() {
    if (state.whole) {
      const m = masterById.get(state.master) || masters[0];
      if (!m) return null;
      const members = masterBosses.get(m.id) || [];
      const mainN = members.filter((b) => b.rank === 'main').length;
      return {
        whole: true, key: 'whole:' + m.id, url: m.file, members, fit: wholeFit(m),
        title: m.name + ' — Whole Map',
        blurb: REALM_BLURB[m.id] || `Every boss of ${m.name} on one canvas.`,
        imgAlt: `${m.name} — whole map`,
        norm: (b) => ({ u: (b.x / m.w) * 100, v: (b.y / m.h) * 100 }),
        foot: `${m.name}. ${members.length} bosses on this whole map — ${mainN} main, ${members.length - mainN} mini. Pan, zoom and choose a marker for details.`
      };
    }
    const t = tabById.get(state.tab) || tabs[0];
    if (!t) return null;
    const c = t.crop, members = tabBosses.get(t.id) || [];
    const regionNames = t.regions.map((r) => regionById.get(r).name).join(' · ');
    return {
      whole: false, key: 'tab:' + t.id, url: tabUrl(t.id), members,
      title: t.name, blurb: t.blurb, imgAlt: `${t.name} — area map`,
      norm: (b) => ({ u: ((b.x - c[0]) / (c[2] - c[0])) * 100, v: ((b.y - c[1]) / (c[3] - c[1])) * 100 }),
      foot: `${regionNames}. ${t.count} bosses on this plate — ${t.main} main, ${t.count - t.main} mini. Pan, zoom and choose a marker for details.`
    };
  }

  function renderPlate() {
    const p = currentPlate();
    if (!p) return;
    state.selected = null;
    pinCard.hidden = true;
    mapCard.classList.remove('has-pin');
    view = { s: 1, tx: 0, ty: 0 };

    $$('.tab-btn', tabsEl).forEach((btn) => {
      const on = p.whole ? !!btn.dataset.whole : Number(btn.dataset.tab) === state.tab;
      btn.classList.toggle('is-active', on);
      btn.setAttribute('aria-selected', on ? 'true' : 'false');
      btn.tabIndex = on ? 0 : -1;
      if (on) {
        const left = btn.getBoundingClientRect().left - tabsEl.getBoundingClientRect().left + tabsEl.scrollLeft - (tabsEl.clientWidth - btn.offsetWidth) / 2;
        try { tabsEl.scrollTo({ left: Math.max(0, left), behavior: reduceMotion.matches ? 'auto' : 'smooth' }); } catch (e) { tabsEl.scrollLeft = Math.max(0, left); }
      }
    });
    if (realmBar && realmBtns) {
      realmBar.hidden = !p.whole;
      $$('.realm-btn', realmBtns).forEach((btn) => {
        const on = btn.dataset.master === state.master;
        btn.classList.toggle('is-active', on);
        btn.setAttribute('aria-selected', on ? 'true' : 'false');
        btn.tabIndex = on ? 0 : -1;
      });
    }
    mapCard.setAttribute('aria-labelledby', p.whole ? 'tab-btn-whole' : `tab-btn-${state.tab}`);
    mapCard.classList.toggle('is-whole', p.whole);
    if (p.whole && p.fit) {
      markersEl.style.left = p.fit.left + '%';
      markersEl.style.top = p.fit.top + '%';
      markersEl.style.width = p.fit.width + '%';
      markersEl.style.height = p.fit.height + '%';
      markersEl.style.right = 'auto';
      markersEl.style.bottom = 'auto';
    } else {
      markersEl.style.cssText = '';
    }

    atlasHead.classList.add('is-swapping');
    clearTimeout(headTimer);
    headTimer = setTimeout(() => {
      $('#atlas-title').textContent = p.title;
      $('#atlas-blurb').textContent = p.blurb;
      atlasHead.classList.remove('is-swapping');
    }, reduceMotion.matches ? 0 : 170);

    const countLabel = $('#atlas-count-label');
    if (countLabel) countLabel.textContent = p.whole ? 'slain in this realm' : 'slain in this area';
    $('#atlas-foot').textContent = p.foot;

    if (currentImg !== p.url) {
      currentImg = p.url;
      mapImg.classList.remove('is-ready');
      loadingEl.classList.remove('is-hidden');
      mapImg.onload = () => { mapImg.classList.add('is-ready'); loadingEl.classList.add('is-hidden'); };
      mapImg.onerror = () => { loadingEl.classList.add('is-hidden'); toast('That map plate failed to load.', 'warn'); };
      mapImg.src = p.url;
      mapImg.alt = p.imgAlt;
      if (mapImg.complete && mapImg.naturalWidth > 0) mapImg.onload();
    }

    buildMarkers(p);
    applyView(false);
    updateAtlasCount();
    hideHintReset();
  }

  let hintTimer = 0;
  function hideHintReset() {
    hintEl.classList.remove('is-hidden');
    clearTimeout(hintTimer);
    hintTimer = setTimeout(hideHint, 6000);
  }

  /* ---------------------------------------------------------------- map view */
  function vpSize() { return { w: viewport.clientWidth, h: viewport.clientHeight }; }

  function clampView(v) {
    const { w, h } = vpSize();
    const s = Math.min(6, Math.max(1, v.s));
    return {
      s,
      tx: Math.min(0, Math.max(w - w * s, v.tx)),
      ty: Math.min(0, Math.max(h - h * s, v.ty))
    };
  }

  let viewAnimTimer = 0;
  function applyView(animate) {
    view = clampView(view);
    const anim = !!animate && !reduceMotion.matches;
    layer.classList.toggle('is-animating', anim);
    layer.style.transform = `translate3d(${view.tx}px, ${view.ty}px, 0) scale(${view.s})`;
    markersEl.style.setProperty('--inv', String(1 / view.s));
    if (anim) {
      clearTimeout(viewAnimTimer);
      viewAnimTimer = setTimeout(() => layer.classList.remove('is-animating'), 660);
    }
  }

  function zoomAt(cx, cy, nextS, animate) {
    const s = Math.min(6, Math.max(1, nextS));
    const px = (cx - view.tx) / view.s, py = (cy - view.ty) / view.s;
    view = { s, tx: cx - px * s, ty: cy - py * s };
    applyView(animate);
  }

  /* wheel zoom */
  viewport.addEventListener('wheel', (e) => {
    e.preventDefault();
    hideHint();
    const r = viewport.getBoundingClientRect();
    const dy = e.deltaMode === 1 ? e.deltaY * 33 : e.deltaY;
    const k = Math.min(1.45, Math.max(0.7, Math.exp(-dy * (e.ctrlKey ? 0.01 : 0.0017))));
    layer.classList.remove('is-animating');
    zoomAt(e.clientX - r.left, e.clientY - r.top, view.s * k, false);
  }, { passive: false });

  viewport.addEventListener('dblclick', (e) => {
    if (e.target.closest('.marker') || e.target.closest('.map-controls')) return;
    e.preventDefault();
    hideHint();
    const r = viewport.getBoundingClientRect();
    zoomAt(e.clientX - r.left, e.clientY - r.top, view.s * 1.7, true);
  });

  /* pointer drag + pinch */
  const pointers = new Map();
  let drag = null;
  let pinch = null;
  let suppressClick = false;

  viewport.addEventListener('pointerdown', (e) => {
    if (e.pointerType === 'mouse' && e.button !== 0) return;
    if (e.target.closest('.map-controls')) return;
    pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (pointers.size === 1) {
      drag = { id: e.pointerId, x: e.clientX, y: e.clientY, tx: view.tx, ty: view.ty, moved: false };
      suppressClick = false;
    } else if (pointers.size === 2) {
      const pts = [...pointers.values()];
      const r = viewport.getBoundingClientRect();
      pinch = {
        d: Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y) || 1,
        cx: (pts[0].x + pts[1].x) / 2 - r.left, cy: (pts[0].y + pts[1].y) / 2 - r.top,
        s: view.s, tx: view.tx, ty: view.ty
      };
      drag = null;
      suppressClick = true;
      pointers.forEach((_, id) => { try { viewport.setPointerCapture(id); } catch (_) {} });
    }
  });

  viewport.addEventListener('pointermove', (e) => {
    if (!pointers.has(e.pointerId)) return;
    pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });

    if (pointers.size === 2 && pinch) {
      const pts = [...pointers.values()];
      const d = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y) || 1;
      const r = viewport.getBoundingClientRect();
      const cx = (pts[0].x + pts[1].x) / 2 - r.left, cy = (pts[0].y + pts[1].y) / 2 - r.top;
      const s = Math.min(6, Math.max(1, pinch.s * d / pinch.d));
      const px = (pinch.cx - pinch.tx) / pinch.s, py = (pinch.cy - pinch.ty) / pinch.s;
      view = { s, tx: cx - px * s, ty: cy - py * s };
      hideHint();
      applyView(false);
      return;
    }

    if (drag && drag.id === e.pointerId) {
      const dx = e.clientX - drag.x, dy = e.clientY - drag.y;
      if (!drag.moved && Math.hypot(dx, dy) > 5) {
        drag.moved = true;
        suppressClick = true;
        viewport.classList.add('is-dragging');
        layer.classList.remove('is-animating');
        hideHint();
        try { viewport.setPointerCapture(e.pointerId); } catch (_) {}
      }
      if (drag.moved) {
        view = { s: view.s, tx: drag.tx + dx, ty: drag.ty + dy };
        applyView(false);
      }
    }
  });

  function endPointer(e) {
    if (!pointers.has(e.pointerId)) return;
    pointers.delete(e.pointerId);
    if (pointers.size === 1) {
      const entry = [...pointers.entries()][0];
      drag = { id: entry[0], x: entry[1].x, y: entry[1].y, tx: view.tx, ty: view.ty, moved: true };
      pinch = null;
      suppressClick = true;
    } else if (pointers.size === 0) {
      drag = null;
      pinch = null;
      viewport.classList.remove('is-dragging');
      setTimeout(() => { suppressClick = false; }, 80);
    }
  }
  viewport.addEventListener('pointerup', endPointer);
  viewport.addEventListener('pointercancel', endPointer);

  viewport.addEventListener('click', (e) => {
    if (e.target.closest('.marker') || e.target.closest('.map-controls')) return;
    if (suppressClick) return;
    if (state.selected) selectBoss(null);
  });

  markersEl.addEventListener('click', (e) => {
    const el = e.target.closest('.marker');
    if (!el || suppressClick) return;
    selectBoss(el.dataset.id);
  });

  viewport.addEventListener('keydown', (e) => {
    const { w, h } = vpSize();
    const step = 64;
    let handled = true;
    if (e.key === '+' || e.key === '=') { zoomAt(w / 2, h / 2, view.s * 1.35, true); hideHint(); }
    else if (e.key === '-' || e.key === '_') { zoomAt(w / 2, h / 2, view.s / 1.35, true); hideHint(); }
    else if (e.key === '0' || e.key === 'Home') { view = { s: 1, tx: 0, ty: 0 }; applyView(true); }
    else if (e.key === 'ArrowLeft') { view.tx -= step; layer.classList.remove('is-animating'); applyView(false); hideHint(); }
    else if (e.key === 'ArrowRight') { view.tx += step; layer.classList.remove('is-animating'); applyView(false); hideHint(); }
    else if (e.key === 'ArrowUp') { view.ty -= step; layer.classList.remove('is-animating'); applyView(false); hideHint(); }
    else if (e.key === 'ArrowDown') { view.ty += step; layer.classList.remove('is-animating'); applyView(false); hideHint(); }
    else if (e.key === 'Escape' && state.selected) { selectBoss(null); }
    else handled = false;
    if (handled) e.preventDefault();
  });

  let lastViewportW = 0;
  const ro = new ResizeObserver(() => {
    const w = viewport.clientWidth;
    if (!w || w === lastViewportW) return;
    lastViewportW = w;
    applyView(false);
  });
  ro.observe(viewport);

  $('#zoom-in').addEventListener('click', () => { const { w, h } = vpSize(); zoomAt(w / 2, h / 2, view.s * 1.45, true); hideHint(); });
  $('#zoom-out').addEventListener('click', () => { const { w, h } = vpSize(); zoomAt(w / 2, h / 2, view.s / 1.45, true); hideHint(); });
  $('#zoom-fit').addEventListener('click', () => { view = { s: 1, tx: 0, ty: 0 }; applyView(true); });

  /* ---------------------------------------------------------------- selection + pin card */
  function selectBoss(id) {
    state.selected = id;
    markerEls.forEach((el, bid) => el.classList.toggle('is-selected', bid === id));
    mapCard.classList.toggle('has-pin', !!id);
    if (!id) { pinCard.hidden = true; return; }
    const wasHidden = pinCard.hidden;
    refreshPin();
    pinCard.hidden = false;
    if (!wasHidden) {
      pinCard.style.animation = 'none';
      void pinCard.offsetWidth;
      pinCard.style.animation = '';
    }
  }

  function refreshPin() {
    if (!state.selected) { pinCard.hidden = true; return; }
    const b = bossById.get(state.selected);
    if (!b) { pinCard.hidden = true; return; }
    const killed = state.killed.has(b.id);
    const rankTag = b.rank === 'main' ? ' · Main boss' : (b.type === 'Miniboss' ? '' : ' · Mini-boss');
    $('#pin-kicker').textContent = `${ROMAN[b.tab]} · ${b.type}${rankTag}`;
    $('#pin-name').textContent = b.name;
    $('#pin-meta').textContent = `${b.location} · ${regionById.get(b.region).name} · Difficulty ${b.diff}/5`;
    const tgl = $('#pin-toggle');
    tgl.textContent = killed ? 'Mark as un-slain' : 'Mark as slain';
    tgl.classList.toggle('is-killed-btn', killed);
  }

  $('#pin-toggle').addEventListener('click', () => { if (state.selected) toggleKilled(state.selected); });
  $('#pin-details').addEventListener('click', () => { if (state.selected) openModal(state.selected, $('#pin-details')); });
  $('#pin-close').addEventListener('click', () => selectBoss(null));

  function showOnMap(id) {
    const b = bossById.get(id);
    if (!b) return;
    const stayWhole = state.whole && state.master === b.master;
    if (!stayWhole && (state.whole || state.tab !== b.tab)) switchTab(b.tab);
    selectBoss(id);
    const pos = markerPos.get(id);
    if (pos) {
      const { w, h } = vpSize();
      const s = Math.max(2.1, view.s);
      view = { s, tx: w / 2 - (pos.u / 100) * w * s, ty: h / 2 - (pos.v / 100) * h * s };
      applyView(true);
    }
    hideHint();
    const rect = atlasEl.getBoundingClientRect();
    if (rect.top < 0 || rect.top > window.innerHeight - 220) {
      atlasEl.scrollIntoView({ behavior: reduceMotion.matches ? 'auto' : 'smooth', block: 'start' });
    }
  }

  /* ================================================================ MODAL */
  let modalTrigger = null;
  let modalBossId = null;
  let modalScroll = 0;

  function modalHtml(b) {
    const reg = regionById.get(b.region), t = tabById.get(b.tab), killed = state.killed.has(b.id);
    const tip = b.tip || {};
    const fact = (label, value, cls) => `<div class="md-fact"><span class="md-fact-label">${esc(label)}</span><span class="md-fact-value${cls ? ' ' + cls : ''}">${value}</span></div>`;
    let facts = '';
    facts += fact('Location', esc(b.location));
    facts += fact('Region', esc(reg.name));
    facts += fact('Area map', `${ROMAN[t.id]} · ${esc(t.name)}`);
    facts += fact('Type', esc(b.type));
    facts += fact('Difficulty', `${pipsHtml(b.diff)} <span style="vertical-align:middle;margin-left:8px">${b.diff} of 5</span>`);
    facts += fact('Runes', b.runes ? fmt(b.runes) + ' runes' : 'Varies by encounter', b.runes ? 'is-gold' : '');
    facts += fact('Progression', `#${b.order} of ${bosses.length} in story order`);
    facts += fact('Status', killed ? 'Slain' : 'Still standing', killed ? 'is-crimson' : '');
    const deathsN = state.deaths[b.id] || 0;
    const deathCtl = `<span class="md-death-ctl" role="group" aria-label="Deaths to ${esc(b.name)}"><svg class="md-death-ic" aria-hidden="true"><use href="#i-tomb"/></svg><span class="md-death-label">Deaths</span><button type="button" class="step-btn" data-modal-act="death-dec" aria-label="Remove one death to ${esc(b.name)}"${deathsN ? '' : ' disabled'}><svg aria-hidden="true"><use href="#i-minus"/></svg></button><b>${deathsN}</b><button type="button" class="step-btn step-btn--plus" data-modal-act="death-inc" aria-label="Add one death to ${esc(b.name)}"><svg aria-hidden="true"><use href="#i-plus"/></svg></button></span>`;

    const comboRows = [];
    const combo = (label, arr, cls, labelIcon) => {
      if (!arr || !arr.length) return '';
      return `<div class="md-combo"><span class="md-combo-label"><svg class="md-combo-ic" aria-hidden="true"><use href="#${labelIcon}"/></svg>${label}</span>${arr.map((x) => `<span class="md-chip ${cls}"><svg class="md-chip-ic" aria-hidden="true"><use href="#${dmgIcon(x)}"/></svg>${esc(x)}</span>`).join('')}</div>`;
    };
    comboRows.push(combo('Deals', tip.deals, 'md-chip--deal', 'i-sword'));
    comboRows.push(combo('Weak to', tip.weak, 'md-chip--weak', 'i-weak'));
    comboRows.push(combo('Resists', tip.resist, 'md-chip--resist', 'i-shield'));
    const combosHtml = comboRows.join('');

    const tags = (b.tags || []).map((tg) => `<li class="md-chip">${esc(tg)}</li>`).join('');

    const loreEntry = (window.ER_LORE || {})[b.name] || {};
    const imgSrc = (window.ER_IMAGES || {})[b.id];
    const artHtml = imgSrc ? `<figure class="md-art"><img src="${esc(imgSrc)}" alt="Artwork of ${esc(b.name)}" width="1280" height="720" loading="lazy" decoding="async"></figure>` : '';
    const descHtml = loreEntry.desc ? `<p class="md-desc">${esc(loreEntry.desc)}</p>` : '';
    const loreHtml = loreEntry.lore
      ? `<div class="md-lore"><h4>Lore</h4>${esc(loreEntry.lore).split(/\n\s*\n/).map((p) => `<p>${p.trim()}</p>`).join('')}</div>`
      : '';
    const guide = (window.ER_GUIDES || {})[b.name] || {};
    const guideHtml = (guide.prep || guide.kill)
      ? `<div class="md-guide">${guide.prep ? `<div class="md-tip md-tip--prep"><h4>Preparation</h4><p>${esc(guide.prep)}</p></div>` : ''}${guide.kill ? `<div class="md-tip md-tip--kill"><h4>How to kill</h4><p>${esc(guide.kill)}</p></div>` : ''}</div>`
      : '';
    const route = (window.ER_ROUTES || {})[b.id] || '';
    const routeHtml = route
      ? `<div class="md-tip md-tip--route"><h4>How to get there</h4><p>${esc(route)}</p></div>`
      : '';

    return `
      <p class="md-kicker">№ ${pad3(b.n)} <span>·</span> ${esc(b.type)}${b.rank === 'main' ? ` <span>·</span> Main boss` : (b.type === 'Miniboss' ? '' : ` <span>·</span> Mini-boss`)}${b.master === 'M10' ? ' <span class="badge badge--dlc">DLC</span>' : ''}</p>
      <h2 class="md-title" id="modal-title">${esc(b.name)}</h2>
      <p class="md-sub">${esc(b.location)} — ${esc(reg.name)}</p>
      ${artHtml}
      <div class="md-grid">${facts}</div>
      ${descHtml}
      ${loreHtml}
      ${routeHtml}
      <div class="md-tip"><h4>Tactics</h4><p>${esc(tip.note || 'No tactics recorded for this foe yet.')}</p></div>
      ${guideHtml}
      ${combosHtml ? `<div class="md-combos">${combosHtml}</div>` : ''}
      ${tags ? `<ul class="md-tags" aria-label="Tags">${tags}</ul>` : ''}
      <div class="md-actions">
        <button type="button" class="btn btn-gold btn-small${killed ? ' is-killed-btn' : ''}" data-modal-act="toggle"><svg aria-hidden="true"><use href="#i-check"/></svg>${killed ? 'Mark as not slain' : 'Mark as slain'}</button>
        ${deathCtl}
        <button type="button" class="btn btn-ghost btn-small" data-modal-act="map"><svg aria-hidden="true"><use href="#i-pin"/></svg>Show on map</button>
      </div>`;
  }

  function openModal(id, trigger) {
    const b = bossById.get(id);
    if (!b) return;
    modalBossId = id;
    modalTrigger = trigger || document.activeElement;
    modalBody.innerHTML = modalHtml(b);
    modalPanel.scrollTop = 0;
    modal.hidden = false;
    document.body.classList.add('modal-open');
    const closeBtn = $('.modal-close', modal);
    if (closeBtn) closeBtn.focus({ preventScroll: true });
  }

  function refreshModal(refocus) {
    if (modal.hidden || !modalBossId) return;
    const b = bossById.get(modalBossId);
    if (!b) return;
    modalScroll = modalPanel.scrollTop;
    modalBody.innerHTML = modalHtml(b);
    modalPanel.scrollTop = modalScroll;
    if (refocus) {
      const t = modalBody.querySelector('[data-modal-act="toggle"]');
      if (t) t.focus({ preventScroll: true });
    }
  }

  function closeModal() {
    if (modal.hidden) return;
    const cameFrom = modalTrigger;
    modal.hidden = true;
    modalBossId = null;
    document.body.classList.remove('modal-open');
    modalTrigger = null;
    if (cameFrom && cameFrom.isConnected && !cameFrom.closest('[hidden]')) cameFrom.focus({ preventScroll: true });
    else searchInput.focus({ preventScroll: true });
  }

  modal.addEventListener('click', (e) => {
    if (e.target.closest('[data-close]')) { closeModal(); return; }
    const actEl = e.target.closest('[data-modal-act]');
    if (!actEl || !modalBossId) return;
    const id = modalBossId;
    if (actEl.dataset.modalAct === 'toggle') toggleKilled(id);
    else if (actEl.dataset.modalAct === 'death-inc') changeDeath(id, 1);
    else if (actEl.dataset.modalAct === 'death-dec') changeDeath(id, -1);
    else if (actEl.dataset.modalAct === 'map') { closeModal(); showOnMap(id); }
  });

  function trapFocus(e, root = modalPanel) {
    const focusables = $$('button, [href], input, select, textarea, [tabindex]:not([tabindex="-1"])', root)
      .filter((el) => !el.disabled && el.offsetParent !== null);
    if (!focusables.length) return;
    const first = focusables[0], last = focusables[focusables.length - 1];
    if (e.shiftKey && document.activeElement === first) { e.preventDefault(); last.focus(); }
    else if (!e.shiftKey && document.activeElement === last) { e.preventDefault(); first.focus(); }
  }

  /* ---------------------------------------------------------------- death picker events */
  if (logDeathBtn) logDeathBtn.addEventListener('click', () => openDeathModal(logDeathBtn));
  if (deathModal) {
    deathModal.addEventListener('click', (e) => {
      if (e.target.closest('[data-death-close]')) { closeDeathModal(); return; }
      const inc = e.target.closest('[data-death-inc]');
      if (inc) { changeDeath(inc.dataset.deathInc, 1); return; }
      const dec = e.target.closest('[data-death-dec]');
      if (dec) { changeDeath(dec.dataset.deathDec, -1); return; }
      if (e.target.closest('#death-clear')) {
        if (!deathClear.classList.contains('is-confirming')) {
          if (deathTotal() === 0) { toast('No deaths to clear — the log is already empty.'); return; }
          deathClear.classList.add('is-confirming');
          deathClear.textContent = 'Confirm clear?';
          deathClearTimer = setTimeout(revertDeathClear, 3400);
          return;
        }
        revertDeathClear();
        clearDeaths();
      }
    });
    deathSearch.addEventListener('input', renderDeathList);
  }

  /* ================================================================ LIST EVENTS */
  listEl.addEventListener('click', (e) => {
    const card = e.target.closest('.boss-card');
    if (!card) return;
    const b = bossById.get(card.dataset.id);
    if (!b) return;
    const actEl = e.target.closest('[data-act]');
    const act = actEl ? actEl.dataset.act : 'open';
    if (act === 'toggle') toggleKilled(b.id);
    else if (act === 'map') showOnMap(b.id);
    else openModal(b.id, card.querySelector('.boss-open'));
  });

  chipsEl.addEventListener('click', (e) => {
    const chip = e.target.closest('.chip');
    if (!chip) return;
    const mode = chip.dataset.mode;
    if (mode === state.mode) return;
    const prev = captureList();
    state.mode = mode;
    state.page = 1;
    renderList(prev);
  });

  /* custom filter dropdowns */
  const DD = {
    area: {
      opts() {
        const out = [{ value: '0', text: 'All areas', trigger: 'All areas', meta: 'Every area map', icon: 'i-map' }];
        tabs.forEach((t) => out.push({
          value: String(t.id),
          text: t.name,
          trigger: TAB_SHORT[t.id] || t.name,
          badge: ROMAN[t.id],
          count: t.count,
          meta: t.master === 'M10' ? 'Shadow of the Erdtree' : 'Base game'
        }));
        return out;
      },
      get: () => String(state.area),
      set: (v) => { state.area = parseInt(v, 10) || 0; }
    },
    diff: {
      opts() {
        const names = ['First steps', 'Seasoned', 'Formidable', 'Brutal', 'Legendary'];
        const out = [{ value: '0', text: 'Any difficulty', trigger: 'Any difficulty', meta: 'Show every rank' }];
        for (let i = 1; i <= 5; i++) out.push({ value: String(i), text: names[i - 1], trigger: `${ROMAN[i]} · ${names[i - 1]}`, badge: ROMAN[i], skulls: i });
        return out;
      },
      get: () => String(state.diff),
      set: (v) => { state.diff = parseInt(v, 10) || 0; }
    },
    sort: {
      opts: () => [
        { value: 'progression', text: 'Progression order', trigger: 'Story order', meta: 'Story order through the Lands Between' },
        { value: 'diff-desc', text: 'Difficulty · hardest first', trigger: 'Hardest first', meta: 'V · Legendary to I · First steps' },
        { value: 'diff-asc', text: 'Difficulty · gentlest first', trigger: 'Gentlest first', meta: 'I · First steps to V · Legendary' },
        { value: 'region', text: 'Region, then progression', trigger: 'Region order', meta: 'Grouped by region' },
        { value: 'name', text: 'Name · A to Z', trigger: 'Name A–Z', meta: 'Alphabetical' }
      ],
      get: () => state.sort,
      set: (v) => { state.sort = v; }
    }
  };

  function renderDropdown(name) {
    const root = filtersEl && filtersEl.querySelector(`.dd[data-dd="${name}"]`);
    if (!root) return;
    const cfg = DD[name];
    const list = cfg.opts();
    const cur = cfg.get();
    const curOpt = list.find((o) => o.value === cur) || list[0];
    const trigger = $('.dd-trigger', root);
    $('.dd-text', trigger).textContent = curOpt.trigger || curOpt.text;
    const panel = $('.dd-panel', root);
    panel.innerHTML = list.map((o) => {
      const active = o.value === cur;
      const skulls = o.skulls
        ? `<span class="dd-skulls" aria-hidden="true">${Array.from({ length: o.skulls }, () => '<svg><use href="#i-skull"/></svg>').join('')}</span>`
        : '';
      const lead = o.badge
        ? `<span class="dd-badge" aria-hidden="true">${o.badge}</span>`
        : (o.icon ? `<svg class="dd-opt-ico" aria-hidden="true"><use href="#${o.icon}"/></svg>` : '');
      return `<button type="button" class="dd-opt${active ? ' is-active' : ''}" role="option" aria-selected="${active}" data-value="${o.value}">
        ${lead}
        <span class="dd-opt-main"><span class="dd-opt-text">${esc(o.text)}</span>${o.meta ? `<span class="dd-opt-meta">${esc(o.meta)}</span>` : ''}</span>
        ${skulls}
        ${o.count != null ? `<span class="dd-count">${o.count}</span>` : ''}
        <svg class="dd-check" aria-hidden="true"><use href="#i-check"/></svg>
      </button>`;
    }).join('');
  }
  function updateDropdowns() { Object.keys(DD).forEach(renderDropdown); }
  function closeDropdown(root, refocus) {
    if (!root) return;
    $('.dd-panel', root).hidden = true;
    const trig = $('.dd-trigger', root);
    trig.setAttribute('aria-expanded', 'false');
    if (refocus) trig.focus({ preventScroll: true });
  }
  function openDropdown(root) {
    if (!filtersEl) return;
    $$('.dd', filtersEl).forEach((r) => { if (r !== root) closeDropdown(r); });
    $('.dd-panel', root).hidden = false;
    const trig = $('.dd-trigger', root);
    trig.setAttribute('aria-expanded', 'true');
    const active = $('.dd-opt.is-active', root) || $('.dd-opt', root);
    if (active) active.focus({ preventScroll: true });
  }
  if (filtersEl) {
    filtersEl.addEventListener('click', (e) => {
      const trig = e.target.closest('.dd-trigger');
      if (trig) {
        const root = trig.closest('.dd');
        if ($('.dd-panel', root).hidden) openDropdown(root); else closeDropdown(root, true);
        return;
      }
      const opt = e.target.closest('.dd-opt');
      if (!opt) return;
      const root = opt.closest('.dd');
      const name = root.dataset.dd;
      if (DD[name].get() === opt.dataset.value) { closeDropdown(root, true); return; }
      const prev = captureList();
      DD[name].set(opt.dataset.value);
      state.page = 1;
      renderList(prev);
      updateDropdowns();
      closeDropdown(root, true);
    });
    filtersEl.addEventListener('keydown', (e) => {
      const panel = e.target.closest('.dd-panel');
      if (panel) {
        const root = panel.closest('.dd');
        const opts = $$('.dd-opt', panel);
        const i = opts.indexOf(e.target.closest('.dd-opt'));
        if (e.key === 'Escape') { e.preventDefault(); closeDropdown(root, true); return; }
        if (e.key === 'Tab') { closeDropdown(root); return; }
        let n = null;
        if (e.key === 'ArrowDown') n = (i + 1) % opts.length;
        else if (e.key === 'ArrowUp') n = (i - 1 + opts.length) % opts.length;
        else if (e.key === 'Home') n = 0;
        else if (e.key === 'End') n = opts.length - 1;
        if (n !== null) { e.preventDefault(); opts[n].focus({ preventScroll: true }); }
        return;
      }
      const trig = e.target.closest('.dd-trigger');
      if (trig && (e.key === 'ArrowDown' || e.key === 'ArrowUp')) {
        e.preventDefault();
        const root = trig.closest('.dd');
        if ($('.dd-panel', root).hidden) openDropdown(root);
      }
    });
    document.addEventListener('click', (e) => {
      if (!e.target.closest('.dd')) $$('.dd', filtersEl).forEach((r) => closeDropdown(r));
    });
  }

  let searchTimer = 0;
  searchInput.addEventListener('input', () => {
    const val = searchInput.value;
    searchClear.hidden = val.length === 0;
    searchWrap.classList.toggle('has-value', val.length > 0);
    clearTimeout(searchTimer);
    const apply = () => { const prev = captureList(); state.query = val; state.page = 1; renderList(prev); };
    if (reduceMotion.matches) apply(); else { searchTimer = setTimeout(apply, 70); }
  });
  searchClear.addEventListener('click', () => {
    searchInput.value = '';
    searchClear.hidden = true;
    searchWrap.classList.remove('has-value');
    const prev = captureList();
    state.query = '';
    state.page = 1;
    renderList(prev);
    searchInput.focus({ preventScroll: true });
  });
  searchInput.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      e.preventDefault();
      if (searchInput.value) { searchClear.click(); } else searchInput.blur();
    }
  });

  pagerEls.forEach((pagerEl) => {
    pagerEl.addEventListener('click', (e) => {
      const num = e.target.closest('[data-page]');
      if (num) { goToPage(parseInt(num.dataset.page, 10), 'num'); return; }
      if (e.target.closest('#page-prev, #page-prev-bottom')) goToPage(state.page - 1, 'prev');
      else if (e.target.closest('#page-next, #page-next-bottom')) goToPage(state.page + 1, 'next');
    });
  });
  perPageSelect.addEventListener('change', () => {
    const val = parseInt(perPageSelect.value, 10);
    state.perPage = PER_PAGE_OPTIONS.includes(val) ? val : 24;
    state.page = 1;
    renderList(new Map());
  });

  clearBtn.addEventListener('click', resetFilters);
  $('#empty-clear').addEventListener('click', resetFilters);

  /* ================================================================ EXPORT / IMPORT / RESET */
  const XLSX_MIME = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet';
  let excelJsPromise = null;
  function loadExcelJs() {
    if (window.ExcelJS) return Promise.resolve(window.ExcelJS);
    if (!excelJsPromise) {
      excelJsPromise = new Promise((resolve, reject) => {
        const s = document.createElement('script');
        s.src = 'js/vendor/exceljs.min.js';
        s.onload = () => (window.ExcelJS ? resolve(window.ExcelJS) : reject(new Error('ExcelJS missing')));
        s.onerror = () => reject(new Error('ExcelJS failed to load'));
        document.head.appendChild(s);
      }).catch((err) => { excelJsPromise = null; throw err; });
    }
    return excelJsPromise;
  }

  function cellText(v) {
    if (v == null) return '';
    if (typeof v === 'object') {
      if (Array.isArray(v.richText)) return v.richText.map((r) => r.text || '').join('');
      if (v.text != null) return String(v.text);
      if (v.result != null) return String(v.result);
    }
    return String(v);
  }

  function downloadBlob(blob, filename) {
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 4000);
  }

  const exportBtn = $('#export-btn');
  let exportTrigger = null;

  function openExportModal(trigger) {
    if (!exportModal || !exportModal.hidden) return;
    exportTrigger = trigger || document.activeElement;
    exportModal.hidden = false;
    document.body.classList.add('modal-open');
    const closeBtn = $('.modal-close', exportModal);
    if (closeBtn) closeBtn.focus({ preventScroll: true });
  }

  function closeExportModal() {
    if (!exportModal || exportModal.hidden) return;
    exportModal.hidden = true;
    if (modal.hidden && (!deathModal || deathModal.hidden)) document.body.classList.remove('modal-open');
    const back = exportTrigger;
    exportTrigger = null;
    if (back && back.isConnected && !back.disabled && !back.closest('[hidden]')) back.focus({ preventScroll: true });
    else searchInput.focus({ preventScroll: true });
  }

  let exportBusy = false;
  async function exportExcel() {
    if (exportBusy) return;
    exportBusy = true;
    exportBtn.disabled = true;
    exportBtn.setAttribute('aria-busy', 'true');
    try {
      const ExcelJS = await loadExcelJs();
      if (!window.ERExport) throw new Error('Export builder missing');
      const wb = window.ERExport.buildWorkbook({
        ExcelJS,
        data: DATA,
        state: { killed: [...state.killed], deaths: Object.assign({}, state.deaths) },
        cover: window.ER_EXPORT_COVER || '',
        now: new Date()
      });
      const buf = await wb.xlsx.writeBuffer();
      downloadBlob(new Blob([buf], { type: XLSX_MIME }), 'elden-ring-boss-ledger.xlsx');
      const k = state.killed.size, d = deathTotal();
      toast(`Exported ${k} slain boss${k === 1 ? '' : 'es'} and ${d} death${d === 1 ? '' : 's'} to elden-ring-boss-ledger.xlsx`);
    } catch (err) {
      console.error(err);
      toast('Could not build the Excel export — please try again.', 'warn');
    } finally {
      exportBusy = false;
      exportBtn.disabled = false;
      exportBtn.removeAttribute('aria-busy');
    }
  }

  function exportJson() {
    const deaths = {};
    Object.keys(state.deaths).sort().forEach((id) => {
      const n = Math.floor(Number(state.deaths[id]));
      if (n > 0) deaths[id] = n;
    });
    const payload = {
      app: 'tarnished-compendium',
      version: 2,
      exportedAt: new Date().toISOString(),
      killed: [...state.killed].sort(),
      deaths
    };
    downloadBlob(
      new Blob([JSON.stringify(payload, null, 2) + '\n'], { type: 'application/json' }),
      'tarnished-compendium-backup.json'
    );
    const k = state.killed.size, d = deathTotal();
    toast(`Exported ${k} slain boss${k === 1 ? '' : 'es'} and ${d} death${d === 1 ? '' : 's'} to tarnished-compendium-backup.json`);
  }

  exportBtn.addEventListener('click', () => openExportModal(exportBtn));
  if (exportModal) {
    exportModal.addEventListener('click', (e) => {
      if (e.target.closest('[data-export-close]')) { closeExportModal(); return; }
      const choice = e.target.closest('[data-export-choice]');
      if (!choice) return;
      closeExportModal();
      if (choice.dataset.exportChoice === 'excel') exportExcel();
      else if (choice.dataset.exportChoice === 'json') exportJson();
    });
  }

  async function importXlsx(f) {
    const ExcelJS = await loadExcelJs();
    const wb = new ExcelJS.Workbook();
    await wb.xlsx.load(await f.arrayBuffer());
    const ws = wb.getWorksheet('Boss Ledger') || wb.worksheets.find((w) => /ledger/i.test(w.name)) || wb.worksheets[0];
    if (!ws) throw new Error('Missing worksheet');
    let headerRow = 0, idCol = 1, nameCol = 3, statusCol = 4, deathsCol = 5;
    for (let r = 1; r <= Math.min(ws.rowCount, 15); r++) {
      const row = ws.getRow(r);
      let status = 0, deaths = 0, boss = 0, id = 0;
      row.eachCell({ includeEmpty: false }, (cell, col) => {
        const t = cellText(cell.value).trim().toLowerCase();
        if (t === 'status') status = col;
        else if (t === 'deaths') deaths = col;
        else if (t === 'boss') boss = col;
        else if (t === 'id') id = col;
      });
      if (status && deaths) {
        headerRow = r; statusCol = status; deathsCol = deaths;
        if (boss) nameCol = boss;
        if (id) idCol = id;
        break;
      }
    }
    if (!headerRow) throw new Error('Missing ledger header');
    const byName = new Map(bosses.map((b) => [norm(b.name), b.id]));
    const valid = [], nextDeaths = {};
    let matched = 0;
    for (let r = headerRow + 1; r <= ws.rowCount; r++) {
      const row = ws.getRow(r);
      let id = cellText(row.getCell(idCol).value).trim();
      const n = Math.floor(Number(cellText(row.getCell(deathsCol).value)));
      if (id === OTHER_DEATH) {
        if (n > 0) nextDeaths[OTHER_DEATH] = n;
        continue;
      }
      if (!bossById.has(id)) id = byName.get(norm(cellText(row.getCell(nameCol).value).trim())) || '';
      if (!bossById.has(id)) continue;
      matched++;
      if (cellText(row.getCell(statusCol).value).trim().toLowerCase() === 'slain') valid.push(id);
      if (n > 0) nextDeaths[id] = n;
    }
    if (!matched) throw new Error('No bosses found');
    setKilled([...new Set(valid)]);
    setDeaths(nextDeaths);
    return new Set(valid).size;
  }

  const importFile = $('#import-file');
  $('#import-btn').addEventListener('click', () => { importFile.value = ''; importFile.click(); });
  importFile.addEventListener('change', async () => {
    const f = importFile.files && importFile.files[0];
    if (!f) return;
    const isXlsx = /\.xlsx$/i.test(f.name || '');
    try {
      if (isXlsx) {
        const count = await importXlsx(f);
        const d = deathTotal();
        toast(`Imported ${count} slain boss${count === 1 ? '' : 'es'} and ${d} death${d === 1 ? '' : 's'} from Excel`);
      } else {
        const parsed = JSON.parse(await new Promise((resolve, reject) => {
          const reader = new FileReader();
          reader.onload = () => resolve(String(reader.result));
          reader.onerror = () => reject(new Error('Could not read file'));
          reader.readAsText(f);
        }));
        const arr = Array.isArray(parsed) ? parsed : (parsed && Array.isArray(parsed.killed) ? parsed.killed : null);
        if (!arr) throw new Error('missing killed list');
        const valid = [...new Set(arr.filter((id) => typeof id === 'string' && bossById.has(id)))];
        const ignored = arr.length - valid.length;
        setKilled(valid);
        let deathsNote = '';
        if (parsed && parsed.deaths && typeof parsed.deaths === 'object' && !Array.isArray(parsed.deaths)) {
          const next = {};
          Object.keys(parsed.deaths).forEach((id) => {
            const n = Math.floor(Number(parsed.deaths[id]));
            if ((id === OTHER_DEATH || bossById.has(id)) && n > 0) next[id] = n;
          });
          setDeaths(next);
          deathsNote = ` and ${deathTotal()} death${deathTotal() === 1 ? '' : 's'}`;
        }
        toast(`Imported ${valid.length} slain boss${valid.length === 1 ? '' : 'es'}${deathsNote}${ignored > 0 ? ` — ${ignored} unknown entr${ignored === 1 ? 'y' : 'ies'} ignored` : ''}`);
      }
    } catch (err) {
      toast(isXlsx ? 'That Excel file is not a valid compendium ledger.' : 'That file is not a valid compendium export.', 'warn');
    }
    importFile.value = '';
  });

  const resetBtn = $('#reset-btn');
  let resetTimer = 0;
  function revertReset() {
    clearTimeout(resetTimer);
    resetBtn.classList.remove('is-confirming');
    const sp = $('span', resetBtn);
    if (sp) sp.textContent = 'Reset';
    resetBtn.title = 'Clear every slain mark and death count';
  }
  resetBtn.addEventListener('click', () => {
    if (!resetBtn.classList.contains('is-confirming')) {
      resetBtn.classList.add('is-confirming');
      const sp = $('span', resetBtn);
      if (sp) sp.textContent = 'Confirm?';
      resetBtn.title = 'Click again to clear every slain mark and death count';
      resetTimer = setTimeout(revertReset, 3400);
      return;
    }
    revertReset();
    if (state.killed.size === 0 && deathTotal() === 0) { toast('Nothing to reset — the ledger is already empty.'); return; }
    setKilled([]);
    setDeaths({});
    toast('The hunt has been reset — slain marks and deaths cleared, every foe stands again.');
  });

  /* ================================================================ GLOBAL KEYBOARD */
  document.addEventListener('keydown', (e) => {
    if (exportModal && !exportModal.hidden) {
      if (e.key === 'Escape') { e.preventDefault(); closeExportModal(); }
      else if (e.key === 'Tab') trapFocus(e, exportPanel);
      return;
    }
    if (deathModal && !deathModal.hidden) {
      if (e.key === 'Escape') { e.preventDefault(); closeDeathModal(); }
      else if (e.key === 'Tab') trapFocus(e, deathPanel);
      return;
    }
    if (!modal.hidden) {
      if (e.key === 'Escape') { e.preventDefault(); closeModal(); }
      else if (e.key === 'Tab') trapFocus(e);
      return;
    }
    const t = e.target;
    const typing = t && (t.tagName === 'INPUT' || t.tagName === 'TEXTAREA' || t.tagName === 'SELECT' || t.isContentEditable);
    if (e.key === '/' && !typing) {
      e.preventDefault();
      searchInput.focus();
      searchInput.select();
    }
  });

  /* ================================================================ MAP ROWS + TAB EVENTS */
  mapRowsEl.innerHTML = tabs.map((t) =>
    `<button type="button" class="map-row" data-tab="${t.id}" title="Open the ${esc(t.name)} map"><span class="map-row-name"><i>${ROMAN[t.id]}</i>${esc(TAB_SHORT[t.id])}</span><span class="map-row-count"><b>0</b>/${t.count}</span><span class="map-row-bar"><i></i></span></button>`
  ).join('');
  mapRowsEl.addEventListener('click', (e) => {
    const row = e.target.closest('.map-row');
    if (!row) return;
    switchTab(Number(row.dataset.tab));
    const rect = atlasEl.getBoundingClientRect();
    if (rect.top < 0 || rect.top > window.innerHeight - 220) {
      atlasEl.scrollIntoView({ behavior: reduceMotion.matches ? 'auto' : 'smooth', block: 'start' });
    }
  });

  tabsEl.innerHTML = `<button type="button" role="tab" class="tab-btn tab-btn--whole" id="tab-btn-whole" aria-selected="false" aria-controls="map-panel" tabindex="-1" data-whole="1" title="View the whole realm map with every boss on it"><span class="tab-roman">ALL</span><span class="tab-count">${bosses.length}</span><span class="tab-name">Whole Map</span><span class="tab-prog" aria-hidden="true"><i></i></span></button>` + tabs.map((t) =>
    `<button type="button" role="tab" class="tab-btn" id="tab-btn-${t.id}" aria-selected="false" aria-controls="map-panel" tabindex="-1" data-tab="${t.id}" title="${esc(t.name)}"><span class="tab-roman">${ROMAN[t.id]}</span><span class="tab-count">${t.count}</span><span class="tab-name">${esc(TAB_SHORT[t.id])}</span><span class="tab-prog" aria-hidden="true"><i></i></span></button>`
  ).join('');
  if (realmBtns) {
    realmBtns.innerHTML = masters.map((m) =>
      `<button type="button" class="realm-btn" role="tab" data-master="${m.id}" aria-selected="false" tabindex="-1"><span>${esc(m.name)}</span><small>${(masterBosses.get(m.id) || []).length} bosses</small></button>`
    ).join('');
    realmBtns.addEventListener('click', (e) => {
      const btn = e.target.closest('.realm-btn');
      if (!btn) return;
      if (!state.whole || state.master !== btn.dataset.master) switchWhole(btn.dataset.master);
    });
    realmBtns.addEventListener('keydown', (e) => {
      const cur = e.target.closest('.realm-btn');
      if (!cur) return;
      const i = masters.findIndex((m) => m.id === cur.dataset.master);
      let n = null;
      if (e.key === 'ArrowRight') n = (i + 1) % masters.length;
      else if (e.key === 'ArrowLeft') n = (i - 1 + masters.length) % masters.length;
      else if (e.key === 'Home') n = 0;
      else if (e.key === 'End') n = masters.length - 1;
      if (n === null) return;
      e.preventDefault();
      const next = masters[n];
      if (next.id !== state.master) switchWhole(next.id);
      const btn = realmBtns.querySelector(`.realm-btn[data-master="${next.id}"]`);
      if (btn) btn.focus();
    });
  }
  tabsEl.addEventListener('click', (e) => {
    const whole = e.target.closest('[data-whole]');
    if (whole) { if (!state.whole) switchWhole(state.master || (masters[0] && masters[0].id) || 'M00'); return; }
    const btn = e.target.closest('.tab-btn');
    if (!btn) return;
    const id = Number(btn.dataset.tab);
    if (state.whole || id !== state.tab) switchTab(id);
  });
  tabsEl.addEventListener('keydown', (e) => {
    const cur = e.target.closest('.tab-btn');
    if (!cur) return;
    const order = ['whole', ...tabs.map((t) => String(t.id))];
    const i = order.indexOf(cur.dataset.whole ? 'whole' : cur.dataset.tab);
    let n = null;
    if (e.key === 'ArrowRight') n = (i + 1) % order.length;
    else if (e.key === 'ArrowLeft') n = (i - 1 + order.length) % order.length;
    else if (e.key === 'Home') n = 0;
    else if (e.key === 'End') n = order.length - 1;
    if (n === null) return;
    e.preventDefault();
    const key = order[n];
    if (key === 'whole') {
      if (!state.whole) switchWhole(state.master || 'M00');
      const btn = $('#tab-btn-whole');
      if (btn) btn.focus();
    } else {
      const next = tabs.find((t) => String(t.id) === key);
      if (state.whole || next.id !== state.tab) switchTab(next.id);
      const btn = tabsEl.querySelector(`.tab-btn[data-tab="${next.id}"]`);
      if (btn) btn.focus();
    }
  });

  /* ================================================================ INIT */
  $('#fact-total').textContent = meta.total;
  $('#fact-main').textContent = meta.mains;
  $('#fact-maps').textContent = tabs.length;
  const totalSub = $('#stat-total-sub');
  if (totalSub) totalSub.textContent = `${meta.base} base · ${meta.dlc} Shadow of the Erdtree`;

  switchTab(1);
  renderStats(false);
  if (announcedTitle === null) {
    announcedTitle = titleIndex(state.killed.size, bosses.length);
    titleStorage.write(announcedTitle);
  }
  updateDropdowns();
  if (deathOther) deathOther.innerHTML = otherDeathHtml();
  renderDeaths(false);
  renderList(reduceMotion.matches ? null : new Map());
  updateMapRows();
  updateTabsProgress();

  if (!storage.ok) warnNoStorage();

  window.addEventListener('load', () => {
    const idle = window.requestIdleCallback || ((fn) => setTimeout(fn, 900));
    idle(() => { tabs.forEach((t) => { const im = new Image(); im.src = tabUrl(t.id); }); });
  });

  /* expose a tiny debug handle (used by automated checks) */
  window.ER_APP = { state, switchTab, switchWhole, selectBoss, showOnMap, toggleKilled, addDeath, changeDeath, openDeathModal, closeDeathModal, openModal, closeModal, resetFilters, goToPage, get view() { return view; } };
})();
