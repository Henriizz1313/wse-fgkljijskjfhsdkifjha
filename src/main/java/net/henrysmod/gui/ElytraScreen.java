package net.henrysmod.gui;

import net.henrysmod.ElytraTrail;
import net.henrysmod.HitFx;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Elytra-Spuren: fliegende Figur mit laufender Spur, sechs Arten und Regler. */
public class ElytraScreen extends StudioScreen {
	private static final int SW = 390, SH = 206;

	public ElytraScreen(Screen parent) {
		super("Elytra-Spuren", parent);
		pw = 620;
		ph = 346;
	}

	/** Punkte einer Spur, die vom Flügel nach unten hinten läuft. */
	private static float[][] path(double t, int side, float hw, float top, float len, float spread, int n) {
		double run = t * 18;
		int id = (int) Math.floor(run);
		float f = (float) (run - id);
		float[][] p = new float[n + 1][];
		for (int i = 0; i <= n; i++) {
			float a = i == 0 ? 0 : (i - 1 + f) / n;
			float wave = (float) Math.sin(t * 1.6 - a * 3.4) * 0.55f * a;
			p[i] = new float[]{side * (hw + spread * a * a) + wave, top - len * (float) Math.pow(a, 0.85), 0, a, (id - i) % 4000 + 4000};
		}
		return p;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Elytra-Spuren");
		int x = px + 14, y = py + 44;
		double t = time();
		stage(c, x, y, SW, SH, "Sonnenuntergang am Meer", 0x50081028);
		HitFx.Draw d = ElytraTrail.menu(cfg.etStyle);
		float u = 40;
		int n = Math.max(8, Math.round(cfg.etLen * 18));
		for (int s = -1; s <= 1; s += 2) ElytraTrail.paint(d, cfg.etStyle, path(t, s, 1.42f, 1.22f, 1.4f + 1.35f * Math.min(2.2f, cfg.etLen), 1.7f, n), s > 0 ? 5000 : 0, (float) t, cfg.etWidth * 1.35f, true, true);
		d.menu(c, x + SW / 2f + fx(t), y + SH * 0.52f + fy(t), u, 0);
		if (cfg.etLines) ElytraTrail.lines(c, x, y, SW, SH, cfg.etLineAmount, t);
		c.disableScissor();

		int cnt = ElytraTrail.NAMES.length, tw = (SW - (cnt - 1) * 6) / cnt, ty = y + SH + 8;
		for (int i = 0; i < cnt; i++) {
			final int f = i;
			int bx = x + i * (tw + 6);
			tile(c, bx, ty, tw, 72, ElytraTrail.NAMES[i], cfg.etStyle == i, () -> cfg.etStyle = f);
			c.enableScissor(bx + 2, ty + 3, bx + tw - 2, ty + 58);
			HitFx.Draw m = ElytraTrail.menu(i);
			float[][] p = new float[15][];
			double run = t * 14;
			int id = (int) Math.floor(run);
			for (int k = 0; k < p.length; k++) {
				float a = k == 0 ? 0 : (k - 1 + (float) (run - id)) / (p.length - 1);
				p[k] = new float[]{0.85f - 1.9f * a, 0.55f - 1.1f * a + 0.16f * (float) Math.sin(t * 2.2 - a * 5), 0, a, (id - k) % 4000 + 4000};
			}
			ElytraTrail.paint(m, i, p, 0, (float) t, 0.8f, true, true);
			m.menu(c, bx + tw / 2f, ty + 31, 24, 0);
			c.disableScissor();
		}

		int rx = x + SW + 14, rw = pw - 28 - SW - 14;
		slider(c, "etl", rx, y, rw, "Länge", 0.4f, 3f, cfg.etLen, v -> cfg.etLen = v, v -> String.format(java.util.Locale.GERMANY, "%.1f s", v));
		slider(c, "etw", rx, y + 27, rw, "Breite", 0.4f, 2.5f, cfg.etWidth, v -> cfg.etWidth = v, BaseScreen::pct);
		slider(c, "eta", rx, y + 54, rw, "Deckkraft", 0.1f, 1f, cfg.etAlpha, v -> cfg.etAlpha = v, BaseScreen::pct);
		ownColor(c, rx, y + 82, rw, cfg.etColor, v -> cfg.etColor = v);
		toggle(c, rx, y + 156, rw, 19, "Tempo-Linien am Rand", cfg.etLines, () -> cfg.etLines = !cfg.etLines);
		slider(c, "etp", rx, y + 184, rw, "Stärke der Linien", 0.1f, 1f, cfg.etLineAmount, v -> cfg.etLineAmount = v, BaseScreen::pct);
		toggle(c, rx, y + 212, rw, 19, "Auch bei anderen Spielern", cfg.etOthers, () -> cfg.etOthers = !cfg.etOthers);
		int ly = y + 240;
		for (var line : textRenderer.wrapLines(tx(net.henrysmod.Lang.t("Die eigene Spur siehst du in F5, die Tempo-Linien in der Ich-Ansicht.")), rw - 4)) {
			c.drawTextWithShadow(textRenderer, line, rx + 2, ly, 0xFF9C9CB0);
			ly += 10;
		}
	}

	private static float fx(double t) {
		return (float) Math.sin(t * 0.7) * 16;
	}

	private static float fy(double t) {
		return (float) Math.sin(t * 1.1) * 5;
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		double t = time();
		int x = px + 14, y = py + 44;
		float cx = x + SW / 2f + fx(t), cy = y + SH * 0.52f - 30 + fy(t);
		figure(c, real(Math.max(x, Math.round(cx) - 90)), real(Math.max(y, Math.round(cy) - 70)), real(Math.min(x + SW, Math.round(cx) + 90)), real(Math.round(cy) + 70), 40 * s, 180, 42, 0.45f, st -> {
			st.shadowPieces.clear();
			st.isGliding = true;
			st.glidingTicks = 40;
			st.pitch = 0;
			st.applyFlyingRotation = false;
			st.limbSwingAmplitude = 0;
			st.leftWingPitch = 0.35f;
			st.leftWingYaw = 0f;
			st.leftWingRoll = (float) (-Math.PI / 2 + 0.06 * Math.sin(t * 2));
			st.equippedChestStack = new ItemStack(Items.ELYTRA);
		});
	}
}
