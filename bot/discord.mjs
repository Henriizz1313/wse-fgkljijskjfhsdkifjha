// Discord: Rollen vergeben, Key und Anleitung als private Nachricht, Kanal „mod“ mit allen Keys.
import crypto from 'node:crypto';
import fs from 'node:fs';
import { db, save, note } from './store.mjs';
import * as keys from './keys.mjs';
import * as tw from './twitch.mjs';
import { guide, files } from './guide.mjs';

const API = process.env.BOT_DISCORD_API || 'https://discord.com/api/v10', MOJANG = process.env.BOT_MOJANG || 'https://api.mojang.com';
export const hooks = { event: {}, interact: async () => false, ready: async () => { }, guild: () => { } }; // pflege.mjs hängt sich hier ein
export const P = { invite: 1n, channels: 1n << 4n, view: 1n << 10n, send: 1n << 11n, embed: 1n << 14n, attach: 1n << 15n, history: 1n << 16n, connect: 1n << 20n, roles: 1n << 28n };
// Verwalter: nur so kann der Bot auch private Kanäle umbauen und die Arbeit der anderen Bots übernehmen
const PERMS = 1n << 3n;
export const BOT_SEE = P.view | P.send | P.embed | P.attach | P.history;
// Rechte, mit denen eine Rolle auf dem Server was kaputt machen kann
export const POWER = (1n << 1n) | (1n << 2n) | (1n << 3n) | (1n << 4n) | (1n << 5n) | (1n << 13n) | (1n << 28n) | (1n << 29n);
export const PINK = 0xF28AB8, VIOLET = 0x7A4AE0, GREEN = 0x7CF08C;

export const st = { state: 'aus', note: '', name: '', appId: '', userId: '', guilds: [], ready: false, warn: [], members: false, content: false };
const D = () => db.discord, S = () => db.set.discord, person = id => db.people[id];
export const inviteUrl = () => st.appId ? `https://discord.com/oauth2/authorize?client_id=${st.appId}&scope=bot+applications.commands&permissions=${PERMS}` + (D().guild ? '&guild_id=' + D().guild : '') : '';
const sleep = ms => new Promise(r => setTimeout(r, ms));

// ------------------------------------------------------------ Anfragen
export async function api(method, path, body, up) {
	for (let i = 0; ; i++) {
		const headers = { Authorization: 'Bot ' + D().token, 'User-Agent': 'DiscordBot (https://discord.com, 1.0)' };
		let data;
		if (up?.length) {
			data = new FormData();
			data.append('payload_json', JSON.stringify(body));
			up.forEach((f, n) => data.append(`files[${n}]`, new Blob([f.data]), f.name));
		} else if (body) { data = JSON.stringify(body); headers['Content-Type'] = 'application/json'; }
		const r = await fetch(API + path, { method, headers, body: data });
		if (r.status === 429 && i < 6) { await sleep(((await r.json().catch(() => ({}))).retry_after || 1) * 1000 + 100); continue; }
		if (r.status >= 500 && i < 3) { await sleep(1000 * (i + 1)); continue; }
		if (r.status === 204) return {};
		const j = await r.json().catch(() => ({}));
		if (!r.ok) throw Object.assign(Error(explain(r.status, j)), { status: r.status, code: j.code });
		return j;
	}
}
const explain = (s, j) => j.code === 50013 ? 'Dem Bot fehlen Rechte. Zieh in den Server-Einstellungen unter Rollen die Bot-Rolle ganz nach oben' : j.code === 50001 ? 'Der Bot sieht den Kanal nicht' : j.code === 50007 ? 'Private Nachrichten sind bei der Person aus' : j.message || 'Discord-Fehler ' + s;

