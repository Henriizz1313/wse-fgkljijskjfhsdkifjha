// Twitch: Anmeldung, Chat lesen und schreiben, Chat-Schutz, Befehle, Giveaways und Umfragen.
import * as ki from './ki.mjs';
import { modKind, modText, norm } from './modfrage.mjs';
import { guide } from './guide.mjs';
import { db, save, note } from './store.mjs';

const ID = process.env.BOT_TWITCH_ID || 'https://id.twitch.tv', API = process.env.BOT_TWITCH_API || 'https://api.twitch.tv/helix', IRC = process.env.BOT_TWITCH_IRC || 'wss://irc-ws.chat.twitch.tv:443';
const MODS = 'chat:read chat:edit moderator:manage:banned_users moderator:manage:chat_messages';
const SCOPES = { main: MODS + ' channel:read:subscriptions moderator:read:followers clips:edit moderator:manage:shoutouts channel:read:ads channel:manage:predictions', bot: MODS };

const NEEDS = { clip: 'clips:edit', shout: 'moderator:manage:shoutouts', ads: 'channel:read:ads', bet: 'channel:manage:predictions' }; // wofür man welche Erlaubnis braucht

export const hooks = { code: async () => {}, sub: async () => {}, subs: async () => {}, clip: async () => {} };
export const chat = []; // letzte Nachrichten für die Website
export const st = { irc: 'aus', note: '', login: {}, subs: -1, subsNote: '', channelId: '', ad: null };
const S = () => db.set, T = () => db.twitch;
export const channel = () => (T().main?.login || T().channel || '').toLowerCase();
const actor = () => T().bot || T().main;
const channelId = () => T().main?.id || st.channelId;
let mid = Date.now();
const show = m => { chat.push({ id: ++mid, at: Date.now(), ...m }); if (chat.length > 150) chat.shift(); };

// ------------------------------------------------------------ Anmeldung (Zahl auf twitch.tv/activate)
const form = o => ({ method: 'POST', body: new URLSearchParams(o) });
export async function login(who) {
	if (!SCOPES[who]) throw Error('Unbekanntes Konto');
	if (!T().clientId) throw Error('Trag zuerst die Client-ID ein');
	const r = await fetch(ID + '/oauth2/device', form({ client_id: T().clientId, scopes: SCOPES[who] })), j = await r.json().catch(() => ({}));
	if (!r.ok) throw Error('Twitch nimmt die Client-ID nicht an' + (j.message ? ': ' + j.message : ''));
	const me = st.login[who] = { code: j.user_code, url: j.verification_uri, until: Date.now() + j.expires_in * 1000 };
	(async () => {
		while (st.login[who] === me && Date.now() < me.until) {
			await sleep((j.interval || 5) * 1000);
			if (st.login[who] !== me) return;
			try {
				const q = await fetch(ID + '/oauth2/token', form({ client_id: T().clientId, scopes: SCOPES[who], device_code: j.device_code, grant_type: 'urn:ietf:params:oauth:grant-type:device_code' })), t = await q.json();
				if (!q.ok) { if (/pending|slow/i.test(t.message || '')) continue; me.error = t.message || 'Hat nicht geklappt'; return; }
				const v = await (await fetch(ID + '/oauth2/validate', { headers: { Authorization: 'OAuth ' + t.access_token } })).json();
				T()[who] = { access: t.access_token, refresh: t.refresh_token, until: Date.now() + t.expires_in * 1000, id: v.user_id, login: v.login, ...Object.fromEntries(Object.entries(NEEDS).map(([k, s]) => [k, (v.scopes || []).includes(s)])) };
				delete st.login[who];
				save();
				note('twitch', (who === 'bot' ? 'Bot-Konto' : 'Dein Konto') + ' angemeldet: ' + v.login);
				connect();
				checkSubs();
				return;
			} catch { /* kurz kein Internet: gleich noch mal */ }
		}
		if (st.login[who] === me) me.error = 'Die Zeit ist abgelaufen';
	})();
}
/** Nur schauen, wer jemand ist: ohne Rechte, und die Anmeldung wird danach gleich weggeworfen. */
export async function device() {
	const r = await fetch(ID + '/oauth2/device', form({ client_id: T().clientId, scopes: '' })), j = await r.json().catch(() => ({}));
	if (!r.ok) throw Error('Twitch antwortet gerade nicht. Versuch es gleich noch mal');
	let next = 0;
	return {
		code: j.user_code, url: j.verification_uri,
		async poll() {
			if (Date.now() < next) return null;
			next = Date.now() + (j.interval || 5) * 1000;
			const q = await fetch(ID + '/oauth2/token', form({ client_id: T().clientId, scopes: '', device_code: j.device_code, grant_type: 'urn:ietf:params:oauth:grant-type:device_code' })), t = await q.json().catch(() => ({}));
			if (!q.ok) { if (/pending|slow/i.test(t.message || '') || q.status >= 500) return null; throw Error('Die Anmeldung hat nicht geklappt'); }
			const v = await (await fetch(ID + '/oauth2/validate', { headers: { Authorization: 'OAuth ' + t.access_token } })).json();
			fetch(ID + '/oauth2/revoke', form({ client_id: T().clientId, token: t.access_token })).catch(() => { });
			if (!v.user_id || v.client_id && v.client_id !== T().clientId) throw Error('Die Anmeldung hat nicht geklappt');
			return { id: v.user_id, login: v.login };
		},
	};
}
export async function find(name) {
	name = String(name).replace(/^@/, '').trim().toLowerCase();
	if (!/^\w{2,25}$/.test(name)) throw Error('Trag einen Twitch-Namen ein');
	const u = (await helix(T().main, 'GET', '/users' + q({ login: name }))).data?.[0];
	if (!u) throw Error('Den Namen gibt es auf Twitch nicht');
	return u;
}
/** Der laufende Stream, null = nicht live, undefined = weiß ich gerade nicht. */
export async function stream() {
	if (!T().main || T().main.dead) return;
	return (await helix(T().main, 'GET', '/streams' + q({ user_id: T().main.id }))).data?.[0] || null;
}
export function logout(who) {
	if (!SCOPES[who]) return;
	T()[who] = null;
	delete st.login[who];
	save();
	connect();
}

