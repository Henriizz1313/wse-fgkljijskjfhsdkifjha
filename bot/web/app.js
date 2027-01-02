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
	e.textContent = t; e.className = 'glass on' + (bad ? ' bad' : '');
	clearTimeout(toastT); toastT = setTimeout(() => e.className = 'glass', bad ? 6000 : 2200);
}
/** Kopieren, auch wenn der Browser die Zwischenablage nicht freigibt. */
async function copy(t, ok) {
	try { await navigator.clipboard.writeText(t); } catch {
		const e = h('textarea', { value: t, style: 'position:fixed;opacity:0' });
		document.body.append(e); e.select();
		const done = document.execCommand('copy'); e.remove();
		if (!done) return toast('Kopieren geht hier nicht. Markier es und drück Strg + C.', true);
	}
	toast(ok);
}
async function post(url, o) {
	let r;
	try { r = await fetch(url, { method: 'POST', headers: { 'X-Bot': '1', 'Content-Type': 'application/json' }, body: JSON.stringify(o) }); } catch { throw Error('Der Bot ist aus. Starte ihn mit Henriizz-Bot-starten.'); }
	const j = await r.json().catch(() => ({}));
	if (r.status === 401) pull();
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
	try {
		const r = await fetch('/api/state'), j = await r.json();
		if (r.status === 401) { S = null; return gate(j); }
		const neu = !S || S.me.role !== j.me.role;
		S = j; S.off = false;
		if (neu) enter();
	} catch { if (S) S.off = true; }
	if (S) { pills(); live.forEach(f => f()); }
}

// ---- Bausteine
const button = (t, f, cl = '') => h('button' + cl, { type: 'button', onclick: async e => { const b = e.currentTarget; b.disabled = true; try { await f(); } finally { b.disabled = false; } } }, t);
const ext = (u, x) => h('a', { href: u, target: '_blank', rel: 'noreferrer' }, x);
const how = (...l) => h('ol.how', null, l.map(x => h('li', null, ...[x].flat())));
const card = (t, ...k) => h('section.glass.card', null, t && h('h2', null, t), ...k);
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
/** Hinweis, wenn für eine Funktion noch eine Erlaubnis von Twitch fehlt. */
const permit = (k, done) => { const ok = () => S.twitch.main?.[k] && !S.twitch.main.dead; return S.me.role === 'owner' && !ok() && h('div', { style: 'margin-bottom:14px' }, h('p.bad', null, 'Dafür fehlt noch eine Erlaubnis. Melde dein eigenes Twitch-Konto einmal neu an.'), fillIn(h('div'), () => { const l = S.twitch.login.main; return ok() ? h('p.good', null, done) : l && !l.error ? h('div.row', null, h('span.code', null, l.code), h('a.btn.main', { href: l.url, target: '_blank', rel: 'noreferrer' }, 'Twitch öffnen')) : h('div', null, l?.error && h('p.bad', null, l.error), button('Neu anmelden', () => act({ act: 'login', who: 'main' }, null, true), '.main')); })); };
const werbung = () => fillIn(h('div'), () => { const a = S.twitch.ad, l = a && a.at - Date.now(); return l > 0 ? [h('p.warn', { style: 'margin:0' }, `Nächste Werbung in ${time(l)} (${a.secs} Sekunden)`)] : []; });
const go = (t, to) => h('a.btn.main', { href: '#' + to }, t);

function pills() {
	const t = S.twitch, d = S.discord, l = S.me.role === 'mod' ? [['Twitch', t.irc === 'an', t.irc === 'an' ? t.channel : t.irc, true], ['Angemeldet', true, S.me.name]] : [
		['Twitch', t.irc === 'an', t.irc === 'an' ? t.channel : t.irc === 'aus' ? 'aus' : t.irc, t.irc !== 'aus'],
		['Discord', d.state === 'an', d.state === 'an' ? 'an' : d.state, d.state !== 'aus'],
		['Minecraft', S.game.on, S.game.on ? S.game.name : 'aus'],
	];
	$('#pills').replaceChildren(...(S.off ? [h('span.pill.warte', null, 'Der Bot ist aus')] : l.map(([n, ok, x, w]) => h('span.pill' + (ok ? '.an' : w ? '.warte' : ''), null, `${n}: ${x}`))));
}

// ---- Zeichen im Menü
const ICONS = {
	start: 'M4 11 12 4l8 7v8a1 1 0 0 1-1 1h-4v-6H9v6H5a1 1 0 0 1-1-1Z', schutz: 'M12 3 5 6v5c0 5 3 8 7 10 4-2 7-5 7-10V6ZM9 12l2 2 4-4',
	befehle: 'M5 7l5 5-5 5M12 18h7', nachrichten: 'M4 5h16v11H10l-5 4v-4H4ZM8 9h8M8 12h5',
	giveaway: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18M12 3v18M4.2 7.5l15.6 9M19.8 7.5l-15.6 9', umfrage: 'M5 20V11M12 20V4M19 20v-6', wette: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18M14.500 9.500c-1-1.500-5-1.500-5 .5s5 1.500 5 4-4 2.500-5 .5M12 6.500v11',
	stream: 'M3 6h12v12H3ZM15 10l6-3v10l-6-3',
	discord: 'M8 7c3-1 5-1 8 0 2 3 3 6 3 9-1 1-2 2-4 2l-1-2h-4l-1 2c-2 0-3-1-4-2 0-3 1-6 3-9M9.500 12v.5M14.500 12v.5', keys: 'M8 12a4 4 0 1 0 0 .1M12 12h9M17 12v4M20 12v3',
	zugang: 'M7 11V8a5 5 0 0 1 10 0v3M5 11h14v9H5ZM12 15v2',
	minecraft: 'M12 3l8 4.500v9L12 21l-8-4.500v-9ZM4 7.500l8 4.500 8-4.500M12 12v9', setup: 'M4 7h9M17 7h3M4 17h3M11 17h9M15 4.500v5M9 14.500v5',
};
const SPIELE = {
	rad: ICONS.giveaway, kiste: 'M4 10h16v9H4ZM4 10l2-5h12l2 5M10 10v4h4v-4', rennen: 'M6 21V4M6 5c4-2 8 2 13 0v8c-5 2-9-2-13 0', automat: 'M4 5h13v14H4ZM8.300 5v14M12.700 5v14M20 15V8M19 7h2', letzter: 'M8 4h8v5a4 4 0 0 1-8 0ZM8 6H5c0 3 1 4 3 4M16 6h3c0 3-1 4-3 4M12 13v4M8 20h8l-1-3H9Z',
};
function icon(d) {
	const s = document.createElementNS('http://www.w3.org/2000/svg', 'svg'), p = document.createElementNS(s.namespaceURI, 'path');
	s.setAttribute('viewBox', '0 0 24 24'); s.setAttribute('aria-hidden', 'true'); p.setAttribute('d', d); s.append(p);
	return s;
}

