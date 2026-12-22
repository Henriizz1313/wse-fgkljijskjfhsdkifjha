package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Cursors;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.util.Util;

import java.util.Locale;

/** Crosshair Studio: Crosshair fürs Spiel und Mauszeiger für alle Menüs aussuchen. */
public class CrosshairScreen extends BaseScreen {
	private static final String[] TABS = {"Crosshair", "Mauszeiger einfach", "Mauszeiger mit Motiv"};
	private static final int SH = 112;
	private static int tab;
	private int sx, sy, sw;

	public CrosshairScreen(Screen parent) {
		super("Crosshair Studio", parent);
		pw = 640;
		ph = 392;
	}

	/** Symbol fürs Hauptmenü (Mitte bei 0, 0). */
	static void icon(DrawContext c) {
		Crosshair.draw(c, 0, 0, 7, 0.95f, 2.5f, 5, 1.7f, 0xFFFFFFFF, true);
		Ui.dot(c, 0, 0, 3, 0xFFFF3B4B);
	}

	private static String num(float v) {
		return String.format(Locale.GERMANY, "%.1f", v);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Crosshair Studio");
		int x0 = px + 14, y0 = py + 42;
		tabs(c, x0 + 2, y0, 18, TABS, tab, i -> tab = i);
		sx = px + 422;
		sw = pw - 436;
		sy = y0;
		if (tab == 0) crosshair(c, x0, y0 + 26);
		else cursors(c, x0, y0 + 26);
	}

	private boolean tile(DrawContext c, int x, int y, int w, int h, boolean on) {
		if (on) Ui.shadow(c, x, y, w, h, 7, Ui.alpha(cfg.accent(), 0xA0));
		float k = hover(x, y, w, h);
		Ui.card(c, x, y, w, h, 8, on ? 1f : k);
		return k > 0;
	}

	private void crosshair(DrawContext c, int x0, int y0) {
		int cols = 7, t = 52, g = 5, th = 50;
		for (int i = 0; i < Crosshair.NAMES.length; i++) {
			int x = x0 + i % cols * (t + g), y = y0 + i / cols * (th + g);
			boolean on = cfg.xhStyle == i;
			tile(c, x, y, t, th, on);
			Crosshair.draw(c, x + t / 2f + 0.5f, y + 19.5f, i, i == 0 ? 1.1f : i == 21 || i == 27 ? 1.05f : 1.35f, 2, 4, 1, 0xFFFFFFFF, false);
			centeredFit(c, Crosshair.NAMES[i], x + t / 2, y + th - 13, t - 6, on ? 0xFFFFFFFF : 0xFFB4B4C6);
			final int f = i;
			addSelf(x, y, t, th, () -> {
				cfg.xhStyle = f;
				Config.save();
			});
		}
		int w = cols * (t + g) - g, y = y0 + 4 * (th + g) + 3, half = (w - 12) / 2;
		text(c, "Farbe", x0 + 2, y, 0xFFDDDDEE);
		colorPick(c, x0, y + 12, half, cfg.xhColor, v -> cfg.xhColor = v & 0xFFFFFF);
		text(c, "Farbe bei Gegner in Reichweite", x0 + half + 14, y, 0xFFDDDDEE);
		colorPick(c, x0 + half + 12, y + 12, half, cfg.xhEnemyColor, v -> cfg.xhEnemyColor = v & 0xFFFFFF);
		text(c, "Wird rot, sobald du einen Spieler schlagen kannst.", x0 + 2, y + 62, 0xFF9C9CB0);

		stage(c);
		int y2 = sy + SH + 8, h2 = (sw - 12) / 2, x2 = sx + h2 + 12;
		slider(c, "xhs", sx, y2, h2, "Größe", 0.5f, 3f, cfg.xhSize, v -> cfg.xhSize = v, BaseScreen::pct);
		slider(c, "xht", x2, y2, h2, "Dicke", 0.5f, 4f, cfg.xhThick, v -> cfg.xhThick = Math.round(v * 2) / 2f, CrosshairScreen::num);
		slider(c, "xhg", sx, y2 + 27, h2, "Abstand", 0f, 10f, cfg.xhGap, v -> cfg.xhGap = Math.round(v * 2) / 2f, CrosshairScreen::num);
		slider(c, "xhl", x2, y2 + 27, h2, "Länge", 1f, 14f, cfg.xhLen, v -> cfg.xhLen = Math.round(v * 2) / 2f, CrosshairScreen::num);
		slider(c, "xha", sx, y2 + 54, sw, "Deckkraft", 0.1f, 1f, cfg.xhAlpha, v -> cfg.xhAlpha = v, BaseScreen::pct);
		toggle(c, sx, y2 + 83, sw, 19, "Rot bei Spieler in Reichweite", cfg.xhEnemy, () -> cfg.xhEnemy = !cfg.xhEnemy);
		toggle(c, sx, y2 + 106, sw, 19, "Auch bei Mobs und Tieren", cfg.xhMobs, () -> cfg.xhMobs = !cfg.xhMobs);
		toggle(c, sx, y2 + 129, sw, 19, "Dunkler Rand", cfg.xhOutline, () -> cfg.xhOutline = !cfg.xhOutline);
		btn(c, sx, y2 + 153, sw, 18, "Zurücksetzen", () -> {
			Config d = new Config();
			cfg.xhSize = d.xhSize;
			cfg.xhGap = d.xhGap;
			cfg.xhLen = d.xhLen;
			cfg.xhThick = d.xhThick;
			cfg.xhAlpha = d.xhAlpha;
			cfg.xhColor = d.xhColor;
			cfg.xhEnemyColor = d.xhEnemyColor;
			Config.save();
		});
	}

