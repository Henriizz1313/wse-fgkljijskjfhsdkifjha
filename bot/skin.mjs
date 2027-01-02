// Minecraft-Skins: holen (direkt von Mojang, NameMC lässt keine Bots rein und zeigt dieselben Skins), lesen und als Figur malen.
import zlib from 'node:zlib';

const NAMES = process.env.BOT_MOJANG || 'https://api.mojang.com', NAMES2 = process.env.BOT_MOJANG || 'https://api.minecraftservices.com', SESSION = process.env.BOT_MOJANG || 'https://sessionserver.mojang.com', FILES = process.env.BOT_MOJANG || 'https://textures.minecraft.net';
const get = u => fetch(u, { signal: AbortSignal.timeout(8000) });
const SIG = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);

// ------------------------------------------------------------ PNG
const CRC = Int32Array.from({ length: 256 }, (_, n) => { for (let k = 0; k < 8; k++) n = n & 1 ? 0xEDB88320 ^ n >>> 1 : n >>> 1; return n; });
const crc = b => { let c = -1; for (const x of b) c = CRC[(c ^ x) & 255] ^ c >>> 8; return (c ^ -1) >>> 0; };
export function encode(w, h, px) {
	const raw = Buffer.alloc((w * 4 + 1) * h), part = (t, d) => { const b = Buffer.alloc(d.length + 12); b.writeUInt32BE(d.length); b.write(t, 4, 'latin1'); d.copy(b, 8); b.writeUInt32BE(crc(b.subarray(4, d.length + 8)), d.length + 8); return b; };
	for (let y = 0; y < h; y++) Buffer.from(px.buffer, px.byteOffset + y * w * 4, w * 4).copy(raw, y * (w * 4 + 1) + 1);
	const head = Buffer.alloc(13); head.writeUInt32BE(w); head.writeUInt32BE(h, 4); head[8] = 8; head[9] = 6;
	return Buffer.concat([SIG, part('IHDR', head), part('IDAT', zlib.deflateSync(raw)), part('IEND', Buffer.alloc(0))]);
}
export function decode(b) {
	if (b.length > 200000 || !b.subarray(0, 8).equals(SIG)) throw Error('Das ist kein PNG');
	let w, h, bits, type, pal, trns; const data = [];
	for (let i = 8; i + 8 <= b.length;) {
		const n = b.readUInt32BE(i), t = b.toString('latin1', i + 4, i + 8), d = b.subarray(i + 8, i + 8 + n);
		if (t === 'IHDR') { w = d.readUInt32BE(0); h = d.readUInt32BE(4); bits = d[8]; type = d[9]; if (d[12] || w !== 64 || h !== 64 && h !== 32) throw Error('Unbekannte Größe'); } else if (t === 'PLTE') pal = d; else if (t === 'tRNS') trns = d; else if (t === 'IDAT') data.push(d);
		i += n + 12;
	}
	const ch = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[type];
	if (!ch || bits > 8 || bits < 8 && ch > 1) throw Error('Unbekanntes Bild');
	const line = Math.ceil(w * ch * bits / 8), bpp = Math.max(1, ch * bits >> 3), raw = zlib.inflateSync(Buffer.concat(data), { maxOutputLength: (line + 1) * h }), px = new Uint8Array(w * h * 4);
	let prev = new Uint8Array(line);
	for (let y = 0; y < h; y++) {
		const f = raw[y * (line + 1)], cur = Uint8Array.from(raw.subarray(y * (line + 1) + 1, (y + 1) * (line + 1)));
		for (let x = 0; x < line; x++) {
			const a = x >= bpp ? cur[x - bpp] : 0, u = prev[x], c = x >= bpp ? prev[x - bpp] : 0, p = a + u - c, pa = Math.abs(p - a), pb = Math.abs(p - u), pc = Math.abs(p - c);
			cur[x] += f === 1 ? a : f === 2 ? u : f === 3 ? a + u >> 1 : f === 4 ? pa <= pb && pa <= pc ? a : pb <= pc ? u : c : 0;
		}
		for (let x = 0; x < w; x++) {
			const o = (y * w + x) * 4, i = x * ch, v = bits === 8 ? cur[i] : cur[x * bits >> 3] >> 8 - bits - x * bits % 8 & (1 << bits) - 1, g = bits === 8 ? v : v * 255 / ((1 << bits) - 1);
			if (type === 3) px.set([pal[v * 3], pal[v * 3 + 1], pal[v * 3 + 2], trns && v < trns.length ? trns[v] : 255], o);
			else if (ch < 3) px.set([g, g, g, ch === 2 ? cur[i + 1] : 255], o);
			else px.set([cur[i], cur[i + 1], cur[i + 2], ch === 4 ? cur[i + 3] : 255], o);
		}
		prev = cur;
	}
	return { w, h, px };
}