const sleep = ms => new Promise(r => setTimeout(r, ms));
const fresh = new WeakMap();
function refresh(a) {
	if (fresh.has(a)) return fresh.get(a);
	const p = (async () => {
		const r = await fetch(ID + '/oauth2/token', form({ client_id: T().clientId, grant_type: 'refresh_token', refresh_token: a.refresh })), t = await r.json().catch(() => ({}));
		if (r.status === 400 || r.status === 401) { a.dead = true; save(); throw Error(a.login + ' muss sich bei Twitch neu anmelden'); }
		if (!r.ok) throw Error('Twitch antwortet gerade nicht');
		a.access = t.access_token; a.refresh = t.refresh_token || a.refresh; a.until = Date.now() + t.expires_in * 1000; delete a.dead;
		save();
	})().finally(() => fresh.delete(a));
	fresh.set(a, p);
	return p;
}
async function helix(a, method, path, body) {
	if (!a) throw Error('Melde dich zuerst bei Twitch an');
	if (a.until < Date.now() + 120000) await refresh(a);
	for (let i = 0; ; i++) {
		const r = await fetch(API + path, { method, headers: { 'Client-Id': T().clientId, Authorization: 'Bearer ' + a.access, ...(body && { 'Content-Type': 'application/json' }) }, body: body && JSON.stringify(body) });
		if (r.status === 401 && i === 0) { await refresh(a); continue; }
		const j = r.status === 204 ? {} : await r.json().catch(() => ({}));
		if (!r.ok) throw Object.assign(Error(j.message || 'Twitch-Fehler ' + r.status), { status: r.status });
		return j;
	}
}
const q = o => '?' + new URLSearchParams(o);

// ------------------------------------------------------------ Chat
let ws, tries = 0, retry, alive = 0, members = '';
export function connect() {
	clearTimeout(retry);
	if (ws) { const o = ws; ws = null; try { o.close(); } catch { } }
	st.channelId = '';
	const ch = channel();
	if (!/^\w{2,25}$/.test(ch)) { st.irc = 'aus'; return; }
	st.irc = 'verbindet';
	const a = actor(), w = ws = new WebSocket(IRC);
	w.onopen = async () => {
		try { if (a && !a.dead && a.until < Date.now() + 120000) await refresh(a); } catch (e) { st.note = e.message; }
		if (ws !== w) return;
		const known = a && !a.dead;
		w.send('CAP REQ :twitch.tv/tags twitch.tv/commands');
		if (known) w.send('PASS oauth:' + a.access);
		w.send('NICK ' + (known ? a.login : 'justinfan' + (10000 + Math.floor(Math.random() * 80000))));
		w.send('JOIN #' + ch);
		members = known ? a.login : '';
		alive = Date.now();
	};
	w.onmessage = e => { alive = Date.now(); for (const l of String(e.data).split('\r\n')) if (l) try { line(l); } catch (x) { note('fehler', 'Chat: ' + x.message); } };
	w.onclose = w.onerror = () => {
		if (ws !== w) return;
		ws = null; st.irc = 'getrennt';
		retry = setTimeout(connect, Math.min(60000, 2000 * 2 ** tries++));
	};
}
setInterval(() => {
	if (!ws || ws.readyState !== 1) return;
	if (Date.now() - alive > 400000) { const o = ws; ws = null; try { o.close(); } catch { } connect(); } else if (Date.now() - alive > 240000) ws.send('PING :bot');
}, 30000).unref();

function parse(l) {
	const m = /^(?:@(\S+) )?(?::(\S+) )?(\S+)(?: ([^:]*?))?(?: ?:(.*))?$/.exec(l), tags = {};
	for (const t of (m[1] || '').split(';')) { const i = t.indexOf('='); if (i > 0) tags[t.slice(0, i)] = t.slice(i + 1).replace(/\\(.)/g, (_, c) => ({ s: ' ', ':': ';', r: '', n: '' })[c] ?? c); }
	return { tags, from: (m[2] || '').split('!')[0], cmd: m[3], text: m[5] ?? '' };
}
function line(l) {
	const m = parse(l), t = m.tags;
	if (m.cmd === 'PING') return ws.send('PONG :' + m.text);
	if (m.cmd === 'RECONNECT') return ws.close();
	if (m.cmd === 'ROOMSTATE') { if (t['room-id']) st.channelId = t['room-id']; st.irc = 'an'; st.note = members ? '' : 'Liest nur mit, bis du dich anmeldest'; tries = 0; return; }
	if (m.cmd === 'NOTICE') {
		if (/authentication failed|improperly/i.test(m.text)) { const a = actor(); if (a) a.until = 0; return ws.close(); }
		if (t['msg-id']?.startsWith('msg_')) note('fehler', 'Twitch hat eine Nachricht vom Bot nicht angenommen: ' + m.text);
		return;
	}
	if (m.cmd === 'USERNOTICE') return event(t, m.text);
	if (m.cmd !== 'PRIVMSG') return;
	let text = m.text;
	if (text.startsWith('\x01ACTION ')) text = text.slice(8).replace(/\x01$/, '');
	const u = { id: t['user-id'], login: m.from, name: t['display-name'] || m.from, msg: t.id, text, emotes: t.emotes || '', ...roles(t) };
	message(u);
}
function roles(t) {
	const b = (t.badges || '').split(',').map(x => x.split('/')[0]);
	return { own: b.includes('broadcaster'), mod: b.includes('moderator') || b.includes('lead_moderator') || t.mod === '1', vip: b.includes('vip'), sub: b.includes('subscriber') || b.includes('founder') || t.subscriber === '1' };
}

