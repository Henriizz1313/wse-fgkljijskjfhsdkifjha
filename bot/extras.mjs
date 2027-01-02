// Eigene Sprachkanäle, Mitspieler-Suche und Schutz vor gehackten Konten.
import crypto from 'node:crypto';
import { db, save, flush, note } from './store.mjs';
import { api, answer, original, post, dm, btn, row, esc, boss, hooks, st as dc, P, BOT_SEE, PINK, VIOLET, GREEN } from './discord.mjs';

const D = () => db.discord, S = () => db.set.server, V = () => db.server, GREY = 0x6B6480, RED = 0xE0566B;
const SUCHE = +(process.env.BOT_SUCHE || 12 * 3600000), PAUSE = +(process.env.BOT_PAUSE || 8000);
const on = k => S().on && dc.ready && !!D().guild && S()[k].on;
const fail = w => e => note('fehler', `${w}: ${e.message}`);
const owner = () => dc.guilds.find(g => g.id === D().guild)?.owner;
const called = u => u.global_name || u.username;
const sleep = ms => new Promise(r => setTimeout(r, ms));

/** Die beiden Kanäle werden einmal angelegt. Löscht sie jemand, bleiben sie weg, bis man die Funktion aus- und wieder anschaltet. */
let known = false;
export async function make(chs) {
	const g = D().guild, M = V().made;
	for (const k of ['voice', 'lfg']) if (!S()[k].on) M[k] = false;
	if (S().voice.on && !V().ch.voice && !M.voice) try {
		const count = Object.values(V().stats).map(s => s?.id), open = chs.find(c => c.type === 2 && !count.includes(c.id) && !c.permission_overwrites?.some(o => o.id === g && BigInt(o.deny) & (P.view | P.connect)));
		V().ch.voice = (await api('POST', `/guilds/${g}/channels`, { name: '➕・Kanal erstellen', type: 2, position: 0, ...(open?.parent_id && { parent_id: open.parent_id }) })).id;
		M.voice = true; save();
	} catch (e) { fail('Kanal für eigene Sprachkanäle')(e); }
	if (S().lfg.on && !V().ch.lfg && !M.lfg) try {
		const at = chs.find(c => c.id === V().ch.give)?.parent_id;
		V().ch.lfg = (await api('POST', `/guilds/${g}/channels`, { name: '🎮・mitspieler-suche', type: 0, topic: 'Such dir Leute zum Mitspielen', ...(at && { parent_id: at }), permission_overwrites: [{ id: g, type: 0, allow: '0', deny: String(P.send) }, { id: dc.userId, type: 1, allow: String(BOT_SEE), deny: '0' }] })).id;
		M.lfg = true; save();
	} catch (e) { fail('Kanal für Mitspieler')(e); }
	if (S().lfg.on && V().ch.lfg) { V().msgLfg = await post(V().ch.lfg, V().msgLfg, panel()); save(); }
	known = true;
	// Wer schon wartet, seit der Bot aus war
	if (on('voice')) for (const [id, ch] of vs) if (ch === V().ch.voice) own(id).catch(fail('Sprachkanal'));
}