// ------------------------------------------------------------ Skin holen
const seen = new Map(), wait = [];
let busy = 0;
/** Höchstens drei gleichzeitig, sonst sperrt Mojang für ein paar Minuten. */
const turn = async f => { if (busy >= 3) await new Promise(r => wait.push(r)); else busy++; try { return await f(); } finally { const n = wait.shift(); if (n) n(); else busy--; } };
/** { name, png, slim, img }, null = den Spieler gibt es nicht. 10 Minuten gemerkt. */
export function load(name) {
	if (!/^\w{3,16}$/.test(name)) return Promise.resolve(null);
	const k = name.toLowerCase(), old = seen.get(k);
	if (old && Date.now() - old.at < 600000) return old.p;
	if (seen.size > 500) seen.delete(seen.keys().next().value);
	const p = turn(async () => {
		let a = await get(`${NAMES}/users/profiles/minecraft/${name}`).catch(() => null);
		if (!a || !a.ok && a.status !== 404 && a.status !== 204) a = await get(`${NAMES2}/minecraft/profile/lookup/name/${name}`); // der zweite Weg von Mojang
		if (a.status === 404 || a.status === 204) return null;
		if (!a.ok) throw Error('Mojang antwortet gerade nicht');
		const u = await a.json();
		if (!/^[0-9a-f]{32}$/i.test(u.id)) throw Error('Mojang antwortet gerade nicht');
		const s = await get(`${SESSION}/session/minecraft/profile/${u.id}`);
		if (!s.ok) throw Error('Mojang antwortet gerade nicht');
		const t = JSON.parse(Buffer.from((await s.json()).properties.find(x => x.name === 'textures').value, 'base64')).textures.SKIN;
		if (!t) return { name: u.name, none: true };
		const hash = /\/texture\/([0-9a-f]+)$/.exec(t.url)?.[1], f = hash && await get(`${FILES}/texture/${hash}`);
		if (!f?.ok) throw Error('Der Skin ist gerade nicht da');
		const png = Buffer.from(await f.arrayBuffer());
		return { name: u.name, png, slim: t.metadata?.model === 'slim', img: decode(png) };
	});
	seen.set(k, { at: Date.now(), p });
	p.catch(() => seen.delete(k));
	return p;
}
/** Nur das Gesicht mit Hut, 8 mal 8 Punkte groß gezogen. */
export function face(s) {
	const n = 8, px = new Uint8Array(64 * 64 * 4);
	for (let y = 0; y < 64; y++) for (let x = 0; x < 64; x++) {
		const at = (u, v) => s.img.px.subarray((v * 64 + u) * 4, (v * 64 + u) * 4 + 4), a = at(8 + (x / n | 0), 8 + (y / n | 0)), b = at(40 + (x / n | 0), 8 + (y / n | 0)), c = b[3] > 127 ? b : a;
		px.set([c[0], c[1], c[2], 255], (y * 64 + x) * 4);
	}
	return encode(64, 64, px);
}

