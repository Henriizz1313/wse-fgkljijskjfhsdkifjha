package net.henrysmod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.henrysmod.gui.BaseScreen;
import net.henrysmod.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * Holo-TV zusammen gucken. Der Besitzer lädt ein und steuert allein; die anderen öffnen dasselbe YouTube-Video in ihrem eigenen Browser.
 * Über den Server gehen nur Video-Nummer, Zeit, Pause und der Platz vom Hologramm, nie ein Bild der Seite, eine Adresse oder ein Konto.
 */
public final class Together {
	/** Adresse vom eigenen Server; leer = noch nicht eingerichtet, dann ist die Funktion nirgends zu sehen. */
	private static final String SERVER = "";
	private static final String URL = System.getProperty("henrysmod.zusammen", SERVER);
	private static final long INVITE_MS = 60_000;
	/** So nah muss das Hologramm vom Besitzer sein, damit es dort schwebt. */
	private static final double NEAR = 64;

	public enum Status {INVITED, WATCHING}

	/** Stand vom Besitzer. */
	private record Stand(String v, double sec, boolean paused, double rate, boolean on, boolean fixed, double x, double y, double z, float size, String dim, long at) {
		double now() {
			return paused ? sec : sec + (Util.getMeasuringTimeMs() - at) / 1000.0 * rate;
		}
	}

	/** Meine Gäste. */
	public static final Map<String, Status> GUESTS = new LinkedHashMap<>();
	private static String host = "";
	private static Stand stand;
	private static String inviter = "";
	private static long inviteMs;
	private static final Map<String, Long> MUTED = new HashMap<>();

	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
	private static WebSocket ws;
	private static boolean ready, connecting;
	private static int run;
	private static long retryMs, pingMs, heardMs;
	private static int fails;
	private static String account = "", problem = "";
	private static CompletableFuture<?> queue = CompletableFuture.completedFuture(null);

	private Together() {
	}

	/** Ist der Server eingerichtet? */
	public static boolean there() {
		return !URL.isEmpty();
	}

	public static boolean online() {
		return ready;
	}

	public static String problem() {
		return problem;
	}

	/** Ich gucke gerade bei jemandem mit. */
	public static boolean guest() {
		return !host.isEmpty();
	}

	public static String host() {
		return host;
	}

	public static boolean sharing() {
		return GUESTS.containsValue(Status.WATCHING);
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

	// ------------------------------------------------------------ Verbindung

	private static JsonObject msg(String t, String n) {
		JsonObject o = new JsonObject();
		o.addProperty("t", t);
		if (n != null) o.addProperty("n", n);
		return o;
	}

	private static void send(String text) {
		WebSocket s = ws;
		if (s != null) queue = queue.handle((x, e) -> null).thenCompose(x -> s.sendText(text, true));
	}

	private static void send(JsonObject o) {
		if (ready) send(o.toString());
	}

	private static void connect(long now) {
		connecting = true;
		account = License.accountName();
		int me = ++run;
		HTTP.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(8)).header("x-hz-name", account).header("x-hz-key", License.keyFor(account).trim())
			.buildAsync(URI.create(URL), new Ears(me)).whenComplete((s, e) -> MinecraftClient.getInstance().execute(() -> {
				if (me != run) {
					if (s != null) s.abort();
					return;
				}
				connecting = false;
				if (e != null) {
					problem = String.valueOf(e).contains("Handshake") ? "Der Server hat deinen Key nicht angenommen" : "Der Server ist nicht erreichbar";
					later();
					return;
				}
				ws = s;
				queue = CompletableFuture.completedFuture(null);
				pingMs = heardMs = Util.getMeasuringTimeMs();
				ready = true;
				problem = "";
				fails = 0;
			}));
	}

	private static void later() {
		retryMs = Util.getMeasuringTimeMs() + Math.min(120_000, 5000L << Math.min(5, fails++));
	}

