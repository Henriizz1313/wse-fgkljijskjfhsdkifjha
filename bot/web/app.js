'use strict';
const $ = s => document.querySelector(s);
/** Baut ein Element; Texte landen nie als HTML auf der Seite. */
function h(tag, p, ...kids) {
	const [t, ...cl] = tag.split('.'), e = document.createElement(t);
	if (cl.length) e.className = cl.join(' ');
	for (const [k, v] of Object.entries(p || {})) if (k.startsWith('on')) e.addEventListener(k.slice(2), v); else if (k in e && k !== 'list') e[k] = v; else e.setAttribute(k, v);
	e.append(...kids.flat(9).filter(x => x != null && x !== false));
	return e;
}
let S = null, live = [], toastT;
function toast(t, bad) {
	const e = $('#toast');
	e.textContent = t; e.className = 'on' + (bad ? ' bad' : '');
	clearTimeout(toastT); toastT = setTimeout(() => e.className = '', bad ? 6000 : 2200);
}
async function post(url, o) {
	let r;
	try { r = await fetch(url, { method: 'POST', headers: { 'X-Bot': '1', 'Content-Type': 'application/json' }, body: JSON.stringify(o) }); } catch { throw Error('Der Bot ist aus. Starte ihn mit Henriizz-Bot-starten.'); }
	const j = await r.json().catch(() => ({}));
	if (!r.ok) throw Error(j.error || 'Das hat nicht geklappt');
	return j;
}
/** Befehl an den Bot. Danach Seite neu zeichnen, außer keep ist gesetzt. */
async function act(o, ok, keep) {
	try { const j = await post('/api/do', o); if (ok) toast(ok); await pull(); if (!keep) draw(); return j; } catch (e) { toast(e.message, true); }
}
const get = p => p.split('.').reduce((o, k) => o[k], S.set);
async function set(p, v) {
	const a = p.split('.'), k = a.pop();
	a.reduce((o, x) => o[x], S.set)[k] = v;
	try { await post('/api/set', { path: p, value: v }); toast('Gespeichert'); return true; } catch (e) { toast(e.message, true); }
}
const on = f => { live.push(f); f(); };
async function pull() {
	try { const r = await fetch('/api/state'); S = await r.json(); S.off = false; } catch { if (S) S.off = true; }
	if (S) { pills(); live.forEach(f => f()); }
}