// ---- Giveaway: die Bühne
let demo = null;
const DEMO = ['Steve', 'Alex_HD', 'Lunaa', 'CreeperTom', 'Zombey7', 'Nova', 'PixelPaul', 'Mia2010', 'DragonJan', 'Blocky', 'Kiwi_', 'EnderLeo'];
/** Probelauf nur auf der Website: erfundene Namen, nichts geht in den Chat. */
function demoRun() {
	const d = demo = { n: 'probe' + Date.now(), on: true, list: [], spin: null }, l = DEMO.slice();
	const add = () => {
		if (demo !== d) return;
		const n = l.shift();
		if (n) { d.list.push({ id: 'p' + n, name: n, ign: n, w: d.list.length % 4 === 2 ? 2 : 1 }); setTimeout(add, 260); } else setTimeout(() => {
			if (demo !== d) return;
			const end = Date.now() + 7500 * ({ rennen: 1.4, letzter: 1.5 }[get('giveaway.mode')] || 1);
			d.on = false; d.spin = { n: end, mode: get('giveaway.mode'), win: d.list[Math.floor(Math.random() * d.list.length)].id, get left() { return Math.max(0, end - Date.now()); } };
			live.forEach(f => f());
		}, 1700);
		live.forEach(f => f());
	};
	add();
}
const ARTEN = { rad: 'Glücksrad', kiste: 'Kiste', rennen: 'Rennen', automat: 'Automat', letzter: 'Der Letzte gewinnt' }, TON = { bunt: 'Bunt', neon: 'Neon', lila: 'Lila', feuer: 'Feuer', eis: 'Eis' };
const KNOPF = { rad: 'Rad drehen', kiste: 'Kiste öffnen', rennen: 'Rennen starten', automat: 'Hebel ziehen', letzter: 'Ausscheiden starten' }, LAEUFT = { rad: 'Dreht', kiste: 'Öffnet', rennen: 'Läuft', automat: 'Dreht', letzter: 'Läuft' };
const panel = { chat: true, set: false }; // was auf der Bühne offen ist
const full = () => document.documentElement.requestFullscreen?.().catch(() => { });
/** Das ganze Giveaway auf dem ganzen Bildschirm: Bühne, Chat und die Einstellungen zum Ausklappen. */
function stage(...settings) {
	const now = h('div.big', { role: 'status' }), sub = h('p.soft'), row = h('div.row.mid'), box = h('div.buehne'), talk = chatBox(), title = h('h1'), root = h('div.ga');
	const G = () => demo || S.ga, rest = () => G().list.filter(e => !e.out && e.w > 0).length, mode = () => get('giveaway.mode');
	let wonBox = null;
	const spinIt = () => demo ? null : act({ act: 'gaDraw' }, '', true), start = () => { demo = null; return act({ act: 'gaStart' }, 'Läuft!', true); };
	const hub = h('button.hub', { type: 'button', onclick: async () => { if (Spiel.turning || demo) return; await (rest() ? spinIt() : S.ga.on ? toast('Noch macht keiner mit') : start()); } });
	const clear = () => { if (demo) { demo = null; return live.forEach(f => f()); } return act({ act: 'gaStop' }, '', true); };
	box.append(Spiel.mount({
		from(e) {
			const r = talk.getBoundingClientRect(), m = [...talk.querySelectorAll('[data-uid]')].findLast(x => x.dataset.uid === e.id)?.getBoundingClientRect();
			return !r.width ? { x: innerWidth - 40, y: innerHeight / 2 } : m && m.bottom > r.top && m.top < r.bottom ? { x: m.left + 24, y: m.top + m.height / 2 } : { x: r.left + 40, y: r.bottom - 24 };
		},
		onName(n) { now.textContent = n; },
		onWin(s) {
			wonBox?.remove(); wonBox = null;
			if (!s) return;
			const g = S.set.giveaway;
			box.append(wonBox = h('div.won.glass', { role: 'status' }, Spiel.face(s),
				h('div.soft', null, demo ? 'Probelauf, gewonnen hätte' : 'Gewonnen hat'), h('div.ign', null, s.ign || s.name),
				h('p.soft', null, s.ign ? 'Twitch: ' + s.name : 'Hat keinen Minecraft-Namen dazugeschrieben', g.prize && !demo && h('div.preis', null, g.prize)),
				h('div.row.mid', null, button('Namen kopieren', () => copy(s.ign || s.name, 'Name kopiert'), '.main'), !demo && rest() > 0 && button('Noch mal ziehen', spinIt), button('Alles leeren', clear))));
			info();
		},
	}), hub);
	const tabs = Object.entries(ARTEN).map(([k, t]) => h('button.art', { type: 'button', onclick: () => { if (Spiel.turning || k === mode()) return; set('giveaway.mode', k); look(); info(); } }, icon(SPIELE[k]), t));
	function look() { Spiel.look(mode(), get('giveaway.farben')); Spiel.FARBEN[get('giveaway.farben')]?.slice(0, 8).forEach((c, i) => root.style.setProperty('--f' + i, c)); }
	let old = '';
	function info() {
		const g = G(), n = rest(), t = Spiel.turning, w = !!Spiel.won, s = S.set.giveaway, m = mode(), k = JSON.stringify([g.on, g.paused, Math.ceil(g.left / 1000), n, t, w, !!demo, s]);
		if (k === old) return;
		old = k;
		title.textContent = s.prize || 'Giveaway';
		tabs.forEach((b, i) => { const is = Object.keys(ARTEN)[i] === m; b.classList.toggle('on', is); b.setAttribute('aria-pressed', is); b.disabled = t; });
		hub.textContent = t ? 'Dreht' : n ? 'Drehen' : g.on ? 'Warte' : 'Start'; hub.disabled = t;
		hub.style.display = w || m !== 'rad' ? 'none' : '';
		if (!t) now.textContent = w ? '' : n ? n === 1 ? '1 macht mit' : n + ' machen mit' : g.on ? 'Noch keiner dabei' : 'Bereit?';
		sub.textContent = demo ? 'Das ist nur ein Probelauf. Im Chat steht davon nichts.' : t || w ? '' : g.on ? [`Mitmachen mit: ${s.word} Minecraft-Name`, g.paused ? 'pausiert bei ' + time(g.left) : g.left ? 'noch ' + time(g.left) : ''].filter(Boolean).join(' · ') : n ? 'Keiner kann mehr dazukommen. Leg los!' : 'Drück auf Start. Dann steht im Chat, wie man mitmacht.';
		row.replaceChildren(...[
			!g.on && !n && !t && !w && button('Giveaway starten', start, '.main.gross'), !demo && n > 0 && !t && !w && button(KNOPF[m] || 'Ziehen', spinIt, '.main.gross'), t && h('button.main.gross', { disabled: true }, LAEUFT[m]),
			!demo && g.on && (g.left || g.paused) && button(g.paused ? 'Weiter' : 'Pause', () => act({ act: 'gaPause' }, '', true)),
			!t && !w && (g.on || n > 0) && button('Abbrechen', clear), !demo && !g.on && !n && !t && !w && button('Probelauf', demoRun),
		].filter(Boolean));
	}
	const vol = h('input', { type: 'range', min: 0, max: 100, value: Ton.vol, ariaLabel: 'Lautstärke vom Giveaway', oninput: e => { Ton.vol = +e.target.value; pct.textContent = Ton.vol ? Ton.vol + ' %' : 'aus'; }, onchange: () => Ton.tick(.3) }), pct = h('span', { style: 'min-width:38px;text-align:left' }, Ton.vol ? Ton.vol + ' %' : 'aus');
	const flip = k => { panel[k] = !panel[k]; show(); }, bSet = h('button', { type: 'button', onclick: () => flip('set') }, 'Einstellungen'), bChat = h('button', { type: 'button', onclick: () => flip('chat') }, 'Chat');
	function show() { root.classList.toggle('mitchat', panel.chat); root.classList.toggle('mitset', panel.set); bSet.setAttribute('aria-expanded', panel.set); bChat.setAttribute('aria-expanded', panel.chat); }
	root.append(
		h('header', null, h('a.btn', { href: '#start' }, '‹ Zurück'), title, h('div.row', null, bSet, bChat, h('button.nurpc', { type: 'button', onclick: () => document.fullscreenElement ? document.exitFullscreen() : full() }, 'Vollbild'))),
		h('div.arten', { role: 'group', ariaLabel: 'Spielart' }, tabs), box,
		h('footer', null, h('div.now', null, now, sub), row, h('label.vol', null, 'Ton', vol, pct)),
		h('section.glass.side', null, h('h2', null, 'Twitch-Chat'), talk, sayBox()),
		h('section.glass.lade', { ariaLabel: 'Einstellungen' }, h('div.row', { style: 'margin-bottom:16px' }, h('h2.grow', { style: 'margin:0' }, 'Einstellungen'), button('Schließen', () => flip('set'), '.mini')), ...settings,
			label('Farben', h('div.farben', null, Object.entries(TON).map(([k, t]) => h('button.farbe', { type: 'button', ariaPressed: get('giveaway.farben') === k, onclick: e => { set('giveaway.farben', k); for (const b of e.currentTarget.parentNode.children) b.ariaPressed = b === e.currentTarget; look(); } }, h('i', { style: `background:linear-gradient(90deg,${Spiel.FARBEN[k].join(',')})` }), t))))));
	show(); look();
	on(() => { if (demo && S.ga.on) demo = null; look(); const g = G(); Spiel.sync({ n: g.n, list: g.list, spin: g.spin }); info(); });
	return root;
}

