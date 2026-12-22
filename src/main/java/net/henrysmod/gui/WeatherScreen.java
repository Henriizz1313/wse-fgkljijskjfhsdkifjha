package net.henrysmod.gui;

import net.henrysmod.ArenaWeather;
import net.henrysmod.HitFx;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Arena-Wetter: alle Arten als kleine bewegte Bilder, groß an deiner Figur. */
public class WeatherScreen extends StudioScreen {
	private static final int COLS = 4, TW = 92, TH = 90, GAP = 5;
	private static final int[] TOP = {0xFF2A2A38, 0xFF3A1410, 0xFF7A4A6A, 0xFF4A6A94, 0xFF102018, 0xFF0A1030, 0xFF5A3418, 0xFF2A0610, 0xFF2C2A2C, 0xFF1A5A7A, 0xFF4A5478, 0xFF5A1A3A};

	public WeatherScreen(Screen parent) {
		super("Arena-Wetter", parent);
		pw = 640;
		ph = 344;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Arena-Wetter");
		int x = px + 14, y = py + 44;
		double t = time();
		for (int i = 0; i < ArenaWeather.NAMES.length; i++) {
			final int f = i;
			int bx = x + i % COLS * (TW + GAP), by = y + i / COLS * (TH + GAP);
			tile(c, bx, by, TW, TH, ArenaWeather.NAMES[i], cfg.awStyle == i, () -> cfg.awStyle = f);
			Ui.rgrad(c, bx + 4, by + 4, TW - 8, TH - 20, 6, TOP[i], Ui.lerp(TOP[i], 0xFF000000, 0.55f));
			if (i == 0) {
				Ui.rrad(c, bx + TW / 2 - 12, by + 36, 24, 3, 1, 0x90FFFFFF);
				continue;
			}
			c.enableScissor(bx + 5, by + 5, bx + TW - 5, by + TH - 17);
			HitFx.Draw d = ArenaWeather.menu(i, 0.09f);
			ArenaWeather.paint(d, i, 0, 0, 0, 1.9f, 1.55f, t, 1.15f, 0.7f, null, true);
			d.menu(c, bx + TW / 2f, by + 4 + (TH - 20) / 2f, 24, 0);
			c.disableScissor();
		}
		int sx = x + COLS * (TW + GAP) + 9, sw = pw - 28 - COLS * (TW + GAP) - 9, sh = 132;
		stage(c, sx, y, sw, sh, "Sonnenuntergang am Meer", cfg.awStyle == 7 ? 0x90200008 : 0x60000818);
		c.disableScissor();
		int y2 = y + sh + 9, half = (sw - 12) / 2;
		slider(c, "awm", sx, y2, half, "Menge", 0.2f, 2.5f, cfg.awAmount, v -> cfg.awAmount = v, BaseScreen::pct);
		slider(c, "aws", sx + half + 12, y2, half, "Größe", 0.5f, 2.5f, cfg.awSize, v -> cfg.awSize = v, BaseScreen::pct);
		slider(c, "awt", sx, y2 + 27, half, "Tempo", 0.2f, 2.5f, cfg.awSpeed, v -> cfg.awSpeed = v, BaseScreen::pct);
		slider(c, "awa", sx + half + 12, y2 + 27, half, "Deckkraft", 0.1f, 1f, cfg.awAlpha, v -> cfg.awAlpha = v, BaseScreen::pct);
		toggle(c, sx, y2 + 54, sw, 19, "Nur draußen (nicht unter Dächern)", cfg.awOutside, () -> cfg.awOutside = !cfg.awOutside);
		ownColor(c, sx, y2 + 77, sw, cfg.awColor, v -> cfg.awColor = v);
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		int x = px + 14 + COLS * (TW + GAP) + 9, y = py + 44, w = pw - 28 - COLS * (TW + GAP) - 9, h = 132;
		for (int half = 1; half <= 2; half++) {
			if (cfg.awStyle > 0) {
				c.getMatrices().pushMatrix();
				c.getMatrices().scale(s, s);
				c.enableScissor(x, y, x + w, y + h);
				HitFx.Draw d = ArenaWeather.menu(cfg.awStyle, Math.max(0.05f, 0.23f * cfg.awAmount));
				ArenaWeather.paint(d, cfg.awStyle, 0, 0, 0, 3.4f, 2.1f, time(), cfg.awSize, cfg.awSpeed, null, true);
				d.menu(c, x + w / 2f, y + h / 2f, 34, half);
				c.disableScissor();
				c.getMatrices().popMatrix();
			}
			if (half == 1) figure(c, real(x + 20), real(y + 4), real(x + w - 20), real(y + h), 54 * s, (float) (20 * Math.sin(time() * 0.6)), 8, 0.9f, st -> {
			});
		}
	}
}