// Twitch erlaubt nur wenige Nachrichten in 30 Sekunden, deshalb der Abstand
const out = [];
let pumping = false;
export function say(text) {
	text = String(text).replace(/[\r\n\0]+/g, ' ').trim().slice(0, 480);
	if (!text || out.length > 20) return false;
	if (!members) return false;
	out.push(text);
	if (!pumping) pump();
	return true;
}
async function pump() {
	pumping = true;
	while (out.length) {
		const t = out.shift();
		if (ws?.readyState === 1) { ws.send(`PRIVMSG #${channel()} :${t}`); show({ name: members, text: t, me: true }); }
		await sleep(1600);
	}
	pumping = false;
}
// Ohne Einladung auf den Discord bleibt eine Nachricht mit {discord} weg, sonst stünde da eine Lücke
const fill = (s, o) => /\{discord\}/.test(s) && !db.discord.invite ? '' : String(s).replace(/\{(\w+)\}/g, (m, k) => ({ discord: db.discord.invite, ...o })[k] ?? m);

// ------------------------------------------------------------ Nachricht kommt rein
let count = 0;
const cool = new Map();
function message(u) {
	if (u.id === actor()?.id && !u.own) return;
	const bad = u.own || u.mod || !S().guard.on ? null : judge(u);
	show({ name: u.name, text: u.text, mod: u.mod, vip: u.vip, sub: u.sub, own: u.own, uid: u.id, bad: bad?.why });
	if (bad) return punish(u, bad);
	count++;
	const w = u.text.trim().split(/\s+/), c = w[0].toLowerCase();
	if (c === '!link') return hooks.code(u, w[1] || '').catch(e => note('fehler', e.message));
	if (c === '!clip' && S().clip.on) return clip(u, u.text.trim().slice(5)).catch(e => note('fehler', 'Clip: ' + e.message));
	if (ga.on && c === S().giveaway.word.toLowerCase()) return enter(u, w[1] || '');
	if (poll.on && /^\d+$/.test(u.text.trim())) return vote(u);
	modQuestion(u, c).catch(e => note('fehler', 'Frage zur Mod: ' + e.message));
	const cmd = S().commands.find(x => x.name.toLowerCase() === c);
	if (!cmd || !may(u, cmd.role) || (cool.get(cmd.name) || 0) > Date.now()) return;
	cool.set(cmd.name, Date.now() + cmd.cd * 1000);
	say(fill(cmd.text, { user: u.name }));
}

// ------------------------------------------------------------ Fragen zur Mod
export { modKind };
const talk = new Map(), spoke = new Map(); // wer gerade nach der Mod gefragt hat und wann welche Antwort kam
async function modQuestion(u, first) {
	const H = S().modhelp, now = Date.now();
	if (!H.on || first.startsWith('!')) return;
	const k = modKind(u.text, talk.get(u.id) > now);
	if (k === null) return;
	// Dieselbe Person bekommt dieselbe Antwort erst nach der Pause wieder, verschiedene Leute fast sofort
	let text = k && modText(k, u.text, H);
	const was = text || norm(u.text), me = u.id + ':' + was;
	if ((spoke.get(was) || 0) > now || (spoke.get(me) || 0) > now) return;
	if (spoke.size > 1000) spoke.clear();
	if (talk.size > 500) talk.clear();
	spoke.set(was, now + 3000); spoke.set(me, now + H.cd * 1000);
	talk.set(u.id, now + 120000);
	if (!text && ki.ready()) try {
		const a = await ki.ask([{ role: 'user', content: u.text.slice(0, 500) }], { chat: true });
		if (!a.antwort.trim()) return; // es ging doch nicht um die Mod
		if (!a.team) return void say(`@${u.name} ${a.antwort.slice(0, 400)}`);
	} catch (e) { note('fehler', 'Frage zur Mod: ' + e.message); }
	say(fill(text || H.unknown, { user: u.name, anzahl: guide().modules.length }));
}
// Hinweis auf die Mod, nur während du live bist
let hinted = Date.now();
const MIN = +(process.env.BOT_MINUTE || 60000);
setInterval(async () => {
	const H = S().modhelp;
	if (!H.hint || st.irc !== 'an' || Date.now() - hinted < Math.max(5, H.min) * MIN) return;
	try { if (await stream() && Date.now() - hinted >= Math.max(5, H.min) * MIN && say(fill(H.text, {}))) hinted = Date.now(); } catch { }
}, MIN / 2).unref();

