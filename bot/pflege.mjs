// Der Discord-Server selbst: Giveaways, Auto-Rolle, Willkommen, Tickets, Live-Meldungen und Mitglieder-Zähler.
import crypto from 'node:crypto';
import { db, save, flush, note } from './store.mjs';
import * as tw from './twitch.mjs';
import * as ki from './ki.mjs';
import * as keys from './keys.mjs';
import * as extras from './extras.mjs';
import * as skin from './skin.mjs';
import { talkFromGuide, endState } from './wissen.mjs';
import { api, answer, follow, original, post, btn, row, link, esc, boss, hooks, st as dc, P, POWER, BOT_SEE, PINK, VIOLET, GREEN } from './discord.mjs';

const D = () => db.discord, S = () => db.set.server, V = () => db.server, YT = process.env.BOT_YOUTUBE || 'https://www.youtube.com';
const DAY = +(process.env.BOT_TAG || 86400000), TICK = +(process.env.BOT_TICK || 5000), GREY = 0x6B6480;
const ready = () => S().on && dc.ready && !!D().guild;
export const st = { warn: [], members: 0, bots: 0 };
const fail = w => e => note('fehler', `${w}: ${e.message}`);
/** Name ohne Schmuckschrift und Emojis, damit „🎁𝙂𝙞𝙫𝙚𝙖𝙬𝙖𝙮“ und „giveaway“ gleich sind. */
const plain = s => s.normalize('NFKC').toLowerCase().replace(/[^a-zäöüß0-9]/g, '');

// ------------------------------------------------------------ Kanäle und Rollen finden
const CH = { give: ['giveaway', [0, 5]], welcome: ['willkommen', [0, 5]], ticket: ['ticket', [0]], twitch: ['twitch', [0, 5]], youtube: ['youtube', [0, 5]], open: ['offenetickets', [4]], closed: ['geschlossenetickets', [4]], log: ['ticketlogs', [0]], clip: ['clip', [0, 5]], voice: ['kanalerstellen', [2]], lfg: ['mitspielersuche', [0]] };
const RO = { member: ['member', 'mitglied'], bots: ['bots'], pingTwitch: ['twitch', 'twitchping'], pingYoutube: ['youtube', 'youtubeping'], pingGive: ['giveawayping'] };
let staff = [];
export async function prepare() {
	if (!S().on || !D().guild) return;
	const g = D().guild, chs = await api('GET', `/guilds/${g}/channels`), roles = await api('GET', `/guilds/${g}/roles`), warn = [];
	for (const [k, [word, types]] of Object.entries(CH)) {
		if (chs.some(c => c.id === V().ch[k])) continue;
		const fit = chs.filter(c => types.includes(c.type));
		V().ch[k] = (fit.find(c => [word, word + 's'].includes(plain(c.name))) || fit.find(c => plain(c.name).includes(word)))?.id || '';
	}
	for (const [k, names] of Object.entries(RO)) {
		if (roles.some(r => r.id === V().role[k])) continue;
		V().role[k] = roles.find(r => !r.managed && r.id !== g && names.includes(plain(r.name)))?.id || '';
	}
	// Der Kanal für Clips wird einmal angelegt. Löscht ihn jemand, bleibt er weg
	if (db.set.clip.on && db.set.clip.discord && !V().ch.clip && !V().clipMade) try {
		const at = chs.find(c => c.id === V().ch.twitch)?.parent_id;
		V().ch.clip = (await api('POST', `/guilds/${g}/channels`, { name: '🎬・clips', type: 0, topic: 'Clips aus dem Stream. Mach selbst einen mit !clip und einem Titel im Twitch-Chat', ...(at && { parent_id: at }), permission_overwrites: [{ id: g, type: 0, allow: '0', deny: String(P.send) }, { id: dc.userId, type: 1, allow: String(BOT_SEE), deny: '0' }] })).id;
		V().clipMade = true;
	} catch (e) { fail('Kanal für Clips')(e); }
	staff = roles.filter(r => !r.managed && r.id !== g && BigInt(r.permissions) & POWER).map(r => r.id);
	await extras.make(chs).catch(fail('Neue Kanäle'));
	const me = await api('GET', `/guilds/${g}/members/${dc.userId}`), top = Math.max(0, ...roles.filter(r => me.roles.includes(r.id)).map(r => r.position));
	safe.clear();
	for (const k of ['member', 'bots']) {
		const r = roles.find(r => r.id === V().role[k]);
		if (!r) { if (S().auto) warn.push(`Ich finde keine Rolle „${k === 'member' ? 'Member' : 'Bots'}“.`); continue; }
		if (BigInt(r.permissions) & POWER) warn.push(`„${r.name}“ hat Verwalter-Rechte. Die vergibt der Bot nicht von selbst.`);
		else if (r.position >= top) warn.push(`Zieh die Bot-Rolle über „${r.name}“, sonst kann der Bot sie nicht vergeben.`);
		else safe.add(k);
	}
	for (const [k, on, t] of [['give', true, 'Giveaways'], ['welcome', S().welcome.on, 'Willkommen'], ['ticket', S().ticket.on, 'Tickets'], ['twitch', S().live.on, 'Twitch']]) if (on && !V().ch[k]) warn.push(`Ich finde keinen Kanal für ${t}.`);
	if (!dc.members) warn.push('Der Bot darf noch nicht sehen, wer auf den Server kommt.');
	if (S().ticket.on && S().ticket.ai && !dc.content) warn.push('Der Bot darf in Tickets noch nicht mitlesen.');
	st.warn = warn;
	await api('PUT', `/applications/${dc.appId}/guilds/${g}/commands`, [{ name: 'giveaway', description: 'Giveaway starten oder verwalten', type: 1, default_member_permissions: '32' }, ...(S().skin ? [{ name: 'skin', description: 'Zeigt den Minecraft-Skin von einem Spieler', type: 1, options: [{ type: 3, name: 'spieler', description: 'Name in Minecraft', required: true, min_length: 3, max_length: 16 }] }] : [])]);
	if (S().ticket.on && V().ch.ticket) V().msgTicket = await post(V().ch.ticket, V().msgTicket, panel());
	save();
	await census();
	for (const c of Object.keys(V().tickets)) soon(c); // Fragen, die kamen, als der Bot aus war
}
const safe = new Set();

