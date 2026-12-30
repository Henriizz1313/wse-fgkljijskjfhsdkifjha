package net.henrysmod;

import net.henrysmod.gui.BaseScreen;
import net.henrysmod.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;

/**
 * Holo-TV zusammen gucken. Der Besitzer lädt ein und steuert allein; die anderen öffnen dasselbe YouTube-Video in ihrem eigenen Browser.
 * Die Mods reden über /msg auf dem Minecraft-Server miteinander und blenden diese Zeilen im Chat aus, darum so selten wie möglich.
 * Es gehen nur Video-Nummer, Zeit, Pause und der Platz vom Hologramm raus, nie ein Bild der Seite, eine Adresse oder ein Konto.
 */
public final class Together {
	private static final long INVITE_MS = 60_000;
	/** Abstand zwischen zwei /msg, damit kein Server das für Spam hält. */
	private static final long GAP = 2000;
	/** Jeder Zuschauer kostet eigene Nachrichten. */
	public static final int MAX = 3;
	/** So nah muss das Hologramm vom Besitzer sein, damit es dort schwebt. */
	private static final double NEAR = 64;

	public enum Status {INVITED, WATCHING}

	/** Stand vom Besitzer. */
	private record Stand(String v, double sec, boolean paused, double rate, boolean on, boolean fixed, double x, double y, double z, float size, int dim, long at) {
		double now() {
			return paused ? sec : sec + (Util.getMeasuringTimeMs() - at) / 1000.0 * rate;
		}
	}

	private static final class Guest {
		private final byte[] secret = new byte[6];
		private Status status = Status.INVITED;
		private long since = Util.getMeasuringTimeMs(), seen = since;
		/** Zuletzt geschickter Stand und wie oft er schon wiederholt wurde. */
		private Stand sent;
		private int repeats;
	}

	/** Meine Gäste. */
	private static final Map<String, Guest> GUESTS = new LinkedHashMap<>();
	private static String host = "";
	private static byte[] secret = new byte[6];
	private static long hostSeen;
	private static Stand stand;
	private static String inviter = "";
	private static byte[] inviteSecret;
	private static long inviteMs;
	private static final Map<String, Long> MUTED = new HashMap<>();
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final ArrayDeque<String> OUT = new ArrayDeque<>();
	private static long sentMs;

	private Together() {
	}

	/** null = nicht eingeladen. */
	public static Status status(String n) {
		Guest g = GUESTS.get(n);
		return g == null ? null : g.status;
	}

	public static java.util.Set<String> guests() {
		return GUESTS.keySet();
	}

	public static long watching() {
		return GUESTS.values().stream().filter(g -> g.status == Status.WATCHING).count();
	}

	/** Ich gucke gerade bei jemandem mit. */
	public static boolean guest() {
		return !host.isEmpty();
	}

	public static String host() {
		return host;
	}

	public static boolean sharing() {
		return watching() > 0;
	}

	/** Nur der Besitzer steuert: meldet das und gibt true zurück, wenn ich Zuschauer bin. */
	static boolean locked() {
		if (!guest()) return false;
		Holo.say(Lang.t("Nur der Besitzer steuert das Hologramm:") + " " + host);
		return true;
	}

	/** Klicks gehen beim Zuschauer nur durch, solange seine eigene Seite etwas fragt (Cookies) oder Werbung zeigt. */
	static boolean blocked() {
		return guest() && !page.equals("klick") && !page.equals("werbung");
	}

	/** Beim Zuschauer nur das Video zeigen, nie die Seite drumherum. */
	static boolean cover() {
		return guest() && !page.equals("ok") && !page.equals("klick") && !page.equals("werbung");
	}

	// ------------------------------------------------------------ Nachrichten

	private static boolean here(String n) {
		var nh = MinecraftClient.getInstance().getNetworkHandler();
		return nh != null && nh.getPlayerList().stream().anyMatch(p -> p.getProfile().name().equalsIgnoreCase(n));
	}

	private static void send(String to, String text) {
		OUT.add("msg " + to + " " + text);
	}

	private static void send(String to, byte[] secret, int type) {
		send(to, HoloCode.write(secret, RANDOM.nextInt(256), HoloCode.Data.of(type)));
	}

