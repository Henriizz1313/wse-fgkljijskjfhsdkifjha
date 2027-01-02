'use strict';
// Gemeinsam für Start-Bild, Pausen-Bild und die Anzeige „Letzter Sub“: Hintergrund, Farben und Namen
const Szene = (() => {
	const P = new URLSearchParams(location.search), $ = id => document.getElementById(id);
	let was = '', lauf = 0;
	function farben(k) { Bilder.ton(k).forEach((f, i) => document.body.style.setProperty('--' + 'abc'[i], f)); }
	/** Bild wechseln, nur wenn es ein anderes ist. */
	function bild(k) {
		if (k === was) return;
		was = k; const nr = ++lauf, box = $('bild');
		farben(k);
		if (k.startsWith('eigen:')) {
			const u = '/eigene/' + encodeURIComponent(k.slice(6)), e = document.createElement(/\.(mp4|webm)$/i.test(k) ? 'video' : 'img');
			if (e.tagName === 'VIDEO') Object.assign(e, { muted: true, loop: true, autoplay: true });
			e.src = u; box.replaceChildren(e);
			return;
		}
		const c = document.createElement('canvas'), x = c.getContext('2d'), t0 = performance.now();
		let gross = P.has('klein') ? 640 : 1920, n = 0, sum = 0, alt = t0;
		const size = () => { c.width = gross; c.height = Math.round(gross * 9 / 16); };
		size(); box.replaceChildren(c);
		requestAnimationFrame(function zeichne(t) {
			if (nr !== lauf) return;
			Bilder.malen(x, k, 20 + (t - t0) / 1000);
			// Schafft der PC es nicht flüssig, wird feiner Kram etwas gröber gerechnet
			if (++n > 10) sum += Math.min(t - alt, 200);
			alt = t;
			if (n === 50) { if (sum / 40 > 42 && gross > 900) { gross = Math.round(gross * .7); size(); } n = 0; sum = 0; }
			requestAnimationFrame(zeichne);
		});
	}
	function unten(l, an) {
		const k = JSON.stringify([l, an]), box = $('unten');
		if (box.dataset.k === k) return;
		box.dataset.k = k; box.replaceChildren();
		if (!an) return;
		for (const [t, n] of [['Letzter Sub', l.sub], ['Letzter Follower', l.follower]]) {
			const d = document.createElement('div'), a = document.createElement('div'), b = document.createElement('div');
			if (n) { a.className = 'k'; a.textContent = t; b.className = 's'; b.textContent = n; d.append(a, b); }
			box.append(d);
		}
	}
	/** Fragt jede Sekunde den Bot. Ist er aus, läuft das Bild einfach weiter. */
	async function start(f, ms = 1000) {
		for (;;) {
			try { await f(await (await fetch('/api/szene', { cache: 'no-store' })).json()); } catch (e) { console.warn(e.message); }
			await new Promise(r => setTimeout(r, ms));
		}
	}
	return { $, P, bild, farben, unten, start };
})();
