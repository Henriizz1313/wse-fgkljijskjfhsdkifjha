package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Glück beim Giveaway nach Twitch-Rolle. Liest den Chat des eingestellten Kanals anonym mit (ohne Konto, schreiben geht
 * damit nicht). Zuschauer schreiben „!mc Name“, dann weiß die Mod, welcher Spieler welche Rolle hat.
 */
public final class Twitch {
	public static final String[] ROLES = {"Follower", "Sub", "VIP", "Mod", "Headmod"};
	public static final int[] COLORS = {0xFF5AC8FF, 0xFFB98CFF, 0xFFFF7AD0, 0xFF5EE68A, 0xFFFFB04A};
	private static final int FOLLOWER = 1, SUB = 2, VIP = 4, MOD = 8, HEAD = 16;
	private static final Pattern CHAT = Pattern.compile("^@(\\S+) :(\\w+)!\\S+ PRIVMSG #\\w+ :(.*)$");
	private static final Pattern NAME = Pattern.compile("(?i)^!(?:mc|ign|minecraft)\\s+([.*+]?\\w{2,16})(?:\\s.*)?$");

	/** Verknüpfung eines Twitch-Namens mit einem Minecraft-Namen (steht in der Config). */
	public static final class Link {
		public String mc = "";
		public int roles;
	}

	public enum State {OFF, CONNECTING, ON, MISSING}

	private static State state = State.OFF;
	/** Kanal der laufenden Verbindung und der Wunsch aus dem Textfeld mit dem Zeitpunkt der letzten Änderung. */
	private static String channel = "", wish = "";
	private static long wishAt, retryAt, lastData, openedAt;
	private static volatile int session;
	private static WebSocket socket;
	private static HttpClient http;
	private static boolean followersOnly;
	/** Rollen aller, die geschrieben haben: Twitch-Name = Minecraft-Name zählt auch ohne !mc. */
	private static final Map<String, Integer> seen = new LinkedHashMap<>();
	private static Map<String, Integer> byMc;
	/** Zuletzt mit !mc gemeldet, für die Anzeige. */
	public static String last = "";

	private Twitch() {
	}

	public static State state() {
		return state;
	}

	public static boolean followersOnly() {
		return followersOnly;
	}

	/** Kanalname aus dem Feld, auch wenn jemand den ganzen Link einfügt; leer = ungültig. */
	public static String name(String s) {
		s = s == null ? "" : s.strip().toLowerCase(Locale.ROOT).replaceAll("^.*twitch\\.tv/", "").replaceAll("[/?#].*$", "").replaceAll("^@", "");
		return s.matches("\\w{3,25}") ? s : "";
	}

	// ---- Glück ----
	private static int roles(String mc) {
		String key = mc.toLowerCase(Locale.ROOT);
		if (byMc == null) {
			byMc = new HashMap<>();
			for (Link l : Config.get().gaLinks.values()) byMc.merge(l.mc.toLowerCase(Locale.ROOT), l.roles, (a, b) -> a | b);
		}
		int r = byMc.getOrDefault(key, 0) | seen.getOrDefault(key, 0);
		Integer own = Config.get().gaRoles.get(key);
		return own == null ? r : r | 1 << own;
	}

	/** Rolle mit dem meisten Glück (Stelle in ROLES) oder -1. */
	public static int role(String mc) {
		int r = roles(mc), best = -1;
		for (int i = 0; i < ROLES.length; i++) if ((r >> i & 1) != 0 && (best < 0 || luck(i) >= luck(best))) best = i;
		return best;
	}

	private static float luck(int role) {
		float[] l = Config.get().gaLuck;
		return Math.max(0.1f, l[role]);
	}

	/** So oft liegt der Spieler im Lostopf (1 = normal). */
	public static float luck(String mc) {
		int r = role(mc);
		return r < 0 ? 1 : luck(r);
	}

	public static String times(float v) {
		return (v == Math.round(v) ? String.valueOf(Math.round(v)) : String.format(Locale.GERMANY, "%.2f", v).replaceAll("0$", "")) + "x";
	}

	/** Rolle von Hand weiterschalten: keine, Follower, Sub, VIP, Mod, Headmod. */
	public static void cycle(String mc) {
		Map<String, Integer> m = Config.get().gaRoles;
		String key = mc.toLowerCase(Locale.ROOT);
		int next = m.getOrDefault(key, -1) + 1;
		if (next >= ROLES.length) m.remove(key);
		else m.put(key, next);
		Config.save();
	}