// ------------------------------------------------------------ Eigener Sprachkanal
const vs = new Map(), making = new Set(), last = new Map(); // wer gerade in welchem Sprachkanal ist
const MOVE = 1n << 24n;
hooks.guild = d => { if (d.id !== D().guild) return; vs.clear(); for (const s of d.voice_states || []) if (s.channel_id) vs.set(s.user_id, s.channel_id); };
hooks.event.VOICE_STATE_UPDATE = async d => {
	if (d.guild_id !== D().guild) return;
	const old = vs.get(d.user_id), now = d.channel_id;
	if (now) vs.set(d.user_id, now); else vs.delete(d.user_id);
	if (old === now) return; // nur stumm geschaltet oder so
	if (old) tidy(old);
	if (now && now === V().ch.voice && on('voice') && !d.member?.user?.bot) await own(d.user_id, d.member).catch(fail('Sprachkanal'));
};
/** Nur Kanäle, die der Bot selbst gemacht hat, und nur wenn keiner mehr drin ist. */
async function tidy(ch) {
	const v = V().voice[ch];
	if (!v || [...vs.values()].includes(ch)) return;
	delete V().voice[ch]; save();
	try { await api('DELETE', `/channels/${ch}`); } catch (e) { if (e.status !== 404) { V().voice[ch] = v; save(); fail('Sprachkanal')(e); } }
}
async function own(id, m) {
	if (making.has(id)) return;
	making.add(id);
	try {
		const wait = (last.get(id) || 0) + PAUSE - Date.now();
		if (wait > 0) await sleep(wait); // rein und raus macht nicht ständig neue Kanäle
		if (vs.get(id) !== V().ch.voice) return;
		last.set(id, Date.now());
		const g = D().guild, move = channel_id => api('PATCH', `/guilds/${g}/members/${id}`, { channel_id }), mine = Object.entries(V().voice).find(([, v]) => v.user === id);
		if (mine) return await move(mine[0]);
		m ||= await api('GET', `/guilds/${g}/members/${id}`);
		const from = await api('GET', `/channels/${V().ch.voice}`);
		const c = await api('POST', `/guilds/${g}/channels`, { name: `🔊・${m.nick || called(m.user)}`.slice(0, 100), type: 2, parent_id: from.parent_id || undefined, permission_overwrites: [...(from.permission_overwrites || []).filter(o => o.id !== id), { id, type: 1, allow: String(P.view | P.connect | P.channels | MOVE), deny: '0' }] });
		V().voice[c.id] = { user: id, at: Date.now() }; flush();
		try { await move(c.id); } catch (e) { await tidy(c.id); if (vs.get(id) === V().ch.voice) throw e; return; } // schon wieder weg
		note('discord', `Sprachkanal für ${called(m.user)}`);
		await api('POST', `/channels/${c.id}/messages`, { content: `<@${id}> Das ist dein Kanal. Mit Rechtsklick auf den Kanal und **Kanal bearbeiten** änderst du den Namen und wie viele rein dürfen. Sind alle weg, verschwindet er von selbst.`, allowed_mentions: { users: [id] } }).catch(() => { });
	} finally { making.delete(id); }
}
export function gone(ch) { if (V().voice[ch]) { delete V().voice[ch]; save(); } }

