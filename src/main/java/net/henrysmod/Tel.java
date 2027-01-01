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
import java.util.ArrayList;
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

	/** Eigene Gruppe aus Kontakten, nur bei dir gespeichert. */
	public static final class Group {
		public String name = "";
		public List<String> numbers = new ArrayList<>();
	}

	/** Jemand im laufenden Anruf; here = schon drin, sonst klingelt es noch. */
	public record Person(String name, String number, boolean here) {}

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
		private boolean rung, in, asked;
		/** Nur zum Fragen, ob der andere gerade spielt; seen = letztes Lebenszeichen. */
		private boolean peek;
		private long seen;
		private final boolean mine;
		private final long since = Util.getMeasuringTimeMs();

		private Link(boolean mine) {
			this.mine = mine;
		}
	}

	private static final Map<String, Link> LINKS = new HashMap<>();
	public static State state = State.IDLE;
	/** Erster Gesprächspartner und alle, mit denen ich direkt verbunden bin. */
	private static Link call;
	private static final List<Link> LEGS = new ArrayList<>();
	/** Mehr als zwei Leute: der Raum steht dann schon vor dem Klingeln fest. */
	private static boolean multi;
	private static String group = "";
	private static List<Person> people = List.of();
	public static final int MAX = 8;
	private static long stateMs, talkMs, soundMs, infoMs, helloMs;
	public static boolean muted, loud;
	/** Leute, die ich gerade nicht hören will (nur bis zum Auflegen). */
	static final java.util.Set<String> QUIET = new java.util.HashSet<>();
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
		if (!Config.get().telOn || now - helloMs < 400 || LINKS.values().stream().filter(k -> !k.peek).count() > 8) return;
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
		String p = b64(me.getPublic().getEncoded()), s = b64(sign(me, utf("HZRING|"), h));
		if (l.peek) {
			send(l, "on?", "p", p, "s", b64(sign(me, utf("HZON|"), h)));
			return;
		}
		if (multi) send(l, "ring", "p", p, "name", account, "s", s, "room", room, "key", secret, "host", String.valueOf(hostNo), "grp", group);
		else send(l, "ring", "p", p, "name", account, "s", s);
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
			room = "";
			multi = false;
			if (m.has("room")) {
				if (!room(m)) {
					forget(l);
					return;
				}
				multi = true;
				String g = m.has("grp") ? m.get("grp").getAsString().replaceAll("[^\\p{L}\\p{N} _-]", "") : "";
				group = g.substring(0, Math.min(18, g.length()));
			}
			LEGS.clear();
			LEGS.add(l);
			call = l;
			go(State.INCOMING);
			send(l, "ringing");
			return;
		}
		if (t.equals("on?") && !l.mine && l.pub.isEmpty()) {
			byte[] pub = b64(m.get("p").getAsString());
			if (!check(pub, b64(m.get("s").getAsString()), utf("HZON|"), l.hello)) return;
			l.pub = b64(pub);
			l.number = numberOf(pub);
			Contact c = contact(l.number);
			// nur wer selbst in meinen Kontakten steht, erfährt, dass ich online bin
			if (c == null || Config.get().telBlocked.contains(l.number) || !c.pub.isEmpty() && !c.pub.equals(l.pub)) {
				forget(l);
				return;
			}
			l.peek = true;
			send(l, "on");
			met(l);
			return;
		}
		if (l.peek) {
			if (t.equals("on")) met(l);
			else if (t.equals("off")) {
				PEERS.remove(l.number, l);
				forget(l);
			}
			return;
		}
		if (!LEGS.contains(l)) return;
		switch (t) {
			case "ringing" -> {
				l.rung = true;
				if (state == State.CALLING) go(State.RINGING);
			}
			case "no" -> {
				if (l.mine && !l.in) drop(l, switch (m.has("why") ? m.get("why").getAsString() : "") {
					case "busy" -> "Besetzt";
					case "contact" -> "Nimmt nur Anrufe von Kontakten an";
					default -> "Abgelehnt";
				});
			}
			case "ok" -> {
				if (state == State.INCOMING || state == State.IDLE) return;
				if (multi) {
					String was = room;
					int h = hostNo;
					if (!m.get("room").getAsString().equals(was)) {
						// alte Mod: macht immer einen eigenen Raum auf
						send(l, "bye");
						drop(l, "Braucht die neue Mod-Version");
						return;
					}
					if (l.mine) {
						if (l.in) return;
						l.in = true;
						pin(l);
						// falls wir inzwischen auf dem Ersatz-Server sind
						if (m.get("host").getAsInt() != h) send(l, "ok", "room", room, "key", secret, "host", String.valueOf(h));
						if (state == State.CALLING || state == State.RINGING) join();
					} else if (state == State.CONNECTING && room(m) && hostNo != h) join();
					return;
				}
				// zu zweit bestimmt immer der Angerufene Raum und Schlüssel
				if (!l.mine || !room(m)) return;
				l.in = true;
				pin(l);
				join();
			}
			case "fail" -> {
				// haben es beide gemerkt, ist der Ersatz schon ausgesucht
				if (l.mine == multi && m.get("host").getAsInt() == hostNo) next();
			}
			case "da" -> aliveMs = Util.getMeasuringTimeMs();
			case "bye" -> {
				if (!multi || state == State.INCOMING) end("Aufgelegt", false);
				else drop(l, "Aufgelegt");
			}
			default -> {
			}
		}
	}

	/** Raum aus einer Nachricht übernehmen, wenn alles daran stimmt. */
	private static boolean room(JsonObject m) {
		String r = m.get("room").getAsString(), k = m.get("key").getAsString();
		int h = m.get("host").getAsInt();
		if (!r.matches("hz[0-9a-f]{32}") || b64(k.replace('+', '-').replace('/', '_').replace("=", "")).length != 32 || h < 0 || h >= HOSTS.length) return false;
		room = r;
		secret = k;
		hostNo = h;
		return true;
	}

	private static void newRoom() {
		room = "hz" + java.util.HexFormat.of().formatHex(random(16));
		secret = Base64.getEncoder().encodeToString(random(32));
		hostNo = 0;
	}

	private static void pin(Link l) {
		Contact c = contact(l.number);
		if (c != null) c.pub = l.pub;
	}

	/** Einer ist raus. Der Anruf endet erst, wenn niemand mehr da ist. */
	private static void drop(Link l, String why) {
		String n = l.name.isEmpty() ? pretty(l.number) : l.name;
		if (LEGS.size() == 1 && (state == State.CALLING || state == State.RINGING)) {
			end(why, false);
			return;
		}
		LEGS.remove(l);
		forget(l);
		if (!multi) end(why, false);
		else say(n + ": " + Lang.t(why));
	}

	// ------------------------------------------------------------ Wer spielt gerade?

	/** Kontakte mit offener Verbindung. Beide müssen sich gegenseitig gespeichert haben. */
	private static final Map<String, Link> PEERS = new HashMap<>();
	private static final Map<String, Long> PEEKED = new HashMap<>();
	private static long peekMs, onMs;

	private static void met(Link l) {
		l.seen = Util.getMeasuringTimeMs();
		Link old = PEERS.put(l.number, l);
		if (old != null && old != l) forget(old);
	}

	/** Ist dieser Kontakt gerade im Spiel? */
	public static boolean playing(String n) {
		Link l = PEERS.get(n);
		return l != null && Util.getMeasuringTimeMs() - l.seen < 65_000 && contact(n) != null;
	}

	private static void peek(long now) {
		for (Link l : List.copyOf(LINKS.values())) if (l.peek && (l.seen == 0 ? now - l.since > 10_000 : now - l.seen > 70_000 || contact(l.number) == null)) {
			PEERS.remove(l.number, l);
			forget(l);
		}
		if (now - onMs > 25_000) {
			onMs = now;
			for (Link l : PEERS.values()) send(l, "on");
		}
		if (now - peekMs < 700) return;
		peekMs = now;
		// noch keine Antwort: einmal nachklopfen, falls der andere gerade beschäftigt war
		for (Link l : LINKS.values()) if (l.peek && l.mine && l.key == null && !l.asked && now - l.since > 3000) {
			l.asked = true;
			ask(l);
			return;
		}
		for (Contact c : Config.get().telContacts) {
			if (c.number.equals(number) || PEERS.containsKey(c.number) || Config.get().telBlocked.contains(c.number) || now - PEEKED.getOrDefault(c.number, -200_000L) < 90_000) continue;
			PEEKED.put(c.number, now);
			try {
				Link l = link(c.number);
				l.peek = true;
				ask(l);
			} catch (Exception e) {
				// beim nächsten Mal
			}
			return;
		}
	}

	/** Allen Bescheid sagen, dass ich weg bin. */
	private static void gone() {
		for (Link l : PEERS.values()) if (net != null) send(l, "off");
		for (Link l : List.copyOf(LINKS.values())) if (l.peek) forget(l);
		PEERS.clear();
		PEEKED.clear();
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
	static void say(String s) {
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
			multi = false;
			group = room = "";
			LEGS.clear();
			call = leg(n);
			muted = false;
			go(State.CALLING);
		} catch (Exception e) {
			say("Anruf geht gerade nicht");
		}
	}

	private static Link leg(String n) throws Exception {
		Link l = link(n);
		LEGS.add(l);
		ask(l);
		return l;
	}

	private static Link link(String n) throws Exception {
		Link l = new Link(true);
		l.number = n;
		l.name = who(n);
		l.eph = once();
		l.nonce = b64(random(16));
		l.listen = "hztel1/" + l.nonce + "/a";
		l.talk = "hztel1/" + l.nonce + "/b";
		listen(l);
		return l;
	}

	/** Alle aus einer Gruppe anrufen; es geht los, sobald der Erste annimmt. */
	public static void dial(Group g) {
		List<String> l = g.numbers.stream().filter(n -> contact(n) != null && !n.equals(number)).distinct().limit(MAX - 1).toList();
		if (state != State.IDLE) return;
		if (l.isEmpty()) say("In der Gruppe ist noch niemand");
		else if (!online()) say("Keine Verbindung zum Telefonnetz");
		else try {
			newRoom();
			multi = true;
			group = g.name;
			LEGS.clear();
			for (String n : l) leg(n);
			call = LEGS.get(0);
			muted = false;
			go(State.CALLING);
		} catch (Exception e) {
			say("Anruf geht gerade nicht");
		}
	}

	/** Kontakte, die noch nicht im Anruf sind. */
	public static List<Contact> free() {
		List<Person> in = people();
		return Config.get().telContacts.stream().filter(c -> !c.number.equals(number) && in.stream().noneMatch(p -> p.number.equals(c.number))).toList();
	}

	/** Leute in den laufenden Anruf holen. */
	public static void add(List<Contact> l) {
		if (state != State.TALK) return;
		for (Contact c : l) {
			if (people().size() >= MAX - 1) {
				say("Mehr als 8 Leute gehen nicht");
				return;
			}
			if (free().contains(c)) try {
				multi = true;
				leg(c.number);
			} catch (Exception e) {
				say("Anruf geht gerade nicht");
			}
		}
	}

	/** Nummern ins laufende Gespräch holen, auch ohne Kontakt; true, wenn es bei jemandem klingelt. */
	public static boolean invite(List<String> l) {
		if (state != State.TALK) {
			say("Warte kurz, bis jemand abnimmt");
			return false;
		}
		boolean any = false;
		for (String n : l) {
			if (n.length() != 10 || !n.startsWith("555")) say("Eine Nummer hat 10 Ziffern und beginnt mit 555");
			else if (n.equals(number)) say("Das ist deine eigene Nummer");
			else if (people().stream().anyMatch(p -> p.number.equals(n))) {
				if (!any) say("Ist schon im Anruf");
			} else if (people().size() >= MAX - 1) {
				say("Mehr als 8 Leute gehen nicht");
				break;
			} else try {
				multi = true;
				Link k = leg(n);
				if (k.name.isEmpty()) k.name = pretty(n);
				any = true;
			} catch (Exception e) {
				say("Anruf geht gerade nicht");
			}
		}
		return any;
	}

	/** Alle anderen im Anruf, auch die, bei denen es noch klingelt. */
	public static List<Person> people() {
		List<Person> l = new ArrayList<>(people);
		for (Link k : LEGS) if (l.stream().noneMatch(p -> p.number.equals(k.number))) l.add(new Person(k.name.isEmpty() ? pretty(k.number) : k.name, k.number, k.in && state == State.TALK && !multi));
		return l;
	}

	public static boolean multi() {
		return multi;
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
		if (!multi) newRoom();
		muted = false;
		call.in = true;
		send(call, "ok", "room", room, "key", secret, "host", String.valueOf(hostNo));
		join();
	}

	private static void join() {
		had = false;
		aloneMs = 0;
		go(State.CONNECTING);
		int h = hostNo;
		String r = room;
		JsonObject o = new JsonObject();
		o.addProperty("name", account);
		o.addProperty("nr", number);
		aliveMs = stateMs;
		TelWeb.start(HOSTS[hostNo], room, secret, o.toString(), w -> broken(w, h, r));
	}

	/** Dieser Server geht gerade nicht: der Angerufene sucht den nächsten aus. */
	private static void broken(String why, int host, String in) {
		// verspätete Meldung von einem Server, den wir schon verlassen haben
		if (host != hostNo || !in.equals(room)) return;
		if (state != State.CONNECTING && state != State.TALK) return;
		if (why.startsWith("Kein Chrome")) end(why, true);
		else if (call.mine == multi) next();
		else if (LEGS.contains(call)) send(call, "fail", "host", String.valueOf(hostNo));
		else end("Der Anruf-Server ist nicht erreichbar", true);
	}

	private static void next() {
		if (state != State.CONNECTING) return;
		if (++hostNo >= HOSTS.length) {
			end("Der Anruf-Server ist nicht erreichbar", true);
			return;
		}
		for (Link l : LEGS) if (l.in) send(l, "ok", "room", room, "key", secret, "host", String.valueOf(hostNo));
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
		if (tell) for (Link k : LEGS) if (k.key != null) send(k, was == State.INCOMING ? "no" : "bye");
		if (!LEGS.contains(l)) past(l, l.mine, false);
		for (Link k : LEGS) past(k, k.mine, !k.mine && was == State.INCOMING);
		TelShare.end();
		if (was == State.CONNECTING || was == State.TALK) TelWeb.stop();
		if (was != State.INCOMING) PhoneSound.hang();
		call = null;
		QUIET.clear();
		loud = false;
		go(State.IDLE);
		say(why);
		LEGS.forEach(Tel::forget);
		LEGS.clear();
		people = List.of();
		multi = false;
		group = room = "";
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
		return call == null ? "" : multi && state != State.INCOMING ? group.isEmpty() ? Lang.t("Gruppenanruf") : group : call.name.isEmpty() ? pretty(call.number) : call.name;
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
			case INCOMING -> !multi ? "Ruft dich an" : group.isEmpty() ? "Gruppenanruf" : Lang.t("Gruppenanruf") + ": " + group;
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

	/** Hintergrundgeräusche vom eigenen Mikrofon unterdrücken. */
	public static void noise() {
		Config.get().telNoise = !Config.get().telNoise;
		Config.save();
		TelWeb.noise(Config.get().telNoise);
	}

	/** Lautstärke 0 bis 1, mit „Laut“ doppelt so viel. */
	public static void volume() {
		TelWeb.volume(Config.get().telVol * (loud ? 2 : 1));
	}

	/** Eigene Lautstärke für eine Person: 1 = normal, 2 = doppelt. */
	public static float volume(String n) {
		return Config.get().telVols.getOrDefault(n, 1f);
	}

	public static void volume(String n, float v) {
		if (v > 0.97f && v < 1.03f) Config.get().telVols.remove(n);
		else Config.get().telVols.put(n, v);
		TelWeb.people();
	}

	public static boolean quiet(String n) {
		return QUIET.contains(n);
	}

	public static void hush(String n) {
		if (!QUIET.remove(n)) QUIET.add(n);
		TelWeb.people();
	}

	/** Ton vom fremden Bildschirm an oder aus. */
	public static void screenSound() {
		Config.get().telScreen = !Config.get().telScreen;
		Config.save();
		TelWeb.people();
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
			gone();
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
				gone();
				for (Mqtt m : net) m.close();
				subscribe(topic(number));
			}
		} else {
			for (Mqtt m : net) m.tick(now);
			if (online() && Config.get().telOn && mc.world != null) peek(now);
		}
		LINKS.values().removeIf(l -> !l.peek && !LEGS.contains(l) && now - l.since > 20_000);
		if (state == State.IDLE) {
			if (TelWeb.running() && devices != null && now - devMs > 20_000 && !(mc.currentScreen instanceof net.henrysmod.gui.TelScreen)) {
				devices = null;
				TelWeb.stop();
			}
			return;
		}
		long age = now - stateMs;
		for (Link l : List.copyOf(LEGS)) {
			if (!l.mine || l.in) continue;
			long a1 = now - l.since;
			if (l.key == null && a1 > 3000 && !l.asked) {
				l.asked = true;
				ask(l);
			}
			if (l.rung ? a1 > 40_000 : a1 > 12_000) {
				if (l.key != null) send(l, "bye");
				drop(l, l.rung ? "Geht nicht ran" : "Nicht erreichbar");
				if (state == State.IDLE) return;
			}
		}
		switch (state) {
			case RINGING, INCOMING -> {
				if (now - soundMs > (state == State.INCOMING ? 1900 : 3000)) {
					soundMs = now;
					PhoneSound.ring(state == State.RINGING);
				}
				if (state == State.INCOMING && age > 42_000) end("Verpasster Anruf", false);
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
			for (Link l : LEGS) if (l.in) send(l, "da");
		}
		boolean two = !multi || people.size() == 1 && LEGS.stream().anyMatch(k -> k.in && k.number.equals(people.get(0).number));
		if (two && state == State.TALK && now - aliveMs > 18_000) {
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
				else broken("Der Ton startet nicht", h, room);
				return;
			}
			List<Person> in = new ArrayList<>();
			for (var e1 : o.getAsJsonArray("leute")) in.add(person(e1.getAsString()));
			people = in;
			// kam über jemand anderen noch wer dazu, ist es ein Gruppenanruf
			if (others > 1) multi = true;
			int n = o.get("entschluesselt").getAsInt();
			if (n != packets) aliveMs = Util.getMeasuringTimeMs();
			packets = n;
			if (state == State.CONNECTING && others > 0 && st.equals("ton") && (n > 0 || o.get("falsch").getAsInt() == 0 && now - stateMs > 8000)) {
				talkMs = Util.getMeasuringTimeMs();
				had = true;
				go(State.TALK);
				TelWeb.mute(muted);
				volume();
				if (!o.get("filter").getAsBoolean()) say("Geräuschfilter geht gerade nicht");
			}
			if (state == State.TALK) {
				Person p = person(o.get("bildvon").getAsString());
				TelShare.live(o.get("bild").getAsBoolean(), p.name, p.number);
				TelShare.sharp = o.get("hoehe").getAsInt() + "p  ·  " + o.get("fps").getAsInt() + " FPS";
			}
			// der andere ist ohne „Auflegen“ verschwunden (Spiel aus, Internet weg)
			if (!had || others > 0) aloneMs = 0;
			else if (aloneMs == 0) aloneMs = now;
			else if (now - aloneMs > (multi ? 2500 : 6000) && LEGS.stream().noneMatch(k -> !k.in)) end(multi ? "Alle haben aufgelegt" : "Der andere ist weg", true);
		}));
	}

	/** Wer im Raum ist, sagt jeder selbst (verschlüsselt); steht die Nummer in den Kontakten, gilt mein eigener Name dafür. */
	private static Person person(String s) {
		String nr = "", n = "";
		try {
			JsonObject o = JsonParser.parseString(s).getAsJsonObject();
			nr = digits(o.get("nr").getAsString());
			n = o.get("name").getAsString();
		} catch (Exception ignored) {
			// ältere Mod
		}
		String c = who(nr);
		return new Person(!c.isEmpty() ? c : n.matches("\\w{1,16}") ? n : !multi && call != null ? call.name : Lang.t("Jemand"), nr, true);
	}

	private static final class LoggerHolder {
		private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("henrysmod");
	}

	public static void shutdown() {
		gone();
		for (Link l : LEGS) if (l.key != null) send(l, "bye");
		TelShare.end();
		TelWeb.shutdown();
	}

	// ------------------------------------------------------------ Anzeige im Spiel

	private static final int W = 196, H = 46;
	private static int cx, cy, shareW, lookW;

	private static Text tx(String s) {
		return BaseScreen.styled(Lang.t(s), Config.get().font);
	}

	/** Klingelnder Anruf oben in der Mitte, im Gespräch nur eine kleine Pille. Liegt über jedem Menü. */
	public static void card(DrawContext c) {
		MinecraftClient mc = MinecraftClient.getInstance();
		shareW = lookW = 0;
		if (mc.currentScreen instanceof net.henrysmod.gui.TelScreen || mc.currentScreen instanceof net.henrysmod.gui.ShareScreen) return;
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
			c.drawTextWithShadow(tr, tx(known() ? info() : "Unbekannte Nummer, Name nicht geprüft"), cx + 32, cy + 16, 0xFF9C9CB0);
			int half = (W - 20) / 2;
			Ui.rrad(c, cx + 8, cy + 28, half, 14, 7, 0xFF34C759);
			Ui.rrad(c, cx + 12 + half, cy + 28, half, 14, 7, 0xFFFF3B30);
			c.drawCenteredTextWithShadow(tr, Text.literal("[" + HenrysMod.holoKey.getBoundKeyLocalizedText().getString() + "] ").append(tx("Annehmen")), cx + 8 + half / 2, cy + 31, 0xFFFFFFFF);
			c.drawCenteredTextWithShadow(tr, tx("Ablehnen"), cx + 12 + half + half / 2, cy + 31, 0xFFFFFFFF);
			return;
		}
		// wer teilt, sieht das immer, auch über jedem Menü
		if (TelShare.sharing()) {
			Text a = Text.literal("").append(tx("Du teilst gerade")).append(": " + tr.trimToWidth(TelShare.title(), 110) + "   [").append(tx("Stopp")).append("]");
			shareW = tr.getWidth(a) + 24;
			int x = (sw - shareW) / 2;
			Ui.rrad(c, x, 22, shareW, 15, 7, 0xF0C4261D);
			Ui.dot(c, x + 9, 29, 6, 0xFFFFFFFF);
			c.drawTextWithShadow(tr, a, x + 16, 26, 0xFFFFFFFF);
		}
		if (TelShare.live() && TelShare.view == TelShare.View.NONE && !TelShare.closed && !(mc.currentScreen instanceof net.henrysmod.gui.TelViewScreen) && !(mc.currentScreen instanceof net.henrysmod.gui.TelLeaveScreen)) {
			Text a = Text.literal(TelShare.who + " ").append(tx("teilt den Bildschirm")).append("   [" + HenrysMod.holoKey.getBoundKeyLocalizedText().getString() + "] ").append(tx("Ansehen"));
			lookW = tr.getWidth(a) + 16;
			int x = (sw - lookW) / 2, y = lookY();
			Ui.rrad(c, x, y, lookW, 15, 7, 0xF0207A3C);
			c.drawTextWithShadow(tr, a, x + 8, y + 4, 0xFFFFFFFF);
		}
		// im Handy steht das schon auf dem Display
		if (mc.currentScreen instanceof net.henrysmod.gui.TelViewScreen || mc.currentScreen instanceof net.henrysmod.gui.TelLeaveScreen || mc.currentScreen instanceof net.henrysmod.gui.TelPickScreen) return;
		String s = state != State.IDLE && said().isEmpty() ? name() + "  " + Lang.t(info()) + (muted ? "  ·  " + Lang.t("stumm") : "") : Lang.t(said());
		if (s.isEmpty()) return;
		Text t = tx(s);
		int w = tr.getWidth(t) + 24, x = (sw - w) / 2;
		Ui.rrad(c, x, 5, w, 15, 7, 0xE020202A);
		Ui.dot(c, x + 9, 12, 6, state == State.IDLE ? 0xFF9C9CB0 : muted ? 0xFFFF3B30 : 0xFF34C759);
		c.drawTextWithShadow(tr, t, x + 16, 9, 0xFFFFFFFF);
	}

	/** Teile ich selbst auch, steht der Hinweis auf den fremden Bildschirm eine Zeile tiefer. */
	private static int lookY() {
		return shareW > 0 ? 39 : 22;
	}

	public static boolean click(double mx, double my) {
		MinecraftClient mc = MinecraftClient.getInstance();
		double off = Math.abs(mx - mc.getWindow().getScaledWidth() / 2.0);
		if (shareW > 0 && my >= 22 && my < 37 && off < shareW / 2.0) {
			Ui.click();
			TelShare.stop();
			return true;
		}
		if (lookW > 0 && my >= lookY() && my < lookY() + 15 && off < lookW / 2.0) {
			Ui.click();
			mc.setScreen(new net.henrysmod.gui.TelViewScreen(null));
			return true;
		}
		if (TelShare.click(mx, my)) return true;
		if (state != State.INCOMING || MinecraftClient.getInstance().currentScreen instanceof net.henrysmod.gui.TelScreen || mx < cx || mx >= cx + W || my < cy || my >= cy + H) return false;
		if (my >= cy + 26) {
			Ui.click();
			if (mx < cx + W / 2.0) accept();
			else hang();
		}
		return true;
	}
}