	/** Bühne mit Wiese: das Crosshair wandert zwischen Himmel und Spieler. */
	private void stage(DrawContext c) {
		Ui.card(c, sx, sy, sw, SH, 12, 0f);
		boolean solid = Ui.solid;
		Ui.solid = true;
		Ui.rgrad(c, sx + 3, sy + 3, sw - 6, SH - 6, 9, 0xFF6FA6E8, 0xFFC6DFF5);
		Ui.rgrad(c, sx + 3, sy + SH - 38, sw - 6, 35, 9, 0xFF6FAE4C, 0xFF3E7A2E);
		Ui.solid = solid;
	}

	/** Weg des Crosshairs: 0 = im Himmel, 1 = auf dem Spieler. */
	private static float path() {
		float t = Util.getMeasuringTimeMs() % 4000 / 4000f, k = t < 0.4f ? 0 : t < 0.5f ? (t - 0.4f) * 10 : t < 0.9f ? 1 : (1 - t) * 10;
		return k * k * (3 - 2 * k);
	}

	private void cursors(DrawContext c, int x0, int y0) {
		int cols = 7, t = 52, g = 5, th = 50, n = tab == 1 ? Crosshair.NAMES.length : Cursors.count() + 1;
		for (int k = 0; k < n; k++) {
			int i = tab == 1 && k > 0 ? Cursors.SIMPLE + k : k, x = x0 + k % cols * (t + g), y = y0 + k / cols * (th + g);
			boolean on = cfg.curStyle == i;
			tile(c, x, y, t, th, on);
			if (i == 0) Ui.tex(c, Cursors.texture(0, 0), x + t / 2 - 10, y + 8, 22, 22, 128, 128, 0x80FFFFFF);
			else Ui.tex(c, Cursors.texture(i, cfg.curColor), x + t / 2 - 15, y + 5, 31, 31, 128, 128, 0xFFFFFFFF);
			centeredFit(c, Cursors.name(i), x + t / 2, y + th - 12, t - 6, on ? 0xFFFFFFFF : 0xFFB4B4C6);
			final int f = i;
			addSelf(x, y, t, th, () -> {
				cfg.curStyle = f;
				Config.save();
			});
		}
		text(c, "Gilt in allen Menüs, im Inventar und im Hauptmenü.", x0 + 2, y0 + (tab == 1 ? 4 : 5) * (th + g) + 10, 0xFF9C9CB0);
		stage(c);
		int y2 = sy + SH + 10;
		slider(c, "curs", sx, y2, sw, "Größe", 16f, 96f, cfg.curSize, v -> cfg.curSize = Math.round(v / 2) * 2, v -> Math.round(v) + " px");
		toggle(c, sx, y2 + 30, sw, 19, "Eigene Farbe", cfg.curColor != 0, () -> cfg.curColor = cfg.curColor != 0 ? 0 : cfg.accent() & 0xFFFFFF | 0x010000);
		if (cfg.curColor != 0) colorPick(c, sx, y2 + 54, sw, cfg.curColor, v -> cfg.curColor = Math.max(1, v & 0xFFFFFF));
		else textFit(c, "Originalfarben des Mauszeigers", sx + 6, y2 + 57, sw - 12, 0xFF9C9CB0);
		textFit(c, "Du siehst ihn sofort an deiner Maus.", sx + 6, y2 + 106, sw - 12, 0xFFDDDDEE);
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		float k = path();
		int cx = sx + sw / 2 + 34;
		if (tab == 0 && client.player != null) InventoryScreen.drawEntity(c, real(cx - 40), real(sy + 8), real(cx + 40), real(sy + SH - 6), Math.round(42 * s), 0.0625f, real(cx) - 60, real(sy + 50), client.player);
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		if (tab == 0) {
			float x = sx + 52.5f + (cx - sx - 52) * k, y = sy + 44.5f + 8 * k;
			boolean hot = cfg.xhEnemy && k > 0.75f;
			if (cfg.xhStyle == 0) Crosshair.draw(c, x, y, 0, 1f, 0, 0, 0, hot ? 0xFF000000 | cfg.xhEnemyColor : 0xFFFFFFFF, false);
			else Crosshair.draw(c, x, y, cfg.xhStyle, 1f, hot ? 1f : 0f);
		} else if (Cursors.valid(cfg.curStyle)) Ui.tex(c, Cursors.texture(cfg.curStyle, cfg.curColor), sx + sw / 2 - 42, sy + 14, 84, 84, 128, 128, 0xFFFFFFFF);
		else centered(c, "Normaler Mauszeiger", sx + sw / 2, sy + 50, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
	}
}