// ------------------------------------------------------------ Verbindung
let ws, beat, seq = null, session = null, resume = '', acked = true, tries = 0, again;
const guilds = new Map();
export async function connect() {
	stop();
	st.note = '';
	if (!D().token) { st.state = 'aus'; return; }
	st.state = 'verbindet';
	let me;
	try {
		me = await api('GET', '/users/@me');
		const app = await api('GET', '/oauth2/applications/@me');
		Object.assign(st, { name: me.username, userId: me.id, appId: app.id });
		const g = await api('GET', '/gateway/bot');
		const flags = (await api('GET', '/applications/@me')).flags;
		st.members = !!(flags & (1 << 14 | 1 << 15)); st.content = !!(flags & (1 << 18 | 1 << 19));
		if (!me.avatar || !app.icon) face(!me.avatar, !app.icon);
		open(g.url);
	} catch (e) {
		if (e.status === 401) { st.state = 'aus'; st.note = 'Discord nimmt den Token nicht an'; return; }
		st.state = 'getrennt'; st.note = e.message;
		again = setTimeout(connect, Math.min(60000, 3000 * 2 ** tries++));
	}
}
/** Das Mod-Icon als Bild vom Bot. Nur solange er noch keins hat, ein eigenes bleibt. */
async function face(bot, app) {
	try {
		const img = 'data:image/png;base64,' + fs.readFileSync(new URL('./web/icon.png', import.meta.url)).toString('base64');
		if (bot) await api('PATCH', '/users/@me', { avatar: img });
		if (app) await api('PATCH', '/applications/@me', { icon: img });
		note('discord', 'Der Bot hat jetzt das Mod-Icon');
	} catch (e) { note('fehler', 'Mod-Icon: ' + e.message); }
}
function stop() {
	clearTimeout(again); clearInterval(beat);
	if (ws) { const o = ws; ws = null; try { o.close(); } catch { } }
	guilds.clear(); st.guilds = []; st.ready = false; seq = session = null;
}
function open(url) {
	const w = ws = new WebSocket(url.replace(/\/?$/, '/') + '?v=10&encoding=json');
	const send = o => w.readyState === 1 && w.send(JSON.stringify(o));
	w.onmessage = e => {
		const m = JSON.parse(e.data);
		if (m.s != null) seq = m.s;
		if (m.op === 10) {
			clearInterval(beat); acked = true;
			beat = setInterval(() => {
				if (!acked) return w.close(4000);
				acked = false; send({ op: 1, d: seq });
			}, m.d.heartbeat_interval);
			if (session) send({ op: 6, d: { token: D().token, session_id: session, seq } });
			else send({ op: 2, d: { token: D().token, intents: 1 | 1 << 7 | (st.members && 1 << 1) | (st.content && (1 << 9 | 1 << 15)), properties: { os: 'windows', browser: 'bot', device: 'bot' } } });
		} else if (m.op === 11) acked = true;
		else if (m.op === 1) send({ op: 1, d: seq });
		else if (m.op === 7) w.close(4000);
		else if (m.op === 9) { if (!m.d) session = null; setTimeout(() => w.close(4000), 1500); } else if (m.op === 0) dispatch(m.t, m.d);
	};
	w.onclose = e => {
		if (ws !== w) return;
		ws = null; clearInterval(beat);
		if (e.code === 4004) { st.state = 'aus'; st.note = 'Discord nimmt den Token nicht an'; return; }
		if (e.code === 4014) { st.members = st.content = false; session = null; }
		st.state = 'getrennt';
		const to = session && resume ? resume : null;
		again = setTimeout(() => to ? open(to) : connect(), Math.min(60000, 1500 * 2 ** tries++));
	};
	w.onerror = () => { };
}
function dispatch(t, d) {
	if (t === 'READY') { session = d.session_id; resume = d.resume_gateway_url; st.state = 'an'; tries = 0; } else if (t === 'RESUMED') { st.state = 'an'; tries = 0; } else if (t === 'GUILD_CREATE') {
		if (d.unavailable) return;
		guilds.set(d.id, { id: d.id, name: d.name, owner: d.owner_id });
		sync();
		if (!D().guild && guilds.size === 1) { D().guild = d.id; save(); note('discord', 'Auf deinem Server: ' + d.name); }
		hooks.guild(d);
		if (D().guild === d.id) setup().catch(e => { st.warn = [e.message]; note('fehler', e.message); });
	} else if (t === 'GUILD_DELETE' && !d.unavailable) {
		guilds.delete(d.id); sync();
		if (D().guild === d.id) { Object.assign(D(), { guild: '', roleSub: '', roleMod: '', chMod: '', chGet: '', msgGet: '', msgTab: '' }); st.ready = false; save(); }
	} else if (hooks.event[t]) hooks.event[t](d).catch(e => note('fehler', 'Discord: ' + e.message));
	else if (t === 'INTERACTION_CREATE') hooks.interact(d).then(done => done || interact(d)).catch(e => {
		note('fehler', 'Discord: ' + e.message);
		follow(d, { content: 'Das hat gerade nicht geklappt. Versuch es gleich noch mal.', flags: 64 }).catch(() => { });
	});
}
const sync = () => { st.guilds = [...guilds.values()].map(g => ({ id: g.id, name: g.name, owner: g.owner })); };
export async function setToken(t) {
	t = String(t).trim();
	if (!/^[\w-]{20,}\.[\w-]{4,}\.[\w-]{20,}$/.test(t)) throw Error('Das sieht nicht wie ein Bot-Token aus');
	D().token = t; save(); tries = 0;
	await connect();
	if (st.note) throw Error(st.note);
}
export async function pickGuild(id) {
	if (!guilds.has(id)) throw Error('Da ist der Bot nicht drauf');
	if (D().guild !== id) Object.assign(D(), { guild: id, roleSub: '', roleMod: '', chMod: '', chGet: '', msgGet: '', msgTab: '', invite: '' });
	save();
	await setup();
}

