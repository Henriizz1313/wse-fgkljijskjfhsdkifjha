// Henriizz-Bot: Website auf http://localhost:8787, Twitch, Discord und die Verbindung zur Mod. Läuft nur auf diesem PC.
import http from 'node:http';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import crypto from 'node:crypto';
import { db, save, flush, setting, log, note, HERE } from './store.mjs';
import * as tw from './twitch.mjs';
import * as dc from './discord.mjs';
import * as care from './pflege.mjs';
import * as ki from './ki.mjs';
import * as keys from './keys.mjs';
import * as auth from './auth.mjs';
import * as skin from './skin.mjs';
import * as szenen from './szenen.mjs';

const PORT = +(process.env.BOT_PORT || 8787), HOSTS = new Set([`localhost:${PORT}`, `127.0.0.1:${PORT}`]);
const LINK = process.env.BOT_LINK || path.join(os.homedir(), '.henriizz-bot.json'), GAME_KEY = crypto.randomBytes(24).toString('hex');
const TYPES = { html: 'text/html; charset=utf-8', js: 'text/javascript; charset=utf-8', css: 'text/css; charset=utf-8', png: 'image/png' };
const WEB = Object.fromEntries(fs.readdirSync(path.join(HERE, 'web')).map(f => ['/' + f, path.join(HERE, 'web', f)]));

// ------------------------------------------------------------ Mod im Spiel
const game = { at: 0, state: null, todo: [] };
const CMDS = ['ga_start', 'ga_pause', 'ga_draw', 'ga_stop', 'au_start', 'au_pause', 'au_stop'];
const live = () => Date.now() - game.at < 6000;
/** Nur das eigene Minecraft-Konto darf in den Stream-Chat melden. */
const mine = s => { const o = db.set.game.owner.trim().toLowerCase(); return !o || String(s.name || '').toLowerCase() === o; };
const told = new Set(); // Nummern von Runden und Gewinnern, die schon dran waren
const once = k => { if (told.has(k)) return false; told.add(k); if (told.size > 500) told.delete(told.values().next().value); return true; };
function play(s) {
	const on = live(), old = game.state, G = db.set.game, me = mine(s);
	game.at = Date.now(); game.state = s;
	if (!on) note('spiel', 'Minecraft ist verbunden' + (s.name ? ': ' + s.name : ''));
	for (const [k, t] of [['giveaway', 'ein Giveaway'], ['auction', 'eine Auktion']]) {
		const a = s[k], b = old?.[k];
		if (!a.on || a.test || (!a.run && b?.on)) continue;
		// Lief die Runde schon, bevor der Bot an war, sagt er nichts mehr
		if ((!a.run || once(k + a.run)) && old && me && G.start) tw.say(`In Minecraft läuft jetzt ${t}${a.item ? ': ' + a.item : ''}!`);
	}
	for (const n of s.news || []) {
		if (!me || (n.id && !once('n' + n.id))) continue;
		const t = n.kind === 'auction' ? `${n.name} gewinnt die Auktion${n.prize ? ': ' + n.prize : ''}${n.sum ? ' für ' + n.sum : ''}!` : `${n.name} gewinnt das Giveaway in Minecraft${n.prize ? ': ' + n.prize : ''}!`;
		note('spiel', t);
		if (G.winner) tw.say(t);
	}
	if (me) szenen.mod(s.stream);
	return { do: game.todo.splice(0) };
}

