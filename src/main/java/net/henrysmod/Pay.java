package net.henrysmod;

import net.minecraft.client.MinecraftClient;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Erkennt eingehende Zahlungen im Chat und verteilt sie an Giveaway und Auktion. */
public final class Pay {
	public record In(String name, double amount) {}

	private static String patSrc = "";
	private static Pattern pat;

	private Pay() {
	}

	/** Server mit eigenem Geldsystem: Name, Kennung in der Config. */
	public static final String[] SERVERS = {"Solia SMP", "Hugo SMP", "Shy SMP"};
	public static final String[] IDS = {"solia", "hugo", "shy"};

	/**
	 * Solia SMP: „GELD » Du hast 10.000 $ von Name bekommen. Kontostand: 44.994.585.513 $“. Vor „Du hast“ darf nur das Zeichen
	 * vom Server stehen, sonst könnte jemand die Zeile einfach in den Chat schreiben.
	 */
	private static final String FRONT = "(?iu)^[^\\p{L}\\p{N}]*(?:(?:GELD|ɢᴇʟᴅ)[^\\p{L}\\p{N}]+)?";
	private static final String SOLIA = FRONT + "Du hast\\s+\\$?\\s*(?<amount>[\\d.,]+)\\s*\\$?\\s+von\\s+(?:\\S+\\s+){0,2}?(?<name>[.*+]?\\w{2,16})\\s+(?:bekommen|erhalten)\\b";
	/** Shy SMP: „MONEY | Received 10K from Name“. Auch hier darf vor MONEY nur ein Zeichen (z. B. der Kopf) stehen. */
	private static final String SHY = "(?iu)^[^\\p{L}\\p{N}]*(?:MONEY|ᴍᴏɴᴇʏ)[^\\p{L}\\p{N}]+Received\\s+\\$?\\s*(?<amount>\\d[\\d.,]*\\s*[kmbt]?)\\s*\\$?\\s+from\\s+(?:[^\\w\\s]\\S*\\s+){0,2}?(?<name>[.*+]?\\w{2,16})\\s*[.!]?$";
	private static final Pattern BALANCE = Pattern.compile(FRONT + "(?:(?:Du|Dein)\\b.*)?Kontostand\\s*:?\\s*\\$?\\s*([\\d.,]+)");
	private static double balance = -1;

	/** Gewählter Server; ohne Auswahl wie bisher Hugo SMP. */
	public static boolean solia() {
		return index() == 0;
	}

	/** Stelle des gewählten Servers in SERVERS. */
	public static int index() {
		for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(Config.get().auServer)) return i;
		return 1;
	}

	private static String regex() {
		return switch (index()) {
			case 0 -> SOLIA;
			case 2 -> SHY;
			default -> Config.get().gaRegex;
		};
	}

	public static String server() {
		return SERVERS[index()];
	}

	public static void server(int i) {
		if (!IDS[i].equals(Config.get().auServer)) balance = -1;
		Config.get().auServer = IDS[i];
		Config.save();
	}

	/** So sieht eine Zahlung auf dem gewählten Server aus. */
	public static String example(int i) {
		return switch (i) {
			case 0 -> "Du hast 1.000 $ von Name bekommen.";
			case 2 -> "MONEY | Received 10K from Name";
			default -> "Du hast $1.000 von Name erhalten.";
		};
	}

	/** Dein Kontostand aus der letzten Geld-Nachricht oder -1, solange keine kam. */
	public static double balance() {
		return balance;
	}

	public static void forget() {
		balance = -1;
	}

	/** „IGN: Name“, der erste Buchstabe groß: an diesen Namen wird bezahlt. */
	public static String ign() {
		String n = MinecraftClient.getInstance().getSession().getUsername();
		return "IGN: " + (n.isEmpty() ? n : n.substring(0, 1).toUpperCase(Locale.ROOT) + n.substring(1));
	}

	/** Zahlung aus einer Chat-Zeile lesen oder null. */
	public static In parse(String text, String regex) {
		if (text == null) return null;
		try {
			if (pat == null || !regex.equals(patSrc)) {
				pat = Pattern.compile(regex);
				patSrc = regex;
			}
			Matcher m = pat.matcher(text);
			if (!m.find()) return null;
			String name, amount;
			try {
				name = m.group("name");
				amount = m.group("amount");
			} catch (IllegalArgumentException e) {
				name = m.group(1);
				amount = m.group(2);
			}
			double v = Config.parseAmount(amount);
			return name == null || v <= 0 ? null : new In(name, v);
		} catch (Exception e) {
			return null;
		}
	}

	/** Farbcodes und besondere Leerzeichen entfernen. */
	private static String clean(String t) {
		return t == null ? "" : t.replaceAll("(?i)§[0-9a-fk-orx]", "").replaceAll("[\\u00A0\\u2007\\u2009\\u202F]", " ").strip();
	}

	public static void onMessage(String text) {
		text = clean(text);
		if (solia()) {
			Matcher m = BALANCE.matcher(text);
			// Punkt am Satzende gehört nicht zur Zahl
			if (m.find()) balance = Config.parseAmount(m.group(1).replaceAll("[.,]+$", ""));
		}
		if (!Giveaway.active && !Auction.live()) return;
		In in = parse(text, regex());
		if (in == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null && in.name().equalsIgnoreCase(mc.player.getName().getString())) return;
		if (Giveaway.active) Giveaway.onPayment(in.name(), in.amount());
		if (Auction.live()) Auction.onPayment(in.name(), in.amount());
	}

	/** Betrag so geschrieben wie auf dem gewählten Server: „1.020.000 $“ oder „$1.020.000“. */
	public static String show(double v) {
		return sign(full(v));
	}

	/** Wie show, aber kurz: „1,02M $“ oder „$1,02M“. */
	public static String tiny(double v) {
		return sign(brief(v));
	}

	private static String sign(String s) {
		return solia() ? s.substring(1) + " $" : s;
	}

	/** Voller Betrag: $1.020.000 */
	public static String full(double v) {
		return "$" + String.format(Locale.GERMANY, "%,d", Math.round(v));
	}

	/** Kurzer Betrag: $950, $10k, $1,02M, $3,5B */
	public static String brief(double v) {
		double[] div = {1e9, 1e6, 1e3};
		String[] suf = {"B", "M", "k"};
		for (int i = 0; i < 3; i++) {
			if (v < div[i]) continue;
			// abrunden, damit nie mehr angezeigt wird, als wirklich bezahlt wurde
			String s = String.format(Locale.GERMANY, "%.2f", Math.floor(v / div[i] * 100 + 1e-6) / 100);
			s = s.replaceAll("0+$", "").replaceAll(",$", "");
			return "$" + s + suf[i];
		}
		return "$" + Math.round(v);
	}
}