	// ---- Chat lesen ----
	/** Eine Zeile vom Twitch-Chat (nur im Spiel-Thread). */
	public static void line(String s) {
		if (s.contains(" ROOMSTATE #")) {
			state = State.ON;
			Matcher m = Pattern.compile("followers-only=(-?\\d+)").matcher(s);
			if (m.find()) followersOnly = !m.group(1).startsWith("-");
			return;
		}
		Matcher m = CHAT.matcher(s);
		if (!m.find()) return;
		int r = followersOnly ? FOLLOWER : 0;
		for (String tag : m.group(1).split(";")) {
			if (!tag.startsWith("badges=")) continue;
			for (String b : tag.substring(7).split(",")) {
				String id = b.replaceAll("/.*", "");
				r |= switch (id) {
					case "subscriber", "founder" -> SUB;
					case "vip" -> VIP;
					case "moderator" -> MOD;
					case "lead_moderator" -> HEAD | MOD;
					default -> 0;
				};
			}
		}
		String who = m.group(2).toLowerCase(Locale.ROOT);
		// Follower bleibt gemerkt, auch wenn der Chat später wieder für alle offen ist
		r |= seen.getOrDefault(who, 0) & FOLLOWER;
		seen.remove(who);
		seen.put(who, r);
		if (seen.size() > 5000) seen.remove(seen.keySet().iterator().next());
		Map<String, Link> links = Config.get().gaLinks;
		Link l = links.get(who);
		Matcher n = NAME.matcher(m.group(3).replaceAll("[\\x{E0000}\\p{Cntrl}]", "").strip());
		if (n.find()) {
			links.remove(who);
			if (l == null) l = new Link();
			l.mc = n.group(1);
			links.put(who, l);
			if (links.size() > 2000) links.remove(links.keySet().iterator().next());
			last = who + " = " + l.mc;
		}
		if (l != null) {
			l.roles = r | l.roles & FOLLOWER;
			byMc = null;
		}
	}

	// ---- Verbindung ----
	private static void drop() {
		session++;
		if (socket != null) socket.abort();
		socket = null;
		state = State.OFF;
		followersOnly = false;
	}

	public static void tick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = Util.getMeasuringTimeMs();
		String want = mc.world != null && Config.on("giveaway") ? name(Config.get().gaTwitch) : "";
		if (!want.equals(wish)) {
			wish = want;
			wishAt = now;
		}
		if (!wish.equals(channel)) {
			if (state != State.OFF) drop();
			// beim Tippen nicht für jeden Buchstaben neu verbinden
			if (now - wishAt < 1500) return;
			channel = wish;
			seen.clear();
			retryAt = 0;
		}
		if (channel.isEmpty()) return;
		if (state == State.OFF) {
			if (now >= retryAt) connect(now);
		} else if (state == State.CONNECTING && now - openedAt > 12000) {
			if (socket == null) {
				drop();
				retryAt = now + 15000;
			} else state = State.MISSING;
		} else if (now - lastData > 400000) {
			// Twitch meldet sich alle paar Minuten; bleibt es still, ist die Leitung tot
			drop();
		}
	}

	private static void connect(long now) {
		state = State.CONNECTING;
		openedAt = lastData = now;
		retryAt = now + 15000;
		int id = ++session;
		String ch = channel;
		if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
		http.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10)).buildAsync(URI.create("wss://irc-ws.chat.twitch.tv:443"), new Reader(id)).whenComplete((ws, e) -> MinecraftClient.getInstance().execute(() -> {
			if (id != session) {
				if (ws != null) ws.abort();
				return;
			}
			if (e != null) {
				drop();
				return;
			}
			socket = ws;
			// jeder Befehl einzeln: mehrere in einer Nachricht lehnt Twitch ab
			ws.sendText("CAP REQ :twitch.tv/tags twitch.tv/commands", true)
				.thenCompose(w -> w.sendText("PASS anonym", true))
				.thenCompose(w -> w.sendText("NICK justinfan" + (10000 + new java.util.Random().nextInt(80000)), true))
				.thenCompose(w -> w.sendText("JOIN #" + ch, true));
		}));
	}

	private static final class Reader implements WebSocket.Listener {
		private final int id;
		private final StringBuilder buf = new StringBuilder();

		Reader(int id) {
			this.id = id;
		}

		@Override
		public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean end) {
			buf.append(data);
			if (end) {
				List<String> lines = Arrays.asList(buf.toString().split("\r?\n"));
				buf.setLength(0);
				for (String l : lines) if (l.startsWith("PING")) ws.sendText("PONG" + l.substring(4), true);
				MinecraftClient.getInstance().execute(() -> {
					if (id != session) return;
					lastData = Util.getMeasuringTimeMs();
					for (String l : lines) {
						if (l.contains(" RECONNECT") && !l.contains("PRIVMSG")) {
							drop();
							return;
						}
						line(l);
					}
				});
			}
			ws.request(1);
			return null;
		}

		private void gone() {
			MinecraftClient.getInstance().execute(() -> {
				if (id == session) drop();
			});
		}

		@Override
		public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
			gone();
			return null;
		}

		@Override
		public void onError(WebSocket ws, Throwable e) {
			gone();
		}
	}
}
