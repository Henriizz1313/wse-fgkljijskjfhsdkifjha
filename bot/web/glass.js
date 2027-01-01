'use strict';
// Licht und Tiefe folgen der Maus. Rechnet nur, solange sich etwas bewegt.
(() => {
	const calm = matchMedia('(prefers-reduced-motion: reduce)'), lamp = document.getElementById('lamp'), nav = document.getElementById('nav');
	const layers = [...document.querySelectorAll('#sky svg')].map(e => [e, +e.dataset.d]);
	let tx = innerWidth / 2, ty = innerHeight / 3, x = tx, y = ty, raf = 0;
	function tick() {
		x += (tx - x) * .14; y += (ty - y) * .14;
		const px = x / innerWidth - .5, py = y / innerHeight - .5;
		lamp.style.transform = `translate3d(${x}px,${y}px,0)`;
		for (const [e, d] of layers) e.style.transform = `translate3d(${-px * d * 2}px,${-py * d * 2}px,0)`;
		const boxes = [...document.querySelectorAll('.glass')].map(e => [e, e.getBoundingClientRect()]);
		for (const [e, r] of boxes) {
			const k = r.width / e.offsetWidth || 1;
			e.style.setProperty('--x', (x - r.left) / k + 'px'); e.style.setProperty('--y', (y - r.top) / k + 'px');
		}
		raf = Math.abs(tx - x) + Math.abs(ty - y) > .4 ? requestAnimationFrame(tick) : 0;
	}
	addEventListener('pointermove', e => {
		if (calm.matches || e.pointerType === 'touch') return;
		tx = e.clientX; ty = e.clientY;
		raf ||= requestAnimationFrame(tick);
	}, { passive: true });

	// Menü wie eine Lupe: was nah an der Maus ist, wird größer
	nav.addEventListener('pointermove', e => {
		if (calm.matches || e.pointerType === 'touch' || innerWidth <= 860) return;
		const top = nav.getBoundingClientRect().top;
		for (const a of nav.children) {
			const d = Math.abs(e.clientY - top - (a.offsetTop - nav.offsetTop) - a.offsetHeight / 2), s = Math.max(0, 1 - d / 105);
			a.style.transform = `translateX(${s * s * 7}px) scale(${1 + .17 * s * s})`;
		}
	});
	nav.addEventListener('pointerleave', () => { for (const a of nav.children) a.style.transform = ''; });
})();