// ------------------------------------------------------------ Wer kommt auf den Server?
const greeted = new Map();
hooks.event.GUILD_MEMBER_ADD = async d => {
	if (!ready() || d.guild_id !== D().guild) return;
	const zahl = ++st[d.user.bot ? 'bots' : 'members']; // gleich merken, der Zähler kann inzwischen neu zählen
	await autoRole(d).catch(fail('Auto-Rolle'));
	if (d.user.bot || !S().welcome.on || !V().ch.welcome || Date.now() - (greeted.get(d.user.id) || 0) < 600000) return;
	greeted.set(d.user.id, Date.now());
	const fill = s => s.replaceAll('{user}', `<@${d.user.id}>`).replaceAll('{name}', esc(d.user.global_name || d.user.username)).replaceAll('{server}', dc.guilds.find(g => g.id === D().guild)?.name || 'dem Server').replaceAll('{zahl}', zahl);
	const pic = d.user.avatar ? `https://cdn.discordapp.com/avatars/${d.user.id}/${d.user.avatar}.png?size=256` : `https://cdn.discordapp.com/embed/avatars/${Number(BigInt(d.user.id) >> 22n) % 6}.png`;
	await api('POST', `/channels/${V().ch.welcome}/messages`, { content: `<@${d.user.id}>`, embeds: [{ title: fill(S().welcome.title), description: fill(S().welcome.text), color: VIOLET, thumbnail: { url: pic } }], allowed_mentions: { users: [d.user.id] } }).catch(fail('Willkommen'));
};
hooks.event.GUILD_MEMBER_REMOVE = async d => { if (ready() && d.guild_id === D().guild) st[d.user.bot ? 'bots' : 'members']--; };
async function autoRole(m) {
	const k = m.user.bot ? 'bots' : 'member', r = V().role[k];
	if (!S().auto || !safe.has(k) || m.roles?.includes(r)) return;
	await api('PUT', `/guilds/${D().guild}/members/${m.user.id}/roles/${r}`);
	note('discord', `${m.user.global_name || m.user.username} hat die Rolle ${k === 'bots' ? 'Bots' : 'Member'} bekommen`);
}
/** Alle zählen und Rollen nachholen für Leute, die kamen, als der Bot aus war. */
async function census() {
	if (!ready() || !dc.members) return;
	let after = '0', all = [];
	for (; ;) { const l = await api('GET', `/guilds/${D().guild}/members?limit=1000&after=${after}`); all.push(...l); if (l.length < 1000) break; after = l.at(-1).user.id; }
	st.bots = all.filter(m => m.user.bot).length; st.members = all.length - st.bots;
	for (const m of all) if (m.user.id !== dc.userId) await autoRole(m).catch(fail('Auto-Rolle'));
	if (!S().stats) return;
	for (const k of ['all', 'members', 'bots']) {
		const s = V().stats[k], name = s?.id && s.text.replace('{zahl}', k === 'all' ? all.length : st[k]);
		if (!name || s.now === name) continue;
		try { await api('PATCH', `/channels/${s.id}`, { name }); s.now = name; save(); } catch (e) { if (e.status === 404) delete V().stats[k]; else fail('Zähler')(e); }
	}
}

