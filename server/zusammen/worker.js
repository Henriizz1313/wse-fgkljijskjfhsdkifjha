// HenriizzMod „Zusammen gucken“: reicht Einladungen und den Stand vom Video weiter.
// Wer steuert, entscheidet der Server: Einen Stand nimmt er nur vom Besitzer und schickt ihn nur an Leute, die er eingeladen hat.
// Weitergegeben wird nur, was in stand() steht (Video-Nummer, Zeit, Pause, Platz), nie eine Adresse, ein Titel oder ein Konto. Gespeichert wird nichts.
const PUBLIC_KEY = "MCowBQYDK2VwAyEAgggJfR2GnSPcBH8ZpWHdkzJ0ShqIXU/cnpNu01eT85g=";
const NAME = /^[A-Za-z0-9_]{2,16}$/;
const MAX_GUESTS = 10;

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
		const msg = new TextEncoder().encode("HZ1:" + name.toLowerCase() + ":" + b64url(serial));
		return await crypto.subtle.verify({ name: "Ed25519" }, pubKey, sig, msg);
	} catch (e) {
		return false;
	}
}

const num = (v, lo, hi) => typeof v === "number" && isFinite(v) ? Math.max(lo, Math.min(hi, v)) : 0;

/** Nur diese Felder gehen weiter, alles andere fällt weg. */
export function stand(m) {
	return {
		v: typeof m.v === "string" && /^[A-Za-z0-9_-]{11}$/.test(m.v) ? m.v : "",
		sec: num(m.sec, 0, 1e6),
		p: m.p !== false,
		r: num(m.r, 0.25, 4) || 1,
		on: m.on === true,
		fx: m.fx === true,
		x: num(m.x, -3.1e7, 3.1e7), y: num(m.y, -1e4, 1e4), z: num(m.z, -3.1e7, 3.1e7),
		s: num(m.s, 0.4, 8) || 1.7,
		d: typeof m.d === "string" && /^[a-z0-9_.:\/-]{1,64}$/.test(m.d) ? m.d : "",
	};
}

export default {
	async fetch(req, env) {
		if (req.headers.get("upgrade") !== "websocket") return new Response("HenriizzMod", { status: 200 });
		const name = req.headers.get("x-hz-name") || "", key = req.headers.get("x-hz-key") || "";
		if (!NAME.test(name) || !(await verify(name, key))) return new Response("Key passt nicht", { status: 403 });
		return env.RAUM.get(env.RAUM.idFromName("alle")).fetch(req);
	},
};

/**
 * Hält alle Verbindungen. Zu jeder gehört ein kleiner Zettel: name, inv (von mir eingeladen), host (bei wem ich gucke), st (mein letzter Stand).
 * Der Zettel hängt an der Verbindung, damit der Server zwischendurch schlafen kann.
 */
export class Raum {
	constructor(ctx) {
		this.ctx = ctx;
		this.rate = new Map();
		ctx.setWebSocketAutoResponse(new WebSocketRequestResponsePair("ping", "pong"));
	}

	async fetch(req) {
		const name = req.headers.get("x-hz-name"), id = name.toLowerCase();
		// dasselbe Konto noch mal: die alte Verbindung geht zu
		for (const old of this.ctx.getWebSockets(id)) {
			this.gone(old);
			try {
				old.close(4001, "neu verbunden");
			} catch (e) {}
		}
		const [client, server] = Object.values(new WebSocketPair());
		this.ctx.acceptWebSocket(server, [id]);
		server.serializeAttachment({ name, inv: [], host: "", st: null });
		this.send(server, { t: "ok" });
		return new Response(null, { status: 101, webSocket: client });
	}

	find(name) {
		return this.ctx.getWebSockets(String(name).toLowerCase()).find(w => !w.deserializeAttachment()?.off);
	}

	guests(id) {
		return this.ctx.getWebSockets().filter(w => w.deserializeAttachment()?.host === id);
	}

	send(ws, o) {
		try {
			ws?.send(JSON.stringify(o));
		} catch (e) {}
	}