// ---- Seiten
const KINDS = { fehler: 'bad', schutz: 'warn', key: 'good', sub: 'good' };
/** Hängt nur neue Zeilen an, damit nichts flackert und die Punkte wissen, wo sie starten. */
const chatBox = () => {
	const box = h('div.chat', { tabIndex: 0, ariaLabel: 'Twitch-Chat' });
	let last = 0;
	on(() => {
		const neu = S.chat.filter(m => m.id > last);
		if (!neu.length) { if (!last && !box.firstChild) box.append(h('p.soft', null, 'Hier steht gleich dein Twitch-Chat.')); return; }
		const end = !last || box.scrollHeight - box.scrollTop - box.clientHeight < 60;
		if (!last) box.replaceChildren();
		last = neu.at(-1).id;
		for (const m of neu) {
			const e = h('div' + (m.bad ? '.weg' : m.me ? '.me' : ''), { title: m.bad || '' }, m.own ? h('span.tag', null, 'Du') : m.mod ? h('span.tag', null, 'Mod') : m.vip ? h('span.tag', null, 'VIP') : m.sub && h('span.tag', null, 'Sub'), h('b', null, m.name), m.text);
			if (m.uid) e.dataset.uid = m.uid;
			box.append(e);
		}
		while (box.children.length > 80) box.firstChild.remove();
		if (end) { box.scrollTop = box.scrollHeight; requestAnimationFrame(() => box.scrollTop = box.scrollHeight); }
	});
	return box;
};
const sayBox = () => {
	const i = h('input', { placeholder: 'Nachricht vom Bot in den Chat', maxLength: 450 });
	return h('form.row', { style: 'margin-top:10px', onsubmit: e => { e.preventDefault(); if (i.value.trim()) act({ act: 'say', text: i.value }, 'Geschickt', true).then(j => { if (j) i.value = ''; }); } }, h('div.grow', null, i), h('button', null, 'Senden'));
};
const ready = () => S.me.role === 'mod' || S.twitch.main && S.discord.ready;

