'use strict';
/**
 * Die Giveaway-Bühne mit fünf Spielarten. Bekommt bei jedem Abruf den Stand vom Bot (sync) und zeigt den Unterschied:
 * Neue Leute fliegen als Punkt aus dem Chat auf die Bühne, und jede Spielart läuft genau auf den Gewinner zu, den der Bot gezogen hat.
 */
const Spiel = (() => {
	const TAU = Math.PI * 2, FONT = '"Segoe UI Variable Display","Segoe UI",sans-serif';
	const FARBEN = {
		bunt: ['#ff4d6d', '#ff9f1c', '#ffe14d', '#3ddc84', '#22c7f2', '#4f6bff', '#a855f7', '#ff5fc4'], neon: ['#ff2bd6', '#00f0ff', '#b6ff00', '#7b2bff', '#ff6b00', '#00ff94'],
		lila: ['#7c4dff', '#ff9cc6', '#4a63e8', '#cdb2ff', '#d9468f', '#8fc2ff'], feuer: ['#ff3b2f', '#ffb020', '#d9184b', '#ff7a1a', '#ffd95a', '#a3123a'], eis: ['#39c6ff', '#e4f7ff', '#2c6bff', '#7ff0e0', '#8da2ff', '#12a5c9'],
	};
	let col = FARBEN.bunt;
	const paint = e => col[e.c % col.length], ink = c => { const n = parseInt(c.slice(1), 16); return (n >> 16) * .3 + (n >> 8 & 255) * .59 + (n & 255) * .11 > 150 ? '#1a0a2e' : '#fff'; };
	const calm = matchMedia('(prefers-reduced-motion: reduce)'), fx = document.getElementById('fx'), F = fx.getContext('2d'), img = document.createElement('canvas');
	let cv, C, W = 0, H = 0, dpr = 1, from, onWin, onName, mode = 'rad';
	let segs = [], queue = [], flights = [], bits = [], pops = [], rot = 0, spin = null, plan = null, seen = 0, game = null, won = null, dirty = true, raf = 0, last = 0, drawn = 0, next = 0, flap = 0, flapV = 0, under = null, color = 0, used = false, wonAt = 0;
	const label = e => e.ign || e.name, kick = () => { raf ||= requestAnimationFrame(frame); };
	const GHOST = Array.from({ length: 12 }, (_, i) => ({ id: 'leer' + i, ign: '?', name: '?', w: 1, cur: 1, c: i, ghost: true }));
	const all = () => segs.length ? segs : GHOST;
	/** Immer dieselben Zufallszahlen zur selben Ziehung, damit alle dasselbe sehen. */
	const dice = n => { let a = n >>> 0; return () => { a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; };
	const shuffle = (l, r) => { l = l.slice(); for (let i = l.length - 1; i > 0; i--) { const j = Math.floor(r() * (i + 1)); [l[i], l[j]] = [l[j], l[i]]; } return l; };
	/** Höchstens n Leute zeigen, der Gewinner ist immer dabei. */
	const some = (n, r, win) => { const l = segs.length <= n ? segs : [segs.find(s => s.id === win), ...shuffle(segs.filter(s => s.id !== win), r).slice(0, n - 1)]; return segs.length <= n ? l.slice() : shuffle(l, r); };
	// Anlauf, dann langes Auslaufen
	const CURVE = (() => { const a = [0]; for (let i = 1; i <= 400; i++) { const t = i / 400; a.push(a[i - 1] + Math.min(1, t / .09) * (1 - t) ** 2.6); } return a.map(v => v / a[400]); })();
	const curve = t => { if (t >= 1) return 1; const i = Math.floor(t * 400); return CURVE[i] + (CURVE[i + 1] - CURVE[i]) * (t * 400 - i); };

	// ---- Köpfe der Minecraft-Skins; bis sie da sind (oder ohne Namen) ein einfaches Gesicht
	const heads = new Map();
	function head(g, e, x, y, s) {
		const k = e.ign && !e.ghost && !e.id.startsWith('p') ? e.ign.toLowerCase() : '';
		if (k && !heads.has(k)) { const i = new Image(); heads.set(k, i); i.onload = () => { i.ok = true; dirty = true; kick(); }; i.src = '/kopf/' + k; }
		const i = k && heads.get(k);
		if (i && i.ok) { g.imageSmoothingEnabled = false; g.drawImage(i, x, y, s, s); g.imageSmoothingEnabled = true; return; }
		const u = s / 8, r = (c, a, b, w, h) => { g.fillStyle = c; g.fillRect(x + a * u, y + b * u, w * u + .4, h * u + .4); };
		r('#e0aa86', 0, 0, 8, 8); r(paint(e), 0, 0, 8, 2); r(paint(e), 0, 2, 1, 1); r(paint(e), 7, 2, 1, 1); r('#fff', 1, 4, 2, 1); r('#fff', 5, 4, 2, 1); r('#2b1457', 2, 4, 1, 1); r('#2b1457', 5, 4, 1, 1); r('#a4644a', 3, 6, 2, 1);
	}
	/** Text, der immer in die Breite passt. */
	function write(g, t, x, y, max, size, weight = 700) { g.font = `${weight} ${size}px ${FONT}`; const w = g.measureText(t).width; if (w > max) g.font = `${weight} ${Math.max(6, size * max / w)}px ${FONT}`; g.fillText(t, x, y); }
	const box = (g, x, y, w, h, r) => { g.beginPath(); g.roundRect(x, y, w, h, r); };
	function lamps(g, pts, t, r) { pts.forEach(([x, y], i) => { const on = (Math.floor(t / (spin ? 90 : 420)) + i) % 3 === 0 || (won && Math.floor(t / 160) % 2 === 0); g.beginPath(); g.arc(x, y, r, 0, TAU); g.fillStyle = on ? '#fff' : col[i % col.length]; if (on) { g.shadowColor = col[i % col.length]; g.shadowBlur = 16; } g.fill(); g.shadowBlur = 0; }); }

	function size() {
		if (!cv?.isConnected) return;
		dpr = Math.min(2, devicePixelRatio || 1);
		const w = cv.clientWidth, h = cv.clientHeight, pw = Math.round(w * dpr), ph = Math.round(h * dpr);
		if (pw && ph && (cv.width !== pw || cv.height !== ph || !W)) { cv.width = pw; cv.height = ph; W = w; H = h; const s = Math.round(Math.min(w, h) * dpr); img.width = img.height = s; dirty = true; }
		const fw = Math.round(innerWidth * dpr), fh = Math.round(innerHeight * dpr);
		if (fx.width !== fw || fx.height !== fh) { fx.width = fw; fx.height = fh; }
		kick();
	}
	addEventListener('resize', size);
	const sum = l => l.reduce((n, s) => n + s.cur, 0);

	// ---- 1. Glücksrad
	const radius = () => Math.min(W, H) / 2 - 46;
	const rad = {
		plan(win, r, left) {
			const total = sum(segs); let a = 0, mid = 0, w = 0;
			for (const s of segs) { w = s.cur / total * TAU; if (s.id === win) { mid = a + w / 2; break; } a += w; }
			const goal = -(mid + (r() - .5) * w * .72);
			return { a: rot, b: goal + Math.ceil((rot - goal) / TAU) * TAU + Math.max(1, Math.round(left / 1150)) * TAU };
		},
		pointed() { const l = all(), total = sum(l), p = ((-rot % TAU) + TAU) % TAU; let a = 0; for (const s of l) if ((a += s.cur / total * TAU) > p) return s; return l.at(-1); },
		paint() {
			const g = img.getContext('2d'), l = all(), total = sum(l), R = radius();
			g.setTransform(1, 0, 0, 1, 0, 0); g.clearRect(0, 0, img.width, img.height); g.setTransform(dpr, 0, 0, dpr, img.width / 2, img.height / 2);
			let a = 0;
			for (const s of l) {
				const w = s.cur / total * TAU, mid = a + w / 2, c = paint(s);
				g.globalAlpha = won && won !== s.id ? .25 : s.ghost ? .85 : 1;
				g.beginPath(); g.moveTo(0, 0); g.arc(0, 0, R, a, a + w); g.closePath(); g.fillStyle = c; g.fill();
				// Nach innen dunkler, am Rand heller: das Rad wirkt gewölbt
				const d = g.createRadialGradient(0, 0, R * .15, 0, 0, R); d.addColorStop(0, 'rgba(15,3,40,.4)'); d.addColorStop(.5, 'rgba(15,3,40,0)'); d.addColorStop(.93, 'rgba(255,255,255,.2)'); d.addColorStop(1, 'rgba(15,3,40,.25)'); g.fillStyle = d; g.fill();
				if (l.length > 1 && w > .02) { g.strokeStyle = 'rgba(255,255,255,.8)'; g.lineWidth = Math.min(3, w * R * .1); g.stroke(); }
				const f = Math.min(R * .085, w * R * .45);
				if (f >= 8) {
					g.save(); g.rotate(mid); g.textAlign = 'right'; g.textBaseline = 'middle'; const k = f > 15 && !s.ghost ? f * 1.35 : 0;
					if (k) { g.save(); g.translate(R * .95 - k / 2, 0); g.rotate(Math.PI / 2); head(g, s, -k / 2, -k / 2, k); g.restore(); }
					g.fillStyle = ink(c); write(g, label(s), R * .93 - k, 0, R * .62 - k, f); g.restore();
				}
				a += w;
			}
			g.globalAlpha = 1;
		},
		draw(t, dt) {
			const R = radius(), p = spin ? spin.p : 1;
			if (spin) { rot = plan.a + (plan.b - plan.a) * curve(p); const u = rad.pointed(); if (u !== under) { under = u; flapV -= 9; onName(label(u)); if (p < 1) Ton.tick(Math.max(0, 1 - p * 1.35)); } } else if (!won && !calm.matches) rot += dt * .06;
			if (dirty) { rad.paint(); dirty = false; }
			C.save(); C.translate(W / 2, H / 2);
			const glow = C.createRadialGradient(0, 0, R * .8, 0, 0, R * 1.35); glow.addColorStop(0, col[(Math.floor(t / 900)) % col.length] + '66'); glow.addColorStop(1, 'rgba(0,0,0,0)'); C.fillStyle = glow; C.fillRect(-W / 2, -H / 2, W, H);
			// Rand in allen Farben, darauf die Lampen
			for (let i = 0; i < 48; i++) { C.beginPath(); C.arc(0, 0, R + 12, i * TAU / 48, (i + 1.1) * TAU / 48); C.strokeStyle = col[i % col.length]; C.lineWidth = 24; C.globalAlpha = .85; C.stroke(); }
			C.globalAlpha = 1;
			for (const [r, w] of [[R + 24, 2.5], [R, 4]]) { C.beginPath(); C.arc(0, 0, r, 0, TAU); C.strokeStyle = '#fff'; C.lineWidth = w; C.stroke(); }
			lamps(C, Array.from({ length: 30 }, (_, i) => [Math.cos(i * TAU / 30) * (R + 12), Math.sin(i * TAU / 30) * (R + 12)]), t, 5);
			const s = img.width / dpr; C.save(); C.rotate(rot - Math.PI / 2); C.drawImage(img, -s / 2, -s / 2, s, s); C.restore();
			const gl = C.createLinearGradient(-R * .5, -R, R * .3, R * .5); gl.addColorStop(0, 'rgba(255,255,255,.3)'); gl.addColorStop(.45, 'rgba(255,255,255,.04)'); gl.addColorStop(.46, 'rgba(255,255,255,0)'); C.beginPath(); C.arc(0, 0, R, 0, TAU); C.fillStyle = gl; C.fill();
			flapV += (-flap * 420 - flapV * 17) * dt; flap = Math.max(-.55, flap + flapV * dt);
			C.translate(0, -R - 14); C.rotate(flap); { const k = Math.min(1, .45 + R / 400); C.scale(k, k); } C.beginPath(); C.moveTo(0, 62); C.lineTo(-23, 5); C.arc(0, 0, 23, Math.PI * .94, Math.PI * .06); C.closePath(); C.shadowColor = 'rgba(5,0,20,.8)'; C.shadowBlur = 16; C.shadowOffsetY = 5; C.fillStyle = '#fff'; C.fill(); C.shadowColor = 'transparent'; C.beginPath(); C.arc(0, 0, 10, 0, TAU); C.fillStyle = won ? paint(segs.find(s => s.id === won) || GHOST[0]) : under ? paint(under) : col[0]; C.fill(); C.restore();
		},
		goal() { const R = radius() * .74, a = rot - Math.PI / 2; return [W / 2 + Math.cos(a) * R, H / 2 + Math.sin(a) * R]; },
	};

	/** Lange Reihe zufälliger Namen, der Gewinner steht an einer festen Stelle. */
	function strip(n, at, win, r) {
		const total = sum(segs), pick = () => { let x = r() * total; for (const s of segs) if ((x -= s.cur) < 0) return s; return segs.at(-1); };
		const l = []; for (let i = 0; i < n; i++) { let s = pick(); if (segs.length > 2) while (s === l[i - 1]) s = pick(); l.push(s); }
		l[at] = segs.find(s => s.id === win); return l;
	}
	// ---- 2. Kiste: Karten laufen am Zeiger vorbei
	const kiste = {
		plan: (win, r) => ({ l: strip(64, 56, win, r), a: 3, b: 56 + (r() - .5) * .76 }),
		draw(t) {
			const l = plan?.l || all(), p = spin ? curve(spin.p) : 1, pos = plan ? plan.a + (plan.b - plan.a) * p : calm.matches ? 0 : t / 2600, w = Math.min(H * .46, W * .2, 300), h = w * 1.3, step = w + 18, y = H / 2, i0 = Math.round(pos);
			if (spin && l[i0] !== under) { under = l[i0]; onName(label(under)); Ton.tick(Math.max(0, 1 - spin.p * 1.3)); }
			const band = C.createLinearGradient(0, 0, W, 0); band.addColorStop(0, 'rgba(0,0,0,0)'); band.addColorStop(.5, col[i0 % col.length] + '44'); band.addColorStop(1, 'rgba(0,0,0,0)'); C.fillStyle = band; C.fillRect(0, y - h * .62, W, h * 1.24);
			const show = []; for (let i = i0 - Math.ceil(W / step) + 1; i <= i0 + Math.ceil(W / step) - 1; i++) show.push(i);
			for (const i of show.sort((a, b) => Math.abs(b - pos) - Math.abs(a - pos))) {
				const e = l[((i % l.length) + l.length) % l.length], d = i - pos, n = Math.min(1, Math.abs(d)), hit = won && i === i0, s = hit ? 1.16 + Math.sin(t / 200) * .015 : 1.08 - n * .2, x = W / 2 + d * step, c = paint(e);
				C.save(); C.translate(x, y); C.scale(s, s); C.globalAlpha = Math.max(0, won && !hit ? .25 : 1 - Math.abs(x - W / 2) / (W * .62));
				box(C, -w / 2, -h / 2, w, h, 24); const g = C.createLinearGradient(0, -h / 2, 0, h / 2); g.addColorStop(0, c); g.addColorStop(1, '#170a30'); C.shadowColor = c; C.shadowBlur = n < .6 ? 50 : 0; C.fillStyle = g; C.fill(); C.shadowBlur = 0; C.strokeStyle = n < .5 ? '#fff' : 'rgba(255,255,255,.35)'; C.lineWidth = n < .5 ? 4 : 1.5; C.stroke();
				if (e.ghost) { C.fillStyle = '#fff'; C.textAlign = 'center'; C.textBaseline = 'middle'; write(C, '?', 0, -h * .06, w, w * .6, 800); } else head(C, e, -w * .29, -h * .36, w * .58);
				C.fillStyle = '#fff'; C.textAlign = 'center'; C.textBaseline = 'middle'; if (!e.ghost) write(C, label(e), 0, h * .32, w * .86, w * .14); C.restore();
			}
			C.globalAlpha = 1; C.fillStyle = '#fff'; C.shadowColor = '#fff'; C.shadowBlur = 18;
			for (const k of [-1, 1]) { const yy = y + k * (h * .5 * 1.16 + 16); C.beginPath(); C.moveTo(W / 2, yy); C.lineTo(W / 2 - 20, yy + k * 30); C.lineTo(W / 2 + 20, yy + k * 30); C.closePath(); C.fill(); }
			C.shadowBlur = 0;
		},
		goal: () => [W / 2, H / 2],
	};

	// ---- 3. Rennen: alle laufen los, der Gewinner ist zuerst im Ziel
	const rennen = {
		plan(win, r) {
			const l = some(22, r, win), runs = l.map(e => {
				const end = e.id === win ? 1 : .74 + r() * .2, v = [0]; let s = .6 + r();
				for (let i = 1; i <= 60; i++) { if (i % 7 === 0) s = .35 + r() * 1.5; v.push(v[i - 1] + s); }
				return { e, v: v.map(x => x / v[60] * end) };
			});
			return { runs, more: segs.length - l.length };
		},
		draw(t) {
			const runs = plan?.runs || all().slice(0, 22).map(e => ({ e, v: null })), n = runs.length, top = H * .04, lh = Math.min(92, H * .92 / n), y0 = top + (H * .92 - lh * n) / 2, x0 = Math.max(16, W * .02), x1 = W - Math.max(70, W * .07), s = lh * .68, p = spin ? spin.p : plan ? 1 : 0;
			box(C, x0 - 8, y0 - 8, W - 2 * x0 + 16, lh * n + 16, 22); C.fillStyle = 'rgba(8,3,22,.45)'; C.fill();
			const q = Math.max(4, Math.min(14, lh / 3)); for (let a = 0; a * q < lh * n; a++) for (let b = 0; b < 3; b++) { C.fillStyle = (a + b) % 2 ? '#fff' : '#1a0a2e'; C.fillRect(x1 + b * q, y0 + a * q, q, Math.min(q, lh * n - a * q)); }
			let lead = null, far = -1;
			runs.forEach((o, i) => {
				const y = y0 + i * lh, c = paint(o.e), k = Math.min(59.999, p * 60), f = o.v ? o.v[Math.floor(k)] + (o.v[Math.floor(k) + 1] - o.v[Math.floor(k)]) * (k % 1) : 0, x = x0 + 4 + f * (x1 - x0 - s - 4) , hop = spin ? Math.abs(Math.sin(t / 70 + i)) * lh * .12 : 0;
				if (f > far) { far = f; lead = o.e; }
				C.globalAlpha = won && won !== o.e.id ? .35 : 1;
				if (i) { C.fillStyle = 'rgba(255,255,255,.1)'; C.fillRect(x0, y, x1 - x0, 1); }
				const g = C.createLinearGradient(x0, 0, x + s / 2, 0); g.addColorStop(0, c + '00'); g.addColorStop(1, c + 'cc'); C.fillStyle = g; box(C, x0, y + lh * .22, x - x0 + s / 2, lh * .56, lh * .28); C.fill();
				C.shadowColor = c; C.shadowBlur = 16; head(C, o.e, x, y + (lh - s) / 2 - hop, s); C.shadowBlur = 0;
				// Der Name steht dort, wo Platz ist
				const size = Math.min(26, lh * .44), left = f > .5; C.fillStyle = '#fff'; C.textBaseline = 'middle'; C.textAlign = left ? 'right' : 'left'; write(C, label(o.e), left ? x - 12 : x + s + 12, y + lh / 2, W * .3, size);
			});
			C.globalAlpha = 1;
			if (plan?.more > 0) { C.fillStyle = 'rgba(255,255,255,.75)'; C.textAlign = 'center'; C.textBaseline = 'bottom'; write(C, `und ${plan.more} weitere, die auch im Lostopf waren`, W / 2, H - 2, W, 15, 500); }
			if (spin) { if (lead !== under && p > .03) { under = lead; onName(label(lead) + ' führt'); } Ton.tick(.55 + p * .45); }
		},
		goal() { const n = Math.min(22, segs.length + 1), lh = Math.min(92, H * .92 / n); return [Math.max(40, W * .04), H * .04 + (H * .92 - lh * n) / 2 + lh * (n - .5)]; },
	};

	// ---- 4. Automat: drei Walzen, am Ende steht überall derselbe Name
	const automat = {
		plan: (win, r) => ({ reels: [0, 1, 2].map(i => ({ l: strip(34 + i * 14, 31 + i * 14, win, r), b: 31 + i * 14, end: [.55, .78, 1][i], hit: 0 })) }),
		draw(t) {
			const w = Math.min(W * .94, H * 1.7), h = Math.min(H * .84, w * .56), x = (W - w) / 2, y = (H - h) / 2, pad = h * .085, gap = pad * .5, rw = (w - pad * 2 - gap * 2) / 3, rh = h - pad * 2, ch = rh / 3;
			const g = C.createLinearGradient(x, y, x + w, y + h); col.forEach((c, i) => g.addColorStop(i / (col.length - 1), c)); C.shadowColor = col[Math.floor(t / 700) % col.length]; C.shadowBlur = 60; box(C, x, y, w, h, 40); C.fillStyle = g; C.fill(); C.shadowBlur = 0; C.strokeStyle = '#fff'; C.lineWidth = 3; C.stroke();
			const pts = [], m = pad * .5; for (let i = 0; i <= 22; i++) { pts.push([x + 30 + (w - 60) * i / 22, y + m], [x + 30 + (w - 60) * i / 22, y + h - m]); } lamps(C, pts, t, Math.max(3, pad * .11));
			for (let i = 0; i < 3; i++) {
				const o = plan?.reels[i], l = o?.l || all(), p = spin ? Math.min(1, spin.p / o.end) : 1, pos = o ? 1 + (o.b - 1) * curve(p) : calm.matches ? i : t / 2400 + i * 2, rx = x + pad + i * (rw + gap), ry = y + pad;
				if (o && spin) { const k = Math.round(pos); if (k !== o.hit) { o.hit = k; Ton.tick(Math.max(0, 1 - p * 1.3)); } if (p === 1 && !o.stop) { o.stop = true; if (i < 2) onName(label(l[o.b])); } }
				C.save(); box(C, rx, ry, rw, rh, 20); C.fillStyle = '#12062a'; C.fill(); C.clip();
				for (let k = Math.floor(pos) - 2; k <= pos + 2; k++) {
					const e = l[((k % l.length) + l.length) % l.length], cy = ry + rh / 2 + (k - pos) * ch, hit = o && p === 1 && k === o.b, s = Math.min(ch * .56, rw * .3);
					C.globalAlpha = won && !hit ? .2 : 1; C.fillStyle = paint(e) + (hit ? 'ff' : '66'); box(C, rx + 8, cy - ch / 2 + 5, rw - 16, ch - 10, 14); C.fill();
					C.fillStyle = hit ? ink(paint(e)) : '#fff'; C.textBaseline = 'middle';
					if (e.ghost) { C.textAlign = 'center'; write(C, '?', rx + rw / 2, cy, rw, ch * .6); } else { head(C, e, rx + 20, cy - s / 2, s); C.fillStyle = hit ? ink(paint(e)) : '#fff'; C.textAlign = 'left'; write(C, label(e), rx + 20 + s + 12, cy, rw - s - 56, Math.min(ch * .3, 34)); }
				}
				C.globalAlpha = 1; const sh = C.createLinearGradient(0, ry, 0, ry + rh); sh.addColorStop(0, 'rgba(10,2,30,.85)'); sh.addColorStop(.3, 'rgba(10,2,30,0)'); sh.addColorStop(.7, 'rgba(10,2,30,0)'); sh.addColorStop(1, 'rgba(10,2,30,.85)'); C.fillStyle = sh; C.fillRect(rx, ry, rw, rh); C.restore();
			}
			C.strokeStyle = '#fff'; C.lineWidth = 4; C.shadowColor = '#fff'; C.shadowBlur = 16; box(C, x + pad * .7, y + h / 2 - ch / 2, w - pad * 1.4, ch, 18); C.stroke(); C.shadowBlur = 0;
		},
		goal: () => [W / 2, H / 2],
	};

	// ---- 5. Der Letzte gewinnt: einer nach dem anderen fliegt raus
	const grid = n => { let best = [1, 0]; for (let c = 1; c <= n; c++) { const r = Math.ceil(n / c), s = Math.min(W * .96 / c, H * .96 / r * 1.25); if (s > best[1]) best = [c, s]; } const w = Math.min(best[1], 240); return { cols: best[0], rows: Math.ceil(n / best[0]), w, h: w / 1.25 }; };
	const spot = (G, n, i) => { const r = Math.floor(i / G.cols), inRow = Math.min(G.cols, n - r * G.cols); return [W / 2 + (i % G.cols - (inRow - 1) / 2) * G.w, H / 2 + (r - (G.rows - 1) / 2) * G.h]; };
	const letzter = {
		plan(win, r) { const l = some(160, r, win), out = shuffle(l.filter(e => e.id !== win), r), at = new Map(out.map((e, i) => [e.id, .03 + .93 * ((i + 1) / out.length) ** 2.1])); return { l, at, left: l.length, r, light: 0, next: 0 }; },
		draw(t) {
			const l = plan?.l || all().slice(0, 160), n = l.length, G = grid(n), p = spin ? spin.p : plan ? 1 : 0, ms = spin?.ms || 7500;
			if (spin) {
				const alive = l.filter(e => !(plan.at.get(e.id) <= p));
				if (alive.length !== plan.left) { plan.left = alive.length; onName(alive.length === 1 ? label(alive[0]) : `Noch ${alive.length} dabei`); Ton.tick(0); }
				if (t > plan.next) { plan.next = t + 70 + p * 260; plan.light = alive[Math.floor(Math.random() * alive.length)]?.id; if (alive.length > 1) Ton.tick(1 - p * .6); }
			}
			l.forEach((e, i) => {
				const [x, y] = spot(G, n, i), c = paint(e), a = plan?.at.has(e.id) ? Math.max(0, (p - plan.at.get(e.id)) * ms / 420) : 0, f = Math.min(1, a), lit = spin && plan.light === e.id && !f, me = won === e.id, w = G.w - 12, h = G.h - 12, s = Math.min(h * .5, w * .42);
				C.save(); C.translate(x, y + f * f * 26); C.rotate(f * (i % 2 ? .16 : -.16)); const k = me ? 1.12 + Math.sin(t / 200) * .02 : lit ? 1.05 : 1 - f * .2; C.scale(k, k); C.globalAlpha = 1 - f * .86;
				box(C, -w / 2, -h / 2, w, h, Math.min(20, w * .12)); const g = C.createLinearGradient(0, -h / 2, 0, h / 2); g.addColorStop(0, f ? '#5b5470' : c); g.addColorStop(1, '#1d0c3b'); if (lit || me) { C.shadowColor = c; C.shadowBlur = 36; } C.fillStyle = g; C.fill(); C.shadowBlur = 0; C.strokeStyle = lit || me ? '#fff' : 'rgba(255,255,255,.3)'; C.lineWidth = lit || me ? 4 : 1.5; C.stroke();
				C.fillStyle = '#fff'; C.textAlign = 'center'; C.textBaseline = 'middle';
				if (e.ghost) write(C, '?', 0, 0, w, h * .55); else { head(C, e, -s / 2, -h * .38, s); C.fillStyle = '#fff'; write(C, label(e), 0, h * .32, w * .88, Math.min(24, h * .2)); }
				if (f) { C.globalAlpha = Math.min(1, f * 2) * (1 - f * .6); C.strokeStyle = '#ff3b5c'; C.lineWidth = Math.max(3, w * .05); C.lineCap = 'round'; C.beginPath(); C.moveTo(-w * .28, -h * .28); C.lineTo(w * .28, h * .28); C.moveTo(w * .28, -h * .28); C.lineTo(-w * .28, h * .28); C.stroke(); }
				C.restore();
			});
		},
		goal() { const n = segs.length + 1; return spot(grid(n), n, n - 1); },
	};
	const MODES = { rad, kiste, rennen, automat, letzter }, now = () => MODES[plan?.mode || mode] || rad;

	// ---- Punkte aus dem Chat, Namen beim Landen, Konfetti
	function hexagon(g, x, y, r, t) { g.beginPath(); for (let i = 0; i < 6; i++) g.lineTo(x + Math.sin(t + i * TAU / 6) * r, y + Math.cos(t + i * TAU / 6) * r); g.closePath(); }
	function land(f) {
		if (segs.some(s => s.id === f.e.id)) return;
		segs.push({ ...f.e, cur: f.now ? f.e.w : f.e.w * .02, c: color++ });
		dirty = true;
	}
	function effects(t, dt) {
		F.setTransform(1, 0, 0, 1, 0, 0); F.clearRect(0, 0, fx.width, fx.height); F.setTransform(dpr, 0, 0, dpr, 0, 0);
		const r = cv.getBoundingClientRect(), [gx, gy] = now().goal(), g = { x: r.left + gx, y: r.top + gy };
		for (const f of flights) {
			const p = Math.min(1, (t - f.t0) / f.ms), e = p < .5 ? 4 * p ** 3 : 1 - (-2 * p + 2) ** 3 / 2, q = 1 - e;
			const cx = (f.x + g.x) / 2, cy = Math.min(f.y, g.y) - 130, x = q * q * f.x + 2 * q * e * cx + e * e * g.x, y = q * q * f.y + 2 * q * e * cy + e * e * g.y, c = col[f.c % col.length];
			f.tail.push([x, y]); if (f.tail.length > 16) f.tail.shift();
			f.tail.forEach(([a, b], i) => { F.globalAlpha = i / 16 * .5; F.beginPath(); F.arc(a, b, 1 + i * .6, 0, TAU); F.fillStyle = c; F.fill(); });
			F.globalAlpha = 1;
			const s = 11 + Math.sin(Math.min(1, p * 4) * Math.PI) * 6;
			F.shadowColor = c; F.shadowBlur = 24; F.beginPath(); F.arc(x, y, s, 0, TAU); F.fillStyle = '#fff'; F.fill(); F.shadowBlur = 0;
			F.beginPath(); F.arc(x, y, s * .62, 0, TAU); F.fillStyle = c; F.fill();
			if (p === 1) { f.done = true; land(f); pops.push({ x: g.x, y: g.y, t0: t, text: label(f.e), col: c }); }
		}
		flights = flights.filter(f => !f.done);
		for (const o of pops) {
			const a = (t - o.t0) / 1300, s = a < .18 ? .4 + a / .18 * .85 : 1.25 - Math.min(1, (a - .18) / .12) * .25;
			F.globalAlpha = Math.max(0, 1 - a * 1.9); F.beginPath(); F.arc(o.x, o.y, 10 + a * 110, 0, TAU); F.strokeStyle = o.col; F.lineWidth = 4; F.stroke();
			F.save(); F.globalAlpha = Math.min(1, (1 - a) * 3); F.font = `700 28px ${FONT}`; F.textAlign = 'center'; F.textBaseline = 'middle';
			const w = F.measureText(o.text).width + 36; F.translate(Math.max(w * .65, Math.min(innerWidth - w * .65, o.x)), Math.max(60, o.y - 20 - a * 34)); F.scale(s, s);
			F.beginPath(); F.roundRect(-w / 2, -24, w, 48, 24); F.fillStyle = 'rgba(28,12,54,.92)'; F.fill(); F.strokeStyle = o.col; F.lineWidth = 3; F.stroke();
			F.fillStyle = '#fff'; F.fillText(o.text, 0, 1); F.restore();
		}
		pops = pops.filter(o => t - o.t0 < 1300);
		for (const b of bits) {
			b.vy += 620 * dt; b.vx *= 1 - .9 * dt; b.x += b.vx * dt; b.y += b.vy * dt; b.a += b.va * dt; b.life -= dt;
			F.globalAlpha = Math.max(0, Math.min(1, b.life * 1.6)); F.save(); F.translate(b.x, b.y); F.scale(1, Math.abs(Math.cos(b.a * 1.7)) * .8 + .2); hexagon(F, 0, 0, b.r, b.a); F.fillStyle = b.col; F.fill(); F.restore();
		}
		bits = bits.filter(b => b.life > 0);
		F.globalAlpha = 1;
	}
	/** Konfetti aus der Mitte und aus beiden unteren Ecken. */
	function party() {
		if (calm.matches) return;
		const r = cv.getBoundingClientRect(), add = (x, y, a, v) => bits.push({ x, y, vx: Math.cos(a) * v, vy: Math.sin(a) * v, a: Math.random() * 6, va: (Math.random() - .5) * 9, r: 5 + Math.random() * 9, life: 1.9 + Math.random() * 1.6, col: bits.length % 7 ? col[bits.length % col.length] : '#fff' });
		for (let i = 0; i < 120; i++) add(r.left + r.width / 2, r.top + r.height / 2, Math.random() * TAU, 260 + Math.random() * 700);
		for (let i = 0; i < 70; i++) { add(0, innerHeight, -.5 - Math.random() * .8, 700 + Math.random() * 800); add(innerWidth, innerHeight, Math.PI + .5 + Math.random() * .8, 700 + Math.random() * 800); }
	}
	function back(t) {
		const m = W / 2, a = calm.matches ? 0 : t / 14000;
		C.save(); C.translate(W / 2, H / 2); C.scale(1, H / W); C.globalAlpha = won ? .34 : .18; // oval, damit die Strahlen vor dem Rand auslaufen
		for (let i = 0; i < 16; i++) { C.beginPath(); C.moveTo(0, 0); C.arc(0, 0, m, a + i * TAU / 16, a + (i + .5) * TAU / 16); C.closePath(); const g = C.createRadialGradient(0, 0, 0, 0, 0, m); g.addColorStop(0, col[i % col.length]); g.addColorStop(1, col[i % col.length] + '00'); C.fillStyle = g; C.fill(); }
		C.restore();
	}

	function finish() { won = spin.win; spin = null; wonAt = performance.now(); rot %= TAU; dirty = true; }
	function frame(t) {
		raf = 0;
		if (!cv?.isConnected) { F.setTransform(1, 0, 0, 1, 0, 0); F.clearRect(0, 0, fx.width, fx.height); last = 0; return; }
		const busy = spin || flights.length || pops.length || bits.length || queue.length;
		if (!busy && t - drawn < 32) return kick(); // in Ruhe reichen 30 Bilder, das schont den PC beim Streamen
		const dt = Math.min(.05, last ? (t - last) / 1000 : .016);
		last = drawn = t;
		// Riesiger Andrang, oder die Seite war im Hintergrund: die meisten kommen direkt drauf
		while (queue.length > 40) land({ e: queue.shift() });
		if (queue.length && !spin && t >= next) {
			// Kommen viele auf einmal, fliegen sie dichter hintereinander
			const e = queue.shift(), p = from(e);
			flights.push({ e, x: p.x, y: p.y, t0: t, ms: 1050, tail: [], c: color + flights.length });
			next = t + Math.max(45, 260 - queue.length * 20);
		}
		for (const s of segs) if (s.cur !== s.w) { s.cur += (s.w - s.cur) * (1 - Math.exp(-dt * 7)); if (Math.abs(s.w - s.cur) < s.w * .004) s.cur = s.w; dirty = true; }
		if (W) {
			if (spin) spin.p = Math.min(1, Math.max(0, (t - spin.t0) / spin.ms));
			C.setTransform(dpr, 0, 0, dpr, 0, 0); C.clearRect(0, 0, W, H); back(t); now().draw(t, dt);
			if (spin?.p === 1) { finish(); party(); Ton.win(); onWin(segs.find(s => s.id === won)); }
			effects(t, dt);
		}
		kick();
	}
	return {
		FARBEN,
		/** Hängt die Bühne in die Seite. from(e) sagt, wo im Chat der Punkt startet. */
		mount(o) {
			cv = h('canvas', { role: 'img', ariaLabel: 'Giveaway' }); C = cv.getContext('2d'); ({ from, onWin, onName } = o);
			W = 0; requestAnimationFrame(size); new ResizeObserver(size).observe(cv);
			if (won) queueMicrotask(() => onWin(segs.find(s => s.id === won)));
			return cv;
		},
		get turning() { return !!spin; }, get won() { return won; }, get mode() { return mode; },
		/** Bild vom Kopf für den Gewinner. */
		face(e) { const c = document.createElement('canvas'); c.width = c.height = 128; head(c.getContext('2d'), e, 0, 0, 128); return c; },
		look(m, f) {
			if (FARBEN[f] && col !== FARBEN[f]) { col = FARBEN[f]; dirty = true; }
			if (!MODES[m] || m === mode || spin) return;
			mode = m; dirty = true; under = null;
			if (won) { segs = segs.filter(s => s.id !== won); won = null; onWin(null); }
			plan = null;
		},
		sync(d) {
			const fresh = d.spin && d.spin.n !== seen, first = !used;
			used = true;
			if (d.n !== game) { game = d.n; segs = []; queue = []; bits = []; pops = []; flights = []; won = null; spin = null; plan = null; color = 0; dirty = true; onWin(null); }
			const l = d.list.filter(e => e.w > 0 && (!e.out || e.id === d.spin?.win && (fresh || spin || won)));
			if (fresh) {
				// Alle müssen drauf sein, bevor es losgeht
				seen = d.spin.n; queue = []; flights = []; spin = null; won = null; plan = null;
				const old = new Map(segs.map(s => [s.id, s]));
				segs = l.map(e => { const s = old.get(e.id); return { ...e, w: s?.w ?? e.w, cur: s?.w ?? e.w, c: s?.c ?? color++ }; });
				dirty = true; under = null; onWin(null);
				if (!segs.some(s => s.id === d.spin.win)) return kick();
				const m = MODES[d.spin.mode] ? d.spin.mode : mode;
				plan = { ...MODES[m].plan(d.spin.win, dice(d.spin.n), d.spin.left), mode: m };
				spin = { win: d.spin.win, t0: performance.now(), ms: Math.max(300, d.spin.left), p: 0 };
				if (d.spin.left <= 0) { if (plan.b && m === 'rad') rot = plan.b; finish(); onWin(segs.find(s => s.id === won)); }
			} else {
				const ids = new Set(l.map(e => e.id)), n = segs.length;
				segs = segs.filter(s => ids.has(s.id)); queue = queue.filter(e => ids.has(e.id)); if (segs.length !== n) dirty = true;
				for (const e of l) {
					const s = segs.find(s => s.id === e.id);
					if (s) { if (s.ign !== e.ign) { s.ign = e.ign; dirty = true; } if (!spin && !won) s.w = e.w; continue; }
					const q = queue.find(q => q.id === e.id) || flights.find(f => f.e.id === e.id)?.e;
					if (q) Object.assign(q, e); else if (first || calm.matches) land({ e, now: true }); else queue.push({ ...e });
				}
			}
			kick();
		},
	};
})();
