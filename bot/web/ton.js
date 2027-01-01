'use strict';
/** Töne vom Glücksrad, alle hier im Browser erzeugt. Die Lautstärke merkt sich der Browser. */
const Ton = (() => {
	let ctx, out, hiss, last = 0, vol = 60;
	try { const v = localStorage.getItem('radton'); if (v !== null) vol = Math.min(100, Math.max(0, +v || 0)); } catch { }
	const gain = () => (vol / 100) ** 2 * .9;
	function ready() {
		if (!ctx) {
			ctx = new AudioContext(); out = ctx.createGain(); out.gain.value = gain();
			const lim = ctx.createDynamicsCompressor(); out.connect(lim).connect(ctx.destination);
			hiss = ctx.createBuffer(1, ctx.sampleRate * .03, ctx.sampleRate);
			const d = hiss.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / d.length) ** 3;
		}
		if (ctx.state === 'suspended') ctx.resume();
		return vol > 0 && ctx.state !== 'closed';
	}
	// Browser erlauben Ton erst nach dem ersten Klick auf der Seite
	addEventListener('pointerdown', () => ready(), { passive: true });
	addEventListener('keydown', () => ready(), { passive: true });
	function note(f, at, len, loud, type = 'sine') {
		const o = ctx.createOscillator(), g = ctx.createGain();
		o.type = type; o.frequency.value = f;
		g.gain.setValueAtTime(0, at); g.gain.linearRampToValueAtTime(loud, at + .006); g.gain.exponentialRampToValueAtTime(.0008, at + len);
		o.connect(g).connect(out); o.start(at); o.stop(at + len + .02);
	}
	return {
		get vol() { return vol; },
		set vol(v) { vol = v; if (out) out.gain.setTargetAtTime(gain(), ctx.currentTime, .02); try { localStorage.setItem('radton', v); } catch { } },
		/** Ein Klacken, wenn der Zeiger über einen Namen springt. fast: 0 = langsam, 1 = schnell. */
		tick(fast) {
			const now = performance.now();
			if (now - last < 32 || !ready()) return;
			last = now;
			const t = ctx.currentTime, s = ctx.createBufferSource(), b = ctx.createBiquadFilter(), g = ctx.createGain();
			s.buffer = hiss; b.type = 'bandpass'; b.Q.value = 2.2; b.frequency.value = 1700 + fast * 900 + Math.random() * 160; g.gain.value = 1.5 - fast * .8;
			s.connect(b).connect(g).connect(out); s.start(t);
			note(360 + fast * 130, t, .045, .3 - fast * .16, 'triangle');
		},
		/** Gewonnen: kurzer Lauf nach oben, dann ein voller Akkord mit Glitzern. */
		win() {
			if (!ready()) return;
			const t = ctx.currentTime + .03;
			[523.25, 659.25, 783.99].forEach((f, i) => { note(f, t + i * .11, .4, .24, 'triangle'); note(f * 2, t + i * .11, .25, .06); });
			for (const f of [261.63, 523.25, 659.25, 783.99, 1046.5]) { note(f, t + .36, 1.9, .15, 'triangle'); note(f * 2.005, t + .36, 1.2, .035); }
			for (let i = 0; i < 9; i++) note([2093, 2637, 3136, 4186][i % 4], t + .5 + i * .085, .32, .04);
		},
	};
})();