// ------------------------------------------------------------ !clip Titel
let clipAt = 0;
const WAIT = +(process.env.BOT_CLIP || 3000);
async function clip(u, title) {
	const C = S().clip, a = T().main, boss = u.own || u.mod;
	if (!may(u, C.role) || (!boss && Date.now() < clipAt)) return;
	if (!a || a.dead || !a.clip) { clipAt = Date.now() + 60000; note('fehler', 'Für !clip musst du dich auf der Website bei Befehle einmal neu bei Twitch anmelden'); return void say(`@${u.name} Clips gehen gerade noch nicht.`); }
	clipAt = Date.now() + Math.max(5, C.cd) * 1000;
	title = title.normalize('NFC').replace(/[\p{Cc}\u{e0000}-\u{e007f}]/gu, '').replace(/\s+/g, ' ').trim();
	title = [...title].slice(0, 100).join('').trim();
	let id;
	try {
		id = (await helix(a, 'POST', '/clips' + q({ broadcaster_id: a.id, duration: Math.min(60, Math.max(5, C.secs)), ...(title && { title }) }))).data?.[0]?.id;
		if (!id) throw Error('Twitch hat keinen Clip geschickt');
	} catch (e) {
		if (e.status === 401 && /scope/i.test(e.message)) { a.clip = false; save(); }
		const own = e.status === 404 ? 'Clips gehen nur, wenn der Stream läuft.' : e.status === 400 && /title|automod/i.test(e.message) ? 'Diesen Titel erlaubt Twitch nicht. Nimm bitte einen anderen.' : '';
		if (own) clipAt = Date.now() + 5000; else note('fehler', 'Clip: ' + e.message);
		return void say(`@${u.name} ${own || 'Der Clip hat leider nicht geklappt.'}`);
	}
	say(`@${u.name} Der Clip wird gemacht${title ? ': ' + title : ''} ...`);
	// Twitch braucht ein paar Sekunden. Nach einer Minute ohne Clip hat es laut Twitch nicht geklappt
	for (let i = 0, x; i < 21; i++) {
		await sleep(WAIT);
		try { x = (await helix(a, 'GET', '/clips' + q({ id }))).data?.[0]; } catch { }
		if (!x) continue;
		const c = { name: u.name, title: title || x.title || '', url: x.url };
		note('clip', `Clip von ${u.name}${c.title ? ': ' + c.title : ''}`);
		say(`@${u.name} Clip ist fertig: ${x.url}`);
		if (C.discord) await hooks.clip(c);
		return;
	}
	say(`@${u.name} Twitch hat den Clip nicht fertig bekommen. Probier es gleich noch mal.`);
}

// ------------------------------------------------------------ Shoutout nach einem Raid
// Dasselbe wie /shoutout Name. Twitch erlaubt einen alle 2 Minuten und pro Person einen in der Stunde
const SHOUT = +(process.env.BOT_SHOUT || 121000), shouted = new Map(), line2 = [];
let shoutAt = 0, shouting = false;
function shoutout(id, name) {
	if (!id || id === T().main?.id || line2.some(x => x.id === id) || Date.now() - (shouted.get(id) || 0) < SHOUT * 30) return;
	line2.push({ id, name, tries: 0 });
	if (!shouting) shout();
}
async function shout() {
	shouting = true;
	while (line2.length) {
		const x = line2[0], a = T().main;
		await sleep(Math.max(0, shoutAt - Date.now()));
		if (!a || a.dead || !a.shout) { line2.length = 0; note('fehler', 'Für den Shoutout musst du dich auf der Website bei Nachrichten einmal neu bei Twitch anmelden'); break; }
		shoutAt = Date.now() + SHOUT;
		try {
			await helix(a, 'POST', '/chat/shoutouts' + q({ from_broadcaster_id: a.id, to_broadcaster_id: x.id, moderator_id: a.id }));
			shouted.set(x.id, Date.now());
			note('raid', 'Shoutout für ' + x.name);
		} catch (e) {
			if (e.status === 401 && /scope/i.test(e.message)) { a.shout = false; save(); }
			if (e.status === 429 && ++x.tries < 4) continue; // zu schnell: in 2 Minuten noch mal
			shoutAt = 0;
			note('fehler', `Shoutout für ${x.name}: ${e.message}`);
		}
		line2.shift();
	}
	shouting = false;
}

const may = (u, r) => u.own || u.mod || r === 'alle' || (r === 'sub' && (u.sub || u.vip)) || (r === 'vip' && u.vip);

function event(t, text) {
	const E = S().events, id = t['msg-id'], name = t['display-name'] || t.login;
	if (id === 'sub' || id === 'resub' || id === 'giftpaidupgrade' || id === 'primepaidupgrade') {
		note('sub', name + ' ist Sub');
		newSub(id === 'sub');
		if (id === 'sub') lastSub(name);
		if (E.sub.on) say(fill(E.sub.text, { user: name }));
		hooks.sub(t['user-id'], t.login).catch(e => note('fehler', e.message));
	} else if (id === 'subgift' || id === 'anonsubgift') {
		const an = t['msg-param-recipient-display-name'] || t['msg-param-recipient-user-name'];
		note('sub', `${name} schenkt ${an} einen Sub`);
		newSub(true);
		lastSub(an);
		if (E.gift.on) say(fill(E.gift.text, { user: name, an }));
		hooks.sub(t['msg-param-recipient-id'], t['msg-param-recipient-user-name']).catch(e => note('fehler', e.message));
	} else if (id === 'raid') {
		note('raid', `Raid von ${name} mit ${t['msg-param-viewerCount']} Leuten`);
		if (E.raid.on) say(fill(E.raid.text, { user: name, zahl: t['msg-param-viewerCount'] }));
		if (S().shoutout.on && +t['msg-param-viewerCount'] >= S().shoutout.min) shoutout(t['user-id'], name);
	}
	if (text) show({ name, text, sub: true });
}

