package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.SoundMixer;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

public final class Ui {
	private static net.minecraft.util.Identifier gui(String n) {
		return net.minecraft.util.Identifier.of("henrysmod", "textures/gui/" + n + ".png");
	}

	public static final net.minecraft.util.Identifier CIRCLE = gui("circle"), GLOW = gui("glow"), HEART = gui("heart");
	public static final net.minecraft.util.Identifier SHADOW = gui("shadow"), RAYS = gui("rays"), BEAM = gui("beam"), HALO = gui("halo"), GEAR = gui("gear");

	/** Ganze Textur (tw x th) weich skaliert in ein Rechteck zeichnen, mit Farbe/Transparenz. */
	public static void tex(DrawContext c, net.minecraft.util.Identifier id, int x, int y, int w, int h, int tw, int th, int color) {
		c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, tw, th, tw, th, color);
	}

	/** Weicher, runder Leuchtpunkt. */
	public static void glowDot(DrawContext c, int cx, int cy, int size, int color) {
		if (size < 1) return;
		tex(c, GLOW, cx - size / 2, cy - size / 2, size, size, 64, 64, color);
	}

	/** Glatter, kantengeglätteter Kreis. */
	public static void dot(DrawContext c, int cx, int cy, int size, int color) {
		if (size < 1) return;
		tex(c, CIRCLE, cx - size / 2, cy - size / 2, size, size, 128, 128, color);
	}
	/** Cremiger Klick-Sound (oder der im Sound Mixer gewählte). */
	public static void click() {
		SoundMixer.menuClick();
	}

	public static int alpha(int color, int a) {
		return (Math.max(0, Math.min(255, a)) << 24) | (color & 0xFFFFFF);
	}

	public static int lerp(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | (r << 16) | (g << 8) | bl;
	}

	/** Abgerundetes Rechteck mit kleinem Radius. */
	public static void rr(DrawContext c, int x, int y, int w, int h, int col) {
		Config cfg = Config.get();
		rrad(c, x, y, w, h, Math.max(5f, Config.on("rounded") ? cfg.roundRadius : 0f), col);
	}

	/** Abgerundetes Rechteck mit beliebigem Radius. */
	public static void rrad(DrawContext c, int x, int y, int w, int h, float radius, int col) {
		int r = Math.max(0, Math.min((int) radius, Math.min(w, h) / 2));
		if (r == 0) {
			c.fill(x, y, x + w, y + h, col);
			return;
		}
		c.fill(x + r, y, x + w - r, y + h, col);
		c.fill(x, y + r, x + r, y + h - r, col);
		c.fill(x + w - r, y + r, x + w, y + h - r, col);
		var p = net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED;
		c.drawTexture(p, CIRCLE, x, y, 0f, 0f, r, r, 64, 64, 128, 128, col);
		c.drawTexture(p, CIRCLE, x + w - r, y, 64f, 0f, r, r, 64, 64, 128, 128, col);
		c.drawTexture(p, CIRCLE, x, y + h - r, 0f, 64f, r, r, 64, 64, 128, 128, col);
		c.drawTexture(p, CIRCLE, x + w - r, y + h - r, 64f, 64f, r, r, 64, 64, 128, 128, col);
	}

	/** Farbe mischen, auch die Deckkraft. */
	public static int lerpA(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int al = Math.round((a >>> 24) * (1 - t) + (b >>> 24) * t);
		return (al << 24) | (lerp(a, b, t) & 0xFFFFFF);
	}

	/** Abgerundetes Rechteck mit echtem Farbverlauf von oben nach unten (auch in den Ecken). */
	public static void rgrad(DrawContext c, int x, int y, int w, int h, float radius, int top, int bottom) {
		int r = Math.max(0, Math.min((int) radius, Math.min(w, h) / 2));
		if (r == 0) {
			c.fillGradient(x, y, x + w, y + h, top, bottom);
			return;
		}
		int a = lerpA(top, bottom, r / (float) h), b = lerpA(top, bottom, (h - r) / (float) h);
		c.fillGradient(x + r, y, x + w - r, y + r, top, a);
		if (h - 2 * r > 0) c.fillGradient(x, y + r, x + w, y + h - r, a, b);
		c.fillGradient(x + r, y + h - r, x + w - r, y + h, b, bottom);
		var p = net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED;
		for (int i = 0; i < r; i++) {
			int v0 = Math.round(i * 64f / r), v1 = Math.round((i + 1) * 64f / r), vh = Math.max(1, v1 - v0);
			int ct = lerpA(top, bottom, (i + 0.5f) / h), cb = lerpA(top, bottom, (h - r + i + 0.5f) / h);
			c.drawTexture(p, CIRCLE, x, y + i, 0f, v0, r, 1, 64, vh, 128, 128, ct);
			c.drawTexture(p, CIRCLE, x + w - r, y + i, 64f, v0, r, 1, 64, vh, 128, 128, ct);
			c.drawTexture(p, CIRCLE, x, y + h - r + i, 0f, 64f + v0, r, 1, 64, vh, 128, 128, cb);
			c.drawTexture(p, CIRCLE, x + w - r, y + h - r + i, 64f, 64f + v0, r, 1, 64, vh, 128, 128, cb);
		}
	}

	/** Weicher Schatten oder farbiger Schein rund um ein Rechteck; size = Breite des Auslaufs. */
	public static void shadow(DrawContext c, int x, int y, int w, int h, int size, int col) {
		var p = net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED;
		int m = Math.min(size, Math.min(w, h) / 2);
		int[] xs = {x - size, x + m, x + w - m, x + w + size}, ys = {y - size, y + m, y + h - m, y + h + size}, t = {0, 60, 68, 128};
		for (int i = 0; i < 3; i++)
			for (int j = 0; j < 3; j++) {
				int cw = xs[i + 1] - xs[i], ch = ys[j + 1] - ys[j];
				if (cw > 0 && ch > 0) c.drawTexture(p, SHADOW, xs[i], ys[j], t[i], t[j], cw, ch, t[i + 1] - t[i], t[j + 1] - t[j], 128, 128, col);
			}
	}

	/** Dünne Linie, die an beiden Enden ausläuft und von Farbe a nach b wechselt. */
	public static void hline(DrawContext c, int x, int y, int w, int a, int b, int alpha) {
		int n = Math.max(8, Math.min(48, w / 5));
		for (int i = 0; i < n; i++) {
			int x0 = x + w * i / n, x1 = x + w * (i + 1) / n;
			float t = (i + 0.5f) / n, k = (float) Math.sin(t * Math.PI);
			c.fill(x0, y, x1, y + 1, alpha(lerp(a, b, t), Math.round(alpha * k)));
		}
	}

	/** Karte: Verlauf, feiner heller Rand, weicher Schatten. Grundbaustein aller Menüs. */
	public static void card(DrawContext c, int x, int y, int w, int h, float r, float hover) {
		int a = accent();
		shadow(c, x, y + 1, w, h, 7, alpha(lerp(0xFF000000, a, hover * 0.8f), Math.round(0x50 + hover * 0x40)));
		rgrad(c, x - 1, y - 1, w + 2, h + 2, r + 1, lerpA(0x38FFFFFF, alpha(a, 0xF0), hover), lerpA(0x12FFFFFF, alpha(a, 0x70), hover));
		rgrad(c, x, y, w, h, r, lerpA(0xF2232331, lerp(0xFF2B2B3D, a, 0.22f), hover), lerpA(0xF214141C, lerp(0xFF181824, a, 0.08f), hover));
	}

	/** An/Aus-Schalter, k = 0 (aus) bis 1 (an). */
	public static void sw(DrawContext c, int x, int y, int w, int h, float k) {
		int a = accent();
		if (k > 0.05f) shadow(c, x + 1, y + 1, w - 2, h - 2, 5, alpha(a, Math.round(0x70 * k)));
		rgrad(c, x, y, w, h, h / 2f, lerp(0xFF2A2A36, a, k), lerp(0xFF3A3A48, lerp(a, 0xFFFFFFFF, 0.25f), k));
		int d = h - 2, cx = x + h / 2 + Math.round(k * (w - h));
		glowDot(c, cx, y + h / 2 + 1, d + 6, 0x60000000);
		dot(c, cx, y + h / 2, d, 0xFFFFFFFF);
	}

	public static void outline(DrawContext c, int x, int y, int w, int h, int col) {
		c.fill(x, y, x + w, y + 1, col);
		c.fill(x, y + h - 1, x + w, y + h, col);
		c.fill(x, y, x + 1, y + h, col);
		c.fill(x + w - 1, y, x + w, y + h, col);
	}

	/** Hervorgehobener Rand beim Überfahren mit der Maus (zweilagiger Glow). */
	public static void glow(DrawContext c, int x, int y, int w, int h, int accent) {
		shadow(c, x, y, w, h, 5, alpha(accent, 0x38));
		softOutline(c, x - 1, y - 1, w + 2, h + 2, alpha(accent, 0xFF));
	}

	/** Rand mit abgerundeten Ecken. */
	public static void softOutline(DrawContext c, int x, int y, int w, int h, int col) {
		int k = Math.min(3, Math.min(w, h) / 3);
		c.fill(x + k, y, x + w - k, y + 1, col);
		c.fill(x + k, y + h - 1, x + w - k, y + h, col);
		c.fill(x, y + k, x + 1, y + h - k, col);
		c.fill(x + w - 1, y + k, x + w, y + h - k, col);
		for (int i = 1; i < k; i++) {
			int j = k - i;
			c.fill(x + i, y + j, x + i + 1, y + j + 1, col);
			c.fill(x + w - 1 - i, y + j, x + w - i, y + j + 1, col);
			c.fill(x + i, y + h - 1 - j, x + i + 1, y + h - j, col);
			c.fill(x + w - 1 - i, y + h - 1 - j, x + w - i, y + h - j, col);
		}
	}

	/** Schloss mit einstellbarer Größe (Mitte oben rechts verankert). */
	public static void lockScaled(DrawContext c, int x, int y, float scale) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + 9, y);
		c.getMatrices().scale(scale, scale);
		lock(c, -9, 0);
		c.getMatrices().popMatrix();
	}

	/** Schloss (9x12): rot mit Glanz und silbernem Bügel (Pixel-Art wie vor dem Glatt-Update). */
	public static void lock(DrawContext c, int x, int y) {
		int hi = -1117706, mid = -4603701, dark = -8682608, edge = -12974329;
		int light = -38037, red = -2086101, shade = -6417131, hole = -14023419;
		c.fill(x + 2, y, x + 7, y + 1, hi);
		c.fill(x + 1, y + 1, x + 3, y + 6, mid);
		c.fill(x + 6, y + 1, x + 8, y + 6, mid);
		c.fill(x + 1, y + 1, x + 2, y + 6, hi);
		c.fill(x + 7, y + 1, x + 8, y + 6, dark);
		c.fill(x, y + 5, x + 9, y + 12, edge);
		c.fill(x + 1, y + 6, x + 8, y + 11, red);
		c.fill(x + 1, y + 6, x + 8, y + 7, light);
		c.fill(x + 1, y + 7, x + 2, y + 10, light);
		c.fill(x + 1, y + 10, x + 8, y + 11, shade);
		c.fill(x + 7, y + 7, x + 8, y + 10, shade);
		c.fill(x + 3, y + 7, x + 6, y + 9, hole);
		c.fill(x + 4, y + 9, x + 5, y + 11, hole);
		c.fill(x + 4, y + 7, x + 5, y + 8, -10874864);
	}

	/** Geschenk (16x16): rote Box mit goldener Schleife (Pixel-Art wie vor dem Glatt-Update). */
	public static void gift(DrawContext c, int x, int y) {
		int edge = -11923692, box = -2084549, boxLight = -39312, boxDark = -5759192, lid = -1425847;
		int gold = -10934, goldLight = -3416, goldDark = -2711014, ribbonEdge = -7709174;
		c.fill(x + 1, y + 15, x + 15, y + 16, 1426063360);
		c.fill(x + 1, y + 7, x + 15, y + 15, edge);
		c.fill(x + 2, y + 8, x + 14, y + 14, box);
		c.fill(x + 2, y + 8, x + 4, y + 14, boxLight);
		c.fill(x + 11, y + 8, x + 14, y + 14, boxDark);
		c.fill(x + 2, y + 13, x + 14, y + 14, boxDark);
		c.fill(x, y + 4, x + 16, y + 8, edge);
		c.fill(x + 1, y + 5, x + 15, y + 7, lid);
		c.fill(x + 1, y + 5, x + 15, y + 6, boxLight);
		c.fill(x + 1, y + 6, x + 15, y + 7, boxDark);
		c.fill(x + 6, y + 4, x + 10, y + 15, ribbonEdge);
		c.fill(x + 7, y + 4, x + 9, y + 15, gold);
		c.fill(x + 7, y + 4, x + 8, y + 15, goldLight);
		c.fill(x + 8, y + 8, x + 9, y + 15, goldDark);
		c.fill(x + 2, y + 1, x + 8, y + 5, ribbonEdge);
		c.fill(x + 8, y + 1, x + 14, y + 5, ribbonEdge);
		c.fill(x + 3, y + 2, x + 7, y + 4, gold);
		c.fill(x + 9, y + 2, x + 13, y + 4, gold);
		c.fill(x + 3, y + 2, x + 7, y + 3, goldLight);
		c.fill(x + 9, y + 2, x + 13, y + 3, goldLight);
		c.fill(x + 4, y + 3, x + 6, y + 4, -9758176);
		c.fill(x + 10, y + 3, x + 12, y + 4, -9758176);
		c.fill(x + 7, y + 2, x + 9, y + 6, goldDark);
		c.fill(x + 7, y + 2, x + 8, y + 5, gold);
	}

	private static float hash(int n) {
		n = (n << 13) ^ n;
		return (((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff)) / 2147483647f;
	}

	/** Zeichnet Design-Dekoration (Schnee, Eiszapfen, Lichter, Sterne, ...) in ein Rechteck. */
	public static void decorate(DrawContext c, int x, int y, int w, int h, Themes.Theme th, boolean mini) {
		long t = Util.getMeasuringTimeMs();
		String fx = th.fx();
		// Teilchen: im großen Menü übernimmt das der Vollbild-Effekt (BaseScreen), sonst hier im Rechteck
		if (mini || !Config.get().themeFx) {
			c.enableScissor(x, y, x + w, y + h);
			ThemeFx.draw(c, x, y, w, h, th, mini ? 0.6f : 1f, false, 1f);
			c.disableScissor();
		}
		if (fx.equals("snow")) {
			for (int bx = 0; bx < w; bx += 4) {
				int hh = mini ? 1 + (int) (hash(bx * 3 + 5) * 2) : 2 + (int) (hash(bx * 3 + 5) * 3);
				c.fill(x + bx, y - 1, Math.min(x + bx + 4, x + w), y + hh, 0xFFFFFFFF);
			}
		}
		if (th.icicles()) {
			int step = mini ? 13 : 20;
			for (int ix = 8; ix < w - 8; ix += step) {
				int len = (mini ? 4 : 7) + (int) (hash(ix * 7) * (mini ? 4 : 10));
				int wd = mini ? 3 : 5;
				for (int k = 0; k < len; k++) {
					int cw = Math.max(1, wd * (len - k) / len);
					int x0 = x + ix + (wd - cw) / 2;
					c.fill(x0, y + 2 + k, x0 + cw, y + 3 + k, k < len / 2 ? 0xFFEAF8FF : 0xFFA8DFFF);
				}
			}
		}
		if (th.lights()) {
			int[] cols = {0xFFFF4040, 0xFF40D060, 0xFFFFD040, 0xFF40A0FF};
			int step = mini ? 14 : 18;
			for (int lx = 14; lx < w - 8; lx += step) {
				int idx = lx / step;
				int drop = 3 + (idx % 2) * 2;
				boolean on = ((t / 500) + idx) % 2 == 0;
				int col = on ? cols[idx % 4] : lerp(cols[idx % 4], 0xFF101010, 0.65f);
				c.fill(x + lx + 1, y, x + lx + 2, y + drop, 0xFF222222);
				c.fill(x + lx, y + drop, x + lx + 3, y + drop + 4, col);
			}
		}
	}

	public static int accent() {
		return Config.get().accent();
	}
}