	/** Chatzeile: gehört sie zum gemeinsamen Gucken? true = im Chat nicht zeigen. */
	public static boolean chat(String line, String sender) {
		Matcher m = line.contains("hztv") ? HoloCode.find(line) : null;
		if (m == null || !Config.on("holo")) return false;
		if (m.group(1).equals("0")) return invited(line, m.start(), HoloCode.secret(m.group(2)), sender);
		String body = m.group(2);
		if (guest()) {
			HoloCode.Data d = HoloCode.read(secret, body);
			if (d != null && d.type() == HoloCode.STATE) stand = new Stand(d.v(), d.sec(), d.paused(), d.rate(), d.on(), d.fixed(), d.x(), d.y(), d.z(), d.size(), d.dim(), Util.getMeasuringTimeMs());
			else if (d != null && d.type() == HoloCode.END) over("Das gemeinsame Gucken ist vorbei");
		} else for (var e : GUESTS.entrySet()) {
			HoloCode.Data d = HoloCode.read(e.getValue().secret, body);
			if (d == null) continue;
			String n = e.getKey();
			if (d.type() == HoloCode.JOIN) {
				e.getValue().status = Status.WATCHING;
				e.getValue().sent = null;
				Holo.say(n + " " + Lang.t("guckt jetzt mit"));
			} else if (d.type() == HoloCode.NO || d.type() == HoloCode.LEAVE) {
				GUESTS.remove(n);
				Holo.say(n + " " + Lang.t(d.type() == HoloCode.NO ? "möchte gerade nicht" : "guckt nicht mehr mit"));
			}
			break;
		}
		return true;
	}

	private static boolean invited(String line, int at, byte[] sec, String sender) {
		if (sec == null) return false;
		// die eigene Einladung, die der Server mir noch mal anzeigt
		for (Guest g : GUESTS.values()) if (java.util.Arrays.equals(g.secret, sec)) return true;
		if (!Config.get().hoInvites || !License.ok()) return false;
		String self = MinecraftClient.getInstance().getSession().getUsername(), n = sender;
		if (n == null) {
			String[] p = Messages.parse(line, self, Together::here);
			if (p != null) {
				if (!p[0].equals("in")) return true;
				n = p[1];
			}
		}
		// unbekanntes Format: der erste Spielername vor dem Text
		if (n == null) for (String w : line.substring(0, at).replaceAll("§.", "").split("[^A-Za-z0-9_]+")) if (n == null && w.length() > 2 && !w.equalsIgnoreCase(self) && here(w)) n = w;
		if (n == null || !n.matches("\\w{2,16}") || n.equalsIgnoreCase(self) || !here(n)) return false;
		Long mute = MUTED.get(id(n));
		if (mute != null && Util.getMeasuringTimeMs() < mute) return true;
		inviter = n;
		inviteSecret = sec;
		inviteMs = Util.getMeasuringTimeMs();
		return true;
	}

	private static String id(String n) {
		return n.toLowerCase(Locale.ROOT);
	}

	// ------------------------------------------------------------ Besitzer

	public static void invite(String n) {
		if (guest() || GUESTS.containsKey(n)) return;
		if (GUESTS.size() >= MAX) {
			Holo.say("Mehr als 3 Leute gehen nicht");
			return;
		}
		Guest g = new Guest();
		RANDOM.nextBytes(g.secret);
		GUESTS.put(n, g);
		send(n, "Guck mit mir YouTube! (HenriizzMod Holo-TV) " + HoloCode.invite(g.secret));
	}

	public static void remove(String n) {
		Guest g = GUESTS.remove(n);
		if (g != null) send(n, g.secret, HoloCode.END);
	}

	public static void stopSharing() {
		for (String n : new java.util.ArrayList<>(GUESTS.keySet())) remove(n);
	}

	private static Stand now;
	private static boolean lastPaused;
	private static long shareMs;
	private static boolean asking;

	private static void share(long now) {
		if (!sharing() || asking || now - shareMs < 500) return;
		shareMs = now;
		if (HoloWeb.state != HoloWeb.State.ON) {
			publish("", 0, true, 1);
			return;
		}
		asking = true;
		HoloWeb.ask("__holo.share()").completeOnTimeout("", 3, java.util.concurrent.TimeUnit.SECONDS).whenComplete((r, e) -> MinecraftClient.getInstance().execute(() -> {
			asking = false;
			if (!sharing()) return;
			try {
				String[] a = r.split("\\|");
				if (a.length == 4) {
					publish(a[0], Double.parseDouble(a[1]), a[2].equals("1"), Double.parseDouble(a[3]));
					return;
				}
			} catch (Exception ignored) {
				// Seite gerade im Wechsel
			}
			publish("", 0, true, 1);
		}));
	}