// ---- Bausteine
const button = (t, f, cl = '') => h('button' + cl, { type: 'button', onclick: async e => { const b = e.currentTarget; b.disabled = true; try { await f(); } finally { b.disabled = false; } } }, t);
const card = (t, ...k) => h('section.card', null, t && h('h2', null, t), ...k);
const label = (t, e) => h('label.f', null, h('span', null, t), e);
const sw = (t, p, f) => h('label.sw', null, h('input', { type: 'checkbox', checked: get(p), onchange: e => { set(p, e.target.checked); f?.(); } }), t);
const text = (t, p, ph = '') => label(t, h('input', { value: get(p), placeholder: ph, onchange: e => set(p, e.target.value) }));
const area = (t, p) => label(t, h('textarea', { value: get(p), onchange: e => set(p, e.target.value) }));
const num = (p, min = 0, max = 99999, step = 1) => h('input', { type: 'number', min, max, step, value: get(p), onchange: e => { const v = Math.min(max, Math.max(min, +e.target.value || 0)); e.target.value = v; set(p, v); } });
const choose = (opts, v, f, name) => h('select', { onchange: e => f(e.target.value), ariaLabel: name || '' }, Object.entries(opts).map(([k, t]) => h('option', { value: k, selected: k === v }, t)));
const ACTS = { delete: 'Nachricht löschen', timeout: 'Timeout', ban: 'Bannen' }, ROLES = { alle: 'Alle', sub: 'Subs und VIPs', vip: 'VIPs', mod: 'Nur Mods' };
const time = ms => { const s = Math.ceil(ms / 1000); return Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0'); };
const clock = t => new Date(t).toLocaleTimeString('de', { hour: '2-digit', minute: '2-digit' });
const fillIn = (box, f) => { let old = ''; on(() => { const k = JSON.stringify(f(true)); if (k === old) return; old = k; box.replaceChildren(...[f()].flat(9).filter(Boolean)); }); return box; };
const head = (t, l) => [h('h1', null, t), h('p.lead', null, l)];
const go = (t, to) => h('a.btn.main', { href: '#' + to }, t);

function pills() {
	const t = S.twitch, d = S.discord, l = [
		['Twitch', t.irc === 'an', t.irc === 'an' ? t.channel : t.irc === 'aus' ? 'aus' : t.irc, t.irc !== 'aus'],
		['Discord', d.state === 'an', d.state === 'an' ? 'an' : d.state, d.state !== 'aus'],
		['Minecraft', S.game.on, S.game.on ? S.game.name : 'aus'],
	];
	$('#pills').replaceChildren(...(S.off ? [h('span.pill.warte', null, 'Der Bot ist aus')] : l.map(([n, ok, x, w]) => h('span.pill' + (ok ? '.an' : w ? '.warte' : ''), null, `${n}: ${x}`))));
}

// ---- Seiten
const KINDS = { fehler: 'bad', schutz: 'warn', key: 'good', sub: 'good' };
const chatBox = () => {
	const box = h('div.chat', { tabIndex: 0, ariaLabel: 'Twitch-Chat' });
	let last = -1;
	on(() => {
		const id = S.chat.at(-1)?.id ?? 0;
		if (id === last) return;
		const end = last < 0 || box.scrollHeight - box.scrollTop - box.clientHeight < 40;
		last = id;
		box.replaceChildren(...(S.chat.length ? S.chat.map(m => h('div' + (m.bad ? '.weg' : ''), { title: m.bad || '' }, m.own ? h('span.tag', null, 'Du') : m.mod ? h('span.tag', null, 'Mod') : m.vip ? h('span.tag', null, 'VIP') : m.sub && h('span.tag', null, 'Sub'), h('b', { style: m.me ? 'color:var(--pink)' : '' }, m.name), m.text)) : [h('p.soft', null, 'Hier steht gleich dein Twitch-Chat.')]));
		if (end) requestAnimationFrame(() => box.scrollTop = box.scrollHeight);
	});
	return box;
};
const sayBox = () => {
	const i = h('input', { placeholder: 'Nachricht vom Bot in den Chat', maxLength: 450 });
	return h('form.row', { style: 'margin-top:10px', onsubmit: e => { e.preventDefault(); if (i.value.trim()) act({ act: 'say', text: i.value }, 'Geschickt', true).then(j => { if (j) i.value = ''; }); } }, h('div.grow', null, i), h('button', null, 'Senden'));
};
const ready = () => S.twitch.main && S.discord.ready;

const PAGES = {
	start: ['Übersicht', () => [
		...head('Übersicht', 'Was gerade auf Twitch, Discord und in Minecraft passiert.'),
		!ready() && card('Noch nicht ganz fertig', h('p', null, 'Verbinde zuerst Twitch und Discord. Die Website führt dich Schritt für Schritt durch.'), go('Zur Einrichtung', 'setup')),
		h('div.two', null, card('Twitch-Chat', chatBox(), sayBox()), card('Was der Bot gemacht hat', fillIn(h('div.log.scroll'), () => S.log.slice().reverse().map(l => h('div', null, h('time', null, clock(l.at)), h('span.' + (KINDS[l.kind] || 'x'), null, l.text)))))),
	]],
	schutz: ['Chat-Schutz', () => {
		const g = S.set.guard, list = h('div');
		const words = () => { set('guard.words', g.words); show(); };
		const show = () => list.replaceChildren(...(g.words.length ? g.words.map((w, i) => h('div.line', null, h('b.grow', null, w.text), h('span.soft.small', null, w.whole ? 'ganzes Wort' : 'auch mitten drin'), choose(ACTS, w.act, v => { w.act = v; words(); }, 'Strafe'), w.act === 'timeout' && h('input', { type: 'number', min: 1, value: w.secs, title: 'Sekunden', onchange: e => { w.secs = +e.target.value || 60; words(); } }), button('Löschen', () => { g.words.splice(i, 1); words(); }, '.mini'))) : [h('p.soft', null, 'Noch keine Wörter.')]));
		show();
		const nw = h('input', { placeholder: 'Wort oder Satz' }), whole = h('input', { type: 'checkbox', checked: true });
		let na = 'delete';
		const rule = (k, t, lim) => h('div.line', null, h('div.grow', null, sw(t, `guard.${k}.on`)), lim && [h('span.soft.small', null, lim[0]), num(`guard.${k}.max`, lim[1], lim[2])], choose(ACTS, g[k].act, v => { set(`guard.${k}.act`, v).then(draw); }, 'Strafe'), g[k].act === 'timeout' && [num(`guard.${k}.secs`, 1, 1209600), h('span.soft.small', null, 's')]);
		const name = h('input', { placeholder: 'Twitch-Name' }), secs = h('input', { type: 'number', value: 600, min: 1, title: 'Sekunden' });
		const pt = h('input', { placeholder: 'Nachricht zum Ausprobieren' }), pr = h('span.soft');
		return [
			...head('Chat-Schutz', 'Der Bot liest jede Nachricht und löscht, sperrt oder bannt von selbst. Mods und du selbst sind immer ausgenommen.'),
			card(null, h('div.row', null, sw('Chat-Schutz an', 'guard.on'), sw('Bot schreibt, warum', 'guard.tell'))),
			card('Verbotene Wörter', list, h('form.row', { style: 'margin-top:14px', onsubmit: e => { e.preventDefault(); const v = nw.value.trim(); if (!v) return; g.words.push({ text: v, whole: whole.checked, act: na, secs: 600 }); nw.value = ''; words(); } }, h('div.grow', null, nw), choose(ACTS, na, v => na = v, 'Strafe'), h('label.sw', null, whole, 'nur ganzes Wort'), h('button.main', null, 'Hinzufügen')),
				h('p.soft.small', { style: 'margin:10px 0 0' }, 'Erkennt auch Tricks wie H4LLO statt HALLO.')),
			card('Weitere Regeln', rule('links', 'Links verbieten'), rule('caps', 'Nur Großbuchstaben', ['ab %', 50, 100]), rule('repeat', 'Immer dieselbe Nachricht', ['ab Mal', 2, 20]), rule('emotes', 'Zu viele Emotes', ['mehr als', 1, 100]), rule('long', 'Zu lange Nachrichten', ['Zeichen', 50, 500]),
				h('div.line', null, h('div.grow', null, sw('Wer mehrmals auffällt, wird gebannt', 'guard.strikes.on')), h('span.soft.small', null, 'ab Mal'), num('guard.strikes.max', 2, 50)),
				label('Erlaubte Links, mit Komma getrennt', h('input', { value: g.links.allow.join(', '), onchange: e => set('guard.links.allow', e.target.value.split(',').map(x => x.trim().toLowerCase().replace(/^https?:\/\/(www\.)?|\/.*$/g, '')).filter(Boolean)) })),
				h('div.row', null, h('span.soft', null, 'Diese Regeln gelten nicht für:'), sw('VIPs', 'guard.vip'), sw('Subs', 'guard.sub'))),
			h('div.two', null,
				card('Von Hand', h('div.row', null, h('div.grow', null, name), secs, h('span.soft.small', null, 's')), h('div.row', null, ...[['Timeout', 'timeout'], ['Bannen', 'ban'], ['Entbannen', 'frei']].map(([t, a]) => button(t, () => act({ act: 'hand', name: name.value, secs: secs.value, how: a }, 'Erledigt', true), '.mini')))),
				card('Ausprobieren', h('form.row', { onsubmit: async e => { e.preventDefault(); const j = await act({ act: 'probe', text: pt.value }, '', true); if (j) { pr.textContent = j.result ? `${ACTS[j.result.act]} (${j.result.why})` : 'Erlaubt'; pr.className = j.result ? 'bad' : 'good'; } } }, h('div.grow', null, pt), h('button', null, 'Prüfen')), h('div.row', null, pr))),
		];
	}],
	befehle: ['Befehle', () => {
		const l = S.set.commands, save = r => set('commands', l).then(() => r && draw());
		return [
			...head('Befehle', 'Schreibt jemand so ein Wort in den Chat, antwortet der Bot.'),
			card(null, l.map((c, i) => h('div.line', null,
				h('input', { value: c.name, style: 'width:140px', ariaLabel: 'Befehl', onchange: e => { c.name = e.target.value.trim(); save(); } }),
				h('input.grow', { value: c.text, style: 'flex:1;width:auto', ariaLabel: 'Antwort', onchange: e => { c.text = e.target.value; save(); } }),
				choose(ROLES, c.role, v => { c.role = v; save(); }, 'Wer darf'), h('input', { type: 'number', min: 0, value: c.cd, title: 'Pause in Sekunden', onchange: e => { c.cd = +e.target.value; save(); } }), h('span.soft.small', null, 's Pause'), button('Löschen', () => { l.splice(i, 1); return save(true); }, '.mini'))),
				h('div.row', { style: 'margin-top:12px' }, button('+ Neuer Befehl', () => { l.push({ name: '!neu', text: 'Hallo {user}!', cd: 10, role: 'alle' }); return save(true); }, '.main')),
				h('p.soft.small', { style: 'margin:12px 0 0' }, '{user} wird zum Namen, {discord} zur Einladung auf deinen Discord. !link gehört dem Bot und !mc der Mod.')),
		];
	}],
	nachrichten: ['Nachrichten', () => {
		const l = S.set.timers, save = r => set('timers', l).then(() => r && draw());
		const ev = (k, t, hint) => h('div', { style: 'margin-bottom:14px' }, sw(t, `events.${k}.on`), h('input', { style: 'margin-top:8px', value: get(`events.${k}.text`), ariaLabel: t, onchange: e => set(`events.${k}.text`, e.target.value) }), hint && h('div.soft.small', null, hint));
		return [
			...head('Nachrichten', 'Was der Bot von selbst in den Chat schreibt.'),
			card('Wenn etwas passiert', ev('sub', 'Jemand macht einen Sub'), ev('gift', 'Jemand verschenkt einen Sub', '{an} ist der Beschenkte'), ev('raid', 'Raid', '{zahl} ist die Anzahl der Leute'), ev('linked', 'Jemand hat sich mit Discord verbunden')),
			card('Immer wieder', l.map((t, i) => h('div.line', null,
				h('label.sw', null, h('input', { type: 'checkbox', checked: t.on, ariaLabel: 'An', onchange: e => { t.on = e.target.checked; save(); } })),
				h('input', { style: 'flex:1;width:auto;min-width:180px', value: t.text, ariaLabel: 'Nachricht', onchange: e => { t.text = e.target.value; save(); } }),
				h('span.soft.small', null, 'alle'), h('input', { type: 'number', min: 1, value: t.min, onchange: e => { t.min = +e.target.value || 15; save(); } }), h('span.soft.small', null, 'Min., wenn'), h('input', { type: 'number', min: 0, value: t.lines, onchange: e => { t.lines = +e.target.value || 0; save(); } }), h('span.soft.small', null, 'Nachrichten kamen'), button('Löschen', () => { l.splice(i, 1); return save(true); }, '.mini'))),
				h('div.row', { style: 'margin-top:12px' }, button('+ Neue Nachricht', () => { l.push({ text: 'Folgt mir, wenn es euch gefällt!', min: 15, lines: 5, on: true }); return save(true); }, '.main'))),
		];
	}],
	giveaway: ['Giveaways', () => {
		const names = (t, p) => label(t, h('input', { value: get(p).join(', '), onchange: e => set(p, e.target.value.split(',').map(x => x.trim().replace(/^@/, '')).filter(Boolean)) }));
		return [
			...head('Giveaways', 'Zuschauer machen mit einem Wort im Twitch-Chat mit. Giveaways mit /pay startest du unter Minecraft.'),
			card(null, fillIn(h('div'), k => { const g = S.ga; if (k) return [g.on, g.paused, Math.ceil(g.left / 1000), g.list.length, g.winner]; return [
				h('div.big', null, g.on ? `${g.list.length} machen mit` : g.winner ? 'Gewonnen hat ' + g.winner : 'Gerade läuft nichts'),
				h('p.soft', null, g.on ? g.paused ? `Pausiert bei ${time(g.left)}` : g.left ? 'Noch ' + time(g.left) : `Wird ausgelost, sobald ${S.set.giveaway.min} dabei sind` : g.winner ? `${g.list.length} haben mitgemacht` : 'Stell es unten ein und starte.'),
				h('div.row', null, !g.on && button('Starten', () => act({ act: 'gaStart' }, 'Läuft!', true), '.main'), g.on && button('Jetzt auslosen', () => act({ act: 'gaDraw' }, '', true), '.main'), g.on && (g.left || g.paused) && button(g.paused ? 'Weiter' : 'Pause', () => act({ act: 'gaPause' }, '', true)), g.on && button('Abbrechen', () => act({ act: 'gaStop' }, 'Abgebrochen', true)), !g.on && g.winner && button('Noch mal auslosen', () => act({ act: 'gaDraw' }, '', true))),
			]; })),
			h('div.two', null,
				card('Einstellungen', text('Was gibt es zu gewinnen?', 'giveaway.prize', 'z. B. 1 Elytra'), text('Wort zum Mitmachen', 'giveaway.word'), h('div.row', null, label('Zeit in Sekunden (0 = ohne Timer)', num('giveaway.secs', 0, 86400)), label('So viele müssen mitmachen', num('giveaway.min', 1, 10000))), h('div.row', null, sw('Nur für Subs', 'giveaway.subOnly')), h('div', { style: 'height:12px' }), names('Gesperrte Zuschauer, mit Komma getrennt', 'giveaway.banned')),
				card('Glück', h('p.soft.small', null, '2 heißt doppelte Chance. Die beste Rolle zählt.'), ...[['follower', 'Follower'], ['sub', 'Subs'], ['vip', 'VIPs'], ['mod', 'Mods']].map(([k, t]) => h('div.line', null, h('span.grow', null, t), num('giveaway.luck.' + k, 0, 100, 0.5))), h('div.line', null, h('span.grow', null, 'Halbes Glück für die letzten Gewinner'), num('giveaway.recent', 0, 20)))),
			card('Wer macht mit?', fillIn(h('div.scroll'), () => S.ga.list.length ? h('table', null, S.ga.list.map(e => h('tr', null, h('td', null, e.name), h('td.soft', null, [e.mod && 'Mod', e.vip && 'VIP', e.sub && 'Sub', e.follower && 'Follower'].filter(Boolean).join(', ')), h('td', null, e.w + 'x')))) : h('p.soft', null, 'Noch keiner.'))),
		];
	}],
	umfrage: ['Umfrage', () => {
		const q = h('input', { placeholder: 'z. B. Welche Map?' }), o = h('textarea', { placeholder: 'Eine Antwort pro Zeile' }), s = h('input', { type: 'number', value: 60, min: 10, max: 3600 });
		return [
			...head('Umfrage', 'Zuschauer stimmen ab, indem sie die Zahl in den Chat schreiben.'),
			card(null, fillIn(h('div'), k => { const p = S.poll; if (k) return [p, Math.ceil(p.left / 1000)]; const all = p.count.reduce((a, b) => a + b, 0); return p.opts.length ? [h('div.big', null, p.ask), h('p.soft', null, p.on ? 'Noch ' + time(p.left) : 'Vorbei'), ...p.opts.map((x, i) => h('div', { style: 'margin-bottom:12px' }, h('div.row', null, h('span.grow', null, `${i + 1}. ${x}`), h('b', null, p.count[i])), h('div.bar', null, h('i', { style: `width:${all ? p.count[i] * 100 / all : 0}%` })))), p.on && button('Beenden', () => act({ act: 'pollStop' }, '', true))] : h('p.soft', { style: 'margin:0' }, 'Gerade läuft keine Umfrage.'); })),
			card('Neue Umfrage', label('Frage', q), label('Antworten (2 bis 8)', o), label('Dauer in Sekunden', s), button('Starten', () => act({ act: 'pollStart', ask: q.value, opts: o.value.split('\n'), secs: s.value }, 'Läuft!', true), '.main')),
		];
	}],
	discord: ['Discord', () => {
		const d = S.discord;
		if (!d.hasToken || !d.guild) return [...head('Discord', 'Rollen, private Nachrichten und der Kanal mod.'), card('Noch nicht verbunden', h('p', null, 'Richte zuerst den Discord-Bot ein und lade ihn auf deinen Server ein.'), go('Zur Einrichtung', 'setup'))];
		return [
			...head('Discord', 'Wer auf Twitch Sub ist, bekommt automatisch die Rollen, den Key, die Mod und die Anleitung.'),
			card('Dein Server', fillIn(h('div'), () => { const d = S.discord; return [
				h('p', null, d.guilds.find(g => g.id === d.guild)?.name || 'Server gerade nicht erreichbar', ' ', h('span.' + (d.ready ? 'good' : 'warn'), null, d.ready ? 'Rollen und Kanäle sind da' : 'Noch nicht fertig')),
				...d.warn.map(w => h('p.warn', null, w)),
				h('div.row', null, button('Rollen und Kanäle prüfen', () => act({ act: 'setup' }, 'Alles geprüft', true)), d.open && button('Kanal mod privat machen', () => act({ act: 'makePrivate' }, 'Ist jetzt privat', true), '.main')),
			]; })),
			h('div.two', null,
				card('Namen', text('Rolle für Subs', 'discord.roles.sub'), text('Rolle für Mod-Besitzer', 'discord.roles.mod'), text('Kanal mit allen Keys (nur für dich und Admins)', 'discord.channels.mod'), text('Kanal, in dem Subs die Mod holen', 'discord.channels.get'), h('p.soft.small', null, 'Nach dem Ändern auf „Rollen und Kanäle prüfen“ drücken. Für Kanäle gilt der Name nur beim Anlegen.'), sw('Rollen wegnehmen, wenn der Sub endet', 'discord.take')),
				card('Texte', area('Private Nachricht an neue Subs', 'discord.hello'), area('Text im Kanal für Subs', 'discord.get'))),
			card('Verbundene Leute', fillIn(h('div.scroll'), () => S.people.length ? h('table', null, h('tr', null, ...['Discord', 'Twitch', 'Sub', 'Minecraft', 'Launcher', ''].map(x => h('th', null, x))), S.people.map(p => h('tr', null, h('td', null, p.name), h('td', null, p.twitch || '–'), h('td.' + (p.sub ? 'good' : 'soft'), null, p.sub ? 'ja' : 'nein'), h('td', null, p.ign || '–'), h('td.soft', null, p.answers?.launcher || '–'), h('td', null, p.sub && button('Noch mal schicken', () => act({ act: 'resend', id: p.id }, 'Geschickt', true), '.mini'))))) : h('p.soft', null, 'Noch keiner. Subs drücken im Kanal mod-holen auf den Knopf.'))),
		];
	}],
	keys: ['Keys', () => {
		const n = h('input', { placeholder: 'Minecraft-Name' }), f = h('input', { placeholder: 'Name suchen' }), box = h('div');
		let old = '';
		const list = () => {
			const l = S.keys.filter(k => k.name.toLowerCase().includes(f.value.trim().toLowerCase())), id = JSON.stringify(l);
			if (id === old) return;
			old = id;
			box.replaceChildren(l.length ? h('table', null, h('tr', null, ...['Minecraft', 'Key', 'Seit', ''].map(x => h('th', null, x))), l.map(k => h('tr', null, h('td', null, h('b', null, k.name), k.locked && h('div.bad.small', null, 'gesperrt')), h('td', null, h('div.key', { tabIndex: 0, title: 'Klicken zum Kopieren', onclick: () => navigator.clipboard.writeText(k.key).then(() => toast('Key kopiert')) }, k.key)), h('td.soft', null, k.date.split('-').reverse().join('.')), h('td', null, button(k.locked ? 'Entsperren' : 'Sperren', () => act({ act: 'lock', name: k.name, on: !k.locked }, k.locked ? 'Entsperrt' : 'Gesperrt', true), '.mini'))))) : h('p.soft', null, 'Keiner gefunden.'));
		};
		f.oninput = list; on(list);
		return [
			...head('Keys', 'Alle Spieler, die die Mod haben. Keys sind verschwommen, damit man sie im Stream nicht lesen kann.'),
			card('Key von Hand erstellen', h('form.row', { onsubmit: e => { e.preventDefault(); act({ act: 'keyNew', name: n.value }, 'Key erstellt', true).then(j => { if (j) n.value = ''; }); } }, h('div.grow', null, n), h('button.main', null, 'Key erstellen'))),
			card(`${S.keys.length} Spieler`, f, h('div', { style: 'height:10px' }), box, h('p.soft.small', { style: 'margin:12px 0 0' }, 'Sperren wirkt nach höchstens etwa 10 Minuten.')),
		];
	}],
	minecraft: ['Minecraft', () => {
		const block = (k, t, what, c) => card(t, fillIn(h('div'), q => { const s = S.game[k]; if (q) return [S.game.on, s && { ...s, left: Math.ceil(s.left / 1000) }]; if (!S.game.on) return h('p.soft', { style: 'margin:0' }, 'Minecraft ist nicht verbunden.'); return [
			h('div.big', null, s.on ? s.paused ? 'Pausiert' : 'Läuft' : 'Aus'),
			h('p.soft', null, what(s)),
			!s.module && h('p.warn', null, 'Das Modul ist in der Mod ausgeschaltet.'),
			h('div.row', null, !s.on && button('Starten', () => act({ act: 'game', cmd: c + '_start' }, 'Geschickt', true), '.main'), s.on && button(s.paused ? 'Weiter' : 'Pause', () => act({ act: 'game', cmd: c + '_pause' }, '', true)), s.on && c === 'ga' && !s.left && button('Jetzt auslosen', () => act({ act: 'game', cmd: 'ga_draw' }, '', true)), s.on && button('Abbrechen', () => act({ act: 'game', cmd: c + '_stop' }, '', true))),
		]; }));
		return [
			...head('Minecraft', 'Die Mod ab Version 3.18.0 verbindet sich von selbst, wenn Minecraft auf diesem PC läuft.'),
			h('div.two', null,
				block('giveaway', 'Giveaway im Spiel', s => `${s.item || 'Noch kein Preis in der Mod ausgewählt'}${s.on ? ` · ${s.count} machen mit${s.left ? ' · noch ' + time(s.left) : ''}` : ''}`, 'ga'),
				block('auction', 'Auktion im Spiel', s => `${s.item || 'Noch kein Item in der Mod ausgewählt'}${s.on ? ` · noch ${time(s.left)}` : ''}${s.leader ? ' · ' + s.leader : ''}`, 'au')),
			card('In den Twitch-Chat schreiben', h('div.row', null, sw('Wenn es losgeht', 'game.start'), sw('Wer gewonnen hat', 'game.winner'))),
		];
	}],
	setup: ['Einrichtung', () => {
		const t = S.twitch, d = S.discord;
		const step = (n, ok, title, ...k) => h('section.card', null, h('div.stephead', null, h('span.num' + (ok ? '.ok' : ''), null, ok ? '✓' : n), h('h2', null, title)), ...k);
		const ext = (u, x) => h('a', { href: u, target: '_blank', rel: 'noreferrer' }, x);
		const how = (...l) => h('ol.how', null, l.map(x => h('li', null, ...[x].flat())));
		const paste = (ph, f, secret) => { const i = h('input', { placeholder: ph, type: secret ? 'password' : 'text', autocomplete: 'off', spellcheck: false }); return h('form.row', { onsubmit: e => { e.preventDefault(); f(i.value).then(j => { if (j) i.value = ''; }); } }, h('div.grow', null, i), h('button.main', null, 'Speichern')); };
		const konto = (who, a) => a ? h('div.row', null, h('span.' + (a.dead ? 'bad' : 'good'), null, a.dead ? `${a.login}: bitte neu anmelden` : 'Angemeldet: ' + a.login), a.dead && button('Neu anmelden', () => act({ act: 'login', who }), '.main'), button('Abmelden', () => act({ act: 'logout', who }), '.mini')) : S.twitch.login[who] && !S.twitch.login[who].error ? h('div', null, h('p', null, 'Öffne die Seite und prüfe, dass dort dieselbe Zahl steht:'), h('div.row', null, h('span.code', null, S.twitch.login[who].code), h('a.btn.main', { href: S.twitch.login[who].url, target: '_blank', rel: 'noreferrer' }, 'Twitch öffnen'), h('button', { type: 'button', onclick: () => navigator.clipboard.writeText(S.twitch.login[who].url).then(() => toast('Link kopiert')) }, 'Link kopieren'))) : h('div', null, S.twitch.login[who]?.error && h('p.bad', null, S.twitch.login[who].error), button('Anmelden', () => act({ act: 'login', who }), '.main'));
		let was = JSON.stringify([t.main, t.bot, Object.keys(t.login), d.state, d.guilds, d.ready]);
		live.push(() => { const k = JSON.stringify([S.twitch.main, S.twitch.bot, Object.keys(S.twitch.login), S.discord.state, S.discord.guilds, S.discord.ready]); if (k !== was && !document.activeElement?.value) { was = k; draw(); } });
		return [
			...head('Einrichtung', 'Das machst du nur einmal. Mach es nicht im Stream, hier tippst du geheime Sachen ein. Alles bleibt auf deinem PC.'),
			step(1, t.clientId, 'Bot bei Twitch eintragen', how(['Öffne ', ext('https://dev.twitch.tv/console/apps/create', 'dev.twitch.tv'), ' und melde dich an. Twitch verlangt dafür die Zwei-Faktor-Anmeldung.'], 'Name: Henriizz-Bot. OAuth-Redirect-URL: http://localhost. Kategorie: Chat Bot.', 'Client-Typ: Öffentlich (Public). Das ist wichtig.', 'Drück auf Erstellen, dann auf Verwalten, und kopier die Client-ID hierher.'), t.clientId && h('p.soft', null, 'Gespeichert: ' + t.clientId), paste('Client-ID', v => act({ act: 'clientId', value: v }, 'Gespeichert'))),
			step(2, t.main && !t.main.dead, 'Mit deinem Twitch-Kanal verbinden', h('p.soft', null, 'Melde dich mit deinem eigenen Konto an. Nur so sieht der Bot, wer Sub ist.'), t.clientId ? konto('main', t.main) : h('p.warn', null, 'Mach zuerst Schritt 1.'), t.subsNote && h('p.warn', { style: 'margin-top:12px' }, t.subsNote), t.subs >= 0 && h('p.good', { style: 'margin-top:12px' }, t.subs + ' Subs gefunden')),
			step(3, t.bot && !t.bot.dead, 'Eigenes Twitch-Konto für den Bot (freiwillig)', h('p.soft', null, 'Ohne eigenes Konto schreibt der Bot unter deinem Namen. Für ein eigenes:'), how('Erstell auf Twitch ein zweites Konto, zum Beispiel HenriizzBot. Bindestriche erlaubt Twitch in Namen nicht.', 'Drück hier auf Anmelden und öffne den Link in einem privaten Fenster, in dem du als Bot angemeldet bist.', 'Schreib in deinen Chat: /mod HenriizzBot'), t.clientId && konto('bot', t.bot)),
			step(4, d.state === 'an', 'Discord-Bot erstellen', how(['Öffne ', ext('https://discord.com/developers/applications', 'discord.com/developers'), ' und drück auf New Application. Name: Henriizz-Bot.'], 'Geh links auf Bot und drück auf Reset Token.', 'Kopier den Token hierher. Zeig ihn niemandem.'), d.note && h('p.bad', null, d.note), d.state === 'an' && h('p.good', null, 'Verbunden als ' + d.name), paste(d.hasToken ? 'Neuer Token (alter ist gespeichert)' : 'Bot-Token', v => act({ act: 'discordToken', value: v }, 'Verbunden'), true)),
			step(5, d.guild, 'Auf deinen Discord einladen', d.inviteUrl ? [h('p.soft', null, 'Wähl deinen Server aus und drück auf Autorisieren. Rollen und Kanäle legt der Bot dann selbst an.'), h('a.btn.main', { href: d.inviteUrl, target: '_blank', rel: 'noreferrer' }, 'Auf Discord hinzufügen')] : h('p.warn', null, 'Mach zuerst Schritt 4.'), d.guilds.length > 1 && h('div.row', { style: 'margin-top:12px' }, h('span.soft', null, 'Server:'), choose({ '': 'Bitte wählen', ...Object.fromEntries(d.guilds.map(g => [g.id, g.name])) }, d.guild, v => v && act({ act: 'guild', id: v }, 'Gespeichert'))), ...d.warn.map(w => h('p.warn', { style: 'margin-top:12px' }, w))),
			step(6, d.ready && t.irc === 'an', 'Ausprobieren', h('p', null, 'Geh auf deinem Discord in den Kanal mod-holen und drück auf „Mod holen“. Schreib die Zahl in deinen Twitch-Chat. Als Streamer zählst du als Sub und bekommst alles wie ein Zuschauer.')),
			!t.main && card('Nur mitlesen', h('p.soft', null, 'Ohne Anmeldung kann der Bot deinen Chat lesen, aber nicht schreiben oder bannen.'), paste(t.typed || 'Dein Twitch-Name', v => act({ act: 'channel', value: v }, 'Gespeichert'))),
		];
	}],
};

function draw() {
	const id = location.hash.slice(1), k = Object.hasOwn(PAGES, id) ? id : 'start', y = scrollY;
	live = [];
	$('#nav').replaceChildren(...Object.entries(PAGES).map(([p, [t]]) => h('a' + (p === k ? '.on' : ''), { href: '#' + p }, t)));
	$('#main').replaceChildren(...PAGES[k][1]().flat(9).filter(Boolean));
	document.title = PAGES[k][0] + ' · Henriizz-Bot';
	scrollTo(0, y);
}
addEventListener('hashchange', () => { draw(); scrollTo(0, 0); });
(async function loop() {
	await pull();
	if (S && !$('#nav').children.length) { if (!location.hash && !S.twitch.clientId && !S.discord.hasToken) location.replace('#setup'); draw(); }
	setTimeout(loop, 1000);
})();
