package net.henrysmod.gui;

import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

/**
 * Animierte Design-Effekte (Sakura-Blüten, Schnee, Blätter, Glut, Polarlicht, Regen ...).
 * Alles wird aus Zeit + Zufallszahl berechnet (kein Zustand), mit Tiefe: ferne Teilchen sind kleiner, blasser und langsamer.
 */
public final class ThemeFx {
	private ThemeFx() {
	}

	private static float hash(int n) {
		n = (n << 13) ^ n;
		return (((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff)) / 2147483647f;
	}

	private static int a(int col, float alpha) {
		return Ui.alpha(col, Math.max(0, Math.min(255, Math.round(alpha * 255))));
	}

	/** Gedrehtes Rechteck (für Linien, Regen, Sternschnuppen). */
	private static void seg(DrawContext c, float x0, float y0, float x1, float y1, float th, int col) {
		float dx = x1 - x0, dy = y1 - y0, len = (float) Math.sqrt(dx * dx + dy * dy);
		if (len < 0.3f) return;
		var m = c.getMatrices();
		m.pushMatrix();
		m.translate(x0, y0);
		m.rotate((float) Math.atan2(dy, dx));
		m.scale(1f, Math.max(0.35f, th));
		c.fill(0, 0, Math.max(1, Math.round(len)), 1, col);
		m.popMatrix();
	}

	/** Ein Blütenblatt (Sakura) oder Blatt: weiche Form, heller Glanz, dunklere Spitze. */
	private static void petal(DrawContext c, float x, float y, float size, float rot, float flutter, int base, int light, int dark, boolean leaf) {
		var m = c.getMatrices();
		m.pushMatrix();
		m.translate(x, y);
		m.rotate(rot);
		m.scale(Math.max(0.15f, Math.abs(flutter)), 1f);
		int s = Math.max(2, Math.round(size));
		int w = leaf ? s * 2 : Math.round(s * 1.7f), h = leaf ? Math.max(2, Math.round(s * 0.9f)) : Math.round(s * 1.2f);
		Ui.rrad(c, -w / 2, -h / 2, w, h, h / 2f, flutter < 0 ? dark : base);
		if (flutter >= 0) {
			Ui.rrad(c, -w / 2 + 1, -h / 2, Math.max(1, w / 2), Math.max(1, h / 2), h / 4f, light);
			c.fill(w / 2 - Math.max(1, s / 3), -1, w / 2, 1, dark);
		}
		if (leaf) c.fill(-w / 2, 0, w / 2, 1, Ui.alpha(dark, 0xCC));
		m.popMatrix();
	}

	/** Ganze Kirschblüte: fünf Blätter um eine gelbe Mitte. */
	private static void blossom(DrawContext c, float x, float y, float size, float rot, float alpha) {
		var m = c.getMatrices();
		for (int k = 0; k < 5; k++) {
			float an = rot + k * (float) Math.PI * 2 / 5;
			m.pushMatrix();
			m.translate(x + (float) Math.cos(an) * size * 0.9f, y + (float) Math.sin(an) * size * 0.9f);
			m.rotate(an);
			int s = Math.max(2, Math.round(size));
			Ui.rrad(c, -s, -Math.round(s * 0.7f), s * 2, Math.round(s * 1.4f), s * 0.7f, a(0xFFB7D5, alpha));
			Ui.rrad(c, -s, -Math.round(s * 0.7f), s, Math.round(s * 0.7f), s * 0.35f, a(0xFFE4EF, alpha));
			m.popMatrix();
		}
		Ui.dot(c, Math.round(x), Math.round(y), Math.max(2, Math.round(size * 0.9f)), a(0xFFD84A, alpha));
		Ui.glowDot(c, Math.round(x), Math.round(y), Math.round(size * 6), a(0xFF8AC0, alpha * 0.25f));
	}

	/**
	 * Zeichnet den Effekt des Designs in ein Rechteck.
	 * density 1 = voll, front = vordere Ebene (weniger, größer), alpha = Gesamt-Deckkraft.
	 */
	public static void draw(DrawContext c, int x, int y, int w, int h, Themes.Theme th, float density, boolean front, float alpha) {
		String fx = th.fx();
		if (fx.isEmpty() || w <= 4 || h <= 4) return;
		double t = Util.getMeasuringTimeMs() / 1000.0;
		float area = (w * h) / (480f * 270f);
		int seed = front ? 9000 : 0;
		switch (fx) {
			case "sakura" -> {
				int n = Math.max(6, Math.round((front ? 10 : 34) * density * Math.min(2f, Math.max(0.3f, area))));
				for (int i = 0; i < n; i++) {
					int k = i + seed;
					float depth = front ? 1f : 0.35f + 0.65f * hash(k * 7 + 1);
					double sp = (0.035 + 0.05 * hash(k * 3 + 2)) * (0.5 + depth);
					double ph = (t * sp + hash(k * 5 + 3)) % 1.0;
					float px = x + (float) ((hash(k * 11 + 4) * 1.3 - 0.15 + ph * 0.35) % 1.3) * w + (float) Math.sin(t * 0.9 + k) * 14 * depth;
					float py = y - 12 + (float) ph * (h + 24);
					float rot = (float) (t * (0.6 + hash(k) * 1.4) + k);
					float fl = (float) Math.sin(t * (2.2 + hash(k * 13) * 2) + k * 1.7);
					float size = (front ? 4.5f : 2f) + 3.2f * depth;
					float al = alpha * (0.45f + 0.55f * depth) * (float) Math.min(1, Math.min(ph * 8, (1 - ph) * 8));
					if (i % 9 == 0) blossom(c, px, py, size * 0.75f, rot * 0.4f, al);
					else {
						int base = new int[]{0xFFB7D5, 0xFF9CC6, 0xFFC8E0}[i % 3];
						petal(c, px, py, size, rot, fl, a(base, al), a(0xFFF0F6, al), a(0xF07AAA, al), false);
					}
				}
				if (!front) {
					c.fillGradient(x, y + h - h / 6, x + w, y + h, 0, a(0xFF8AC0, 0.10f * alpha));
				}
			}
			case "leaves" -> {
				int n = Math.max(5, Math.round((front ? 7 : 24) * density * Math.min(2f, Math.max(0.3f, area))));
				int[][] cols = {{0xE8802A, 0xFFB060, 0x9A4A18}, {0xD8402A, 0xF07A5A, 0x8A2010}, {0xE8B03A, 0xFFD870, 0x9A6A18}, {0x9A5A2A, 0xC8885A, 0x5A3010}};
				for (int i = 0; i < n; i++) {
					int k = i + seed;
					float depth = front ? 1f : 0.35f + 0.65f * hash(k * 7 + 1);
					double ph = (t * (0.03 + 0.04 * hash(k * 3 + 2)) * (0.5 + depth) + hash(k * 5 + 3)) % 1.0;
					float px = x + hash(k * 11 + 4) * w + (float) Math.sin(t * 0.7 + k) * 24 * depth;
					float py = y - 12 + (float) ph * (h + 24);
					float rot = (float) (Math.sin(t * 1.3 + k) * 1.2 + k);
					float fl = (float) Math.sin(t * (1.5 + hash(k * 13)) + k);
					int[] cc = cols[i % 4];
					float al = alpha * (0.5f + 0.5f * depth) * (float) Math.min(1, Math.min(ph * 8, (1 - ph) * 8));
					petal(c, px, py, (front ? 4.5f : 2.2f) + 3f * depth, rot, fl, a(cc[0], al), a(cc[1], al), a(cc[2], al), true);
				}
			}
			case "snow" -> {
				int n = Math.max(8, Math.round((front ? 12 : 60) * density * Math.min(2f, Math.max(0.3f, area))));
				for (int i = 0; i < n; i++) {
					int k = i + seed;
					float depth = front ? 1f : 0.3f + 0.7f * hash(k * 7 + 1);
					double ph = (t * (0.04 + 0.05 * hash(k * 3 + 2)) * (0.4 + depth) + hash(k * 5 + 3)) % 1.0;
					float px = x + hash(k * 11 + 4) * w + (float) Math.sin(t * 0.8 + k) * 10 * depth;
					float py = y - 6 + (float) ph * (h + 12);
					float al = alpha * (0.35f + 0.65f * depth);
					int r = Math.round((front ? 3f : 1f) + 2.5f * depth);
					if (r >= 3 && i % 3 == 0) { // Kristall
						float rot = (float) (t * 0.5 + k);
						for (int q = 0; q < 3; q++) {
							float an = rot + q * (float) Math.PI / 3;
							float dx = (float) Math.cos(an) * r * 1.4f, dy = (float) Math.sin(an) * r * 1.4f;
							seg(c, px - dx, py - dy, px + dx, py + dy, 1f, a(0xFFFFFF, al));
						}
						Ui.glowDot(c, Math.round(px), Math.round(py), r * 5, a(0xCFEFFF, al * 0.35f));
					} else {
						Ui.glowDot(c, Math.round(px), Math.round(py), r * 4, a(0xDDF2FF, al * 0.3f));
						Ui.dot(c, Math.round(px), Math.round(py), Math.max(1, r), a(0xFFFFFF, al));
					}
				}
			}
			case "embers" -> {
				int n = Math.max(6, Math.round((front ? 8 : 40) * density * Math.min(2f, Math.max(0.3f, area))));
				for (int i = 0; i < n; i++) {
					int k = i + seed;
					float depth = 0.35f + 0.65f * hash(k * 7 + 1);
					double ph = (t * (0.08 + 0.1 * hash(k * 3 + 2)) + hash(k * 5 + 3)) % 1.0;
					float px = x + hash(k * 11 + 4) * w + (float) Math.sin(t * 1.6 + k) * 12;
					float py = y + h + 4 - (float) ph * (h + 8);
					float fl = 0.6f + 0.4f * (float) Math.sin(t * 12 + k * 3);
					float al = alpha * (1 - (float) ph) * fl;
					int col = Ui.lerp(th.accent2(), th.accent(), (float) ph);
					seg(c, px, py, px - (float) Math.sin(t * 1.6 + k) * 3, py + 6 * depth, 1f, a(col, al * 0.5f));
					Ui.glowDot(c, Math.round(px), Math.round(py), Math.round(8 * depth + 4), a(col, al * 0.45f));
					Ui.dot(c, Math.round(px), Math.round(py), Math.max(1, Math.round(2 * depth)), a(0xFFF0C0, al));
				}
				for (int q = 0; q < 8; q++) c.fill(x, y + h - 2 - q * 3, x + w, y + h - q * 3, a(th.accent(), alpha * 0.06f * (8 - q)));
			}
			case "bubbles" -> {
				int n = Math.max(5, Math.round((front ? 5 : 26) * density * Math.min(2f, Math.max(0.3f, area))));
				for (int i = 0; i < n; i++) {
					int k = i + seed;
					float depth = 0.35f + 0.65f * hash(k * 7 + 1);
					double ph = (t * (0.05 + 0.05 * hash(k * 3 + 2)) * (0.5 + depth) + hash(k * 5 + 3)) % 1.0;
					float px = x + hash(k * 11 + 4) * w + (float) Math.sin(t * 1.4 + k) * 6;
					float py = y + h + 6 - (float) ph * (h + 12);
					int r = Math.round(2 + 5 * depth);
					float al = alpha * (0.4f + 0.6f * depth);
					for (int q = 0; q < 16; q++) {
						double an = q * Math.PI / 8;
						Ui.dot(c, Math.round(px + (float) Math.cos(an) * r), Math.round(py + (float) Math.sin(an) * r), 1, a(th.accent2(), al * 0.8f));
					}
					Ui.dot(c, Math.round(px - r * 0.35f), Math.round(py - r * 0.35f), Math.max(1, r / 3), a(0xFFFFFF, al));
				}
				// Lichtstrahlen von oben
				for (int q = 0; q < 4; q++) {
					float bx = x + w * (0.15f + q * 0.23f) + (float) Math.sin(t * 0.3 + q) * 20;
					for (int k = 0; k < 14; k++)
						c.fillGradient(Math.round(bx + k * 0.7f * (h / 100f)), y, Math.round(bx + k * 0.7f * (h / 100f)) + 2, y + h, a(th.accent2(), 0.025f * alpha), 0);
				}
			}
			case "fireflies" -> {
				int n = Math.max(5, Math.round((front ? 4 : 24) * density * Math.min(2f, Math.max(0.3f, area))));
				for (int i = 0; i < n; i++) {
					int k = i + seed;
					float px = x + w * (0.05f + 0.9f * hash(k * 11 + 4)) + (float) (Math.sin(t * 0.37 + k) * 30 + Math.sin(t * 0.9 + k * 2) * 10);
					float py = y + h * (0.15f + 0.8f * hash(k * 5 + 2)) + (float) (Math.cos(t * 0.31 + k) * 20);
					float pl = (float) Math.max(0, Math.sin(t * (1 + hash(k) * 1.5) + k * 2));
					float al = alpha * pl;
					Ui.glowDot(c, Math.round(px), Math.round(py), 16, a(th.accent(), al * 0.4f));
					Ui.dot(c, Math.round(px), Math.round(py), 2, a(0xF8FFC0, al));
				}
			}
			case "rain" -> {
				int n = Math.max(10, Math.round((front ? 10 : 70) * density * Math.min(2f, Math.max(0.3f, area))));
				for (int i = 0; i < n; i++) {
					int k = i + seed;
					float depth = 0.3f + 0.7f * hash(k * 7 + 1);
					double ph = (t * (0.7 + 0.6 * hash(k * 3 + 2)) * (0.5 + depth) + hash(k * 5 + 3)) % 1.0;
					float px = x + hash(k * 11 + 4) * (w + 40) - 20 + (float) ph * 20;
					float py = y - 20 + (float) ph * (h + 20);
					float len = 6 + 10 * depth;
					seg(c, px, py, px + len * 0.22f, py + len, 1f, a(th.accent2(), alpha * (0.25f + 0.45f * depth)));
					if (ph > 0.93 && !front) {
						float sp = (float) ((ph - 0.93) / 0.07);
						int r = Math.round(2 + sp * 5);
						c.fill(Math.round(px) - r, y + h - 2, Math.round(px) + r, y + h - 1, a(th.accent2(), alpha * (1 - sp) * 0.6f));
					}
				}
			}
			case "aurora" -> {
				if (front) return;
				for (int band = 0; band < 3; band++) {
					int col = band == 1 ? th.accent2() : th.accent();
					for (int xx = 0; xx < w; xx += 2) {
						double f = xx / (double) w;
						double wave = Math.sin(f * 7 + t * 0.4 + band * 2) * 0.5 + Math.sin(f * 13 - t * 0.7 + band) * 0.25;
						int top = y + Math.round((float) (h * (0.08 + band * 0.07 + wave * 0.06)));
						int len = Math.round((float) (h * (0.18 + 0.12 * (0.5 + 0.5 * Math.sin(f * 23 + t * 1.3 + band * 3)))));
						float al = alpha * (0.18f + 0.12f * (float) Math.sin(f * 40 + t * 2 + band));
						c.fillGradient(x + xx, top, x + xx + 2, top + len, 0, a(col, al));
						c.fillGradient(x + xx, top + len, x + xx + 2, top + len + len / 3, a(col, al), 0);
					}
				}
				for (int i = 0; i < Math.round(40 * density); i++) {
					float tw = 0.5f + 0.5f * (float) Math.sin(t * 2 + i * 1.7);
					Ui.dot(c, x + Math.round(hash(i * 3) * w), y + Math.round(hash(i * 5 + 1) * h * 0.7f), 1, a(0xFFFFFF, alpha * 0.6f * tw));
				}
			}
			case "neon" -> {
				if (front) return;
				int hz = y + h * 3 / 5;
				c.fillGradient(x, hz - h / 5, x + w, hz, 0, a(th.accent(), 0.12f * alpha));
				for (int k = 1; k < 12; k++) {
					double f = ((k + (t * 0.6) % 1.0) / 12.0);
					int yy = hz + Math.round((float) (Math.pow(f, 2.2) * (y + h - hz)));
					c.fill(x, yy, x + w, yy + 1, a(th.accent(), alpha * (0.15f + 0.4f * (float) f)));
				}
				int cx = x + w / 2;
				for (int k = -10; k <= 10; k++) seg(c, cx + k * w / 40f, hz, cx + k * w / 6f, y + h, 1f, a(th.accent2(), alpha * 0.3f));
				int sr = Math.min(w, h) / 7, sy = hz - sr / 2;
				for (int r = 0; r < sr; r += 2) {
					int hw = (int) Math.round(Math.sqrt(Math.max(0, sr * sr - (sr - r) * (sr - r))));
					if ((r / 3) % 3 == 2 && r > sr / 2) continue;
					c.fill(cx - hw, sy - sr + r, cx + hw, sy - sr + r + 2, a(Ui.lerp(0xFFFFE05A, th.accent(), r / (float) sr), alpha * 0.55f));
				}
			}
			case "glitter" -> {
				int n = Math.max(6, Math.round((front ? 8 : 36) * density * Math.min(2f, Math.max(0.3f, area))));
				for (int i = 0; i < n; i++) {
					int k = i + seed;
					float px = x + hash(k * 11 + 4) * w, py = y + hash(k * 5 + 2) * h + (float) ((t * 6 * hash(k)) % 20);
					float tw = (float) Math.max(0, Math.sin(t * (1.5 + hash(k * 3) * 2.5) + k * 2.1));
					int r = Math.round((front ? 4 : 2) + 4 * tw);
					float al = alpha * tw;
					seg(c, px - r, py, px + r, py, 1f, a(th.accent2(), al));
					seg(c, px, py - r, px, py + r, 1f, a(th.accent2(), al));
					Ui.glowDot(c, Math.round(px), Math.round(py), r * 4, a(th.accent(), al * 0.4f));
				}
			}
			case "end" -> {
				int n = Math.max(6, Math.round((front ? 6 : 34) * density * Math.min(2f, Math.max(0.3f, area))));
				for (int i = 0; i < n; i++) {
					int k = i + seed;
					double ph = (t * (0.04 + 0.03 * hash(k * 3)) + hash(k * 5)) % 1.0;
					float px = x + hash(k * 11 + 4) * w + (float) Math.cos(t * 0.8 + k) * 18 * (float) ph;
					float py = y + hash(k * 7 + 2) * h - (float) ph * 30;
					float al = alpha * (float) Math.sin(ph * Math.PI);
					int col = i % 2 == 0 ? th.accent() : th.accent2();
					Ui.glowDot(c, Math.round(px), Math.round(py), 10, a(col, al * 0.45f));
					c.fill(Math.round(px), Math.round(py), Math.round(px) + 2, Math.round(py) + 2, a(col, al));
				}
			}
			default -> { // stars
				int n = Math.max(10, Math.round((front ? 0 : 70) * density * Math.min(2f, Math.max(0.3f, area))));
				if (front) return;
				for (int i = 0; i < n; i++) {
					float px = x + hash(i * 3 + 1) * w, py = y + hash(i * 5 + 2) * h;
					float tw = 0.4f + 0.6f * (float) Math.abs(Math.sin(t * (0.8 + hash(i) * 2) + i * 1.7));
					int col = i % 6 == 0 ? th.accent2() : 0xFFFFFF;
					if (i % 11 == 0) {
						int r = Math.round(2 + 3 * tw);
						seg(c, px - r, py, px + r, py, 1f, a(col, alpha * tw));
						seg(c, px, py - r, px, py + r, 1f, a(col, alpha * tw));
						Ui.glowDot(c, Math.round(px), Math.round(py), r * 4, a(col, alpha * 0.3f * tw));
					} else Ui.dot(c, Math.round(px), Math.round(py), 1, a(col, alpha * tw));
				}
				// Nebel und Sternschnuppe
				Ui.glowDot(c, x + w / 4, y + h / 3, Math.min(w, h) / 2, a(th.accent(), alpha * 0.08f));
				Ui.glowDot(c, x + w * 2 / 3, y + h / 2, Math.min(w, h) / 2, a(th.accent2(), alpha * 0.07f));
				double ph = (t * 0.25) % 1.0;
				if (ph < 0.35) {
					float f = (float) (ph / 0.35);
					float sx = x + w * (0.85f - f * 0.6f), sy = y + h * (0.1f + f * 0.3f);
					seg(c, sx, sy, sx + 40, sy - 20, 1f, a(0xFFFFFF, alpha * (1 - f) * 0.7f));
					Ui.glowDot(c, Math.round(sx), Math.round(sy), 8, a(0xFFFFFF, alpha * (1 - f)));
				}
			}
		}
	}
}
