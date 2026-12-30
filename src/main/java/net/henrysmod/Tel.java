package net.henrysmod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.henrysmod.gui.BaseScreen;
import net.henrysmod.gui.Phone;
import net.henrysmod.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.NamedParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Telefon: jeder Key hat eine feste Nummer, damit kann man sich anrufen, auch auf verschiedenen Minecraft-Servern.
 * Klingeln und Annehmen gehen verschlüsselt über einen öffentlichen Treffpunkt, das Gespräch selbst über einen Jitsi-Server (TelWeb).
 * Die beiden PCs reden nie direkt miteinander, darum sieht keiner die IP-Adresse des anderen.
 */
public final class Tel {
	public static final class Contact {
		public String name = "", number = "";
		/** Öffentlicher Schlüssel vom ersten Gespräch: meldet sich später jemand anders mit der Nummer, fällt das auf. */
		public String pub = "";
	}

	public static final class Past {
		public String name = "", number = "", time = "";
		public boolean mine, missed;
	}

	public enum State {IDLE, CALLING, RINGING, INCOMING, CONNECTING, TALK}

	private static final String[] MEET = {"wss://broker.hivemq.com:8884/mqtt", "wss://broker.emqx.io:8084/mqtt"};
	private static final String[] HOSTS = {"meet.ffmuc.net", "meet.systemli.org"};
	private static final SecureRandom RANDOM = new SecureRandom();

	private static Mqtt[] net;
	private static String account = "";
	private static KeyPair me;
	private static String number = "";
	private static final ArrayDeque<String> SEEN = new ArrayDeque<>();

	/** Eine angefangene Verbindung zu jemandem. */
	private static final class Link {
		private String number = "", name = "", pub = "", listen = "", talk = "", nonce = "";
		private byte[] key;
		private KeyPair eph;
		private byte[] hello;
		private JsonObject reply;
		private int sent, got;
		private final boolean mine;
		private final long since = Util.getMeasuringTimeMs();

		private Link(boolean mine) {
			this.mine = mine;
		}
	}

	private static final Map<String, Link> LINKS = new HashMap<>();
	public static State state = State.IDLE;
	private static Link call;
	private static long stateMs, talkMs, soundMs, infoMs, helloMs;
	public static boolean muted, loud;
	private static String room = "", secret = "";
	private static int hostNo;
	private static boolean asking, had;
	private static long aloneMs, beatMs, aliveMs;
	private static int packets;
	private static String say = "";
	private static long sayMs;

	private Tel() {
	}

	// ------------------------------------------------------------ Schlüssel und Nummer