const PAGES = {
	start: ['Übersicht', () => [
		...head('Übersicht', S.me.role === 'mod' ? `Was gerade im Chat von ${S.twitch.channel} passiert.` : 'Was gerade auf Twitch, Discord und in Minecraft passiert.'),
		!ready() && card('Noch nicht ganz fertig', h('p', null, 'Verbinde zuerst Twitch und Discord. Die Website führt dich Schritt für Schritt durch.'), go('Zur Einrichtung', 'setup')),
		werbung(),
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
			card('Clips mit !clip', h('p.soft.small', null, 'Zuschauer schreiben !clip und dahinter einen Titel, zum Beispiel: !clip Bester Sprung. Der Titel ist freiwillig.'),
				permit('clip', 'Alles klar, Clips gehen jetzt.'),
				h('div.row', null, sw('!clip ist an', 'clip.on'), sw('Clip auch in den Discord', 'clip.discord')),
				h('div.row', { style: 'margin-top:12px' }, h('span.soft.small', null, 'Wer darf'), choose(ROLES, get('clip.role'), v => set('clip.role', v), 'Wer darf clippen'), h('span.soft.small', null, 'Pause'), num('clip.cd', 5, 3600), h('span.soft.small', null, 'Sekunden, Länge'), num('clip.secs', 5, 60), h('span.soft.small', null, 'Sekunden'))),
			card(null, l.map((c, i) => h('div.line', null,
				h('input', { value: c.name, style: 'width:140px', ariaLabel: 'Befehl', onchange: e => { c.name = e.target.value.trim(); save(); } }),
				h('input.grow', { value: c.text, style: 'flex:1;width:auto', ariaLabel: 'Antwort', onchange: e => { c.text = e.target.value; save(); } }),
				choose(ROLES, c.role, v => { c.role = v; save(); }, 'Wer darf'), h('input', { type: 'number', min: 0, value: c.cd, title: 'Pause in Sekunden', onchange: e => { c.cd = +e.target.value; save(); } }), h('span.soft.small', null, 's Pause'), button('Löschen', () => { l.splice(i, 1); return save(true); }, '.mini'))),
				h('div.row', { style: 'margin-top:12px' }, button('+ Neuer Befehl', () => { l.push({ name: '!neu', text: 'Hallo {user}!', cd: 10, role: 'alle' }); return save(true); }, '.main')),
				h('p.soft.small', { style: 'margin:12px 0 0' }, '{user} wird zum Namen, {discord} zur Einladung auf deinen Discord. !link und !clip gehören dem Bot und !mc der Mod.')),
		];
	}],
	nachrichten: ['Nachrichten', () => {
		const l = S.set.timers, save = r => set('timers', l).then(() => r && draw());
		const ev = (k, t, hint) => h('div', { style: 'margin-bottom:14px' }, sw(t, `events.${k}.on`), h('input', { style: 'margin-top:8px', value: get(`events.${k}.text`), ariaLabel: t, onchange: e => set(`events.${k}.text`, e.target.value) }), hint && h('div.soft.small', null, hint));
		return [
			...head('Nachrichten', 'Was der Bot von selbst in den Chat schreibt.'),
			card('Wenn etwas passiert', ev('sub', 'Jemand macht einen Sub'), ev('gift', 'Jemand verschenkt einen Sub', '{an} ist der Beschenkte'), ev('raid', 'Raid', '{zahl} ist die Anzahl der Leute'), ev('linked', 'Jemand hat sich mit Discord verbunden')),
			S.me.role === 'owner' && card('Subziel in OBS', h('p.soft.small', null, 'Zeigt im Stream, wie viele Subs du hast und wie viele du erreichen willst. Die Zahl geht von selbst hoch.'), h('div.row', null, text('Text davor', 'subgoal.text'), label('Subziel', num('subgoal.goal', 1, 100000)), h('a.btn', { href: '/subziel.html', target: '_blank' }, 'Ansehen'), button('Adresse für OBS kopieren', () => copy(location.origin + '/subziel.html', 'Adresse kopiert')))),
			card('Shoutout nach einem Raid', h('p.soft.small', null, 'Der Bot macht /shoutout mit dem Namen von der Person, die dich raidet. Twitch erlaubt das nur, während du live bist, alle 2 Minuten einmal und pro Person einmal in der Stunde.'), permit('shout', 'Alles klar, Shoutouts gehen jetzt.'), h('div.row', null, sw('Shoutout ist an', 'shoutout.on'), h('span.soft.small', null, 'ab'), num('shoutout.min', 1, 10000), h('span.soft.small', null, 'Zuschauern'))),
			card('Warnung vor Werbung', h('p.soft.small', null, 'Bevor Twitch Werbung zeigt, sagt der Bot im Chat Bescheid. Das geht nur, wenn du live bist und in Twitch Werbung eingestellt ist.'), permit('ads', 'Alles klar, Warnungen gehen jetzt.'), werbung(), h('div.row', null, sw('Warnung ist an', 'ads.on'), num('ads.secs', 15, 600), h('span.soft.small', null, 'Sekunden vorher')), h('div', { style: 'margin-top:12px' }, area('Nachricht', 'ads.text')), h('p.soft.small', null, '{zeit} ist die Zeit bis dahin, {dauer} die Länge der Werbung.')),
			card('Werbung für die Mod', h('div.row', null, sw('Hinweis auf die Mod', 'modhelp.hint'), h('span.soft.small', null, 'alle'), num('modhelp.min', 5, 1440), h('span.soft.small', null, 'Minuten, nur während du live bist')), area('Nachricht', 'modhelp.text'), h('p.soft.small', null, '{discord} ist der Link zu deinem Discord.')),
			card('Fragen zur Mod', h('div.row', null, sw('Der Bot antwortet von selbst', 'modhelp.on'), h('span.soft.small', null, 'dieselbe Antwort an dieselbe Person erst nach'), num('modhelp.cd', 5, 3600), h('span.soft.small', null, 'Sekunden')),
				...[['get', 'Wie bekommt man die Mod?'], ['what', 'Was ist das für eine Mod?'], ['features', 'Was gibt es in der Mod?'], ['price', 'Was kostet sie?'], ['version', 'Mit welcher Version läuft sie?'], ['allowed', 'Ist sie erlaubt?'], ['others', 'Welche anderen Mods hast du drin? (schreib sie hier rein)'], ['unknown', 'Wenn der Bot die Antwort nicht weiß']].map(([k, t]) => area(t, 'modhelp.' + k)), h('p.soft.small', null, '{user} ist die Person, {anzahl} die Zahl der Module. Fragen nach Bewertung, Vorteilen, Updates, Servern, einzelnen Modulen und so weiter beantwortet der Bot von selbst, ganz andere Fragen die KI.')),
			card('Immer wieder', l.map((t, i) => h('div.line', null,
				h('label.sw', null, h('input', { type: 'checkbox', checked: t.on, ariaLabel: 'An', onchange: e => { t.on = e.target.checked; save(); } })),
				h('input', { style: 'flex:1;width:auto;min-width:180px', value: t.text, ariaLabel: 'Nachricht', onchange: e => { t.text = e.target.value; save(); } }),
				h('span.soft.small', null, 'alle'), h('input', { type: 'number', min: 1, value: t.min, onchange: e => { t.min = +e.target.value || 15; save(); } }), h('span.soft.small', null, 'Min., wenn'), h('input', { type: 'number', min: 0, value: t.lines, onchange: e => { t.lines = +e.target.value || 0; save(); } }), h('span.soft.small', null, 'Nachrichten kamen'), button('Löschen', () => { l.splice(i, 1); return save(true); }, '.mini'))),
				h('div.row', { style: 'margin-top:12px' }, button('+ Neue Nachricht', () => { l.push({ text: 'Folgt mir, wenn es euch gefällt!', min: 15, lines: 5, on: true }); return save(true); }, '.main'))),
		];
	}],
	giveaway: ['Giveaways', () => {
		const names = (t, p) => label(t, h('input', { value: get(p).join(', '), onchange: e => set(p, e.target.value.split(',').map(x => x.trim().replace(/^@/, '')).filter(Boolean)) }));
		return [stage(
			text('Was gibt es zu gewinnen?', 'giveaway.prize', 'z. B. 1 Elytra'), text('Wort zum Mitmachen', 'giveaway.word'),
			h('div.row', null, label('Sekunden (0 = ohne Timer)', num('giveaway.secs', 0, 86400)), label('Mindestens so viele', num('giveaway.min', 1, 10000))),
			h('div.row', null, sw('Nur für Subs', 'giveaway.subOnly'), sw('Startet von selbst', 'giveaway.auto')), h('p.soft.small', { style: 'margin:10px 0 14px' }, 'Von selbst heißt: wenn die Zeit um ist. Ohne Timer, sobald genug mitmachen.'),
			names('Gesperrte Zuschauer, mit Komma getrennt', 'giveaway.banned'),
			h('h2', { style: 'margin-top:22px' }, 'Glück'), h('p.soft.small', null, '2 heißt doppelte Chance. Die beste Rolle zählt.'), ...[['follower', 'Follower'], ['sub', 'Subs'], ['vip', 'VIPs'], ['mod', 'Mods']].map(([k, t]) => h('div.line', null, h('span.grow', null, t), num('giveaway.luck.' + k, 0, 100, 0.5))), h('div.line', null, h('span.grow', null, 'Halbes Glück für die letzten Gewinner'), num('giveaway.recent', 0, 20)),
			h('h2', { style: 'margin-top:22px' }, 'Wer macht mit?'), fillIn(h('div.scroll', { style: 'margin-bottom:20px' }), () => S.ga.list.length ? h('table', null, S.ga.list.map(e => h('tr', null, h('td', null, h('b', null, e.ign || e.name), h('div.soft.small', null, [e.ign ? 'Twitch: ' + e.name : 'kein Minecraft-Name', e.mod && 'Mod', e.vip && 'VIP', e.sub && 'Sub', e.follower && 'Follower'].filter(Boolean).join(', '))), h('td', null, e.w + 'x')))) : h('p.soft', null, 'Noch keiner.')))];
	}],
	umfrage: ['Umfrage', () => {
		const q = h('input', { placeholder: 'z. B. Welche Map?' }), o = h('textarea', { placeholder: 'Eine Antwort pro Zeile' }), s = h('input', { type: 'number', value: 60, min: 10, max: 3600 });
		return [
			...head('Umfrage', 'Zuschauer stimmen ab, indem sie die Zahl in den Chat schreiben.'),
			card(null, fillIn(h('div'), k => { const p = S.poll; if (k) return [p, Math.ceil(p.left / 1000)]; const all = p.count.reduce((a, b) => a + b, 0); return p.opts.length ? [h('div.big', null, p.ask), h('p.soft', null, p.on ? 'Noch ' + time(p.left) : 'Vorbei'), ...p.opts.map((x, i) => h('div', { style: 'margin-bottom:12px' }, h('div.row', null, h('span.grow', null, `${i + 1}. ${x}`), h('b', null, p.count[i])), h('div.bar', null, h('i', { style: `width:${all ? p.count[i] * 100 / all : 0}%` })))), p.on && button('Beenden', () => act({ act: 'pollStop' }, '', true))] : h('p.soft', { style: 'margin:0' }, 'Gerade läuft keine Umfrage.'); })),
			card('Neue Umfrage', label('Frage', q), label('Antworten (2 bis 8)', o), label('Dauer in Sekunden', s), button('Starten', () => act({ act: 'pollStart', ask: q.value, opts: o.value.split('\n'), secs: s.value }, 'Läuft!', true), '.main')),
		];
	}],
	wette: ['Wetten', () => {
		const q = h('input', { placeholder: 'z. B. Gewinnt er den Kampf?', maxLength: 45, required: true }), o = h('textarea', { value: 'Ja\nNein' }), s = h('input', { type: 'number', value: 120, min: 30, max: 1800 });
		const end = (how, id) => act({ act: 'betEnd', how, id }, 'Erledigt', true), pts = n => n.toLocaleString('de');
		return [
			...head('Wetten', 'Zuschauer setzen ihre Kanalpunkte auf eine Antwort. Das ist die normale Vorhersage von Twitch, mit echtem Geld hat sie nichts zu tun.'),
			permit('bet', 'Alles klar, Wetten gehen jetzt.') && card('Erlaubnis', permit('bet', 'Alles klar, Wetten gehen jetzt.')),
			card(null, fillIn(h('div'), k => {
				const b = S.bet; if (k) return b && [b, Math.ceil(b.left / 1000)];
				if (!b) return h('p.soft', { style: 'margin:0' }, 'Gerade läuft keine Wette.');
				const all = b.outs.reduce((n, x) => n + x.points, 0), open = b.state === 'ACTIVE' || b.state === 'LOCKED';
				return [h('div.big', null, b.title), h('p.' + (open ? 'good' : 'soft'), null, { ACTIVE: 'Noch ' + time(b.left) + ' zum Setzen', LOCKED: 'Keiner kann mehr setzen. Wähl jetzt aus, was gewonnen hat.', RESOLVED: 'Vorbei, die Punkte sind verteilt.', CANCELED: 'Abgebrochen, alle haben ihre Punkte zurück.' }[b.state]),
					...b.outs.map(x => h('div', { style: 'margin-bottom:14px' }, h('div.row', null, h('b.grow', null, x.title, b.win === x.id && h('span.good', null, '  hat gewonnen')), h('span.soft', null, `${pts(x.points)} Punkte von ${x.users}`), open && button('Hat gewonnen', () => confirm(`„${x.title}“ hat gewonnen? Die Punkte werden sofort verteilt.`) && end('RESOLVED', x.id), '.mini.main')), h('div.bar', null, h('i', { style: `width:${all ? x.points * 100 / all : 0}%` })))),
					open && h('div.row', null, b.state === 'ACTIVE' && button('Setzen beenden', () => end('LOCKED')), button('Abbrechen, Punkte zurück', () => confirm('Wette abbrechen? Alle bekommen ihre Punkte zurück.') && end('CANCELED')))];
			})),
			card('Neue Wette', h('form', { onsubmit: e => { e.preventDefault(); act({ act: 'betStart', title: q.value, outs: o.value.split('\n'), secs: s.value }, 'Die Wette läuft!', true).then(j => { if (j) q.value = ''; }); } }, label('Frage (bis 45 Zeichen)', q), label('Antworten, eine pro Zeile (2 bis 10, je bis 25 Zeichen)', o), label('So lange kann man setzen, in Sekunden (30 bis 1800)', s), h('button.main', null, 'Wette starten'))),
		];
	}],
	stream: ['Stream', () => Stream.seite()],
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
			card('Server', sw('Der Bot kümmert sich um den Server', 'server.on', () => act({ act: 'setup' }, '', true)),
				fillIn(h('div'), () => [...S.server.warn.map(w => h('p.warn', null, w)), (!S.discord.members || !S.discord.content) && h('div.row', null, button('Bot darf Beitritte und Tickets sehen', () => act({ act: 'seeMembers' }, 'Ist an', true), '.main')),
					h('p.soft', null, `${S.server.members} Mitglieder, ${S.server.bots} Bots, ${S.server.tickets} offene Tickets, ${S.server.gives.length} laufende Giveaways. Ein Giveaway startest du auf Discord mit /giveaway.`), S.server.stars.n > 0 && h('p.good', null, `Tickets: ${S.server.stars.avg.toFixed(1).replace('.', ',')} von 5 Sternen, ${S.server.stars.n} ${S.server.stars.n === 1 ? 'Bewertung' : 'Bewertungen'}`)]),
				h('div.row', null, sw('Auto-Rolle Member', 'server.auto'), sw('Willkommen', 'server.welcome.on'), sw('Tickets', 'server.ticket.on'), sw('Bot beantwortet Tickets', 'server.ticket.ai'), sw('Tickets bewerten', 'server.ticket.stars'), sw('/skin', 'server.skin'), sw('Live auf Twitch', 'server.live.on'), sw('YouTube', 'server.youtube'), sw('Mitglieder-Zähler', 'server.stats'), sw('Eigene Sprachkanäle', 'server.voice.on', () => act({ act: 'setup' }, '', true)), sw('Mitspieler-Suche', 'server.lfg.on', () => act({ act: 'setup' }, '', true)))),
			card('Schutz vor gehackten Konten', h('p.soft.small', null, 'Schreibt jemand typische Betrugsnachrichten wie „Gratis Nitro“ oder dieselbe Nachricht in viele Kanäle, löscht der Bot sie und gibt einen Timeout. Dann schreibt er dir privat auf Discord, und du drückst auf Bannen oder Nicht bannen. Dein Team ist ausgenommen.'), fillIn(h('div'), () => S.server.cases ? [h('p.warn', null, S.server.cases + (S.server.cases === 1 ? ' Fall wartet' : ' Fälle warten') + ' auf dich. Schau in deine privaten Nachrichten auf Discord.')] : []), h('div.row', null, sw('Schutz ist an', 'server.guard.on'), h('span.soft.small', null, 'Timeout für'), num('server.guard.hours', 1, 672), h('span.soft.small', null, 'Stunden'))),
			h('div.two', null,
				card('Willkommen', text('Überschrift', 'server.welcome.title'), area('Text', 'server.welcome.text'), h('p.soft.small', null, '{user} erwähnt die Person, {name} ist ihr Name, {server} dein Server, {zahl} die Mitglieder.')),
				card('Tickets', text('Überschrift', 'server.ticket.title'), area('Text', 'server.ticket.text'), text('Themen, mit Komma getrennt', 'server.ticket.topics'), h('p.soft.small', null, 'Danach oben auf „Rollen und Kanäle prüfen“ drücken.'))),
			card('Automatische Antworten', fillIn(h('div'), () => [h('p.' + (S.ki.ready ? 'soft' : 'warn'), null, S.ki.on ? `Claude antwortet. Heute ${S.ki.n} Antworten, ungefähr ${S.ki.usd.toFixed(2).replace('.', ',')} Dollar.` : S.ki.local ? `Die KI auf deinem PC antwortet kostenlos. Heute ${S.ki.n} Antworten.` : 'Gerade antwortet keine KI. Schalte die auf deinem PC an oder richte Claude ein (Einrichtung, Schritt 7).'), S.ki.note && h('p.bad', null, S.ki.note)]),
				h('div.row', null, sw('KI auf deinem PC benutzen', 'ki.local'), h('span.soft.small', null, 'Mit Claude-Schlüssel antwortet Claude.')),
				h('div.row', null, label('Claude-Modell', choose(S.ki.models, get('ki.model'), v => set('ki.model', v), 'Modell')), label('Höchstens so viele Claude-Antworten am Tag', num('ki.max', 1, 5000))),
				area('Was der Bot noch wissen soll', 'ki.wissen'), h('p.soft.small', null, 'Zum Beispiel Sendezeiten, Regeln oder Antworten auf Fragen, die oft kommen. Schreib hier nichts Geheimes rein, er sagt es weiter.'),
				(() => { const f = h('input', { placeholder: 'Frag ihn etwas, zum Beispiel: Wie mache ich meinen Key rein?' }), out = h('p'); return h('div', null, h('form.row', { onsubmit: async e => { e.preventDefault(); if (!f.value.trim()) return; out.textContent = 'Er überlegt …'; const r = await act({ act: 'kiProbe', text: f.value }); out.textContent = r?.result ? r.result.antwort : ''; } }, h('div.grow', null, f), h('button.main', null, 'Ausprobieren')), out); })()),
			(() => { const v = h('input', { placeholder: 'Link zum Ergebnis von VirusTotal' }); return card('Virenprüfung', fillIn(h('div'), () => S.discord.vt ? [h('p.good', null, `Version ${S.release.version}: Der Bot schickt das Ergebnis bei jedem Download mit.`), h('p', null, ext(S.discord.vt, 'Ergebnis ansehen'))] : [h('p.warn', null, `Für Version ${S.release.version} fehlt das Ergebnis noch. Der Bot schickt den Download so lange ohne Link.`)]),
				how(['Lade die Mod herunter: ', ext(S.release.url, 'Mod-Datei'), '. Das ist genau die Datei, die auch deine Subs bekommen.'], ['Öffne ', ext('https://www.virustotal.com/gui/home/upload', 'virustotal.com'), ' und zieh die Datei dort hinein.'], 'Warte, bis das Ergebnis da ist, und schau es dir an.', 'Kopier die Adresse oben aus dem Browser und füg sie hier ein.'), h('p.soft.small', null, 'Nach jeder neuen Mod-Version einmal wiederholen. Ein altes Ergebnis schickt der Bot nie mit.'),
				h('form.row', { onsubmit: async e => { e.preventDefault(); if (await act({ act: 'vt', value: v.value }, 'Gespeichert', true)) v.value = ''; } }, h('div.grow', null, v), h('button.main', null, 'Speichern'))); })(),
			(() => { const y = h('input', { placeholder: 'Link von deinem YouTube-Kanal' }); return card('YouTube', fillIn(h('p'), () => [S.server.yt ? 'Neue Videos kommen von: ' + S.server.yt : 'Noch kein Kanal eingetragen.']), h('form.row', { onsubmit: e => { e.preventDefault(); act({ act: 'youtube', value: y.value }, 'Gespeichert', true); } }, h('div.grow', null, y), h('button.main', null, 'Speichern'))); })(),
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
			box.replaceChildren(l.length ? h('table', null, h('tr', null, ...['Minecraft', 'Key', 'Seit', ''].map(x => h('th', null, x))), l.map(k => h('tr', null, h('td', null, h('b', null, k.name), k.locked && h('div.bad.small', null, 'gesperrt')), h('td', null, h('div.key', { tabIndex: 0, title: 'Klicken zum Kopieren', onclick: () => copy(k.key, 'Key kopiert') }, k.key)), h('td.soft', null, k.date.split('-').reverse().join('.')), h('td', null, button(k.locked ? 'Entsperren' : 'Sperren', () => act({ act: 'lock', name: k.name, on: !k.locked }, k.locked ? 'Entsperrt' : 'Gesperrt', true), '.mini'))))) : h('p.soft', null, 'Keiner gefunden.'));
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
			card('In den Twitch-Chat schreiben', h('p.soft', null, 'Gemeldet werden nur Giveaways und Auktionen von deinem eigenen Minecraft-Konto. Test-Auktionen nie.'), fillIn(h('div'), k => k ? [S.game.on, S.game.mine, S.game.name] : S.game.on && !S.game.mine ? h('p.warn', null, `Gerade spielt ${S.game.name}. Davon kommt nichts in deinen Chat.`) : null), text('Dein Minecraft-Name', 'game.owner', 'z. B. Henriizz'), h('div.row', null, sw('Wenn es losgeht', 'game.start'), sw('Wer gewonnen hat', 'game.winner'))),
		];
	}],
	zugang: ['Zugang', () => {
		const n = h('input', { placeholder: 'Twitch-Name vom Mod', maxLength: 26 });
		const a = h('input', { type: 'password', autocomplete: 'current-password' }), b = h('input', { type: 'password', autocomplete: 'new-password', minLength: 8 }), c = h('input', { type: 'password', autocomplete: 'new-password' });
		return [
			...head('Zugang', 'Wer auf diese Website darf. Du kommst mit deinem Passwort rein und siehst alles.'),
			card('Mods', h('p.soft', null, 'Mods melden sich mit ihrem Twitch-Konto an, dein Passwort brauchen sie nicht. Sie sehen Übersicht, Chat-Schutz, Befehle, Nachrichten, Giveaways und Umfrage. Keys, Discord, Minecraft und Einrichtung bleiben zu.'),
				fillIn(h('div'), k => k ? S.mods : S.mods.length ? S.mods.map(m => h('div.line', null, h('b.grow', null, m.name), button('Entfernen', () => act({ act: 'modDrop', id: m.id }, 'Entfernt', true), '.mini'))) : h('p.soft', null, 'Noch keine Mods. Nur du kommst rein.')),
				h('form.row', { style: 'margin-top:14px', onsubmit: e => { e.preventDefault(); act({ act: 'modAdd', name: n.value }, 'Freigeschaltet', true).then(j => { if (j) n.value = ''; }); } }, h('div.grow', null, n), h('button.main', null, 'Freischalten'))),
			card('Passwort ändern', h('form', { onsubmit: async e => { e.preventDefault(); if (b.value !== c.value) return toast('Die neuen Passwörter sind nicht gleich', true); try { await post('/api/pw', { old: a.value, pw: b.value }); a.value = b.value = c.value = ''; toast('Geändert. Alle anderen sind abgemeldet.'); } catch (x) { toast(x.message, true); } } },
				label('Altes Passwort', a), label('Neues Passwort, mindestens 8 Zeichen', b), label('Neues Passwort noch mal', c), h('button.main', null, 'Ändern')),
				h('p.soft.small', { style: 'margin:14px 0 0' }, 'Vergessen? Mach an diesem PC einen Doppelklick auf Henriizz-Bot-Passwort-vergessen.')),
		];
	}],
	setup: ['Einrichtung', () => {
		const t = S.twitch, d = S.discord;
		const step = (n, ok, title, ...k) => h('section.glass.card', null, h('div.stephead', null, h('span.num' + (ok ? '.ok' : ''), null, ok ? '✓' : n), h('h2', null, title)), ...k);
		const paste = (ph, f, secret) => { const i = h('input', { placeholder: ph, type: secret ? 'password' : 'text', autocomplete: 'off', spellcheck: false }); return h('form.row', { onsubmit: e => { e.preventDefault(); f(i.value).then(j => { if (j) i.value = ''; }); } }, h('div.grow', null, i), h('button.main', null, 'Speichern')); };
		const konto = (who, a) => a ? h('div.row', null, h('span.' + (a.dead ? 'bad' : 'good'), null, a.dead ? `${a.login}: bitte neu anmelden` : 'Angemeldet: ' + a.login), a.dead && button('Neu anmelden', () => act({ act: 'login', who }), '.main'), button('Abmelden', () => act({ act: 'logout', who }), '.mini')) : S.twitch.login[who] && !S.twitch.login[who].error ? h('div', null, h('p', null, 'Öffne die Seite und prüfe, dass dort dieselbe Zahl steht:'), h('div.row', null, h('span.code', null, S.twitch.login[who].code), h('a.btn.main', { href: S.twitch.login[who].url, target: '_blank', rel: 'noreferrer' }, 'Twitch öffnen'), h('button', { type: 'button', onclick: () => copy(S.twitch.login[who].url, 'Link kopiert') }, 'Link kopieren'))) : h('div', null, S.twitch.login[who]?.error && h('p.bad', null, S.twitch.login[who].error), button('Anmelden', () => act({ act: 'login', who }), '.main'));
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
			step(7, S.ki.on, 'Claude für bessere Antworten (freiwillig)', how(['Öffne ', ext('https://platform.claude.com/settings/keys', 'platform.claude.com'), ' und melde dich an. Das Konto ist getrennt von claude.ai.'], 'Lade unter Billing etwas Guthaben auf. Jede Antwort kostet ein bisschen.', 'Drück auf Create Key und kopier den Schlüssel hierher. Zeig ihn niemandem.'), h('p.soft.small', null, 'Die Fragen aus den Tickets und aus dem Chat gehen dafür an Anthropic, die Firma hinter Claude.'), S.ki.on && h('div.row', null, h('p.good', null, 'Claude ist verbunden'), button('Trennen', () => act({ act: 'kiKey', value: '' }, 'Getrennt', true), '.mini')), paste(S.ki.on ? 'Neuer Schlüssel (alter ist gespeichert)' : 'Claude-Schlüssel', v => act({ act: 'kiKey', value: v }, 'Verbunden', true), true)),
			!t.main && card('Nur mitlesen', h('p.soft', null, 'Ohne Anmeldung kann der Bot deinen Chat lesen, aber nicht schreiben oder bannen.'), paste(t.typed || 'Dein Twitch-Name', v => act({ act: 'channel', value: v }, 'Gespeichert'))),
		];
	}],
};

