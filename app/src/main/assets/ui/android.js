(() => {
  if (!window.AndroidBridge) return;
  const L = {};
  window.__native = { emit: (n, p) => (L[n] || []).forEach(f => f({ payload: p })) };
  window.__TAURI__ = {
    core: { invoke: (c, a) => new Promise(res => { let r = null; try { r = AndroidBridge.invoke(c, JSON.stringify(a || {})); } catch (e) {} res(r ? JSON.parse(r) : undefined); }) },
    event: { listen: (n, f) => { (L[n] = L[n] || []).push(f); return Promise.resolve(() => {}); } }
  };
  if (!localStorage.cfg) localStorage.cfg = JSON.stringify({ off: ['forward', 'full', 'home'], fs: '15', tabw: 130 });
  window.__back = () => {
    const open = id => { const e = document.getElementById(id); return e && !e.hidden; };
    if (open('ctx')) { document.getElementById('ctx').hidden = true; restore(); return true; }
    if (open('dlp')) { toggleDl(false); return true; }
    if (open('menu')) { toggleMenu(false); return true; }
    if (open('settings') || open('hist')) { panel(null); return true; }
    return false;
  };
  const b = document.getElementById('defb');
  if (b) b.onclick = () => window.__TAURI__.core.invoke('default_apps');
})();