// ------------------------------------------------------------ Rollen und Kanäle anlegen
let setting;
export const setup = () => setting ||= build().finally(() => setting = null);
const isPrivate = (ch, g) => (ch.permission_overwrites || []).some(o => o.id === g && BigInt(o.deny) & P.view);
async function build() {
	const g = D().guild, warn = [];
	if (!g) throw Error('Lade den Bot zuerst auf deinen Server ein');
	const roles = await api('GET', `/guilds/${g}/roles`), me = await api('GET', `/guilds/${g}/members/${st.userId}`);
	const top = Math.max(0, ...roles.filter(r => me.roles.includes(r.id)).map(r => r.position));
	for (const [k, name, color] of [['roleSub', S().roles.sub, VIOLET], ['roleMod', S().roles.mod, PINK]]) {
		let r = roles.find(x => x.id === D()[k]) || roles.find(x => x.name.toLowerCase() === name.toLowerCase() && !x.managed && x.id !== g);
		if (r && BigInt(r.permissions) & POWER) {
			warn.push(`Die Rolle „${r.name}“ hat Verwalter-Rechte. Die vergibt der Bot nicht automatisch. Nimm ihr die Rechte oder stell hier einen anderen Namen ein.`);
			D()[k] = '';
			continue;
		}
		if (!r) r = await api('POST', `/guilds/${g}/roles`, { name, color, hoist: k === 'roleSub', permissions: '0' });
		else if (r.position >= top) warn.push(`Zieh in den Server-Einstellungen unter Rollen die Bot-Rolle über „${r.name}“, sonst kann der Bot sie nicht vergeben.`);
		D()[k] = r.id;
	}
	const chs = await api('GET', `/guilds/${g}/channels`);
	const see = { id: st.userId, type: 1, allow: String(BOT_SEE), deny: '0' };
	const pick = (id, n) => chs.find(c => c.id === id) || chs.find(c => c.type === 0 && c.name === n.toLowerCase().replace(/\s+/g, '-'));
	// Hier stehen alle Keys, deshalb nur ein Kanal, den nicht jeder sieht
	let mod = pick(D().chMod, S().channels.mod);
	if (!mod) mod = await api('POST', `/guilds/${g}/channels`, { name: S().channels.mod, type: 0, topic: 'Alle Spieler mit der Henriizz Mod', permission_overwrites: [{ id: g, type: 0, allow: '0', deny: String(P.view) }, see] });
	st.open = !isPrivate(mod, g);
	if (D().chMod !== mod.id) D().msgTab = '';
	D().chMod = mod.id;
	if (st.open) warn.push(`Den Kanal „${mod.name}“ kann jeder sehen. Die Keys zeige ich dort erst, wenn er privat ist.`);
	let get = pick(D().chGet, S().channels.get);
	if (!get) get = await api('POST', `/guilds/${g}/channels`, { name: S().channels.get, type: 0, topic: 'Hier bekommen Subs die Henriizz Mod', permission_overwrites: [{ id: g, type: 0, allow: '0', deny: String(P.send) }, see] });
	if (D().chGet !== get.id) D().msgGet = '';
	D().chGet = get.id;
	if (!D().invite) try { D().invite = 'https://discord.gg/' + (await api('POST', `/channels/${get.id}/invites`, { max_age: 0, max_uses: 0 })).code; } catch { }
	D().msgGet = await post(get.id, D().msgGet, { embeds: [{ title: 'Henriizz Mod für Subs', description: S().get, color: PINK }], components: [row(btn('get', 'Mod holen', 3))] });
	st.warn = warn; st.ready = true;
	save();
	await table();
	await hooks.ready();
	note('discord', 'Rollen und Kanäle sind fertig');
}
/** Schaltet in der Discord-App an, dass der Bot sieht, wer auf den Server kommt und was in Tickets steht. */
export async function seeMembers() {
	const a = await api('GET', '/applications/@me');
	await api('PATCH', '/applications/@me', { flags: (a.flags & (1 << 13 | 1 << 15 | 1 << 19)) | 1 << 15 | 1 << 19 });
	await connect();
}
/** Macht den vorhandenen Kanal „mod“ privat (Knopf auf der Website). */
export async function makePrivate() {
	await api('PUT', `/channels/${D().chMod}/permissions/${st.userId}`, { type: 1, allow: String(BOT_SEE), deny: '0' });
	await api('PUT', `/channels/${D().chMod}/permissions/${D().guild}`, { type: 0, allow: '0', deny: String(P.view) });
	await setup();
}
/** Nachricht ändern, oder neu schicken, wenn es sie nicht mehr gibt. */
export async function post(ch, id, body) {
	if (id) try { return (await api('PATCH', `/channels/${ch}/messages/${id}`, body)).id; } catch (e) { if (e.status !== 404) throw e; }
	return (await api('POST', `/channels/${ch}/messages`, body)).id;
}
export const btn = (custom_id, label, style = 2, more) => ({ type: 2, style, label: label.slice(0, 80), custom_id, ...more });
export const link = (url, label) => ({ type: 2, style: 5, label, url });
export const row = (...c) => ({ type: 1, components: c });