// ------------------------------------------------------------ Giveaways
const UNIT = { m: 60, min: 60, h: 3600, std: 3600, s: 1, d: 86400, t: 86400, w: 604800 };
/** „2h 30m“, „3 Tage“ oder „45“ (Minuten) in Sekunden, 0 = nicht verstanden. */
export function span(s) {
	s = String(s).toLowerCase().replace(',', '.').trim();
	if (/^\d+$/.test(s)) return s * 60;
	let n = 0;
	const rest = s.replace(/(\d+(?:\.\d+)?)\s*(wochen?|tage?n?|stunden?|minuten?|sekunden?|min|std|[wdthms])(?![a-zäöü])/g, (_, a, u) => { n += a * (UNIT[u] || UNIT[u[0] === 's' && u[1] === 't' ? 'h' : u[0]]); return ''; });
	return /[^\s]/.test(rest.replace(/und/g, '')) ? 0 : Math.round(n);
}
const TIMES = { 600: '10 Minuten', 1800: '30 Minuten', 3600: '1 Stunde', 10800: '3 Stunden', 43200: '12 Stunden', 86400: '1 Tag', 172800: '2 Tage', 259200: '3 Tage', 604800: '1 Woche', 1209600: '2 Wochen' };
const human = s => TIMES[s] || [[86400, 'd'], [3600, 'h'], [60, 'min'], [1, 's']].map(([u, t]) => { const n = Math.floor(s / u); s %= u; return n && `${n} ${t}`; }).filter(Boolean).join(' ');
const drafts = new Map(), running = () => V().gives.filter(g => !g.done);
const PING = { nix: 'Niemand', give: 'Alle mit Giveaway-Ping', member: 'Alle Member', alle: '@everyone' };
const select = (custom_id, placeholder, options, v) => row({ type: 3, custom_id, placeholder, options: Object.entries(options).map(([value, label]) => ({ value, label, default: value === String(v) })) });
const draft = id => { if (!drafts.has(id)) drafts.set(id, { prize: '', text: '', secs: 86400, winners: 1, role: '', ping: V().role.pingGive ? 'give' : 'nix' }); return drafts.get(id); };
/** Das Menü von /giveaway. Sieht nur, wer es geöffnet hat. */
function menu(x, hint) {
	const times = { ...TIMES, ...(!TIMES[x.secs] && { [x.secs]: human(x.secs) }) };
	const pings = Object.fromEntries(Object.entries(PING).filter(([k]) => k === 'nix' || k === 'alle' || V().role[k === 'give' ? 'pingGive' : k]));
	return {
		content: hint || '', flags: 64,
		embeds: [{
			title: x.prize ? esc(x.prize) : 'Neues Giveaway', color: PINK, description: x.text || (x.prize ? undefined : 'Trag zuerst ein, was es zu gewinnen gibt.'),
			fields: [{ name: 'Läuft', value: human(x.secs), inline: true }, { name: 'Gewinner', value: String(x.winners), inline: true }, { name: 'Mitmachen darf', value: x.role ? `<@&${x.role}>` : 'Jeder', inline: true }, { name: 'Kanal', value: V().ch.give ? `<#${V().ch.give}>` : 'fehlt', inline: true }, { name: 'Ping', value: PING[x.ping], inline: true }],
		}],
		components: [
			select('gw:time', 'Wie lange?', times, x.secs),
			select('gw:win', 'Wie viele gewinnen?', Object.fromEntries([...new Set([1, 2, 3, 4, 5, 6, 8, 10, 15, 20, x.winners])].sort((a, b) => a - b).map(n => [n, n === 1 ? '1 Gewinner' : n + ' Gewinner'])), x.winners),
			row({ type: 6, custom_id: 'gw:role', placeholder: 'Nur für eine Rolle? (leer = jeder)', min_values: 0, max_values: 1, ...(x.role && { default_values: [{ id: x.role, type: 'role' }] }) }),
			select('gw:ping', 'Wer wird gepingt?', pings, x.ping),
			row(btn('gw:edit', x.prize ? 'Preis ändern' : 'Preis eintragen', x.prize ? 2 : 1), btn('gw:go', 'Starten', 3, { disabled: !x.prize }), btn('gw:list', `Laufende (${running().length})`)),
		], allowed_mentions: { parse: [] },
	};
}
function list(id, hint) {
	const l = V().gives.slice(-25).reverse(), g = l.find(g => g.id === id);
	return {
		content: hint || '', flags: 64,
		embeds: [{ title: 'Deine Giveaways', color: PINK, description: g ? `**${esc(g.prize)}**\n${g.stopped ? 'Abgebrochen' : g.done ? 'Vorbei, gewonnen: ' + (g.won.map(w => `<@${w}>`).join(', ') || 'keiner') : `Endet <t:${Math.ceil(g.end / 1000)}:R>`}\nTeilnehmer: ${g.users.length}` : l.length ? 'Such dir unten eins aus.' : 'Noch gab es keins.' }],
		components: [
			...(l.length ? [row({ type: 3, custom_id: 'gw:pick', placeholder: 'Giveaway aussuchen', options: l.map(x => ({ value: x.id, label: x.prize.slice(0, 90), description: x.done ? 'vorbei' : `läuft, ${x.users.length} dabei`, default: x.id === id })) })] : []),
			row(...(g && !g.done ? [btn('gw:end:' + id, 'Jetzt auslosen', 3), btn('gw:stop:' + id, 'Abbrechen', 4)] : g && !g.stopped ? [btn('gw:re:' + id, 'Neu auslosen', 1)] : []), btn('gw:back', 'Zurück')),
		], allowed_mentions: { parse: [] },
	};
}
/** Die Nachricht, die alle sehen. */
function card(g) {
	const end = Math.ceil(g.end / 1000), won = g.won.map(w => `<@${w}>`).join(', ');
	return {
		embeds: [{
			title: '🎁 ' + esc(g.prize), color: g.done ? GREY : PINK,
			description: [g.text, g.stopped ? 'Dieses Giveaway wurde abgebrochen.' : g.done ? (won ? `Gewonnen: ${won}` : 'Es hat keiner mitgemacht.') : 'Drück auf den Knopf, um mitzumachen.'].filter(Boolean).join('\n\n'),
			fields: [{ name: g.done ? 'Vorbei' : 'Endet', value: `<t:${end}:R>`, inline: true }, { name: 'Gewinner', value: String(g.winners), inline: true }, { name: 'Dabei', value: String(g.users.length), inline: true }, ...(g.role ? [{ name: 'Nur für', value: `<@&${g.role}>`, inline: true }] : [])],
			footer: { text: 'Gestartet von ' + g.host },
		}],
		components: g.done ? [] : [row(btn('gwj:' + g.id, `Mitmachen (${g.users.length})`, 3))], allowed_mentions: { parse: [] },
	};
}
async function launch(x, host) {
	if (!V().ch.give) throw Error('Ich finde den Giveaway-Kanal nicht');
	const g = { id: crypto.randomBytes(6).toString('hex'), ch: V().ch.give, msg: '', prize: x.prize, text: x.text, winners: x.winners, role: x.role, end: Date.now() + x.secs * 1000, host, users: [], won: [], done: false };
	const r = x.ping === 'give' ? V().role.pingGive : x.ping === 'member' ? V().role.member : '', body = card(g);
	if (r) Object.assign(body, { content: `<@&${r}>`, allowed_mentions: { roles: [r] } });
	else if (x.ping === 'alle') Object.assign(body, { content: '@everyone', allowed_mentions: { parse: ['everyone'] } });
	g.msg = (await api('POST', `/channels/${g.ch}/messages`, body)).id;
	V().gives.push(g);
	while (V().gives.length > 60 && V().gives[0].done) V().gives.shift();
	flush();
	note('discord', `Giveaway gestartet: ${g.prize}`);
	return g;
}
const dirty = new Map();
const refresh = g => { if (!dirty.has(g.id)) dirty.set(g.id, setTimeout(() => { dirty.delete(g.id); if (!g.done) api('PATCH', `/channels/${g.ch}/messages/${g.msg}`, card(g)).catch(fail('Giveaway')); }, 2500)); };
/** Zufällige Gewinner. Wer nicht mehr auf dem Server ist oder die Rolle nicht hat, zählt nicht. */
async function pickFrom(g, n, not = []) {
	const pool = g.users.filter(u => !not.includes(u)), won = [];
	while (won.length < n && pool.length) {
		const [u] = pool.splice(crypto.randomInt(pool.length), 1);
		try { const m = await api('GET', `/guilds/${D().guild}/members/${u}`); if (!g.role || m.roles.includes(g.role)) won.push(u); } catch (e) { if (e.status !== 404) throw e; }
	}
	return won;
}
const cheer = (g, won, again) => api('POST', `/channels/${g.ch}/messages`, { content: won.length ? `🎉 ${won.map(w => `<@${w}>`).join(', ')} ${won.length > 1 ? 'gewinnen' : 'gewinnt'} ${again ? 'neu ausgelost ' : ''}**${esc(g.prize)}**! Herzlichen Glückwunsch!` : `Bei **${esc(g.prize)}** gibt es keinen Gewinner.`, message_reference: { message_id: g.msg, fail_if_not_exists: false }, allowed_mentions: { users: won } });
const drawing = new Set();
async function finish(g) {
	if (g.done || drawing.has(g.id)) return;
	drawing.add(g.id);
	try {
		g.won = await pickFrom(g, g.winners);
		g.done = true; g.end = Math.min(g.end, Date.now());
		flush(); // erst merken, dann melden: nie zweimal auslosen
		note('discord', `Giveaway ${g.prize}: ${g.won.length} Gewinner`);
		await api('PATCH', `/channels/${g.ch}/messages/${g.msg}`, card(g)).catch(fail('Giveaway'));
		await cheer(g, g.won).catch(fail('Giveaway'));
	} finally { drawing.delete(g.id); }
}
async function giveaway(d, what, arg, arg2) {
	const u = d.member?.user;
	if (!u || d.guild_id !== D().guild) return;
	if (what === 'gwj') {
		const g = V().gives.find(g => g.id === arg), no = t => answer(d, 4, { content: t, flags: 64 });
		if (!g || g.done || g.end <= Date.now()) return no('Dieses Giveaway ist schon vorbei.');
		const i = g.users.indexOf(u.id);
		if (i < 0 && g.role && !d.member.roles.includes(g.role)) return answer(d, 4, { content: `Hier dürfen nur Leute mit <@&${g.role}> mitmachen.`, flags: 64, allowed_mentions: { parse: [] } });
		i < 0 ? g.users.push(u.id) : g.users.splice(i, 1);
		save(); refresh(g);
		return no(i < 0 ? 'Du bist dabei, viel Glück! Drück noch mal, wenn du doch nicht willst.' : 'Du bist wieder raus.');
	}
	if (!boss(d)) return answer(d, 4, { content: 'Giveaways darf nur das Team machen.', flags: 64 });
	const x = draft(u.id), v = d.data.values, g = V().gives.find(g => g.id === (arg2 || v?.[0]));
	if (arg === 'open') return answer(d, 4, menu(x));
	if (arg === 'edit') return answer(d, 9, { custom_id: 'gw:form', title: 'Giveaway', components: [
		row({ type: 4, custom_id: 'prize', label: 'Was gibt es zu gewinnen?', style: 1, min_length: 1, max_length: 200, required: true, value: x.prize || undefined, placeholder: 'z. B. 1x Elytra' }),
		row({ type: 4, custom_id: 'text', label: 'Text dazu (muss nicht)', style: 2, max_length: 1000, required: false, value: x.text || undefined }),
		row({ type: 4, custom_id: 'secs', label: 'Wie lange? (z. B. 30m, 2h, 3 Tage)', style: 1, max_length: 30, required: true, value: human(x.secs) }),
		row({ type: 4, custom_id: 'winners', label: 'Wie viele gewinnen? (1 bis 50)', style: 1, max_length: 2, required: true, value: String(x.winners) })] });
	if (arg === 'form') {
		const f = Object.fromEntries(d.data.components.flatMap(r => r.components || [r.component]).map(c => [c.custom_id, String(c.value ?? '').trim()])), secs = span(f.secs), n = Math.floor(+f.winners);
		x.prize = f.prize; x.text = f.text;
		const bad = !(secs >= 60 && secs <= 60 * 86400) ? 'Die Zeit habe ich nicht verstanden. Erlaubt sind 1 Minute bis 60 Tage, zum Beispiel **2h** oder **3 Tage**.' : !(n >= 1 && n <= 50) ? 'Gewinner: bitte eine Zahl von 1 bis 50.' : '';
		if (secs >= 60 && secs <= 60 * 86400) x.secs = secs;
		if (n >= 1 && n <= 50) x.winners = n;
		return answer(d, 7, menu(x, bad));
	}
	if (arg === 'time') x.secs = +v[0]; else if (arg === 'win') x.winners = +v[0]; else if (arg === 'role') x.role = v[0] === D().guild ? '' : v[0] || ''; else if (arg === 'ping' && PING[v[0]]) x.ping = v[0];
	if (['time', 'win', 'role', 'ping', 'back'].includes(arg)) return answer(d, 7, menu(x));
	if (arg === 'list') return answer(d, 7, list(running().at(-1)?.id));
	if (arg === 'pick') return answer(d, 7, list(g?.id));
	if (arg === 'go') {
		if (!x.prize) return answer(d, 7, menu(x, 'Trag zuerst den Preis ein.'));
		drafts.delete(u.id); // ein zweiter Klick startet kein zweites
		await answer(d, 6);
		try { const n = await launch(x, u.global_name || u.username); return await original(d, { content: `Läuft! Hier ist es: https://discord.com/channels/${D().guild}/${n.ch}/${n.msg}`, embeds: [], components: [] }); } catch (e) { drafts.set(u.id, x); return original(d, menu(x, 'Das hat nicht geklappt: ' + e.message)); }
	}
	if (!g) return answer(d, 7, list());
	await answer(d, 6);
	if (arg === 'end' && !g.done) await finish(g);
	if (arg === 'stop' && !g.done && !drawing.has(g.id)) { Object.assign(g, { done: true, stopped: true, end: Date.now() }); flush(); note('discord', `Giveaway abgebrochen: ${g.prize}`); await api('PATCH', `/channels/${g.ch}/messages/${g.msg}`, card(g)).catch(fail('Giveaway')); }
	if (arg === 're' && g.done && !g.stopped && !drawing.has(g.id)) {
		drawing.add(g.id);
		try {
			const won = await pickFrom(g, g.winners, g.won);
			if (!won.length) return await original(d, list(g.id, 'Es ist keiner mehr übrig, der gewinnen könnte.'));
			g.won = won; flush();
			await api('PATCH', `/channels/${g.ch}/messages/${g.msg}`, card(g)).catch(fail('Giveaway'));
			await cheer(g, won, true);
		} finally { drawing.delete(g.id); }
	}
	return original(d, list(g.id));
}

