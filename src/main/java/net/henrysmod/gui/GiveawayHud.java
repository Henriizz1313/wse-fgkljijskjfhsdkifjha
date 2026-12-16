package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Giveaway;
import net.henrysmod.Themes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Kleines Giveaway-Fenster, das auch ohne offene Menüs sichtbar ist. */
public final class GiveawayHud {
	public record Row(String name, int x, int y, int w, int h) {}

	public static final List<Row> ROWS = new ArrayList<>();
	public static int rx, ry, rw, rh, ix, iy;

	public static boolean overIcon(double mx, double my) {
		return mx >= ix && mx < ix + 16 && my >= iy && my < iy + 16;
	}

	public static boolean inside(double mx, double my) {
		return mx >= rx && mx < rx + rw && my >= ry && my < ry + rh;
	}

	public static void render(DrawContext c, boolean preview) {
		Config cfg = Config.get();
		if (!Config.on("giveaway")) return;
		if (!preview && (!Giveaway.active || !cfg.gaHud)) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		TextRenderer tr = mc.textRenderer;
		Themes.Theme th = Themes.get(cfg.theme);

		List<String> names = new ArrayList<>();
		if (preview) names.addAll(List.of("Beispiel1", "Beispiel2", "Beispiel3"));
		else {
			int from = Math.max(0, Giveaway.entrants.size() - 6);
			names.addAll(Giveaway.entrants.subList(from, Giveaway.entrants.size()));
		}
		int w = 150, h = 54 + Math.max(1, names.size()) * 11 + 4;
		int x = Math.max(0, Math.min(cfg.gaX, c.getScaledWindowWidth() - w));
		int y = Math.max(0, Math.min(cfg.gaY, c.getScaledWindowHeight() - h));
		ROWS.clear();
		rx = x;
		ry = y;
		rw = w;
		rh = h;

		Ui.rr(c, x - 1, y - 1, w + 2, h + 2, Ui.alpha(th.accent(), 0xAA));
		Ui.rr(c, x, y, w, h, 0xE6101018);
		Ui.decorate(c, x, y, w, h, th, true);
		Ui.gift(c, x + 4, y + 2);
		c.drawTextWithShadow(tr, "Giveaway", x + 24, y + 6, th.accent());

		ix = x + w - 20;
		iy = y + 3;
		ItemStack st = Giveaway.prize();
		if (!st.isEmpty()) {
			c.drawItem(st, ix, iy);
			c.drawStackOverlay(tr, st, ix, iy);
		}
		long s = (preview ? cfg.gaDuration * 1000L : Giveaway.remainingMs()) / 1000;
		String time = (s / 60) + ":" + String.format("%02d", s % 60);
		int n = preview ? 3 : Giveaway.entrants.size();
		c.drawTextWithShadow(tr, "Zeit: " + time, x + 5, y + 20, 0xFFFFFFFF);
		c.drawTextWithShadow(tr, "Gebühr: " + cfg.gaFee, x + 5, y + 31, 0xFFDDDDEE);
		c.drawTextWithShadow(tr, "Teilnehmer: " + n + "/" + cfg.gaMin, x + 5, y + 42, 0xFFDDDDEE);
		int ry0 = y + 56;
		if (names.isEmpty()) c.drawTextWithShadow(tr, "noch niemand", x + 5, ry0, 0xFF777788);
		for (String nm : names) {
			c.drawTextWithShadow(tr, "• " + nm, x + 5, ry0, 0xFF9CFFB0);
			ROWS.add(new Row(nm, x + 3, ry0 - 1, w - 6, 10));
			ry0 += 11;
		}
	}

	/** Name unter dem Mauszeiger (GUI-Koordinaten) oder null. */
	public static String nameAt(double mx, double my) {
		for (Row r : ROWS) if (mx >= r.x() && mx < r.x() + r.w() && my >= r.y() && my < r.y() + r.h()) return r.name();
		return null;
	}
}
