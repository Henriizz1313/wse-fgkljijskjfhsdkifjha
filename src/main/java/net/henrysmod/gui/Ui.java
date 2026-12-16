package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.SoundMixer;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

public final class Ui {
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
		for (int dy = 0; dy < h; dy++) {
			int d = dy < r ? r - dy : (dy >= h - r ? dy - (h - r - 1) : 0);
			int inset = 0;
			if (d > 0) inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - (d - 0.5) * (d - 0.5))));
			c.fill(x + inset, y + dy, x + w - inset, y + dy + 1, col);
		}
	}

	public static void outline(DrawContext c, int x, int y, int w, int h, int col) {
		c.fill(x, y, x + w, y + 1, col);
		c.fill(x, y + h - 1, x + w, y + h, col);
		c.fill(x, y, x + 1, y + h, col);
		c.fill(x + w - 1, y, x + w, y + h, col);
	}

	/** Hervorgehobener Rand beim Überfahren mit der Maus (zweilagiger Glow). */
	public static void glow(DrawContext c, int x, int y, int w, int h, int accent) {
		outline(c, x - 2, y - 2, w + 4, h + 4, alpha(accent, 0x44));
		outline(c, x - 1, y - 1, w + 2, h + 2, alpha(accent, 0xFF));
	}

	/** Schloss mit einstellbarer Größe (Mitte oben rechts verankert). */
	public static void lockScaled(DrawContext c, int x, int y, float scale) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + 9, y);
		c.getMatrices().scale(scale, scale);
		lock(c, -9, 0);
		c.getMatrices().popMatrix();
	}

	/** Schloss (9x12 Pixel): rotes Gehäuse mit Glanz, silberner Bügel. */
	public static void lock(DrawContext c, int x, int y) {
		int light = 0xFFEEF1F6, mid = 0xFFB9C0CB, dark = 0xFF7B8390;
		int outline = 0xFF3A0707, hi = 0xFFFF6B6B, main = 0xFFE02B2B, shade = 0xFF9E1515, key = 0xFF2A0505;
		// Bügel
		c.fill(x + 2, y, x + 7, y + 1, light);
		c.fill(x + 1, y + 1, x + 3, y + 6, mid);
		c.fill(x + 6, y + 1, x + 8, y + 6, mid);
		c.fill(x + 1, y + 1, x + 2, y + 6, light);
		c.fill(x + 7, y + 1, x + 8, y + 6, dark);
		// Gehäuse
		c.fill(x, y + 5, x + 9, y + 12, outline);
		c.fill(x + 1, y + 6, x + 8, y + 11, main);
		c.fill(x + 1, y + 6, x + 8, y + 7, hi);
		c.fill(x + 1, y + 7, x + 2, y + 10, hi);
		c.fill(x + 1, y + 10, x + 8, y + 11, shade);
		c.fill(x + 7, y + 7, x + 8, y + 10, shade);
		// Schlüsselloch
		c.fill(x + 3, y + 7, x + 6, y + 9, key);
		c.fill(x + 4, y + 9, x + 5, y + 11, key);
		c.fill(x + 4, y + 7, x + 5, y + 8, 0xFF5A1010);
	}

	/** Geschenk (16x16 Pixel): rotes Paket, goldene Schleife und Band, mit Licht und Schatten. */
	public static void gift(DrawContext c, int x, int y) {
		int outline = 0xFF4A0F14, red = 0xFFE0313B, redHi = 0xFFFF6670, redSh = 0xFFA81F28, lid = 0xFFEA3E49;
		int gold = 0xFFFFD54A, goldHi = 0xFFFFF2A8, goldSh = 0xFFD6A21A, goldOut = 0xFF8A5E0A;
		c.fill(x + 1, y + 15, x + 15, y + 16, 0x55000000);
		// Körper
		c.fill(x + 1, y + 7, x + 15, y + 15, outline);
		c.fill(x + 2, y + 8, x + 14, y + 14, red);
		c.fill(x + 2, y + 8, x + 4, y + 14, redHi);
		c.fill(x + 11, y + 8, x + 14, y + 14, redSh);
		c.fill(x + 2, y + 13, x + 14, y + 14, redSh);
		// Deckel
		c.fill(x, y + 4, x + 16, y + 8, outline);
		c.fill(x + 1, y + 5, x + 15, y + 7, lid);
		c.fill(x + 1, y + 5, x + 15, y + 6, redHi);
		c.fill(x + 1, y + 6, x + 15, y + 7, redSh);
		// Band
		c.fill(x + 6, y + 4, x + 10, y + 15, goldOut);
		c.fill(x + 7, y + 4, x + 9, y + 15, gold);
		c.fill(x + 7, y + 4, x + 8, y + 15, goldHi);
		c.fill(x + 8, y + 8, x + 9, y + 15, goldSh);
		// Schleife
		c.fill(x + 2, y + 1, x + 8, y + 5, goldOut);
		c.fill(x + 8, y + 1, x + 14, y + 5, goldOut);
		c.fill(x + 3, y + 2, x + 7, y + 4, gold);
		c.fill(x + 9, y + 2, x + 13, y + 4, gold);
		c.fill(x + 3, y + 2, x + 7, y + 3, goldHi);
		c.fill(x + 9, y + 2, x + 13, y + 3, goldHi);
		c.fill(x + 4, y + 3, x + 6, y + 4, 0xFF6B1A20);
		c.fill(x + 10, y + 3, x + 12, y + 4, 0xFF6B1A20);
		c.fill(x + 7, y + 2, x + 9, y + 6, goldSh);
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
		if (!fx.isEmpty()) {
			int n = mini ? 16 : 56;
			for (int i = 0; i < n; i++) {
				float fx0 = hash(i * 31 + 7);
				double sp = 0.00003 + hash(i * 17 + 3) * 0.00005;
				double ph = (t * sp + hash(i * 5 + 11)) % 1.0;
				int px, py, size = (i % 4 == 0) ? 2 : 1;
				int col = 0xDDFFFFFF;
				switch (fx) {
					case "snow" -> {
						py = y + (int) (ph * h);
						px = x + 2 + (int) (fx0 * (w - 4) + Math.sin(t / 800.0 + i) * 3);
					}
					case "embers" -> {
						py = y + h - (int) (ph * h);
						px = x + 2 + (int) (fx0 * (w - 4) + Math.sin(t / 500.0 + i) * 4);
						col = alpha(i % 2 == 0 ? th.accent() : th.accent2(), (int) (255 * (1 - ph)));
					}
					case "bubbles" -> {
						py = y + h - (int) (ph * h);
						px = x + 2 + (int) (fx0 * (w - 4) + Math.sin(t / 700.0 + i) * 3);
						col = alpha(th.accent2(), 0xAA);
						size = 3;
					}
					case "end" -> {
						py = y + (int) (hash(i * 3 + 1) * h + Math.sin(t / 900.0 + i) * 5);
						px = x + (int) (fx0 * w + Math.cos(t / 1100.0 + i) * 5);
						col = alpha(i % 2 == 0 ? th.accent() : th.accent2(), (int) (120 + 120 * Math.sin(t / 600.0 + i)));
					}
					default -> { // stars
						py = y + 2 + (int) (hash(i * 3 + 1) * (h - 4));
						px = x + 2 + (int) (fx0 * (w - 4));
						col = alpha(i % 5 == 0 ? th.accent2() : 0xFFFFFF, (int) (130 + 125 * Math.sin(t / 500.0 + i * 1.7)));
					}
				}
				px = Math.max(x, Math.min(x + w - size, px));
				py = Math.max(y, Math.min(y + h - size, py));
				if (fx.equals("bubbles")) {
					outline(c, px, py, size, size, col);
				} else c.fill(px, py, px + size, py + size, col);
			}
			if (fx.equals("stars")) {
				rr(c, x + w / 5, y + h / 3, w / 2, h / 4, alpha(th.accent(), 0x14));
				rr(c, x + w / 2, y + h / 2, w / 3, h / 4, alpha(th.accent2(), 0x14));
			}
			if (fx.equals("embers")) {
				for (int k = 0; k < 6; k++) c.fill(x + 2, y + h - 2 - k * 2, x + w - 2, y + h - k * 2, alpha(th.accent(), 0x12 + 0x0E * (6 - k)));
			}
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
