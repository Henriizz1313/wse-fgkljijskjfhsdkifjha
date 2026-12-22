package net.henrysmod.gui;

import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Die Szenen der Designs. Alles wird aus Zeit und Zufallszahl berechnet (kein Zustand); ferne Teilchen sind kleiner,
 * blasser und langsamer. Gleiche Texturen werden zu einem Element zusammengefasst, damit es keine FPS kostet.
 */
public final class ThemeFx {
	private static final Map<String, Identifier> IDS = new java.util.HashMap<>();

	private ThemeFx() {
	}

	private static float hash(int n) {
		n = (n << 13) ^ n;
		return (((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff)) / 2147483647f;
	}

	private static float sin(double v) {
		return (float) Math.sin(v);
	}

	private static float cl(float v) {
		return v < 0 ? 0 : Math.min(1, v);
	}

	/** Sammelt alles nach Textur. */
	private static final class Batch {
		final DrawContext c;
		final Map<String, Quads> q = new LinkedHashMap<>();
		final float alpha;

		Batch(DrawContext c, float alpha) {
			this.c = c;
			this.alpha = alpha;
		}

		int col(int rgb, float a) {
			return Math.round(cl(a * alpha) * 255) << 24 | rgb & 0xFFFFFF;
		}

		Quads of(String tex) {
			return q.computeIfAbsent(tex, k -> new Quads(c, k.isEmpty() ? Ui.CIRCLE : IDS.computeIfAbsent(k, n -> Identifier.of("henrysmod", "textures/fx/" + n + ".png"))));
		}

		/** Bild mit Mittelpunkt, Breite, Höhe und Drehung. */
		void put(String tex, float x, float y, float w, float h, float rot, int rgb, float a) {
			int k = col(rgb, a);
			if (k >>> 24 == 0) return;
			float cs = (float) Math.cos(rot) / 2, sn = (float) Math.sin(rot) / 2, ax = cs * w, ay = sn * w, bx = -sn * h, by = cs * h;
			of(tex).free(x - ax - bx, y - ay - by, 0, 0, k, x - ax + bx, y - ay + by, 0, 1, k, x + ax + bx, y + ay + by, 1, 1, k, x + ax - bx, y + ay - by, 1, 0, k);
		}

		void put(String tex, float x, float y, float s, int rgb, float a) {
			put(tex, x, y, s, s, 0, rgb, a);
		}

		/** Einfarbiges Viereck mit einer Farbe je Ecke. */
		void solid(float ax, float ay, int ac, float bx, float by, int bc, float cx, float cy, int cc, float dx, float dy, int dc) {
			of("").free(ax, ay, .5f, .5f, ac, bx, by, .5f, .5f, bc, cx, cy, .5f, .5f, cc, dx, dy, .5f, .5f, dc);
		}

		void grad(float x, float y, float w, float h, int top, int bottom) {
			of("").rect(x, y, w, h, .5f, .5f, .5f, .5f, top, bottom);
		}

		void line(float x0, float y0, float x1, float y1, float w, int c0, int c1) {
			float dx = x1 - x0, dy = y1 - y0, l = (float) Math.sqrt(dx * dx + dy * dy);
			if (l < 0.01f) return;
			float nx = -dy / l * w / 2, ny = dx / l * w / 2;
			solid(x0 - nx, y0 - ny, c0, x0 + nx, y0 + ny, c0, x1 + nx, y1 + ny, c1, x1 - nx, y1 - ny, c1);
		}

		void flush() {
			for (Quads k : q.values()) k.draw();
			q.clear();
		}
	}

	/** Fallende (oder steigende) Teilchen; mehrere Bilder und Farben wechseln sich ab. */
	private static void fall(Batch b, float x, float y, float w, float h, double t, int n, int seed, boolean front, boolean up, float speed, float wind, float s0, float s1, float spin, float flutter, float al, String[] tex, int... cols) {
		for (int i = 0; i < n; i++) {
			int k = i + seed;
			float depth = front ? 1.35f : 0.35f + 0.65f * hash(k * 7 + 1);
			double ph = (t * speed * (0.6 + 0.8 * hash(k * 3 + 2)) * (0.4 + depth) + hash(k * 5 + 3)) % 1.0;
			float f = (float) ph, m = s1 * 1.5f, px = hash(k * 11 + 4) * (w + 2 * m) + f * wind * w + sin(t * 0.9 + k) * 12 * depth;
			px = x - m + ((px % (w + 2 * m)) + w + 2 * m) % (w + 2 * m);
			float py = up ? y + h + m - f * (h + 2 * m) : y - m + f * (h + 2 * m), s = (s0 + (s1 - s0) * hash(k * 17)) * depth;
			float fl = flutter == 0 ? 1 : 0.25f + 0.75f * Math.abs(sin(t * flutter * (0.7 + hash(k * 13)) + k * 1.7)), fade = Math.min(1, Math.min(f, 1 - f) * 7);
			b.put(tex[k % tex.length], px, py, s * fl, s, sin(k) * 3 + (float) (t * spin * (hash(k) - 0.5) * 2) + wind * 0.5f, cols[k % cols.length], al * (0.35f + 0.6f * Math.min(1, depth)) * fade);
		}
	}

	private static void stars(Batch b, float x, float y, float w, float h, double t, int n, int c0, int c1) {
		for (int i = 0; i < n; i++) {
			float px = x + hash(i * 3 + 1) * w, py = y + hash(i * 5 + 2) * h, tw = 0.35f + 0.65f * Math.abs(sin(t * (0.5 + hash(i) * 1.4) + i * 1.7));
			if (i % 9 == 0) b.put("flare", px, py, 9 + 9 * tw, i % 2 == 0 ? c0 : c1, 0.85f * tw);
			else b.put("orb", px, py, 2.2f + 2.4f * hash(i * 9), i % 4 == 0 ? c1 : 0xFFFFFF, 0.75f * tw);
		}
	}

	private static void moon(Batch b, float cx, float cy, float r, int col, int glow, float a) {
		b.put("glow", cx, cy, r * 6.5f, glow, 0.42f * a);
		b.put("glow", cx, cy, r * 3.4f, glow, 0.5f * a);
		b.flush();
		b.put("", cx, cy, r * 2, col, a);
		b.flush();
		int dark = Ui.lerp(col | 0xFF000000, 0xFF000000, 0.35f);
		float[][] cr = {{-.35f, -.25f, .42f}, {.28f, .12f, .55f}, {-.12f, .45f, .30f}, {.35f, -.42f, .24f}, {-.55f, .22f, .20f}};
		for (float[] q : cr) b.put("glow", cx + q[0] * r, cy + q[1] * r, r * q[2] * 1.9f, dark, 0.55f * a);
	}

	/**
	 * Zeichnet die Szene in ein Rechteck.
	 * density 1 = normale Menge, front = vordere Ebene (weniger, größer), alpha = Gesamt-Deckkraft.
	 */
	public static void draw(DrawContext c, int x, int y, int w, int h, Themes.Theme th, float density, boolean front, float alpha) {
		if (w <= 4 || h <= 4 || density <= 0.01f) return;
		double t = Util.getMeasuringTimeMs() / 1000.0;
		boolean mini = w < 260;
		// kleine Vorschau: weniger und kleinere Teilchen
		float z = mini ? 0.55f : 1f, am = density * (mini ? 0.45f : 1f), m = Math.min(w, h);
		Batch b = new Batch(c, alpha);
		int a1 = th.accent(), a2 = th.accent2(), seed = front ? 900 : 0;
		if (!front) {
			// Umgebung in die Stimmung des Designs tauchen, damit die Szene auch vor hellem Himmel wirkt
			if (!mini) b.grad(x, y, w, h, b.col(th.bg(), 0.68f), b.col(th.bg(), 0.52f));
			b.grad(x, y, w, h, b.col(a1, 0.05f), b.col(a1, 0.14f));
		}
		// im großen Bild neben dem Menü statt dahinter
		float side = x + w * (mini ? 0.86f : 0.945f);
		switch (th.fx()) {
			case "sakura" -> {
				if (!front) moon(b, side, y + h * 0.20f, m * (mini ? 0.085f : 0.062f), 0xFFF3E4, 0xFFB8DC, 0.95f);
				int n = Math.round((front ? 9 : 46) * am);
				fall(b, x, y, w, h, t, n, seed, front, false, 0.055f, 0.35f, 6 * z, 13 * z, 1.6f, 2.2f, 1f, new String[]{"petal"}, 0xFFB3D3, 0xFF96C2, 0xFFD0E4);
				fall(b, x, y, w, h, t, Math.round((front ? 0 : 12) * am), seed + 300, front, false, 0.045f, 0.3f, 14 * z, 22 * z, 0.8f, 0, 1f, new String[]{"blossom"}, 0xFFFFFF, 0xFFE2EE);
			}
			case "xmas" -> {
				if (!front) lights(b, x, y + 2, w, 0, t, z, 1f);
				fall(b, x, y, w, h, t, Math.round((front ? 9 : 70) * am), seed, front, false, 0.05f, 0.08f, 3 * z, 7 * z, 0, 0, 1f, new String[]{"orb"}, 0xFFFFFF);
				fall(b, x, y, w, h, t, Math.round((front ? 4 : 20) * am), seed + 300, front, false, 0.04f, 0.08f, 9 * z, 17 * z, 0.7f, 0, 0.95f, new String[]{"flake"}, 0xFFFFFF, 0xDCF2FF);
			}
			case "frost" -> {
				if (!front) {
					fog(b, x, y + h * 0.86f, w, h * 0.42f, t, 0xBFE8FF, 0.20f);
					for (int i = 0; i < 4; i++) b.put("flake", x + w * (i % 2 == 0 ? 0.02f : 0.98f), y + h * (i < 2 ? 0.03f : 0.97f), m * 0.62f, m * 0.62f, (float) t * 0.03f * (i % 2 == 0 ? 1 : -1) + i, 0xCFF0FF, 0.22f);
				}
				fall(b, x, y, w, h, t, Math.round((front ? 6 : 34) * am), seed, front, false, 0.035f, 0.12f, 8 * z, 20 * z, 0.6f, 0, 1f, new String[]{"flake"}, 0xFFFFFF, 0xBCE8FF);
				twinkle(b, x, y, w, h, t, Math.round((front ? 2 : 14) * am), seed, 26 * z, 0xE8FAFF);
			}
			case "aurora" -> {
				if (front) return;
				stars(b, x, y, w, h * 0.8f, t, Math.round(54 * am), a1, a2);
				b.flush();
				for (int k = 0; k < 3; k++) curtain(b, x, y + h * (0.04f + 0.10f * k), w, h * (0.42f + 0.06f * k), t * (0.8 + 0.2 * k) + k * 9, k == 1 ? a2 : a1, k == 2 ? 0x5CF0FF : k == 1 ? 0xFF7AD8 : a2, 0.62f);
			}
			case "nebula" -> {
				if (front) return;
				int[] cs = {0x7A3CFF, 0x2A7BFF, 0xFF4FB8, 0x5A2CD0, 0x30B0FF};
				for (int i = 0; i < 5; i++) b.put("smoke", x + w * (0.12f + 0.19f * i), y + h * (0.5f + 0.28f * sin(i * 2.2)), m * 1.15f, m * 0.95f, (float) t * 0.03f * (i % 2 == 0 ? 1 : -1) + i * 1.3f, cs[i], 0.30f);
				b.flush();
				stars(b, x, y, w, h, t, Math.round(90 * am), 0xFFFFFF, a2);
				for (int k = 0; k < 2; k++) {
					double cyc = t / 5.5 + k * 0.47;
					float f = (float) (cyc % 1.0) * 5f;
					int id = (int) cyc * 7 + k;
					if (f > 1) continue;
					float sx = x + w * (0.35f + 0.6f * hash(id)) - f * w * 0.35f, sy = y + h * 0.5f * hash(id + 3) + f * h * 0.35f, al = sin(f * Math.PI);
					b.line(sx + w * 0.10f, sy - h * 0.10f * w / h * 0.5f, sx, sy, 1.6f, b.col(a2, 0), b.col(0xFFFFFF, al));
					b.put("flare", sx, sy, 20 * z, 0xFFFFFF, al);
				}
			}
			case "sea" -> {
				if (!front) {
					for (int i = 0; i < 6; i++) {
						float bx = x + w * (0.05f + 0.18f * i) + sin(t * 0.25 + i) * w * 0.04f, bw = w * (0.04f + 0.04f * hash(i)), sl = h * 0.28f, al = 0.13f + 0.05f * sin(t * 0.7 + i * 2);
						b.solid(bx, y, b.col(0xBFF6FF, al), bx + sl, y + h, b.col(a1, 0), bx + sl + bw * 2.2f, y + h, b.col(a1, 0), bx + bw, y, b.col(0xBFF6FF, al));
					}
					b.flush();
					for (int i = 0; i < (mini ? 1 : 3); i++) jelly(b, x + w * (0.12f + 0.38f * i) + sin(t * 0.2 + i * 2) * w * 0.05f, y + h * (0.32f + 0.36f * hash(i * 5)) + sin(t * 0.5 + i) * h * 0.05f, m * 0.055f * (1 + 0.4f * hash(i)), t + i * 1.4, i % 2 == 0 ? 0xFF9AE0 : a2);
				}
				fall(b, x, y, w, h, t, Math.round((front ? 5 : 34) * am), seed, front, true, 0.05f, 0.02f, 4 * z, 15 * z, 0, 0, 0.95f, new String[]{"bubble"}, 0xE6FFFF, 0xB8F4FF);
			}
			case "lava" -> {
				if (!front) {
					b.grad(x, y + h * 0.55f, w, h * 0.45f, b.col(a1, 0), b.col(a1, 0.30f));
					int n = mini ? 9 : 26;
					for (int i = 0; i < n; i++) {
						float fl = 0.72f + 0.28f * sin(t * (4 + 3 * hash(i)) + i * 2.1), fh = h * (0.16f + 0.16f * hash(i * 3)) * fl;
						b.put("flame", x + w * (i + 0.5f) / n + sin(t * 2 + i) * 3, y + h - fh * 0.42f, w / n * 2.4f, fh, sin(t * 3 + i) * 0.08f, i % 3 == 0 ? 0xFFC23A : i % 3 == 1 ? 0xFF7A1E : 0xFF4A12, 0.55f);
					}
				}
				fall(b, x, y, w, h, t, Math.round((front ? 7 : 52) * am), seed, front, true, 0.09f, 0.12f, 3 * z, 8 * z, 0, 0, 1f, new String[]{"orb"}, 0xFFB040, 0xFF7A20, 0xFFE08A);
			}
			case "maple" -> {
				if (!front) {
					b.put("glow", x + w * 0.08f, y, m * 1.8f, 0xFFC070, 0.35f);
					b.flush();
				}
				float gust = 0.5f + 0.2f * sin(t * 0.35);
				fall(b, x, y, w, h, t, Math.round((front ? 7 : 36) * am), seed, front, false, 0.05f, gust, 12 * z, 24 * z, 1.5f, 1.4f, 1f, new String[]{"leaf"}, 0xFF9A35, 0xE8502C, 0xFFC94A, 0xC23A22, 0xF07A28);
			}
			case "forest" -> {
				if (!front) {
					fog(b, x, y + h * 0.80f, w, h * 0.55f, t, 0x7FE0A0, 0.16f);
					grass(b, x, y + h, w, h * 0.13f, t);
				}
				for (int i = 0; i < Math.round((front ? 5 : 34) * am); i++) {
					int k = i + seed;
					float px = x + w * hash(k * 11 + 4) + sin(t * 0.37 + k) * 26 * z + sin(t * 0.9 + k * 2) * 9, py = y + h * (0.1f + 0.85f * hash(k * 5 + 2)) + sin(t * 0.31 + k * 3) * 18 * z;
					float pl = Math.max(0, sin(t * (0.7 + hash(k)) + k * 2)), s = (front ? 1.5f : 0.6f + 0.6f * hash(k)) * z;
					b.put("glow", px, py, 36 * s, k % 4 == 0 ? a2 : a1, pl * 0.6f);
					b.put("orb", px, py, 7 * s, 0xF6FFC8, pl);
				}
			}
			case "storm" -> {
				if (!front) {
					double cyc = t / 8.5;
					float f = (float) (cyc % 1.0) * 8.5f;
					int id = (int) cyc;
					if (f < 0.55f) {
						float fl = (1 - f / 0.55f) * (0.6f + 0.4f * sin(f * 40));
						b.grad(x, y, w, h, b.col(0xDCE8FF, 0.13f * fl), b.col(0xDCE8FF, 0.02f * fl));
						float bx = x + w * (0.12f + 0.76f * hash(id)), by = y;
						for (int i = 0; i < 11; i++) {
							float nx = bx + (hash(id * 31 + i) - 0.5f) * w * 0.07f, ny = by + h * 0.055f;
							b.line(bx, by, nx, ny, 5 * z, b.col(0x86A8FF, 0.35f * fl), b.col(0x86A8FF, 0.35f * fl));
							b.line(bx, by, nx, ny, 1.6f * z, b.col(0xFFFFFF, fl), b.col(0xFFFFFF, fl));
							bx = nx;
							by = ny;
						}
					}
					for (int i = 0; i < 7; i++) b.put("smoke", x + w * (i / 6f) + sin(t * 0.12 + i) * w * 0.05f, y + h * 0.02f, m * 0.95f, m * 0.5f, i * 1.1f + sin(t * 0.05 + i) * 0.2f, 0x5C6E92, 0.42f);
					b.flush();
				}
				for (int i = 0; i < Math.round((front ? 9 : 90) * am); i++) {
					int k = i + seed;
					float depth = front ? 1.5f : 0.4f + 0.6f * hash(k * 7 + 1), f = (float) ((t * (0.9 + 0.5 * hash(k * 3)) * (0.5 + depth * 0.6) + hash(k * 5 + 3)) % 1.0), len = 20 * depth * z;
					float px = x + hash(k * 11 + 4) * w * 1.15f - f * w * 0.10f, py = y - len + f * (h + len);
					b.line(px + len * 0.16f, py - len, px, py, 0.9f * depth, b.col(a2, 0), b.col(a2, 0.6f * Math.min(1, depth)));
					if (!front && f > 0.95f) b.put("ring", px, y + h - 2, 20 * (f - 0.95f) * 20 * z, 5 * (f - 0.95f) * 20 * z, 0, a2, (1 - f) * 12);
				}
			}
			case "synth" -> {
				if (front) return;
				float hz = y + h * 0.60f, r = m * (mini ? 0.24f : 0.17f), cx = x + w / 2f, sun = mini ? cx : x + w * 0.93f;
				stars(b, x, y, w, h * 0.55f, t, Math.round(40 * am), a1, a2);
				b.put("glow", sun, hz - r * 0.5f, r * 5.5f, a1, 0.45f);
				b.flush();
				for (int i = 0; i < 30; i++) {
					// Sonne in Streifen, unten mit Lücken
					float v0 = i / 30f * 1.5f - 1, v1 = v0 + 0.05f * (v0 > 0 ? 1 - v0 * 1.1f : 1), w0 = (float) Math.sqrt(Math.max(0, 1 - v0 * v0)) * r, w1 = (float) Math.sqrt(Math.max(0, 1 - v1 * v1)) * r;
					int s0 = b.col(Ui.lerp(0xFFFFE070, 0xFFFF3FA8, (v0 + 1) / 1.5f), 0.9f);
					b.solid(sun - w0, hz - r * 0.5f + v0 * r, s0, sun - w1, hz - r * 0.5f + v1 * r, s0, sun + w1, hz - r * 0.5f + v1 * r, s0, sun + w0, hz - r * 0.5f + v0 * r, s0);
				}
				b.grad(x, hz, w, y + h - hz, b.col(0x1A0630, 0.75f), b.col(0x0A0216, 0.55f));
				for (int i = 0; i < 13; i++) {
					float f = (float) ((i + t * 0.7 % 1.0) / 13.0), yy = hz + (float) Math.pow(f, 2.3) * (y + h - hz);
					b.grad(x, yy, w, 0.6f + f, b.col(a1, 0.2f + 0.6f * f), b.col(a1, 0.2f + 0.6f * f));
				}
				for (int i = -13; i <= 13; i++) b.line(cx + i * w * 0.022f, hz, cx + i * w * 0.16f, y + h, 0.9f, b.col(a2, 0.15f), b.col(a2, 0.6f));
				b.grad(x, hz - 1, w, 1.6f, b.col(0xFFFFFF, 0.8f), b.col(a2, 0.8f));
			}
			case "gold" -> {
				if (!front) {
					float f = (float) (t / 6 % 1.0) * 1.8f - 0.4f, bw = w * 0.16f, sx = x + f * w;
					b.solid(sx, y, b.col(a2, 0), sx - h * 0.4f, y + h, b.col(a2, 0), sx - h * 0.4f + bw / 2, y + h, b.col(a2, 0.13f), sx + bw / 2, y, b.col(a2, 0.13f));
					b.solid(sx + bw / 2, y, b.col(a2, 0.13f), sx - h * 0.4f + bw / 2, y + h, b.col(a2, 0.13f), sx - h * 0.4f + bw, y + h, b.col(a2, 0), sx + bw, y, b.col(a2, 0));
				}
				fall(b, x, y, w, h, t, Math.round((front ? 8 : 80) * am), seed, front, false, 0.022f, 0.1f, 2 * z, 6 * z, 0, 3f, 1f, new String[]{"orb"}, 0xFFD560, 0xFFB52E, 0xFFF0B0);
				twinkle(b, x, y, w, h, t, Math.round((front ? 3 : 22) * am), seed, 34 * z, 0xFFE9A0);
			}
			case "end" -> {
				if (!front) {
					b.put("rune", x + w * 0.5f, y + h * 0.5f, m * 1.35f, m * 1.35f, (float) t * 0.05f, a1, 0.24f);
					b.put("rune", x + w * 0.5f, y + h * 0.5f, m * 0.8f, m * 0.8f, (float) -t * 0.09f, a2, 0.18f);
					stars(b, x, y, w, h, t, Math.round(34 * am), a1, a2);
				}
				for (int i = 0; i < Math.round((front ? 8 : 60) * am); i++) {
					int k = i + seed;
					float f = (float) ((t * (0.05 + 0.05 * hash(k * 3)) + hash(k * 5)) % 1.0), al = sin(f * Math.PI), s = (front ? 5 : 1.6f + 2.4f * hash(k * 9)) * z;
					float px = x + hash(k * 11 + 4) * w + (float) Math.cos(t * 0.8 + k) * 18 * f, py = y + hash(k * 7 + 2) * h * 1.1f - f * 42;
					int col = k % 3 == 0 ? a2 : k % 3 == 1 ? a1 : 0x8A3CFF, k1 = b.col(col, al);
					b.put("glow", px, py, s * 6, col, al * 0.5f);
					b.grad(px - s / 2, py - s / 2, s, s, k1, k1);
				}
			}
			case "crystal" -> {
				if (!front) {
					b.put("glow", x + w * 0.2f, y + h * 0.75f, m * 1.4f, a1, 0.25f);
					b.put("glow", x + w * 0.85f, y + h * 0.3f, m * 1.2f, a2, 0.16f);
					b.flush();
				}
				for (int i = 0; i < (front ? 0 : Math.max(1, Math.round(22 * am))); i++) {
					int k = i + seed;
					float s = (front ? 17 : 6 + 9 * hash(k * 3)) * z, px = x + w * hash(k * 11 + 4) + sin(t * 0.3 + k) * 8, py = y + h * hash(k * 5 + 2) + sin(t * 0.6 + k * 2) * 7;
					shard(b, px, py, s, sin(t * 0.25 + k) * 0.5f + hash(k) * 3, a1, a2, front ? 0.75f : 0.35f + 0.45f * hash(k * 7), t + k);
				}
				twinkle(b, x, y, w, h, t, Math.round((front ? 2 : 16) * am), seed, 26 * z, 0xF4E0FF);
			}
			case "glass" -> {
				if (front) return;
				for (int i = 0; i < Math.round(17 * am); i++) {
					float r = (24 + 62 * hash(i * 3)) * z, px = x + w * hash(i * 11 + 4) + sin(t * 0.17 + i) * w * 0.05f, py = y + h * hash(i * 5 + 2) + sin(t * 0.13 + i * 2) * h * 0.07f, al = 0.10f + 0.07f * sin(t * 0.5 + i);
					int col = i % 3 == 0 ? a2 : a1;
					b.put("", px, py, r, col, al);
					b.put("ring", px, py, r * 1.14f, col, al * 1.7f);
				}
			}
			case "blood" -> {
				if (!front) {
					moon(b, side, y + h * 0.24f, m * (mini ? 0.13f : 0.08f), 0xE83A3A, 0xFF3030, 0.95f);
					fog(b, x, y + h * 0.88f, w, h * 0.5f, t, 0xB01822, 0.26f);
					b.flush();
				}
				for (int i = 0; i < Math.max(front ? 0 : 3, Math.round((front ? 2 : 11) * am)); i++) {
					int k = i + seed;
					float s = (front ? 16 : 5 + 6 * hash(k * 3)) * z, f = (float) ((t * (0.035 + 0.035 * hash(k)) + hash(k * 5)) % 1.0);
					bat(b, x - 20 + (w + 40) * (k % 2 == 0 ? f : 1 - f), y + h * (0.08f + 0.6f * hash(k * 7)) + sin(t * 1.7 + k) * 12 * z, s, sin(t * 11 + k * 2), 0x14040A);
				}
				fall(b, x, y, w, h, t, Math.round((front ? 3 : 22) * am), seed + 300, front, true, 0.05f, 0.1f, 2 * z, 6 * z, 0, 0, 0.9f, new String[]{"orb"}, 0xFF5A4A, 0xFF9A6A);
			}
			case "candy" -> {
				if (!front) for (int i = 0; i < 9; i++) {
					float px = x + ((hash(i * 3) + (float) (t * 0.006 * (1 + hash(i)))) % 1.2f - 0.1f) * w;
					b.put("smoke", px, y + h * (i < 4 ? 0.04f : 0.96f), m * (0.6f + 0.35f * hash(i * 7)), m * 0.42f, sin(i) * 0.3f, i % 2 == 0 ? 0xFFB8E4 : 0xB4E2FF, 0.42f);
				}
				b.flush();
				fall(b, x, y, w, h, t, Math.round((front ? 5 : 22) * am), seed, front, true, 0.04f, 0.05f, 8 * z, 18 * z, 0.5f, 0, 0.95f, new String[]{"heart"}, 0xFF8FCB, 0xFFB8E0, 0xC9A6FF);
				fall(b, x, y, w, h, t, Math.round((front ? 3 : 22) * am), seed + 300, front, false, 0.03f, 0.05f, 7 * z, 15 * z, 0.8f, 0, 0.9f, new String[]{"star"}, 0xFFF0A8, 0xA8E0FF);
			}
			default -> {
				if (front) return;
				moon(b, side, y + h * 0.17f, m * 0.06f, 0xF2F4FF, a1, 0.9f);
				stars(b, x, y, w, h, t, Math.round(60 * am), 0xFFFFFF, a1);
			}
		}
		b.flush();
	}

	// ------------------------------------------------------------ Bausteine der Szenen

	private static void twinkle(Batch b, float x, float y, float w, float h, double t, int n, int seed, float s, int col) {
		for (int i = 0; i < n; i++) {
			int k = i + seed + 77;
			double cyc = t * (0.25 + 0.25 * hash(k)) + hash(k * 3);
			int id = (int) cyc * 13 + k;
			float tw = sin((cyc % 1.0) * Math.PI);
			b.put("flare", x + w * hash(id * 11 + 4), y + h * hash(id * 5 + 2), s * (0.4f + 0.8f * hash(id)) * tw, col, tw);
		}
	}

	private static void fog(Batch b, float x, float y, float w, float h, double t, int col, float al) {
		for (int i = 0; i < 8; i++) {
			float f = (float) ((hash(i * 3) + t * 0.008 * (0.6 + hash(i))) % 1.0);
			b.put("smoke", x + (f * 1.4f - 0.2f) * w, y + sin(t * 0.2 + i) * h * 0.08f, w * 0.42f, h, sin(i * 2) * 0.25f, col, al * sin(f * Math.PI));
		}
	}

	/** Ein weiches, wehendes Nordlicht-Band. */
	private static void curtain(Batch b, float x, float y, float w, float h, double t, int low, int high, float al) {
		int n = w < 260 ? 26 : 72;
		float[][] p = new float[n + 1][];
		for (int i = 0; i <= n; i++) {
			double f = i / (double) n;
			float yy = y + h * (0.55f + 0.16f * sin(f * 5 + t * 0.35) + 0.07f * sin(f * 13 - t * 0.6)), len = h * (0.55f + 0.2f * sin(f * 9 + t * 0.5));
			float br = al * (0.45f + 0.35f * sin(f * 21 + t * 0.9) + 0.2f * sin(f * 47 - t * 1.4)) * (float) Math.sin(Math.PI * Math.min(1, 0.08 + f * 0.92));
			p[i] = new float[]{x + w * (float) f, yy, len, Math.max(0.02f, br)};
		}
		for (int i = 0; i < n; i++) {
			float[] a = p[i], c = p[i + 1];
			int al0 = b.col(low, a[3]), cl0 = b.col(low, c[3]), am = b.col(high, a[3] * 0.55f), cm = b.col(high, c[3] * 0.55f);
			b.solid(a[0], a[1] - a[2] * 0.45f, am, a[0], a[1], al0, c[0], c[1], cl0, c[0], c[1] - c[2] * 0.45f, cm);
			b.solid(a[0], a[1] - a[2], b.col(high, 0), a[0], a[1] - a[2] * 0.45f, am, c[0], c[1] - c[2] * 0.45f, cm, c[0], c[1] - c[2], b.col(high, 0));
			b.solid(a[0], a[1], al0, a[0], a[1] + a[2] * 0.14f, b.col(low, 0), c[0], c[1] + c[2] * 0.14f, b.col(low, 0), c[0], c[1], cl0);
		}
	}

	private static void jelly(Batch b, float x, float y, float r, double t, int col) {
		float pu = 1 + 0.10f * sin(t * 2.2);
		b.put("glow", x, y, r * 6, col, 0.30f);
		b.flush();
		for (int k = -3; k <= 3; k++) {
			float lx = x + k * r * 0.24f, ly = y;
			for (int i = 0; i < 9; i++) {
				float nx = x + k * r * 0.24f * (1 - i * 0.03f) + sin(t * 2.2 - i * 0.6 + k) * r * 0.05f * i, ny = y + (i + 1) * r * 0.30f / pu;
				b.line(lx, ly, nx, ny, r * 0.07f, b.col(col, 0.55f * (1 - i / 9f)), b.col(col, 0.55f * (1 - (i + 1) / 9f)));
				lx = nx;
				ly = ny;
			}
		}
		for (int i = 0; i < 14; i++) {
			// Schirm als Halbkreis
			double a = Math.PI + i * Math.PI / 14, e = a + Math.PI / 14;
			int hi = b.col(Ui.lerp(0xFF000000 | col, 0xFFFFFFFF, 0.55f), 0.75f), lo = b.col(col, 0.30f);
			b.solid(x, y, lo, x + (float) Math.cos(a) * r * pu, y + (float) Math.sin(a) * r / pu, hi, x + (float) Math.cos(e) * r * pu, y + (float) Math.sin(e) * r / pu, hi, x, y, lo);
		}
	}

	private static void grass(Batch b, float x, float y, float w, float h, double t) {
		int n = w < 260 ? 34 : 130;
		for (int i = 0; i < n; i++) {
			float px = x + w * (i + hash(i)) / n, gh = h * (0.4f + 0.6f * hash(i * 3)), sway = sin(t * 0.9 + px * 0.03) * gh * 0.18f + (hash(i * 7) - 0.5f) * gh * 0.4f, wd = w / n * 1.1f;
			int c0 = b.col(0x0C2A14, 0.95f), c1 = b.col(0x2F7A3C, 0.75f);
			b.solid(px - wd, y, c0, px + wd, y, c0, px + sway, y - gh, c1, px + sway, y - gh, c1);
		}
	}

	/** Geschliffener Kristall mit hellen und dunklen Flächen. */
	private static void shard(Batch b, float x, float y, float s, float rot, int col, int light, float al, double t) {
		float cs = (float) Math.cos(rot), sn = (float) Math.sin(rot), turn = sin(t * 0.7) * 0.35f;
		float[][] p = {{0, -1.6f}, {-.55f, -.75f}, {turn * .55f, -.6f}, {.55f, -.75f}, {-.55f, .7f}, {turn * .55f, .85f}, {.55f, .7f}, {0, 1.6f}};
		float[][] v = new float[8][];
		for (int i = 0; i < 8; i++) v[i] = new float[]{x + (p[i][0] * cs - p[i][1] * sn) * s, y + (p[i][0] * sn + p[i][1] * cs) * s};
		int hi = b.col(Ui.lerp(light, 0xFFFFFFFF, 0.55f), al), md = b.col(light, al * 0.9f), c0 = b.col(col, al * 0.9f), dk = b.col(Ui.lerp(col, 0xFF000000, 0.45f), al * 0.95f);
		int[][] f = {{0, 1, 2, 2}, {0, 2, 3, 3}, {1, 4, 5, 2}, {2, 5, 6, 3}, {4, 7, 5, 5}, {5, 7, 6, 6}};
		int[] fc = {hi, md, md, dk, c0, dk};
		b.put("glow", x, y, s * 6, col, al * 0.4f);
		for (int i = 0; i < 6; i++) {
			int e = i == 2 ? c0 : fc[i];
			b.solid(v[f[i][0]][0], v[f[i][0]][1], fc[i], v[f[i][1]][0], v[f[i][1]][1], e, v[f[i][2]][0], v[f[i][2]][1], e, v[f[i][3]][0], v[f[i][3]][1], fc[i]);
		}
	}

	private static void bat(Batch b, float x, float y, float s, float flap, int col) {
		int k = b.col(col, 0.95f);
		for (int m = -1; m <= 1; m += 2) {
			float ty = y - flap * s * 0.7f, mx = x + m * s * 0.9f, my = y - s * 0.35f - flap * s * 0.35f;
			b.solid(x, y - s * 0.2f, k, x, y + s * 0.35f, k, mx, my + s * 0.65f, k, mx, my, k);
			b.solid(mx, my, k, mx, my + s * 0.65f, k, x + m * s * 1.45f, ty + s * 0.45f, k, x + m * s * 1.8f, ty, k);
		}
		b.solid(x - s * 0.2f, y - s * 0.45f, k, x - s * 0.17f, y + s * 0.4f, k, x + s * 0.17f, y + s * 0.4f, k, x + s * 0.2f, y - s * 0.45f, k);
	}

	private static final int[] BULBS = {0xFF4A4A, 0xFFC83A, 0x4AE07A, 0x4AA8FF, 0xFF7ADC};

	/** Lichterkette in Bögen entlang einer Oberkante. */
	private static void lights(Batch b, float x, float y, float w, int seed, double t, float z, float al) {
		float span = 92 * z;
		int arcs = Math.max(1, Math.round(w / span)), per = 5, wire = b.col(0x12351F, 0.95f * al);
		span = w / arcs;
		for (int a = 0; a < arcs; a++) for (int i = 0; i < 12; i++) {
			float f = i / 12f, g = (i + 1) / 12f;
			b.line(x + (a + f) * span, y + 4 * f * (1 - f) * 11 * z, x + (a + g) * span, y + 4 * g * (1 - g) * 11 * z, 1.1f * z, wire, wire);
		}
		for (int a = 0; a < arcs; a++) for (int i = 0; i < per; i++) {
			float f = (i + 0.5f) / per, px = x + (a + f) * span, py = y + 4 * f * (1 - f) * 11 * z + 4 * z;
			int k = a * per + i + seed, col = BULBS[k % BULBS.length];
			float on = 0.45f + 0.55f * Math.max(0, sin(t * 2.2 + k * 2.4));
			b.put("glow", px, py, 26 * z * on, col, 0.75f * on * al);
			b.put("", px, py, 4.6f * z, 6.2f * z, 0, Ui.lerp(0xFF000000 | col, on > 0.7f ? 0xFFFFFFFF : 0xFF000000, on > 0.7f ? 0.35f : 0.25f), al);
		}
	}

	/** Schmuck direkt am Rand des Menüs. */
	static void frame(DrawContext c, int x, int y, int w, int h, Themes.Theme th, boolean mini) {
		double t = Util.getMeasuringTimeMs() / 1000.0;
		float z = mini ? 0.5f : 1f;
		Batch b = new Batch(c, 1f);
		// Ecken, an denen kein Knopf sitzt: links unten und rechts unten
		float[][] at = {{x + 3, y + h - 4, 1}, {x + w - 3, y + h - 4, -1}};
		switch (th.fx()) {
			case "xmas" -> {
				if (!mini) lights(b, x + 10, y - 1, w - 20, 3, t, 0.85f, 1f);
			}
			case "sakura" -> {
				for (float[] p : at) for (int i = 0; i < 4; i++) b.put("blossom", p[0] + p[2] * i * 11 * z, p[1] + (i % 2) * 5 * z, (24 - i * 3) * z, (24 - i * 3) * z, i * 1.3f + sin(t * 0.6 + i) * 0.12f, 0xFFFFFF, 0.95f);
			}
			case "maple" -> {
				int[] cs = {0xFF9A35, 0xE8502C, 0xFFC94A, 0xC23A22};
				for (float[] p : at) for (int i = 0; i < 4; i++) b.put("leaf", p[0] + p[2] * i * 12 * z, p[1] + (i % 2) * 5 * z, (27 - i * 3) * z, (27 - i * 3) * z, i * 1.4f + p[2] + sin(t * 0.7 + i) * 0.1f, cs[i], 0.95f);
			}
			case "frost" -> {
				for (float[] p : at) for (int i = 0; i < 3; i++) b.put("flake", p[0] + p[2] * i * 16 * z, p[1] - (i == 0 ? 6 : 0) * z, (38 - i * 9) * z, (38 - i * 9) * z, i * 0.4f + (float) t * 0.05f, 0xD8F4FF, 0.9f);
			}
			case "crystal" -> {
				for (float[] p : at) for (int i = 0; i < 4; i++) shard(b, p[0] + p[2] * i * 9 * z, p[1] + 3 * z, (13 - i * 2) * z, p[2] * (0.5f - i * 0.3f), th.accent(), th.accent2(), 0.95f, t + i);
			}
			case "gold" -> {
				float f = (float) (t / 7 % 1.0) * 2 * (w + h), px = f < w ? x + f : f < w + h ? x + w : f < 2 * w + h ? x + 2 * w + h - f : x, py = f < w ? y : f < w + h ? y + f - w : f < 2 * w + h ? y + h : y + 2 * (w + h) - f;
				b.put("flare", px, py, 60 * z, 0xFFE9A0, 1f);
			}
			default -> {
			}
		}
		b.flush();
	}
}
