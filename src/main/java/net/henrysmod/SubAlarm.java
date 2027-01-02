package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Sub-Alarm: neue Abos, Raids, Bits und Follower landen hier und werden nacheinander groß eingeblendet. */
public final class SubAlarm {
	public static final int NEW = 0, AGAIN = 1, GIFT = 2, GIFTS = 3, RAID = 4, BITS = 5, FOLLOW = 6;
	public static final String SOUND = "v:ui.toast.challenge_complete", RANDOM = "Zufall";

	/** Einstellungen für Raids, Bits und Follower; bei min steht, ab wie vielen Leuten oder Bits es losgeht. */
	public static final class Extra {
		public boolean on = true;
		public String style = "", title = "", sound = SOUND;
		public int min = 1;

		public Extra() {
		}

		private Extra(String style, String sound) {
			this.style = style;
			this.sound = sound;
		}
	}

	public static List<Extra> defaults() {
		return new ArrayList<>(List.of(new Extra("Ansturm", "v:event.raid.horn"), new Extra("Kristallregen", "s:coins"), new Extra("Herzschlag", "v:entity.player.levelup")));
	}

	static void repair(Config c) {
		List<Extra> d = defaults();
		if (c.saMore == null) c.saMore = d;
		for (int i = 0; i < d.size(); i++) {
			if (c.saMore.size() <= i) c.saMore.add(d.get(i));
			Extra e = c.saMore.get(i);
			if (e == null) c.saMore.set(i, d.get(i));
			else {
				if (e.style == null || e.style.isEmpty()) e.style = d.get(i).style;
				if (e.title == null) e.title = "";
				if (e.sound == null) e.sound = d.get(i).sound;
				e.min = Math.max(1, e.min);
			}
		}
	}

	/** 0 = Subs, 1 = Raids, 2 = Bits, 3 = Follower. */
	public static int group(int kind) {
		return Math.max(0, kind - GIFTS);
	}

	/** Einstellungen der Gruppe, null bei den Subs (die stehen direkt in der Config). */
	public static Extra extra(int group) {
		return group == 0 ? null : Config.get().saMore.get(group - 1);
	}

	/** Ein Alarm: Art, Name, Minecraft-Name für den Kopf (oder leer), Monate oder Anzahl, wer es verschenkt hat, Stufe 1 bis 3 und Prime. */
	public record Alert(int kind, String name, String mc, int count, String from, int tier, boolean prime) {}

	private static final ArrayDeque<Alert> QUEUE = new ArrayDeque<>();
	/** Geschenk-Pakete, deren einzelne Abos nicht noch mal gezeigt werden. */
	private static final Set<String> PACKS = new HashSet<>();
	private static Alert now;
	private static String style = "";
	private static long at;
	private static float time;

	private SubAlarm() {
	}

	public static boolean on() {
		return License.owner() && Config.on("subalarm"); // gibt es nur für den Besitzer
	}

	public static Alert now() {
		return now;
	}

	public static String style() {
		return style;
	}

	public static float age() {
		return (Util.getMeasuringTimeMs() - at) / 1000f;
	}

	public static float time() {
		return time;
	}

	/** Meldung vom Twitch-Chat (USERNOTICE), die Angaben kommen aus den Tags. */
	static void notice(java.util.function.UnaryOperator<String> tag) {
		String id = tag.apply("msg-id"), name = clean(tag.apply("display-name"), tag.apply("login"));
		String plan = tag.apply("msg-param-sub-plan"), pack = tag.apply("msg-param-community-gift-id");
		if (pack.isEmpty()) pack = tag.apply("msg-param-origin-id");
		int tier = plan.equals("3000") ? 3 : plan.equals("2000") ? 2 : 1;
		boolean prime = plan.equals("Prime"), anon = id.startsWith("anon") || tag.apply("login").equals("ananonymousgifter");
		if (anon) name = Lang.t("Ein Unbekannter");
		Config c = Config.get();
		switch (id) {
			case "sub", "resub" -> {
				int m = number(tag.apply("msg-param-cumulative-months"));
				if (id.equals("sub") || m < 2) add(new Alert(NEW, name, head(tag.apply("login"), name), 1, "", tier, prime));
				else if (c.saAgain) add(new Alert(AGAIN, name, head(tag.apply("login"), name), m, "", tier, prime));
			}
			case "giftpaidupgrade", "primepaidupgrade", "anongiftpaidupgrade" -> add(new Alert(NEW, name, head(tag.apply("login"), name), 1, "", tier, false));
			case "submysterygift", "anonsubmysterygift" -> {
				if (!pack.isEmpty()) {
					if (PACKS.size() > 200) PACKS.clear();
					PACKS.add(pack);
				}
				if (c.saGift) add(new Alert(GIFTS, name, anon ? "" : head(tag.apply("login"), name), Math.max(1, number(tag.apply("msg-param-mass-gift-count"))), "", tier, false));
			}
			case "subgift", "anonsubgift" -> {
				if (!c.saGift || PACKS.contains(pack)) return;
				String login = tag.apply("msg-param-recipient-user-name"), to = clean(tag.apply("msg-param-recipient-display-name"), login);
				if (!to.isEmpty()) add(new Alert(GIFT, to, head(login, to), 1, name, tier, false));
			}
			case "raid" -> {
				String login = tag.apply("msg-param-login").isEmpty() ? tag.apply("login") : tag.apply("msg-param-login"), from = clean(tag.apply("msg-param-displayName"), login);
				int n = Math.max(1, number(tag.apply("msg-param-viewerCount")));
				Extra e = extra(1);
				if (e.on && n >= e.min && !from.isEmpty()) add(new Alert(RAID, from, head(login, from), n, "", 1, false));
			}
			default -> {
			}
		}
	}