	private static void drop() {
		run++;
		if (ws != null) ws.abort();
		ws = null;
		ready = connecting = false;
		boolean had = !GUESTS.isEmpty();
		GUESTS.clear();
		inviter = "";
		if (guest()) over("Verbindung weg, das gemeinsame Gucken ist vorbei");
		else if (had) Holo.say("Verbindung weg, das gemeinsame Gucken ist vorbei");
	}

	private static final class Ears implements WebSocket.Listener {
		private final StringBuilder buf = new StringBuilder();
		private final int me;

		Ears(int me) {
			this.me = me;
		}

		@Override
		public CompletionStage<?> onText(WebSocket s, CharSequence d, boolean last) {
			if (buf.length() + d.length() < 4000) buf.append(d);
			if (last) {
				String m = buf.toString();
				buf.setLength(0);
				MinecraftClient.getInstance().execute(() -> {
					if (me != run) return;
					heardMs = Util.getMeasuringTimeMs();
					try {
						if (m.startsWith("{")) message(JsonParser.parseString(m).getAsJsonObject());
					} catch (Exception ignored) {
						// kaputte Nachricht: einfach weglassen
					}
				});
			}
			s.request(1);
			return null;
		}

		@Override
		public CompletionStage<?> onClose(WebSocket s, int code, String reason) {
			gone();
			return null;
		}

		@Override
		public void onError(WebSocket s, Throwable e) {
			gone();
		}

		private void gone() {
			MinecraftClient.getInstance().execute(() -> {
				if (me != run) return;
				drop();
				later();
			});
		}
	}

	private static String id(String n) {
		return n.toLowerCase(Locale.ROOT);
	}

	private static String known(String n) {
		for (String g : GUESTS.keySet()) if (g.equalsIgnoreCase(n)) return g;
		return null;
	}

	private static void message(JsonObject o) {
		String t = o.get("t").getAsString(), n = o.has("n") ? o.get("n").getAsString() : "";
		if (!n.matches("\\w{0,16}")) return;
		switch (t) {
			case "invite" -> {
				Long m = MUTED.get(id(n));
				if (!Config.get().hoInvites || m != null && Util.getMeasuringTimeMs() < m) {
					send(msg("no", n));
					return;
				}
				if (n.equalsIgnoreCase(host)) return;
				inviter = n;
				inviteMs = Util.getMeasuringTimeMs();
			}
			case "joined" -> {
				String g = known(n);
				if (g == null) return;
				GUESTS.put(g, Status.WATCHING);
				sent = null;
				Holo.say(n + " " + Lang.t("guckt jetzt mit"));
			}
			case "left", "no", "missing", "full" -> {
				String g = known(n);
				if (g != null) GUESTS.remove(g);
				Holo.say(t.equals("full") ? Lang.t("Mehr als 10 Leute gehen nicht") : n + " " + Lang.t(t.equals("left") ? "guckt nicht mehr mit" : t.equals("no") ? "möchte gerade nicht" : "ist gerade nicht erreichbar"));
			}
			case "end" -> {
				if (n.equalsIgnoreCase(inviter)) inviter = "";
				if (n.equalsIgnoreCase(host)) over("Das gemeinsame Gucken ist vorbei");
			}
			case "state" -> {
				if (!n.equalsIgnoreCase(host)) return;
				String v = o.get("v").getAsString();
				if (!v.isEmpty() && !v.matches("[\\w-]{11}")) return;
				stand = new Stand(v, o.get("sec").getAsDouble(), o.get("p").getAsBoolean(), o.get("r").getAsDouble(), o.get("on").getAsBoolean(), o.get("fx").getAsBoolean(),
					o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("z").getAsDouble(), Math.max(0.4f, Math.min(8, o.get("s").getAsFloat())), o.get("d").getAsString(), Util.getMeasuringTimeMs());
			}
			default -> {
			}
		}
	}

	// ------------------------------------------------------------ Besitzer

	public static void invite(String n) {
		if (!ready || guest()) return;
		GUESTS.putIfAbsent(n, Status.INVITED);
		send(msg("invite", n));
	}

