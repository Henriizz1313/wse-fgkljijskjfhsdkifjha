package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Sub-Alarm: neue Abos aus dem Twitch-Chat landen hier und werden nacheinander groß eingeblendet. */
public final class SubAlarm {
	public static final int NEW = 0, AGAIN = 1, GIFT = 2, GIFTS = 3;
	public static final String SOUND = "v:ui.toast.challenge_complete", RANDOM = "Zufall";

	/** Ein Abo: Art, Name, Minecraft-Name für den Kopf (oder leer), Monate oder Anzahl, wer es verschenkt hat, Stufe 1 bis 3 und Prime. */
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
			default -> {
			}
		}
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
		style = net.henrysmod.gui.SubAlarmHud.pick(c.saStyle, style);
		if (c.saVol > 0.005f) Soundboard.twitch(c.saSound, c.saVol);
	}

	public static void tick() {
		if (now != null && age() > time) now = null;
		if (!on()) QUEUE.clear();
		MinecraftClient mc = MinecraftClient.getInstance();
		if (now == null && !QUEUE.isEmpty() && mc.world != null) start(QUEUE.poll());
	}
}