// ------------------------------------------------------------ Tabelle im Kanal „mod“
const PER = 5;
let page = 0;
function view(p) {
	const l = keys.list().reverse(), pages = Math.max(1, Math.ceil(l.length / PER));
	page = Math.max(0, Math.min(pages - 1, p));
	const part = l.slice(page * PER, page * PER + PER);
	const who = n => { const [id, x] = Object.entries(db.people).find(([, x]) => x.ign?.toLowerCase() === n.toLowerCase() && x.key) || []; return id ? ` · <@${id}>${x.twitch ? ' · Twitch: ' + esc(x.twitch.name) : ''}` : ''; };
	return {
		embeds: [{
			title: `Alle Spieler mit der Mod (${l.length})`, color: PINK,
			description: part.map(k => `${k.locked ? '🔒' : '🟢'} **${esc(k.name)}**${k.locked ? ' · gesperrt' : ''} · seit ${k.date.split('-').reverse().join('.')}${who(k.name)}\n\`\`\`${k.key}\`\`\``).join('\n') || 'Noch hat keiner einen Key.',
			footer: { text: 'Sperren wirkt nach höchstens etwa 10 Minuten' },
		}],
		components: [
			...(part.length ? [row(...part.map(k => btn(`${k.locked ? 'frei' : 'sperr'}:${k.name}`, (k.locked ? 'Entsperren: ' : 'Sperren: ') + k.name, k.locked ? 3 : 4)))] : []),
			row(btn('seite:' + (page - 1), '‹', 2, { disabled: page === 0 }), btn('nix', `Seite ${page + 1} von ${pages}`, 2, { disabled: true }), btn('seite:' + (page + 1), '›', 2, { disabled: page >= pages - 1 }), btn('neu', 'Aktualisieren', 1)),
		], allowed_mentions: { parse: [] },
	};
}
export const esc = s => String(s).replace(/[\\_*~`|<>]/g, '\\$&');
export async function table() {
	if (!st.ready || !D().chMod || st.open) return;
	D().msgTab = await post(D().chMod, D().msgTab, view(page));
	save();
}
export async function lock(name, on) {
	const k = await keys.lock(name, on);
	note('key', `${k.name} ${on ? 'gesperrt' : 'entsperrt'}`);
	return k;
}

// ------------------------------------------------------------ Rollen und private Nachrichten
const codes = new Map();
const active = p => p?.twitch && p.sub;
/** Sub bestätigt: Rollen geben und einmal die Nachricht mit dem Knopf schicken. */
async function grant(id, again) {
	const p = person(id);
	if (!p || !D().guild) return;
	p.sub = true; save();
	if (!p.roles) {
		for (const r of [D().roleSub, D().roleMod]) if (r) await api('PUT', `/guilds/${D().guild}/members/${id}/roles/${r}`);
		p.roles = true; save();
		note('discord', `${p.name} hat die Rollen bekommen`);
	}
	if (p.key) { if (again) await deliver(id); return; }
	if (!p.hello || again) { await dm(id, hello()); p.hello = true; save(); }
}
const hello = () => ({ embeds: [{ title: 'Willkommen bei der Henriizz Mod', description: S().hello, color: PINK }], components: [row(btn('ask', 'Key holen', 3))] });
const dms = new Map();
export async function dm(id, body, up) {
	if (!dms.has(id)) dms.set(id, (await api('POST', '/users/@me/channels', { recipient_id: id })).id);
	return api('POST', `/channels/${dms.get(id)}/messages`, body, up);
}
/** Ergebnis von VirusTotal. Nur für genau die Datei, die gerade zum Download steht, sonst ''. */
export const vt = () => { const s = keys.release().sha; return s && D().vt === s ? 'https://www.virustotal.com/gui/file/' + s : ''; };
export function setVt(v) {
	const sha = /\b[0-9a-f]{64}\b/i.exec(String(v))?.[0].toLowerCase() || '';
	if (String(v).trim()) {
		if (!sha) throw Error('In dem Link fehlt die Nummer der Datei. Warte, bis VirusTotal fertig ist, und kopier dann die Adresse oben aus dem Browser.');
		if (sha !== keys.release().sha) throw Error('Das Ergebnis gehört zu einer anderen Datei. Nimm die Mod-Datei von Version ' + keys.release().version + '.');
	}
	D().vt = sha; save();
}
/** Key, Download und die ganze Anleitung. */
async function deliver(id) {
	const p = person(id), m = keys.release(), G = guide();
	await dm(id, {
		embeds: [{ title: 'Dein Key', color: GREEN, description: `Er gilt nur für **${esc(p.ign)}**. Gib ihn keinem weiter.\n\`\`\`${p.key}\`\`\`` },
			{ title: `Henriizz Mod ${m.version}`, color: PINK, description: `Die Mod-Datei hat ${Math.round(m.size / 1e6)} MB. So große Dateien kann man auf Discord nicht verschicken, deshalb lädst du sie mit dem Knopf herunter.` }],
		components: [row(link(m.url, 'Mod herunterladen'), ...(vt() ? [link(vt(), 'Virenprüfung ansehen')] : []), link('https://fabricmc.net/use/installer/', 'Fabric'), link('https://modrinth.com/mod/fabric-api/versions?g=1.21.11', 'Fabric API'))],
	});
	for (let i = 0; i < G.install.length; i += 4) {
		const part = G.install.slice(i, i + 4), up = files(part.map(s => s.img));
		await dm(id, { embeds: part.map((s, n) => ({ title: `${i + n + 1}. ${s.title}`, description: s.text, color: VIOLET, ...(s.img && { image: { url: 'attachment://' + s.img } }) })) }, up);
	}
	const menus = [];
	for (let i = 0; i < G.modules.length; i += 25) menus.push(row({ type: 3, custom_id: 'hilfe:' + i, placeholder: `${G.modules[i].name} bis ${G.modules[Math.min(G.modules.length, i + 25) - 1].name}`, options: G.modules.slice(i, i + 25).map(x => ({ label: x.name, value: x.id, description: x.info.slice(0, 100) })) }));
	await dm(id, { embeds: [{ title: 'Anleitung für jedes Modul', color: PINK, description: 'Such dir unten ein Modul aus, dann zeige ich dir, wie es geht. In der PDF steht alles zusammen.' }], components: menus }, files(['Anleitung.pdf']));
}
export async function resend(id) {
	const p = person(id);
	if (!p) throw Error('Die Person kenne ich nicht');
	if (p.key) await deliver(id); else await dm(id, hello());
	note('discord', p.name + ' hat alles noch mal bekommen');
}

