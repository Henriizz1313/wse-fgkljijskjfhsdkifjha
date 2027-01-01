package net.henrysmod;

import com.google.gson.Gson;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Util;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Cosmetics, Schild-Designs und leuchtende Rüstung von anderen Spielern mit der Mod sehen. Steht jemand in der Nähe, fragt die Mod über einen öffentlichen Treffpunkt (wie beim Telefon)
 * nach seinen Cosmetics; die andere Mod antwortet nur, wenn sie gefragt wird. Verschickt werden nur Kennungen von Designs, die in jeder Mod stecken,
 * nie Bilder, und nie die IP-Adresse an andere Spieler. Es gibt bewusst keine Liste, wer online ist.
 */
public final class Online {
	private static final String[] MEET = {"wss://broker.hivemq.com:8884/mqtt", "wss://broker.emqx.io:8084/mqtt"};
	private static final Gson GSON = new Gson();
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final int MAX = 60;

	/** Was verschickt wird; n = Zeit beim Absender, damit eine alte Antwort keine neue überschreibt. */
	private static final class Msg {
		private long n;
		private Cosmetics.Profile c;
		private Look l;
		/** 3D-Figur, nur eingebaute. */
		private String m;
		/** Hat gerade das Mod-Menü offen (die anderen sehen ein Handy in der Hand). */
		private boolean h;
		/** Laufendes Emote und wie lange schon (ms). */
		private String e;
		private long t;
		/** Partner-Emote: mit wem, ob als Zweiter, und der Zufall für Spiele. */
		private String w;
		private boolean j;
		private int z;
		/** Farbe vom Icon neben dem Namen, -1 = ausgeschaltet, null = ältere Mod; g = leuchtet. */
		private Integer i;
		private boolean g;
	}

	/** Emote von einem anderen Spieler; at = Beginn auf meiner Uhr, with = Partner ("" = keiner), join = er hat mitgemacht. */
	public record Emo(String id, long at, String with, boolean join, int seed) {}

	private static final class Seen {
		private final String topic;
		private final byte[] key;
		private String shown = "";
		private long near, asked, got, n;
		private int tries;
		private Cosmetics.Profile cos;
		private Look look;
		private String fig = "";
		private boolean phone;
		private Emo emo;

		private Seen(String name) {
			topic = topic(name);
			key = sha("HZCOSKEY|" + name);
		}
	}

	private static final Map<String, Seen> SEEN = new HashMap<>();
	/** Namen mit der Mod und ihr Icon; bleibt, solange der Spieler auf dem Server ist. */
	private static final Map<String, NameIcon.Look> ICONS = new HashMap<>();
	private static Mqtt[] net;
	private static String me = "", mine = "", last = "", lastEmo = "";
	private static byte[] myKey;
	private static long wantedMs = -1_000_000, sentMs, nearMs = -1_000_000, scanMs;
	private static boolean due;
	private static long menuMs = -1_000_000;

	private Online() {
	}