// ------------------------------------------------------------ Mitspieler-Suche
const panel = () => ({ embeds: [{ title: 'Mitspieler gesucht?', color: VIOLET, description: 'Drück auf den Knopf und trag ein, auf welchem Server du spielst und wie viele Leute mitmachen können.' }], components: [row(btn('ms:new', 'Mitspieler suchen', 3))] });
const full = x => x.users.length >= x.need;
const spot = x => `https://discord.com/channels/${D().guild}/${x.ch}/${x.msg}`;
function search(id, x, end) {
	return {
		embeds: [{
			title: '🎮 ' + esc(x.what || 'Wer spielt mit?'), color: end ? GREY : full(x) ? GREEN : PINK, description: end ? 'Diese Suche ist vorbei.' : full(x) ? 'Alle Plätze sind voll.' : `<@${x.user}> sucht Mitspieler.`,
			fields: [{ name: 'Server', value: esc(x.server), inline: true }, { name: 'Plätze', value: `${x.users.length} von ${x.need}`, inline: true }, ...(x.when ? [{ name: 'Wann', value: esc(x.when), inline: true }] : []), { name: 'Dabei', value: [x.user, ...x.users].map(u => `<@${u}>`).join(', ') }],
		}],
		components: end ? [] : [row(btn('ms:join:' + id, full(x) ? 'Voll' : `Ich bin dabei (${x.users.length}/${x.need})`, full(x) ? 2 : 3), btn('ms:end:' + id, 'Suche beenden', 4))], allowed_mentions: { parse: [] },
	};
}
const opening = new Set();
let line = Promise.resolve();
/** Der Knopf steht immer ganz unten im Kanal. */
const down = () => line = line.then(async () => { const old = V().msgLfg; V().msgLfg = (await api('POST', `/channels/${V().ch.lfg}/messages`, panel())).id; save(); if (old) await api('DELETE', `/channels/${V().ch.lfg}/messages/${old}`).catch(() => { }); }).catch(fail('Mitspieler-Suche'));
async function close(id) {
	const x = V().lfg[id];
	if (!x) return;
	delete V().lfg[id]; save();
	return search(id, x, true);
}
async function lfg(d, what, id) {
	const u = d.member?.user, no = (t, more) => answer(d, 4, { content: t, flags: 64, ...more });
	if (!u || d.guild_id !== D().guild) return;
	if (!on('lfg')) return no('Das ist gerade ausgeschaltet.');
	if (what === 'new' || what === 'form') {
		const mine = Object.entries(V().lfg).find(([, x]) => x.user === u.id);
		if (mine) return no(`Du suchst schon: ${spot(mine[1])}`, { components: [row(btn('ms:end:' + mine[0], 'Alte Suche beenden', 4))] });
		const f = (custom_id, label, placeholder, max, required = true) => row({ type: 4, custom_id, label, placeholder, style: 1, max_length: max, required });
		if (what === 'new') return answer(d, 9, { custom_id: 'ms:form', title: 'Mitspieler suchen', components: [f('server', 'Auf welchem Server?', 'z. B. HugoSMP.net', 60), f('need', 'Wie viele Leute können mitspielen?', 'z. B. 3', 2), f('what', 'Was wollt ihr machen? (muss nicht)', 'z. B. Base bauen', 80, false), f('when', 'Wann? (muss nicht)', 'z. B. jetzt oder um 18 Uhr', 40, false)] });
		if (opening.has(u.id)) return no('Kommt gleich …');
		const v = Object.fromEntries(d.data.components.flatMap(r => r.components || [r.component]).map(c => [c.custom_id, String(c.value ?? '').replace(/\s+/g, ' ').trim()])), need = /^\d+$/.test(v.need) ? +v.need : 0;
		if (!v.server) return no('Trag bitte einen Server ein.');
		if (need < 1 || need > 50) return no('Bei der Anzahl bitte eine Zahl von 1 bis 50 eintragen.');
		if (/https?:|discord(app)?\.(gg|com)|\]\(/i.test(Object.values(v).join(' '))) return no('Links gehen hier nicht. Trag nur den Namen oder die Adresse vom Server ein.');
		opening.add(u.id);
		try {
			await answer(d, 5, { flags: 64 });
			const n = crypto.randomBytes(6).toString('hex'), x = { ch: V().ch.lfg, msg: '', user: u.id, name: called(u), server: v.server, what: v.what, when: v.when, need, users: [], at: Date.now() };
			x.msg = (await api('POST', `/channels/${x.ch}/messages`, search(n, x))).id;
			V().lfg[n] = x; flush();
			note('discord', `${x.name} sucht ${need} Mitspieler für ${x.server}`);
			down();
			return await original(d, { content: `Deine Suche steht hier: ${spot(x)}` });
		} finally { opening.delete(u.id); }
	}
	const x = V().lfg[id];
	if (!x) return no('Diese Suche ist schon vorbei.');
	if (what === 'join') {
		if (u.id === x.user) return no('Das ist deine eigene Suche, du bist schon dabei.');
		const i = x.users.indexOf(u.id);
		if (i < 0 && full(x)) return no('Leider sind schon alle Plätze voll.');
		i < 0 ? x.users.push(u.id) : x.users.splice(i, 1);
		const tell = i < 0 && full(x) && !x.told;
		if (tell) x.told = true;
		save();
		await answer(d, 7, search(id, x));
		if (tell) await api('POST', `/channels/${x.ch}/messages`, { content: `${[x.user, ...x.users].map(w => `<@${w}>`).join(' ')} Ihr seid vollzählig! Server: **${esc(x.server)}**${x.when ? `, ${esc(x.when)}` : ''}`, message_reference: { message_id: x.msg, fail_if_not_exists: false }, allowed_mentions: { users: [x.user, ...x.users] } });
		return;
	}
	if (what === 'end') {
		if (u.id !== x.user && !boss(d)) return no('Das kann nur, wer die Suche gestartet hat.');
		const body = await close(id);
		if (d.message?.id === x.msg) return answer(d, 7, body);
		await answer(d, 7, { content: 'Die Suche ist beendet. Du kannst jetzt eine neue starten.', components: [] });
		await api('PATCH', `/channels/${x.ch}/messages/${x.msg}`, body).catch(() => { });
	}
}