// ------------------------------------------------------------ Website
const acc = a => a && { login: a.login, dead: !!a.dead, clip: !!a.clip, shout: !!a.shout, ads: !!a.ads, bet: !!a.bet };
/** Alles für die Website. Token und Anmeldungen sind nie dabei. */
const state = () => ({
	set: db.set, log: log.slice(-60), chat: tw.chat.slice(-80),
	twitch: { ...tw.st, on: !!(db.twitch.main || db.twitch.bot), clientId: db.twitch.clientId, channel: tw.channel(), typed: db.twitch.channel, main: acc(db.twitch.main), bot: acc(db.twitch.bot), login: Object.fromEntries(Object.entries(tw.st.login).map(([k, v]) => [k, { code: v.code, url: v.url, error: v.error }])) },
	discord: { ...dc.st, hasToken: !!db.discord.token, guild: db.discord.guild, invite: db.discord.invite, inviteUrl: dc.inviteUrl(), vt: dc.vt() },
	ga: { n: tw.ga.n, on: tw.ga.on, spin: tw.ga.spin && { n: tw.ga.spin.n, mode: tw.ga.spin.mode, win: tw.ga.spin.win, left: Math.max(0, tw.ga.spin.end - Date.now()) }, paused: !!tw.ga.paused, left: tw.ga.paused || (tw.ga.end ? Math.max(0, tw.ga.end - Date.now()) : 0), winner: tw.ga.winner && { name: tw.ga.winner.name, ign: tw.ga.winner.ign }, list: tw.ga.list.map(e => ({ id: e.id, name: e.name, ign: e.ign, out: !tw.inGame(e), w: tw.weight(e), sub: e.sub, vip: e.vip, mod: e.mod, follower: e.follower })) },
	poll: { on: tw.poll.on, ask: tw.poll.ask, opts: tw.poll.opts, count: tw.tally(), left: Math.max(0, tw.poll.end - Date.now()) },
	bet: tw.betInfo(),
	mods: db.web.mods, server: care.info(), ki: ki.info(),
	dateien: szenen.dateien(),
	keys: keys.list().reverse(), release: keys.release(),
	people: Object.entries(db.people).map(([id, p]) => ({ id, name: p.name, twitch: p.twitch?.name, sub: p.sub, roles: p.roles, ign: p.ign, answers: p.answers })),
	game: { on: live(), ...(live() && { ...game.state, mine: mine(game.state) }) },
});
const DO = {
	countdown: b => { if (!['los', 'stopp', 'plus'].includes(b.how)) throw Error('Kenne ich nicht'); szenen.countdown[b.how](); },
	letzterSub: b => tw.lastSub(b.name), dateiWeg: b => szenen.weg(String(b.name)),
	modAdd: b => auth.addMod(b.name), modDrop: b => auth.dropMod(String(b.id)),
	clientId(b) { const v = String(b.value).trim(); if (v && !/^[a-z0-9]{20,40}$/.test(v)) throw Error('Das sieht nicht wie eine Client-ID aus'); if (v !== db.twitch.clientId) { tw.logout('main'); tw.logout('bot'); } db.twitch.clientId = v; save(); },
	channel(b) { const v = String(b.value).replace(/^.*twitch\.tv\//i, '').trim().toLowerCase(); if (v && !/^\w{2,25}$/.test(v)) throw Error('Das ist kein Twitch-Name'); db.twitch.channel = v; save(); tw.connect(); },
	login: b => tw.login(b.who), logout: b => tw.logout(b.who),
	say(b) { if (!tw.say(b.text)) throw Error('Geht erst, wenn du bei Twitch angemeldet bist'); },
	hand: b => tw.hand(b.name, ['ban', 'frei'].includes(b.how) ? b.how : 'timeout', +b.secs || 600),
	probe: b => ({ result: tw.judge({ text: String(b.text), emotes: '' }, true) }),
	gaStart: () => tw.gaStart(), gaStop: () => tw.gaStop(), gaPause: () => tw.gaPause(), gaDraw: () => tw.gaDraw(),
	pollStart: b => tw.pollStart(b.ask, b.opts, +b.secs), pollStop: () => tw.pollStop(),
	betStart: b => tw.betStart(b.title, b.outs, +b.secs), betEnd: b => tw.betEnd(b.how, b.id),
	kiKey: b => ki.setKey(b.value), kiProbe: async b => ({ result: await ki.ask([{ role: 'user', content: String(b.text).slice(0, 1000) }]) }),
	seeMembers: () => dc.seeMembers(), youtube: b => care.youtube(b.value),
	vt: b => dc.setVt(b.value),
	discordToken: b => dc.setToken(b.value), guild: b => dc.pickGuild(String(b.id)), setup: () => dc.setup(), makePrivate: () => dc.makePrivate(), resend: b => dc.resend(String(b.id)),
	async lock(b) { await dc.lock(String(b.name), !!b.on); dc.table().catch(e => note('fehler', e.message)); },
	async keyNew(b) { const k = await keys.create(String(b.name).trim()); note('key', 'Key für ' + k.name + ' erstellt'); dc.table().catch(e => note('fehler', e.message)); return { key: k }; },
	game(b) { if (!CMDS.includes(b.cmd)) throw Error('Kenne ich nicht'); if (!live()) throw Error('Minecraft ist nicht verbunden'); if (!game.state.world) throw Error('Geh in Minecraft zuerst in eine Welt oder auf einen Server'); game.todo.push(b.cmd); },
};
const num = (v, lo, hi, d) => Number.isFinite(+v) ? Math.min(hi, Math.max(lo, +v)) : d, str = (v, n = 450) => String(v ?? '').slice(0, n);
const LISTS = {
	'guard.words': x => ({ text: str(x.text, 200).trim(), whole: !!x.whole, act: ['delete', 'timeout', 'ban'].includes(x.act) ? x.act : 'delete', secs: num(x.secs, 1, 1209600, 600) }),
	commands: x => ({ name: str(x.name, 30).trim().replace(/\s+/g, ''), text: str(x.text), cd: num(x.cd, 0, 3600, 10), role: ['alle', 'sub', 'vip', 'mod'].includes(x.role) ? x.role : 'alle' }),
	timers: x => ({ text: str(x.text), min: num(x.min, 1, 1440, 15), lines: num(x.lines, 0, 1000, 5), on: !!x.on }),
};

async function body(q) {
	let s = '';
	for await (const c of q) if ((s += c).length > 300000) throw Error('Zu groß');
	return s ? JSON.parse(s) : {};
}
/** Antwort an die Mod. Die Stream-Sachen bekommt nur der eigene Account. */
const play2 = async (r, s) => { const o = play(s); send(r, 200, mine(s) ? { ...o, ...(s.stream && { stream: await szenen.info() }), ...(s.folgt && { folgt: await tw.folger() }) } : o); };
// Diese Seiten laufen in OBS und dürfen in der Website als Vorschau stehen. Das Pausen-Bild zeigt den Clip-Player von Twitch
const OBS = new Set(['/start.html', '/pause.html', '/letzte.html']);
const send = (r, code, o) => { r.writeHead(code, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' }); r.end(JSON.stringify(o)); };
const server = http.createServer(async (q, r) => {
	try {
		// Andere Websites im Browser dürfen hier nichts lesen oder ändern
		if (!HOSTS.has(q.headers.host)) return send(r, 403, { error: 'nein' });
		const p = q.url.split('?')[0];
		if (p === '/game' && q.method === 'POST') return q.headers['x-bot-key'] === GAME_KEY ? play2(r, await body(q)) : send(r, 403, {});
		if (q.method === 'GET') {
			if (p === '/api/state') { const me = auth.who(q); return me ? send(r, 200, { ...(me.role === 'owner' ? state() : auth.modView(state())), me }) : send(r, 401, auth.gate()); }
			if (p === '/api/subziel') return send(r, 200, tw.subGoal()); // nur die zwei Zahlen, OBS ist nicht angemeldet
			if (p === '/api/szene') return send(r, 200, await szenen.info());
			if (p === '/api/clips') return send(r, 200, await tw.clips());
			if (p.startsWith('/eigene/')) { let n = ''; try { n = decodeURIComponent(p.slice(8)); } catch { } if (!szenen.zeigen(n, q, r)) send(r, 404, {}); return; }
			if (p.startsWith('/kopf/')) { // Gesicht vom Minecraft-Skin für die Giveaways
				const s = auth.who(q) && await skin.load(p.slice(6)).catch(() => null);
				if (!s?.img) return send(r, 404, {});
				r.writeHead(200, { 'Content-Type': 'image/png', 'Cache-Control': 'private, max-age=600' });
				return r.end(skin.face(s));
			}
			const f = WEB[p === '/' ? '/index.html' : p];
			if (!f) return send(r, 404, {});
			r.writeHead(200, { 'Content-Type': TYPES[f.split('.').pop()] || 'application/octet-stream', 'Cache-Control': 'no-cache', 'X-Frame-Options': OBS.has(p) ? 'SAMEORIGIN' : 'DENY', 'Content-Security-Policy': "default-src 'self'; style-src 'self' 'unsafe-inline'" + (p === '/pause.html' ? '; script-src \'self\' https://www.youtube.com; frame-src https://clips.twitch.tv https://www.youtube.com' : '') });
			return fs.createReadStream(f).pipe(r);
		}
		if (q.method !== 'POST' || q.headers['x-bot'] !== '1') return send(r, 403, {});
		if (p === '/api/offen') { szenen.countdown.offen(); return send(r, 200, {}); } // OBS ist nicht angemeldet, darf aber nur das
		if (p === '/api/datei') return auth.who(q)?.role === 'owner' ? send(r, 200, await szenen.hochladen(q, new URL(q.url, 'http://x').searchParams.get('name') || '')) : send(r, 403, { error: 'Das darf nur der Streamer' });
		const b = await body(q);
		if (p === '/api/login') {
			if (!Object.hasOwn(auth.LOGIN, b.act)) return send(r, 404, { error: 'Kenne ich nicht' });
			const { cookie, ...o } = await auth.LOGIN[b.act](b, q);
			if (cookie) r.setHeader('Set-Cookie', cookie);
			return send(r, 200, o);
		}
		const me = auth.who(q), mod = me?.role !== 'owner';
		if (!me) return send(r, 401, { error: 'Melde dich zuerst an' });
		if (mod && !(p === '/api/set' ? auth.modSet(String(b.path)) : p === '/api/do' && auth.MOD_DO.has(b.act))) return send(r, 403, { error: 'Das darf nur der Streamer' });
		if (p === '/api/pw') { r.setHeader('Set-Cookie', await auth.change(b.old, b.pw)); return send(r, 200, {}); }
		if (mod && (p === '/api/set' || ['hand', 'say'].includes(b.act))) note('zugang', `${me.name} (Mod): ` + (p === '/api/set' ? 'hat ' + b.path + ' geändert' : b.act === 'say' ? 'schreibt „' + String(b.text).slice(0, 80) + '“' : b.how + ' ' + String(b.name).slice(0, 25)));
		if (p === '/api/set') {
			const fix = LISTS[b.path];
			setting(b.path, fix && Array.isArray(b.value) ? b.value.slice(0, 500).map(fix) : b.value);
			return send(r, 200, {});
		}
		if (p === '/api/do' && Object.hasOwn(DO, b.act)) return send(r, 200, await DO[b.act](b) || {});
		send(r, 404, { error: 'Kenne ich nicht' });
	} catch (e) { send(r, 400, { error: e.message }); }
});
server.on('error', e => {
	console.log(e.code === 'EADDRINUSE' ? 'Der Bot läuft schon. Öffne http://localhost:' + PORT : e.message);
	process.exit(e.code === 'EADDRINUSE' ? 0 : 1);
});
server.listen(PORT, '127.0.0.1', () => {
	fs.writeFileSync(LINK, JSON.stringify({ port: PORT, key: GAME_KEY }));
	console.log(`Henriizz-Bot läuft. Website: http://localhost:${PORT}\nLass dieses Fenster offen, solange der Bot arbeiten soll.`);
	note('start', 'Der Bot ist gestartet');
	tw.connect(); tw.checkSubs(); dc.connect();
});
process.on('unhandledRejection', e => note('fehler', e?.message || String(e)));
for (const s of ['SIGINT', 'SIGTERM', 'SIGHUP']) process.on(s, () => { flush(); process.exit(0); });