	private static byte[] sha(String s) {
		try {
			return MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	private static String id(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	private static String topic(String id) {
		return "hzcos1/" + java.util.HexFormat.of().formatHex(sha("HZCOS|" + id), 0, 16);
	}

	private static byte[] crypt(int mode, byte[] key, byte[] iv, byte[] d, int at) throws Exception {
		Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
		c.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
		return c.doFinal(d, at, d.length - at);
	}

	private static void stop() {
		if (net != null) for (Mqtt m : net) m.close();
		net = null;
		me = last = "";
		SEEN.clear();
		wantedMs = nearMs = -1_000_000;
		due = false;
	}

	public static void tick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		long now = Util.getMeasuringTimeMs();
		if (mc.currentScreen instanceof net.henrysmod.gui.BaseScreen) menuMs = now;
		if (mc.player == null || mc.world == null || !cfg.enabled || !share(cfg) && !see(cfg) || !License.ok()) {
			ICONS.clear();
			if (net != null) stop();
			return;
		}
		if (now - scanMs > 500) {
			scanMs = now;
			if (!ICONS.isEmpty() && mc.getNetworkHandler() != null) {
				java.util.Set<String> here = new java.util.HashSet<>();
				mc.getNetworkHandler().getPlayerList().forEach(e -> here.add(e.getProfile().name()));
				ICONS.keySet().retainAll(here);
			}
			for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
				String n = id(p.getGameProfile().name());
				if (p == mc.player || !n.matches("\\w{1,16}")) continue;
				nearMs = now;
				Seen s = SEEN.get(n);
				if (s == null) {
					if (!see(cfg) || SEEN.size() >= MAX) continue;
					SEEN.put(n, s = new Seen(n));
					if (net != null) for (Mqtt m : net) m.subscribe(s.topic + "/a");
				}
				s.near = now;
				s.shown = p.getGameProfile().name();
				// steht da, antwortet aber lange nicht mehr: spielt ohne die Mod
				if (s.tries > 3 && now - s.got > 180_000) ICONS.remove(s.shown);
			}
			SEEN.values().removeIf(s -> {
				if (see(cfg) && now - s.near < 60_000) return false;
				if (net != null) for (Mqtt m : net) m.unsubscribe(s.topic + "/a");
				return true;
			});
		}
		// allein auf der Welt: gar keine Verbindung
		if (now - nearMs > 90_000) {
			if (net != null) stop();
			return;
		}
		String name = id(License.accountName());
		if (net == null || !name.equals(me)) {
			if (net != null) for (Mqtt m : net) m.close();
			me = name;
			mine = topic(name);
			myKey = sha("HZCOSKEY|" + name);
			net = new Mqtt[MEET.length];
			for (int i = 0; i < net.length; i++) {
				net[i] = new Mqtt(MEET[i], Online::incoming);
				net[i].subscribe(mine + "/q");
				for (Seen s : SEEN.values()) net[i].subscribe(s.topic + "/a");
			}
		}
		for (Mqtt m : net) m.tick(now);
		if (Arrays.stream(net).noneMatch(Mqtt::ready)) return;
		for (Seen s : SEEN.values()) {
			// am Anfang schnell zweimal, danach selten: so merkt der andere auch, dass noch jemand zuschaut
			if (now - s.near > 2000 || s.tries > 0 && now - s.asked < (s.tries < 3 ? 4000 : 50_000)) continue;
			s.asked = now;
			s.tries++;
			byte[] ask = new byte[8];
			RANDOM.nextBytes(ask);
			for (Mqtt m : net) m.publish(s.topic + "/q", ask);
		}
		answer(cfg, now);
	}

	private static boolean share(Config c) {
		return c.onlineCos || c.iconOn;
	}

	private static boolean see(Config c) {
		return c.onlineSee || c.iconOthers;
	}

	/** Wer hier die Mod hat: Name und Icon. */
	public static Map<String, NameIcon.Look> icons() {
		return ICONS;
	}

	/** Eigene Cosmetics schicken: wenn jemand fragt oder wenn sich etwas ändert, während jemand zuschaut. */
	private static void answer(Config cfg, long now) {
		String emo = cfg.onlineCos && Config.on("emotes") ? Emotes.mine() : "", with = emo.isEmpty() ? "" : Emotes.with(), key = emo + "/" + with;
		// Emotes sollen sofort zu sehen sein
		if (now - wantedMs > 120_000 || now - sentMs < (key.equals(lastEmo) ? 1200 : 300)) return;
		long since = Emotes.since();
		// ausgeschaltete Module sehen auch die anderen nicht
		Cosmetics.Profile p = cfg.onlineCos && Config.on("cosmetics") ? Cosmetics.Profile.of(cfg) : new Cosmetics.Profile();
		Look l = cfg.onlineCos ? Look.of(cfg, Config.on("shield"), Config.on("glowarmor")) : null;
		boolean menu = cfg.onlineCos && now - menuMs < 300;
		String f = cfg.onlineCos && Config.on("figures") && Figures.find(cfg.figure) != null ? cfg.figure : "", s = GSON.toJson(p) + GSON.toJson(l) + f + (menu ? "|h" : "") + (emo.isEmpty() ? "" : "|" + key + (now - since) / 50) + (cfg.iconOn ? "|i" + cfg.iconColor + cfg.iconGlow : "");
		if (!due && s.equals(last)) return;
		// Schalter aus: höchstens einmal „nichts“ sagen, danach still sein
		if (!share(cfg) && (last.isEmpty() || s.equals(last))) {
			due = false;
			return;
		}
		due = false;
		last = s;
		lastEmo = key;
		sentMs = now;
		try {
			Msg m = new Msg();
			m.n = System.currentTimeMillis();
			m.c = p;
			m.l = l;
			m.m = f;
			m.h = menu;
			m.i = cfg.iconOn ? cfg.iconColor & 0xFFFFFF : -1;
			m.g = cfg.iconGlow;
			if (!emo.isEmpty()) {
				m.e = emo;
				m.t = since;
				if (!with.isEmpty()) {
					m.w = with;
					m.j = Emotes.joined();
					m.z = Emotes.seed();
				}
			}
			byte[] iv = new byte[12];
			RANDOM.nextBytes(iv);
			byte[] e = crypt(Cipher.ENCRYPT_MODE, myKey, iv, GSON.toJson(m).getBytes(StandardCharsets.UTF_8), 0), o = Arrays.copyOf(iv, 12 + e.length);
			System.arraycopy(e, 0, o, 12, e.length);
			for (Mqtt q : net) q.publish(mine + "/a", o);
		} catch (Exception ignored) {
			// beim nächsten Fragen wieder
		}
	}

	private static void incoming(String topic, byte[] d) {
		if (d.length > 3000) return;
		MinecraftClient.getInstance().execute(() -> {
			long now = Util.getMeasuringTimeMs();
			if (net == null) return;
			if (topic.equals(mine + "/q")) {
				wantedMs = now;
				due = true;
				return;
			}
			for (Seen s : SEEN.values()) if (topic.equals(s.topic + "/a") && d.length > 28) try {
				Msg m = GSON.fromJson(new String(crypt(Cipher.DECRYPT_MODE, s.key, Arrays.copyOf(d, 12), d, 12), StandardCharsets.UTF_8), Msg.class);
				if (m == null || m.c == null || m.n <= s.n || m.n > System.currentTimeMillis() + 86_400_000L) return;
				s.n = m.n;
				s.got = now;
				s.cos = clean(m.c);
				s.look = m.l == null ? null : m.l.clean();
				s.phone = m.h;
				if (m.i != null && m.i < 0) ICONS.remove(s.shown);
				else ICONS.put(s.shown, m.i == null ? new NameIcon.Look(0x9B5CFF, true) : new NameIcon.Look(m.i & 0xFFFFFF, m.g));
				if (Emotes.find(m.e) == null) s.emo = null;
				else {
					long at = now - Math.max(0, Math.min(3_600_000, m.t));
					// dieselbe Nachricht noch einmal: nicht von vorne anfangen
					String with = m.w != null && m.w.matches("\\w{1,16}") ? m.w : "";
					if (s.emo == null || !s.emo.id.equals(m.e) || !s.emo.with.equals(with) || Math.abs(s.emo.at - at) > 1500) s.emo = new Emo(m.e, at, with, m.j, Math.floorMod(m.z, 720));
				}
				s.fig = Figures.find(m.m) == null ? "" : m.m;
			} catch (Exception ignored) {
				// kaputte oder fremde Nachricht
			}
		});
	}

	private static String known(Cosmetics.Item[] l, String id) {
		return Cosmetics.find(l, id) == null ? "" : id;
	}

	private static float size(float v, float max) {
		return Float.isFinite(v) ? Math.max(0.4f, Math.min(max, v)) : 1;
	}

	/** Nur Bekanntes in normalen Größen übernehmen: von außen kommt hier nichts anderes durch. */
	private static Cosmetics.Profile clean(Cosmetics.Profile p) {
		p.fixNulls();
		p.name = p.cosEyes = "";
		p.cosCape = known(Cosmetics.CAPES, p.cosCape);
		p.cosWings = known(Cosmetics.WINGS, p.cosWings);
		p.cosHead = known(Cosmetics.HEAD, p.cosHead);
		p.cosAura = known(Cosmetics.AURA, p.cosAura);
		p.cosPet = known(Cosmetics.PETS, p.cosPet);
		p.cosOverlay = known(Cosmetics.OVERLAYS, p.cosOverlay);
		StringBuilder a = new StringBuilder();
		Cosmetics.accessories(p.cosAcc).forEach(i -> a.append(a.isEmpty() ? "" : ",").append(i.id()));
		p.cosAcc = a.toString();
		p.cosAuraSize = size(p.cosAuraSize, 2.2f);
		p.cosPetSize = size(p.cosPetSize, 2.2f);
		p.cosOvSpeed = size(p.cosOvSpeed, 3);
		p.cosOvStrength = size(p.cosOvStrength, 1);
		return p;
	}

	/** Cosmetics von einem anderen Spieler oder null. Unsichtbare und Zuschauer zeigen nichts, sonst würden Cosmetics sie verraten. */
	public static Cosmetics.Profile profile(AbstractClientPlayerEntity p) {
		Seen s = seen(p);
		return s == null ? null : s.cos;
	}

	/** Schild-Design und leuchtende Rüstung von einem anderen Spieler oder null. */
	public static Look look(AbstractClientPlayerEntity p) {
		Seen s = seen(p);
		return s == null ? null : s.look;
	}

	/** 3D-Figur von einem anderen Spieler oder "". */
	public static String figure(AbstractClientPlayerEntity p) {
		Seen s = seen(p);
		return s == null ? "" : s.fig;
	}

	/** Hat dieser Spieler gerade das Menü der Mod offen? */
	public static boolean phone(AbstractClientPlayerEntity p) {
		Seen s = seen(p);
		return s != null && s.phone;
	}

	/** Läuft bei diesem Spieler ein Emote? Sonst null. */
	public static Emo emote(AbstractClientPlayerEntity p) {
		Seen s = seen(p);
		return s == null ? null : s.emo;
	}

	private static Seen seen(AbstractClientPlayerEntity p) {
		if (net == null || !Config.get().onlineSee || p.isInvisible() || p.isSpectator()) return null;
		Seen s = SEEN.get(id(p.getGameProfile().name()));
		return s != null && s.cos != null && Util.getMeasuringTimeMs() - s.got < 180_000 ? s : null;
	}
}
