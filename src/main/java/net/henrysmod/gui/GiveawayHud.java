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
		int w = 158, h = 58 + Math.max(1, names.size()) * 13 + 16;
		int x = Math.max(0, Math.min(cfg.gaX, c.getScaledWindowWidth() - w));
		int y = Math.max(0, Math.min(cfg.gaY, c.getScaledWindowHeight() - h));
		ROWS.clear();
		rx = x;
		ry = y;
		rw = w;
		rh = h;

		boolean pause = !preview && Giveaway.paused();
		AuctionHud.hudBox(c, x, y, w, h, th, th.accent());
		Ui.gift(c, x + 5, y + 3);
		c.drawTextWithShadow(tr, pause ? "Pausiert" : "Giveaway", x + 25, y + 7, 0xFFFFFFFF);
		ix = x + w - 22;
		iy = y + 3;
		ItemStack st = Giveaway.prize();
		if (!st.isEmpty()) {
			c.drawItem(st, ix, iy);
			c.drawStackOverlay(tr, st, ix, iy);
		}
		long ms = preview ? cfg.gaDuration * 700L : Giveaway.remainingMs(), s = ms / 1000;
		int n = preview ? 3 : Giveaway.entrants.size(), min = Math.max(1, cfg.gaMin);
		boolean free = Giveaway.timeless(), hurry = !free && !preview && !pause && s < 10;
		String time = free ? n + " / " + min : s / 60 + ":" + String.format("%02d", s % 60);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + 7, y + 24);
		c.getMatrices().scale(1.5f, 1.5f);
		c.drawTextWithShadow(tr, time, 0, 0, pause ? 0xFFFFB04A : hurry ? 0xFFFF6A6A : 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		String fee = "ab " + cfg.gaFee, cnt = free ? "Leute" : n + " / " + min;
		c.drawTextWithShadow(tr, fee, x + w - 7 - tr.getWidth(fee), y + 22, 0xFFFFD24A);
		c.drawTextWithShadow(tr, cnt, x + w - 7 - tr.getWidth(cnt), y + 32, n >= min ? 0xFF7CF08C : 0xFFBFC4D4);
		// Balken: Restzeit
		int bw = w - 14, fill = Math.max(4, Math.round(bw * Math.min(1f, free ? n / (float) min : ms / (cfg.gaDuration * 1000f))));
		Ui.rrad(c, x + 7, y + 44, bw, 4, 2, 0x38FFFFFF);
		Ui.rgrad(c, x + 7, y + 44, fill, 4, 2, Ui.lerp(hurry ? 0xFFFF5555 : th.accent(), 0xFFFFFFFF, 0.3f), hurry ? 0xFFFF5555 : th.accent());
		int ry0 = y + 54;
		if (names.isEmpty()) c.drawTextWithShadow(tr, "noch niemand", x + 7, ry0 + 2, 0xFF8888A0);
		for (String nm : names) {
			net.henrysmod.Skins.head(c, nm, x + 7, ry0, 10);
			c.drawTextWithShadow(tr, nm, x + 21, ry0 + 1, 0xFF9CFFB0);
			ROWS.add(new Row(nm, x + 4, ry0 - 1, w - 8, 12));
			ry0 += 13;
		}
		c.drawCenteredTextWithShadow(tr, net.henrysmod.Pay.ign(), x + w / 2, y + h - 12, 0xFFFFFFFF);
	}

	/** Name unter dem Mauszeiger (GUI-Koordinaten) oder null. */
	public static String nameAt(double mx, double my) {
		for (Row r : ROWS) if (mx >= r.x() && mx < r.x() + r.w() && my >= r.y() && my < r.y() + r.h()) return r.name();
		return null;
	}
}
