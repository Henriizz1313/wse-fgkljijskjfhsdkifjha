'use strict';
// Spielt Clips von Twitch, ein YouTube-Video oder eigene Dateien nacheinander ab, oder zeigt nur das bewegte Bild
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
// ---- YouTube, mit dem offiziellen Player
let api = null;
const ytApi = () => api ||= new Promise((r, x) => {
	const s = document.createElement('script');
	window.onYouTubeIframeAPIReady = () => r(window.YT);
	s.src = 'https://www.youtube.com/iframe_api'; s.onerror = () => { api = null; s.remove(); x(Error('YouTube ist nicht erreichbar')); };
	document.head.append(s);
});
const YTF = { 2: 'Der Link stimmt nicht', 5: 'YouTube kann das Video hier nicht abspielen', 100: 'Das Video gibt es nicht oder es ist privat', 101: 'Das Video ist gesperrt oder darf nur auf YouTube laufen', 150: 'Das Video ist gesperrt oder darf nur auf YouTube laufen' };
/** Spielt das Video in Dauerschleife. Kommt zurück mit dem Grund, wenn es nicht weitergeht. */
async function youtube(y, ich) {
	const YT = await Promise.race([ytApi(), warte(15000).then(() => { throw Error('YouTube antwortet nicht'); })]);
	if (ich !== nr) return '';
	const d = document.createElement('div'), stumm = !S.pause.ton || Szene.P.has('klein');
	$('f').replaceChildren(d); name('', '');
	let grund = '', zeit = -1, lief = Date.now(), titel = '';
	const p = new YT.Player(d, {
		width: '100%', height: '100%', videoId: y.id || undefined,
		playerVars: { autoplay: 1, mute: stumm ? 1 : 0, controls: 0, disablekb: 1, rel: 0, iv_load_policy: 3, playsinline: 1, ...(y.ab && { start: y.ab }), ...(y.list && { list: y.list, listType: 'playlist', loop: 1 }) },
		events: {
			onReady: e => { if (!stumm) e.target.unMute(); e.target.playVideo(); },
			onStateChange: e => { if (e.data === 1) $('v').classList.add('auf'); if (e.data === 0 && !y.list) { e.target.seekTo(0); e.target.playVideo(); } },
			onError: e => { grund = YTF[e.data] || 'YouTube meldet Fehler ' + e.data; },
		},
	});
	while (ich === nr && !grund) {
		await warte(500);
		const t = p.getCurrentTime?.() ?? -1, v = p.getVideoData?.() || {};
		if (t !== zeit) { zeit = t; lief = Date.now(); }
		if (v.title && v.title !== titel) { titel = v.title; name(titel, v.author ? 'YouTube · ' + v.author : 'YouTube'); }
		if (Date.now() - lief > 40000) grund = 'YouTube spielt das Video nicht weiter';
	}
	p.destroy?.();
	return grund;
}
async function lauf() {
	const ich = ++nr; let was = S.pause.was;
	$('f').replaceChildren(); $('v').textContent = ''; $('v').classList.remove('auf');
	if (was === 'youtube' && !S.yt) was = 'bild';
	if (was === 'youtube') {
		leer(false);
		const grund = await youtube(S.yt, ich).catch(e => e.message);
		if (ich !== nr) return;
		console.warn(grund); $('f').replaceChildren(); name('', '');
		// In der Vorschau steht der Grund, im Stream laufen dafür die Clips
		if (Szene.P.has('klein')) { $('v').textContent = grund; $('v').classList.remove('auf'); return; }
		await zu(); was = 'clips';
	}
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
	const k = [d.pause.was, d.pause.folge, d.pause.ton, d.pause.was === 'eigene' && d.dateien, d.pause.was === 'youtube' && JSON.stringify(d.yt)].join();
	if (k !== art) { art = k; lauf().catch(e => { console.warn(e.message); art = ''; }); }
});
