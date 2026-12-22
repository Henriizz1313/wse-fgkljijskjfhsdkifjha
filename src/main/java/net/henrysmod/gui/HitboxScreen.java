package net.henrysmod.gui;

import net.henrysmod.Hitbox;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Hitbox-Farbe: Form, Farbe und Linien, live an deiner Figur. */
public class HitboxScreen extends StudioScreen {
	private static final int SW = 300, SH = 216;

	public HitboxScreen(Screen parent) {
		super("Hitbox-Farbe", parent);
		pw = 620;
		ph = 356;
	}

	/** Die Vorschau wechselt alle zwei Sekunden zwischen „normal“ und „angezielt“. */
	private boolean aimed() {
		return cfg.hbTarget && time() % 4 > 2.4;
	}

	/** Zeichnet Linien in einer schrägen Ansicht; half 1 = hinter der Figur, 2 = davor, 0 = alles. */
	private static final class Pen {
		final Quads q;
		final float cx, feet, u, co, si;
		final int half;

		Pen(DrawContext c, float cx, float feet, float u, float yaw, int half) {
			q = new Quads(c, Ui.CIRCLE);
			this.cx = cx;
			this.feet = feet;
			this.u = u;
			this.half = half;
			co = (float) Math.cos(yaw);
			si = (float) Math.sin(yaw);
		}

		float[] at(double x, double y, double z) {
			double d = x * si - z * co;
			return new float[]{cx + (float) (x * co + z * si) * u, feet - (float) (y * 0.985 + d * 0.16) * u, (float) d};
		}

		boolean skip(double d) {
			return half == 1 && d < 0 || half == 2 && d >= 0;
		}

		void line(double x0, double y0, double z0, double x1, double y1, double z1, float w, int col) {
			float[] a = at(x0, y0, z0), b = at(x1, y1, z1);
			if (skip((a[2] + b[2]) / 2)) return;
			float dx = b[0] - a[0], dy = b[1] - a[1], l = Math.max(0.01f, (float) Math.sqrt(dx * dx + dy * dy)), nx = -dy / l * w / 2, ny = dx / l * w / 2, ex = dx / l * w / 2, ey = dy / l * w / 2;
			q.free(a[0] - ex + nx, a[1] - ey + ny, .5f, .5f, col, b[0] + ex + nx, b[1] + ey + ny, .5f, .5f, col, b[0] + ex - nx, b[1] + ey - ny, .5f, .5f, col, a[0] - ex - nx, a[1] - ey - ny, .5f, .5f, col);
		}

		void face(double[]... p) {
			float[][] s = new float[4][];
			float d = 0;
			for (int i = 0; i < 4; i++) {
				s[i] = at(p[i][0], p[i][1], p[i][2]);
				d += s[i][2] / 4;
			}
			if (skip(d)) return;
			q.free(s[0][0], s[0][1], .5f, .5f, fill, s[1][0], s[1][1], .5f, .5f, fill, s[2][0], s[2][1], .5f, .5f, fill, s[3][0], s[3][1], .5f, .5f, fill);
		}

		int fill;
	}