// ------------------------------------------------------------ Schutz vor gehackten Konten
const SAFE = new Set('discord.com discord.gg discord.gift discordapp.com discordapp.net discord.media discord.new discord.dev discord.me discords.com discordstatus.com disboard.org steamcommunity.com steampowered.com steamstatic.com steam.tv s.team twitch.tv youtube.com youtu.be tiktok.com instagram.com x.com twitter.com reddit.com spotify.com tenor.com giphy.com imgur.com github.com google.com wikipedia.org minecraft.net modrinth.com curseforge.com fabricmc.net namemc.com planetminecraft.com virustotal.com roblox.com epicgames.com mydealz.de amazon.de amazon.com paypal.com'.split(' '));
const CYR = { а: 'a', е: 'e', о: 'o', і: 'i', с: 'c', р: 'p', ѕ: 's', ԁ: 'd', у: 'y', м: 'm', т: 't' };
/** Zeichen, die gleich aussehen, werden gleich gemacht: dlsc0rd und discord. */
const fold = s => s.toLowerCase().replace(/[а-яёіѕԁ]/g, c => CYR[c] || c).replace(/-/g, '').replace(/0/g, 'o').replace(/[1l|]/g, 'i').replace(/rn/g, 'm').replace(/vv/g, 'w').replace(/5/g, 's');
function far(a, b) {
	let p = Array.from({ length: b.length + 1 }, (_, i) => i);
	for (let i = 1; i <= a.length; i++) { const q = [i]; for (let j = 1; j <= b.length; j++) q[j] = Math.min(p[j] + 1, q[j - 1] + 1, p[j - 1] + (a[i - 1] !== b[j - 1])); p = q; }
	return p[b.length];
}
const base = h => h.toLowerCase().split('.').slice(-2).join('.');
const swapped = (a, b) => a.length === b.length && [...a].sort().join() === [...b].sort().join();
/** Sieht die Adresse aus wie Discord oder Steam, ist es aber nicht? */
function fake(host) {
	if (SAFE.has(base(host))) return false;
	const raw = host.toLowerCase().split('.').at(-2) || '', n = fold(raw);
	if (raw === 'discord' || raw === 'discard') return false; // zum Beispiel discord.bio
	return far(n, 'discord') < 2 || n.replace(/ci/g, 'd') === 'discord' || swapped(n, 'discord') || far(n, 'steamcommunity') < 3 || far(n, 'steampowered') < 3 || /^(discord|steam).*(gift|nitro|free|promo|airdrop)|^discordapp/.test(n);
}
/** Warum eine Nachricht nach Betrug aussieht, oder ''. */
export function scam(text) {
	text = String(text).normalize('NFKC');
	const t = text.toLowerCase(), links = [...text.matchAll(/(https?:\/\/)?((?:[\p{L}\d-]+\.)+\p{L}{2,})(\/[^\s<>)\]]*)?/giu)].map(m => ({ host: m[2], real: !!(m[1] || m[3]) }));
	if (links.some(l => fake(l.host))) return 'Link, der wie Discord oder Steam aussieht, es aber nicht ist';
	for (const [, shown, to] of text.matchAll(/\[([^\]]+)\]\(<?https?:\/\/([^\s\/)>:]+)/g)) { const s = /^\W*(?:https?:\/\/)?((?:[\w-]+\.)+[a-z]{2,})(?:[\/:\s]|$)/i.exec(shown); if (s && base(s[1]) !== base(to) && !SAFE.has(base(to))) return `Versteckter Link: Er zeigt ${s[1]}, führt aber zu ${to}`; }
	const odd = links.some(l => l.real && !SAFE.has(base(l.host))), invite = /discord(app)?\.(gg|com\/invite)\//.test(t);
	if (odd && /free|gratis|kostenlos|umsonst|geschenk|verschenk|\bgift|claim|abholen/.test(t) && /nitro|robux|v-?bucks/.test(t)) return 'Gratis-Angebot mit fremdem Link';
	if (odd && /steam.{0,25}(gift|geschenk|gutschein)|(gift|geschenk|gutschein).{0,25}steam|steam.{0,25}\d+\s?[$€]|\d+\s?[$€].{0,25}steam/.test(t)) return 'Steam-Geschenk mit fremdem Link';
	if (odd && /casino|crypto|krypto|bitcoin|\bbtc\b|usdt|ethereum/.test(t) && /bonus|promo|withdraw|auszahl|free|gratis|giveaway|[$€]\s?\d|\d\s?[$€]/.test(t)) return 'Geld- oder Casino-Werbung mit Link';
	if (invite && /\bnudes?\b|onlyfans|18\+|🔞|\bporn|\bteens?\b/.test(t)) return 'Werbung für einen Server ab 18';
	if (/giv(e|ing) (it |them |this |my |a |out |away )|for free/.test(t) && /macbook|ps ?5|playstation 5|iphone/.test(t) && /\bdms?\b|message|text me|telegram|whatsapp/.test(t)) return 'Typische Betrugsnachricht: teures Gerät zu verschenken';
	return '';
}
const recent = new Map(), caught = new Map();
/** Gibt true zurück, wenn die Nachricht weg ist und sich sonst keiner mehr darum kümmern muss. */
export async function check(m, team) {
	if (!on('guard') || !known || m.guild_id !== D().guild || !m.author || m.author.bot || m.webhook_id || m.author.id === owner() || team(m.member?.roles || []) || V().tickets[m.channel_id]) return false;
	const id = m.author.id, now = Date.now(), text = [m.content, ...(m.message_snapshots || []).map(s => s.message?.content)].filter(Boolean).join('\n'), files = (m.attachments || []).map(a => a.filename + a.size).join();
	const l = (recent.get(id) || []).filter(x => now - x.at < 60000 && x.id !== m.id), me = { id: m.id, ch: m.channel_id, at: now, sig: text.toLowerCase().replace(/\s+/g, ' ').trim() + '|' + files };
	if (recent.size > 2000) recent.clear();
	if (caught.size > 500) caught.clear();
	recent.set(id, [...l, me].slice(-20));
	const same = [...l, me].filter(x => x.sig === me.sig), wide = new Set(same.map(x => x.ch)).size, link = /https?:\/\/|discord\.gg\//i.test(text);
	const why = scam(text) || (me.sig.length > 1 && (wide >= 3 && (files || link) || wide >= 4 && text.length >= 20) ? `Dieselbe Nachricht in ${wide} Kanälen in einer Minute` : '');
	const hit = caught.get(id), again = hit && now - hit.at < 60000 && (why || hit.sig === me.sig); // kam noch durch, bevor der Timeout da war
	if (!why && !again) return false;
	recent.set(id, recent.get(id).filter(x => !same.includes(x)));
	const c = { user: id, name: called(m.author), why, text: text.slice(0, 900), at: now };
	const k = crypto.randomBytes(6).toString('hex');
	if (!again) { caught.set(id, { sig: me.sig, at: now }); V().cases[k] = c; flush(); } // gleich merken: die nächste Nachricht macht keinen zweiten Fall auf
	const gone = Promise.all(same.map(x => api('DELETE', `/channels/${x.ch}/messages/${x.id}`).catch(e => { if (e.status !== 404) fail('Schutz')(e); })));
	if (again) return await gone, true;
	const hours = Math.min(672, Math.max(1, S().guard.hours));
	let out = '';
	await Promise.all([gone, api('PATCH', `/guilds/${D().guild}/members/${id}`, { communication_disabled_until: new Date(now + hours * 3600000).toISOString() }).catch(e => { out = e.message; fail('Timeout für ' + c.name)(e); })]);
	note('schutz', `Discord: ${c.name} ${out ? 'auffällig, Timeout ging nicht' : 'im Timeout'} (${why})`);
	const ask = {
		embeds: [{ title: 'Vielleicht gehackt', color: RED, description: `<@${id}> (${esc(c.name)}, ${esc(m.author.username)}) hat etwas Verdächtiges geschrieben. Die Nachricht habe ich gelöscht.\n\n${out ? `**Der Timeout hat nicht geklappt:** ${out}` : `Timeout bis <t:${Math.floor((now + hours * 3600000) / 1000)}:f>.`}\nSoll ich das Konto bannen?`, fields: [{ name: 'Warum', value: why }, { name: 'Wo', value: [...new Set(same.map(x => x.ch))].map(x => `<#${x}>`).join(', ') }, { name: 'Nachricht', value: '```' + (c.text.replaceAll('`', "'") || '(nur Bilder oder Dateien)') + '```' }] }],
		components: [row(btn('sc:ban:' + k, 'Bannen', 4), btn('sc:frei:' + k, 'Nicht bannen', 3))], allowed_mentions: { parse: [] },
	};
	try { await dm(owner(), ask); } catch (e) { // private Nachrichten sind aus: dann ins Protokoll, das nur das Team sieht
		fail('Nachricht an den Besitzer')(e);
		if (V().ch.log) await api('POST', `/channels/${V().ch.log}/messages`, { ...ask, content: `<@${owner()}>`, allowed_mentions: { users: [owner()] } }).catch(fail('Schutz'));
	}
	return true;
}
async function decide(d, what, k) {
	const u = d.member?.user || d.user, no = t => answer(d, 4, { content: t, flags: 64 });
	if (u.id !== owner()) return no('Das darf nur der Server-Besitzer.');
	const c = V().cases[k];
	if (!c) return no('Das ist schon erledigt.');
	delete V().cases[k]; flush(); // ein zweiter Klick macht nichts mehr
	await answer(d, 6);
	const ban = what === 'ban';
	try {
		if (ban) await api('PUT', `/guilds/${D().guild}/bans/${c.user}`, {});
		else await api('PATCH', `/guilds/${D().guild}/members/${c.user}`, { communication_disabled_until: null }).catch(e => { if (e.status !== 404) throw e; }); // nicht mehr auf dem Server
	} catch (e) { V().cases[k] = c; flush(); throw e; }
	note('schutz', `Discord: ${c.name} ${ban ? 'gebannt' : 'nicht gebannt, Timeout aufgehoben'}`);
	return original(d, { content: '', embeds: [{ title: ban ? 'Gebannt' : 'Nicht gebannt', color: ban ? RED : GREEN, description: `<@${c.user}> (${esc(c.name)}) ${ban ? 'ist jetzt gebannt.' : 'darf wieder schreiben, der Timeout ist weg.'}`, fields: [{ name: 'Warum gemeldet', value: c.why }] }], components: [] });
}

// ------------------------------------------------------------ Takt und Knöpfe
export async function interact(d, w, a, b) { await (w === 'sc' ? decide(d, a, b) : lfg(d, a, b)); }
export async function tick() {
	for (const [ch, v] of Object.entries(V().voice)) if (Date.now() - v.at > 30000) await tidy(ch);
	for (const [id, x] of Object.entries(V().lfg)) if (Date.now() - x.at > SUCHE) await api('PATCH', `/channels/${x.ch}/messages/${x.msg}`, await close(id)).catch(e => { if (e.status !== 404) fail('Mitspieler-Suche')(e); });
}
