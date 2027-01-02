package net.henrysmod;

import net.henrysmod.gui.WinnerScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

public final class Giveaway {
	public static boolean active;
	public static long endMs;
	public static double fee;
	/** Alle, die mitmachen (ohne Gesperrte). */
	public static final List<String> entrants = new ArrayList<>();
	/** Gesperrte, die bezahlt haben: beim Entsperren sind sie sofort wieder dabei. */
	private static final List<String> out = new ArrayList<>();
	private static boolean paused, timeless, now;
	private static long pauseLeft;
	private static ItemStack live;

	public static void setPrize(ItemStack st) {
		live = st.copy();
		Config c = Config.get();
		c.gaItem = Registries.ITEM.getId(st.getItem()).toString();
		c.gaCount = st.getCount();
		c.gaJson = StackIo.encode(st);
		Config.save();
	}

	/** Der Preis als kompletter Stack (mit Verzauberungen, wenn möglich). */
	public static ItemStack prize() {
		if (live != null) return live;
		Config c = Config.get();
		if (c.gaItem.isEmpty()) return ItemStack.EMPTY;
		ItemStack d = StackIo.decode(c.gaJson);
		if (d.isEmpty()) {
			Item it = Registries.ITEM.get(Identifier.of(c.gaItem));
			d = new ItemStack(it, Math.max(1, c.gaCount));
		}
		live = d;
		return d;
	}

	/** Nummer der Runde, damit der Bot jede nur einmal meldet. */
	static long run;

	public static void start() {
		if (!Config.on("giveaway") || Auction.live()) return;
		Config c = Config.get();
		active = true;
		run = System.currentTimeMillis();
		paused = false;
		now = false;
		timeless = c.gaNoTimer;
		entrants.clear();
		Twitch.changed();
		out.clear();
		fee = Config.parseAmount(c.gaFee);
		endMs = Util.getMeasuringTimeMs() + c.gaDuration * 1000L;
	}

	public static void stop() {
		active = false;
		paused = false;
	}

	public static boolean paused() {
		return active && paused;
	}

	/** Läuft ohne Timer, bis genug Leute mitmachen? */
	public static boolean timeless() {
		return active ? timeless : Config.get().gaNoTimer;
	}

	/** Sofort auslosen, auch wenn noch nicht genug dabei sind (nur ohne Timer). */
	public static void drawNow() {
		if (active && timeless && !entrants.isEmpty()) now = true;
	}

	/** Zeit anhalten oder weiterlaufen lassen; bezahlen geht auch in der Pause. */
	public static void togglePause() {
		if (!active) return;
		if (paused) endMs = Util.getMeasuringTimeMs() + pauseLeft;
		else pauseLeft = remainingMs();
		paused = !paused;
	}

	private static boolean has(List<String> l, String name) {
		return l.stream().anyMatch(name::equalsIgnoreCase);
	}

	/** Hat der Spieler eines der letzten Giveaways gewonnen? */
	public static boolean recent(String name) {
		Config c = Config.get();
		return has(c.gaWinners.subList(Math.max(0, c.gaWinners.size() - Math.max(0, c.gaRecent)), c.gaWinners.size()), name);
	}

	/** So oft liegt der Spieler im Lostopf: Twitch-Glück, für letzte Gewinner halbiert. */
	public static float luck(String name) {
		return Twitch.luck(name) * (recent(name) ? 0.5f : 1);
	}

	public static boolean banned(String name) {
		return has(Config.get().gaBanned, name);
	}

	/** Spieler sperren: fliegt raus und kommt auch mit neuer Zahlung nicht mehr rein. */
	public static void ban(String name) {
		if (!banned(name)) Config.get().gaBanned.add(name);
		if (entrants.removeIf(name::equalsIgnoreCase)) out.add(name);
		Twitch.changed();
		Config.save();
	}

	public static void unban(String name) {
		Config.get().gaBanned.removeIf(name::equalsIgnoreCase);
		for (String n : List.copyOf(out)) {
			if (!n.equalsIgnoreCase(name)) continue;
			out.remove(n);
			if (active && !has(entrants, n)) entrants.add(n);
		}
		Twitch.changed();
		Config.save();
	}

	public static long remainingMs() {
		if (paused()) return pauseLeft;
		return Math.max(0, endMs - Util.getMeasuringTimeMs());
	}

	public static void onPayment(String name, double amount) {
		if (!active || amount < fee) return;
		List<String> to = banned(name) ? out : entrants;
		if (has(to, name)) return;
		to.add(name);
		Twitch.joined(name);
	}

	public static void tick() {
		Twitch.tick();
		SubAlarm.tick();
		if (active && (now || !paused && (timeless ? entrants.size() >= Math.max(1, Config.get().gaMin) : Util.getMeasuringTimeMs() >= endMs))) {
			boolean forced = now;
			now = false;
			active = false;
			MinecraftClient mc = MinecraftClient.getInstance();
			Config c = Config.get();
			if (!forced && entrants.size() < c.gaMin) {
				if (mc.player != null) mc.player.sendMessage(Text.literal("§e[Giveaway] §fZu wenige Teilnehmer (" + entrants.size() + "/" + c.gaMin + ")."), false);
				return;
			}
			WinnerScreen w = new WinnerScreen(new ArrayList<>(entrants), null);
			c.gaWinners.add(w.winner());
			while (c.gaWinners.size() > 20) c.gaWinners.remove(0);
			Config.save();
			Bot.winner("giveaway", w.winner(), prize().isEmpty() ? "" : prize().getCount() + "x " + prize().getName().getString(), 0);
			mc.setScreen(w);
		}
	}
}