// ------------------------------------------------------------ Tickets
const topics = () => S().ticket.topics.split(',').map(t => t.trim().slice(0, 80)).filter(Boolean).slice(0, 25);
const panel = () => ({ embeds: [{ title: S().ticket.title, description: S().ticket.text, color: VIOLET }], components: [row({ type: 3, custom_id: 'tk:new', placeholder: 'Worum geht es?', options: (topics().length ? topics() : ['Hilfe']).map((t, i) => ({ label: t, value: String(i) })) })] });
const isStaff = d => boss(d) || d.member && (d.member.roles.some(r => staff.includes(r)) || !!(BigInt(d.member.permissions) & 1n << 13n));
const opening = new Set();
const ticketLog = (title, t, ch, by, color) => V().ch.log && api('POST', `/channels/${V().ch.log}/messages`, { embeds: [{ title, color, description: `Von <@${t.user}> (${esc(t.name)})\nThema: ${esc(t.topic || 'Ticket')}${ch ? `\nKanal: <#${ch}>` : ''}\nGemacht von <@${by}>` }], allowed_mentions: { parse: [] } }).catch(fail('Ticket-Protokoll'));
async function ticket(d, arg, arg2) {
	const u = d.member?.user, no = t => answer(d, 4, { content: t, flags: 64 });
	if (!u || d.guild_id !== D().guild || !S().ticket.on) return;
	const mine = Object.entries(V().tickets).find(([, t]) => t.user === u.id && !t.closed);
	if (arg === 'new' || arg === 'form') {
		if (mine) return no(`Du hast schon ein offenes Ticket: <#${mine[0]}>`);
		if (arg === 'new') return answer(d, 9, { custom_id: 'tk:form:' + d.data.values[0], title: (topics()[+d.data.values[0]] || 'Ticket').slice(0, 45), components: [row({ type: 4, custom_id: 'text', label: 'Beschreib kurz, worum es geht', style: 2, min_length: 3, max_length: 1000, required: true })] });
		if (opening.has(u.id)) return no('Kommt gleich …');
		opening.add(u.id);
		try {
			await answer(d, 5, { flags: 64 });
			const g = D().guild, text = d.data.components.flatMap(r => r.components || [r.component])[0].value, parent = V().ch.open || (await api('GET', `/channels/${V().ch.ticket}`)).parent_id, talk = String(P.view | P.send | P.history | P.attach | P.embed);
			const c = await api('POST', `/guilds/${g}/channels`, { name: 'ticket-' + (plain(u.username) || u.id.slice(-4)), type: 0, parent_id: parent || undefined, topic: 'Ticket von ' + u.username, permission_overwrites: [{ id: g, type: 0, allow: '0', deny: String(P.view) }, { id: u.id, type: 1, allow: talk, deny: '0' }, { id: dc.userId, type: 1, allow: String(BOT_SEE), deny: '0' }, ...staff.map(id => ({ id, type: 0, allow: talk, deny: '0' }))] });
			V().tickets[c.id] = { user: u.id, name: u.username, at: Date.now(), topic: topics()[+arg2] || 'Ticket' };
			flush();
			await api('POST', `/channels/${c.id}/messages`, { content: `<@${u.id}>`, embeds: [{ title: topics()[+arg2] || 'Ticket', description: text, color: VIOLET, footer: { text: S().ticket.ai ? `Hier antwortet der Bot${ki.ready() ? ', das ist eine KI' : ''}. Schick hier keine Passwörter. Für einen Menschen drück auf den Knopf.` : 'Das Team meldet sich hier. Alles steht nur für dich und das Team da.' } }], components: [row(btn('tk:team', 'Mit dem Team sprechen'), btn('tk:close', 'Ticket schließen', 4))], allowed_mentions: { users: [u.id] } });
			if (S().ticket.ai) soon(c.id);
			note('discord', 'Neues Ticket von ' + u.username);
			ticketLog('Neues Ticket', V().tickets[c.id], c.id, u.id, GREEN);
			return await original(d, { content: `Dein Ticket ist da: <#${c.id}>` });
		} finally { opening.delete(u.id); }
	}
	const t = V().tickets[d.channel_id];
	if (!t) return no('Das Ticket kenne ich nicht mehr.');
	if (arg === 'star') {
		const n = Math.floor(+arg2);
		if (t.user !== u.id) return no('Bewerten kann nur, wer das Ticket aufgemacht hat.');
		if (t.stars || !(n >= 1 && n <= 5)) return no('Du hast schon bewertet, danke!');
		t.stars = n; V().stars.n++; V().stars.sum += n; save();
		note('discord', `${t.name} gibt dem Ticket ${n} von 5 Sternen`);
		ticketLog('Ticket bewertet: ' + '⭐'.repeat(n), t, d.channel_id, u.id, 0xFFCF5A);
		return answer(d, 7, { content: '', embeds: [{ title: '⭐'.repeat(n), description: 'Danke für deine Bewertung!', color: 0xFFCF5A }], components: [] });
	}
	if (!isStaff(d) && !(['close', 'team'].includes(arg) && t.user === u.id)) return no('Das darf nur das Team.');
	if (arg === 'team') {
		if (t.called) return no('Das Team weiß schon Bescheid. Es meldet sich hier.');
		await answer(d, 6);
		return callTeam(d.channel_id, esc(t.name) + ' möchte mit dem Team sprechen.');
	}
	if (arg === 'bot') {
		Object.assign(t, { human: false, called: 0, n: 0 }); save();
		await answer(d, 4, { content: 'Ich antworte hier wieder.', flags: 64 });
		return soon(d.channel_id);
	}
	if (arg === 'close') {
		if (t.closed) return no('Das Ticket ist schon zu.');
		await answer(d, 6);
		return closeTicket(d.channel_id, u.id);
	}
	if (arg === 'open') {
		await answer(d, 7, { embeds: [{ description: `Wieder offen, von <@${u.id}>.`, color: GREEN }], components: [] });
		t.closed = false; t.ask = 0; save();
		if (V().ch.open) await api('PATCH', `/channels/${d.channel_id}`, { parent_id: V().ch.open }).catch(fail('Ticket'));
		return api('PUT', `/channels/${d.channel_id}/permissions/${t.user}`, { type: 1, allow: String(P.view | P.send | P.history | P.attach | P.embed), deny: '0' });
	}
	if (arg === 'del' && t.closed) { await answer(d, 6); ticketLog('Ticket gelöscht', t, '', u.id, 0xE0566B); await api('DELETE', `/channels/${d.channel_id}`); delete V().tickets[d.channel_id]; save(); note('discord', `Ticket von ${t.name} gelöscht`); }
}

async function closeTicket(ch, by) {
	const t = V().tickets[ch];
	if (!t || t.closed) return;
	t.closed = true; t.ask = 0; save();
	await api('PUT', `/channels/${ch}/permissions/${t.user}`, { type: 1, allow: String(P.view | P.history), deny: String(P.send) }).catch(fail('Ticket'));
	if (V().ch.closed) await api('PATCH', `/channels/${ch}`, { parent_id: V().ch.closed }).catch(fail('Ticket'));
	ticketLog('Ticket geschlossen', t, ch, by, GREY);
	await api('POST', `/channels/${ch}/messages`, { embeds: [{ description: `Geschlossen von <@${by}>.`, color: GREY }], components: [row(btn('tk:open', 'Wieder öffnen'), btn('tk:del', 'Kanal löschen', 4))], allowed_mentions: { parse: [] } });
	if (S().ticket.stars && !t.stars) await api('POST', `/channels/${ch}/messages`, { content: `<@${t.user}>`, embeds: [{ title: 'Wie war die Hilfe?', description: 'Gib uns 1 bis 5 Sterne. 5 ist am besten.', color: 0xFFCF5A }], components: [row(...[1, 2, 3, 4, 5].map(n => btn('tk:star:' + n, n + ' ⭐')))], allowed_mentions: { users: [t.user] } }).catch(fail('Ticket bewerten'));
}

// ------------------------------------------------------------ Der Bot beantwortet Tickets selbst
const waiting = new Map(), working = new Set(), WAIT = Math.min(3000, TICK);
/** Kurz warten, falls jemand in mehreren Nachrichten schreibt, dann antworten. */
function soon(ch, gerufen = false) {
	if (!S().on || !S().ticket.on || !S().ticket.ai) return;
	clearTimeout(waiting.get(ch));
	waiting.set(ch, setTimeout(async () => {
		waiting.delete(ch);
		if (working.has(ch)) return soon(ch, gerufen);
		working.add(ch);
		try { await help(ch, gerufen); } catch (e) { fail('Ticket')(e); } finally { working.delete(ch); }
	}, WAIT));
}
const team = roles => roles.some(r => staff.includes(r));
hooks.event.MESSAGE_UPDATE = async m => { if (m.content) await extras.check(m, team); };
hooks.event.MESSAGE_CREATE = async m => {
	if (await extras.check(m, team)) return;
	const t = V().tickets[m.channel_id]; // alles außerhalb von Tickets ist egal
	if (!t || t.closed || m.author.bot) return;
	if (m.author.id === t.user) return soon(m.channel_id);
	t.human = Date.now(); save(); // jemand vom Team ist da: der Bot hilft weiter, aber nur bei Fragen, die er beantworten kann
	if (m.mentions?.some(x => x.id === dc.userId)) soon(m.channel_id, true);
};
const PIC = /^image\/(png|jpeg|gif|webp)/;
async function pictures(m) {
	const out = [];
	for (const a of (m.attachments || []).filter(a => PIC.test(a.content_type || '') && a.size < 4e6).slice(0, 2)) {
		if (!/^(cdn\.discordapp\.com|media\.discordapp\.net)$/.test(new URL(a.url).hostname)) continue;
		try { out.push({ type: 'image', source: { type: 'base64', media_type: PIC.exec(a.content_type)[0], data: Buffer.from(await (await fetch(a.url)).arrayBuffer()).toString('base64') } }); } catch { }
	}
	return out;
}
async function help(ch, gerufen) {
	const t = V().tickets[ch];
	if (!t || t.closed) return;
	const da = t.human || 0, l = (await api('GET', `/channels/${ch}/messages?limit=50`)).reverse(), talk = [];
	for (const [i, m] of l.entries()) {
		if (m.author.id === t.user) talk.push({ role: 'user', content: [...(i >= l.length - 3 ? await pictures(m) : []), { type: 'text', text: m.content || '(Bild oder Datei ohne Text)' }] });
		else if (m.author.id === dc.userId && m.components?.some(r => r.components?.some(c => c.custom_id === 'tk:close')) && m.embeds?.[0]) talk.push({ role: 'user', content: [{ type: 'text', text: `Thema: ${m.embeds[0].title}\n${m.embeds[0].description}` }] });
		else if (m.author.id === dc.userId) { if (m.content && !m.embeds?.length) talk.push({ role: 'assistant', content: m.content }); } else if (!m.author.bot && m.content) talk.push({ role: 'user', team: true, content: [{ type: 'text', text: `(Nachricht vom Team) ${m.content.replaceAll(`<@${dc.userId}>`, '').trim()}` }] });
	}
	while (talk[0]?.role === 'assistant') talk.shift();
	if (talk.at(-1)?.role !== 'user' || (talk.at(-1).team && !gerufen)) return;
	if (talk.at(-2)?.role === 'assistant' && talk.at(-1).content.length === 1 && talk.at(-1).content[0].text.trim().length < 2) return; // vertippt
	// Ist alles geklärt? Dann nachfragen oder gleich schließen. Wartet noch das Team, nur auf ausdrücklichen Wunsch.
	const sag = content => api('POST', `/channels/${ch}/messages`, { content, allowed_mentions: { parse: [] } }), letzte = talk.slice(talk.findLastIndex(m => m.role === 'assistant') + 1);
	const end = talk.some(m => m.role === 'assistant') && letzte.every(m => m.content.length === 1 && !m.team) ? endState(letzte.map(m => m.content[0].text).join(' '), t.ask) : null, offen = t.called || t.want || t.human;
	t.ask = 0;
	if (end === 'bitte' || (end === 'zu' && !offen)) {
		await sag('Sehr gern! Ich schließe das Ticket jetzt. Wenn noch etwas ist, machen Sie einfach ein neues auf. Einen schönen Tag noch!');
		note('discord', `Ticket von ${t.name} ist geklärt`);
		return closeTicket(ch, dc.userId);
	}
	if (end && t.human) return; // „danke“ ging an das Team
	if (end && !t.want) {
		if (!offen) { t.ask = Date.now(); save(); }
		return sag(offen ? 'Gern! Das Team meldet sich hier noch, deshalb lasse ich das Ticket so lange offen.' : 'Sehr gern! Kann ich das Ticket jetzt schließen?');
	}
	t.n = (t.n || 0) + 1; save();
	api('POST', `/channels/${ch}/typing`).catch(() => { });
	const p = db.people[t.user], k = p?.key && keys.list().find(k => k.name === p.ign);
	let a;
	if (ki.ready() && t.n <= 60) try { a = await ki.ask(talk.map(({ role, content }) => ({ role, content })), { about: `Über die Person im Ticket: Twitch ${p?.twitch ? 'verbunden' : 'nicht verbunden'}, ${p?.sub ? 'ist Sub' : 'kein Sub bekannt'}, ${k ? 'hat einen Key' + (k.locked ? ', der gesperrt ist (Grund kennt nur das Team)' : '') : 'hat noch keinen Key über den Bot'}.${t.human ? gerufen ? ' Jemand vom Team hat dich gerade direkt angeschrieben. Antworte darauf.' : ' Jemand vom Team schreibt hier mit. Ist die letzte Nachricht eine Frage, die du beantworten kannst, beantworte sie ganz normal. Ist sie nur eine Antwort an das Team oder weißt du es nicht, lass „antwort“ leer und setz „team“ auf true.' : t.called ? ' Das Team ist schon gerufen. Beantworte neue Fragen trotzdem ganz normal selbst.' : ''}` }); } catch (e) { note('fehler', 'Auto-Support: ' + e.message); }
	if (t.human && !gerufen && a?.team) return;
	if (!a?.antwort.trim()) { // ohne Claude aus der Anleitung; die letzten Nachrichten ohne Antwort zählen zusammen
		const q = talk.slice(talk.findLastIndex(m => m.role === 'assistant') + 1).map(m => typeof m.content === 'string' ? m.content : m.content.at(-1).text).join(' ').replaceAll('(Nachricht vom Team) ', '').replace(/^Thema: /, ''), r = talkFromGuide(t, q, !talk.some(m => m.role === 'assistant'));
		if (!r) return;
		a = { antwort: r.text, team: r.team, grund: '' }; save();
	}
	if (t.closed || (t.human || 0) !== da || !V().tickets[ch]) return; // inzwischen hat jemand übernommen
	if (!talk.some(m => m.role === 'assistant')) a.antwort = a.antwort.replace(/\s*Kann ich das Ticket (jetzt )?schließen\?\s*$/, '') || a.antwort; // nicht gleich bei der ersten Antwort
	await sag(a.antwort.slice(0, 1900));
	if (!a.team && !t.called && /Ticket (jetzt )?schließen\?\W*$/.test(a.antwort)) { t.ask = Date.now(); save(); }
	note('discord', `Ticket von ${t.name} beantwortet`);
	if (a.team && !t.human) await callTeam(ch, 'hier komme ich allein nicht weiter.' + (a.grund ? ' Es geht um: ' + esc(a.grund).slice(0, 300) : ''));
}
/** Wenn der Bot wirklich nicht weiterweiß oder jemand auf den Knopf drückt: erst Moderatoren, sonst Admins, sonst der Besitzer. Nur einmal je Ticket. */
async function callTeam(ch, why) {
	const t = V().tickets[ch];
	if (!t || t.called) return;
	t.called = Date.now(); save();
	const g = D().guild, roles = await api('GET', `/guilds/${g}/roles`), all = dc.members ? await api('GET', `/guilds/${g}/members?limit=1000`) : [];
	const power = m => roles.filter(r => m.roles.includes(r.id)).reduce((a, r) => a | BigInt(r.permissions), 0n), people = all.filter(m => !m.user.bot && m.user.id !== t.user).map(m => [m.user.id, power(m)]);
	const owner = dc.guilds.find(x => x.id === g)?.owner, admin = people.filter(([id, p]) => p & 8n && id !== owner), mods = people.filter(([id, p]) => p & 1n << 13n && !(p & 8n) && id !== owner);
	const who = (mods.length ? mods : admin.length ? admin : [[owner]]).map(x => x[0]).filter(Boolean).slice(0, 5);
	await api('POST', `/channels/${ch}/messages`, { content: `${who.map(i => `<@${i}>`).join(' ')} ${why}`, allowed_mentions: { users: who } });
	ticketLog('Team gerufen', t, ch, dc.userId, PINK);
}
hooks.event.CHANNEL_DELETE = async c => { extras.gone(c.id); if (V().tickets[c.id]) { delete V().tickets[c.id]; save(); } };

// ------------------------------------------------------------ Live auf Twitch, neue Videos auf YouTube
// Nur der Link, dann zeigt Discord den Clip gleich zum Abspielen
tw.hooks.clip = async c => {
	if (!ready() || !V().ch.clip) return;
	await api('POST', `/channels/${V().ch.clip}/messages`, { content: `🎬 ${c.title ? `**${esc(c.title)}**\n` : ''}Clip von ${esc(c.name)}\n${c.url}`, allowed_mentions: { parse: [] } }).catch(fail('Clip im Discord'));
};
const pingRole = r => r ? { content: `<@&${r}>`, allowed_mentions: { roles: [r] } } : { allowed_mentions: { parse: [] } };
async function live() {
	const L = V().live, x = await tw.stream();
	if (x === undefined) return;
	if (!x) {
		if (L.msg && !L.end) { L.end = Date.now(); save(); await api('PATCH', `/channels/${L.ch}/messages/${L.msg}`, { embeds: [{ title: 'Der Stream ist vorbei', description: `Danke fürs Zuschauen! Nächstes Mal wieder auf [Twitch](https://www.twitch.tv/${tw.channel()}).`, color: GREY }], components: [] }).catch(() => { }); }
		return;
	}
	const same = x.id === L.id, back = L.end && Date.now() - L.end < 600000; // kurzer Abbruch: nicht noch mal pingen
	if (same && !L.end) return;
	const url = 'https://www.twitch.tv/' + x.user_login, body = { embeds: [{ title: x.title || 'Jetzt live', url, color: 0x9146FF, author: { name: `${x.user_name} ist live!` }, fields: x.game_name ? [{ name: 'Spielt', value: esc(x.game_name), inline: true }] : [], image: { url: x.thumbnail_url.replace('{width}', 1280).replace('{height}', 720) + '?t=' + Date.now() } }], components: [row(link(url, 'Zum Stream'))] };
	if ((same || back) && L.msg) { Object.assign(L, { id: x.id, end: 0 }); save(); return void await api('PATCH', `/channels/${L.ch}/messages/${L.msg}`, body).catch(() => { }); }
	Object.assign(L, { id: x.id, end: 0, ch: V().ch.twitch, msg: '' }); flush();
	L.msg = (await api('POST', `/channels/${L.ch}/messages`, { ...body, ...pingRole(V().role.pingTwitch) })).id; save();
	note('discord', 'Live-Meldung geschickt');
}
/** Kanal-Link, @Name oder Kanal-ID. */
export async function youtube(v) {
	v = String(v).trim();
	if (!v) { V().yt = { id: '', name: '', seen: [] }; return save(); }
	let id = /(?:^|channel\/)(UC[\w-]{22})(?:$|[/?])/.exec(v)?.[1];
	const at = /@([\w.-]{3,30})/.exec(v)?.[1] || (/^[\w.-]{3,30}$/.test(v) ? v : '');
	if (!id && at) id = /"externalId":"(UC[\w-]{22})"/.exec(await (await fetch(`${YT}/@${at}`, { headers: { 'Accept-Language': 'de', Cookie: 'SOCS=CAI' } })).text())?.[1];
	if (!id) throw Error('Den YouTube-Kanal finde ich nicht. Nimm den Link von deinem Kanal');
	const f = await feed(id);
	V().yt = { id, name: f.name, seen: f.list.map(x => x.id) }; // alte Videos nicht mehr melden
	save();
}
const un = s => s.replace(/&(amp|lt|gt|quot|#39);/g, (_, k) => ({ amp: '&', lt: '<', gt: '>', quot: '"', '#39': "'" })[k]);
async function feed(id) {
	const r = await fetch(`${YT}/feeds/videos.xml?channel_id=${id}`);
	if (!r.ok) throw Error('YouTube antwortet gerade nicht');
	const x = await r.text();
	return { name: un(/<title>([^<]*)/.exec(x)?.[1] || ''), list: [...x.matchAll(/<entry>([\s\S]*?)<\/entry>/g)].map(([, e]) => ({ id: /<yt:videoId>([\w-]+)/.exec(e)?.[1], title: un(/<title>([^<]*)/.exec(e)?.[1] || ''), at: Date.parse(/<published>([^<]+)/.exec(e)?.[1]) })) };
}
async function videos() {
	const y = V().yt;
	if (!y.id || !V().ch.youtube) return;
	for (const v of (await feed(y.id)).list.reverse()) {
		if (!v.id || y.seen.includes(v.id)) continue;
		y.seen.push(v.id); y.seen = y.seen.slice(-60); flush();
		if (Date.now() - v.at > 2 * 86400000) continue;
		const p = pingRole(V().role.pingYoutube);
		await api('POST', `/channels/${V().ch.youtube}/messages`, { ...p, content: `${p.content || ''} Neues Video: **${esc(v.title)}**\nhttps://www.youtube.com/watch?v=${v.id}`.trim() });
		note('discord', 'Neues Video gemeldet: ' + v.title);
	}
}

// ------------------------------------------------------------ /skin Name
const asked = new Map();
async function showSkin(d) {
	const u = d.member?.user || d.user, no = t => answer(d, 4, { content: t, flags: 64 }), name = String(d.data.options?.[0]?.value || '').trim();
	if (!S().on || !S().skin) return no('Das ist gerade ausgeschaltet.');
	if (!keys.NAME.test(name)) return no('Das ist kein Minecraft-Name. Erlaubt sind 3 bis 16 Buchstaben, Zahlen und _.');
	if (Date.now() - (asked.get(u.id) || 0) < TICK) return no('Warte kurz, dann kannst du den nächsten Skin ansehen.');
	if (asked.size > 500) asked.clear();
	asked.set(u.id, Date.now());
	await answer(d, 5);
	let s;
	try { s = await skin.load(name); } catch (e) { fail('Skin')(e); return original(d, { content: 'Den Skin bekomme ich gerade nicht. Versuch es gleich noch mal.' }); }
	if (!s) return original(d, { content: `Einen Minecraft-Spieler **${esc(name)}** gibt es nicht.`, allowed_mentions: { parse: [] } });
	const mc = link('https://namemc.com/profile/' + s.name, 'Auf NameMC ansehen');
	if (s.none) return original(d, { content: `**${esc(s.name)}** hat keinen eigenen Skin.`, components: [row(mc)] });
	return original(d, { embeds: [{ title: 'Skin von ' + esc(s.name), color: PINK, description: `Form: ${s.slim ? 'schmale Arme (Alex)' : 'breite Arme (Steve)'}\nMit dem Knopf lädst du die Skin-Datei direkt herunter.`, image: { url: 'attachment://vorschau.png' } }], components: [row(link('https://minotar.net/download/' + s.name, 'Skin herunterladen'), mc)], allowed_mentions: { parse: [] } }, [{ name: 'vorschau.png', data: skin.figure(s) }, { name: s.name + '-skin.png', data: s.png }]);
}

// ------------------------------------------------------------ Takt
hooks.interact = async d => {
	if (d.type === 2 && d.data.name === 'skin') return await showSkin(d), true;
	if (d.type === 2) return d.data.name === 'giveaway' && (S().on ? giveaway(d, 'gw', 'open') : answer(d, 4, { content: 'Das ist gerade ausgeschaltet.', flags: 64 })), true;
	const [w, a, b] = (d.data?.custom_id || '').split(':');
	if (!['gw', 'gwj', 'tk', 'ms', 'sc'].includes(w)) return false;
	if (!S().on) await answer(d, 4, { content: 'Das ist gerade ausgeschaltet.', flags: 64 });
	else await (w === 'ms' || w === 'sc' ? extras.interact(d, w, a, b) : w === 'tk' ? ticket(d, a, b) : giveaway(d, w, a, b));
	return true;
};
hooks.ready = prepare;
/** f höchstens alle ms und nie zweimal gleichzeitig. */
const every = (ms, what, f) => { let at = 0, busy = false; return async () => { if (busy || Date.now() - at < ms) return; busy = true; at = Date.now(); try { await f(); } catch (e) { fail(what)(e); } finally { busy = false; } }; };
const jobs = [
	every(0, 'Giveaway', async () => { for (const g of running()) if (g.end <= Date.now()) await finish(g); }),
	every(TICK * 12, 'Live-Meldung', async () => { if (S().live.on && V().ch.twitch) await live(); }),
	every(TICK * 12, 'Tickets', async () => { // gefragt, ob es zu kann, und einen Tag lang keine Antwort
		for (const [ch, t] of Object.entries(V().tickets)) if (!t.closed && t.ask && !t.human && !t.called && Date.now() - t.ask > DAY) await closeTicket(ch, dc.userId);
	}),
	every(TICK * 6, 'Sprachkanäle und Suche', extras.tick),
	every(TICK * 60, 'YouTube', async () => { if (S().youtube) await videos(); }),
	every(TICK * 130, 'Zähler', census), // Discord erlaubt nur 2 neue Kanalnamen in 10 Minuten
];
setInterval(() => { if (ready() && dc.state === 'an') jobs.forEach(j => j()); }, TICK).unref();
export const info = () => ({ ...st, warn: [...st.warn, ...(S().on && S().ticket.on && S().ticket.ai && !ki.ready() ? ['In Tickets läuft gerade keine KI. Der Bot antwortet so lange nur aus der Mod-Anleitung.'] : [])], ch: V().ch, role: V().role, yt: V().yt.name, gives: running().map(g => ({ prize: g.prize, n: g.users.length, end: g.end })), tickets: Object.values(V().tickets).filter(t => !t.closed).length, cases: Object.keys(V().cases).length, stars: { n: V().stars.n, avg: V().stars.n ? V().stars.sum / V().stars.n : 0 } });
