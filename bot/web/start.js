'use strict';
const { $ } = Szene;
let ende = null, ganz = 1, S = null;
// Nur wenn OBS die Szene wirklich zeigt, startet der Countdown von selbst
if (window.obsstudio && !Szene.P.has('klein')) fetch('/api/offen', { method: 'POST', headers: { 'X-Bot': '1' }, body: '{}' }).catch(() => { });
function zeit() {
	if (!S) return;
	const s = ende === null ? null : Math.max(0, Math.ceil((ende - Date.now()) / 1000)), fertig = s === 0;
	document.body.classList.toggle('fertig', fertig); document.body.classList.toggle('ohne', s === null);
	const t = fertig ? S.start.ende : S.start.titel, z = s === null || fertig ? '' : Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0');
	if ($('t').textContent !== t) $('t').textContent = t;
	if ($('z').textContent !== z) $('z').textContent = z;
	$('b').firstChild.style.width = Math.min(100, 100 - (s || 0) / ganz * 100) + '%';
}
Szene.start(d => {
	const neu = d.left === null ? null : Date.now() + d.left;
	if (neu === null || ende === null || Math.abs(neu - ende) > 1500) { ende = neu; if (neu) ganz = Math.max(d.left / 1000, d.start.min * 60); }
	S = d;
	Szene.bild(Szene.P.get('bild') || d.start.bild); Szene.unten(d.letzte, d.start.letzte); zeit();
});
setInterval(zeit, 200);