// ---- Anmeldung
const MOD = ['start', 'schutz', 'befehle', 'nachrichten', 'giveaway', 'umfrage', 'wette'], may = () => Object.keys(PAGES).filter(p => S.me.role === 'owner' || MOD.includes(p));
let shown = '';
/** Drin: Menü passend zur Person aufbauen. */
function enter() {
	shown = ''; demo = null;
	document.body.classList.remove('zu');
	$('#nav').replaceChildren();
	if (S.me.role === 'owner' && !location.hash && !S.twitch.clientId && !S.discord.hasToken) location.replace('#setup');
	draw();
}
function gate(g) {
	const k = JSON.stringify(g);
	if (k === shown) return;
	shown = k; live = [];
	document.body.classList.remove('voll'); document.body.classList.add('zu'); document.title = 'Anmelden · Henriizz-Bot';
	const a = h('input', { type: 'password', autocomplete: g.neu ? 'new-password' : 'current-password', required: true }), b = h('input', { type: 'password', autocomplete: 'new-password' }), other = h('div.other');
	const login = async o => { try { const j = await post('/api/login', o); if (!j.wartet && !j.code) await pull(); return j; } catch (e) { toast(e.message, true); } };
	async function twitch() {
		const j = await login({ act: 'twitch' });
		if (!j) return;
		other.replaceChildren(h('p', null, 'Öffne Twitch und prüfe, dass dort derselbe Code steht:'), h('p.code', null, j.code), h('a.btn.main', { href: j.url, target: '_blank', rel: 'noreferrer' }, 'Twitch öffnen'), h('p.soft.small', { style: 'margin:14px auto 0' }, 'Danach geht es hier von selbst weiter.'));
		while (shown === k) {
			await new Promise(r => setTimeout(r, 2500));
			if (shown !== k) return;
			const d = await login({ act: 'fertig', id: j.id });
			if (!d) return start();
			if (!d.wartet) return;
		}
	}
	const start = () => other.replaceChildren(h('p.soft', null, 'Du bist Mod im Kanal?'), button('Mit Twitch anmelden', twitch));
	if (g.twitch && !g.neu) start();
	$('#main').replaceChildren(h('section.glass.gate', null, h('img', { src: '/icon.png', alt: '' }), h('h1', null, 'Henriizz-Bot'),
		h('p.soft', null, g.neu ? 'Leg ein Passwort fest. Ohne das kommt dann keiner mehr auf die Website.' : 'Bitte anmelden.'),
		h('form', { onsubmit: e => { e.preventDefault(); if (g.neu && a.value !== b.value) return toast('Die Passwörter sind nicht gleich', true); login({ act: g.neu ? 'neu' : 'pw', pw: a.value }); } },
			label(g.neu ? 'Neues Passwort, mindestens 8 Zeichen' : 'Passwort', a), g.neu && label('Noch mal', b), h('button.main', null, g.neu ? 'Festlegen' : 'Anmelden')),
		other.firstChild && other));
	a.focus();
}
$('#out').onclick = async () => { await post('/api/login', { act: 'raus' }).catch(e => toast(e.message, true)); pull(); };

