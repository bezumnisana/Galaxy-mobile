const T = window.__TAURI__, inv = (c, a) => (T ? T.core.invoke(c, a) : Promise.resolve()), $ = s => document.querySelector(s), $$ = s => document.querySelectorAll(s);
const J = (k, d) => { try { return JSON.parse(localStorage[k]); } catch { return d; } };
const ENG = { yandex: ['y', 'https://yandex.ru/search/?text='], google: ['g', 'https://www.google.com/search?q='], ddg: ['d', 'https://duckduckgo.com/?kae=d&q='] };
const ico = (k, s = 24) => `<svg width="${s}" height="${s}"><use href="#${ENG[k][0]}"/></svg>`;
const sv = (d, f) => `<svg viewBox="0 0 24 24" width="17" height="17" fill="${f ? 'currentColor' : 'none'}" stroke="${f ? 'none' : 'currentColor'}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
const IC = { back: sv('<path d="M19 12H5M12 5l-7 7 7 7"/>'), forward: sv('<path d="M5 12h14M12 5l7 7-7 7"/>'), reload: sv('<path d="M21 12a9 9 0 1 1-3-6.7M21 4v5h-5"/>'),
  home: sv('<path d="M3 11l9-8 9 8M5 10v10h5v-6h4v6h5V10"/>'), full: sv('<path d="M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5"/>'), dl: sv('<path d="M12 4v11M7 11l5 5 5-5M5 20h14"/>'),
  x: sv('<path d="M6 6l12 12M18 6L6 18"/>'), plus: sv('<path d="M12 5v14M5 12h14"/>'), folder: sv('<path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/>'),
  menu: sv('<circle cx="12" cy="5" r="1.9"/><circle cx="12" cy="12" r="1.9"/><circle cx="12" cy="19" r="1.9"/>', 1) };
const PRE = { white: { accent: '#cfd6ff', diskColor: '#ffffff', tint: '#000000', text: '#eef0fa', glass: .45 }, glass: { accent: '#ffffff', diskColor: '#ffffff', tint: '#ffffff', text: '#ffffff', glass: .12 },
  neon: { accent: '#ff4fd8', diskColor: '#ff7ae6', tint: '#14001a', text: '#ffe6fb', glass: .5 }, ice: { accent: '#5ec8ff', diskColor: '#9fe3ff', tint: '#00121a', text: '#e6f7ff', glass: .5 }, gold: { accent: '#ffb347', diskColor: '#ffd9a0', tint: '#1a1000', text: '#fff3e0', glass: .5 } };
const DEF = { engine: 'google', bgMode: 'anim', bgUrl: '', diskColor: '#ffffff', speed: 30, glass: .45, blur: 14, accent: '#cfd6ff', tint: '#000000', text: '#eef0fa', rad: 14, tabw: 200, lite: false, saveHist: true, suggest: true,
  order: ['back', 'forward', 'reload', 'home', 'full', 'url', 'tr', 'dl'], off: [] };
let cfg = { ...DEF, ...J('cfg', {}) }, hist = J('hist', []), qs = J('qs', []);
const save = () => { try { localStorage.cfg = JSON.stringify(cfg); } catch { alert('Файл слишком большой'); } };
const keep = () => { localStorage.hist = JSON.stringify(hist); localStorage.qs = JSON.stringify(qs); };

let tabs = [], active = null, n = 0; const cur = () => tabs.find(t => t.id === active);
const norm = v => /^https?:\/\//.test(v) ? (cfg.https ? v.replace(/^http:/, 'https:') : v) : (!/\s/.test(v) && v.includes('.')) ? 'https://' + v : ENG[cfg.engine][1] + encodeURIComponent(v);
const pageCfg = () => JSON.stringify({ glass: cfg.glass, blur: cfg.blur, lite: cfg.lite, color: cfg.diskColor, rt: cfg.resTint, ra: cfg.resAlpha, pb: cfg.pageBlur ? cfg.blur : 0, z: +cfg.pageZoom || 1, nt: !!cfg.newTabLinks, ab: cfg.adblock !== false, bm: cfg.bgMode, dm: cfg.darkSites !== false });
const restore = () => inv('show_tab', { id: cur() && cur().open ? active : '' });

async function load(t, v, eng) {
  let url = norm(v);
  if (eng && !/^https?:\/\//.test(v)) url = ENG[eng][1] + encodeURIComponent(v);
  if (!t.priv && cfg.saveHist && /\s|^[^.]+$/.test(v)) { qs = [v, ...qs.filter(x => x !== v)].slice(0, 50); hist = [{ q: v, t: Date.now() }, ...hist.filter(h => h.q !== v)].slice(0, 300); keep(); fillQs(); }
  if (!t.open) { try { await inv('open_tab', { id: t.id, url, cfg: pageCfg(), incog: t.priv }); t.open = true; } catch (er) { alert('Ошибка открытия вкладки: ' + er); return; } }
  else await inv('tab_eval', { id: t.id, js: `location.href=${JSON.stringify(url)}` });
  t.url = url; addHist(t, url); await activate(t.id);
}
function closeTab(id) {
  const t = tabs.find(x => x.id === id); if (t && t.open) inv('close_tab', { id });
  tabs = tabs.filter(x => x !== t); if (!tabs.length) return newTab();
  if (active === id) activate(tabs[tabs.length - 1].id); else renderTabs();
}
function renderTabs() {
  const box = $('#tabs'); box.textContent = '';
  tabs.forEach(t => {
    const d = document.createElement('div'); d.className = 'tab' + (t.id === active ? ' on' : '') + (t.priv ? ' priv' : '');
    let h = t.priv ? 'Инкогнито' : 'Galaxy'; try { if (t.url) h = new URL(t.url).hostname.replace(/^www\./, ''); } catch {} const qq = qOf(t.url); if (qq) h = qq;
    const i = document.createElement('i'); i.textContent = t.priv ? '◐' : h[0].toUpperCase();
    const s = document.createElement('span'); s.textContent = h;
    const x = document.createElement('button'); x.innerHTML = IC.x; x.style.cssText = 'padding:0 6px;background:none'; x.onclick = e => { e.stopPropagation(); closeTab(t.id); };
    d.onclick = () => activate(t.id); d.oncontextmenu = e => { e.preventDefault(); tabCtx(e, t); }; d.append(i, s, x); box.append(d);
  });
  const p = document.createElement('button'); p.innerHTML = IC.plus; p.title = 'Новая вкладка'; p.onclick = () => newTab(); box.append(p);
}

function fillQs() { $('#qs').textContent = ''; if (!cfg.suggest) return; qs.forEach(q => { const o = document.createElement('option'); o.value = q; $('#qs').append(o); }); }
const clear = () => { hist = []; qs = []; keep(); fillHist(); fillQs(); };
$('#clr').onclick = clear;

const q = $('#q');
q.onkeydown = e => { if (e.key === 'Enter' && q.value.trim()) { load(cur(), q.value.trim()); q.value = ''; } };
const ev = js => { const t = cur(); if (t && t.open) inv('tab_eval', { id: t.id, js }); };
const BTN = { back: [IC.back, () => ev('history.back()')], forward: [IC.forward, () => ev('history.forward()')], reload: [IC.reload, () => ev('location.reload()')],
  full: [IC.full, () => inv('fullscreen')],
  dl: [IC.dl, e => { e.stopPropagation(); toggleDl(); }],
  home: [IC.home, () => { const t = cur(); if (t && t.open) { inv('close_tab', { id: t.id }); t.open = false; t.url = ''; } activate(active); }] };
const NAMES = { back: 'Назад', forward: 'Вперёд', reload: 'Обновить', home: 'Домой', full: 'Во весь экран', dl: 'Загрузки', url: 'Адресная строка' };
function renderBar() {
  const nav = $('#nav'); nav.textContent = '';
  cfg.order.filter(k => !cfg.off.includes(k)).forEach(k => {
    if (k === 'url') { const i = document.createElement('input'); i.id = 'url'; i.type = 'text'; i.placeholder = 'Поиск или адрес'; i.value = cur() ? disp(cur().url) : '';
      i.onkeydown = e => { if (e.key === 'Enter' && i.value.trim()) load(cur(), i.value.trim()); }; nav.append(i); }
    else { const b = document.createElement('button'); b.innerHTML = BTN[k][0]; b.title = NAMES[k]; b.onclick = BTN[k][1]; nav.append(b); }
  });
  const m = document.createElement('button'); m.id = 'mb'; m.innerHTML = IC.menu; m.title = 'Меню'; m.onclick = e => { e.stopPropagation(); toggleMenu(); }; nav.append(m);
}
document.addEventListener('click', () => { if (!$('#menu').hidden) toggleMenu(false); });
$$('[data-x]').forEach(b => b.onclick = () => panel(null)); $$('[data-s]').forEach(b => b.onclick = () => sec(b.dataset.s));
$$('[data-p]').forEach(b => b.onclick = () => { Object.assign(cfg, PRE[b.dataset.p]); save(); sync(); apply(); });

let rt; addEventListener('resize', () => { clearTimeout(rt); rt = setTimeout(() => renderBg(true), 250); });
document.addEventListener('visibilitychange', () => document.body.classList.toggle('hid', document.hidden));

function sendRect() { const b = $('#content').getBoundingClientRect(); inv('set_rect', { x: b.left, y: b.top, w: b.width, h: b.height }); }
new ResizeObserver(sendRect).observe($('#content'));
const sync = () => $$('[data-k]').forEach(el => el.sync());
$$('[data-k]').forEach(el => {
  const k = el.dataset.k, chk = el.type === 'checkbox';
  el.sync = () => { chk ? el.checked = cfg[k] : el.value = cfg[k]; }; el.sync();
  el.onchange = el.oninput = () => { cfg[k] = chk ? el.checked : el.type === 'range' ? +el.value : el.value; save(); apply(); };
});
function renderOrder() {
  const box = $('#order'); box.textContent = '';
  cfg.order.forEach((k, i) => {
    const d = document.createElement('div'), c = document.createElement('input'), s = document.createElement('b');
    c.type = 'checkbox'; c.checked = !cfg.off.includes(k); s.textContent = NAMES[k];
    c.onchange = () => { cfg.off = c.checked ? cfg.off.filter(x => x !== k) : [...cfg.off, k]; save(); renderBar(); setTimeout(sendRect, 30); };
    const mv = (l, dl) => { const b = document.createElement('button'); b.textContent = l;
      b.onclick = () => { const j = i + dl; if (j < 0 || j >= cfg.order.length) return; [cfg.order[i], cfg.order[j]] = [cfg.order[j], cfg.order[i]]; save(); apply(); }; return b; };
    d.append(c, s, mv('▲', -1), mv('▼', 1)); box.append(d);
  });
}
$('#bgFile').onchange = e => { const f = e.target.files[0]; if (!f) return; const r = new FileReader(); r.onload = () => { cfg.bgUrl = r.result; cfg.bgMode = 'image'; save(); sync(); apply(); }; r.readAsDataURL(f); };
$('#exp').onclick = () => $('#io').value = JSON.stringify(cfg);
$('#imp').onclick = () => { try { cfg = { ...DEF, ...JSON.parse($('#io').value) }; save(); sync(); apply(); } catch { alert('Неверный JSON'); } };
$('#reset').onclick = () => { cfg = { ...DEF }; save(); sync(); apply(); };

let mine = J('mine', {}); const KEYS = ['accent', 'diskColor', 'tint', 'text', 'glass', 'blur', 'rad', 'tabw', 'speed', 'bgMode'];
function renderMine() {
  const b = $('#mine'); b.textContent = '';
  Object.entries(mine).forEach(([nm, v]) => { const d = document.createElement('div'); d.style.cssText = 'display:flex;gap:4px;margin:3px 0';
    const a = document.createElement('button'); a.textContent = nm; a.style.flex = 1; a.onclick = () => { Object.assign(cfg, v); save(); sync(); apply(); };
    const x = document.createElement('button'); x.innerHTML = IC.x; x.onclick = () => { delete mine[nm]; localStorage.mine = JSON.stringify(mine); renderMine(); }; d.append(a, x); b.append(d); });
}
$('#ms').onclick = () => { const nm = $('#mn').value.trim(); if (!nm) return; mine[nm] = Object.fromEntries(KEYS.map(k => [k, cfg[k]])); localStorage.mine = JSON.stringify(mine); $('#mn').value = ''; renderMine(); };

T && T.event.listen('nav', e => {
  const [id, u] = e.payload, t = tabs.find(x => x.id === id);
  if (t) { t.url = u; if (t.orig && !/translate\.(goog|google)/.test(u)) t.orig = ''; addHist(t, u); if (id === active) { const i = $('#url'); if (i) i.value = disp(u); } renderTabs(); }
});

const D2 = { font: 'Segoe UI', fontCustom: '', fps: 30, pause: true, pageBlur: false, resTint: '#000000', resAlpha: .55, clearExit: false, titleFont: 'Comic Sans MS' };
Object.assign(DEF, D2); cfg = { ...D2, ...cfg }; if (!cfg.order.includes('full')) cfg.order.splice(4, 0, 'full'); sync();
let dls = J('dls', []), zoom = 1, kind = 'hist';
const side = k => { kind = k; panel('hist'); };
$('#hs').oninput = $('#hr').onchange = fillHist;
$('#clr').onclick = () => { if (kind === 'dl') { dls = []; localStorage.dls = '[]'; } else clear(); fillHist(); };
$('#clr3').onclick = () => { const r = +$('#cr').value; if (!r) clear(); else { hist = hist.filter(h => Date.now() - (h.t || 0) > r); keep(); } fillHist(); };
addEventListener('beforeunload', () => { if (cfg.clearExit) { localStorage.hist = '[]'; localStorage.qs = '[]'; } });
const menuItems = () => [['Новая вкладка', 'Ctrl+T', () => newTab()], ['Новая приватная вкладка', 'Ctrl+Shift+P', () => newTab(true)], null,
  ['Журнал', 'Ctrl+H', () => side('hist')], ['Загрузки', 'Ctrl+J', () => side('dl')], null,
  ['Печать…', 'Ctrl+P', () => { ev('window.print()'); restore(); }],
  ['Найти на странице…', 'Ctrl+F', () => { const s = prompt('Найти на странице:'); if (s) ev('window.find(' + JSON.stringify(s) + ')'); restore(); }], ['zoom'], null,
  ['На весь экран', 'F11', () => { inv('fullscreen'); restore(); }], ['Настройки', '', () => panel('settings')]];
function toggleMenu(force) {
  const m = $('#menu'), open = force === undefined ? m.hidden : force; m.hidden = !open; if (!open) { restore(); return; }
  m.textContent = '';
  menuItems().forEach(it => {
    if (!it) { m.append(document.createElement('hr')); return; }
    const d = document.createElement('div');
    if (it[0] === 'zoom') { d.innerHTML = `<span>Масштаб</span><span class="z"><b data-z="-1">−</b> ${Math.round(zoom * 100)}% <b data-z="1">+</b></span>`;
      d.onclick = e => { e.stopPropagation(); const z = e.target.dataset.z; if (z) { zoom = Math.min(3, Math.max(.3, +(zoom + z * .1).toFixed(1))); ev(`document.documentElement.style.zoom=${zoom}`); toggleMenu(true); } }; }
    else { d.innerHTML = `<span>${it[0]}</span><i>${it[1]}</i>`; d.onclick = () => { m.hidden = true; it[2](); }; }
    m.append(d);
  });
  inv('show_tab', { id: '' });
}
const FF = document.createElement('style'); document.head.append(FF);
const loadFont = () => { if (localStorage.fd) FF.textContent = `@font-face{font-family:GalaxyCustom;src:url(${localStorage.fd})}`; }; loadFont();
$('#fontFile').onchange = e => { const f = e.target.files[0]; if (!f) return; const r = new FileReader();
  r.onload = () => { try { localStorage.fd = r.result; } catch { alert('Файл шрифта слишком большой'); return; } loadFont(); cfg.fontCustom = 'GalaxyCustom'; save(); sync(); apply(); }; r.readAsDataURL(f); };
const CMD = { newtab: () => newTab(), priv: () => newTab(true), close: () => closeTab(active), hist: () => side('hist'), dl: () => side('dl'), url: () => { panel(null); const u = $('#url'); u && u.focus(); } };
document.addEventListener('keydown', e => { const k = e.key.toLowerCase(), c = e.ctrlKey;
  if (e.key === 'F11') { e.preventDefault(); inv('fullscreen'); return; }
  const m = c && k === 't' ? 'newtab' : c && e.shiftKey && k === 'p' ? 'priv' : c && k === 'w' ? 'close' : c && k === 'h' ? 'hist' : c && k === 'j' ? 'dl' : c && k === 'l' ? 'url' : null;
  if (m) { e.preventDefault(); CMD[m](); } });
T && T.event.listen('cmd', e => { const p = e.payload; if (p.startsWith('open?')) { const u = new URLSearchParams(p.slice(5)).get('u'); if (u) { const t = { id: 't' + (++n), url: '', open: false, priv: !!(cur() && cur().priv), last: Date.now() }; tabs.push(t); load(t, u); } } else if (CMD[p]) CMD[p](); });
T && T.event.listen('dl', e => { const [u, p, s, sz] = e.payload, i = dls.findIndex(d => d.u === u && d.s === 'start');
  if (s !== 'start' && i >= 0) dls[i] = { u, p: p || dls[i].p, s, sz }; else dls.unshift({ u, p, s, sz }); dls = dls.slice(0, 50); localStorage.dls = JSON.stringify(dls); if (!$('#hist').hidden) fillHist(); if (s === 'start' && cfg.dlPopup) toggleDl(true); });

const D3 = { startup: 'home', pageZoom: '1', sleep: '0', newTab: 'galaxy', homeUrl: '', https: true };
Object.assign(DEF, D3); cfg = { ...D3, ...cfg }; hist = hist.filter(h => h.q); sync();
function addHist() {}
q.placeholder = 'поиск';
function fillHist() {
  const b = $('#hl'); b.textContent = ''; $('#st').textContent = kind === 'dl' ? 'Загрузки' : 'Журнал поиска'; $('#hf').hidden = kind === 'dl';
  if (kind === 'dl') { if (!dls.length) b.textContent = 'Загрузок пока нет'; dls.forEach(d => { const e = document.createElement('div'); e.textContent = (d.s === 'ok' ? '✓ ' : d.s === 'fail' ? '✕ ' : '… ') + (d.p || d.u).split(/[\\/]/).pop(); e.title = d.p; b.append(e); }); return; }
  if (!hist.length) b.textContent = 'Журнал пуст';
  const s = $('#hs').value.toLowerCase(), r = +$('#hr').value;
  hist.filter(h => (!r || Date.now() - (h.t || 0) < r) && h.q.toLowerCase().includes(s)).slice(0, 200).forEach(h => { const d = document.createElement('div'); d.textContent = h.q; d.onclick = () => load(cur(), h.q); b.append(d); });
}
async function newTab(priv) {
  const t = { id: 't' + (++n), url: '', open: false, priv: !!priv, last: Date.now() }; tabs.push(t);
  if (cfg.newTab === 'url' && cfg.homeUrl && !priv) await load(t, cfg.homeUrl); else await activate(t.id);
}
async function activate(id) {
  active = id; const t = cur(); if (t) t.last = Date.now();
  if (t && t.sleep && t.url) { t.sleep = false; await load(t, t.url); return; }
  panel(null, true); await restore(); document.body.classList.toggle('page', !!(t && t.open));
  $('#home').hidden = !!(t && t.open); renderTabs(); const u = $('#url'); if (u) u.value = t ? disp(t.url) : '';
}
setInterval(() => { const m = +cfg.sleep; if (!m) return; tabs.forEach(t => { if (t.open && t.id !== active && Date.now() - (t.last || 0) > m * 60000) { inv('close_tab', { id: t.id }); t.open = false; t.sleep = true; } }); }, 30000);
const saveSess = () => { localStorage.sess = JSON.stringify(tabs.filter(t => !t.priv && t.url).map(t => t.url)); };
setInterval(saveSess, 15000); addEventListener('beforeunload', saveSess);
if (cfg.titleFont === 'Bahnschrift') cfg.titleFont = 'Comic Sans MS'; if (!cfg.order.includes('dl')) cfg.order.push('dl'); sync();
function qOf(u) { try { const x = new URL(u); if (/(^|\.)(google\.[a-z.]+|yandex\.[a-z.]+|ya\.ru|duckduckgo\.com)$/.test(x.hostname)) return x.searchParams.get('q') || x.searchParams.get('text') || ''; } catch {} return ''; }
function disp(u) { return qOf(u) || u; }
const icoF = n => { const x = (n.split('.').pop() || '').toLowerCase(); return /zip|rar|7z|tar|gz/.test(x) ? '🗜️' : /exe|msi/.test(x) ? '⚙️' : x === 'pdf' ? '📕' : /jpe?g|png|gif|webp|svg/.test(x) ? '🖼️' : /mp4|mkv|avi|mov|webm/.test(x) ? '🎞️' : /mp3|wav|flac|ogg/.test(x) ? '🎵' : '📄'; };
const fsz = b => { b = +b; if (!b) return ''; return b > 1048576 ? (b / 1048576).toFixed(1) + ' МБ' : Math.max(1, Math.round(b / 1024)) + ' КБ'; };
function toggleDl(force) {
  const m = $('#dlp'), open = force === undefined ? m.hidden : force; m.hidden = !open; $('#menu').hidden = true; if (!open) { restore(); return; }
  m.textContent = '';
  if (!dls.length) { const e = document.createElement('div'); e.className = 'dli'; e.textContent = 'Загрузок пока нет'; m.append(e); }
  dls.slice(0, 5).forEach(d => {
    const nm = (d.p || d.u).split(/[\\/]/).pop().split('?')[0] || 'файл', e = document.createElement('div'); e.className = 'dli';
    e.innerHTML = '<span class="ic"></span><span class="tx"><b></b><small></small></span><button class="fo">' + IC.folder + '</button>';
    e.querySelector('.ic').textContent = icoF(nm); e.querySelector('b').textContent = nm;
    e.querySelector('small').textContent = d.s === 'ok' ? 'Завершена — ' + fsz(d.sz) : d.s === 'fail' ? 'Ошибка загрузки' : 'Загрузка…';
    e.querySelector('.fo').onclick = x => { x.stopPropagation(); if (d.p) inv('show_file', { path: d.p }); }; m.append(e);
  });
  const f = document.createElement('div'); f.className = 'dli all'; f.textContent = 'Показать все загрузки'; f.onclick = () => { m.hidden = true; side('dl'); }; m.append(f);
  inv('show_tab', { id: '' });
}
document.addEventListener('click', () => { if (!$('#dlp').hidden) toggleDl(false); });
function panel(name, silent) {
  const op = !!(cur() && cur().open);
  $('#menu').hidden = true; $('#dlp').hidden = true; $('#hist').hidden = name !== 'hist'; $('#settings').hidden = name !== 'settings'; if (name === 'hist') fillHist();
  document.body.classList.toggle('busy', !!name); document.body.classList.toggle('page', op && !name); $('#home').hidden = op && !name;
  if (!name) document.body.classList.remove('peek');
  if (!silent) { inv('show_tab', { id: name ? '' : (op ? active : '') }); if (name === 'settings') sec('start'); }
}
const pk = e => { if (e.target.matches && e.target.matches('input[type=range],input[type=color]')) document.body.classList.toggle('peek', e.type === 'focusin'); };
$('#settings').addEventListener('focusin', pk); $('#settings').addEventListener('focusout', pk);
const DAYN = ['воскресенье', 'понедельник', 'вторник', 'среда', 'четверг', 'пятница', 'суббота'];
const MONN = ['января', 'февраля', 'марта', 'апреля', 'мая', 'июня', 'июля', 'августа', 'сентября', 'октября', 'ноября', 'декабря'];
function tick() { const d = new Date(); $('#tm').textContent = String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
  $('#dt').textContent = DAYN[d.getDay()] + ', ' + d.getDate() + ' ' + MONN[d.getMonth()]; }
tick(); setInterval(tick, 5000);
Object.assign(PRE, {
  black: { bgMode: 'black', accent: '#cfd6ff', diskColor: '#ffffff', tint: '#000000', text: '#eef0fa', glass: .5 },
  stars: { bgMode: 'stars', accent: '#cfd6ff', diskColor: '#ffffff', tint: '#000000', text: '#eef0fa', glass: .45 },
  solar: { bgMode: 'solar', accent: '#ffb347', diskColor: '#ffd9a0', tint: '#0a0600', text: '#fff3e0', glass: .5 },
  nebula: { bgMode: 'nebula', accent: '#c78bff', diskColor: '#e0b8ff', tint: '#0c0618', text: '#f5ecff', glass: .5 },
  aurora: { bgMode: 'aurora', accent: '#5ff0d0', diskColor: '#9ff5e0', tint: '#00100e', text: '#e6fff9', glass: .5 } });
PRE.white.bgMode = 'anim';
Object.assign(DEF, { pins: ['', '', ''], dlPopup: false, fs: '14', reduce: false, newTabLinks: false, adblock: true, darkSites: true, trLang: 'ru' });
cfg = { pins: ['', '', ''], dlPopup: false, fs: '14', reduce: false, newTabLinks: false, adblock: true, darkSites: true, trLang: 'ru', ...cfg }; if (!Array.isArray(cfg.pins)) cfg.pins = ['', '', '']; sync();
if (!cfg.order.includes('tr')) { const i = cfg.order.indexOf('dl'); cfg.order.splice(i < 0 ? cfg.order.length : i, 0, 'tr'); }
IC.tr = sv('<path d="M3 5h9M7.5 3v2M5 5c.5 3.5 3 6 6 7.5M10.5 5c-.5 3.5-3.5 6.5-7 8M12.5 20l4-9 4 9M14 17h5"/>');
function translatePage() {
  const t = cur(); if (!t || !t.open) return;
  if (t.orig) { const o = t.orig; t.orig = ''; load(t, o); return; }
  t.orig = t.url; load(t, 'https://translate.google.com/translate?sl=auto&tl=' + (cfg.trLang || 'ru') + '&u=' + encodeURIComponent(t.url));
}
BTN.tr = [IC.tr, () => translatePage()]; NAMES.tr = 'Перевести страницу (Google)';
function renderEng() {
  $('#se').innerHTML = ico(cfg.engine, 20); const b = $('#eng2'); b.textContent = '';
  Object.keys(ENG).forEach(k => { const e = document.createElement('button'); e.innerHTML = ico(k, 28); e.title = k; e.className = k === cfg.engine ? 'on' : ''; e.onclick = () => { cfg.engine = k; save(); apply('engine'); }; b.append(e); });
}
const host = u => { try { return new URL(u).hostname.replace(/^www\./, ''); } catch { return u; } };
function renderPins() {
  const b = $('#pins'); b.textContent = '';
  cfg.pins.forEach((u, i) => {
    const d = document.createElement('div'); d.className = 'pin' + (u ? '' : ' empty'); d.innerHTML = '<i></i><span></span>';
    d.querySelector('i').textContent = u ? host(u)[0].toUpperCase() : '+'; d.querySelector('span').textContent = u ? host(u) : 'пусто';
    d.onclick = () => { if (u) load(cur(), u); };
    d.oncontextmenu = e => { e.preventDefault(); ctx(e, u ? [['Открепить', () => { cfg.pins[i] = ''; save(); renderPins(); }]] : [['Закрепить: ПКМ по вкладке', () => {}]]); };
    b.append(d);
  });
}
function ctx(e, items) {
  const m = $('#ctx'); m.textContent = '';
  items.forEach(([l, f]) => { const d = document.createElement('div'); d.textContent = l; d.onclick = () => { m.hidden = true; f(); restore(); }; m.append(d); });
  m.style.left = Math.min(e.clientX, innerWidth - 250) + 'px'; m.style.top = e.clientY + 'px'; m.hidden = false; inv('show_tab', { id: '' });
}
function tabCtx(e, t) {
  const it = []; if (t.url) [0, 1, 2].forEach(i => it.push(['Закрепить на главной, ячейка ' + (i + 1) + (cfg.pins[i] ? ' (заменить)' : ''), () => { cfg.pins[i] = t.url; save(); renderPins(); }]));
  it.push(['Новая вкладка', () => newTab()], ['Закрыть вкладку', () => closeTab(t.id)]); ctx(e, it);
}
document.addEventListener('click', () => { const m = $('#ctx'); if (!m.hidden) { m.hidden = true; restore(); } });
document.addEventListener('contextmenu', e => { if (!e.target.closest('input,textarea')) e.preventDefault(); });
$('#clrpins').onclick = () => { cfg.pins = ['', '', '']; save(); renderPins(); };
$('#dlshow').onclick = () => side('dl');
$('#dlclear').onclick = () => { dls = []; localStorage.dls = '[]'; };
let curSec = 'start';
function sec(s) { curSec = s; $$('[data-sec]').forEach(e => e.hidden = e.dataset.sec !== s); $$('[data-s]').forEach(b => b.classList.toggle('on', b.dataset.s === s)); $('#ss').value = ''; $('#sc').scrollTop = 0; }
$('#ss').oninput = () => { const v = $('#ss').value.trim().toLowerCase(); if (!v) { sec(curSec); return; } $$('[data-sec]').forEach(e => e.hidden = !e.textContent.toLowerCase().includes(v)); };
function renderBg(redraw) {
  const b = $('#bg'), m = cfg.bgMode, img = m === 'image' && cfg.bgUrl, mode = img ? 'image' : (m === 'anim' || m === 'static') ? 'gx' : m === 'image' ? 'black' : m;
  document.documentElement.style.setProperty('--dur', (600 / cfg.speed).toFixed(1) + 's');
  document.body.classList.toggle('still', m === 'static' || cfg.reduce); document.body.classList.toggle('lite', cfg.lite);
  if (!redraw) return;
  b.dataset.mode = mode; b.style.backgroundImage = img ? `url("${cfg.bgUrl}")` : '';
  if (mode === 'gx') { const dk = $$('.disk'); GX.sky($('#sky'), innerWidth, innerHeight); GX.disk(dk[0], 700, cfg.diskColor); dk[1].width = dk[1].height = 700; dk[1].getContext('2d').drawImage(dk[0], 0, 0); GX.core($('#core'), 500, cfg.diskColor); }
  else if (['stars', 'nebula', 'aurora', 'solar'].includes(mode)) { GX.sky($('#sky'), innerWidth, innerHeight); if (mode === 'stars') GX.glints($('#sky')); }
}
let pend = 0; const keys = new Set();
function apply(k) {
  keys.add(k || '*'); if (pend) return;
  pend = requestAnimationFrame(() => { pend = 0; const snap = new Set(keys); keys.clear(); const all = snap.has('*'), has = (...a) => all || a.some(x => snap.has(x)); run(all, has); });
}
function run(all, has) {
  const r = document.documentElement.style, b = document.body.classList, rg = h => { const n = parseInt(h.slice(1), 16); return `${n >> 16},${n >> 8 & 255},${n & 255}`; };
  r.setProperty('--g', cfg.lite ? .32 : cfg.glass); r.setProperty('--b', cfg.lite ? '0px' : cfg.blur + 'px'); r.setProperty('--accent', cfg.accent);
  r.setProperty('--tint', rg(cfg.tint)); r.setProperty('--text', cfg.text); r.setProperty('--rad', cfg.rad + 'px'); r.setProperty('--tabw', cfg.tabw + 'px'); r.setProperty('--fs', cfg.fs + 'px');
  r.setProperty('--font', `${cfg.fontCustom ? '"' + cfg.fontCustom + '",' : ''}"${cfg.font}",system-ui,sans-serif`);
  r.setProperty('--tfont', `"${cfg.titleFont}","Segoe UI Light",sans-serif`);
  r.setProperty('--steps', Math.max(8, Math.round(600 / cfg.speed * (+cfg.fps || 30)))); b.toggle('np', !cfg.pause); b.toggle('rm', !!cfg.reduce);
  if (has('order', 'off')) { renderBar(); renderOrder(); }
  if (has('bgMode', 'bgUrl', 'diskColor')) renderBg(true); else if (has('speed', 'lite', 'reduce')) renderBg(false);
  if (has('newTabLinks')) tabs.forEach(t => t.open && inv('tab_eval', { id: t.id, js: 'window.__G.nt=' + !!cfg.newTabLinks })); if (has('engine')) renderEng(); if (has('suggest')) fillQs(); if (all) renderPins();
  if (has('tabw', 'order', 'off', 'fs', 'rad')) setTimeout(sendRect, 30);
}
let st; $$('[data-k]').forEach(el => { const k = el.dataset.k, chk = el.type === 'checkbox';
  el.onchange = el.oninput = () => { cfg[k] = chk ? el.checked : el.type === 'range' ? +el.value : el.value; clearTimeout(st); st = setTimeout(save, 250); apply(k); }; });
renderMine(); apply();
(async () => { const s = cfg.startup === 'restore' ? J('sess', []) : [];
  const su = await inv('startup_url'); if (su) s.push(su);
  if (!s.length) { newTab(); return; }
  for (const u of s) { const t = { id: 't' + (++n), url: '', open: false, priv: false, last: Date.now() }; tabs.push(t); await load(t, u); } })();