	/** Höchstens 60 Nachrichten in 10 Sekunden. */
	flood(ws) {
		const now = Date.now(), r = this.rate.get(ws);
		if (!r || now - r.at > 10_000) {
			this.rate.set(ws, { at: now, n: 1 });
			return false;
		}
		return ++r.n > 60;
	}

	webSocketMessage(ws, text) {
		if (typeof text !== "string" || text.length > 700 || this.flood(ws)) return;
		let m;
		try {
			m = JSON.parse(text);
		} catch (e) {
			return;
		}
		if (!m || typeof m !== "object") return;
		const me = ws.deserializeAttachment(), id = me.name.toLowerCase();
		if (me.off) return;
		const who = typeof m.n === "string" && NAME.test(m.n) ? m.n.toLowerCase() : "";
		switch (m.t) {
			case "invite": {
				if (!who || who === id || me.host) return;
				if (!me.inv.includes(who) && me.inv.length >= MAX_GUESTS) return this.send(ws, { t: "full", n: m.n });
				const to = this.find(who);
				if (!to) return this.send(ws, { t: "missing", n: m.n });
				if (!me.inv.includes(who)) {
					me.inv.push(who);
					ws.serializeAttachment(me);
				}
				this.send(to, { t: "invite", n: me.name });
				return;
			}
			case "join": {
				const host = who && this.find(who), h = host && host.deserializeAttachment();
				if (!h || !h.inv.includes(id)) return this.send(ws, { t: "end", n: m.n });
				// ein Zuschauer kann nicht gleichzeitig selbst zeigen
				if (me.host && me.host !== who) this.leave(ws, me);
				this.stop(ws, me);
				me.host = who;
				ws.serializeAttachment(me);
				this.send(host, { t: "joined", n: me.name });
				if (h.st) this.send(ws, { t: "state", n: h.name, ...h.st });
				return;
			}
			case "no": {
				const host = who && this.find(who), h = host && host.deserializeAttachment();
				if (!h || !h.inv.includes(id)) return;
				h.inv = h.inv.filter(n => n !== id);
				host.serializeAttachment(h);
				this.send(host, { t: "no", n: me.name });
				return;
			}
			case "leave":
				return this.leave(ws, me);
			case "kick": {
				if (!who) return;
				me.inv = me.inv.filter(n => n !== who);
				ws.serializeAttachment(me);
				const g = this.find(who), a = g && g.deserializeAttachment();
				if (a && a.host === id) {
					a.host = "";
					g.serializeAttachment(a);
				}
				this.send(g, { t: "end", n: me.name });
				return;
			}
			case "stop":
				return this.stop(ws, me);
			case "state": {
				// wer bei jemandem zuschaut, steuert nichts
				if (me.host || !me.inv.length) return;
				me.st = stand(m);
				ws.serializeAttachment(me);
				for (const g of this.guests(id)) this.send(g, { t: "state", n: me.name, ...me.st });
			}
		}
	}

	leave(ws, me) {
		if (!me.host) return;
		const host = this.find(me.host), h = host && host.deserializeAttachment(), id = me.name.toLowerCase();
		me.host = "";
		ws.serializeAttachment(me);
		if (!h) return;
		h.inv = h.inv.filter(n => n !== id);
		host.serializeAttachment(h);
		this.send(host, { t: "left", n: me.name });
	}

	/** Besitzer hört auf: alle Zuschauer und offenen Einladungen beenden. */
	stop(ws, me) {
		const id = me.name.toLowerCase(), inv = me.inv;
		me.inv = [];
		me.st = null;
		ws.serializeAttachment(me);
		for (const n of inv) {
			const g = this.find(n), a = g && g.deserializeAttachment();
			if (a && a.host === id) {
				a.host = "";
				g.serializeAttachment(a);
			}
			this.send(g, { t: "end", n: me.name });
		}
	}

	gone(ws) {
		this.rate.delete(ws);
		const me = ws.deserializeAttachment();
		if (!me || me.off) return;
		this.leave(ws, me);
		this.stop(ws, me);
		me.off = true;
		ws.serializeAttachment(me);
	}

	webSocketClose(ws) {
		this.gone(ws);
		try {
			ws.close();
		} catch (e) {}
	}

	webSocketError(ws) {
		this.gone(ws);
	}
}
