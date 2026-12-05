(() => {
  const put = css => {
    const st = document.createElement('style'); st.textContent = css;
    const add = () => { const r = document.head || document.documentElement; if (!r) return false; r.append(st); return true; };
    if (!add()) { const mo = new MutationObserver(() => add() && mo.disconnect()); mo.observe(document, { childList: true }); }
  };
  if (top === window && (/(^|\.)translate\.goog$/.test(location.hostname) || location.hostname === 'translate.google.com'))
    put('#gt-nvframe,.goog-te-banner-frame,iframe.skiptranslate,.skiptranslate>iframe,#goog-gt-tt,.goog-te-balloon-frame,.VIpgJd-ZVi9od-ORHb-OEVmcd,.VIpgJd-ZVi9od-aZ2wEe-wOHMyf{display:none!important}html,body{top:0!important;margin-top:0!important}');
  if (top === window && window.__G && window.__G.ab) {
    put('ins.adsbygoogle,.adsbygoogle,[id^=google_ads_],[id^=div-gpt-ad],iframe[src*=doubleclick],iframe[src*=googlesyndication],.ad-banner,.ad-slot,.ad-container,[data-ad-slot],[data-google-query-id],#tads,#tadsb,[data-testid=ad],.result--ad,#onetrust-banner-sdk,#onetrust-consent-sdk,.fc-consent-root,.cookie-banner,[id*=cookie-banner],[class*=cookie-consent],[class*=survey-popup],[class*=feedback-popup],[id*=feedback-popup],[class*=newsletter-popup],._hj-widget-container,[id^=QSIFeedbackButton],#kampyleButtonContainer,[class*=usabilla],[id*=usabilla],[id^=qualaroo]{display:none!important}');
    const wo = window.open; window.open = function () { return navigator.userActivation && navigator.userActivation.isActive ? wo.apply(this, arguments) : null; };
  }
  if (top === window && window.__G && window.__G.dm && !/(^|\.)(google\.[a-z.]+|yandex\.[a-z.]+|ya\.ru|duckduckgo\.com)$/.test(location.hostname)) {
    const num = s => (s.match(/[\d.]+/g) || []).map(Number);
    const light = () => { for (const e of [document.body, document.documentElement]) { if (!e) continue; const v = num(getComputedStyle(e).backgroundColor); if (v.length >= 3 && (v[3] === undefined || v[3] > .1)) return (v[0] * 299 + v[1] * 587 + v[2] * 114) / 1000 > 140; } return true; };
    const dark = () => { if (document.getElementById('gx-dm') || !light()) return; const st = document.createElement('style'); st.id = 'gx-dm';
      st.textContent = 'html{filter:invert(1) hue-rotate(180deg)!important;background:#fff}img,picture,video,canvas,svg image,iframe,[style*="background-image"]{filter:invert(1) hue-rotate(180deg)!important}'; (document.head || document.documentElement).append(st); };
    addEventListener('DOMContentLoaded', () => { dark(); setTimeout(dark, 700); });
  }
  addEventListener('keydown', e => { const k = e.key.toLowerCase(), c = e.ctrlKey; const m = e.key === 'F11' ? 'fs' : c && k === 't' ? 'newtab' : c && e.shiftKey && k === 'p' ? 'priv' : c && k === 'w' ? 'close' : c && k === 'h' ? 'hist' : c && k === 'j' ? 'dl' : c && k === 'l' ? 'url' : null; if (m) { e.preventDefault(); location.href = 'https://galaxy-cmd.invalid/' + m; } }, true);
  addEventListener('click', e => {
    const G = window.__G, a = e.target.closest && e.target.closest('a[href]');
    if (top !== window || !G || !a || e.defaultPrevented || e.button !== 0 || e.ctrlKey || e.metaKey || e.shiftKey || a.hasAttribute('download') || !/^https?:/.test(a.href)) return;
    if (!(G.nt || a.target === '_blank')) return;
    if (a.origin === location.origin && a.pathname === location.pathname && a.search === location.search && a.hash) return;
    e.preventDefault(); location.href = 'https://galaxy-cmd.invalid/open?u=' + encodeURIComponent(a.href);
  }, true);
  if (top === window && window.__G && window.__G.z > 0 && window.__G.z !== 1) addEventListener('DOMContentLoaded', () => { document.documentElement.style.zoom = window.__G.z; });
  if (top !== window || !/(^|\.)(google\.[a-z.]+|yandex\.[a-z.]+|ya\.ru|duckduckgo\.com)$/.test(location.hostname) || /^translate\./.test(location.hostname)) return;
  const rgb = h => { const n = parseInt((h || '#000000').slice(1), 16); return [n >> 16, n >> 8 & 255, n & 255].join(); };
  const c = window.__G, R = '#rso>div,.g,[data-testid=result],article,li.serp-item,.serp-item';
  const go = () => {
    const s = document.createElement('style');
    s.textContent = `html,body,body div,body header,body main,body section,body form{background:transparent!important;color-scheme:dark}
body :not(a){color:#eef0fa!important}a,a *{color:#b9c4ff!important}
#gx{position:fixed;inset:0;width:100vw;height:100vh;z-index:-1;will-change:transform;transform:translateZ(0)}
${R}{background:rgba(${rgb(c.rt)},${c.ra == null ? .55 : c.ra})!important;${c.pb ? `backdrop-filter:blur(${Math.min(c.pb, 10)}px);` : ''}border:1px solid rgba(255,255,255,.16)!important;border-radius:16px!important;padding:10px 14px!important;margin-bottom:10px!important}
input,textarea{background:rgba(255,255,255,.1)!important}
[role=menu],[role=menu] *,[role=listbox],[role=listbox] *,[role=dialog],[role=dialog] *,[aria-modal=true],[aria-modal=true] *,g-popup,g-popup *,g-menu,g-menu *,.popup2,.popup2 *,.dropdown-menu,.dropdown-menu *,.sbdd_a,.sbdd_a *,.aajZCb,.aajZCb *,.acp-wrap,.acp-wrap *,.search__autocomplete,.search__autocomplete *,.mini-suggest__popup,.mini-suggest__popup *,[class*=suggest],[class*=suggest] *,[class*=Suggest],[class*=Suggest] *,[class*=utocomplete],[class*=utocomplete] *{background:rgba(6,6,10,.94)!important;background-image:none!important}
[role=listbox],.acp-wrap,.search__autocomplete,.sbdd_a,.aajZCb,.mini-suggest__popup{border-radius:16px!important;overflow:hidden;border:1px solid rgba(255,255,255,.14)!important;box-shadow:0 14px 34px rgba(0,0,0,.5)!important}
[role=option]:hover,[role=option][aria-selected=true],.acp:hover,.acp.is-selected{background:#1d1d28!important}`;
    document.head.append(s);
    const cv = document.createElement('canvas'); cv.id = 'gx'; document.body.prepend(cv);
    const draw = () => { const w = innerWidth >> 1, h = innerHeight >> 1, m = c.bm;
      if (m === 'black') { cv.width = w; cv.height = h; const x = cv.getContext('2d'); x.fillStyle = '#000'; x.fillRect(0, 0, w, h); }
      else if (!m || m === 'anim' || m === 'static') GX.all(cv, w, h, c.color); else { GX.sky(cv, w, h); GX.glints(cv); } }; draw();
    let t; addEventListener('resize', () => { clearTimeout(t); t = setTimeout(draw, 250); });
  };
  document.readyState === 'loading' ? addEventListener('DOMContentLoaded', go) : go();
})();
