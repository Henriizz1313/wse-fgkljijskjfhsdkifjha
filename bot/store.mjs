// Speichert alles vom Bot in keys/bot/daten.json. Der Ordner keys/ kommt nie ins Repo: hier stehen die Anmeldungen.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

export const HERE = path.dirname(fileURLToPath(import.meta.url));
export const ROOT = process.env.BOT_ROOT || path.dirname(HERE);
export const DIR = path.join(ROOT, 'keys', 'bot'), FILE = path.join(DIR, 'daten.json');

const DEFAULTS = {
	twitch: { clientId: '', channel: '', main: null, bot: null },
	discord: { token: '', guild: '', roleSub: '', roleMod: '', chMod: '', chGet: '', msgGet: '', msgTab: '', invite: '', vt: '' },
	web: { pw: null, sessions: {}, mods: [] }, // Passwort (nur als Fingerabdruck), angemeldete Browser, freigeschaltete Mods
	igns: {}, // Twitch-ID -> Minecraft-Name aus dem letzten Giveaway
	ki: { key: '', day: null }, // Claude-Schlüssel und Verbrauch von heute
	server: { ch: { give: '', welcome: '', ticket: '', twitch: '', youtube: '', open: '', closed: '', log: '', clip: '', voice: '', lfg: '' }, clipMade: false, made: { voice: false, lfg: false }, voice: {}, lfg: {}, msgLfg: '', cases: {}, stars: { n: 0, sum: 0 }, role: { member: '', bots: '', pingTwitch: '', pingYoutube: '', pingGive: '' }, stats: {}, msgTicket: '', gives: [], tickets: {}, live: { id: '', ch: '', msg: '', end: 0 }, yt: { id: '', name: '', seen: [] } },
	people: {}, // Discord-ID -> wer das ist, Twitch, Minecraft-Name, Key
	set: {
		guard: {
			on: true, vip: true, sub: false,
			words: [
				{ text: 'cheap viewers', whole: false, act: 'ban', secs: 600 },
				{ text: 'best viewers', whole: false, act: 'ban', secs: 600 },
				{ text: 'buy followers', whole: false, act: 'ban', secs: 600 },
			],
			links: { on: false, act: 'delete', secs: 60, allow: ['twitch.tv', 'youtube.com', 'youtu.be', 'discord.gg'] },
			caps: { on: false, act: 'delete', secs: 60, max: 80 },
			repeat: { on: false, act: 'timeout', secs: 60, max: 4 },
			emotes: { on: false, act: 'delete', secs: 60, max: 12 },
			long: { on: false, act: 'delete', secs: 60, max: 400 },
			strikes: { on: false, max: 3 },
			tell: false,
		},
		commands: [
			{ name: '!discord', text: 'Komm auf unseren Discord: {discord}', cd: 15, role: 'alle' },
			{ name: '!mod', text: '@{user} Die Henriizz Mod bekommst du als Sub: Geh auf den Discord in den Kanal mod-holen und drück den Knopf. {discord}', cd: 15, role: 'alle' },
		],
		clip: { on: true, role: 'alle', cd: 30, secs: 30, discord: true },
		timers: [],
		events: {
			sub: { on: true, text: 'Danke für den Sub, @{user}! Hol dir die Henriizz Mod auf dem Discord im Kanal mod-holen: {discord}' },
			gift: { on: true, text: 'Danke @{user} für den verschenkten Sub an @{an}!' },
			raid: { on: true, text: 'Willkommen an alle {zahl} Leute von @{user}!' },
			linked: { on: true, text: '@{user} ist verbunden. Schau in deine Discord-Nachrichten!' },
		},
		giveaway: { mode: 'rad', farben: 'bunt', word: '!giveaway', prize: '', secs: 120, min: 2, auto: false, subOnly: false, recent: 3, luck: { follower: 1, sub: 2, vip: 2, mod: 1 }, banned: [], winners: [] },
		discord: {
			roles: { sub: 'Sub', mod: 'Early Access Mod' }, channels: { mod: 'mod', get: 'mod-holen' },
			take: false,
			hello: 'Danke für deinen Sub! Du bekommst jetzt die **Henriizz Mod**. Drück auf den Knopf und beantworte 3 kurze Fragen, dann schicke ich dir deinen Key, die Mod und die Anleitung.',
			get: 'Du bist Sub auf Twitch? Dann bekommst du hier die **Henriizz Mod** mit deinem eigenen Key.\n\nDrück auf den Knopf. Du bekommst eine Zahl, die du einmal in den Twitch-Chat schreibst. So sieht der Bot, dass du es wirklich bist.',
		},
		server: {
			on: false, auto: true, stats: true, youtube: true, live: { on: true }, voice: { on: true }, lfg: { on: true }, guard: { on: true, hours: 24 },
			welcome: { on: true, title: 'Willkommen, {name}!', text: 'Schön, dass du da bist. Du bist Mitglied Nummer **{zahl}**.' },
			skin: true,
			ticket: { on: true, ai: true, stars: true, title: 'Brauchst du Hilfe?', text: 'Such dir unten aus, worum es geht. Dann öffnet sich ein Kanal, den nur du und das Team sehen.', topics: 'Frage, Problem mit der Mod, Gewinn abholen, Bewerbung, Partner, Sonstiges' },
		},
		ki: { model: 'claude-opus-5-6', max: 200, wissen: '', local: true, localModel: 'gemma4:e4b' },
		shoutout: { on: true, min: 3 },
		subgoal: { goal: 10, text: 'SUBS' }, // Anzeige für OBS
		szenen: { // Start- und Pausen-Bild für OBS
			start: { bild: 'eis', titel: 'GLEICH GEHT ES LOS', min: 10, auto: true, ende: 'ES GEHT LOS', letzte: true },
			pause: { bild: 'eis', titel: 'KURZE PAUSE', was: 'clips', yt: '', folge: 'zufall', ton: true, letzte: true },
			letzte: { bild: 'eis' },
			tafeln: { bild: 'eis', mod: 'Die Henriizz Mod ist meine eigene Mod für Minecraft. Du bekommst sie als Sub: Geh auf den Discord in den Kanal mod-holen und drück den Knopf. {discord}', discord: 'Komm auf unseren Discord! Da gibt es Giveaways, Hilfe zur Mod und Leute zum Mitspielen. {discord}', ich: 'Ich bin Henriizz. Ich streame Minecraft und baue meine eigene Mod.', regeln: '1. Seid nett zueinander.\n2. Kein Spam und keine Werbung.\n3. Keine Beleidigungen.\n4. Hört auf die Mods.' },
		},
		ads: { on: true, secs: 60, text: 'In {zeit} kommt Werbung ({dauer}). Bleib da, gleich geht es weiter!' },
		modhelp: {
			hint: true, min: 30, text: 'Du willst die Henriizz Mod? Mach einen Sub, geh auf den Discord in den Kanal mod-holen und drück den Knopf. Dann bekommst du deinen Key, die Mod und eine Anleitung: {discord}',
			on: true, cd: 20,
			get: '@{user} Die Henriizz Mod bekommst du als Sub: Geh auf den Discord in den Kanal mod-holen, drück auf „Mod holen“ und schreib die Zahl mit !link hier in den Chat. Dann kommen Key, Mod und Anleitung per Nachricht: {discord}',
			what: '@{user} Das ist die Henriizz Mod, meine eigene Mod für Minecraft. Drin sind zum Beispiel Styles, Cosmetics, 3D-Modelle, Emotes, Giveaways, Auktionen und Holo-TV. Als Sub bekommst du sie im Discord im Kanal mod-holen: {discord}',
			features: '@{user} In der Mod gibt es {anzahl} Module, zum Beispiel Styles, Cosmetics, 3D-Modelle, Emotes, Auktion, Giveaways, Holo-TV, Telefon, Soundboard, Creamy Keys, Crosshair Studio und Custom Sky.',
			price: '@{user} Kaufen kann man die Mod nicht. Du bekommst sie als Sub dazu, im Discord im Kanal mod-holen: {discord}',
			version: '@{user} Die Mod läuft mit Minecraft Java 1.21.11 und Fabric, auch im One Client oder Prism. Auf Bedrock, Handy und Konsole geht sie nicht.',
			others: '@{user} Ich spiele mit meiner eigenen Mod, der Henriizz Mod. Welche anderen Mods ich sonst noch drin habe, fragst du mich am besten direkt im Stream.',
			unknown: '@{user} Das weiß ich gerade nicht genau. Frag mich das direkt im Stream oder mach auf dem Discord ein Ticket auf: {discord}',
			allowed: '@{user} Ob die Mod erlaubt ist, entscheidet der Server, auf dem du spielst. Schau dort in die Regeln.',
		},
		game: { winner: true, start: true, owner: 'Henriizz' },
	},
};