function draw() {
	const id = location.hash.slice(1), k = may().includes(id) ? id : 'start', y = scrollY;
	live = [];
	document.body.classList.toggle('voll', k === 'giveaway');
	if (k !== 'giveaway' && document.fullscreenElement) document.exitFullscreen().catch(() => { });
	const nav = $('#nav');
	if (!nav.children.length) nav.append(...may().map(p => h('a', { href: '#' + p, onclick: () => { if (p === 'giveaway') full(); } }, icon(ICONS[p]), PAGES[p][0])));
	for (const a of nav.children) { const is = a.hash === '#' + k; a.classList.toggle('on', is); if (is) { a.setAttribute('aria-current', 'page'); nav.scrollLeft = a.offsetLeft - nav.clientWidth / 2 + a.offsetWidth / 2; } else a.removeAttribute('aria-current'); }
	$('#main').replaceChildren(...PAGES[k][1]().flat(9).filter(Boolean));
	document.title = PAGES[k][0] + ' · Henriizz-Bot';
	scrollTo(0, y);
}
addEventListener('hashchange', () => { if (!S) return; const m = $('#main'); m.classList.remove('neu'); draw(); void m.offsetWidth; m.classList.add('neu'); scrollTo(0, 0); });
(async function loop() {
	await pull();
	// Beim Giveaway öfter nachsehen, damit die Punkte sofort losfliegen
	setTimeout(loop, location.hash === '#giveaway' ? 350 : 1000);
})();
