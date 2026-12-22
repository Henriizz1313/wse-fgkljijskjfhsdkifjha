package net.henrysmod.gui;

import net.henrysmod.Afterimage;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Sprint-Nachbild: rennende Figur mit ihren Nachbildern, zehn Arten und Regler. */
public class AfterimageScreen extends StudioScreen {
	private static final int SW = 390, SH = 168, COLS = 5;

	public AfterimageScreen(Screen parent) {
		super("Sprint-Nachbild", parent);
		pw = 620;
		ph = 346;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Sprint-Nachbild");
		int x = px + 14, y = py + 44;
		double t = time();
		stage(c, x, y, SW, SH, "Sonnenuntergang am Meer", 0x60081028);
		// Boden zieht vorbei
		Ui.rgrad(c, x, y + SH - 34, SW, 34, 0, 0x30FFFFFF, 0x50000000);
		for (int i = 0; i < 12; i++) {
			int lx = x + Math.floorMod((int) (i * 40 + t * 150), 480) - 40;
			c.fill(lx, y + SH - 20 + i % 3 * 6, lx + 22, y + SH - 19 + i % 3 * 6, 0x40FFFFFF);
		}
		c.disableScissor();

		int tw = (SW - (COLS - 1) * 6) / COLS, th = 53, ty = y + SH + 8;
		for (int i = 0; i < Afterimage.NAMES.length; i++) {
			final int f = i;
			int bx = x + i % COLS * (tw + 6), by = ty + i / COLS * (th + 6);
			tile(c, bx, by, tw, th, Afterimage.NAMES[i], cfg.aiStyle == i, () -> cfg.aiStyle = f);
			// kleine rennende Figur aus fünf Farbstufen
			for (int k = 4; k >= 0; k--) {
				int id = 12 - k, col = i == Afterimage.REAL ? k == 0 ? 0x3FB8C4 : 0x9AA4B4 : Afterimage.color(i, cfg.aiColor, k / 4.5f, id);
				man(c, bx + tw / 2 - 18 + k * 9, by + 8, (k == 0 ? 255 : 190 - 38 * k) << 24 | Ui.lerp(0xFF000000 | col, 0xFFFFFFFF, k == 0 ? 0.25f : 0) & 0xFFFFFF, t * 9 - k * 0.8);
			}
		}

		int rx = x + SW + 14, rw = pw - 28 - SW - 14;
		slider(c, "ail", rx, y, rw, "Länge", 0.2f, 1.5f, cfg.aiLen, v -> cfg.aiLen = v, v -> String.format(java.util.Locale.GERMANY, "%.1f s", v));
		slider(c, "aig", rx, y + 27, rw, "Abstand", 0.2f, 1.5f, cfg.aiGap, v -> cfg.aiGap = v, v -> String.format(java.util.Locale.GERMANY, "%.1f Blöcke", v));
		slider(c, "aia", rx, y + 54, rw, "Deckkraft", 0.1f, 1f, cfg.aiAlpha, v -> cfg.aiAlpha = v, BaseScreen::pct);
		if (cfg.aiStyle == Afterimage.REAL) textFit(c, "Zeigt deinen echten Skin", rx + 6, y + 88, rw - 12, 0xFF9C9CB0);
		else ownColor(c, rx, y + 82, rw, cfg.aiColor, v -> cfg.aiColor = v);
		toggle(c, rx, y + 156, rw, 19, "Funken", cfg.aiSparks, () -> cfg.aiSparks = !cfg.aiSparks);
		toggle(c, rx, y + 179, rw, 19, "Auch beim Gehen und Fliegen", cfg.aiAlways, () -> cfg.aiAlways = !cfg.aiAlways);
		toggle(c, rx, y + 202, rw, 19, "Auch bei anderen Spielern", cfg.aiOthers, () -> cfg.aiOthers = !cfg.aiOthers);
		int ly = y + 230;
		for (var line : textRenderer.wrapLines(tx(net.henrysmod.Lang.t("Drücke F5 und renne los. Die Nachbilder sind hinter dir, deshalb siehst du sie nicht in der Ich-Ansicht. Nur du siehst sie.")), rw - 4)) {
			c.drawTextWithShadow(textRenderer, line, rx + 2, ly, 0xFF9C9CB0);
			ly += 10;
		}
	}

	private static void man(DrawContext c, int x, int y, int col, double run) {
		int a = (int) Math.round(Math.sin(run) * 3);
		c.fill(x - 3, y, x + 3, y + 6, col);
		c.fill(x - 2, y + 7, x + 2, y + 16, col);
		c.fill(x - 2 + a, y + 17, x + a, y + 25, col);
		c.fill(x - a, y + 17, x + 2 - a, y + 25, col);
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		int x = px + 14, y = py + 44;
		double t = time();
		// links Platz lassen, damit rechts die Nachbilder hinpassen: die Figur steht in der Mitte eines breiten Fensters
		int cx = x + 96, half = SW - 96;
		c.enableScissor(real(x), real(y), real(x + SW), real(y + SH));
		figure(c, real(cx - half), real(y + 2), real(cx + half), real(y + SH - 6), 62 * s, 90, 6, 0.95f, st -> {
			st.shadowPieces.clear();
			st.limbSwingAnimationProgress = (float) (t * 5.6 * 2.4 % 1000);
			st.limbSwingAmplitude = 1;
			Afterimage.preview = st;
		});
		c.disableScissor();
	}
}