// Jemand schreibt !link 123456 in den Twitch-Chat
tw.hooks.code = async (u, code) => {
	const c = codes.get(code);
	if (!c || c.until < Date.now()) return;
	codes.delete(code);
	const old = Object.entries(db.people).find(([id, p]) => p.twitch?.id === u.id && id !== c.id);
	const p = db.people[c.id] ||= { name: c.name };
	if (old?.[1].key || (p.key && p.twitch && p.twitch.id !== u.id)) return void await edit(c, 'Dieses Twitch-Konto oder dein Discord hat schon einen Key. Frag Henriizz, wenn du wechseln willst.');
	if (old) delete old[1].twitch;
	p.twitch = { id: u.id, login: u.login, name: u.name };
	p.sub = u.sub || u.own; save();
	note('discord', `${p.name} ist auf Twitch ${u.name}${p.sub ? ' (Sub)' : ' (kein Sub)'}`);
	if (!p.sub) return void await edit(c, `Verbunden mit **${esc(u.name)}**. Du bist noch kein Sub. Sobald du einen Sub machst, bekommst du automatisch die Rollen und die Mod.`);
	const E = db.set.events.linked;
	if (E.on) tw.say(E.text.replaceAll('{user}', u.name));
	try { await grant(c.id, true); await edit(c, 'Geschafft! Ich habe dir eine private Nachricht geschickt.'); } catch (e) {
		note('fehler', `${p.name}: ${e.message}`);
		await edit(c, e.code === 50007 ? CLOSED : 'Verbunden, aber etwas hat nicht geklappt. Drück gleich noch mal auf **Mod holen**.');
	}
};
const CLOSED = 'Ich kann dir keine private Nachricht schicken. Rechtsklick auf den Server, dann **Datenschutzeinstellungen**, dort **Direktnachrichten** anmachen. Danach noch mal auf **Mod holen** drücken.';
const edit = (c, content) => api('PATCH', `/webhooks/${st.appId}/${c.token}/messages/@original`, { content, components: [] }).catch(() => { });
tw.hooks.sub = async id => { for (const [d, p] of Object.entries(db.people)) if (p.twitch?.id === id) await grant(d).catch(e => note('fehler', `${p.name}: ${e.message}`)); };
/** Komplette Sub-Liste von Twitch: fehlende Rollen geben und, nur wenn eingestellt, nach dem Abo wieder nehmen. */
tw.hooks.subs = async (ids, own) => {
	if (!st.ready) return;
	for (const [d, p] of Object.entries(db.people)) {
		if (!p.twitch || p.twitch.id === own) continue;
		try {
			if (ids.has(p.twitch.id)) { if (!p.sub || !p.roles) await grant(d); } else if (S().take && p.sub) {
				for (const r of [D().roleSub, D().roleMod]) if (r) await api('DELETE', `/guilds/${D().guild}/members/${d}/roles/${r}`);
				p.sub = p.roles = false; save();
				note('discord', `${p.name} ist kein Sub mehr, Rollen weggenommen`);
			}
		} catch (e) { note('fehler', `${p.name}: ${e.message}`); }
	}
};

