package net.henrysmod;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Block-Break-Animationen: malt die 10 Abbau-Stufen (32x32) für jede Bruchart.
 * Minecraft mischt die Textur multiplikativ (2 * Bild * Block): Grau 128 = keine Änderung,
 * dunkler = Riss/Schatten, heller oder bunt = Leuchten. Durchsichtig = gar nichts.
 * Reines Java, damit man es auch ohne Spiel testen kann.
 */
public final class BreakArt {
	private BreakArt() {
	}

	public static final String[] NAMES = {
		"Minecraft", "Feine Risse", "Glas-Splitter", "Lava-Risse", "Frost", "Pixel-Zerfall", "Spinnennetz", "Wirbel",
		"Würfel-Zerfall", "Blitz", "Krallen", "Herzen", "Goldsterne", "Ringe", "Glitch", "Moos",
		"Ender", "Verbrennen", "Raster", "Diamant", "Explosion", "Innen & Außen"
	};

	public static final String[] INFO = {
		"Die normalen Risse von Minecraft", "Saubere, dünne Risse von der Mitte aus", "Splittert wie eine Glasscheibe",
		"Glühende Risse wie Magma", "Eiskristalle wachsen vom Rand rein", "Der Block zerfällt Pixel für Pixel",
		"Ein Netz spannt sich über den Block", "Eine dunkle Spirale dreht sich rein", "Kleine Würfel brechen heraus",
		"Elektrische Risse in Hellblau", "Drei Krallen-Schnitte", "Pinke Herzen platzen auf", "Funkelnde Goldsterne",
		"Ringe breiten sich aus", "Digitale Störstreifen", "Grünes Moos überwächst den Block",
		"Lila Ender-Funken", "Brennt vom Rand nach innen", "Punkte-Raster wird immer dichter",
		"Glänzende Diamant-Facetten", "Leuchtender Knall aus der Mitte", "Bricht von innen und außen gleichzeitig"
	};

	public static final int SIZE = 64, G = 32, STAGES = 10;
	private static final int N = 0x80;

	private static int gray(int v, int a) {
		v = Math.max(0, Math.min(255, v));
		return (a << 24) | (v << 16) | (v << 8) | v;
	}

	/** Abdunkeln: k = 0 nichts, 1 sehr dunkel. */
	private static int dark(float k) {
		return gray(Math.round(N * (1 - 0.88f * clamp(k))), 255);
	}

	/** Leuchten in Farbe: k = 0 neutral, 1 volle Farbe (bis doppelte Helligkeit). */
	private static int glow(int rgb, float k) {
		k = clamp(k);
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
		return 0xFF000000 | (Math.round(N + (r - N) * k) << 16) | (Math.round(N + (g - N) * k) << 8) | Math.round(N + (b - N) * k);
	}

	private static float clamp(float v) {
		return Math.max(0, Math.min(1, v));
	}

	private static float hash(int x, int y, int s) {
		int n = x * 374761393 + y * 668265263 + s * 1442695041;
		n = (n ^ (n >>> 13)) * 1274126177;
		return ((n ^ (n >>> 16)) & 0x7fffffff) / (float) 0x7fffffff;
	}

	/** Ein Riss-Stück: Linie mit Zeitpunkt, ab dem es sichtbar ist. */
	private record Seg(float x0, float y0, float x1, float y1, float at, float w) {}

	/** Verzweigte Risse von (cx, cy) aus; jedes Stück erscheint etwas später als das vorige. */
	private static List<Seg> cracks(long seed, float cx, float cy, int arms, int steps, float len, float jitter, float branch) {
		Random r = new Random(seed);
		List<Seg> out = new ArrayList<>();
		for (int a = 0; a < arms; a++) {
			double ang = a * Math.PI * 2 / arms + r.nextDouble() * 0.6;
			walk(r, out, cx, cy, ang, steps, len, jitter, branch, 0f, 1f / steps, 1.6f);
		}
		return out;
	}

	private static void walk(Random r, List<Seg> out, float x, float y, double ang, int steps, float len, float jitter, float branch, float t0, float dt, float w) {
		for (int i = 0; i < steps; i++) {
			ang += (r.nextDouble() - 0.5) * jitter;
			float nx = x + (float) Math.cos(ang) * len, ny = y + (float) Math.sin(ang) * len;
			out.add(new Seg(x, y, nx, ny, t0 + i * dt, Math.max(0.7f, w - i * 0.12f)));
			if (r.nextFloat() < branch && steps - i > 2)
				walk(r, out, nx, ny, ang + (r.nextBoolean() ? 1 : -1) * (0.6 + r.nextDouble() * 0.6), (steps - i) / 2, len * 0.85f, jitter, 0, t0 + (i + 1) * dt, dt, w * 0.7f);
			x = nx;
			y = ny;
		}
	}

