package net.henrysmod;

import net.henrysmod.gui.CommandsScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Werbung für Giveaway und Auktion: eigene Nachricht mit Platzhaltern, die ein Klick in den Chat schickt. */
public final class Advert {
	public static final String GIVEAWAY = "Giveaway! Zu gewinnen: {item} - Mitmachen mit /pay {name} {betrag} - noch {zeit}!";
	public static final String AUCTION = "Auktion! {item} - Bieten mit /pay {name} <Betrag> - Höchstes Gebot: {gebot} - noch {zeit}!";
	/** Mehr nimmt der Chat nicht an. */
	public static final int MAX = 256;
	/** So lange ist der Knopf nach dem Senden gesperrt, damit ein Doppelklick nicht als Spam zählt. */
	private static final long WAIT = 5000;
	private static long sentAt = -WAIT;

	private Advert() {
	}

	public static String raw(boolean auction) {
		Config c = Config.get();
		String s = auction ? c.auAd : c.gaAd;
		return s == null || s.isBlank() ? auction ? AUCTION : GIVEAWAY : s;
	}

	public static void set(boolean auction, String s) {
		if (auction) Config.get().auAd = s;
		else Config.get().gaAd = s;
	}

	/** Platzhalter der Nachricht. */
	public static String[] keys(boolean auction) {
		return auction ? new String[]{"{item}", "{name}", "{gebot}", "{zeit}"} : new String[]{"{item}", "{name}", "{betrag}", "{zeit}", "{spieler}"};
	}

	/** Fertige Nachricht mit eingesetzten Werten. */
	public static String text(boolean auction) {
		Config c = Config.get();
		ItemStack st = auction ? Auction.item() : Giveaway.prize();
		String item = st.isEmpty() ? "?" : (st.getCount() > 1 ? st.getCount() + "x " : "") + st.getName().getString();
		long ms = auction ? Auction.live() ? Auction.remainingMs() : c.auDuration * 1000L : Giveaway.active ? Giveaway.remainingMs() : c.gaDuration * 1000L;
		long sec = (long) Math.ceil(ms / 1000.0);
		int left = Math.max(0, c.gaMin - (Giveaway.active ? Giveaway.entrants.size() : 0));
		Auction.Bidder b = auction ? Auction.leader() : null;
		String s = raw(auction)
			.replace("{name}", MinecraftClient.getInstance().getSession().getUsername())
			.replace("{betrag}", c.gaFee)
			.replace("{gebot}", b == null ? "noch keins" : Pay.show(b.value()))
			.replace("{zeit}", !auction && Giveaway.timeless() ? left == 1 ? "1 Platz" : left + " Plätze" : sec < 60 ? sec + " s" : sec / 60 + ":" + String.format("%02d", sec % 60) + " min")
			.replace("{spieler}", String.valueOf(Giveaway.entrants.size()))
			.replace("{item}", item);
		s = s.replaceAll("§.?", "").replaceAll("\\p{Cntrl}", "").replaceAll("\\s+", " ").strip();
		return s.length() > MAX ? s.substring(0, MAX) : s;
	}

	/** Gerade gesendet (Knopf ist kurz gesperrt)? */
	public static boolean waiting() {
		return Util.getMeasuringTimeMs() - sentAt < WAIT;
	}

	public static void send(boolean auction) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (waiting() || mc.player == null) return;
		String t = text(auction);
		// Test-Auktion: nur dir selbst zeigen, es gibt ja nichts zu kaufen
		if (auction && Auction.live() && Auction.test()) mc.player.sendMessage(Text.literal("§e[Test, nur für dich] §f" + t), false);
		else if (!CommandsScreen.run(t)) return;
		sentAt = Util.getMeasuringTimeMs();
	}
}