	private static byte[] sha(byte[]... parts) {
		try {
			MessageDigest d = MessageDigest.getInstance("SHA-256");
			for (byte[] p : parts) d.update(p);
			return d.digest();
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	private static byte[] utf(String s) {
		return s.getBytes(StandardCharsets.UTF_8);
	}

	private static String b64(byte[] b) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
	}

	private static byte[] b64(String s) {
		return Base64.getUrlDecoder().decode(s);
	}

	/** Aus dem Mod-Key wird immer dasselbe Schlüsselpaar und damit immer dieselbe Nummer; der Key selbst verlässt den PC nicht. */
	private static KeyPair identity(String license) throws Exception {
		byte[] seed = sha(utf("HZTEL1|"), utf(license.trim()));
		KeyPairGenerator g = KeyPairGenerator.getInstance("Ed25519");
		g.initialize(NamedParameterSpec.ED25519, new SecureRandom() {
			@Override
			public void nextBytes(byte[] b) {
				for (int i = 0; i < b.length; i++) b[i] = seed[i % seed.length];
			}
		});
		return g.generateKeyPair();
	}

	/** Zehn Ziffern, immer mit 555 vorne: so heißt keine echte Telefonnummer in Deutschland. */
	static String numberOf(byte[] pub) {
		byte[] h = sha(utf("HZNR1|"), pub);
		long v = 0;
		for (int i = 0; i < 7; i++) v = v << 8 | h[i] & 255;
		return String.format("555%07d", v % 10_000_000L);
	}

	public static String number() {
		return number;
	}

	/** Mit Lücken zum besseren Lesen. */
	public static String pretty(String n) {
		return n.length() == 10 ? n.substring(0, 3) + " " + n.substring(3, 6) + " " + n.substring(6) : n;
	}

	public static String digits(String s) {
		return s.replaceAll("[^0-9]", "");
	}

	private static String topic(String n) {
		return "hztel1/" + java.util.HexFormat.of().formatHex(sha(utf("HZTOPIC|" + n)), 0, 16);
	}

	private static byte[] sign(KeyPair k, byte[]... parts) throws Exception {
		Signature s = Signature.getInstance("Ed25519");
		s.initSign(k.getPrivate());
		s.update(sha(parts));
		return s.sign();
	}

	private static boolean check(byte[] pub, byte[] sig, byte[]... parts) throws Exception {
		Signature s = Signature.getInstance("Ed25519");
		s.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(pub)));
		s.update(sha(parts));
		return s.verify(sig);
	}

	private static KeyPair once() throws Exception {
		return KeyPairGenerator.getInstance("X25519").generateKeyPair();
	}

	private static byte[] shared(KeyPair a, byte[] b, byte[] hello, byte[] answer) throws Exception {
		KeyAgreement k = KeyAgreement.getInstance("X25519");
		k.init(a.getPrivate());
		PublicKey p = KeyFactory.getInstance("X25519").generatePublic(new X509EncodedKeySpec(b));
		k.doPhase(p, true);
		return sha(utf("HZKEY1|"), k.generateSecret(), hello, answer);
	}

	// ------------------------------------------------------------ Nachrichten

	private static void subscribe(String t) {
		for (Mqtt m : net) m.subscribe(t);
	}

	private static void publish(String t, JsonObject o) {
		// jede Nachricht ist einmalig, damit die doppelte vom zweiten Treffpunkt erkannt wird
		o.addProperty("i", b64(random(6)));
		byte[] b = utf(o.toString());
		for (Mqtt m : net) m.publish(t, b);
	}

	private static byte[] random(int n) {
		byte[] b = new byte[n];
		RANDOM.nextBytes(b);
		return b;
	}

	private static void send(Link l, String type, String... kv) {
		try {
			JsonObject o = new JsonObject();
			o.addProperty("t", type);
			o.addProperty("n", ++l.sent);
			for (int i = 0; i < kv.length; i += 2) o.addProperty(kv[i], kv[i + 1]);
			byte[] iv = random(12);
			Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
			c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(l.key, "AES"), new GCMParameterSpec(128, iv));
			c.updateAAD(utf(l.talk));
			JsonObject x = new JsonObject();
			x.addProperty("k", "x");
			x.addProperty("v", b64(iv));
			x.addProperty("c", b64(c.doFinal(utf(o.toString()))));
			publish(l.talk, x);
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	private static void incoming(String topic, byte[] data) {
		if (data.length > 4000) return;
		MinecraftClient.getInstance().execute(() -> {
			if (net == null || me == null) return;
			String id = b64(sha(utf(topic), data));
			if (SEEN.contains(id)) return;
			SEEN.add(id);
			if (SEEN.size() > 300) SEEN.poll();
			try {
				JsonObject o = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
				String k = o.get("k").getAsString();
				if (k.equals("hi") && topic.equals(topic(number))) hello(o);
				else {
					Link l = LINKS.get(topic);
					if (l == null) return;
					if (k.equals("me") && l.mine && l.key == null) answer(l, o);
					else if (k.equals("x") && l.key != null) {
						byte[] iv = b64(o.get("v").getAsString());
						Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
						c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(l.key, "AES"), new GCMParameterSpec(128, iv));
						c.updateAAD(utf(l.listen));
						JsonObject m = JsonParser.parseString(new String(c.doFinal(b64(o.get("c").getAsString())), StandardCharsets.UTF_8)).getAsJsonObject();
						int n = m.get("n").getAsInt();
						if (n <= l.got) return;
						l.got = n;
						message(l, m);
					}
				}
			} catch (Exception ignored) {
				// fremde oder kaputte Nachricht
			}
		});
	}

	private static void listen(Link l) {
		LINKS.put(l.listen, l);
		subscribe(l.listen);
	}

	private static void forget(Link l) {
		if (l == null) return;
		LINKS.remove(l.listen);
		if (net != null) for (Mqtt m : net) m.unsubscribe(l.listen);
	}

	/** Jemand hat meine Nummer gewählt: beweisen, dass sie mir gehört. Wer er ist, sagt er erst danach und verschlüsselt. */
	private static void hello(JsonObject o) throws Exception {
		long now = Util.getMeasuringTimeMs();
		if (!Config.get().telOn || now - helloMs < 400 || LINKS.size() > 8) return;
		helloMs = now;
		byte[] e = b64(o.get("e").getAsString());
		String r = o.get("r").getAsString();
		if (!r.matches("[\\w-]{22}")) return;
		// zweites Klopfen vom selben Anruf: dieselbe Antwort nochmal, sonst passen die Schlüssel nicht mehr zusammen
		Link old = LINKS.get("hztel1/" + r + "/b");
		if (old != null) {
			if (old.reply != null) publish(old.talk, old.reply);
			return;
		}
		KeyPair mine = once();
		byte[] e2 = mine.getPublic().getEncoded(), pub = me.getPublic().getEncoded();
		Link l = new Link(false);
		l.nonce = r;
		l.key = shared(mine, e, e, e2);
		l.talk = "hztel1/" + r + "/a";
		l.listen = "hztel1/" + r + "/b";
		l.hello = sha(e, e2, utf(r));
		listen(l);
		JsonObject a = new JsonObject();
		a.addProperty("k", "me");
		a.addProperty("p", b64(pub));
		a.addProperty("e", b64(e2));
		a.addProperty("s", b64(sign(me, utf("HZME|"), l.hello)));
		l.reply = a;
		publish(l.talk, a);
	}

	/** Der Angerufene hat geantwortet: stimmt der Schlüssel zur Nummer, bekommt er meinen Namen und es klingelt. */
	private static void answer(Link l, JsonObject o) throws Exception {
		byte[] pub = b64(o.get("p").getAsString()), e2 = b64(o.get("e").getAsString()), e = l.eph.getPublic().getEncoded();
		byte[] h = sha(e, e2, utf(l.nonce));
		if (!numberOf(pub).equals(l.number) || !check(pub, b64(o.get("s").getAsString()), utf("HZME|"), h)) return;
		Contact c = contact(l.number);
		if (c != null && !c.pub.isEmpty() && !c.pub.equals(b64(pub))) return;
		l.pub = b64(pub);
		l.hello = h;
		l.key = shared(l.eph, e2, e, e2);
		send(l, "ring", "p", b64(me.getPublic().getEncoded()), "name", account, "s", b64(sign(me, utf("HZRING|"), h)));
	}

	private static void message(Link l, JsonObject m) throws Exception {
		String t = m.get("t").getAsString();
		if (t.equals("ring") && !l.mine && l.pub.isEmpty()) {
			byte[] pub = b64(m.get("p").getAsString());
			if (!check(pub, b64(m.get("s").getAsString()), utf("HZRING|"), l.hello)) return;
			l.pub = b64(pub);
			l.number = numberOf(pub);
			String n = m.get("name").getAsString();
			Config cfg = Config.get();
			Contact c = contact(l.number);
			boolean fake = c != null && !c.pub.isEmpty() && !c.pub.equals(l.pub);
			if (cfg.telBlocked.contains(l.number) || fake) {
				forget(l);
				return;
			}
			l.name = c != null ? c.name : n.matches("\\w{1,16}") ? n : "";
			if (c == null && !cfg.telAll) {
				send(l, "no", "why", "contact");
				past(l, false, true);
				say(Lang.t("Anruf von einer unbekannten Nummer:") + " " + pretty(l.number));
				forget(l);
				return;
			}
			if (state != State.IDLE) {
				send(l, "no", "why", "busy");
				past(l, false, true);
				forget(l);
				return;
			}
			if (c != null) c.pub = l.pub;
			call = l;
			go(State.INCOMING);
			send(l, "ringing");
			return;
		}
		if (l != call) return;
		switch (t) {
			case "ringing" -> {
				if (state == State.CALLING) go(State.RINGING);
			}
			case "no" -> end(switch (m.has("why") ? m.get("why").getAsString() : "") {
				case "busy" -> "Besetzt";
				case "contact" -> "Nimmt nur Anrufe von Kontakten an";
				default -> "Abgelehnt";
			}, false);
			case "ok" -> {
				// Raum und Schlüssel bestimmt immer der Angerufene
				if (!l.mine || state == State.INCOMING || state == State.IDLE) return;
				String r = m.get("room").getAsString(), k = m.get("key").getAsString();
				int h = m.get("host").getAsInt();
				if (!r.matches("hz[0-9a-f]{32}") || b64(k.replace('+', '-').replace('/', '_').replace("=", "")).length != 32 || h < 0 || h >= HOSTS.length) return;
				Contact c = contact(l.number);
				if (c != null) c.pub = l.pub;
				room = r;
				secret = k;
				hostNo = h;
				join();
			}
			case "fail" -> {
				// haben es beide gemerkt, ist der Ersatz schon ausgesucht
				if (!l.mine && m.get("host").getAsInt() == hostNo) next();
			}
			case "da" -> aliveMs = Util.getMeasuringTimeMs();
			case "bye" -> end("Aufgelegt", false);
			default -> {
			}
		}
	}

	// ------------------------------------------------------------ Anrufen

	public static Contact contact(String n) {
		for (Contact c : Config.get().telContacts) if (c.number.equals(n)) return c;
		return null;
	}

	public static String who(String n) {
		Contact c = contact(n);
		return c == null ? "" : c.name;
	}

	private static void go(State s) {
		state = s;
		stateMs = Util.getMeasuringTimeMs();
		soundMs = 0;
	}

	public static boolean online() {
		return net != null && Arrays.stream(net).anyMatch(Mqtt::ready);
	}

	/** Kurze Meldung für App und Spiel. */
	private static void say(String s) {
		say = s;
		sayMs = Util.getMeasuringTimeMs();
	}

	public static String said() {
		return Util.getMeasuringTimeMs() - sayMs < 5000 ? say : "";
	}

	public static void dial(String n) {
		n = digits(n);
		if (state != State.IDLE) return;
		if (n.length() != 10 || !n.startsWith("555")) say("Eine Nummer hat 10 Ziffern und beginnt mit 555");
		else if (n.equals(number)) say("Das ist deine eigene Nummer");
		else if (!online()) say("Keine Verbindung zum Telefonnetz");
		else try {
			Link l = new Link(true);
			l.number = n;
			l.name = who(n);
			l.eph = once();
			l.nonce = b64(random(16));
			l.listen = "hztel1/" + l.nonce + "/a";
			l.talk = "hztel1/" + l.nonce + "/b";
			listen(l);
			call = l;
			muted = false;
			go(State.CALLING);
			ask(l);
		} catch (Exception e) {
			say("Anruf geht gerade nicht");
		}
	}

	private static void ask(Link l) {
		JsonObject o = new JsonObject();
		o.addProperty("k", "hi");
		o.addProperty("e", b64(l.eph.getPublic().getEncoded()));
		o.addProperty("r", l.nonce);
		publish(topic(l.number), o);
	}

	public static void accept() {
		if (state != State.INCOMING) return;
		room = "hz" + java.util.HexFormat.of().formatHex(random(16));
		secret = Base64.getEncoder().encodeToString(random(32));
		hostNo = 0;
		muted = false;
		send(call, "ok", "room", room, "key", secret, "host", "0");
		join();
	}

	private static void join() {
		had = false;
		aloneMs = 0;
		go(State.CONNECTING);
		TelWeb.start(HOSTS[hostNo], room, secret, Tel::broken);
	}

	/** Dieser Server geht gerade nicht: der Angerufene sucht den nächsten aus. */
	private static void broken(String why) {
		if (state != State.CONNECTING && state != State.TALK) return;
		if (why.startsWith("Kein Chrome")) end(why, true);
		else if (call.mine) send(call, "fail", "host", String.valueOf(hostNo));
		else next();
	}

	private static void next() {
		if (state != State.CONNECTING) return;
		if (++hostNo >= HOSTS.length) {
			end("Der Anruf-Server ist nicht erreichbar", true);
			return;
		}
		send(call, "ok", "room", room, "key", secret, "host", String.valueOf(hostNo));
		join();
	}

	/** Auflegen oder ablehnen. */
	public static void hang() {
		if (state == State.IDLE) return;
		end(state == State.INCOMING ? "Abgelehnt" : "Aufgelegt", true);
	}

	private static void end(String why, boolean tell) {
		Link l = call;
		State was = state;
		if (l == null) return;
		if (tell && l.key != null) send(l, was == State.INCOMING ? "no" : "bye");
		past(l, l.mine, !l.mine && was == State.INCOMING);
		if (was == State.CONNECTING || was == State.TALK) TelWeb.stop();
		call = null;
		loud = false;
		go(State.IDLE);
		say(why);
		// die letzte Nachricht soll noch rausgehen
		forget(l);
	}

	private static void past(Link l, boolean mine, boolean missed) {
		Past p = new Past();
		p.name = l.name;
		p.number = l.number;
		p.mine = mine;
		p.missed = missed;
		p.time = Phone.clock();
		List<Past> a = Config.get().telPast;
		a.add(0, p);
		while (a.size() > 30) a.remove(a.size() - 1);
		Config.save();
	}

	public static String name() {
		return call == null ? "" : call.name.isEmpty() ? pretty(call.number) : call.name;
	}

	public static String callNumber() {
		return call == null ? "" : call.number;
	}

	/** Steht der Anrufer in den Kontakten? Sonst ist der Name nur das, was er selbst behauptet. */
	public static boolean known() {
		return call != null && contact(call.number) != null;
	}

	public static String info() {
		return switch (state) {
			case CALLING -> "Wählt";
			case RINGING -> "Klingelt";
			case INCOMING -> "Ruft dich an";
			case CONNECTING -> "Verbindet";
			case TALK -> {
				long t = (Util.getMeasuringTimeMs() - talkMs) / 1000;
				yield String.format("%02d:%02d", t / 60, t % 60);
			}
			default -> "";
		};
	}

	public static void mute() {
		muted = !muted;
		TelWeb.mute(muted);
	}

	/** Lautstärke 0 bis 1, mit „Laut“ doppelt so viel. */
	public static void volume() {
		TelWeb.volume(Config.get().telVol * (loud ? 2 : 1));
	}

	// ------------------------------------------------------------ Geräte

	/** null = wird gerade gesucht. */
	public static List<String[]> devices;
	private static long devMs;

	public static void findDevices() {
		devices = null;
		TelWeb.devices(HOSTS[0], l -> {
			devices = l;
			devMs = Util.getMeasuringTimeMs();
		});
	}

	/** Nächstes Gerät; leer = Standard von Windows. */
	public static void device(boolean mic, int dir) {
		if (devices == null) return;
		List<String> l = new java.util.ArrayList<>(List.of(""));
		for (String[] d : devices) if (d[0].equals(mic ? "in" : "out")) l.add(d[1]);
		Config c = Config.get();
		String n = l.get(Math.floorMod(Math.max(0, l.indexOf(mic ? c.telMic : c.telOut)) + dir, l.size()));
		if (mic) c.telMic = n;
		else {
			c.telOut = n;
			TelWeb.out(n);
		}
		Config.save();
	}

	// ------------------------------------------------------------ Jeden Tick

	public static void tick(MinecraftClient mc) {
		boolean on = Config.on("tel");
		String a = License.accountName();
		if (!on || !a.equals(account)) {
			if (state != State.IDLE) hang();
			if (net != null) for (Mqtt m : net) m.close();
			net = null;
			me = null;
			number = "";
			account = a;
			LINKS.clear();
			if (!on) return;
		}
		long now = Util.getMeasuringTimeMs();
		if (me == null) try {
			me = identity(License.keyFor(a));
			number = numberOf(me.getPublic().getEncoded());
			net = new Mqtt[MEET.length];
			for (int i = 0; i < net.length; i++) net[i] = new Mqtt(MEET[i], Tel::incoming);
			subscribe(topic(number));
		} catch (Exception e) {
			return;
		}
		// verbunden nur im Spiel oder während eines Anrufs
		boolean want = Config.get().telOn && mc.world != null || state != State.IDLE || mc.currentScreen instanceof net.henrysmod.gui.TelScreen;
		if (!want) {
			if (online()) {
				for (Mqtt m : net) m.close();
				subscribe(topic(number));
			}
		} else for (Mqtt m : net) m.tick(now);
		LINKS.values().removeIf(l -> l != call && now - l.since > 20_000);
		if (state == State.IDLE) {
			if (TelWeb.running() && devices != null && now - devMs > 20_000 && !(mc.currentScreen instanceof net.henrysmod.gui.TelScreen)) {
				devices = null;
				TelWeb.stop();
			}
			return;
		}
		long age = now - stateMs;
		switch (state) {
			case CALLING -> {
				if (age > 12_000) end("Nicht erreichbar", false);
				else if (call.key == null && age > 3000 && soundMs == 0) {
					soundMs = now;
					ask(call);
				}
			}
			case RINGING, INCOMING -> {
				if (now - soundMs > (state == State.INCOMING ? 1900 : 3000)) {
					soundMs = now;
					PhoneSound.ring(state == State.RINGING);
				}
				if (age > 40_000) end(state == State.RINGING ? "Geht nicht ran" : "Verpasster Anruf", state == State.RINGING);
			}
			case CONNECTING, TALK -> talk(now, age);
			default -> {
			}
		}
	}

	private static void talk(long now, long age) {
		if (state == State.CONNECTING && age > 45_000) {
			end("Keine Verbindung", true);
			return;
		}
		// Lebenszeichen: wer stumm ist, schickt keinen Ton und ist trotzdem noch da
		if (now - beatMs > 5000) {
			beatMs = now;
			send(call, "da");
		}
		if (state == State.TALK && now - aliveMs > 18_000) {
			end("Der andere ist weg", true);
			return;
		}
		if (asking || now - infoMs < 1000) return;
		infoMs = now;
		asking = true;
		Link l = call;
		int h = hostNo;
		TelWeb.info().whenComplete((r, e) -> MinecraftClient.getInstance().execute(() -> {
			asking = false;
			if (l != call || h != hostNo || r == null || !r.startsWith("{") || state == State.IDLE) return;
			JsonObject o = JsonParser.parseString(r).getAsJsonObject();
			String st = o.get("st").getAsString();
			int others = o.get("andere").getAsInt();
			if (st.equals("fehler")) {
				LoggerHolder.LOG.warn("Telefon: {}", o.get("err").getAsString());
				if (state == State.TALK) end("Verbindung verloren", true);
				else broken("Der Ton startet nicht");
				return;
			}
			int n = o.get("entschluesselt").getAsInt();
			if (n != packets) aliveMs = Util.getMeasuringTimeMs();
			packets = n;
			if (state == State.CONNECTING && st.equals("ton") && o.get("entschluesselt").getAsInt() > 0) {
				talkMs = Util.getMeasuringTimeMs();
				had = true;
				go(State.TALK);
				TelWeb.mute(muted);
				volume();
			}
			// der andere ist ohne „Auflegen“ verschwunden (Spiel aus, Internet weg)
			if (!had || others > 0) aloneMs = 0;
			else if (aloneMs == 0) aloneMs = now;
			else if (now - aloneMs > 6000) end("Der andere ist weg", true);
		}));
	}

	private static final class LoggerHolder {
		private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("henrysmod");
	}

	public static void shutdown() {
		if (state != State.IDLE && call.key != null) send(call, "bye");
		TelWeb.shutdown();
	}

	// ------------------------------------------------------------ Anzeige im Spiel

	private static final int W = 196, H = 46;
	private static int cx, cy;

	private static Text tx(String s) {
		return BaseScreen.styled(Lang.t(s), Config.get().font);
	}

	/** Klingelnder Anruf oben in der Mitte, im Gespräch nur eine kleine Pille. Liegt über jedem Menü. */
	public static void card(DrawContext c) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen instanceof net.henrysmod.gui.TelScreen) return;
		var tr = mc.textRenderer;
		int sw = c.getScaledWindowWidth();
		if (state == State.INCOMING) {
			c.createNewRootLayer();
			cx = (sw - W) / 2;
			cy = 8;
			Ui.shadow(c, cx, cy, W, H, 10, 0x90000000);
			Ui.rrad(c, cx - 1, cy - 1, W + 2, H + 2, 13, 0x9034C759);
			Ui.rrad(c, cx, cy, W, H, 12, 0xF420202A);
			if (known()) Skins.head(c, name(), cx + 9, cy + 7, 16);
			c.drawTextWithShadow(tr, tr.trimToWidth(name(), W - 40), cx + 32, cy + 6, 0xFFFFFFFF);
			c.drawTextWithShadow(tr, tx(known() ? "Ruft dich an" : "Unbekannte Nummer, Name nicht geprüft"), cx + 32, cy + 16, 0xFF9C9CB0);
			int half = (W - 20) / 2;
			Ui.rrad(c, cx + 8, cy + 28, half, 14, 7, 0xFF34C759);
			Ui.rrad(c, cx + 12 + half, cy + 28, half, 14, 7, 0xFFFF3B30);
			c.drawCenteredTextWithShadow(tr, Text.literal("[" + HenrysMod.holoKey.getBoundKeyLocalizedText().getString() + "] ").append(tx("Annehmen")), cx + 8 + half / 2, cy + 31, 0xFFFFFFFF);
			c.drawCenteredTextWithShadow(tr, tx("Ablehnen"), cx + 12 + half + half / 2, cy + 31, 0xFFFFFFFF);
			return;
		}
		String s = state != State.IDLE ? name() + "  " + Lang.t(info()) + (muted ? "  ·  " + Lang.t("stumm") : "") : Lang.t(said());
		if (s.isEmpty()) return;
		Text t = tx(s);
		int w = tr.getWidth(t) + 24, x = (sw - w) / 2;
		Ui.rrad(c, x, 5, w, 15, 7, 0xE020202A);
		Ui.dot(c, x + 9, 12, 6, state == State.IDLE ? 0xFF9C9CB0 : muted ? 0xFFFF3B30 : 0xFF34C759);
		c.drawTextWithShadow(tr, t, x + 16, 9, 0xFFFFFFFF);
	}

	public static boolean click(double mx, double my) {
		if (state != State.INCOMING || MinecraftClient.getInstance().currentScreen instanceof net.henrysmod.gui.TelScreen || mx < cx || mx >= cx + W || my < cy || my >= cy + H) return false;
		if (my >= cy + 26) {
			Ui.click();
			if (mx < cx + W / 2.0) accept();
			else hang();
		}
		return true;
	}
}
