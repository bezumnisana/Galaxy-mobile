const GX = (() => {
  const R = Math.random, rgb = h => { const n = parseInt(h.slice(1), 16); return `${n >> 16},${n >> 8 & 255},${n & 255}`; };
  const sky = (c, W, H) => { c.width = W; c.height = H; const x = c.getContext('2d'); x.fillStyle = '#000'; x.fillRect(0, 0, W, H); x.fillStyle = '#fff';
    for (let i = 0; i < W * H / 5000; i++) { x.globalAlpha = .15 + R() * .85; x.beginPath(); x.arc(R() * W, R() * H, R() < .05 ? 1.3 : .6, 0, 6.283); x.fill(); } x.globalAlpha = 1; };
  const disk = (c, S, col) => { c.width = c.height = S; const x = c.getContext('2d'), h = S / 2, k = rgb(col), g = x.createRadialGradient(h, h, 0, h, h, h);
    [[0, 0], [.27, 0], [.32, .7], [.5, .3], [.8, .08], [1, 0]].forEach(([p, a]) => g.addColorStop(p, `rgba(${k},${a})`));
    x.fillStyle = g; x.fillRect(0, 0, S, S); x.lineCap = 'round';
    for (let i = 0; i < 320; i++) { const a = R() * 6.283; x.strokeStyle = `rgba(${k},${.04 + R() * .26})`; x.lineWidth = .5 + R() * 2.2;
      x.beginPath(); x.arc(h, h, h * (.3 + R() * .68), a, a + .3 + R() * 1.6); x.stroke(); } };
  const core = (c, S, col) => { c.width = c.height = S; const x = c.getContext('2d'), h = S / 2, k = rgb(col), g = x.createRadialGradient(h, h, h * .7, h, h, h);
    g.addColorStop(0, `rgba(${k},.5)`); g.addColorStop(.3, `rgba(${k},.12)`); g.addColorStop(1, `rgba(${k},0)`);
    x.fillStyle = g; x.beginPath(); x.arc(h, h, h, 0, 6.283); x.fill();
    x.fillStyle = '#000'; x.shadowColor = col; x.shadowBlur = S * .012; x.strokeStyle = col; x.lineWidth = S * .012;
    x.beginPath(); x.arc(h, h, h * .72, 0, 6.283); x.fill(); x.stroke(); };
  const all = (c, W, H, col) => { sky(c, W, H); const x = c.getContext('2d'), m = Math.min(W, H) * .8, cx = W / 2, cy = H / 2,
      d = document.createElement('canvas'), o = document.createElement('canvas'); disk(d, 600, col); core(o, 420, col);
    const half = top => { x.save(); x.translate(cx, cy); x.rotate(-.17); x.scale(1, .31); x.beginPath(); x.rect(-m / 2, top ? -m / 2 : 0, m, m / 2); x.clip(); x.drawImage(d, -m / 2, -m / 2, m, m); x.restore(); };
    half(true); x.drawImage(o, cx - m * .16, cy - m * .16, m * .32, m * .32); half(false); };
  const glints = c => { const x = c.getContext('2d'), W = c.width, H = c.height;
    for (let i = 0; i < 16; i++) { const px = R() * W, py = R() * H, r = 6 + R() * 16, a = .35 + R() * .5, g = x.createRadialGradient(px, py, 0, px, py, r);
      g.addColorStop(0, `rgba(255,255,255,${a})`); g.addColorStop(1, 'rgba(255,255,255,0)'); x.fillStyle = g; x.beginPath(); x.arc(px, py, r, 0, 6.283); x.fill();
      x.strokeStyle = `rgba(255,255,255,${a * .8})`; x.lineWidth = 1; x.beginPath(); x.moveTo(px - r * 1.6, py); x.lineTo(px + r * 1.6, py); x.moveTo(px, py - r * 1.6); x.lineTo(px, py + r * 1.6); x.stroke(); } };
  return { sky, disk, core, all, glints };
})();