// ------------------------------------------------------------ Knöpfe und Fragen
export const answer = (d, type, data) => api('POST', `/interactions/${d.id}/${d.token}/callback`, { type, data });
export const follow = (d, data, up) => api('POST', `/webhooks/${st.appId}/${d.token}`, data, up);
export const original = (d, data, up) => api('PATCH', `/webhooks/${st.appId}/${d.token}/messages/@original`, data, up);
const field = (custom_id, label, placeholder, max, min = 1) => row({ type: 4, custom_id, label, placeholder, style: 1, min_length: min, max_length: max, required: true });
const busy = new Set();
export const boss = d => d.guild_id === D().guild && d.member && (guilds.get(d.guild_id)?.owner === d.member.user.id || BigInt(d.member.permissions) & (1n << 3n | 1n << 5n));

async function interact(d) {
	const user = d.member?.user || d.user, id = user.id, c = d.data?.custom_id || '', [what, arg] = c.split(/:(.*)/s);
	const no = t => answer(d, 4, { content: t, flags: 64 });

	if (['sperr', 'frei', 'seite', 'neu'].includes(what)) {
		if (!boss(d)) return no('Das darf nur der Server-Besitzer oder ein Admin.');
		await answer(d, 6);
		if (what === 'sperr' || what === 'frei') try { await lock(arg, what === 'sperr'); } catch (e) { note('fehler', `${arg}: ${e.message}`); await follow(d, { content: `${esc(arg)}: ${e.message}`, flags: 64 }); }
		return original(d, view(what === 'seite' ? +arg : page));
	}
	if (what === 'get') {
		if (d.guild_id !== D().guild) return;
		const p = person(id);
		if (active(p)) {
			await answer(d, 5, { flags: 64 });
			try { p.roles = false; await grant(id, true); return await original(d, { content: 'Schau in deine privaten Nachrichten!' }); } catch (e) { note('fehler', `${p.name}: ${e.message}`); return original(d, { content: e.code === 50007 ? CLOSED : 'Das hat nicht geklappt: ' + e.message }); }
		}
		if (!tw.channel()) return no('Der Twitch-Kanal ist noch nicht eingestellt. Schau später noch mal vorbei.');
		for (const [k, v] of codes) if (v.id === id || v.until < Date.now()) codes.delete(k);
		let code;
		do code = String(crypto.randomInt(100000, 1000000)); while (codes.has(code));
		codes.set(code, { id, name: user.global_name || user.username, token: d.token, until: Date.now() + 14 * 60000 });
		return answer(d, 4, { flags: 64, content: `Schreib das in den Twitch-Chat:\n\`\`\`!link ${code}\`\`\`Es gilt 14 Minuten. Lass das hier offen, gleich steht hier, ob es geklappt hat.`, components: [row(link('https://www.twitch.tv/popout/' + tw.channel() + '/chat', 'Twitch-Chat öffnen'))] });
	}
	if (what === 'hilfe') {
		const x = guide().modules.find(m => m.id === d.data.values?.[0]);
		if (!x) return no('Das Modul gibt es nicht mehr.');
		await answer(d, 5);
		return follow(d, { embeds: [{ title: x.name, description: `*${x.info}*\n\n` + x.steps.map((s, i) => `**${i + 1}.** ${s}`).join('\n'), color: PINK, ...(x.img && { image: { url: 'attachment://' + x.img } }) }] }, files([x.img]));
	}
	if (!['ask', 'form', 'ja'].includes(what)) return;
	const p = person(id);
	if (!active(p)) return no('Den Key gibt es nur für Subs. Drück auf dem Server im Kanal **' + S().channels.get + '** auf **Mod holen**.');
	if (p.key && what !== 'ja') return no(`Du hast schon einen Key für **${esc(p.ign)}**. Falscher Name? Dann schreib Henriizz.`);
	if (what === 'ask') return answer(d, 9, { custom_id: 'form', title: '3 Fragen zur Mod', components: [
		field('ign', 'Wie heißt du in Minecraft? (genau so)', 'Dein Ingame-Name', 16, 3),
		field('launcher', 'Welchen Launcher benutzt du?', 'z. B. One Client, Prism oder der normale', 60),
		field('version', 'Hast du Minecraft Java 1.21.11? (ja/nein)', 'ja', 30)] });
	if (what === 'form') {
		const v = Object.fromEntries(d.data.components.flatMap(r => r.components || [r.component]).map(x => [x.custom_id, String(x.value).trim()]));
		if (!keys.NAME.test(v.ign)) return no('Das ist kein Minecraft-Name. Erlaubt sind 3 bis 16 Buchstaben, Zahlen und _. Drück noch mal auf **Key holen**.');
		await answer(d, 5);
		const real = await account(v.ign);
		if (real === false) return original(d, { content: `Einen Minecraft-Account **${esc(v.ign)}** gibt es nicht. Prüf die Schreibweise.`, components: [row(btn('ask', 'Noch mal', 1))] });
		Object.assign(p, { want: real || v.ign, answers: { launcher: v.launcher, version: v.version } }); save();
		return original(d, { content: `Heißt du in Minecraft wirklich **${esc(p.want)}**? Der Key geht danach nur mit diesem Namen.` + (/^n/i.test(v.version) ? '\nDie Mod braucht Minecraft **Java 1.21.11**. Wie du es einstellst, steht in der Anleitung.' : ''), components: [row(btn('ja', 'Ja, stimmt', 3), btn('ask', 'Nein, ändern', 2))] });
	}
	if (busy.has(id)) return no('Kommt gleich …');
	if (!p.want && !p.key) return no('Drück zuerst auf **Key holen**.');
	busy.add(id);
	try {
		await answer(d, 7, { content: 'Ich mache dir deinen Key …', components: [] });
		if (!p.key) {
			const k = await keys.create(p.want);
			if (k.locked) return await original(d, { content: 'Dieser Name ist gesperrt. Schreib Henriizz.' });
			Object.assign(p, { ign: k.name, key: k.key }); delete p.want; save();
			note('key', `Key für ${k.name} erstellt (${p.name})`);
			table().catch(e => note('fehler', e.message));
		}
		await original(d, { content: 'Fertig! Hier kommt alles:' });
		await deliver(id);
	} finally { busy.delete(id); }
}
/** Richtige Schreibweise vom Account; false = gibt es nicht, null = Mojang antwortet nicht. */
async function account(name) {
	try {
		const r = await fetch(MOJANG + '/users/profiles/minecraft/' + encodeURIComponent(name), { signal: AbortSignal.timeout(6000) });
		if (r.status === 404 || r.status === 204) return false;
		return r.ok ? (await r.json()).name : null;
	} catch { return null; }
}
