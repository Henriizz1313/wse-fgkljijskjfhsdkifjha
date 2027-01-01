'use strict';
/**
 * Das Glücksrad. Bekommt bei jedem Abruf den Stand vom Bot (sync) und zeigt den Unterschied:
 * Neue Leute fliegen als Punkt aus dem Chat aufs Rad, beim Drehen läuft es genau auf den Gewinner zu, den der Bot gezogen hat.
 */
const Wheel = (() => {
	const TAU = Math.PI * 2, COLORS = [['#7c4dff', '#fff'], ['#ff9cc6', '#3a0c29'], ['#4a63e8', '#fff'], ['#cdb2ff', '#25104f'], ['#d9468f', '#fff'], ['#8fc2ff', '#0c2350']];
	const calm = matchMedia('(prefers-reduced-motion: reduce)'), fx = document.getElementById('fx'), F = fx.getContext('2d'), img = document.createElement('canvas');
	let cv, C, R = 0, dpr = 1, from, onWin, onName;
	let segs = [], queue = [], flights = [], bits = [], pops = [], rot = 0, spin = null, seen = 0, game = null, won = null, dirty = true, raf = 0, last = 0, next = 0, flap = 0, flapV = 0, under = null, color = 0, used = false;
	const label = e => e.ign || e.name, kick = () => { raf ||= requestAnimationFrame(frame); };
	// Anlauf, dann langes Auslaufen
	const CURVE = (() => { const a = [0]; for (let i = 1; i <= 400; i++) { const t = i / 400; a.push(a[i - 1] + Math.min(1, t / .09) * (1 - t) ** 2.6); } return a.map(v => v / a[400]); })();
	const curve = t => { const i = Math.min(399, Math.floor(t * 400)); return CURVE[i] + (CURVE[i + 1] - CURVE[i]) * (t * 400 - i); };

	function size() {
		if (!cv?.isConnected) return;
		dpr = Math.min(2, devicePixelRatio || 1);
		const w = Math.round(cv.clientWidth * dpr);
		if (w && (!R || cv.width !== w)) { cv.width = cv.height = img.width = img.height = w; R = w / 2 - 30 * dpr; dirty = true; }
		const fw = Math.round(innerWidth * dpr), fh = Math.round(innerHeight * dpr);
		if (fx.width !== fw || fx.height !== fh) { fx.width = fw; fx.height = fh; }
		kick();
	}
	addEventListener('resize', size);

	const sum = () => segs.reduce((n, s) => n + s.cur, 0);
	/** Mitte und Breite vom Feld einer Person, gemessen vom Anfang des Rads. */
	function place(id) {
		const all = sum();
		let a = 0;
		for (const s of segs) { const w = s.cur / all * TAU; if (s.id === id) return { mid: a + w / 2, w }; a += w; }
		return null;
	}
	function pointed() {
		const all = sum(), p = ((-rot % TAU) + TAU) % TAU;
		let a = 0;
		for (const s of segs) if ((a += s.cur / all * TAU) > p) return s;
		return segs.at(-1) || null;
	}

	// ---- Rad malen (nur wenn sich die Felder ändern, sonst wird das fertige Bild gedreht)
	function paint() {
		const g = img.getContext('2d'), all = sum();
		g.setTransform(1, 0, 0, 1, 0, 0); g.clearRect(0, 0, img.width, img.height); g.translate(img.width / 2, img.height / 2);
		if (!(all > 0)) {
			for (let i = 0; i < 12; i++) { g.beginPath(); g.moveTo(0, 0); g.arc(0, 0, R, i * TAU / 12, (i + 1) * TAU / 12); g.closePath(); g.fillStyle = i % 2 ? 'rgba(255,255,255,.06)' : 'rgba(255,255,255,.13)'; g.fill(); }
			return;
		}
		let a = 0;
		g.textAlign = 'right'; g.textBaseline = 'middle';
		for (const s of segs) {
			const w = s.cur / all * TAU, mid = a + w / 2, [bg, fg] = COLORS[s.c], dim = won && won !== s.id;
			g.globalAlpha = dim ? .28 : 1;
			g.beginPath(); g.moveTo(0, 0); g.arc(0, 0, R, a, a + w); g.closePath(); g.fillStyle = bg; g.fill();
			if (segs.length > 1 && w > .02) { g.strokeStyle = 'rgba(255,255,255,.55)'; g.lineWidth = 1.5 * dpr; g.stroke(); }
			const room = R * .66, f = Math.min(24 * dpr, w * R * .5);
			if (f >= 8 * dpr) {
				g.save(); g.rotate(mid); g.fillStyle = fg;
				g.font = `600 ${f}px "Segoe UI Variable Display","Segoe UI",sans-serif`;
				const tw = g.measureText(label(s)).width;
				if (tw > room) g.font = `600 ${f * room / tw}px "Segoe UI Variable Display","Segoe UI",sans-serif`;
				g.fillText(label(s), R * .94, 0); g.restore();
			}
			a += w;
		}
		g.globalAlpha = 1;
	}
	function hexagon(g, x, y, r, t) { g.beginPath(); for (let i = 0; i < 6; i++) g.lineTo(x + Math.sin(t + i * TAU / 6) * r, y + Math.cos(t + i * TAU / 6) * r); g.closePath(); }

	function draw() {
		const W = cv.width, m = W / 2;
		if (dirty) { paint(); dirty = false; }
		C.setTransform(1, 0, 0, 1, 0, 0); C.clearRect(0, 0, W, W); C.translate(m, m);
		// Glasring außen
		C.beginPath(); C.arc(0, 0, R + 9 * dpr, 0, TAU); C.strokeStyle = 'rgba(255,255,255,.2)'; C.lineWidth = 16 * dpr; C.stroke();
		C.beginPath(); C.arc(0, 0, R + 16.5 * dpr, 0, TAU); C.strokeStyle = 'rgba(255,255,255,.5)'; C.lineWidth = 1.2 * dpr; C.stroke();
		C.save(); C.rotate(rot - Math.PI / 2); C.drawImage(img, -m, -m);
		for (let i = 0; i < 24; i++) { C.beginPath(); C.arc(Math.cos(i * TAU / 24) * (R + 9 * dpr), Math.sin(i * TAU / 24) * (R + 9 * dpr), 2.6 * dpr, 0, TAU); C.fillStyle = i % 2 ? '#ffd0e4' : '#fff'; C.fill(); }
		C.restore();
		// Spiegelung, die stehen bleibt
		const gl = C.createLinearGradient(-R * .5, -R, R * .3, R * .5);
		gl.addColorStop(0, 'rgba(255,255,255,.34)'); gl.addColorStop(.45, 'rgba(255,255,255,.05)'); gl.addColorStop(.46, 'rgba(255,255,255,0)');
		C.beginPath(); C.arc(0, 0, R, 0, TAU); C.fillStyle = gl; C.fill();
		const sh = C.createRadialGradient(0, 0, R * .7, 0, 0, R); sh.addColorStop(0, 'rgba(10,2,30,0)'); sh.addColorStop(1, 'rgba(10,2,30,.3)');
		C.fillStyle = sh; C.fill();
		// Zeiger
		C.save(); C.translate(0, -R - 12 * dpr); C.rotate(flap);
		C.beginPath(); C.moveTo(0, 42 * dpr); C.lineTo(-15 * dpr, 3 * dpr); C.arc(0, 0, 15 * dpr, Math.PI * .94, Math.PI * .06); C.closePath();
		C.shadowColor = 'rgba(5,0,20,.7)'; C.shadowBlur = 12 * dpr; C.shadowOffsetY = 4 * dpr;
		const z = C.createLinearGradient(-14 * dpr, 0, 14 * dpr, 20 * dpr); z.addColorStop(0, '#fff'); z.addColorStop(1, '#cbb6f5'); C.fillStyle = z; C.fill();
		C.restore();
	}

	// ---- Punkte aus dem Chat, Namen beim Landen, Konfetti
	function goal() {
		const r = cv.getBoundingClientRect(), k = R / cv.width * r.width * .74, a = rot - Math.PI / 2;
		return { x: r.left + r.width / 2 + Math.cos(a) * k, y: r.top + r.height / 2 + Math.sin(a) * k };
	}
	function land(f) {
		if (segs.some(s => s.id === f.e.id)) return;
		segs.push({ ...f.e, cur: f.now ? f.e.w : f.e.w * .02, c: color++ % COLORS.length });
		dirty = true;
	}
	function effects(t, dt) {
		F.setTransform(1, 0, 0, 1, 0, 0); F.clearRect(0, 0, fx.width, fx.height); F.setTransform(dpr, 0, 0, dpr, 0, 0);
		const g = goal();
		for (const f of flights) {
			const p = Math.min(1, (t - f.t0) / f.ms), e = p < .5 ? 4 * p ** 3 : 1 - (-2 * p + 2) ** 3 / 2, q = 1 - e;
			const cx = (f.x + g.x) / 2, cy = Math.min(f.y, g.y) - 130, x = q * q * f.x + 2 * q * e * cx + e * e * g.x, y = q * q * f.y + 2 * q * e * cy + e * e * g.y, col = COLORS[f.c][0];
			f.tail.push([x, y]); if (f.tail.length > 16) f.tail.shift();
			f.tail.forEach(([a, b], i) => { F.globalAlpha = i / 16 * .5; F.beginPath(); F.arc(a, b, 1 + i * .42, 0, TAU); F.fillStyle = col; F.fill(); });
			F.globalAlpha = 1;
			const s = 8 + Math.sin(Math.min(1, p * 4) * Math.PI) * 5;
			F.shadowColor = col; F.shadowBlur = 20; F.beginPath(); F.arc(x, y, s, 0, TAU); F.fillStyle = '#fff'; F.fill(); F.shadowBlur = 0;
			F.beginPath(); F.arc(x, y, s * .62, 0, TAU); F.fillStyle = col; F.fill();
			if (p === 1) { f.done = true; land(f); pops.push({ x: g.x, y: g.y, t0: t, text: label(f.e), col }); }
		}
		flights = flights.filter(f => !f.done);
		for (const o of pops) {
			const a = (t - o.t0) / 1300, s = a < .18 ? .4 + a / .18 * .85 : 1.25 - Math.min(1, (a - .18) / .12) * .25;
			F.globalAlpha = Math.max(0, 1 - a * 1.9); F.beginPath(); F.arc(o.x, o.y, 10 + a * 90, 0, TAU); F.strokeStyle = '#fff'; F.lineWidth = 3; F.stroke();
			F.save(); F.globalAlpha = Math.min(1, (1 - a) * 3); F.translate(o.x, o.y - 20 - a * 34); F.scale(s, s);
			F.font = '700 26px "Segoe UI Variable Display","Segoe UI",sans-serif'; F.textAlign = 'center'; F.textBaseline = 'middle';
			const w = F.measureText(o.text).width + 34;
			F.beginPath(); F.roundRect(-w / 2, -22, w, 44, 22); F.fillStyle = 'rgba(28,12,54,.88)'; F.fill(); F.strokeStyle = o.col; F.lineWidth = 2; F.stroke();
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
	function party() {
		if (calm.matches) return;
		const r = cv.getBoundingClientRect();
		for (let i = 0; i < 130; i++) { const a = Math.random() * TAU, v = 260 + Math.random() * 620; bits.push({ x: r.left + r.width / 2, y: r.top + r.height / 2, vx: Math.cos(a) * v, vy: Math.sin(a) * v - 330, a: Math.random() * 6, va: (Math.random() - .5) * 9, r: 5 + Math.random() * 8, life: 1.8 + Math.random() * 1.4, col: i % 7 ? COLORS[i % COLORS.length][0] : '#fff' }); }
	}

	function frame(t) {
		raf = 0;
		if (!cv?.isConnected) { F.setTransform(1, 0, 0, 1, 0, 0); F.clearRect(0, 0, fx.width, fx.height); last = 0; return; }
		const dt = Math.min(.05, last ? (t - last) / 1000 : .016);
		last = t;
		// Riesiger Andrang, oder die Seite war im Hintergrund: die meisten kommen direkt drauf
		while (queue.length > 40) land({ e: queue.shift() });
		if (queue.length && !spin && t >= next) {
			// Kommen viele auf einmal, fliegen sie dichter hintereinander
			const e = queue.shift(), p = from(e);
			flights.push({ e, x: p.x, y: p.y, t0: t, ms: 1050, tail: [], c: (color + flights.length) % COLORS.length });
			next = t + Math.max(45, 260 - queue.length * 20);
		}
		let grow = false;
		for (const s of segs) if (s.cur !== s.w) { s.cur += (s.w - s.cur) * (1 - Math.exp(-dt * 7)); if (Math.abs(s.w - s.cur) < s.w * .004) s.cur = s.w; grow = dirty = true; }
		if (spin) {
			const p = Math.min(1, Math.max(0, (t - spin.t0) / spin.ms));
			rot = spin.a + (spin.b - spin.a) * curve(p);
			const u = pointed();
			if (u && u !== under) { under = u; flapV -= 9; onName(label(u)); if (p < 1) Ton.tick(Math.max(0, 1 - p * 1.35)); }
			if (p === 1) { won = spin.win; spin = null; rot %= TAU; dirty = true; party(); Ton.win(); onWin(segs.find(s => s.id === won)); }
		}
		flapV += (-flap * 420 - flapV * 17) * dt; flap = Math.max(-.55, flap + flapV * dt);
		const swing = Math.abs(flap) + Math.abs(flapV) > .01;
		draw(); effects(t, dt);
		if (queue.length || flights.length || pops.length || bits.length || grow || spin || swing) kick(); else last = 0;
	}

	function begin(win, left) {
		const p = place(win);
		if (!p) return;
		const goal = -(p.mid + (Math.random() - .5) * p.w * .72), turns = Math.max(1, Math.round(left / 1150));
		let b = goal + Math.ceil((rot - goal) / TAU) * TAU + turns * TAU;
		won = null; under = null; spin = { win, a: rot, b, t0: performance.now(), ms: Math.max(300, left) };
	}
	return {
		/** Hängt das Rad in die Seite. from(e) sagt, wo im Chat der Punkt startet. */
		mount(o) {
			cv = h('canvas', { role: 'img', ariaLabel: 'Glücksrad' }); C = cv.getContext('2d'); ({ from, onWin, onName } = o);
			R = 0; requestAnimationFrame(size); new ResizeObserver(size).observe(cv);
			if (won) queueMicrotask(() => onWin(segs.find(s => s.id === won)));
			return cv;
		},
		get turning() { return !!spin; }, get won() { return won; },
		sync(d) {
			const fresh = d.spin && d.spin.n !== seen, first = !used;
			used = true;
			if (d.n !== game) { game = d.n; segs = []; queue = []; flights = []; won = null; spin = null; color = 0; dirty = true; onWin(null); }
			const l = d.list.filter(e => e.w > 0 && (!e.out || e.id === d.spin?.win));
			if (fresh) {
				// Alle müssen drauf sein, bevor es losgeht
				seen = d.spin.n; queue = []; flights = [];
				const old = new Map(segs.map(s => [s.id, s]));
				segs = l.map(e => { const s = old.get(e.id); return { ...e, w: s?.w ?? e.w, cur: s?.w ?? e.w, c: s?.c ?? color++ % COLORS.length }; });
				dirty = true; onWin(null);
				begin(d.spin.win, d.spin.left);
				if (d.spin.left <= 0 && spin) { rot = spin.b % TAU; won = spin.win; spin = null; onWin(segs.find(s => s.id === won)); }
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