	private void box(DrawContext c, int form, float cx, float feet, float u, float yaw, int half, int col, float w, boolean extras) {
		Pen p = new Pen(c, cx, feet, u, yaw, half);
		double r = 0.3, h = 1.8;
		p.fill = Math.round(255 * cfg.hbFill) << 24 | col & 0xFFFFFF;
		if (form == 3) {
			double R = r * 2 * 0.72;
			int n = 32;
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n, b = Math.PI * 2 * (i + 1) / n;
				p.line(Math.cos(a) * R, 0.02, Math.sin(a) * R, Math.cos(b) * R, 0.02, Math.sin(b) * R, w, col);
				p.line(Math.cos(a) * R * 0.72, 0.02, Math.sin(a) * R * 0.72, Math.cos(b) * R * 0.72, 0.02, Math.sin(b) * R * 0.72, w * 0.6f, p.fill);
			}
			for (int i = 0; i < 4; i++) {
				double a = time() / 4 * Math.PI * 2 + i * Math.PI / 2;
				p.line(Math.cos(a) * R, 0.02, Math.sin(a) * R, Math.cos(a) * R * 1.28, 0.02, Math.sin(a) * R * 1.28, w, col);
			}
		} else if (form == 1) {
			double l = 0.2;
			for (int i = 0; i < 8; i++) {
				double x = (i & 1) == 0 ? -r : r, y = (i & 2) == 0 ? 0 : h, z = (i & 4) == 0 ? -r : r;
				p.line(x, y, z, x + ((i & 1) == 0 ? l : -l), y, z, w, col);
				p.line(x, y, z, x, y + ((i & 2) == 0 ? l : -l), z, w, col);
				p.line(x, y, z, x, y, z + ((i & 4) == 0 ? l : -l), w, col);
			}
		} else {
			if (form == 2) {
				for (int s = -1; s <= 1; s += 2) {
					p.face(new double[]{-r, 0, s * r}, new double[]{r, 0, s * r}, new double[]{r, h, s * r}, new double[]{-r, h, s * r});
					p.face(new double[]{s * r, 0, -r}, new double[]{s * r, 0, r}, new double[]{s * r, h, r}, new double[]{s * r, h, -r});
				}
			}
			for (int a = 0; a < 2; a++) for (int s = -1; s <= 1; s += 2) {
				double y = a * h;
				p.line(-r, y, s * r, r, y, s * r, w, col);
				p.line(s * r, y, -r, s * r, y, r, w, col);
				p.line(s * r, 0, a == 0 ? -r : r, s * r, h, a == 0 ? -r : r, w, col);
			}
		}
		if (extras && cfg.hbEye) for (int s = -1; s <= 1; s += 2) {
			int e = Ui.lerp(col, 0xFFFFFFFF, 0.5f) | 0xFF000000;
			p.line(-r, 1.62, s * r, r, 1.62, s * r, w * 0.7f, e);
			p.line(s * r, 1.62, -r, s * r, 1.62, r, w * 0.7f, e);
		}
		if (extras && cfg.hbLook) p.line(0, 1.62, 0, -Math.sin(yaw + 0.15) * -0.9, 1.62, Math.cos(yaw + 0.15) * 0.9, w * 0.7f, Ui.lerp(col, 0xFFFFFFFF, 0.3f) | 0xFF000000);
		p.q.draw();
	}

	private static float yaw() {
		return 0.55f + 0.35f * (float) Math.sin(time() * 0.5);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Hitbox-Farbe");
		int x = px + 14, y = py + 44;
		stage(c, x, y, SW, SH, "Sonnenuntergang am Meer", 0x38000010);
		Ui.glowDot(c, x + SW / 2, y + SH - 22, 150, 0x80000000);
		box(c, cfg.hbForm, x + SW / 2f, y + SH - 22, 98, yaw(), 1, Hitbox.color(aimed()), cfg.hbWidth * 0.75f, true);
		c.disableScissor();
		int n = Hitbox.FORMS.length, tw = (SW - (n - 1) * 6) / n, ty = y + SH + 8;
		for (int i = 0; i < n; i++) {
			final int f = i;
			int bx = x + i * (tw + 6);
			tile(c, bx, ty, tw, 76, Hitbox.FORMS[i], cfg.hbForm == i, () -> cfg.hbForm = f);
			box(c, i, bx + tw / 2f, ty + (i == 3 ? 38 : 57), i == 3 ? 44 : 27, 0.6f, 0, Hitbox.color(false), 1.6f, false);
		}
		int rx = x + SW + 16, rw = pw - 28 - SW - 16, half = (rw - 12) / 2;
		text(c, "Farbe", rx, y, 0xFFDDDDEE);
		colorPick(c, rx, y + 12, half, cfg.hbColor, v -> cfg.hbColor = v & 0xFFFFFF);
		text(c, "Wenn du drauf zielst", rx + half + 12, y, 0xFFDDDDEE);
		colorPick(c, rx + half + 12, y + 12, half, cfg.hbTargetColor, v -> cfg.hbTargetColor = v & 0xFFFFFF);
		int y2 = y + 66;
		slider(c, "hbw", rx, y2, half, "Linienbreite", 1f, 8f, cfg.hbWidth, v -> cfg.hbWidth = Math.round(v * 2) / 2f, v -> String.format(java.util.Locale.GERMANY, "%.1f", v));
		slider(c, "hbf", rx + half + 12, y2, half, "Füllung", 0.05f, 0.8f, cfg.hbFill, v -> cfg.hbFill = v, BaseScreen::pct);
		int y3 = y2 + 30;
		toggle(c, rx, y3, rw, 20, "Immer zeigen (ohne F3 + B)", cfg.hbShow, () -> cfg.hbShow = !cfg.hbShow);
		toggle(c, rx, y3 + 25, half, 20, "Beim Zielen färben", cfg.hbTarget, () -> cfg.hbTarget = !cfg.hbTarget);
		toggle(c, rx + half + 12, y3 + 25, half, 20, "Regenbogen", cfg.hbRainbow, () -> cfg.hbRainbow = !cfg.hbRainbow);
		toggle(c, rx, y3 + 50, half, 20, "Nur Spieler", cfg.hbPlayers, () -> cfg.hbPlayers = !cfg.hbPlayers);
		toggle(c, rx + half + 12, y3 + 50, half, 20, "Augenhöhe", cfg.hbEye, () -> cfg.hbEye = !cfg.hbEye);
		toggle(c, rx, y3 + 75, half, 20, "Blickrichtung", cfg.hbLook, () -> cfg.hbLook = !cfg.hbLook);
		int ly = y3 + 106;
		for (String s : new String[]{"Es sind dieselben Hitboxen wie bei F3 + B, nur schöner.", "Unsichtbare Spieler und Spieler hinter Wänden werden nicht gezeigt."})
			for (var line : textRenderer.wrapLines(tx(net.henrysmod.Lang.t(s)), rw - 4)) {
				c.drawTextWithShadow(textRenderer, line, rx + 2, ly, 0xFF9C9CB0);
				ly += 10;
			}
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		int x = px + 14, y = py + 44;
		float feet = y + SH - 22, u = 98;
		// Füße der Figur genau auf den Boden der Box: Bildmitte liegt focus Blöcke über den Füßen
		float mid = y + SH / 2f, focus = (feet - mid) / (u * 0.985f);
		figure(c, real(x + 20), real(y), real(x + SW - 20), real(y + SH), u * 0.94f * s, 12, 9, focus / 0.94f, st -> {
		});
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		c.enableScissor(x, y, x + SW, y + SH);
		box(c, cfg.hbForm, x + SW / 2f, feet, u, yaw(), 2, Hitbox.color(aimed()), cfg.hbWidth * 0.75f, true);
		c.disableScissor();
		c.getMatrices().popMatrix();
	}
}