	private static float distSeg(float px, float py, Seg s) {
		float dx = s.x1 - s.x0, dy = s.y1 - s.y0, l = dx * dx + dy * dy;
		float t = l == 0 ? 0 : clamp(((px - s.x0) * dx + (py - s.y0) * dy) / l);
		float qx = s.x0 + dx * t - px, qy = s.y0 + dy * t - py;
		return (float) Math.sqrt(qx * qx + qy * qy);
	}

	/** Abstand zum nächsten sichtbaren Riss (s = Fortschritt 0..1); [0] Abstand, [1] Breite. */
	private static float[] near(List<Seg> segs, float px, float py, float s) {
		float best = 99, w = 1;
		for (Seg g : segs) {
			if (g.at > s) continue;
			float d = distSeg(px, py, g);
			if (d < best) {
				best = d;
				w = g.w;
			}
		}
		return new float[]{best, w};
	}

	/** Zeichnet Stufe 0..9 der Bruchart als ARGB 64x64 (geglättet). */
	public static int[] stage(int style, int stage) {
		int[] px = new int[SIZE * SIZE];
		float s = (stage + 1) / (float) STAGES;
		float c = G / 2f;
		List<Seg> segs = switch (style) {
			case 1 -> cracks(11, c, c, 5, 7, 2.6f, 0.9f, 0.35f);
			case 2 -> cracks(22, c, c, 9, 6, 3f, 0.15f, 0.1f);
			case 3 -> cracks(33, c, c, 4, 8, 2.6f, 1.0f, 0.4f);
			case 9 -> cracks(99, c, c, 4, 9, 2.4f, 1.6f, 0.5f);
			case 6 -> cracks(66, c, c, 8, 7, 2.6f, 0.05f, 0f);
			case 19 -> cracks(19, c, c, 6, 6, 3f, 0.05f, 0f);
			case 21 -> cracks(121, c, c, 6, 5, 2.3f, 0.8f, 0.35f);
			default -> List.of();
		};
		// 64x64 mit 3x3 Unterabtastung: weiche, saubere Kanten statt Pixel-Treppen
		final int SS = 3;
		for (int oy = 0; oy < SIZE; oy++)
			for (int ox = 0; ox < SIZE; ox++) {
				int r = 0, gg = 0, bb = 0, k = 0;
				for (int sy = 0; sy < SS; sy++)
					for (int sx = 0; sx < SS; sx++) {
						float fx = (ox + (sx + 0.5f) / SS) * G / SIZE, fy = (oy + (sy + 0.5f) / SS) * G / SIZE;
						int q = sample(style, stage, s, c, segs, fx, fy, (int) fx, (int) fy);
						if ((q >>> 24) < 26) q = 0xFF808080;
						else k++;
						r += (q >> 16) & 255;
						gg += (q >> 8) & 255;
						bb += q & 255;
					}
				int n = SS * SS;
				px[oy * SIZE + ox] = k == 0 ? 0 : 0xFF000000 | (r / n) << 16 | (gg / n) << 8 | (bb / n);
			}
		return px;
	}