/** Neuer Sub: sofort hochzählen, kurz darauf bei Twitch die genaue Zahl holen. */
let recount = 0;
function newSub(more) {
	if (more && T().subCount >= 0) { T().subCount++; save(); }
	clearTimeout(recount);
	recount = setTimeout(checkSubs, MIN / 2);
}
// ------------------------------------------------------------ letzter Sub, letzter Follower und alle Clips
let folgt = { at: 0, name: '', l: [] }, clipList = { at: 0, l: [], p: null };
/** Wer zuletzt Sub oder Follower wurde. Subs merkt sich der Bot, Follower weiß Twitch. */
async function holeFolger(alle) {
	const a = T().main;
	if (a && !a.dead && Date.now() - folgt.at > alle) {
		folgt.at = Date.now();
		try { const l = (await helix(a, 'GET', '/channels/followers' + q({ broadcaster_id: a.id, first: 20 }))).data || [], f = l[0]; folgt.l = l.filter(x => x.user_login).map(x => ({ n: x.user_name, l: x.user_login, t: Date.parse(x.followed_at) || 0 })); if (f?.user_name) { folgt.name = f.user_name; if (T().lastFollow !== f.user_name) { T().lastFollow = f.user_name; save(); } } } catch { }
	}
}
export async function letzte() {
	await holeFolger(MIN / 3);
	return { sub: T().lastSub || '', follower: folgt.name || T().lastFollow || '' };
}
/** Die letzten 20 Follower für den Alarm in der Mod. */
export async function folger() { await holeFolger(MIN / 6); return folgt.l; }
export function lastSub(name) { T().lastSub = String(name).trim().replace(/^@/, '').slice(0, 25); save(); }
/** Alle Clips vom eigenen Kanal. Twitch gibt 100 auf einmal. */
export async function clips() {
	const a = T().main;
	if (!a || a.dead) return [];
	if (Date.now() - clipList.at < 10 * MIN) return clipList.l;
	return clipList.p ||= (async () => {
		const l = [];
		try {
			for (let after = '', i = 0; i < 10; i++) {
				const j = await helix(a, 'GET', '/clips' + q({ broadcaster_id: a.id, first: 100, ...(after && { after }) }));
				for (const c of j.data || []) l.push({ id: c.id, titel: c.title, von: c.creator_name, secs: c.duration, views: c.view_count, at: Date.parse(c.created_at) || 0 });
				after = j.pagination?.cursor;
				if (!after || !j.data?.length) break;
			}
			clipList.l = [...new Map(l.map(c => [c.id, c])).values()]; clipList.at = Date.now();
		} catch (e) { note('fehler', 'Clips für das Pausen-Bild: ' + e.message); clipList.at = Date.now() - 9 * MIN; }
		clipList.p = null;
		return clipList.l;
	})();
}

/** Für die Anzeige in OBS. */
export const subGoal = () => ({ subs: T().subCount ?? null, goal: S().subgoal.goal, text: S().subgoal.text });

