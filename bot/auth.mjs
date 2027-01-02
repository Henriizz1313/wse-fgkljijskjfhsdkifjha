// Wer darf auf die Website? Der Besitzer mit Passwort (alles), seine Mods mit Twitch (nur Twitch-Sachen, nie Keys, Discord oder Anmeldungen).
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { promisify } from 'node:util';
import { db, save, note, ROOT } from './store.mjs';
import * as tw from './twitch.mjs';

const W = () => db.web, scrypt = promisify(crypto.scrypt), DAYS = 30, COOKIE = 'henriizzbot';
const sha = s => crypto.createHash('sha256').update(s).digest('hex');
const RESET = path.join(ROOT, 'keys', 'bot', 'passwort-neu');

// ------------------------------------------------------------ Sitzungen (gespeichert wird nur der Fingerabdruck)
function open(s) {
	const t = crypto.randomBytes(32).toString('base64url'), all = W().sessions;
	for (const k of Object.keys(all)) if (all[k].until < Date.now()) delete all[k];
	all[sha(t)] = { ...s, until: Date.now() + DAYS * 864e5 };
	save();
	return `${COOKIE}=${t}; HttpOnly; SameSite=Strict; Path=/; Max-Age=${DAYS * 86400}`;
}
const token = q => /(?:^|;\s*)henriizzbot=([\w-]{43})(?:;|$)/.exec(q.headers.cookie || '')?.[1];
/** Wer fragt? null = nicht angemeldet. */
export function who(q) {
	const t = token(q), s = t && W().sessions[sha(t)];
	if (!s || s.until < Date.now()) return null;
	if (s.role === 'owner') return { role: 'owner', name: 'Besitzer' };
	const m = W().mods.find(m => m.id === s.id); // rausgeworfen heißt sofort draußen
	return m ? { role: 'mod', name: m.name } : null;
}

// ------------------------------------------------------------ Passwort
const hash = async (pw, salt) => (await scrypt(pw.normalize('NFC'), Buffer.from(salt, 'hex'), 64, { N: 32768, maxmem: 64 << 20 })).toString('hex');
async function setPw(pw) {
	pw = String(pw ?? '');
	if (pw.length < 8) throw Error('Nimm mindestens 8 Zeichen');
	if (pw.length > 200) throw Error('Das ist zu lang');
	const salt = crypto.randomBytes(16).toString('hex');
	W().pw = { salt, hash: await hash(pw, salt) };
	W().sessions = {};
	save();
}
let wrong = 0, lock = 0, busy = false;
async function check(pw) {
	if (Date.now() < lock) throw Error(`Zu oft falsch. Warte noch ${Math.ceil((lock - Date.now()) / 1000)} Sekunden`);
	if (busy) throw Error('Einen Moment noch');
	busy = true;
	try {
		const a = Buffer.from(await hash(String(pw ?? '').slice(0, 200), W().pw.salt), 'hex');
		if (crypto.timingSafeEqual(a, Buffer.from(W().pw.hash, 'hex'))) { wrong = 0; return; }
	} finally { busy = false; }
	if (++wrong >= 5) { lock = Date.now() + Math.min(900, 30 * 2 ** (wrong - 5)) * 1000; note('zugang', `${wrong} Mal falsches Passwort auf der Website`); }
	throw Error('Das Passwort stimmt nicht');
}
/** Passwort vergessen: Die Datei legt nur an, wer an diesem PC sitzt (Henriizz-Bot-Passwort-vergessen.bat). */
function forgot() {
	if (!fs.existsSync(RESET)) return;
	fs.unlinkSync(RESET);
	W().pw = null; W().sessions = {}; wrong = lock = 0;
	save();
	note('zugang', 'Das Passwort wurde zurückgesetzt');
}
/** Was die Anmeldeseite wissen darf. */
export function gate() {
	forgot();
	return { neu: !W().pw, twitch: !!db.twitch.clientId && W().mods.length > 0 };
}

