package net.henrysmod.gui;

import net.henrysmod.ColorFilter;
import net.henrysmod.Config;
import net.henrysmod.HenrysMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Farbfilter: jede Kachel zeigt dein Spiel mit diesem Filter, daneben groß der Vergleich vorher und nachher. */
public class FilterScreen extends StudioScreen {
	private static final int COLS = 4, TW = 90, TH = 68, GAP = 5;
	private float split = 0.5f;

	public FilterScreen(Screen parent) {
		super("Farbfilter", parent);
		pw = 660;
		ph = 350;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Farbfilter");
		int x = px + 14, y = py + 44;
		for (int i = 0; i < ColorFilter.STYLES.length; i++) {
			final int f = i;
			int bx = x + i % COLS * (TW + GAP), by = y + i / COLS * (TH + GAP);
			tile(c, bx, by, TW, TH, ColorFilter.STYLES[i].name(), cfg.cfStyle == i, () -> {
				cfg.cfStyle = f;
				if (f > 0 && cfg.cfStrength < 0.05f) cfg.cfStrength = 1f;
			});
			if (!ColorFilter.preview(c, "t" + i, i, 1f, false, -1, bx + 4, by + 4, TW - 8, TH - 20, real(TW - 8), real(TH - 20)) && i > 0)
				c.fill(bx + 4, by + 4, bx + TW - 4, by + TH - 16, 0xFF000000 | ColorFilter.STYLES[i].light());
		}
		int sx = x + COLS * (TW + GAP) + 9, sw = pw - 28 - COLS * (TW + GAP) - 9, sh = Math.round(sw * 9 / 16f), scale = (int) client.getWindow().getScaleFactor();
		Ui.shadow(c, sx, y, sw, sh, 8, Ui.alpha(cfg.accent(), 0x50));
		Ui.rrad(c, sx - 1, y - 1, sw + 2, sh + 2, 3, Ui.alpha(cfg.accent(), 0x90));
		if ("split".equals(dragId)) split = Math.max(0.02f, Math.min(0.98f, (mx - sx) / (float) sw));
		boolean ok = ColorFilter.preview(c, "big", cfg.cfStyle, cfg.cfStrength, true, split, sx, y, sw, sh, real(sw) * scale, real(sh) * scale);
		if (!ok) {
			c.fill(sx, y, sx + sw, y + sh, 0xFF101018);
			centeredFit(c, "Geht auf dieser Grafikkarte nicht", sx + sw / 2, y + sh / 2 - 4, sw - 10, 0xFFFFFFFF);
		} else {
			int lx = sx + Math.round(sw * split);
			c.fill(lx - 1, y, lx + 1, y + sh, 0xE0FFFFFF);
			Ui.dot(c, lx, y + sh / 2, 11, 0xFFFFFFFF);
			Ui.dot(c, lx, y + sh / 2, 6, cfg.accent());
			label(c, "Vorher", sx + 5, y + 5);
			String n = "Nachher";
			label(c, n, sx + sw - 17 - textRenderer.getWidth(tx(n)), y + 5);
			addSelf(sx, y, sw, sh, () -> dragId = "split");
		}
		int y2 = y + sh + 10, half = (sw - 12) / 2;
		slider(c, "cfs", sx, y2, sw, "Stärke", 0f, 1f, cfg.cfStrength, v -> cfg.cfStrength = v, BaseScreen::pct);
		slider(c, "cfa", sx, y2 + 28, half, "Sättigung", 0f, 2f, cfg.cfSat, v -> cfg.cfSat = near(v), BaseScreen::pct);
		slider(c, "cfc", sx + half + 12, y2 + 28, half, "Kontrast", 0.6f, 1.5f, cfg.cfCon, v -> cfg.cfCon = near(v), BaseScreen::pct);
		slider(c, "cfb", sx, y2 + 55, half, "Helligkeit", 0.7f, 1.3f, cfg.cfBri, v -> cfg.cfBri = near(v), BaseScreen::pct);
		slider(c, "cfw", sx + half + 12, y2 + 55, half, "Wärme", -1f, 1f, cfg.cfWarm, v -> cfg.cfWarm = Math.abs(v) < 0.04f ? 0 : v, v -> (v > 0 ? "+" : "") + Math.round(v * 100));
		btn(c, sx, y2 + 82, sw, 18, "Regler zurücksetzen", () -> {
			cfg.cfStrength = cfg.cfSat = cfg.cfCon = cfg.cfBri = 1f;
			cfg.cfWarm = 0f;
			Config.save();
		});
		String up = HenrysMod.filterUp.getBoundKeyLocalizedText().getString(), down = HenrysMod.filterDown.getBoundKeyLocalizedText().getString();
		centeredFit(c, "Im Spiel: " + up + " = stärker, " + down + " = schwächer", sx + sw / 2, y2 + 107, sw, 0xFF9C9CB0);
	}

	/** Rastet bei 100 % ein. */
	private static float near(float v) {
		return Math.abs(v - 1) < 0.025f ? 1f : v;
	}

	private void label(DrawContext c, String s, int x, int y) {
		Ui.rrad(c, x, y, textRenderer.getWidth(tx(s)) + 12, 14, 7, 0x90000000);
		text(c, s, x + 6, y + 3, 0xFFFFFFFF);
	}

	@Override
	public void removed() {
		super.removed();
		ColorFilter.release();
	}
}
