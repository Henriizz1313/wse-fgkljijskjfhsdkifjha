// Start-Bild, Pausen-Bild, letzter Sub und Follower für OBS. Die Seiten holen alles hier ab.
import fs from 'node:fs';
import path from 'node:path';
import { db, save, DIR } from './store.mjs';
import * as tw from './twitch.mjs';

const S = () => db.set.szenen, MEDIA = path.join(DIR, 'szenen');
export const ARTEN = { png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg', webp: 'image/webp', gif: 'image/gif', mp4: 'video/mp4', webm: 'video/webm' };
const MAX = 600e6;
const ext = n => n.split('.').pop().toLowerCase();

// ------------------------------------------------------------ Countdown
let ende = 0;
export const countdown = {
	los() { ende = Date.now() + Math.min(180, Math.max(1, S().start.min)) * 60000; },
	stopp() { ende = 0; },
	plus() { ende = Math.max(ende, Date.now()) + 60000; },
	/** OBS zeigt die Szene gerade an: läuft noch nichts, geht der Countdown von vorn los. */
	offen() { if (S().start.auto && ende < Date.now()) countdown.los(); },
};

// ------------------------------------------------------------ eigene Bilder und Videos
export const dateien = () => { try { return fs.readdirSync(MEDIA).filter(f => ARTEN[ext(f)]).sort(); } catch { return []; } };
export async function hochladen(q, name) {
	name = path.basename(String(name)).normalize('NFC').replace(/[^\p{L}\p{N} ._()-]/gu, '_').replace(/^\.+/, '').slice(-80);
	if (!name || !ARTEN[ext(name)] || !name.includes('.')) throw Error('Das geht nicht. Nimm PNG, JPG, WEBP, GIF, MP4 oder WEBM');
	fs.mkdirSync(MEDIA, { recursive: true });
	const f = path.join(MEDIA, name), neu = f + '.neu', w = fs.createWriteStream(neu);
	try {
		let n = 0;
		for await (const c of q) { if ((n += c.length) > MAX) throw Error('Die Datei ist zu groß (höchstens 600 MB)'); if (!w.write(c)) await new Promise(r => w.once('drain', r)); }
		await new Promise((r, x) => w.end(e => e ? x(e) : r()));
		if (!n) throw Error('Die Datei ist leer');
		fs.renameSync(neu, f);
	} catch (e) { w.destroy(); fs.rmSync(neu, { force: true }); throw e; }
	return { name };
}
export function weg(name) {
	if (!dateien().includes(name)) throw Error('Die Datei gibt es nicht');
	fs.rmSync(path.join(MEDIA, name));
	for (const k of ['start', 'pause']) if (S()[k].bild === 'eigen:' + name) S()[k].bild = 'eis';
	save();
}
/** Schickt eine eigene Datei, Videos auch in Stücken. */
export function zeigen(name, q, r) {
	if (!dateien().includes(name)) return false;
	const f = path.join(MEDIA, name), size = fs.statSync(f).size, m = /^bytes=(\d*)-(\d*)$/.exec(q.headers.range || ''), H = { 'Content-Type': ARTEN[ext(name)], 'Accept-Ranges': 'bytes', 'Cache-Control': 'no-cache', 'X-Content-Type-Options': 'nosniff' };
	let a = 0, b = size - 1;
	if (m && (m[1] || m[2])) {
		if (m[1]) { a = +m[1]; if (m[2]) b = Math.min(b, +m[2]); } else a = Math.max(0, size - m[2]);
		if (a > b) { r.writeHead(416, { 'Content-Range': 'bytes */' + size }); r.end(); return true; }
		r.writeHead(206, { ...H, 'Content-Range': `bytes ${a}-${b}/${size}`, 'Content-Length': b - a + 1 });
	} else r.writeHead(200, { ...H, 'Content-Length': size });
	const s = fs.createReadStream(f, { start: a, end: b });
	s.on('error', () => r.destroy()); r.on('close', () => s.destroy());
	s.pipe(r);
	return true;
}

/** Liest aus einem YouTube-Link Video, Playlist und Startzeit. null = kein brauchbarer Link. */
export function youtube(link) {
	let u; try { u = new URL(/^https?:\/\//i.test(link = String(link).trim()) ? link : 'https://' + link); } catch { return null; }
	const host = u.hostname.toLowerCase().replace(/^(www|m|music)\./, ''), q = u.searchParams, p = u.pathname.split('/').filter(Boolean);
	if (!['youtube.com', 'youtu.be', 'youtube-nocookie.com'].includes(host)) return null;
	const roh = host === 'youtu.be' ? p[0] : q.get('v') || (['shorts', 'live', 'embed', 'v'].includes(p[0]) ? p[1] : ''), id = /^[\w-]{11}$/.test(roh || '') ? roh : '';
	// Mixe (RD...) gehen im eingebetteten Player nicht, dann läuft nur das Video
	const list = /^(PL|UU|OL|FL)[\w-]{8,60}$/.test(q.get('list') || '') ? q.get('list') : '';
	const t = /^(?:(\d+)h)?(?:(\d+)m)?(?:(\d+)s?)?$/.exec(q.get('t') || q.get('start') || ''), ab = t ? (t[1] || 0) * 3600 + (t[2] || 0) * 60 + +(t[3] || 0) : 0;
	return id || list ? { id, list, ab: Math.min(ab, 86400) } : null;
}

/** Für die Anzeigen in OBS und für die Mod. Nur Sachen, die auch im Stream zu sehen sind. */
export async function info() {
	const { start, pause, letzte } = S();
	return { start, pause, yt: youtube(pause.yt), letzteBild: letzte.bild, left: ende ? Math.max(0, ende - Date.now()) : null, letzte: await tw.letzte(), dateien: dateien() };
}
/** Was die Mod ändern darf. */
export function mod(l) {
	for (const x of Array.isArray(l) ? l.slice(0, 30) : []) {
		if (Object.hasOwn(countdown, x.k) && x.k !== 'offen') countdown[x.k]();
		else if (/^(start|pause|letzte)\.\w+$/.test(x.k)) setzen(x.k, x.v);
	}
}
function setzen(k, v) {
	const [a, b] = k.split('.'), o = S()[a];
	if (!Object.hasOwn(o, b) || typeof o[b] !== typeof v || (typeof v === 'number' && !Number.isFinite(v))) return;
	o[b] = typeof v === 'string' ? v.slice(0, 300) : v;
	save();
}
