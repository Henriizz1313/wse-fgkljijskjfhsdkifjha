'use strict';
// Spielt Clips von Twitch oder eigene Dateien nacheinander ab, oder zeigt nur das bewegte Bild
const { $ } = Szene, warte = ms => new Promise(r => setTimeout(r, ms));
let S = null, nr = 0, art = '';
const mischen = l => { for (let i = l.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [l[i], l[j]] = [l[j], l[i]]; } return l; };
function name(t, k) { const b = document.createElement('b'), d = document.createElement('div'); b.textContent = t || ''; d.className = 'k'; d.textContent = k || ''; $('n').replaceChildren(b, d); }
const leer = an => document.body.classList.toggle('leer', an);
const zu = async t => { $('v').textContent = t || ''; $('v').classList.remove('auf'); await warte(650); };
async function clip(c, ich) {
	const f = document.createElement('iframe');
	f.allow = 'autoplay; fullscreen'; f.src = `https://clips.twitch.tv/embed?clip=${encodeURIComponent(c.id)}&parent=${location.hostname}&autoplay=true&muted=${!S.pause.ton || Szene.P.has('klein')}`;
	const da = new Promise(r => f.onload = r);
	$('f').replaceChildren(f); name(c.titel, 'Clip von ' + c.von);
	await Promise.race([da, warte(8000)]);
	await warte(1200); $('v').classList.add('auf');
	for (const e = Date.now() + c.secs * 1000 + 300; Date.now() < e && ich === nr;) await warte(200);
}
async function datei(n, ich) {
	const video = /\.(mp4|webm)$/i.test(n), e = document.createElement(video ? 'video' : 'img');
	let fertig = false;
	e.onended = e.onerror = () => fertig = true;
	if (video) { e.autoplay = true; e.muted = !S.pause.ton || Szene.P.has('klein'); }
	e.src = '/eigene/' + encodeURIComponent(n); $('f').replaceChildren(e); name('', '');
	await warte(400); $('v').classList.add('auf');
	for (const x = Date.now() + 9000; !fertig && ich === nr && (video || Date.now() < x);) await warte(200);
	if (e.error) await warte(3000);
}
async function lauf() {
	const ich = ++nr, was = S.pause.was;
	$('f').replaceChildren();
	while (ich === nr) {
		let l = [];
		if (was === 'clips') { l = await (await fetch('/api/clips')).json().catch(() => []); l.sort((a, b) => S.pause.folge === 'beliebt' ? b.views - a.views : b.at - a.at); if (S.pause.folge === 'zufall') mischen(l); } else if (was === 'eigene') l = mischen(S.dateien.slice());
		leer(!l.length);
		if (!l.length) { $('f').replaceChildren(); await warte(was === 'bild' ? 1000 : 5000); continue; }
		for (const x of l) { if (ich !== nr) return; await (was === 'clips' ? clip(x, ich) : datei(x, ich)); if (ich !== nr) return; await zu(); }
	}
}
Szene.start(d => {
	S = d;
	Szene.bild(Szene.P.get('bild') || d.pause.bild); Szene.unten(d.letzte, d.pause.letzte);
	if ($('t').textContent !== d.pause.titel) $('t').textContent = d.pause.titel;
	const k = [d.pause.was, d.pause.folge, d.pause.ton, d.pause.was === 'eigene' && d.dateien].join();
	if (k !== art) { art = k; lauf().catch(e => { console.warn(e.message); art = ''; }); }
});