// ------------------------------------------------------------ Mods mit Twitch
const wait = new Map();
export const LOGIN = {
	async neu(b) { forgot(); if (W().pw) throw Error('Es gibt schon ein Passwort'); await setPw(b.pw); note('zugang', 'Passwort festgelegt'); return { cookie: open({ role: 'owner' }) }; },
	async pw(b) { forgot(); if (!W().pw) throw Error('Leg zuerst ein Passwort fest'); await check(b.pw); return { cookie: open({ role: 'owner' }) }; },
	async twitch() {
		if (!gate().twitch) throw Error('Hier sind noch keine Mods freigeschaltet');
		for (const [k, v] of wait) if (v.until < Date.now()) wait.delete(k);
		if (wait.size >= 20) throw Error('Gerade melden sich zu viele an. Versuch es gleich noch mal');
		const id = crypto.randomBytes(24).toString('base64url'), d = await tw.device();
		wait.set(id, { ...d, until: Date.now() + 600000 });
		return { id, code: d.code, url: d.url };
	},
	async fertig(b) {
		const d = wait.get(String(b.id));
		if (!d || d.until < Date.now()) throw Error('Die Zeit ist um. Fang noch mal an');
		const u = await d.poll();
		if (!u) return { wartet: true };
		wait.delete(String(b.id));
		const m = W().mods.find(m => m.id === u.id);
		if (!m) { note('zugang', u.login + ' wollte sich anmelden, ist aber nicht freigeschaltet'); throw Error(`${u.login} ist nicht freigeschaltet. Frag den Streamer`); }
		note('zugang', m.name + ' hat sich angemeldet');
		return { cookie: open({ role: 'mod', id: m.id }) };
	},
	raus(b, q) { const t = token(q); if (t) { delete W().sessions[sha(t)]; save(); } return { cookie: `${COOKIE}=; HttpOnly; SameSite=Strict; Path=/; Max-Age=0` }; },
};
export async function addMod(name) {
	const u = await tw.find(name);
	if (u.id === db.twitch.main?.id) throw Error('Das bist du selbst. Du nimmst dein Passwort');
	if (W().mods.some(m => m.id === u.id)) throw Error(u.display_name + ' ist schon dabei');
	W().mods.push({ id: u.id, name: u.display_name });
	save();
	note('zugang', u.display_name + ' darf auf die Website');
}
export function dropMod(id) {
	const m = W().mods.find(m => m.id === id);
	if (!m) return;
	W().mods = W().mods.filter(x => x !== m);
	for (const [k, s] of Object.entries(W().sessions)) if (s.id === id) delete W().sessions[k];
	save();
	note('zugang', m.name + ' darf nicht mehr auf die Website');
}
/** Neues Passwort. Meldet alle anderen ab. */
export async function change(old, pw) { await check(old); await setPw(pw); note('zugang', 'Neues Passwort'); return open({ role: 'owner' }); }

// ------------------------------------------------------------ Was Mods dürfen. Alles, was hier nicht steht, ist für sie gesperrt.
export const MOD_DO = new Set(['say', 'hand', 'probe', 'gaStart', 'gaStop', 'gaPause', 'gaDraw', 'pollStart', 'pollStop', 'betStart', 'betEnd']);
export const modSet = p => /^(guard|events|giveaway|modhelp|clip|shoutout|ads)\.[\w.]+$|^(commands|timers)$/.test(p);
const KINDS = new Set(['schutz', 'giveaway', 'wette', 'sub', 'raid', 'clip']);
export const modView = s => {
	const { guard, commands, timers, events, giveaway, modhelp, clip, shoutout, ads } = s.set, { irc, channel, note, on } = s.twitch;
	return { set: { guard, commands, timers, events, giveaway, modhelp, clip, shoutout, ads }, log: s.log.filter(l => KINDS.has(l.kind)), chat: s.chat, twitch: { irc, channel, note, on }, ga: s.ga, poll: s.poll, bet: s.bet };
};
