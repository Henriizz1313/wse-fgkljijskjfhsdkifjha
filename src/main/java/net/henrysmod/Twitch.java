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
 * damit nicht). Zuschauer und Spieler werden über gleiche oder ähnliche Namen zusammengebracht, oder wenn jemand seinen
 * Spielernamen in den Chat schreibt; der Rest geht per Klick.
 */
public final class Twitch {
	public static final String[] ROLES = {"Follower", "Sub", "VIP", "Mod", "Headmod"};
	public static final int[] COLORS = {0xFF5AC8FF, 0xFFB98CFF, 0xFFFF7AD0, 0xFF5EE68A, 0xFFFFB04A};
	private static final int FOLLOWER = 1, SUB = 2, VIP = 4, MOD = 8, HEAD = 16;
	private static final Pattern CHAT = Pattern.compile("^@(\\S+) :(\\w+)!\\S+ PRIVMSG #\\w+ :(.*)$");
	/** Nachrichten, in denen jemand seinen Spielernamen sagt: nur der Name, „!mc Name“, „ign: Name“, „ich heiße Name“ ... */
	private static final Pattern NAME = Pattern.compile("(?iu)^(?:.*(?<!\\w)(?:ign|ingame|mc|minecraft|hei(?:ß|ss)e|ich bin|name ist)(?:\\W+(?:ist|is|name|lautet))*\\W+)?([.*+]?\\w{3,16})\\s*[.!]?$");

	/** Verknüpfung eines Twitch-Namens mit einem Minecraft-Namen (steht in der Config). */
	public static final class Link {
		public String mc = "";
		public int roles;
	}

	/** Gemerkte Rollen eines Zuschauers (steht in der Config), damit sie im nächsten Stream gleich da sind. */
	public static final class Seen {
		public int roles;
		public long at;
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
	/** Rollen aller, die in diesem Spielstart geschrieben haben. */
	private static final Map<String, Integer> seen = new LinkedHashMap<>();
	/** Spielername -> Zuschauer, der ihn im Chat genannt hat, bevor der Spieler mitgemacht hat. */
	private static final Map<String, String> said = new LinkedHashMap<>();
	/** Zwischenspeicher: vereinfachter Twitch-Name -> Twitch-Name („“ = nicht eindeutig) und Spielername -> Twitch-Name. */
	private static Map<String, String> simple;
	private static final Map<String, String> match = new HashMap<>();
	private static final long KEEP = 35L * 24 * 3600 * 1000;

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

	// ---- Wer ist wer ----
	/** Name ohne Sonderzeichen und ohne übliche Zusätze wie TTV oder Zahlen am Ende: „xLuna_TTV“ und „xluna“ passen zusammen. */
	static String simple(String n) {
		String s = n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""), old;
		do {
			old = s;
			String t = s.replaceAll("^(?:ttv|twitch|itz|its|yt)|(?:ttv|twitch|tv|yt|live|lp|mc)$", "");
			if (t.length() >= 4) s = t;
			t = s.replaceAll("\\d+$", "");
			if (t.length() >= 6) s = t;
		} while (!s.equals(old));
		return s.length() < 4 ? "" : s;
	}

	/** Alle bekannten Zuschauer, die mit Rolle zuerst. */
	public static List<String> viewers() {
		java.util.TreeSet<String> l = new java.util.TreeSet<>(java.util.Comparator.comparingInt((String n) -> -rolesOf(n)).thenComparing(n -> n));
		l.addAll(seen.keySet());
		l.addAll(Config.get().gaSeen.keySet());
		return new java.util.ArrayList<>(l);
	}

	public static int rolesOf(String login) {
		Integer r = seen.get(login);
		if (r != null) return r;
		Seen s = Config.get().gaSeen.get(login);
		if (s != null) return s.roles;
		Link l = Config.get().gaLinks.get(login);
		return l == null ? 0 : l.roles;
	}

	/** Twitch-Name zum Spielernamen: verknüpft, gleich oder eindeutig ähnlich; sonst null. */
	public static String viewer(String mc) {
		String key = mc.toLowerCase(Locale.ROOT), v = match.get(key);
		if (v == null) match.put(key, v = find(key));
		return v.isEmpty() ? null : v;
	}