	/** Chat-Nachricht mit Bits. */
	static void bits(String login, java.util.function.UnaryOperator<String> tag) {
		int n = number(tag.apply("bits"));
		String from = tag.apply("source-room-id");
		// im gemeinsamen Chat gehören die Bits einem anderen Kanal
		if (n == 0 || !from.isEmpty() && !from.equals(tag.apply("room-id"))) return;
		boolean anon = login.equalsIgnoreCase("ananonymouscheerer");
		String name = anon ? Lang.t("Ein Unbekannter") : clean(tag.apply("display-name"), login);
		Extra e = extra(2);
		if (e.on && n >= e.min) add(new Alert(BITS, name, anon ? "" : head(login, name), n, "", 1, false));
	}

	// ---- Follower kennt nur der Bot, im Chat stehen sie nicht
	private static final Set<String> FOLLOWED = new HashSet<>();
	private static long since = -1;

	static boolean wantsFollowers() {
		return on() && extra(3).on;
	}

	/** Die letzten Follower vom Bot: {n: Name, l: Login, t: Zeit}. Beim ersten Mal merkt sich die Mod nur, wer schon da ist. */
	static void followers(JsonArray list) {
		long top = since;
		for (int i = list.size() - 1; i >= 0; i--) {
			JsonObject o = list.get(i).getAsJsonObject();
			long t = o.get("t").getAsLong();
			String login = o.get("l").getAsString(), name = clean(o.get("n").getAsString(), login);
			top = Math.max(top, t);
			// wer entfolgt und wieder folgt, zählt nur einmal; bei einer Welle von Bots ist nach ein paar Schluss
			if (!FOLLOWED.add(login) || since < 0 || t <= since || name.isEmpty() || QUEUE.size() > 8) continue;
			add(new Alert(FOLLOW, name, head(login, name), 1, "", 1, false));
		}
		since = Math.max(0, top);
	}

	private static String clean(String shown, String login) {
		String s = shown.replace("\\s", " ").replaceAll("[\\p{Cntrl}§\\\\]", "").strip();
		return s.isEmpty() ? login : s.substring(0, Math.min(25, s.length()));
	}

	private static int number(String s) {
		return s.matches("\\d{1,6}") ? Integer.parseInt(s) : 0;
	}

	/** Minecraft-Name zum Zuschauer, nur wenn er verknüpft ist oder gerade mitspielt. Fremde Skins mit zufällig gleichem Namen gibt es so nicht. */
	private static String head(String login, String name) {
		Twitch.Link l = Config.get().gaLinks.get(login.toLowerCase(Locale.ROOT));
		if (l != null && !l.mc.isEmpty() && !l.mc.startsWith(".")) return l.mc;
		var net = MinecraftClient.getInstance().getNetworkHandler();
		return net != null && net.getCaseInsensitivePlayerInfo(name) != null ? name : "";
	}

	private static void add(Alert a) {
		if (on() && QUEUE.size() < 30) QUEUE.add(a);
	}

	/** Probe aus dem Menü. */
	public static void test(Alert a) {
		QUEUE.clear();
		start(a);
	}

	public static Alert sample() {
		String me = MinecraftClient.getInstance().getSession().getUsername();
		return new Alert(NEW, me, me, 1, "", 1, false);
	}

	private static void start(Alert a) {
		Config c = Config.get();
		now = a;
		at = Util.getMeasuringTimeMs();
		// warten viele, geht es schneller
		time = QUEUE.size() > 2 ? Math.min(3f, c.saTime) : c.saTime;
		Extra e = extra(group(a.kind));
		style = net.henrysmod.gui.SubAlarmHud.pick(e == null ? c.saStyle : e.style, style, group(a.kind));
		if (c.saVol > 0.005f) Soundboard.twitch(e == null ? c.saSound : e.sound, c.saVol);
	}

	public static void tick() {
		if (now != null && age() > time) now = null;
		if (!on()) QUEUE.clear();
		MinecraftClient mc = MinecraftClient.getInstance();
		if (now == null && !QUEUE.isEmpty() && mc.world != null) start(QUEUE.poll());
	}
}
