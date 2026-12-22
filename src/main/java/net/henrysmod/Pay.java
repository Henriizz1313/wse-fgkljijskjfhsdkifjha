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

	/** Zahlung aus einer Chat-Zeile lesen (Muster: Config.gaRegex) oder null. */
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

	public static void onMessage(String text) {
		if (!Giveaway.active && !Auction.live()) return;
		In in = parse(text, Config.get().gaRegex);
		if (in == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null && in.name().equalsIgnoreCase(mc.player.getName().getString())) return;
		if (Giveaway.active) Giveaway.onPayment(in.name(), in.amount());
		if (Auction.live()) Auction.onPayment(in.name(), in.amount());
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