// ------------------------------------------------------------ Chat-Schutz
const LEET = { 0: 'o', 1: 'i', 3: 'e', 4: 'a', 5: 's', 7: 't', '@': 'a', $: 's', '!': 'i' };
const plain = s => s.normalize('NFKC').toLowerCase().normalize('NFKD').replace(/[\u0300-\u036f\u200b-\u200f\u{e0000}-\u{e007f}]/gu, '').replace(/ß/g, 'ss');
const leet = s => s.replace(/[013457@$!]/g, c => LEET[c]);
const esc = s => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
function hasWord(text, w) {
	const a = plain(text), b = plain(w.text).trim();
	if (!b) return false;
	const re = new RegExp(w.whole ? `(?<![\\p{L}\\p{N}])${esc(b)}(?![\\p{L}\\p{N}])` : esc(b), 'u');
	return re.test(a) || re.test(leet(a));
}
const last = new Map(), strikes = new Map();
/** Prüft eine Nachricht; null = in Ordnung. Wird auch vom Probierfeld auf der Website benutzt. */
export function judge(u, test) {
	const g = S().guard;
	// Gesperrte Wörter gelten für alle, der Rest nicht für VIPs und Subs, wenn du sie ausnimmst
	for (const w of g.words) if (hasWord(u.text, w)) return { why: 'Wort: ' + w.text, act: w.act, secs: w.secs };
	if ((g.vip && u.vip) || (g.sub && u.sub)) return null;
	const is = (r, why) => ({ why, act: r.act, secs: r.secs });
	if (g.links.on) for (const m of u.text.toLowerCase().matchAll(/(?:https?:\/\/)?((?:[a-z0-9-]+\.)+(?:[a-z]{2,24}))(?=[\/?:#\s]|[.,!)]|$)/g)) {
		const known = m[0].startsWith('http') || m.input[m.index + m[0].length] === '/' || /\.(com|net|org|de|tv|gg|io|me|co|xyz|shop|store|info|link|app|dev|ru|eu|at|ch|be|to|ly|site|online|live|club|top|pro|biz|us|uk|fr|es|it|nl|pl)$/.test(m[1]);
		if (known && !g.links.allow.some(d => { d = d.toLowerCase().trim(); return d && (m[1] === d || m[1].endsWith('.' + d)); })) return is(g.links, 'Link: ' + m[1]);
	}
	const letters = u.text.match(/\p{L}/gu) || [], up = letters.filter(c => c !== c.toLowerCase()).length;
	if (g.caps.on && letters.length >= 10 && up * 100 / letters.length >= g.caps.max) return is(g.caps, 'Nur Großbuchstaben');
	if (g.long.on && u.text.length > g.long.max) return is(g.long, 'Zu lang');
	const em = (u.emotes ? u.emotes.split('/').reduce((n, e) => n + e.split(',').length, 0) : 0) + (u.text.match(/\p{Extended_Pictographic}/gu) || []).length;
	if (g.emotes.on && em > g.emotes.max) return is(g.emotes, 'Zu viele Emotes');
	if (g.repeat.on && !test) {
		const k = plain(u.text).trim(), l = last.get(u.id), same = l && l.k === k && Date.now() - l.at < 60000 ? l.n + 1 : 1;
		last.set(u.id, { k, n: same, at: Date.now() });
		if (last.size > 2000) last.delete(last.keys().next().value);
		if (same >= g.repeat.max) return is(g.repeat, 'Immer dasselbe');
	}
	return null;
}
async function punish(u, bad) {
	const g = S().guard;
	let { act, secs } = bad;
	if (g.strikes.on && act !== 'ban') {
		const n = (strikes.get(u.id) || 0) + 1;
		strikes.set(u.id, n);
		if (n >= g.strikes.max) { act = 'ban'; bad.why += `, ${n}. Mal`; strikes.delete(u.id); }
	}
	const what = { delete: 'Nachricht gelöscht', timeout: `Timeout ${secs} s`, ban: 'Gebannt' }[act];
	try {
		if (act === 'delete') await helix(actor(), 'DELETE', '/moderation/chat' + q({ broadcaster_id: channelId(), moderator_id: actor()?.id, message_id: u.msg }));
		else await ban(u.id, act === 'ban' ? 0 : secs, bad.why);
		note('schutz', `${u.name}: ${what} (${bad.why})`);
		if (g.tell) say(`@${u.name} ${what}: ${bad.why.split(':')[0]}`);
	} catch (e) {
		note('fehler', `${u.name} (${bad.why}): ging nicht. ${explain(e)}`);
	}
}
const explain = e => e.status === 403 ? 'Der Bot muss Moderator in deinem Kanal sein' : e.message;
const ban = (id, secs, reason) => helix(actor(), 'POST', '/moderation/bans' + q({ broadcaster_id: channelId(), moderator_id: actor()?.id }), { data: { user_id: id, reason: String(reason).slice(0, 400), ...(secs > 0 && { duration: Math.min(1209600, Math.max(1, Math.round(secs))) }) } });

/** Von Hand auf der Website: bannen, Timeout oder entbannen. */
export async function hand(name, act, secs) {
	name = String(name).replace(/^@/, '').trim().toLowerCase();
	if (!/^\w{2,25}$/.test(name)) throw Error('Trag einen Twitch-Namen ein');
	try {
		const u = (await helix(actor(), 'GET', '/users' + q({ login: name }))).data?.[0];
		if (!u) throw Error('Den Namen gibt es auf Twitch nicht');
		if (act === 'frei') await helix(actor(), 'DELETE', '/moderation/bans' + q({ broadcaster_id: channelId(), moderator_id: actor().id, user_id: u.id }));
		else await ban(u.id, act === 'ban' ? 0 : secs, 'Von Hand');
		note('schutz', `${u.display_name}: ${act === 'frei' ? 'wieder frei' : act === 'ban' ? 'gebannt' : `Timeout ${secs} s`} (von dir)`);
	} catch (e) { throw Error(explain(e)); }
}

// ------------------------------------------------------------ Nachrichten, die sich wiederholen
const due = new Map();
setInterval(() => {
	for (const t of S().timers) {
		const k = t.text, d = due.get(k) || { at: Date.now() + t.min * 60000, c: count };
		if (!due.has(k)) due.set(k, d);
		// Nur wenn im Chat was los ist, sonst schreibt der Bot allein vor sich hin
		if (!t.on || Date.now() < d.at || count - d.c < t.lines) continue;
		if (say(fill(t.text, {}))) due.set(k, { at: Date.now() + t.min * 60000, c: count });
	}
}, 5000).unref();

// ------------------------------------------------------------ Giveaway im Twitch-Chat
const SPIN = +(process.env.BOT_SPIN || 7500); // so lange dreht sich das Rad auf der Website
export const ga = { n: 0, on: false, end: 0, list: [], winner: null, paused: 0, spin: null };
const turning = () => ga.spin && !ga.spin.done;
export function gaStart() {
	const g = S().giveaway;
	if (turning()) throw Error('Die Ziehung läuft noch');
	if (!/^\S+$/.test(g.word)) throw Error('Trag ein Wort zum Mitmachen ein, ohne Leerzeichen');
	if (!members) throw Error('Melde zuerst dein Twitch-Konto oder den Bot an');
	Object.assign(ga, { n: Date.now(), on: true, list: [], winner: null, paused: 0, spin: null, end: g.secs > 0 ? Date.now() + g.secs * 1000 : 0 });
	say(`Giveaway${g.prize ? ': ' + g.prize : ''}! Schreib ${g.word} und deinen Minecraft-Namen, zum Beispiel: ${g.word} Steve` + (g.subOnly ? '. Nur für Subs' : '') + (g.secs > 0 ? `. Zeit: ${g.secs} Sekunden` : g.auto ? `. Es geht los, sobald ${g.min} Leute dabei sind` : ''));
}
/** Bricht ab oder räumt das Rad leer. */
export const gaStop = () => { if (!turning()) Object.assign(ga, { n: Date.now(), on: false, list: [], winner: null, spin: null }); };
export function gaPause() {
	if (!ga.on || !ga.end && !ga.paused) return;
	if (ga.paused) { ga.end = Date.now() + ga.paused; ga.paused = 0; } else { ga.paused = Math.max(1, ga.end - Date.now()); ga.end = 0; }
}
/** ign = Minecraft-Name hinter dem Wort. Ohne Namen gilt der vom letzten Mal oder der vom Key. */
async function enter(u, ign) {
	const g = S().giveaway, old = ga.list.find(x => x.id === u.id);
	if (g.banned.some(b => b.toLowerCase() === u.login) || (g.subOnly && !u.sub)) return;
	if (/^\w{3,16}$/.test(ign)) {
		const ids = Object.keys(db.igns);
		if (ids.length > 5000) delete db.igns[ids[0]];
		db.igns[u.id] = ign;
		save();
		if (old) old.ign = ign;
	}
	if (old) return;
	const e = { id: u.id, name: u.name, ign: db.igns[u.id] || Object.values(db.people).find(p => p.twitch?.id === u.id)?.ign || '', sub: u.sub, vip: u.vip, mod: u.mod, follower: false, out: false };
	ga.list.push(e);
	if (g.luck.follower !== 1 && T().main) try { e.follower = !!(await helix(T().main, 'GET', '/channels/followers' + q({ broadcaster_id: channelId(), user_id: u.id }))).data?.length; } catch { }
}
/** Chance einer Person: die beste Rolle zählt, letzte Gewinner haben nur die halbe. */
export function weight(e) {
	const g = S().giveaway, l = [];
	for (const r of ['follower', 'sub', 'vip', 'mod']) if (e[r]) l.push(g.luck[r]);
	return Math.max(0, (l.length ? Math.max(...l) : 1) * (g.recent > 0 && g.winners.slice(-g.recent).includes(e.name) ? 0.5 : 1));
}
/** Ist die Person noch auf dem Rad? */
export const inGame = e => !e.out && !S().giveaway.banned.some(b => b.toLowerCase() === e.name.toLowerCase());
/** Der Gewinner steht sofort fest. Gesagt wird er erst, wenn das Rad auf der Website steht. */
export function gaDraw() {
	if (turning()) throw Error('Die Ziehung läuft schon');
	const l = ga.list.filter(inGame);
	ga.on = false;
	const sum = l.reduce((n, e) => n + weight(e), 0);
	if (!(sum > 0)) { ga.winner = null; throw Error('Keiner hat mitgemacht'); }
	let r = Math.random() * sum, w = l[l.length - 1];
	for (const e of l) if (weight(e) > 0 && (r -= weight(e)) < 0) { w = e; break; }
	w.out = true;
	ga.winner = null;
	// Rennen und Ausscheiden brauchen etwas länger, sonst sieht man nichts
	const mode = S().giveaway.mode, ms = SPIN * ({ rennen: 1.4, letzter: 1.5 }[mode] || 1), s = ga.spin = { n: Date.now(), mode, win: w.id, end: Date.now() + ms, done: false };
	setTimeout(() => { s.done = true; if (ga.spin === s) won(w); }, ms);
}
function won(w) {
	const g = S().giveaway, as = w.ign && w.ign.toLowerCase() !== w.name.toLowerCase() ? ` (Minecraft: ${w.ign})` : '';
	ga.winner = w;
	g.winners.push(w.name);
	if (g.winners.length > 20) g.winners.shift();
	save();
	note('giveaway', w.name + as + ' hat gewonnen' + (g.prize ? ': ' + g.prize : ''));
	say(`@${w.name}${as} hat gewonnen${g.prize ? ': ' + g.prize : ''}! Glückwunsch!`);
}

// ------------------------------------------------------------ Warnung vor Werbung
const warned = new Set();
const inWords = s => s >= 90 ? Math.round(s / 60) + ' Minuten' : s >= 55 && s <= 65 ? '1 Minute' : s + ' Sekunden';
/** Wann kommt die nächste Werbung? null = keine geplant oder nicht live. */
async function nextAd() {
	const a = T().main;
	if (!a || a.dead || !a.ads) return st.ad = null;
	try {
		const x = (await helix(a, 'GET', '/channels/ads' + q({ broadcaster_id: a.id }))).data?.[0], at = typeof x?.next_ad_at === 'string' && /\D/.test(x.next_ad_at) ? Date.parse(x.next_ad_at) : (+x?.next_ad_at || 0) * 1000;
		return st.ad = at > Date.now() ? { at, secs: x.duration } : null;
	} catch (e) { if (e.status === 401 && /scope/i.test(e.message)) { a.ads = false; save(); } return st.ad = null; }
}
let adTimer = 0;
setInterval(async () => {
	const x = await nextAd(), A = S().ads, left = x && x.at - Date.now() - A.secs * 1000;
	if (!x || adTimer || left > MIN * .6) return;
	adTimer = setTimeout(async () => {
		try {
			const y = await nextAd(); // vielleicht hast du sie inzwischen verschoben
			if (!y || !S().ads.on || y.at - Date.now() > A.secs * 1000 + MIN / 12 || [...warned].some(t => Math.abs(t - y.at) < 5000)) return;
			warned.add(y.at); if (warned.size > 50) warned.delete(warned.values().next().value);
			if (say(fill(A.text, { zeit: inWords(Math.max(1, Math.round((y.at - Date.now()) / 1000))), dauer: inWords(y.secs) }))) note('twitch', 'Vor der Werbung gewarnt');
		} finally { adTimer = 0; }
	}, Math.max(0, left));
}, MIN / 2).unref();

// ------------------------------------------------------------ Wetten mit Kanalpunkten (Vorhersagen von Twitch)
let bet = null, betAt = 0;
const betOn = () => bet && (bet.status === 'ACTIVE' || bet.status === 'LOCKED');
const betAcc = () => { const a = T().main; if (!a || a.dead || !a.bet) throw Error('Dafür fehlt noch eine Erlaubnis von Twitch. Melde dein Konto auf der Seite Wetten neu an'); return a; };
async function betCall(method, path, body) {
	const a = betAcc();
	try { return bet = (await helix(a, method, '/predictions' + path, body)).data?.[0] || null; } catch (e) {
		if (e.status === 401 && /scope/i.test(e.message)) { a.bet = false; save(); betAcc(); }
		throw Error(/channel points/i.test(e.message) ? 'Wetten gehen erst, wenn dein Kanal Kanalpunkte hat (ab Affiliate)' : /already has/i.test(e.message) ? 'Es läuft schon eine Wette' : /automod/i.test(e.message) ? 'Diesen Text erlaubt Twitch nicht' : 'Twitch: ' + e.message);
	}
}
export async function betStart(title, outs, secs) {
	title = String(title || '').trim(); outs = (Array.isArray(outs) ? outs : []).map(o => String(o).trim()).filter(Boolean);
	if (!title || title.length > 45) throw Error('Die Frage darf höchstens 45 Zeichen haben');
	if (outs.length < 2 || outs.length > 10 || outs.some(o => o.length > 25)) throw Error('Trag 2 bis 10 Antworten ein, jede mit höchstens 25 Zeichen');
	if (betOn()) throw Error('Es läuft schon eine Wette');
	await betCall('POST', '', { broadcaster_id: betAcc().id, title, outcomes: outs.map(title => ({ title })), prediction_window: Math.round(Math.min(1800, Math.max(30, secs || 120))) });
	note('wette', 'Wette gestartet: ' + title);
}
export async function betEnd(how, id) {
	if (!betOn()) throw Error('Gerade läuft keine Wette');
	const o = bet.outcomes.find(o => o.id === id);
	if (!['LOCKED', 'CANCELED', 'RESOLVED'].includes(how) || (how === 'RESOLVED' && !o)) throw Error('Wähl aus, was gewonnen hat');
	const title = bet.title;
	await betCall('PATCH', '', { broadcaster_id: betAcc().id, id: bet.id, status: how, ...(o && how === 'RESOLVED' && { winning_outcome_id: id }) });
	note('wette', `${title}: ${how === 'LOCKED' ? 'keiner kann mehr setzen' : how === 'CANCELED' ? 'abgebrochen' : o.title + ' hat gewonnen'}`);
}
export const betInfo = () => bet && { id: bet.id, title: bet.title, state: bet.status, win: bet.winning_outcome_id || '', left: bet.status === 'ACTIVE' ? Math.max(0, Date.parse(bet.created_at) + bet.prediction_window * 1000 - Date.now()) : 0, outs: bet.outcomes.map(o => ({ id: o.id, title: o.title, users: o.users || 0, points: o.channel_points || 0 })) };
// Läuft eine, alle paar Sekunden nachsehen, sonst nur jede Minute (vielleicht wurde sie direkt auf Twitch gestartet)
setInterval(() => {
	const a = T().main;
	if (!a || a.dead || !a.bet || Date.now() - betAt < (betOn() ? MIN / 20 : MIN)) return;
	betAt = Date.now();
	const was = bet;
	helix(a, 'GET', '/predictions' + q({ broadcaster_id: a.id, first: 1 })).then(j => { const n = j.data?.[0]; if (bet === was && n && (n.status === 'ACTIVE' || n.status === 'LOCKED' || n.id === bet?.id)) bet = n; }).catch(() => { });
}, MIN / 60).unref();

// ------------------------------------------------------------ Umfrage: Zuschauer schreiben eine Zahl
export const poll = { on: false, ask: '', opts: [], votes: new Map(), end: 0 };
export function pollStart(ask, opts, secs) {
	opts = (opts || []).map(o => String(o).trim()).filter(Boolean).slice(0, 8);
	if (!String(ask || '').trim() || opts.length < 2) throw Error('Trag eine Frage und mindestens 2 Antworten ein');
	if (!members) throw Error('Melde zuerst dein Twitch-Konto oder den Bot an');
	Object.assign(poll, { on: true, ask: String(ask).trim().slice(0, 200), opts, votes: new Map(), end: Date.now() + Math.min(3600, Math.max(10, secs || 60)) * 1000 });
	say(`Umfrage: ${poll.ask} ${opts.map((o, i) => `${i + 1} = ${o}`).join(' · ')} (schreib die Zahl)`);
}
const vote = u => { const n = +u.text.trim(); if (n >= 1 && n <= poll.opts.length) poll.votes.set(u.id, n - 1); };
export const tally = () => poll.opts.map((_, i) => [...poll.votes.values()].filter(v => v === i).length);
export function pollStop() {
	if (!poll.on) return;
	poll.on = false;
	const t = tally(), m = Math.max(...t), win = poll.opts.filter((_, i) => t[i] === m);
	say(m === 0 ? 'Umfrage vorbei, keiner hat abgestimmt.' : `Umfrage vorbei! ${win.length > 1 ? 'Gleichstand: ' : ''}${win.join(' und ')} (${m} von ${poll.votes.size} Stimmen)`);
}
setInterval(() => {
	const g = S().giveaway;
	if (ga.on && !ga.paused && (ga.end ? Date.now() >= ga.end : g.auto && ga.list.length >= Math.max(1, g.min))) {
		if (!g.auto && ga.list.length) { ga.on = false; note('giveaway', 'Die Zeit ist um, du kannst jetzt ziehen'); say('Die Zeit ist um! Gleich wird gezogen.'); } else if (ga.end && ga.list.length < g.min) { ga.on = false; note('giveaway', `Zu wenige dabei (${ga.list.length} von ${g.min})`); say(`Zu wenige haben mitgemacht (${ga.list.length} von ${g.min}).`); } else try { gaDraw(); } catch (e) { note('giveaway', e.message); }
	}
	if (poll.on && Date.now() >= poll.end) pollStop();
}, 500).unref();

// ------------------------------------------------------------ Alle Subs holen (geht erst ab Twitch-Affiliate)
export async function checkSubs() {
	const a = T().main;
	if (!a || a.dead) return;
	try {
		const ids = new Set();
		for (let after = ''; ;) {
			const j = await helix(a, 'GET', '/subscriptions' + q({ broadcaster_id: a.id, first: 100, ...(after && { after }) }));
			for (const s of j.data || []) ids.add(s.user_id);
			after = j.pagination?.cursor;
			if (!after || !j.data?.length) break;
		}
		ids.delete(a.id);
		st.subs = ids.size; st.subsNote = '';
		if (T().subCount !== ids.size) { T().subCount = ids.size; save(); }
		await hooks.subs(ids, a.id);
	} catch (e) { st.subs = -1; st.subsNote = e.status === 400 || e.status === 403 ? 'Twitch gibt die Sub-Liste erst ab Affiliate heraus. Im Chat erkennt der Bot Subs trotzdem.' : e.message; }
}
setInterval(checkSubs, 20 * 60000).unref();
