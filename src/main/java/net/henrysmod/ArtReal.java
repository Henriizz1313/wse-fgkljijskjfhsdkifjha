package net.henrysmod;

import java.awt.image.BufferedImage;

/**
 * 10 realistische HD-Materialien für jede Styles-Sektion: nimmt die Original-Textur, vergrößert sie 4-fach mit
 * geglätteten Kanten (keine Pixel-Treppen) und malt sie als echtes Material mit Licht, Glanz und Spiegelung.
 * Reines Java, damit man es ohne Spiel testen kann.
 */
public final class ArtReal {
	private ArtReal() {
	}

	/** Material: Farbverlauf dunkel→hell, Glanz, Spiegelung, Struktur, Durchsichtigkeit. */
	public record Mat(String name, String tags, int dark, int mid, int light, float spec, float refl, int pattern, float glow) {}

	public static final Mat[] MATS = {
		new Mat("Chrom", "real metall silber glanz", 0x1A1C22, 0x8A90A0, 0xF4F8FF, 1.0f, 0.9f, 0, 0f),
		new Mat("Roségold", "real metall rosa gold", 0x4A1E1A, 0xC87A6A, 0xFFE0D0, 0.9f, 0.6f, 0, 0f),
		new Mat("Obsidian-Glas", "real glas schwarz lila", 0x05030A, 0x2A1A4A, 0xB8A0FF, 1.0f, 0.7f, 1, 0f),
		new Mat("Eiskristall", "real eis blau winter", 0x1A4A7A, 0x8AC8F0, 0xF4FCFF, 0.9f, 0.5f, 2, 0.05f),
		new Mat("Lava-Glas", "real lava feuer orange", 0x2A0400, 0xD8400A, 0xFFE08A, 0.7f, 0.3f, 3, 0.5f),
		new Mat("Smaragd", "real edelstein grün", 0x02200E, 0x1AA85A, 0xC8FFD8, 1.0f, 0.5f, 1, 0.05f),
		new Mat("Perlmutt", "real perle weiß regenbogen", 0x8A8494, 0xE0DCE8, 0xFFFFFF, 0.8f, 0.4f, 4, 0f),
		new Mat("Damaststahl", "real metall stahl muster", 0x14161A, 0x6A707A, 0xD8DEE8, 0.8f, 0.5f, 5, 0f),
		new Mat("Marmor", "real stein weiß edel", 0x6A6870, 0xD8D6DE, 0xFFFFFF, 0.5f, 0.2f, 6, 0f),
		new Mat("Nachthimmel", "real sterne galaxie blau", 0x02040E, 0x1A2A6A, 0x8AA8FF, 0.6f, 0.3f, 7, 0.3f),
	};

	public static Art.Design[] designs() {
		Art.Design[] out = new Art.Design[MATS.length];
		for (int i = 0; i < MATS.length; i++) {
			Mat m = MATS[i];
			out[i] = new Art.Design(m.name(), m.tags(), m.mid(), (GuiArt.Hd) (path, van) -> render(m, van));
		}
		return out;
	}

	// ---------- Vergrößern ohne Pixel-Treppen ----------