	private static String find(String key) {
		Config c = Config.get();
		String hit = "";
		for (Map.Entry<String, Link> e : c.gaLinks.entrySet()) if (e.getValue().mc.equalsIgnoreCase(key)) hit = e.getKey();
		if (!hit.isEmpty()) return hit;
		if (seen.containsKey(key) || c.gaSeen.containsKey(key)) return key;
		if (simple == null) {
			simple = new HashMap<>();
			for (String n : viewers()) {
				// wer schon fest verknüpft ist, soll nicht noch einem ähnlichen Spieler Glück geben
				String s = simple(n);
				if (!s.isEmpty() && !c.gaLinks.containsKey(n)) simple.merge(s, n, (a, b) -> "");
			}
		}
		String s = simple(key), v = s.isEmpty() ? "" : simple.getOrDefault(s, "");
		if (v.isEmpty()) return v;
		// ein Zuschauer zählt nur für einen Spieler: Zweitaccounts mit ähnlichem Namen gehen leer aus
		for (String n : Giveaway.entrants) if (n.equalsIgnoreCase(v)) return "";
		for (String n : Giveaway.entrants) {
			if (n.equalsIgnoreCase(key)) break;
			if (simple(n).equals(s) && !sure(n)) return "";
		}
		return v;
	}

	/** Gehört der Spielername schon sicher zu einem Zuschauer (verknüpft oder genau gleich), nicht nur ähnlich? */
	private static boolean sure(String mc) {
		String key = mc.toLowerCase(Locale.ROOT);
		return seen.containsKey(key) || Config.get().gaSeen.containsKey(key) || Config.get().gaLinks.values().stream().anyMatch(l -> l.mc.equalsIgnoreCase(mc));
	}

	/** Teilnehmer haben sich geändert: Zuordnung neu ausrechnen. */
	public static void changed() {
		match.clear();
	}

	public static void link(String login, String mc) {
		Map<String, Link> links = Config.get().gaLinks;
		Link l = new Link();
		l.mc = mc;
		l.roles = rolesOf(login);
		links.remove(login);
		links.put(login, l);
		if (links.size() > 2000) links.remove(links.keySet().iterator().next());
		fresh();
	}

	public static void unlink(String login) {
		Config.get().gaLinks.remove(login);
		fresh();
	}

	private static void fresh() {
		simple = null;
		match.clear();
	}

	/** Ein Spieler macht mit: hat jemand seinen Namen vorher in den Chat geschrieben? */
	public static void joined(String mc) {
		match.clear();
		String who = said.remove(mc.toLowerCase(Locale.ROOT));
		if (who != null && !sure(mc)) link(who, mc);
	}

	// ---- Glück ----
	private static int roles(String mc) {
		Integer own = Config.get().gaRoles.get(mc.toLowerCase(Locale.ROOT));
		if (own != null) return own >= ROLES.length ? 0 : 1 << own;
		String v = viewer(mc);
		return v == null ? 0 : rolesOf(v);
	}