const isObj = o => o && typeof o === 'object' && !Array.isArray(o);
const merge = (d, o) => {
	if (!isObj(d)) return o === undefined ? d : o;
	const r = { ...d };
	if (isObj(o)) for (const k of Object.keys(o)) r[k] = k in d ? merge(d[k], o[k]) : o[k];
	return r;
};

let loaded;
if (fs.existsSync(FILE)) loaded = JSON.parse(fs.readFileSync(FILE, 'utf8')); // kaputte Datei: lieber laut aufhören als überschreiben
export const db = merge(structuredClone(DEFAULTS), loaded);

export function flush() {
	fs.mkdirSync(DIR, { recursive: true });
	fs.writeFileSync(FILE + '.neu', JSON.stringify(db, null, 1));
	fs.renameSync(FILE + '.neu', FILE);
}
let timer;
export function save() {
	clearTimeout(timer);
	timer = setTimeout(flush, 200);
}

/** Ändert eine Einstellung. Nur vorhandene Felder mit passender Art. */
export function setting(p, v) {
	const parts = String(p).split('.');
	let d = DEFAULTS.set, o = db.set;
	for (let i = 0; i < parts.length; i++) {
		if (!isObj(d) || !Object.hasOwn(d, parts[i])) throw Error('Diese Einstellung gibt es nicht');
		if (i < parts.length - 1) { d = d[parts[i]]; o = o[parts[i]]; continue; }
		const t = d[parts[i]];
		if (Array.isArray(t) !== Array.isArray(v) || typeof t !== typeof v || isObj(t) || (typeof v === 'number' && !Number.isFinite(v))) throw Error('Das passt hier nicht');
		o[parts[i]] = typeof v === 'string' ? v.slice(0, p === 'ki.wissen' ? 8000 : 1500) : v;
	}
	save();
}

export const log = []; // was der Bot gemacht hat, neueste zuletzt
let n = Date.now();
export function note(kind, text) {
	log.push({ id: ++n, at: Date.now(), kind, text });
	if (log.length > 200) log.shift();
}