// ------------------------------------------------------------ Figur malen: links von vorne, rechts von hinten
export function figure(s) {
	const A = 2, W = 760 * A, H = 640 * A, buf = new Uint8Array(W * H * 4), depth = new Float32Array(W * H).fill(-1e9), tex = s.img.px, old = s.img.h === 32, k = 17 * A, pitch = .22;
	const arm = s.slim ? 3 : 4, B = [ // u, v, Breite, Höhe, Tiefe, links, unten, dicker, gespiegelt
		[0, 0, 8, 8, 8, -4, 24, 0], [16, 16, 8, 12, 4, -4, 12, 0], [40, 16, arm, 12, 4, -4 - arm, 12, 0], [0, 16, 4, 12, 4, -4, 0, 0],
		...(old ? [[40, 16, arm, 12, 4, 4, 12, 0, 1], [0, 16, 4, 12, 4, 0, 0, 0, 1]] : [[32, 48, arm, 12, 4, 4, 12, 0], [16, 48, 4, 12, 4, 0, 0, 0], [16, 32, 8, 12, 4, -4, 12, .28], [40, 32, arm, 12, 4, -4 - arm, 12, .25], [0, 32, 4, 12, 4, -4, 0, .22], [48, 48, arm, 12, 4, 4, 12, .25], [0, 48, 4, 12, 4, 0, 0, .22]]),
		[32, 0, 8, 8, 8, -4, 24, .5],
	];
	// Bei ganz alten Skins ist der Hut manchmal einfarbig gefüllt: dann weglassen
	if (old) { let solid = true; for (let y = 0; y < 16 && solid; y++) for (let x = 32; x < 64; x++) if (tex[(y * 64 + x) * 4 + 3] < 128) { solid = false; break; } if (solid) B.pop(); }
	for (const [yaw, cx] of [[.5, W * .28], [Math.PI + .5, W * .72]]) {
		const cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
		const turnIt = ([x, y, z]) => { const a = x * cy + z * sy, c = -x * sy + z * cy; return [a, y * cp - c * sp, y * sp + c * cp]; };
		for (const [u, v, w, h, d, x0, y0, g, mir] of B) {
			const x = x0 - g, X = x0 + w + g, y = y0 - g, Y = y0 + h + g, z = -d / 2 - g, Z = d / 2 + g;
			for (const [tu, tv, tw, th, o, a, b] of [ // Ecke, nach rechts, nach unten
				[u + d, v + d, w, h, [x, Y, Z], [X - x, 0, 0], [0, y - Y, 0]], [u + 2 * d + w, v + d, w, h, [X, Y, z], [x - X, 0, 0], [0, y - Y, 0]],
				[u, v + d, d, h, [x, Y, z], [0, 0, Z - z], [0, y - Y, 0]], [u + d + w, v + d, d, h, [X, Y, Z], [0, 0, z - Z], [0, y - Y, 0]],
				[u + d, v, w, d, [x, Y, z], [X - x, 0, 0], [0, 0, Z - z]],
			]) {
				const O = turnIt([o[0], o[1] - 16, o[2]]), P = turnIt(a), Q = turnIt(b), px = cx + O[0] * k, py = H / 2 - O[1] * k, ax = P[0] * k, ay = -P[1] * k, bx = Q[0] * k, by = -Q[1] * k, det = ax * by - ay * bx;
				if (Math.abs(det) < 1e-6 || !g && det < 0) continue;
				const nz = Math.abs(det) / (k * k * Math.hypot(...a) * Math.hypot(...b)), light = a[2] ? .62 + .2 * nz : b[2] ? 1.08 : .8 + .2 * nz;
				const xs = [px, px + ax, px + bx, px + ax + bx], ys = [py, py + ay, py + by, py + ay + by];
				for (let sy2 = Math.max(0, Math.floor(Math.min(...ys))); sy2 <= Math.min(H - 1, Math.ceil(Math.max(...ys))); sy2++) for (let sx = Math.max(0, Math.floor(Math.min(...xs))); sx <= Math.min(W - 1, Math.ceil(Math.max(...xs))); sx++) {
					const qx = sx + .5 - px, qy = sy2 + .5 - py, m = (qx * by - qy * bx) / det, n = (ax * qy - ay * qx) / det;
					if (m < 0 || n < 0 || m >= 1 || n >= 1) continue;
					const e = sy2 * W + sx, zz = O[2] + P[2] * m + Q[2] * n;
					if (zz <= depth[e]) continue;
					const t = ((tv + (n * th | 0)) * 64 + tu + ((mir ? 1 - m - 1e-9 : m) * tw | 0)) * 4;
					if (g && tex[t + 3] < 128) continue;
					depth[e] = zz;
					for (let c = 0; c < 3; c++) buf[e * 4 + c] = Math.min(255, tex[t + c] * light);
					buf[e * 4 + 3] = 255;
				}
			}
		}
	}
	// Doppelt so groß gemalt und verkleinert, damit die Kanten glatt sind
	const w = W / A, h = H / A, out = new Uint8Array(w * h * 4);
	for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
		let r = 0, g = 0, b = 0, n = 0;
		for (const e of [(y * A) * W + x * A, (y * A) * W + x * A + 1, (y * A + 1) * W + x * A, (y * A + 1) * W + x * A + 1]) if (buf[e * 4 + 3]) { r += buf[e * 4]; g += buf[e * 4 + 1]; b += buf[e * 4 + 2]; n++; }
		if (n) out.set([r / n, g / n, b / n, n * 255 / 4], (y * w + x) * 4);
	}
	return encode(w, h, out);
}
