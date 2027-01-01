// Keys erstellen, sperren und freigeben. Benutzt dieselben Werkzeuge wie Keys-verwalten.bat.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { execFile } from 'node:child_process';
import { ROOT } from './store.mjs';

const JAVA_HOME = process.env.BOT_JAVA || 'C:\\Program Files\\Eclipse Adoptium\\jdk-25.0.5.10002-hotspot';
const SH = process.env.BOT_SH || 'C:\\Program Files\\Git\\bin\\sh.exe';
const file = f => path.join(ROOT, 'keys', f);
const lines = f => fs.existsSync(file(f)) ? fs.readFileSync(file(f), 'utf8').split(/\r?\n/).filter(l => l.trim()) : [];
export const NAME = /^\w{3,16}$/;

/** Wie Blocked.mark in der Mod. */
function mark(name, key) {
	const serial = Buffer.from(key.slice(3), 'base64url').subarray(0, 4).toString('base64url');
	return crypto.createHash('sha256').update(`HZSPERRE:${name.trim().toLowerCase()}:${serial}`).digest('hex').slice(0, 32);
}

/** Jeder Minecraft-Name einmal, mit dem neuesten Key. */
export function list() {
	const off = new Set(lines('gesperrt.txt').map(l => l.split(' ')[0])), m = new Map();
	for (const l of lines('keys.txt')) {
		const p = l.trim().split(/\s+/);
		if (p.length < 4 || !p[3].startsWith('HZ-')) continue;
		m.set(p[2].toLowerCase(), { name: p[2], key: p[3], date: p[0], locked: off.has(mark(p[2], p[3])) });
	}
	return [...m.values()];
}
export const find = name => list().find(k => k.name.toLowerCase() === String(name).toLowerCase());

// Eins nach dem anderen, sonst kommen sich zwei Uploads in die Quere
let chain = Promise.resolve();
const queue = f => chain = chain.then(f, f);
const run = (cmd, args) => new Promise((ok, no) => execFile(cmd, args, {
	cwd: ROOT, windowsHide: true, timeout: 90000, env: { ...process.env, JAVA_HOME, JAVA_TOOL_OPTIONS: '', GCM_INTERACTIVE: 'never', GIT_TERMINAL_PROMPT: '0' },
}, (e, out, err) => e ? no(Error((String(out) + err).trim().split('\n').pop() || e.message)) : ok(String(out))));

export const create = name => queue(async () => {
	if (!NAME.test(name)) throw Error('Das ist kein Minecraft-Name');
	const old = find(name);
	if (old) return old;
	await run(path.join(JAVA_HOME, 'bin', 'java'), ['tools/KeyGen.java', name]);
	const k = find(name);
	if (!k) throw Error('Der Key wurde nicht erstellt');
	return k;
});

/** Sperrt oder entsperrt und lädt die Sperrliste hoch. Wirkt bei den Spielern nach höchstens etwa 10 Minuten. */
export const lock = (name, on) => queue(async () => {
	const k = find(name);
	if (!k) throw Error('Zu dem Namen gibt es keinen Key');
	try {
		if (k.locked !== on) await run(SH, ['tools/sperren.sh', on ? 'sperren' : 'frei', k.name]);
	} catch (e) {
		if (find(name).locked !== on) throw e;
		// Die Liste ist geschrieben, nur das Hochladen hat nicht geklappt
		await new Promise(r => setTimeout(r, 3000));
		await run(SH, ['-c', 'git add sperren.json; git diff --cached --quiet -- sperren.json || git commit -qm "Sperrliste aktualisiert" -- sperren.json; git push -q origin main'])
			.catch(() => { throw Error('Gemerkt, aber das Hochladen hat nicht geklappt. Prüf dein Internet und sperr oder entsperr danach noch mal jemanden.'); });
	}
	return find(name);
});

/** Download der zuletzt freigegebenen Mod. */
export function release() {
	try {
		const u = JSON.parse(fs.readFileSync(path.join(ROOT, 'update.json'), 'utf8'));
		return { version: u.version, url: u.url, size: u.size, sha: u.sha256 };
	} catch { return { version: '?', url: '', size: 0, sha: '' }; }
}
