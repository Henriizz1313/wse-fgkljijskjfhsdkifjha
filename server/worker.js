// HenriizzMod Online: Mod-Nutzer melden sich regelmäßig mit Name, Key und Cosmetics.
// Antwort: alle bekannten Mod-Nutzer mit ihren Cosmetics und wann sie zuletzt online waren.
const PUBLIC_KEY = "MCowBQYDK2VwAyEAgggJfR2GnSPcBH8ZpWHdkzJ0ShqIXU/cnpNu01eT85g=";
const COS_FIELDS = ["cosCape", "cosWings", "cosHead", "cosEyes", "cosAura", "cosPet", "cosOverlay", "cosAcc", "iconDesign", "iconColor"];
const COS_FLAGS = ["cosHeadSpin", "cosSwordSide", "iconOn", "iconGlow"];

let pubKey;

function b64(s) {
	s = s.replace(/-/g, "+").replace(/_/g, "/");
	while (s.length % 4) s += "=";
	return Uint8Array.from(atob(s), c => c.charCodeAt(0));
}

function b64url(bytes) {
	return btoa(String.fromCharCode(...bytes)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

async function verify(name, key) {
	try {
		if (!key.startsWith("HZ-")) return false;
		const all = b64(key.slice(3));
		if (all.length !== 68) return false;
		const serial = all.slice(0, 4), sig = all.slice(4);
		pubKey ??= await crypto.subtle.importKey("spki", b64(PUBLIC_KEY), { name: "Ed25519" }, false, ["verify"]);
		const msg = new TextEncoder().encode("HZ1:" + name.trim().toLowerCase() + ":" + b64url(serial));
		return await crypto.subtle.verify({ name: "Ed25519" }, pubKey, sig, msg);
	} catch (e) {
		return false;
	}
}

function clean(cos) {
	const out = {};
	if (!cos || typeof cos !== "object") return out;
	for (const f of COS_FIELDS) if (cos[f] != null) out[f] = String(cos[f]).slice(0, f === "cosAcc" ? 400 : 40);
	for (const f of COS_FLAGS) if (cos[f] != null) out[f] = !!cos[f];
	return out;
}

function json(obj, status = 200) {
	return new Response(JSON.stringify(obj), { status, headers: { "content-type": "application/json" } });
}

export default {
	async fetch(req, env) {
		const url = new URL(req.url);
		if (req.method === "POST" && url.pathname === "/hello") {
			let body;
			try {
				body = await req.json();
			} catch (e) {
				return json({ error: "bad request" }, 400);
			}
			const name = String(body.name || "").trim(), key = String(body.key || "").trim();
			if (!/^[A-Za-z0-9_]{1,16}$/.test(name)) return json({ error: "name" }, 400);
			if (!(await verify(name, key))) return json({ error: "key" }, 403);
			const now = Date.now();
			await env.DB.prepare(
				"INSERT INTO players (name, display, cos, seen) VALUES (?1, ?2, ?3, ?4) " +
				"ON CONFLICT(name) DO UPDATE SET display = ?2, cos = ?3, seen = ?4"
			).bind(name.toLowerCase(), name, JSON.stringify(clean(body.cos)), now).run();
			const { results } = await env.DB.prepare("SELECT display, cos, seen FROM players ORDER BY seen DESC LIMIT 500").all();
			return json({ now, players: results.map(r => ({ name: r.display, seen: r.seen, cos: JSON.parse(r.cos) })) });
		}
		return new Response("HenriizzMod online", { status: 200 });
	},
};
