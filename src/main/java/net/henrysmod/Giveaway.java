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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Giveaway {
	public static boolean active;
	public static long endMs;
	public static double fee;
	public static final List<String> entrants = new ArrayList<>();
	private static String patSrc = "";
	private static Pattern pat;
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

	public static void start() {
		if (!Config.on("giveaway")) return;
		Config c = Config.get();
		active = true;
		entrants.clear();
		fee = Config.parseAmount(c.gaFee);
		endMs = Util.getMeasuringTimeMs() + c.gaDuration * 1000L;
	}

	public static void stop() {
		active = false;
	}

	public static long remainingMs() {
		return Math.max(0, endMs - Util.getMeasuringTimeMs());
	}

	public static void onMessage(String text) {
		if (!active || text == null) return;
		try {
			String src = Config.get().gaRegex;
			if (pat == null || !src.equals(patSrc)) {
				pat = Pattern.compile(src);
				patSrc = src;
			}
			Matcher m = pat.matcher(text);
			if (m.find()) {
				String name, amount;
				try {
					name = m.group("name");
					amount = m.group("amount");
				} catch (IllegalArgumentException e) {
					name = m.group(1);
					amount = m.group(2);
				}
				double amt = Config.parseAmount(amount);
				MinecraftClient mc = MinecraftClient.getInstance();
				if (mc.player != null && name.equalsIgnoreCase(mc.player.getName().getString())) return;
				if (amt >= fee && !entrants.contains(name)) entrants.add(name);
			}
		} catch (Exception ignored) {
		}
	}

	public static void tick() {
		if (active && Util.getMeasuringTimeMs() >= endMs) {
			active = false;
			MinecraftClient mc = MinecraftClient.getInstance();
			Config c = Config.get();
			if (entrants.size() < c.gaMin) {
				if (mc.player != null) mc.player.sendMessage(Text.literal("§e[Giveaway] §fZu wenige Teilnehmer (" + entrants.size() + "/" + c.gaMin + ")."), false);
				return;
			}
			mc.setScreen(new WinnerScreen(new ArrayList<>(entrants), null));
		}
	}
}