	public static void remove(String n) {
		GUESTS.remove(n);
		send(msg("kick", n));
	}

	public static void stopSharing() {
		GUESTS.clear();
		send(msg("stop", null));
	}

	private static Stand sent;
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

	private static void publish(String v, double sec, boolean paused, double rate) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return;
		Config cfg = Config.get();
		// der Platz geht nur mit, wenn das Hologramm fest in der Welt steht
		Vec3d p = Holo.pinned();
		boolean fixed = cfg.hoMode == Holo.FIXED && p != null;
		if (!fixed) p = Vec3d.ZERO;
		Stand s = new Stand(v, sec, paused, rate, Holo.shown, fixed, p.x, p.y, p.z, cfg.hoSize, mc.world.getRegistryKey().getValue().toString(), Util.getMeasuringTimeMs());
		Stand o = sent;
		if (o != null && o.v.equals(s.v) && o.paused == s.paused && o.rate == s.rate && o.on == s.on && o.fixed == s.fixed && o.dim.equals(s.dim) && Math.abs(o.size - s.size) < 0.02f
			&& Math.abs(o.x - s.x) + Math.abs(o.y - s.y) + Math.abs(o.z - s.z) < 0.02 && Math.abs(o.now() - s.sec) < 0.7 && s.at - o.at < 5000) return;
		sent = s;
		JsonObject m = msg("state", null);
		m.addProperty("v", s.v);
		m.addProperty("sec", s.sec);
		m.addProperty("p", s.paused);
		m.addProperty("r", s.rate);
		m.addProperty("on", s.on);
		m.addProperty("fx", s.fixed);
		m.addProperty("x", s.x);
		m.addProperty("y", s.y);
		m.addProperty("z", s.z);
		m.addProperty("s", s.size);
		m.addProperty("d", s.dim);
		send(m);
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
		if (n.isEmpty() || !ready) return;
		inviter = "";
		if (!guest()) {
			wasShown = Holo.shown;
			wasUrl = HoloWeb.state == HoloWeb.State.OFF ? "" : HoloWeb.url;
		}
		GUESTS.clear();
		host = n;
		stand = null;
		page = "laden";
		goMs = 0;
		bad = 0;
		Holo.show(true);
		send(msg("join", n));
	}

	public static void decline() {
		String n = inviter();
		inviter = "";
		if (n.isEmpty()) return;
		MUTED.put(id(n), Util.getMeasuringTimeMs() + 120_000);
		send(msg("no", n));
	}

	public static void leave() {
		if (!guest()) return;
		send(msg("leave", null));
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
		int me = run;
		HoloWeb.ask(String.format(Locale.ROOT, "__holo.follow('%s',%.2f,%b,%.2f)", s.v, s.now(), s.paused, s.rate)).completeOnTimeout("laden", 3, java.util.concurrent.TimeUnit.SECONDS)
			.whenComplete((r, e) -> MinecraftClient.getInstance().execute(() -> {
				following = false;
				if (!guest() || me != run || empty()) return;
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
		boolean here = mc.getNetworkHandler().getPlayerList().stream().anyMatch(p -> p.getProfile().name().equalsIgnoreCase(host));
		if (!here || !s.dim.equals(mc.world.getRegistryKey().getValue().toString())) return null;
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
		if (!there()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = Util.getMeasuringTimeMs();
		boolean want = mc.world != null && Config.on("holo") && License.ok() && (Config.get().hoInvites || guest() || !GUESTS.isEmpty() || mc.currentScreen instanceof net.henrysmod.gui.TogetherScreen);
		if (!want || ready && !account.equals(License.accountName())) {
			if (ready || connecting) drop();
			return;
		}
		if (!ready) {
			if (!connecting && now > retryMs) connect(now);
			return;
		}
		if (now - pingMs > 25_000) {
			pingMs = now;
			send("ping");
		}
		if (now - heardMs > 70_000) {
			drop();
			later();
			return;
		}
		if (guest() && !Holo.shown) {
			leave();
			return;
		}
		share(now);
		follow(now);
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
