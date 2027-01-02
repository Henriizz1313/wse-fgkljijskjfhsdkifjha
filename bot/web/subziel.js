'use strict';
// Anzeige für OBS: fragt alle paar Sekunden den Bot. Ist er aus, bleibt die letzte Zahl stehen.
const z = document.getElementById('z');
let old = null;
function fit() { z.style.transform = ''; const w = innerWidth - 60; if (z.offsetWidth > w) z.style.transform = `scale(${w / z.offsetWidth})`; }
async function load() {
	try {
		const d = await (await fetch('/api/subziel', { cache: 'no-store' })).json(), t = `${d.text} ${d.subs ?? '–'}/${d.goal}`.trim();
		if (z.textContent !== t) { z.textContent = t; fit(); }
		if (old !== null && d.subs > old) { z.classList.add('neu'); setTimeout(() => z.classList.remove('neu'), 2500); }
		old = d.subs;
	} catch { }
}
addEventListener('resize', fit);
load(); setInterval(load, 3000);
