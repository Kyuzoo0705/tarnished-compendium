/* Tarnished Compendium — themed Excel (.xlsx) export builder for the Elden Ring boss compendium.
   Runs offline in the browser via the bundled ExcelJS copy (js/vendor/exceljs.min.js). */
(function (global) {
  'use strict';

  const COLOR = {
    ink: 'FF080605', coal: 'FF0E0B08', char: 'FF15110D', umber: 'FF1E1812', umber2: 'FF2A2118',
    bone: 'FFEFE3CB', boneDim: 'FFCDBC9E', parch: 'FFD9C9A8', ash: 'FF9A8970', ashDim: 'FF75664F',
    gold: 'FFC9A45C', goldHi: 'FFF3DC9B', goldLo: 'FF7C5E2C', goldLine: 'FF3A2F1D', goldSoft: 'FF241D13',
    crimson: 'FF9E2F27', crimsonHi: 'FFD2564A', crimsonSoft: 'FF2B1210', crimsonInk: 'FFF0A79E',
    dlcInk: 'FFE9A39B', dlcSoft: 'FF2B1210', killName: 'FF9C8B72', barEmpty: 'FF2E2519', hair: 'FF211A12',
    rowA: 'FF0E0B08', rowB: 'FF120E0A', rowKilled: 'FF0C0907'
  };
  const SERIF = 'Georgia';
  const UI = 'Arial';
  const SYMBOL = 'Segoe UI Symbol';
  const ROMAN = ['0', 'I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X', 'XI', 'XII', 'XIII', 'XIV', 'XV'];
  const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
  const BAR_BLOCKS = 10;

  const font = (name, size, color, extra) => Object.assign({ name, size, color: { argb: color } }, extra || {});
  const fill = (argb) => ({ type: 'pattern', pattern: 'solid', fgColor: { argb } });
  const edge = (style, argb) => ({ style, color: { argb } });
  const align = (horizontal, extra) => Object.assign({ horizontal, vertical: 'middle' }, extra || {});
  const fmt = (n) => String(Math.round(Number(n) || 0)).replace(/\B(?=(\d{3})+(?!\d))/g, ',');
  const plural = (n, one, many) => n + ' ' + (n === 1 ? one : (many || one + 's'));

  function styleCell(cell, style) {
    if (!style) return cell;
    if (style.font) cell.font = style.font;
    if (style.fill) cell.fill = style.fill;
    if (style.border) cell.border = style.border;
    if (style.numFmt) cell.numFmt = style.numFmt;
    if (style.alignment) cell.alignment = Object.assign({}, cell.alignment || {}, style.alignment);
    return cell;
  }

  function setCell(ws, row, col, value, style) {
    const cell = ws.getCell(row, col);
    if (value !== undefined) cell.value = value;
    styleCell(cell, style);
    return cell;
  }

  function mergeCell(ws, r1, c1, r2, c2, value, style) {
    if (r1 !== r2 || c1 !== c2) ws.mergeCells(r1, c1, r2, c2);
    const cell = ws.getCell(r1, c1);
    if (value !== undefined) cell.value = value;
    styleCell(cell, style);
    return cell;
  }

  function paintBand(ws, row, c1, c2, argb) {
    for (let c = c1; c <= c2; c++) styleCell(ws.getCell(row, c), { fill: fill(argb) });
  }

  function stamp(d) {
    const date = String(d.getDate()).padStart(2, '0') + ' ' + MONTHS[d.getMonth()] + ' ' + d.getFullYear();
    const time = String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
    return date + ' · ' + time;
  }

  function readState(data, state) {
    const { bosses, tabs, masters, regions } = data;
    const killed = new Set((state && state.killed) || []);
    const deaths = {};
    const rawDeaths = (state && state.deaths) || {};
    Object.keys(rawDeaths).forEach((id) => {
      const n = Math.max(0, Math.floor(Number(rawDeaths[id]) || 0));
      if (n > 0) deaths[id] = n;
    });
    const regionById = new Map(regions.map((r) => [r.id, r]));
    const tabById = new Map(tabs.map((t) => [t.id, t]));
    const masterById = new Map(masters.map((m) => [m.id, m]));
    const tabsById = new Map(tabs.map((t) => [t.id, []]));
    bosses.forEach((b) => { if (tabsById.has(b.tab)) tabsById.get(b.tab).push(b); });

    const total = bosses.length;
    const killedN = bosses.filter((b) => killed.has(b.id)).length;
    const left = total - killedN;
    const pct = total ? Math.floor((killedN / total) * 100 + 1e-9) : 0;
    let mainK = 0, miniK = 0, mainLeft = 0, miniLeft = 0, baseK = 0, dlcK = 0;
    bosses.forEach((b) => {
      const k = killed.has(b.id);
      if (b.rank === 'main') { if (k) mainK++; else mainLeft++; }
      else if (k) miniK++;
      if (k) { if (b.rank !== 'main') miniLeft++; if (b.master === 'M10') dlcK++; else baseK++; }
    });
    const baseTotal = bosses.filter((b) => b.master !== 'M10').length;
    const dlcTotal = bosses.filter((b) => b.master === 'M10').length;

    const otherDeaths = deaths.other || 0;
    let totalDeaths = 0, bossDeaths = 0, worstBoss = null, worst = 0, foesWithDeaths = 0;
    bosses.forEach((b) => {
      const n = deaths[b.id] || 0;
      if (n > 0) { bossDeaths += n; foesWithDeaths++; }
      if (n > worst) { worst = n; worstBoss = b; }
    });
    totalDeaths = bossDeaths + otherDeaths;

    const leftSub = killedN === 0
      ? 'The hunt has not yet begun'
      : left === 0
        ? 'The hunt is complete — every foe has fallen'
        : mainLeft > 0
          ? plural(mainLeft, 'main boss', 'main bosses') + ' still stand'
          : plural(miniLeft, 'lesser foe') + ' still stand';
    let deathSub = 'No deaths recorded yet';
    if (totalDeaths > 0) {
      if (worst > 0) deathSub = 'Worst: ' + worstBoss.name + ' · ' + plural(worst, 'death', 'deaths');
      else deathSub = plural(otherDeaths, 'other cause');
      if (worst > 0 && otherDeaths > 0) deathSub += ' · ' + otherDeaths + ' other';
    }
    const huntLine = killedN === 0
      ? 'The hunt has not yet begun — every foe still stands.'
      : left === 0
        ? 'The hunt is complete — every foe has fallen.'
        : killedN + ' of ' + total + ' have fallen. ' + left + ' still stand between you and the Elden Ring.';

    const areaStats = tabs.map((t) => {
      const list = tabsById.get(t.id) || [];
      const slain = list.filter((b) => killed.has(b.id)).length;
      const deathsN = list.reduce((sum, b) => sum + (deaths[b.id] || 0), 0);
      const master = masterById.get(t.master);
      return {
        id: t.id, name: t.name, realm: master ? master.name : '',
        total: list.length, slain, deaths: deathsN, ratio: list.length ? slain / list.length : 0
      };
    });
    const areasCleared = areaStats.filter((a) => a.total > 0 && a.slain === a.total).length;

    const deadliest = bosses
      .filter((b) => (deaths[b.id] || 0) > 0)
      .sort((a, b) => (deaths[b.id] - deaths[a.id]) || (a.order - b.order))
      .slice(0, 5);

    return {
      bosses, tabs, regions, regionById, tabById, masterById, killed, deaths, otherDeaths,
      total, killedN, left, pct, mainK, miniK, mainLeft, miniLeft, baseK, dlcK, baseTotal, dlcTotal,
      totalDeaths, bossDeaths, worstBoss, worst, foesWithDeaths, leftSub, deathSub, huntLine,
      areaStats, areasCleared, deadliest
    };
  }

  /* ------------------------------------------------------------------ Summary sheet */
  function buildSummary(wb, s, cover, now) {
    const ws = wb.addWorksheet('Summary');
    ws.properties.tabColor = { argb: COLOR.gold };
    ws.views = [{ showGridLines: false, zoomScale: 100 }];
    ws.columns = [
      { width: 2.5 }, { width: 17 }, { width: 17 }, { width: 17 }, { width: 17 },
      { width: 17 }, { width: 17 }, { width: 17 }, { width: 17 }, { width: 2.5 }
    ];

    const dateLine = stamp(now).toUpperCase();
    const dead = s.deadliest;
    const hasDead = dead.length > 0;

    const footerDivider = hasDead ? 40 + dead.length : 37;
    const legendRow = footerDivider + 1;
    const attrRow1 = legendRow + 1;
    const attrRow2 = legendRow + 2;
    const quoteRow = legendRow + 3;
    const lastRow = quoteRow;

    const heights = {
      1: 10, 2: 18, 3: 44, 4: 32, 5: 24, 6: 22, 7: 12, 8: 20, 9: 20, 10: 20, 11: 20, 12: 30,
      13: 10, 14: 20, 15: 16, 16: 34, 17: 28, 18: 12, 19: 20, 20: 22,
      36: 12, [footerDivider]: 12, [legendRow]: 22, [attrRow1]: 15, [attrRow2]: 15, [quoteRow]: 26
    };
    for (let r = 21; r <= 35; r++) heights[r] = 19;
    if (hasDead) {
      heights[37] = 20; heights[38] = 22;
      for (let i = 0; i < dead.length; i++) heights[39 + i] = 19;
      heights[39 + dead.length] = 12;
    }

    for (let r = 1; r <= lastRow; r++) {
      paintBand(ws, r, 1, 10, COLOR.ink);
      ws.getRow(r).height = heights[r] || 18;
    }

    /* Hero block (left) */
    mergeCell(ws, 2, 2, 2, 4, 'ELDEN RING  ·  BOSS COMPENDIUM', {
      font: font(UI, 8.5, COLOR.gold, { bold: true }), alignment: align('left')
    });
    mergeCell(ws, 3, 2, 3, 4, 'TARNISHED', {
      font: font(SERIF, 32, COLOR.bone, { bold: true }), alignment: align('left')
    });
    mergeCell(ws, 4, 2, 4, 4, 'COMPENDIUM', {
      font: font(SERIF, 20, COLOR.gold, { bold: true }), alignment: align('left')
    });
    mergeCell(ws, 5, 2, 6, 4,
      "Every foe worth a health bar — from the windswept cliffs of Limgrave to the gilded ruins of the Realm of Shadow. Three hundred and fifty-eight names, one long night's hunt.", {
        font: font(SERIF, 10, COLOR.boneDim, { italic: true }), alignment: align('left', { wrapText: true })
      });
    mergeCell(ws, 7, 2, 7, 4, null, { border: { bottom: edge('thin', COLOR.goldLo) } });
    mergeCell(ws, 8, 2, 8, 4, {
      richText: [
        { font: font(UI, 8, COLOR.gold, { bold: true }), text: 'EXPORTED  ' },
        { font: font(UI, 8, COLOR.boneDim, { bold: true }), text: dateLine }
      ]
    }, { alignment: align('left') });
    mergeCell(ws, 9, 2, 9, 4, s.total + ' bosses  ·  15 areas  ·  ' + s.baseTotal + ' base game  ·  ' + s.dlcTotal + ' Shadow of the Erdtree', {
      font: font(UI, 8.5, COLOR.boneDim), alignment: align('left')
    });
    mergeCell(ws, 10, 2, 11, 4, s.huntLine, {
      font: font(SERIF, 10, COLOR.boneDim, { italic: true }), alignment: align('left', { wrapText: true })
    });

    if (cover) {
      const imageId = wb.addImage({ base64: cover, extension: 'jpeg' });
      ws.addImage(imageId, { tl: { col: 4, row: 1 }, br: { col: 9, row: 12 } });
    }

    /* Hunt at a glance */
    mergeCell(ws, 14, 2, 14, 9, 'THE HUNT AT A GLANCE', {
      font: font(UI, 9, COLOR.gold, { bold: true }), alignment: align('left')
    });
    const tiles = [
      { c1: 2, c2: 3, label: 'SLAIN', value: fmt(s.killedN), color: COLOR.crimsonHi, sub: s.pct + '% of the hunt · ' + s.mainK + ' main · ' + s.miniK + ' mini' },
      { c1: 4, c2: 5, label: 'STILL STANDING', value: fmt(s.left), color: COLOR.bone, sub: s.leftSub },
      { c1: 6, c2: 7, label: 'DEATHS', value: fmt(s.totalDeaths), color: COLOR.crimsonHi, sub: s.deathSub },
      { c1: 8, c2: 9, label: 'COMPLETION', value: s.pct + '%', color: COLOR.goldHi, sub: 'Base ' + s.baseK + '/' + s.baseTotal + ' · DLC ' + s.dlcK + '/' + s.dlcTotal }
    ];
    tiles.forEach((t) => {
      const side = { left: edge('thin', COLOR.goldLine), right: edge('thin', COLOR.goldLine) };
      mergeCell(ws, 15, t.c1, 15, t.c2, t.label, {
        font: font(UI, 8, COLOR.gold, { bold: true }), fill: fill(COLOR.char),
        alignment: align('left', { indent: 1 }),
        border: { top: edge('medium', COLOR.gold), left: side.left, right: side.right }
      });
      mergeCell(ws, 16, t.c1, 16, t.c2, t.value, {
        font: font(SERIF, 22, t.color, { bold: true }), fill: fill(COLOR.char),
        alignment: align('left', { indent: 1 }), border: { left: side.left, right: side.right }
      });
      mergeCell(ws, 17, t.c1, 17, t.c2, t.sub, {
        font: font(UI, 8, COLOR.ash), fill: fill(COLOR.char),
        alignment: align('left', { indent: 1, wrapText: true }),
        border: { left: side.left, right: side.right, bottom: edge('thin', COLOR.goldLine) }
      });
    });

    /* Progress by area */
    mergeCell(ws, 19, 2, 19, 6, 'PROGRESS BY AREA', {
      font: font(UI, 9, COLOR.gold, { bold: true }), alignment: align('left')
    });
    mergeCell(ws, 19, 7, 19, 9, s.areasCleared + ' of ' + s.areaStats.length + ' areas cleared', {
      font: font(UI, 8, COLOR.ashDim), alignment: align('right')
    });

    const headFill = fill(COLOR.umber);
    const headBottom = { bottom: edge('medium', COLOR.goldLo) };
    const headBase = { font: font(UI, 8, COLOR.gold, { bold: true }), fill: headFill, border: headBottom };
    const head = (c1, c2, label, horizontal, extra) => mergeCell(ws, 20, c1, 20, c2, label, Object.assign({}, headBase, {
      alignment: align(horizontal, Object.assign({ indent: horizontal === 'left' ? 1 : 0 }, extra || {}))
    }));
    head(2, 3, 'AREA', 'left');
    head(4, 4, 'REALM', 'left');
    head(5, 5, 'BOSSES', 'center');
    head(6, 6, 'SLAIN', 'center');
    head(7, 7, 'DEATHS', 'center');
    head(8, 8, 'COMPLETION', 'left');
    head(9, 9, 'PROGRESS', 'left');

    s.areaStats.forEach((a, i) => {
      const row = 21 + i;
      const bg = i % 2 === 0 ? COLOR.rowA : COLOR.rowB;
      const hair = { bottom: edge('hair', COLOR.hair) };
      const base = { fill: fill(bg), border: hair };
      mergeCell(ws, row, 2, row, 3, {
        richText: [
          { font: font(UI, 8, COLOR.gold, { bold: true }), text: ROMAN[a.id] + '  ' },
          { font: font(SERIF, 9.5, COLOR.bone, { bold: true }), text: a.name }
        ]
      }, Object.assign({ alignment: align('left', { indent: 1 }) }, base));
      setCell(ws, row, 4, a.realm, Object.assign({
        font: font(UI, 8.5, /shadow/i.test(a.realm) ? 'FFD0A096' : COLOR.ash),
        alignment: align('left', { indent: 1 })
      }, base));
      setCell(ws, row, 5, a.total, Object.assign({
        font: font(UI, 9.5, COLOR.boneDim), alignment: align('center')
      }, base));
      setCell(ws, row, 6, a.slain, Object.assign({
        font: font(UI, 9.5, a.slain > 0 ? COLOR.goldHi : COLOR.ashDim, { bold: a.slain > 0 }),
        alignment: align('center')
      }, base));
      setCell(ws, row, 7, a.deaths, Object.assign({
        font: font(UI, 9.5, a.deaths > 0 ? COLOR.crimsonHi : COLOR.ashDim, { bold: a.deaths > 0 }),
        alignment: align('center')
      }, base));
      setCell(ws, row, 8, a.ratio, {
        font: font(UI, 9.5, COLOR.bone, { bold: true }), fill: fill(bg), border: hair,
        alignment: align('left', { indent: 1 }), numFmt: '0%'
      });
      const filled = a.slain === 0 ? 0 : Math.max(1, Math.round(a.ratio * BAR_BLOCKS));
      setCell(ws, row, 9, {
        richText: [
          { font: font(SYMBOL, 8.5, COLOR.gold), text: '■'.repeat(filled) },
          { font: font(SYMBOL, 8.5, COLOR.barEmpty), text: '■'.repeat(BAR_BLOCKS - filled) }
        ]
      }, Object.assign({
        alignment: align('left', { indent: 1 })
      }, base));
    });

    /* Deadliest foes */
    if (hasDead) {
      mergeCell(ws, 37, 2, 37, 5, 'DEADLIEST FOES', {
        font: font(UI, 9, COLOR.gold, { bold: true }), alignment: align('left')
      });
      mergeCell(ws, 37, 6, 37, 9, 'Top ' + dead.length + ' by deaths logged', {
        font: font(UI, 8, COLOR.ashDim), alignment: align('right')
      });
      const dh = (c1, c2, label, horizontal) => mergeCell(ws, 38, c1, 38, c2, label, Object.assign({}, headBase, {
        alignment: align(horizontal, { indent: horizontal === 'left' ? 1 : 0 })
      }));
      dh(2, 5, 'BOSS', 'left');
      dh(6, 6, 'DEATHS', 'center');
      dh(7, 9, 'AREA', 'left');
      dead.forEach((b, i) => {
        const row = 39 + i;
        const bg = i % 2 === 0 ? COLOR.rowA : COLOR.rowB;
        const base = { fill: fill(bg), border: { bottom: edge('hair', COLOR.hair) } };
        mergeCell(ws, row, 2, row, 5, b.name, Object.assign({
          font: font(SERIF, 9.5, b.master === 'M10' ? COLOR.dlcInk : COLOR.bone, { bold: true }),
          alignment: align('left', { indent: 1 })
        }, base));
        setCell(ws, row, 6, s.deaths[b.id] || 0, Object.assign({
          font: font(UI, 9.5, COLOR.crimsonHi, { bold: true }), alignment: align('center')
        }, base));
        const tab = s.tabById.get(b.tab);
        mergeCell(ws, row, 7, row, 9, ROMAN[b.tab] + ' · ' + (tab ? tab.name : ''), Object.assign({
          font: font(UI, 8.5, COLOR.ash), alignment: align('left', { indent: 1 })
        }, base));
      });
    }

    /* Footer */
    mergeCell(ws, footerDivider, 2, footerDivider, 9, null, { border: { bottom: edge('thin', COLOR.goldLo) } });
    mergeCell(ws, legendRow, 2, legendRow, 9, {
      richText: [
        { font: font(UI, 8, COLOR.gold, { bold: true }), text: 'LEGEND   ' },
        { font: font(UI, 8, COLOR.crimsonInk, { bold: true }), text: 'Slain' },
        { font: font(UI, 8, COLOR.ash), text: ' is stamped in crimson in the Boss Ledger   ·   ' },
        { font: font(UI, 8, COLOR.goldHi, { bold: true }), text: 'Main bosses' },
        { font: font(UI, 8, COLOR.ash), text: ' carry a gilded name   ·   ' },
        { font: font(UI, 8, COLOR.dlcInk, { bold: true }), text: 'DLC' },
        { font: font(UI, 8, COLOR.ash), text: ' marks Shadow of the Erdtree   ·   Filter arrows live in the Boss Ledger header.' }
      ]
    }, { alignment: align('left') });
    mergeCell(ws, attrRow1, 2, attrRow1, 9, 'An unofficial, fan-made compendium. Not affiliated with or endorsed by FromSoftware or Bandai Namco Entertainment.', {
      font: font(UI, 7.5, COLOR.ashDim), alignment: align('left')
    });
    mergeCell(ws, attrRow2, 2, attrRow2, 9, 'Elden Ring and Shadow of the Erdtree © FromSoftware, Inc. / Bandai Namco Entertainment. All boss names, locations and game imagery belong to their respective owners.', {
      font: font(UI, 7.5, COLOR.ashDim), alignment: align('left')
    });
    mergeCell(ws, quoteRow, 2, quoteRow, 9, 'Rise, Tarnished. The Lands Between are not finished with you yet.', {
      font: font(SERIF, 10, COLOR.gold, { italic: true }), alignment: align('left')
    });

    ws.pageSetup = {
      orientation: 'portrait', paperSize: 9, fitToPage: true, fitToWidth: 1, fitToHeight: 1,
      horizontalCentered: true, printArea: 'B1:I' + lastRow,
      margins: { left: 0.3, right: 0.3, top: 0.4, bottom: 0.4, header: 0.2, footer: 0.2 }
    };
  }

  /* ------------------------------------------------------------------ Boss Ledger sheet */
  function buildLedger(wb, s, now, guides, routes) {
    const ws = wb.addWorksheet('Boss Ledger');
    ws.properties.tabColor = { argb: COLOR.goldLo };
    ws.columns = [
      { width: 8, hidden: true }, { width: 6 }, { width: 38 }, { width: 14.5 }, { width: 7.5 },
      { width: 15 }, { width: 7.5 }, { width: 34 }, { width: 28 }, { width: 26 }, { width: 10 },
      { width: 11 }, { width: 6 }, { width: 82 }, { width: 52 }, { width: 66 }, { width: 66 }
    ];

    const bosses = s.bosses.slice().sort((a, b) => a.order - b.order);
    const dataStart = 4;
    const dataEnd = dataStart + bosses.length - 1;
    const otherRow = dataEnd + 1;
    const totalRow = otherRow + 1;
    const LAST = 17;

    for (let r = 1; r <= totalRow; r++) paintBand(ws, r, 1, LAST, COLOR.ink);
    ws.getRow(1).height = 30;
    ws.getRow(2).height = 18;
    ws.getRow(3).height = 26;

    const dateLine = stamp(now).toUpperCase();
    mergeCell(ws, 1, 2, 1, 6, 'THE LEDGER OF FOES', {
      font: font(SERIF, 16, COLOR.goldHi, { bold: true }), alignment: align('left')
    });
    mergeCell(ws, 1, 7, 1, LAST, bosses.length + ' BOSSES  ·  EXPORTED ' + dateLine, {
      font: font(UI, 8, COLOR.ash), alignment: align('right')
    });
    mergeCell(ws, 2, 2, 2, LAST, 'Slain foes are stamped in crimson, main bosses carry a gilded name, and every filter arrow works from the header row — with directions, preparation and kill guides for every foe.', {
      font: font(SERIF, 9, COLOR.ash, { italic: true }), alignment: align('left')
    });

    const headers = [
      [1, 'ID', 'center'], [2, '#', 'center'], [3, 'Boss', 'left'], [4, 'Status', 'center'],
      [5, 'Deaths', 'center'], [6, 'Type', 'left'], [7, 'Rank', 'center'], [8, 'Area', 'left'],
      [9, 'Location', 'left'], [10, 'Region', 'left'], [11, 'Runes', 'right'], [12, 'Difficulty', 'center'],
      [13, 'DLC', 'center'], [14, 'Tip / Note', 'left'], [15, 'Preparation', 'left'], [16, 'How to kill', 'left'],
      [17, 'How to get there', 'left']
    ];
    const headStyle = {
      font: font(UI, 8, COLOR.goldHi, { bold: true }), fill: fill(COLOR.umber),
      border: { bottom: edge('medium', COLOR.gold), top: edge('thin', COLOR.goldLine) }
    };
    headers.forEach(([col, label, horizontal]) => {
      setCell(ws, 3, col, label, Object.assign({}, headStyle, {
        alignment: align(horizontal, { indent: horizontal === 'left' ? 1 : 0 })
      }));
    });

    const hair = { bottom: edge('hair', COLOR.hair) };
    const thinGoldTop = { top: edge('thin', COLOR.goldLine), bottom: edge('hair', COLOR.hair) };

    bosses.forEach((b, i) => {
      const row = dataStart + i;
      const g = guides[b.name] || {};
      const prep = g.prep || '';
      const kill = g.kill || '';
      const route = routes[b.id] || '';
      const guideLines = Math.max(1, Math.ceil(prep.length / 58), Math.ceil(kill.length / 74), Math.ceil(route.length / 64));
      ws.getRow(row).height = Math.max(21, guideLines * 11.5 + 6);
      const killed = s.killed.has(b.id);
      const main = b.rank === 'main';
      const bg = killed ? COLOR.rowKilled : (i % 2 === 0 ? COLOR.rowA : COLOR.rowB);
      const base = { fill: fill(bg), border: hair };
      const d = s.deaths[b.id] || 0;
      const tab = s.tabById.get(b.tab);
      const reg = s.regionById.get(b.region);

      setCell(ws, row, 1, b.id, Object.assign({ font: font(UI, 8, COLOR.ashDim) }, base));
      setCell(ws, row, 2, String(b.n).padStart(3, '0'), Object.assign({
        font: font(UI, 8, COLOR.ashDim), alignment: align('center')
      }, base));
      setCell(ws, row, 3, b.name, Object.assign({
        font: font(SERIF, 10, killed ? COLOR.killName : (main ? COLOR.goldHi : COLOR.bone), { bold: true }),
        alignment: align('left', { indent: 1 })
      }, base));
      setCell(ws, row, 4, killed ? 'Slain' : 'Still standing', Object.assign({
        font: font(UI, 9, killed ? COLOR.crimsonInk : COLOR.ashDim, { bold: killed }),
        alignment: align('center')
      }, base, killed ? { fill: fill(COLOR.crimsonSoft) } : null));
      setCell(ws, row, 5, d, Object.assign({
        font: font(UI, 9, d > 0 ? COLOR.crimsonHi : COLOR.ashDim, { bold: d > 0 }),
        alignment: align('center'), numFmt: '0'
      }, base, d > 0 ? { fill: fill(COLOR.crimsonSoft) } : null));
      setCell(ws, row, 6, b.type, Object.assign({
        font: font(UI, 8.5, main ? COLOR.gold : COLOR.ash), alignment: align('left', { indent: 1 })
      }, base));
      setCell(ws, row, 7, main ? 'Main' : 'Mini', Object.assign({
        font: font(UI, 8, main ? COLOR.goldHi : COLOR.ashDim, { bold: main }), alignment: align('center')
      }, base));
      setCell(ws, row, 8, ROMAN[b.tab] + ' · ' + (tab ? tab.name : ''), Object.assign({
        font: font(UI, 8.5, killed ? COLOR.ash : COLOR.boneDim), alignment: align('left', { indent: 1 })
      }, base));
      setCell(ws, row, 9, b.location, Object.assign({
        font: font(UI, 8.5, killed ? COLOR.ash : COLOR.boneDim), alignment: align('left', { indent: 1 })
      }, base));
      setCell(ws, row, 10, reg ? reg.name : '', Object.assign({
        font: font(UI, 8.5, COLOR.ash), alignment: align('left', { indent: 1 })
      }, base));
      if (b.runes) {
        setCell(ws, row, 11, b.runes, Object.assign({
          font: font(UI, 9, COLOR.bone), alignment: align('right', { indent: 1 }), numFmt: '#,##0'
        }, base));
      } else {
        setCell(ws, row, 11, '—', Object.assign({
          font: font(UI, 9, COLOR.ashDim), alignment: align('right', { indent: 1 })
        }, base));
      }
      const filledStars = Math.max(0, Math.min(5, Math.round(Number(b.diff) || 0)));
      setCell(ws, row, 12, {
        richText: [
          { font: font(SYMBOL, 9.5, COLOR.gold), text: '★'.repeat(filledStars) },
          { font: font(SYMBOL, 9.5, COLOR.barEmpty), text: '☆'.repeat(5 - filledStars) }
        ]
      }, Object.assign({ alignment: align('center') }, base));
      setCell(ws, row, 13, b.master === 'M10' ? 'DLC' : '', Object.assign({
        font: font(UI, 7.5, COLOR.dlcInk, { bold: true }), alignment: align('center')
      }, base, b.master === 'M10' ? { fill: fill(COLOR.dlcSoft) } : null));
      setCell(ws, row, 14, b.tip && b.tip.note ? b.tip.note : '', Object.assign({
        font: font(UI, 8.5, killed ? COLOR.ashDim : COLOR.ash), alignment: align('left', { indent: 1 })
      }, base));
      setCell(ws, row, 15, prep, Object.assign({
        font: font(UI, 8.5, killed ? COLOR.ashDim : COLOR.boneDim),
        alignment: align('left', { indent: 1, wrapText: true })
      }, base));
      setCell(ws, row, 16, kill, Object.assign({
        font: font(UI, 8.5, killed ? COLOR.ashDim : COLOR.bone),
        alignment: align('left', { indent: 1, wrapText: true })
      }, base));
      setCell(ws, row, 17, route, Object.assign({
        font: font(UI, 8.5, killed ? COLOR.ashDim : COLOR.boneDim),
        alignment: align('left', { indent: 1, wrapText: true })
      }, base));
    });

    /* Other causes + totals footer */
    ws.getRow(otherRow).height = 21;
    const otherBg = 'FF130F0B';
    for (let c = 1; c <= LAST; c++) {
      setCell(ws, otherRow, c, undefined, { fill: fill(otherBg), border: thinGoldTop });
    }
    setCell(ws, otherRow, 1, 'other', { font: font(UI, 8, COLOR.ashDim) });
    setCell(ws, otherRow, 3, 'Other causes (falls, traps, ambushes…)', {
      font: font(SERIF, 9.5, COLOR.ash, { italic: true }), alignment: align('left', { indent: 1 })
    });
    setCell(ws, otherRow, 5, s.otherDeaths, {
      font: font(UI, 9, s.otherDeaths > 0 ? COLOR.crimsonHi : COLOR.ashDim, { bold: s.otherDeaths > 0 }),
      alignment: align('center'), numFmt: '0',
      fill: fill(s.otherDeaths > 0 ? COLOR.crimsonSoft : otherBg), border: thinGoldTop
    });
    mergeCell(ws, otherRow, 15, otherRow, 16, 'Non-boss deaths logged with the death tracker.', {
      font: font(UI, 8, COLOR.ashDim, { italic: true }), alignment: align('left', { indent: 1 })
    });

    ws.getRow(totalRow).height = 24;
    mergeCell(ws, totalRow, 2, totalRow, LAST, {
      richText: [
        { font: font(UI, 8, COLOR.gold, { bold: true }), text: 'LEDGER TOTALS   ' },
        { font: font(UI, 8.5, COLOR.boneDim), text: fmt(s.killedN) + ' of ' + s.total + ' slain  ·  ' + fmt(s.left) + ' still standing  ·  ' + fmt(s.totalDeaths) + ' deaths logged' }
      ]
    }, {
      fill: fill(COLOR.ink), border: { top: edge('thin', COLOR.goldLine) }, alignment: align('left')
    });

    ws.autoFilter = 'B3:Q' + dataEnd;
    ws.views = [{ state: 'frozen', xSplit: 3, ySplit: 3, showGridLines: false, zoomScale: 90 }];
    ws.pageSetup = {
      orientation: 'landscape', paperSize: 9, fitToPage: true, fitToWidth: 1, fitToHeight: 0,
      printTitlesRow: '1:3', printArea: 'A1:Q' + totalRow,
      margins: { left: 0.3, right: 0.3, top: 0.4, bottom: 0.4, header: 0.2, footer: 0.2 }
    };
  }

  function buildWorkbook(opts) {
    const ExcelJS = opts && opts.ExcelJS;
    if (!ExcelJS) throw new Error('ExcelJS is not loaded');
    const data = opts.data;
    if (!data || !Array.isArray(data.bosses) || !data.bosses.length) throw new Error('Missing boss data');
    const now = opts.now instanceof Date ? opts.now : new Date();
    const s = readState(data, opts.state || {});
    const wb = new ExcelJS.Workbook();
    wb.creator = 'Tarnished Compendium';
    wb.lastModifiedBy = 'Tarnished Compendium';
    wb.created = now;
    wb.modified = now;
    wb.title = 'Tarnished Compendium — Elden Ring Boss Compendium';
    wb.subject = 'Boss hunt ledger: ' + s.killedN + ' of ' + s.total + ' slain, ' + s.totalDeaths + ' deaths logged';
    wb.description = 'Exported from Tarnished Compendium, an offline fan-made Elden Ring boss compendium. Unofficial fan project.';
    wb.keywords = 'Elden Ring, Shadow of the Erdtree, boss checklist, ledger';
    const guides = (opts && opts.guides) || global.ER_GUIDES || {};
    const routes = (opts && opts.routes) || global.ER_ROUTES || {};
    buildSummary(wb, s, opts.cover || '', now);
    buildLedger(wb, s, now, guides, routes);
    return wb;
  }

  global.ERExport = { buildWorkbook, readState };
})(typeof window !== 'undefined' ? window : globalThis);