	public static String names(int roles) {
		StringBuilder b = new StringBuilder();
		for (int i = ROLES.length - 1; i >= 0; i--) if ((roles >> i & 1) != 0 && !(i == 3 && (roles & HEAD) != 0)) b.append(b.isEmpty() ? "" : ", ").append(ROLES[i]);
		return b.toString();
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

	/** Rolle von Hand weiterschalten: Follower, Sub, VIP, Mod, Headmod, ohne Rolle, wieder automatisch. */
	public static void cycle(String mc) {
		Map<String, Integer> m = Config.get().gaRoles;
		String key = mc.toLowerCase(Locale.ROOT);
		int next = m.getOrDefault(key, -1) + 1;
		if (next > ROLES.length) m.remove(key);
		else m.put(key, next);
		Config.save();
	}

	// ---- Chat lesen ----
	/** Eine Zeile vom Twitch-Chat (nur im Spiel-Thread). */
	public static void line(String s) {
		if (s.contains(" ROOMSTATE #")) {
			if (state != State.ON) opened();
			state = State.ON;
			Matcher m = Pattern.compile("followers-only=(-?\\d+)").matcher(s);
			if (m.find()) followersOnly = !m.group(1).startsWith("-");
			return;
		}
		if (s.startsWith("@") && s.contains(" USERNOTICE #")) {
			// neues Abo, Verlängerung oder verschenktes Abo
			String id = tag(s, "msg-id"), to = tag(s, "msg-param-recipient-user-name");
			if (!tag(s, "login").isEmpty()) note(tag(s, "login"), badges(tag(s, "badges")) | (id.equals("sub") || id.equals("resub") ? SUB : 0));
			if (!to.isEmpty()) note(to, rolesOf(to.toLowerCase(Locale.ROOT)) | SUB);
			SubAlarm.notice(k -> tag(s, k));
			return;
		}
		Matcher m = CHAT.matcher(s);
		if (!m.find()) return;
		String who = m.group(2).toLowerCase(Locale.ROOT);
		note(who, badges(tag(s, "badges")) | (followersOnly ? FOLLOWER : 0));
		SubAlarm.bits(who, k -> tag(s, k));
		TwitchSounds.chat(m.group(2), rolesOf(who), who.equals(channel), m.group(3));
		Matcher n = NAME.matcher(m.group(3).replaceAll("[\\x{E0000}\\p{Cntrl}]", "").strip().replaceAll("^@", ""));
		if (!n.find()) return;
		String mc = n.group(1), key = mc.toLowerCase(Locale.ROOT);
		boolean sure = m.group(3).regionMatches(true, 0, "!mc ", 0, 4);
		// den eigenen Namen ändert man nur mit !mc; sonst könnte ein Wort im Chat eine richtige Verknüpfung kaputt machen
		if (!sure && Config.get().gaLinks.containsKey(who)) return;
		if (sure(mc) && !who.equals(viewer(mc))) return;
		if (sure) link(who, mc);
		else if (Giveaway.active && Giveaway.entrants.stream().anyMatch(mc::equalsIgnoreCase)) {
			link(who, mc);
		} else {
			said.putIfAbsent(key, who);
			if (said.size() > 3000) said.remove(said.keySet().iterator().next());
		}
	}

	private static String tag(String line, String key) {
		for (String t : line.substring(1, line.indexOf(' ')).split(";")) if (t.startsWith(key + "=")) return t.substring(key.length() + 1);
		return "";
	}

	private static int badges(String list) {
		int r = 0;
		for (String b : list.split(",")) r |= switch (b.replaceAll("/.*", "")) {
			case "subscriber", "founder" -> SUB;
			case "vip" -> VIP;
			case "moderator" -> MOD;
			case "lead_moderator" -> HEAD | MOD;
			default -> 0;
		};
		return r;
	}

	/** Rollen eines Zuschauers merken. */
	private static void note(String who, int r) {
		who = who.toLowerCase(Locale.ROOT);
		Map<String, Seen> keep = Config.get().gaSeen;
		// Follower bleibt gemerkt, auch wenn der Chat später wieder für alle offen ist
		r |= rolesOf(who) & FOLLOWER;
		boolean known = seen.containsKey(who) || keep.containsKey(who);
		seen.remove(who);
		seen.put(who, r);
		if (seen.size() > 5000) seen.remove(seen.keySet().iterator().next());
		keep.remove(who);
		if (r != 0) {
			Seen k = new Seen();
			k.roles = r;
			k.at = System.currentTimeMillis();
			keep.put(who, k);
			if (keep.size() > 2000) keep.remove(keep.keySet().iterator().next());
		}
		Link l = Config.get().gaLinks.get(who);
		if (l != null) l.roles = r;
		if (!known) fresh();
	}

	// ---- Verbindung ----
	/** Kanal gefunden: gemerkte Rollen eines anderen Kanals und abgelaufene vergessen. */
	private static void opened() {
		Config c = Config.get();
		if (!channel.isEmpty() && !channel.equals(c.gaSeenIn)) {
			if (!c.gaSeenIn.isEmpty()) {
				c.gaSeen.clear();
				for (Link l : c.gaLinks.values()) l.roles = 0;
			}
			c.gaSeenIn = channel;
		}
		long old = System.currentTimeMillis() - KEEP;
		c.gaSeen.values().removeIf(v -> v == null || v.at < old);
		fresh();
	}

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
		String want = mc.world != null && (Config.on("giveaway") || TwitchSounds.on() || SubAlarm.on()) ? name(Config.get().gaTwitch) : "";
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
			said.clear();
			fresh();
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