	/** Aktuellen Stand merken; geschickt wird er erst, wenn sich für einen Zuschauer etwas geändert hat. */
	private static void publish(String v, double sec, boolean paused, double rate) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return;
		// kurzes Nachladen ist keine Pause: erst beim zweiten Mal glauben
		boolean flip = paused != lastPaused;
		lastPaused = paused;
		if (flip && now != null && now.v.equals(v)) return;
		Config cfg = Config.get();
		// der Platz geht nur mit, wenn das Hologramm fest in der Welt steht
		Vec3d p = Holo.pinned();
		boolean fixed = cfg.hoMode == Holo.FIXED && p != null;
		if (!fixed) p = Vec3d.ZERO;
		float size = cfg.hoSize;
		// beim Ziehen mit der Maus erst den fertigen Platz schicken
		if (mc.currentScreen instanceof net.henrysmod.gui.HoloScreen && now != null && now.fixed == fixed) {
			p = new Vec3d(now.x, now.y, now.z);
			size = now.size;
		}
		now = new Stand(v, sec, paused, rate, Holo.shown && !Holo.tel, fixed, p.x, p.y, p.z, size, HoloCode.dim(mc.world.getRegistryKey().getValue().toString()), Util.getMeasuringTimeMs());
	}

	/** Braucht dieser Zuschauer eine neue Nachricht? */
	private static boolean stale(Guest g, long t) {
		Stand o = g.sent, s = now;
		if (o == null) return true;
		boolean same = o.v.equals(s.v) && o.paused == s.paused && o.rate == s.rate && o.on == s.on && o.fixed == s.fixed && o.dim == s.dim && Math.abs(o.size - s.size) < 0.06f
			&& Math.abs(o.x - s.x) + Math.abs(o.y - s.y) + Math.abs(o.z - s.z) < 0.15 && (s.v.isEmpty() || Math.abs(o.now() - s.now()) < 1.5);
		if (!same) {
			g.repeats = 0;
			return true;
		}
		// falls eine Nachricht verloren ging: einmal bald, danach selten wiederholen
		return t - o.at > (g.repeats == 0 ? 10_000 : 120_000) && ++g.repeats > 0;
	}

	private static void flush(long t) {
		var nh = MinecraftClient.getInstance().getNetworkHandler();
		if (nh == null || t - sentMs < GAP) return;
		String cmd = OUT.poll();
		if (cmd == null && now != null) for (var e : GUESTS.entrySet()) {
			Guest g = e.getValue();
			if (g.status != Status.WATCHING || !stale(g, t)) continue;
			Stand s = now;
			g.sent = new Stand(s.v, s.now(), s.paused, s.rate, s.on, s.fixed, s.x, s.y, s.z, s.size, s.dim, t);
			cmd = "msg " + e.getKey() + " " + HoloCode.write(g.secret, RANDOM.nextInt(256), new HoloCode.Data(HoloCode.STATE, s.v, s.now(), s.paused, s.rate, s.on, s.fixed, s.x, s.y, s.z, s.size, s.dim));
			// reihum, damit keiner leer ausgeht
			GUESTS.remove(e.getKey());
			GUESTS.put(e.getKey(), g);
			break;
		}
		if (cmd == null) return;
		sentMs = t;
		nh.sendChatCommand(cmd);
	}

	// ------------------------------------------------------------ Zuschauer

	private static boolean wasShown;
	private static String wasUrl = "";
	/** Was die eigene Seite gerade macht: laden, warten, klick, werbung, ok, fehler. */
	private static volatile String page = "laden";
	private static long followMs, goMs;
	private static int bad;
	private static String badFor = "";
	private static boolean following;

	/** Wer mich gerade einlädt, sonst leer. */
	public static String inviter() {
		if (!inviter.isEmpty() && Util.getMeasuringTimeMs() - inviteMs > INVITE_MS) inviter = "";
		return inviter;
	}

	public static void accept() {
		String n = inviter();
		if (n.isEmpty()) return;
		inviter = "";
		if (!guest()) {
			wasShown = Holo.shown && !Holo.tel;
			wasUrl = HoloWeb.state == HoloWeb.State.OFF ? "" : HoloWeb.url;
		}
		stopSharing();
		if (guest()) send(host, secret, HoloCode.LEAVE);
		host = n;
		secret = inviteSecret;
		hostSeen = Util.getMeasuringTimeMs();
		stand = null;
		page = "laden";
		goMs = 0;
		bad = 0;
		Holo.show(true);
		send(n, secret, HoloCode.JOIN);
	}

	public static void decline() {
		String n = inviter();
		inviter = "";
		if (n.isEmpty()) return;
		MUTED.put(id(n), Util.getMeasuringTimeMs() + 120_000);
		send(n, inviteSecret, HoloCode.NO);
	}

	public static void leave() {
		if (!guest()) return;
		send(host, secret, HoloCode.LEAVE);
		over("Du guckst nicht mehr mit");
	}

	/** Zurück zu dem, was ich vorher offen hatte. */
	private static void over(String why) {
		host = "";
		stand = null;
		Holo.say(why);
		Holo.shown = wasShown;
		if (wasUrl.isEmpty()) HoloWeb.stop();
		else HoloWeb.start(wasUrl);
	}

	private static void follow(long now) {
		Stand s = stand;
		if (!guest() || s == null) return;
		if (s.v.isEmpty() || !s.on) {
			// Besitzer zeigt gerade kein Video: auch hier anhalten und nichts anzeigen
			page = "aus";
			if (HoloWeb.state == HoloWeb.State.ON && now - followMs > 1000) {
				followMs = now;
				HoloWeb.ask("document.querySelectorAll('video').forEach(v=>v.pause())");
			}
			return;
		}
		String url = "https://www.youtube.com/watch?v=" + s.v;
		if (HoloWeb.state == HoloWeb.State.OFF) {
			if (now - goMs > 3000 && Holo.shown) {
				goMs = now;
				HoloWeb.start(url);
			}
			return;
		}
		if (HoloWeb.state != HoloWeb.State.ON || following || now - followMs < 500) return;
		followMs = now;
		following = true;
		String me = host;
		HoloWeb.ask(String.format(Locale.ROOT, "__holo.follow('%s',%.2f,%b,%.2f)", s.v, s.now(), s.paused, s.rate)).completeOnTimeout("laden", 3, java.util.concurrent.TimeUnit.SECONDS)
			.whenComplete((r, e) -> MinecraftClient.getInstance().execute(() -> {
				following = false;
				if (!guest() || !me.equals(host) || empty()) return;
				page = r == null || r.isEmpty() ? "laden" : r;
				long t = Util.getMeasuringTimeMs();
				if (page.equals("ok") || !s.v.equals(badFor)) {
					if (t - goMs > 30_000 || !s.v.equals(badFor)) bad = 0;
					badFor = s.v;
				}
				// nach einem Fehler bei YouTube noch dreimal neu laden, direkt an der richtigen Stelle
				boolean again = page.equals("fehler") && bad < 3 && t - goMs > 5000;
				if (again) bad++;
				if (again || page.equals("laden") && t - goMs > 6000) {
					goMs = t;
					HoloWeb.start(again ? url + "&t=" + (int) s.now() + "s" : url);
				}
			}));
	}

	/** Hologramm vom Besitzer in der Welt oder null, wenn es bei mir selbst schweben soll (andere Welt, zu weit weg). */
	public static Vec3d spot() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Stand s = stand;
		if (!guest() || s == null || mc.world == null || mc.player == null || mc.getNetworkHandler() == null) return null;
		// nur wenn der Besitzer auf demselben Server und in derselben Welt ist
		if (!here(host) || s.dim != HoloCode.dim(mc.world.getRegistryKey().getValue().toString())) return null;
		Vec3d p = null;
		if (s.fixed) p = new Vec3d(s.x, s.y, s.z);
		else for (AbstractClientPlayerEntity pl : mc.world.getPlayers())
			if (pl != mc.player && pl.getGameProfile().name().equalsIgnoreCase(host)) p = pl.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true)).add(0, 2.6 + s.size * 0.28, 0);
		return p == null || p.squaredDistanceTo(mc.player.getEntityPos()) > NEAR * NEAR ? null : p;
	}

	public static float size() {
		return stand == null ? Config.get().hoSize : stand.size;
	}

	/** Kurz, was beim Zuschauer gerade los ist. */
	public static String info() {
		Stand s = stand;
		if (s == null) return "Verbinde";
		if (!s.on || s.v.isEmpty()) return "Es läuft gerade kein YouTube-Video";
		return switch (page) {
			case "klick" -> "YouTube fragt dich etwas: bitte selbst anklicken";
			case "werbung" -> "Bei dir läuft Werbung, danach geht es an der richtigen Stelle weiter";
			case "fehler" -> "Dieses Video geht bei dir nicht";
			case "ok" -> s.paused ? "Pause" : "Läuft gleichzeitig";
			default -> "Video lädt";
		};
	}

	/** Zeigt das Hologramm gerade absichtlich nichts? */
	public static boolean empty() {
		return stand != null && (!stand.on || stand.v.isEmpty());
	}

	// ------------------------------------------------------------ Jeden Tick, Einladung

	public static void tick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		long t = Util.getMeasuringTimeMs();
		if (mc.world == null || mc.getNetworkHandler() == null || !Config.on("holo")) {
			OUT.clear();
			GUESTS.clear();
			now = null;
			inviter = "";
			if (guest()) over("Das gemeinsame Gucken ist vorbei");
			return;
		}
		if (guest()) {
			if (here(host)) hostSeen = t;
			if (t - hostSeen > 15_000) over(host + " " + Lang.t("ist nicht mehr da"));
			else if (!Holo.shown) leave();
		}
		for (var it = GUESTS.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			Guest g = e.getValue();
			if (here(e.getKey())) g.seen = t;
			boolean late = g.status == Status.INVITED && t - g.since > INVITE_MS + 5000;
			if (!late && t - g.seen < 15_000) continue;
			it.remove();
			Holo.say(e.getKey() + " " + Lang.t(late ? "hat nicht geantwortet" : "ist nicht mehr da"));
		}
		if (!sharing()) now = null;
		share(t);
		follow(t);
		flush(t);
	}

	private static int cx, cy, cw;
	private static final int CH = 42;

	/** Einladung oben in der Mitte: Taste oder bei offenem Chat anklicken. */
	public static void card(DrawContext c) {
		String n = inviter();
		if (n.isEmpty()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		int col = Config.get().hoColor;
		Text a = tx(n + " " + Lang.t("lädt dich zum Gucken ein")), b = tx("[" + HenrysMod.holoKey.getBoundKeyLocalizedText().getString() + "] " + Lang.t("Mitgucken"));
		cw = Math.max(190, mc.textRenderer.getWidth(a) + 44);
		cx = (c.getScaledWindowWidth() - cw) / 2;
		cy = 24;
		Ui.shadow(c, cx, cy, cw, CH, 10, 0x90000000);
		Ui.rrad(c, cx - 1, cy - 1, cw + 2, CH + 2, 10, Ui.alpha(col, 0xB0));
		Ui.rrad(c, cx, cy, cw, CH, 9, 0xF010121C);
		Skins.head(c, n, cx + 8, cy + 6, 14);
		c.drawTextWithShadow(mc.textRenderer, a, cx + 28, cy + 9, 0xFFFFFFFF);
		int half = (cw - 20) / 2;
		Ui.rrad(c, cx + 8, cy + 24, half, 13, 6, 0xFF1F8F55);
		Ui.rrad(c, cx + 12 + half, cy + 24, half, 13, 6, 0xFF3A2430);
		c.drawCenteredTextWithShadow(mc.textRenderer, b, cx + 8 + half / 2, cy + 27, 0xFFFFFFFF);
		c.drawCenteredTextWithShadow(mc.textRenderer, tx("Ablehnen"), cx + 12 + half + half / 2, cy + 27, 0xFFFFB8C4);
	}

	private static Text tx(String s) {
		return BaseScreen.styled(Lang.t(s), Config.get().font);
	}

	/** Klick auf die Einladung (Chat offen). */
	public static boolean click(double mx, double my) {
		if (inviter().isEmpty() || mx < cx || mx >= cx + cw || my < cy || my >= cy + CH) return false;
		if (my >= cy + 22) {
			Ui.click();
			if (mx < cx + cw / 2.0) accept();
			else decline();
		}
		return true;
	}
}