	private static int sample(int style, int stage, float s, float c, List<Seg> segs, float fx, float fy, int x, int y) {
		float dx = fx - c, dy = fy - c;
		float d = (float) Math.sqrt(dx * dx + dy * dy), ang = (float) Math.atan2(dy, dx);
		float h = hash(x, y, style);
		int out = 0;
		switch (style) {
			case 1 -> {
				float[] n = near(segs, fx, fy, s);
				if (n[0] < n[1] * 0.55f) out = dark(0.85f);
				else if (n[0] < n[1] * 0.55f + 1) out = dark(0.3f);
			}
			case 2 -> {
				float[] n = near(segs, fx, fy, s);
				// Ringe zwischen den Strahlen (wie bei Glas)
				boolean ring = false;
				for (int k = 1; k <= 3; k++) if (s > k * 0.25f && Math.abs(d - k * 4.6f) < 0.6f) ring = true;
				if (n[0] < 0.6f || ring) out = glow(0xFFFFFF, 0.9f);
				else if (n[0] < 1.4f) out = dark(0.45f);
				else if (d < 2 + s * 4) out = dark(0.25f);
			}
			case 3 -> {
				float[] n = near(segs, fx, fy, s);
				if (n[0] < n[1] * 0.5f) out = glow(0xFFE070, 1f);
				else if (n[0] < n[1] * 0.5f + 1.3f) out = glow(0xFF5A10, 0.85f);
				else if (n[0] < n[1] * 0.5f + 2.4f) out = dark(0.35f);
			}
			case 4 -> {
				float edge = Math.min(Math.min(fx, fy), Math.min(G - fx, G - fy));
				float grow = s * 14;
				float spike = (float) Math.abs(Math.sin((fx + fy * 0.7f) * 1.3f)) * 3 + h * 2;
				if (edge < grow - spike) out = glow(0xCFF2FF, 0.55f + 0.4f * (1 - edge / Math.max(1, grow)));
				else if (edge < grow - spike + 1) out = glow(0xFFFFFF, 0.95f);
			}
			case 5 -> {
				float bh = hash(x / 2, y / 2, 5);
				if (bh < s * 0.95f) out = bh < s - 0.35f ? dark(0.95f) : dark(0.55f);
			}
			case 6 -> {
				float[] n = near(segs, fx, fy, s);
				boolean ring = false;
				for (int k = 1; k <= 4; k++) if (s > k * 0.2f && Math.abs(d - k * 3.6f - (float) Math.sin(ang * 8) * 0.6f) < 0.5f) ring = true;
				if (n[0] < 0.55f || ring) out = glow(0xF4F4F4, 0.8f);
			}
			case 7 -> {
				float sp = (float) ((ang + Math.PI) / (Math.PI * 2) + d / 9f) % 1f;
				if (d < s * 23 && (sp < 0.22f || sp > 0.5f && sp < 0.56f)) out = dark(0.55f + 0.4f * (1 - d / 23f));
			}
			case 8 -> {
				int bx = x / 4, by = y / 4;
				float bh = hash(bx, by, 8);
				if (bh < s) {
					if (x % 4 == 0 || y % 4 == 0) out = dark(0.9f);
					else out = bh < s - 0.3f ? dark(0.7f) : dark(0.3f);
				}
			}
			case 9 -> {
				float[] n = near(segs, fx, fy, s);
				if (n[0] < 0.6f) out = glow(0xFFFFFF, 1f);
				else if (n[0] < 1.6f) out = glow(0x6AD8FF, 0.9f);
				else if (n[0] < 2.6f) out = glow(0x2A70FF, 0.4f);
			}
			case 10 -> {
				for (int k = 0; k < 3; k++) {
					float off = (k - 1) * 7f;
					float along = (fx + fy) / 2f, across = (fx - fy) / 1.41f - off;
					float lenK = clamp(s * 1.6f - k * 0.2f) * G;
					if (along < lenK && Math.abs(across) < 1.6f * (float) Math.sin(Math.PI * along / G) + 0.3f) out = dark(0.92f);
					else if (along < lenK && Math.abs(across) < 2.6f * (float) Math.sin(Math.PI * along / G) + 0.3f && out == 0) out = glow(0xFF4040, 0.5f);
				}
			}
			case 11 -> {
				for (int k = 0; k < 6; k++) {
					float hx = 5 + hash(k, 1, 11) * 22, hy = 5 + hash(k, 2, 11) * 22, hs = 1.5f + s * 4.5f * (0.6f + hash(k, 3, 11));
					if (k > s * 7) continue;
					float ux = (fx - hx) / hs, uy = -(fy - hy) / hs + 0.3f;
					float v = ux * ux + (float) Math.pow(uy - Math.sqrt(Math.abs(ux)), 2);
					if (v < 1) out = glow(v > 0.6f ? 0xFFFFFF : 0xFF4A9A, 0.95f);
				}
			}
			case 12 -> {
				for (int k = 0; k < 8; k++) {
					if (k > s * 9) continue;
					float sx = 4 + hash(k, 1, 12) * 24, sy = 4 + hash(k, 2, 12) * 24, r = 1.5f + s * 3.5f * (0.5f + hash(k, 3, 12));
					float ax = Math.abs(fx - sx), ay = Math.abs(fy - sy);
					if ((ax < 0.7f && ay < r) || (ay < 0.7f && ax < r) || ax + ay < r * 0.45f) out = glow(ax + ay < 1.2f ? 0xFFFFFF : 0xFFD23A, 1f);
				}
			}
			case 13 -> {
				for (int k = 0; k < 3; k++) {
					float rr = (s * 1.4f - k * 0.3f) * 22;
					if (rr > 0 && Math.abs(d - rr) < 0.9f) out = dark(0.8f);
					else if (rr > 0 && Math.abs(d - rr) < 1.8f && out == 0) out = glow(0xFFFFFF, 0.35f);
				}
			}
			case 14 -> {
				int row = y / 2;
				float rh = hash(row, stage, 14);
				if (rh < s * 0.8f) {
					int shift = (int) (hash(row, stage, 15) * 8);
					float xh = hash((x + shift) / 5, row, 16);
					if (xh < 0.5f + s * 0.4f) out = rh < 0.33f * s ? glow(0xFF3060, 0.9f) : rh < 0.6f * s ? glow(0x30E0FF, 0.9f) : dark(0.7f);
				}
			}
			case 15 -> {
				float blob = hash(x / 3, y / 3, 150) * 0.5f + hash(x / 6, y / 6, 151) * 0.5f;
				float edge = Math.min(Math.min(fx, fy), Math.min(G - fx, G - fy)) / 16f;
				float v = blob * 0.6f + (1 - edge) * 0.4f;
				if (v > 1 - s * 0.85f) out = h < 0.3f ? glow(0x9AE85A, 0.7f) : glow(0x3A9A2A, 0.65f);
			}
			case 16 -> {
				for (int k = 0; k < 14; k++) {
					if (k > s * 15) continue;
					float sx = hash(k, 1, 16) * G, sy = hash(k, 2, 16) * G;
					float dd = Math.abs(fx - sx) + Math.abs(fy - sy);
					if (dd < 1) out = glow(0xF0C0FF, 1f);
					else if (dd < 2.2f && out == 0) out = glow(0xA040FF, 0.8f);
				}
				if (out == 0 && d < s * 6 && h < 0.4f) out = dark(0.6f);
			}
			case 17 -> {
				float edge = Math.min(Math.min(fx, fy), Math.min(G - fx, G - fy));
				float burn = s * 15 + (hash(x / 2, y / 2, 17) - 0.5f) * 3;
				if (edge < burn - 1.6f) out = dark(0.9f);
				else if (edge < burn - 0.6f) out = glow(0xFF7A1A, 1f);
				else if (edge < burn) out = glow(0xFFD050, 0.8f);
			}
			case 18 -> {
				int cx2 = (x / 4) * 4 + 2, cy2 = (y / 4) * 4 + 2;
				float rr = s * 2.6f * (0.6f + 0.4f * (1 - (float) Math.hypot(cx2 - c, cy2 - c) / 23f));
				if (Math.hypot(fx - cx2, fy - cy2) < rr) out = dark(0.75f);
			}
			case 19 -> {
				float[] n = near(segs, fx, fy, s);
				float diamond = Math.abs(dx) + Math.abs(dy);
				if (n[0] < 0.6f) out = glow(0xFFFFFF, 0.95f);
				else if (diamond < s * 18) out = glow(((int) (ang * 3 / Math.PI) & 1) == 0 ? 0x5AF0E8 : 0x2AB8D0, 0.6f);
			}
			case 20 -> {
				float r = s * 20;
				if (d < r * 0.35f) out = glow(0xFFFFFF, s);
				else if (d < r * 0.7f) out = glow(0xFFD050, s * 0.9f);
				else if (d < r && h < 0.7f) out = glow(0xFF5A1A, 0.8f);
				else if (d < r + 1.5f && h < 0.5f) out = dark(0.6f);
			}
			case 21 -> {
				// von außen bröckelt der Rand weg, von innen reißen Risse auf – beides gleichzeitig
				float edge = Math.min(Math.min(fx, fy), Math.min(G - fx, G - fy));
				float erode = s * 9.5f + (hash(x / 2, y / 2, 21) - 0.5f) * 3f;
				float[] n = near(segs, fx, fy, s);
				if (edge < erode - 1.2f) out = dark(0.88f);
				else if (edge < erode) out = dark(0.45f);
				else if (n[0] < n[1] * 0.55f) out = dark(0.9f);
				else if (n[0] < n[1] * 0.55f + 0.9f) out = dark(0.35f);
				else if (d < s * 4.5f) out = dark(0.55f);
			}
			default -> {
			}
		}
		return out;
	}
}