	/** EPX/Scale2x: rundet Diagonalen, behält die Farben. */
	static int[] scale2x(int[] s, int w, int h) {
		int[] o = new int[w * h * 4];
		int W = w * 2;
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) {
				int p = s[y * w + x];
				int a = y > 0 ? s[(y - 1) * w + x] : p, b = x < w - 1 ? s[y * w + x + 1] : p;
				int c = x > 0 ? s[y * w + x - 1] : p, d = y < h - 1 ? s[(y + 1) * w + x] : p;
				int e0 = p, e1 = p, e2 = p, e3 = p;
				if (c == a && c != d && a != b) e0 = a;
				if (a == b && a != c && b != d) e1 = b;
				if (d == c && d != b && c != a) e2 = c;
				if (b == d && b != a && d != c) e3 = d;
				o[(y * 2) * W + x * 2] = e0;
				o[(y * 2) * W + x * 2 + 1] = e1;
				o[(y * 2 + 1) * W + x * 2] = e2;
				o[(y * 2 + 1) * W + x * 2 + 1] = e3;
			}
		return o;
	}

	/** Pixel-Art 4-fach vergrößern mit runden Kanten (für alle bestehenden Styles). */
	public static BufferedImage smooth(BufferedImage img) {
		if (img == null) return null;
		int w = img.getWidth(), h = img.getHeight();
		if (w * h > 128 * 128) return img;
		int[] s = img.getRGB(0, 0, w, h, null, 0, w);
		int[] o = scale2x(scale2x(s, w, h), w * 2, h * 2);
		BufferedImage out = new BufferedImage(w * 4, h * 4, BufferedImage.TYPE_INT_ARGB);
		out.setRGB(0, 0, w * 4, h * 4, o, 0, w * 4);
		return out;
	}

	/** Kleine Weichzeichnung (3x3) für Helligkeit und Kanten-Alpha. */
	static float[] blur(float[] a, int w, int h) {
		float[] o = new float[a.length];
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) {
				float s = 0, n = 0;
				for (int dy = -1; dy <= 1; dy++)
					for (int dx = -1; dx <= 1; dx++) {
						int xx = Math.max(0, Math.min(w - 1, x + dx)), yy = Math.max(0, Math.min(h - 1, y + dy));
						float k = dx == 0 && dy == 0 ? 4 : dx == 0 || dy == 0 ? 2 : 1;
						s += a[yy * w + xx] * k;
						n += k;
					}
				o[y * w + x] = s / n;
			}
		return o;
	}

	static double h(int x, int y, int s) {
		int n = x * 374761393 + y * 668265263 + s * 1442695041;
		n = (n ^ (n >>> 13)) * 1274126177;
		return ((n ^ (n >>> 16)) & 0x7fffffff) / (double) 0x7fffffff;
	}

	static double vn(double x, double y, int s) {
		int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
		double tx = x - xi, ty = y - yi;
		tx = tx * tx * (3 - 2 * tx);
		ty = ty * ty * (3 - 2 * ty);
		double a = h(xi, yi, s), b = h(xi + 1, yi, s), c = h(xi, yi + 1, s), d = h(xi + 1, yi + 1, s);
		return (a + (b - a) * tx) * (1 - ty) + (c + (d - c) * tx) * ty;
	}

	static double fbm(double x, double y, int s) {
		return (vn(x, y, s) * 0.5 + vn(x * 2, y * 2, s + 1) * 0.25 + vn(x * 4, y * 4, s + 2) * 0.125) / 0.875;
	}

	static int mix(int a, int b, double t) {
		t = Math.max(0, Math.min(1, t));
		return ((int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t) << 16) | ((int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t) << 8)
			| (int) ((a & 255) * (1 - t) + (b & 255) * t);
	}

	static int ramp(Mat m, double v) {
		v = Math.max(0, Math.min(1, v));
		return v < 0.5 ? mix(m.dark(), m.mid(), v * 2) : mix(m.mid(), m.light(), (v - 0.5) * 2);
	}

	public static BufferedImage render(Mat m, BufferedImage van) {
		if (van == null) return null;
		int w = van.getWidth(), h = van.getHeight();
		if (w > 256 || h > 1024) return null;
		int[] s = van.getRGB(0, 0, w, h, null, 0, w);
		// 4-fach mit runden Kanten
		int[] s2 = scale2x(s, w, h);
		int[] s4 = scale2x(s2, w * 2, h * 2);
		int W = w * 4, H = h * 4;
		float[] lum = new float[W * H], alpha = new float[W * H];
		for (int i = 0; i < s4.length; i++) {
			int c = s4[i];
			alpha[i] = ((c >>> 24) & 255) / 255f;
			lum[i] = (0.3f * ((c >> 16) & 255) + 0.59f * ((c >> 8) & 255) + 0.11f * (c & 255)) / 255f;
		}
		// Helligkeit weich machen (Pixel-Stufen verschwinden), Höhe = Helligkeit + Abstand zum Rand
		float[] hl = blur(blur(lum, W, H), W, H);
		float[] edge = blur(blur(alpha, W, H), W, H);
		// Helligkeitsbereich des Originals auf 0..1 strecken
		float lo = 1, hi = 0;
		for (int i = 0; i < hl.length; i++)
			if (alpha[i] > 0.5f) {
				lo = Math.min(lo, hl[i]);
				hi = Math.max(hi, hl[i]);
			}
		float span = Math.max(0.15f, hi - lo);
		BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
		int[] px = new int[W * H];
		double lx = -0.55, ly = -0.65, lz = 0.52; // Licht von oben links
		for (int y = 0; y < H; y++)
			for (int x = 0; x < W; x++) {
				int i = y * W + x;
				if (alpha[i] < 0.5f) continue;
				float v = (hl[i] - lo) / span;
				// Höhe: Mischung aus Helligkeit und Abstand zum Rand → abgerundete Form
				int xl = Math.max(0, x - 1), xr = Math.min(W - 1, x + 1), yu = Math.max(0, y - 1), yd = Math.min(H - 1, y + 1);
				double hx = ((hl[y * W + xr] - hl[y * W + xl]) * 0.7 + (edge[y * W + xr] - edge[y * W + xl]) * 1.6);
				double hy = ((hl[yd * W + x] - hl[yu * W + x]) * 0.7 + (edge[yd * W + x] - edge[yu * W + x]) * 1.6);
				double nx = -hx * 3, ny = -hy * 3, nz = 1;
				double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
				nx /= nl;
				ny /= nl;
				nz /= nl;
				double diff = Math.max(0, nx * lx + ny * ly + nz * lz);
				// Glanzpunkt (Blinn)
				double hx2 = lx, hy2 = ly, hz2 = lz + 1, hlen = Math.sqrt(hx2 * hx2 + hy2 * hy2 + hz2 * hz2);
				double spec = Math.pow(Math.max(0, (nx * hx2 + ny * hy2 + nz * hz2) / hlen), 28) * m.spec();
				// Spiegelung: weicher Himmel-/Boden-Streifen, wie bei poliertem Metall
				double ry = ny * 0.8 + (y / (double) H - 0.5) * 0.6;
				double refl = (0.5 + 0.5 * Math.tanh((-ry) * 5)) * m.refl();
				double base = 0.18 + v * 0.5 + diff * 0.42;
				double pat = 0;
				double fx = x / (double) W * 6, fy = y / (double) H * 6;
				switch (m.pattern()) {
					case 1 -> pat = (fbm(fx * 1.5, fy * 1.5, 3) - 0.5) * 0.25; // Glas-Tiefe
					case 2 -> pat = Math.pow(1 - Math.abs(fbm(fx * 2, fy * 2, 5) - 0.5) * 2, 18) * 0.5; // Eisadern
					case 3 -> pat = Math.pow(1 - Math.abs(fbm(fx * 1.6, fy * 1.6, 7) - 0.5) * 2, 10) * 0.9; // Lava-Adern
					case 5 -> pat = Math.sin((fx + fbm(fx, fy, 9) * 2.5) * 6) * 0.12; // Damast-Wellen
					case 6 -> pat = Math.pow(1 - Math.abs(Math.sin((fx + fbm(fx * 0.7, fy * 0.7, 11) * 3) * 2.2)), 16) * -0.45; // Marmor-Adern
					default -> {
					}
				}
				int col = ramp(m, base + pat * (m.pattern() == 3 ? 0 : 1));
				if (m.pattern() == 3) col = mix(col, 0xFFC84A, pat);
				if (m.pattern() == 4) { // Perlmutt: schillernde Farben je nach Winkel
					float hue = (float) ((nx * 0.6 + ny * 0.4 + fbm(fx, fy, 13) * 0.8) % 1.0 + 1) % 1f;
					col = mix(col, java.awt.Color.HSBtoRGB(hue, 0.35f, 1f) & 0xFFFFFF, 0.35);
				}
				if (m.pattern() == 7 && h(x / 2, y / 2, 17) > 0.975) col = mix(col, 0xFFFFFF, 0.85);
				if (m.pattern() == 7) col = mix(col, 0x8A4AE0, Math.max(0, fbm(fx, fy, 19) - 0.55) * 1.4);
				col = mix(col, m.light(), refl * 0.35);
				col = mix(col, 0xFFFFFF, Math.min(1, spec));
				// dunkler Rand (Umgebungs-Schatten) → wirkt plastisch
				double rim = 1 - Math.min(1, edge[i] * 1.25);
				col = mix(col, m.dark(), rim * 0.55);
				// Original-Details (dunkle Linien) leicht durchscheinen lassen
				if (lum[i] < lo + span * 0.2) col = mix(col, m.dark(), 0.35);
				int a = 255;
				if (m.pattern() == 1 || m.pattern() == 2) a = (int) (205 + 50 * Math.min(1, spec + v));
				// weiche Kante
				a = (int) (a * Math.min(1, (edge[i] - 0.35) / 0.3));
				if (a <= 8) continue;
				px[i] = (Math.min(255, a) << 24) | col;
			}
		out.setRGB(0, 0, W, H, px, 0, W);
		return out;
	}

	// ---------- Bunte Farben (wie bei Farb-Paketen: jede Textur in vielen Farben, mit echter Schattierung) ----------

	public record Tint(String name, int color, int dark, int light) {}

	public static final Tint[] TINTS = {
		new Tint("Rubinrot", 0xE0283A, 0x3A0408, 0xFFC0C4),
		new Tint("Korallenrot", 0xFF5A4A, 0x4A1008, 0xFFD8CC),
		new Tint("Orange", 0xFF8A1A, 0x4A1A00, 0xFFE0B0),
		new Tint("Bernstein", 0xFFB41A, 0x4A2A00, 0xFFF0C0),
		new Tint("Zitronengelb", 0xFFE83A, 0x4A3A00, 0xFFFCE0),
		new Tint("Limette", 0x9AE83A, 0x1A3A00, 0xEAFFD0),
		new Tint("Smaragdgrün", 0x2AC86A, 0x02301A, 0xC8FFE0),
		new Tint("Minze", 0x6AF0C0, 0x0A3A2A, 0xE0FFF4),
		new Tint("Türkis", 0x1AC8C0, 0x003A3A, 0xC8FFFA),
		new Tint("Himmelblau", 0x5AC0FF, 0x08243A, 0xE0F4FF),
		new Tint("Königsblau", 0x2A5AFF, 0x060E4A, 0xC8D8FF),
		new Tint("Indigo", 0x5A3AE0, 0x10063A, 0xD8CCFF),
		new Tint("Violett", 0x9A4AF0, 0x1E063A, 0xEAD4FF),
		new Tint("Magenta", 0xE03AD0, 0x3A0636, 0xFFD0F8),
		new Tint("Pink", 0xFF6AB0, 0x4A0A28, 0xFFE0F0),
		new Tint("Rosé", 0xF0A8C0, 0x4A2A36, 0xFFF0F6),
		new Tint("Pfirsich", 0xFFB890, 0x4A2414, 0xFFF4EA),
		new Tint("Lavendel", 0xC0A8F0, 0x2A2040, 0xF6F0FF),
		new Tint("Eisblau", 0xB8E8FF, 0x203A4A, 0xFFFFFF),
		new Tint("Schneeweiß", 0xF0F0F4, 0x5A5A66, 0xFFFFFF),
		new Tint("Silbergrau", 0xA0A4B0, 0x1E2028, 0xF4F6FA),
		new Tint("Schiefer", 0x5A6070, 0x0A0C12, 0xC8CCD8),
		new Tint("Mitternacht", 0x2A2A3A, 0x040408, 0x8A8AA8),
		new Tint("Schokobraun", 0x8A5030, 0x1E0C04, 0xE8C8A8),
	};

	public static Art.Design[] colorDesigns() {
		Art.Design[] out = new Art.Design[TINTS.length];
		for (int i = 0; i < TINTS.length; i++) {
			Tint t = TINTS[i];
			out[i] = new Art.Design(t.name(), "bunt farbe farben color " + t.name().toLowerCase(), t.color(), (GuiArt.Hd) (path, van) -> tint(t, van));
		}
		return out;
	}

	/** Färbt die Original-Textur um: Helligkeit bleibt (Schatten, Details), Farbe wird neu – dann 4-fach geglättet. */
	public static BufferedImage tint(Tint t, BufferedImage van) {
		if (van == null) return null;
		int w = van.getWidth(), h = van.getHeight();
		if (w > 512 || h > 1024) return null;
		int[] s = van.getRGB(0, 0, w, h, null, 0, w);
		float lo = 1, hi = 0;
		float[] lum = new float[s.length];
		for (int i = 0; i < s.length; i++) {
			int c = s[i];
			lum[i] = (0.3f * ((c >> 16) & 255) + 0.59f * ((c >> 8) & 255) + 0.11f * (c & 255)) / 255f;
			if ((c >>> 24) > 20) {
				lo = Math.min(lo, lum[i]);
				hi = Math.max(hi, lum[i]);
			}
		}
		float span = Math.max(0.2f, hi - lo);
		int[] o = new int[s.length];
		for (int i = 0; i < s.length; i++) {
			int a = s[i] >>> 24;
			if (a == 0) continue;
			double v = (lum[i] - lo) / span;
			v = 0.08 + v * 0.92;
			int col = v < 0.55 ? mix(t.dark(), t.color(), v / 0.55) : mix(t.color(), t.light(), (v - 0.55) / 0.45 * 0.85);
			o[i] = a << 24 | col;
		}
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		img.setRGB(0, 0, w, h, o, 0, w);
		return w * h <= 128 * 128 ? smooth(img) : img;
	}
}
