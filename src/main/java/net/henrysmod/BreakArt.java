package net.henrysmod;

import java.util.Arrays;
import java.util.Random;

/**
 * Block-Break-Animationen im Minecraft-Look: echte 16x16-Pixelbilder mit wenigen, harten Farben. Jede Bruchart wächst Pixel für Pixel.
 * Minecraft mischt das Bild malnehmend mit dem Block (2 * Bild * Block), die Farben hier sehen auf Stein also genau so aus wie angegeben.
 * Reines Java, damit man es auch ohne Spiel testen kann.
 */
public final class BreakArt {
	private BreakArt() {
	}

	/** glow = leuchtet und pulsiert beim Abbauen. */
	public record Style(String name, String info, boolean glow) {}

	public static final Style[] STYLES = {
		new Style("Minecraft", "Die normalen Risse von Minecraft", false),
		new Style("Tiefe Risse", "Wie Minecraft, nur dicker und mit heller Kante", false),
		new Style("Erdspalte", "Ein tiefer Spalt reißt den Block auseinander", false),
		new Style("Lava", "Lava läuft durch die Risse", true),
		new Style("Eis", "Eis wächst vom Rand über den Block", false),
		new Style("Glasbruch", "Zersplittert wie eine Glasscheibe", false),
		new Style("Bröckeln", "Stück für Stück fällt heraus", false),
		new Style("Feuer", "Brennt von unten nach oben ab", true),
		new Style("Endportal", "Die Sterne vom Endportal kommen durch", true),
		new Style("Blitz", "Blitze schlagen durch den Block", true),
		new Style("Schleim", "Grüner Schleim tropft herunter", false),
		new Style("Kupfer", "Läuft an wie altes Kupfer", false),
		new Style("Redstone", "Leitungen aus Redstone breiten sich aus", true),
		new Style("Amethyst", "Lila Kristalle wachsen heraus", false),
		new Style("Ziegel", "Zerfällt in einzelne Ziegel", false),
		new Style("Netherportal", "Lila Wirbel wie im Netherportal", true),
		new Style("Verzaubert", "Zeichen vom Zaubertisch erscheinen", true),
		new Style("Goldadern", "Risse voller Gold", true),
		new Style("Ranken", "Ranken wachsen über den Block", false),
		new Style("Kirschblüten", "Rosa Blüten gehen auf", false),
		new Style("TNT", "Explosion von der Mitte nach außen", true),
		new Style("Sculk", "Sculk breitet sich aus und leuchtet", true),
		new Style("Moos", "Moos überwuchert alles", false),
		new Style("Schnee", "Schneit langsam zu", false),
		new Style("Wasser", "Wasser läuft herunter", false),
		new Style("Creeper", "Ein Creeper schaut dich an", false),
		new Style("Regenbogen", "Bunte Risse in allen Farben", true),
		new Style("Diamant", "Diamanten brechen aus dem Block", true),
		new Style("Pixelstaub", "Pixel für Pixel verschwindet er", false),
		new Style("Spinnennetz", "Ein Netz spannt sich über den Block", false),
		new Style("Seelenfeuer", "Blaues Feuer aus dem Nether", true),
		new Style("Honig", "Goldener Honig läuft herunter", false),
	};

	/** Bildgröße wie bei Minecraft, Zwischenschritte von heil bis kaputt, Abbau-Stufen von Minecraft. */
	public static final int SIZE = 16, STEPS = 30, STAGES = 10;

	// ------------------------------------------------------------ Bild

	/** Ganzes Bild für einen Fortschritt 0..1 als ARGB (0 = nichts). */
	public static int[] image(int style, float p) {
		int[] o = new int[SIZE * SIZE];
		if (p > 0) paint(style, p, o);
		return o;
	}

	/** Leuchten pulsieren lassen: alles Hellere schwankt, Dunkles bleibt. */
	public static int pulse(int argb, float k) {
		if (argb == 0) return 0;
		int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255, mx = Math.max(r, Math.max(g, b));
		if (mx <= 140) return argb;
		return 0xFF000000 | Math.min(255, Math.round(r * k)) << 16 | Math.min(255, Math.round(g * k)) << 8 | Math.min(255, Math.round(b * k));
	}

	// ------------------------------------------------------------ Rechenhilfen

	private static final float NEVER = 9f;

	private static float hash(int x, int y, int s) {
		int n = x * 374761393 + y * 668265263 + s * 1442695041;
		n = (n ^ (n >>> 15)) * 0x85EBCA6B;
		n = (n ^ (n >>> 13)) * 0xC2B2AE35;
		return ((n ^ (n >>> 16)) & 0x7fffffff) / (float) 0x7fffffff;
	}

	/** Weiche Flecken, n Pixel groß. */
	private static float blob(int x, int y, float n, int s) {
		float u = x / n, v = y / n;
		int i = (int) Math.floor(u), j = (int) Math.floor(v);
		float fx = u - i, fy = v - j;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		float a = hash(i, j, s), b = hash(i + 1, j, s), c = hash(i, j + 1, s), d = hash(i + 1, j + 1, s);
		return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
	}

	private static boolean in(int x, int y) {
		return x >= 0 && y >= 0 && x < SIZE && y < SIZE;
	}

	private static void set(int[] o, int x, int y, int rgb) {
		if (in(x, y)) o[y * SIZE + x] = 0xFF000000 | rgb;
	}

	/** Nur auf noch freie Pixel. */
	private static void under(int[] o, int x, int y, int rgb) {
		if (in(x, y) && o[y * SIZE + x] == 0) o[y * SIZE + x] = 0xFF000000 | rgb;
	}

	private static int pick(int[] pal, int x, int y, int s) {
		return pal[Math.min(pal.length - 1, (int) (hash(x, y, s) * pal.length))];
	}

	/** Ein Riss läuft los, knickt ab und verzweigt sich; T merkt sich je Pixel, wann er dran ist. */
	private static void walk(Random r, float[] T, float x, float y, double a, int len, float t, float dt, double bend, float branch) {
		for (int i = 0; i < len; i++) {
			int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
			if (!in(xi, yi)) return;
			T[yi * SIZE + xi] = Math.min(T[yi * SIZE + xi], t);
			a += (r.nextDouble() - 0.5) * bend;
			x += (float) Math.cos(a);
			y += (float) Math.sin(a);
			t += dt;
			if (i > 1 && r.nextFloat() < branch) walk(r, T, x, y, a + (r.nextBoolean() ? 1 : -1) * (0.7 + r.nextDouble() * 0.6), (len - i) * 2 / 3, t + dt, dt * 1.15f, bend, branch * 0.5f);
		}
	}

	/** Risse von der Mitte nach außen. */
	private static float[] cracks(int seed, int arms, double bend, float branch) {
		Random r = new Random(seed);
		float[] T = new float[SIZE * SIZE];
		Arrays.fill(T, NEVER);
		double a0 = r.nextDouble() * 6;
		for (int i = 0; i < arms; i++) walk(r, T, 7 + r.nextFloat() * 2, 7 + r.nextFloat() * 2, a0 + i * Math.PI * 2 / arms + (r.nextDouble() - 0.5) * 0.5, 13, r.nextFloat() * 0.12f, 0.072f, bend, branch);
		return T;
	}

	/** Risse malen: Farben für die Mitte, die frische Spitze und den Rand (-1 = weglassen). */
	private static void lines(int[] o, float[] T, float p, int[] core, int tip, int[] rim, float rimFrom) {
		for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
			float t = T[y * SIZE + x];
			if (t <= p) set(o, x, y, tip >= 0 && p - t < 0.1f ? tip : pick(core, x, y, 5));
		}
		if (rim == null) return;
		for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
			if (T[y * SIZE + x] > p - rimFrom) continue;
			under(o, x + 1, y, pick(rim, x, y, 6));
			under(o, x, y + 1, pick(rim, x, y, 7));
			under(o, x - 1, y, pick(rim, x, y, 8));
			under(o, x, y - 1, pick(rim, x, y, 9));
		}
	}

	private static int[] c(int... v) {
		return v;
	}

	// ------------------------------------------------------------ Brucharten

	private static final String[] GLYPHS = {"###..#.#.#..", ".#.####.##.#", "#.#.#..#..#.", "##.#..###..#", "#..###..#.##", ".##.#.#..##.", "#.##.##.#.##"};
	private static final String[] CREEPER = {"........", "........", ".##..##.", ".##..##.", "...##...", "..####..", "..####..", "..#..#.."};
	private static final int[] RAINBOW = {0xF03A3A, 0xFF9A2A, 0xFFE63A, 0x5ADC4A, 0x3AC8F0, 0x4A6AF0, 0xB45AF0};

	private static void paint(int style, float p, int[] o) {
		switch (style) {
			case 1 -> {
				float[] T = cracks(41, 5, 0.9, 0.22f);
				lines(o, T, p, c(0x161616, 0x222222, 0x1C1C1C), 0x4A4A4A, null, 0);
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
					if (T[y * 16 + x] < p - 0.15f) {
						under(o, x + 1, y, hash(x, y, 3) < 0.5f ? 0x3C3C3C : 0x4C4C4C);
						under(o, x + 1, y + 1, 0xA4A4A4);
						under(o, x, y + 1, 0x989898);
					}
			}
			case 2 -> { // Erdspalte
				int[] mid = {5, 6, 6, 7, 6, 7, 8, 9, 8, 8, 9, 10, 9, 10, 10, 11};
				for (int y = 0; y < 16; y++) {
					float w = p * 1.25f * 5.2f - Math.abs(y - 7.5f) * 0.52f + (hash(y, 1, 4) - 0.5f) * 1.2f;
					if (w <= 0) continue;
					int l = mid[y] - (int) (w / 2), r = mid[y] + (int) ((w + 1) / 2);
					for (int x = l; x <= r; x++) set(o, x, y, x == l ? 0x3A3A3A : x == r ? 0x2A2A2A : hash(x, y, 2) < 0.25f ? 0x181818 : 0x0A0A0A);
					under(o, l - 1, y, 0x5C5C5C);
					under(o, r + 1, y, 0xB0B0B0);
				}
				float[] T = cracks(8, 3, 1.1, 0.1f);
				for (int i = 0; i < 256; i++) if (T[i] < p - 0.3f) under(o, i % 16, i / 16, 0x3A3A3A);
			}
			case 3 -> {
				lines(o, cracks(23, 5, 1.0, 0.25f), p, c(0xFF7A12, 0xFF9A1E, 0xFFC23A, 0xF25A0C), 0xFFF08A, c(0x7A2E16, 0x5A2414, 0x8E3A18), 0.12f);
				for (int i = 0; i < 5; i++) if (p > 0.45f + i * 0.1f) {
					int x = 5 + (int) (hash(i, 3, 1) * 6), y = 5 + (int) (hash(i, 4, 1) * 6);
					set(o, x, y, 0xFFE05A);
					set(o, x + 1, y, 0xFFB02A);
				}
			}
			case 4 -> { // Eis
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					float e = Math.min(Math.min(x, 15 - x), Math.min(y, 15 - y)), t = e * 0.095f + blob(x, y, 3, 12) * 0.35f + hash(x, y, 3) * 0.06f - 0.08f;
					if (t > p) continue;
					int d = Math.floorMod(x + y, 7);
					set(o, x, y, p - t < 0.07f ? 0xF4FCFF : d == 0 && hash(x / 3, y / 3, 5) < 0.6f ? 0xE2F2FF : pick(c(0x92BCF8, 0x9CC4FA, 0xA8CCFC, 0x86B0F0), x, y, 9));
				}
			}
			case 5 -> { // Glasbruch
				float[] T = new float[256];
				Arrays.fill(T, NEVER);
				Random r = new Random(6);
				for (int i = 0; i < 9; i++) walk(r, T, 7.5f, 7.5f, i * Math.PI * 2 / 9 + 0.3, 14, 0, 0.05f, 0.12, 0f);
				for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 9; i++) {
					double a = i * Math.PI * 2 / 9 + 0.3, b = a + Math.PI * 2 / 9, R = 3.4 + ring * 3.4 + (i % 2) * 0.7, Q = 3.4 + ring * 3.4 + ((i + 1) % 2) * 0.7;
					for (int k = 0; k <= 8; k++) {
						double u = k / 8.0, X = 7.5 + Math.cos(a) * R * (1 - u) + Math.cos(b) * Q * u, Y = 7.5 + Math.sin(a) * R * (1 - u) + Math.sin(b) * Q * u;
						if (in((int) Math.round(X), (int) Math.round(Y)) && X > 0 && Y > 0) {
							int q = (int) Math.round(Y) * 16 + (int) Math.round(X);
							T[q] = Math.min(T[q], 0.35f + ring * 0.27f + hash(i, ring, 3) * 0.2f);
						}
					}
				}
				lines(o, T, p, c(0xE8F8FC, 0xD2EAF2, 0xC0DEE8), 0xFFFFFF, null, 0);
				for (int i = 0; i < 256; i++) if (T[i] < p - 0.1f) under(o, i % 16 + 1, i / 16 + 1, 0x566468);
				for (int i = 0; i < 6; i++) if (p > 0.5f + i * 0.08f) for (int k = 0; k < 2; k++) under(o, 2 + (int) (hash(i, 1, 9) * 11) + k, 3 + (int) (hash(i, 2, 9) * 11) - k, 0xB4D4DE);
			}
			case 6 -> { // Bröckeln
				int[][] v = new int[13][];
				for (int i = 0; i < v.length; i++) v[i] = new int[]{(int) (hash(i, 1, 21) * 16), (int) (hash(i, 2, 21) * 16)};
				int[] id = new int[256];
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					float best = 999;
					for (int i = 0; i < v.length; i++) {
						float d = Math.abs(v[i][0] - x) + Math.abs(v[i][1] - y) + hash(x, y, 2) * 0.6f;
						if (d < best) {
							best = d;
							id[y * 16 + x] = i;
						}
					}
				}
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					int i = id[y * 16 + x];
					float t = 0.12f + 0.8f * ((i * 5) % 13) / 13f;
					boolean l = x == 0 || id[y * 16 + x - 1] != i, u = y == 0 || id[y * 16 - 16 + x] != i;
					if (p >= t) set(o, x, y, l || u ? 0x0C0C0C : hash(x, y, 4) < 0.3f ? 0x2E2E2E : 0x222222);
					else if (p >= t - 0.3f && (l && x > 0 || u && y > 0)) set(o, x, y, 0x444444);
				}
			}
			case 7 -> fire(o, p, c(0xFFF6A0, 0xFFD23A, 0xFF9A1A, 0xE8540E), c(0x1A1614, 0x241E1A, 0x120F0E, 0x2E2622), 0xD8480E);
			case 30 -> fire(o, p, c(0xE4FFFF, 0x8CF4F8, 0x36C8D8, 0x1A8A9E), c(0x1A1614, 0x2A211C, 0x120F0E, 0x33281F), 0x1EB0C4);
			case 8 -> { // Endportal
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					float t = (float) Math.hypot(x - 7.5, y - 7.5) * 0.085f + blob(x, y, 3, 31) * 0.3f - 0.12f;
					if (t > p) continue;
					float h = hash(x, y, 17);
					set(o, x, y, p - t < 0.06f ? 0x1E5A56 : h < 0.07f ? 0xD6FFF2 : h < 0.16f ? 0x4FC2A8 : h < 0.24f ? 0x2A7A8C : h < 0.30f ? 0x7A5AC8 : h < 0.55f ? 0x0C1C24 : 0x070F16);
				}
			}
			case 9 -> { // Blitze schlagen nacheinander von oben ein
				for (int i = 0; i < 5; i++) {
					float t = i * 0.17f, k = p - t;
					if (k <= 0) continue;
					int x = new int[]{8, 3, 13, 6, 11}[i], n = Math.min(16, (int) (k * 90));
					for (int y = 0; y < n; y++) {
						int go = hash(y / 2, i, 15) < 0.5f ? -1 : 1;
						set(o, x, y, k < 0.12f ? 0xFFFFFF : 0xD2F4FF);
						if (y % 3 != 0) x += go;
						set(o, x, y, k < 0.12f ? 0xFFFFFF : 0xEAFCFF);
						under(o, x + 1, y, 0x3C8CF0);
						under(o, x - 1, y, 0x2E6CC8);
					}
				}
			}
			case 10 -> drip(o, p, c(0x5CA84A, 0x68B854, 0x72C45C), 0xA4F08A, 0x34702A, 3);
			case 31 -> drip(o, p, c(0xF0A41E, 0xF6B22E, 0xFABE3E), 0xFFE68A, 0xB0640E, 11);
			case 24 -> drip(o, p, c(0x3458D4, 0x3E64DE, 0x2E4EC4), 0x86AEFF, 0x20389A, 19);
			case 11 -> { // Kupfer
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					float t = blob(x, y, 4, 9) * 1.05f + hash(x, y, 2) * 0.14f - 0.16f;
					if (t > p) continue;
					set(o, x, y, p - t < 0.08f ? 0xC87050 : p - t < 0.18f ? 0x8C8C68 : pick(c(0x4CA88C, 0x58B898, 0x62C6A4, 0x429880), x, y, 3));
				}
			}
			case 12 -> { // Redstone: gerade Leitungen mit Ecken
				float[] T = new float[256];
				Arrays.fill(T, NEVER);
				// Start, Ende (waagerecht oder senkrecht) und Beginn jeder Leitung
				int[][] w = {{0, 4, 15, 4, 0}, {4, 4, 4, 15, 20}, {11, 4, 11, 0, 26}, {4, 9, 14, 9, 40}, {9, 9, 9, 15, 52}, {14, 9, 14, 13, 66}, {4, 12, 0, 12, 52}, {7, 4, 7, 1, 45}, {7, 1, 3, 1, 62}, {9, 12, 12, 12, 74}};
				for (int[] q : w) {
					int n = Math.max(Math.abs(q[2] - q[0]), Math.abs(q[3] - q[1]));
					for (int i = 0; i <= n; i++) {
						int j = (q[1] + (q[3] - q[1]) * i / n) * 16 + q[0] + (q[2] - q[0]) * i / n;
						T[j] = Math.min(T[j], q[4] / 100f + i * 0.045f);
					}
				}
				lines(o, T, p, c(0xFF2A0E, 0xE01E08, 0xFF4422), 0xFFB09A, null, 0);
				for (int i = 0; i < 256; i++) if (T[i] < p - 0.08f && hash(i, 3, 3) < 0.55f) {
					under(o, i % 16 + 1, i / 16, 0x641008);
					under(o, i % 16, i / 16 + 1, 0x540C06);
				}
			}
			case 13 -> { // Amethyst: gezackte Kristalle
				for (int i = 0; i < 11; i++) {
					float k = (p * 1.2f - i * 0.085f) * 5;
					int cx = 1 + (int) (hash(i, 1, 14) * 14), cy = 2 + (int) (hash(i, 2, 14) * 13), R = Math.min(2 + i % 2, (int) k);
					if (k < 0.3f) continue;
					for (int y = -R - 1; y <= R + 1; y++) for (int x = -R; x <= R; x++) {
						if (Math.abs(x) + Math.max(0, Math.abs(y) - 1) > R) continue;
						set(o, cx + x, cy + y, x < 0 && y < 0 ? 0xFCDCFF : x <= 0 && y <= 0 ? 0xCFA0F8 : x < 0 ? 0xA678F0 : y < 0 ? 0x8658CC : 0x5E3A9A);
					}
				}
			}
			case 14 -> { // Ziegel
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					int row = y / 4, sx = x + (row % 2) * 4, col = sx / 8 % 2;
					float t = 0.42f + 0.5f * (((row * 2 + col) * 3 + 1) % 8) / 8f, line = hash(x / 2, y / 2, 5) * 0.32f;
					boolean gap = y % 4 == 3 || sx % 8 == 7;
					if (p >= t) set(o, x, y, y % 4 == 0 || sx % 8 == 0 ? 0x0E0E0E : hash(x, y, 1) < 0.2f ? 0x2C2C2C : 0x1E1E1E);
					else if (gap) {
						if (p > line) set(o, x, y, 0x2E2E2E);
					} else if (p > line + 0.1f && y % 4 == 0) set(o, x, y, 0xA2A2A2);
				}
			}
			case 15 -> { // Netherportal
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					double dx = x - 7.5, dy = y - 7.5, d = Math.hypot(dx, dy);
					if (d * 0.092 + hash(x, y, 6) * 0.08 > p * 1.08) continue;
					double w = Math.sin(Math.atan2(dy, dx) * 2 + d * 0.95 - p * 7) + (hash(x, y, 8) - 0.5) * 0.7;
					set(o, x, y, w > 0.95 ? 0xDCA8FF : w > 0.35 ? 0xA048F4 : w > -0.4 ? 0x7022D0 : 0x43109A);
				}
			}
			case 16 -> { // Zaubertisch-Zeichen
				int[][] at = {{6, 6}, {1, 1}, {11, 10}, {11, 1}, {1, 11}, {6, 11}, {6, 1}, {1, 6}, {11, 6}};
				for (int i = 0; i < at.length; i++) {
					String g = GLYPHS[i % GLYPHS.length];
					for (int k = 0; k < 12; k++) {
						float t = i * 0.095f + k * 0.008f;
						if (g.charAt(k) != '#' || p < t) continue;
						int x = at[i][0] + k % 3, y = at[i][1] + k / 3;
						set(o, x, y, p - t < 0.1f ? 0xFFF0FF : k % 2 == 0 ? 0xC87CFF : 0xA050F0);
					}
				}
			}
			case 17 -> lines(o, cracks(103, 5, 0.7, 0.16f), p, c(0xFDF55F, 0xFFE03A, 0xFAC02B), 0xFFFFE0, c(0x8A500F, 0x6E400C), 0.55f);
			case 18 -> { // Ranken von oben und von der Seite
				for (int i = 0; i < 7; i++) {
					int x = 1 + i * 2 + (int) (hash(i, 1, 2) * 2), n = (int) (p * 1.15f * (9 + hash(i, 2, 2) * 9) - hash(i, 3, 2) * 3);
					for (int y = 0; y < n; y++) {
						int xx = x + (int) Math.round(Math.sin(y * 0.7 + i * 2) * 0.8);
						set(o, xx, y, y == n - 1 ? 0x8CD84A : (y & 1) == 0 ? 0x3E7A22 : 0x4E9230);
						if (y % 3 == i % 3 && y < n - 1) {
							int s = (y / 3 + i) % 2 == 0 ? 1 : -1;
							set(o, xx + s, y, 0x6CB83C);
							under(o, xx + s, y + 1, 0x356A1C);
							if (hash(i, y, 8) < 0.5f) under(o, xx + 2 * s, y, 0x84CC4C);
						}
					}
				}
			}
			case 19 -> { // Kirschblüten
				for (int i = 0; i < 12; i++) {
					float k = (p * 1.1f - i * 0.08f) * 8;
					if (k <= 0) continue;
					int x = 1 + (int) (hash(i, 1, 37) * 14), y = 1 + (int) (hash(i, 2, 37) * 14), a = i % 2 == 0 ? 0xFFC8E6 : 0xF7A6D2, b = i % 2 == 0 ? 0xF08CC4 : 0xE070B0;
					under(o, x + 1, y + 2, 0x4A3A42);
					under(o, x + 2, y + 1, 0x4A3A42);
					set(o, x, y, k > 2 ? 0xFFE27A : 0xE070B0);
					if (k > 1) {
						set(o, x - 1, y, a);
						set(o, x + 1, y, b);
						set(o, x, y - 1, a);
						set(o, x, y + 1, b);
					}
					if (k > 2) {
						under(o, x - 1, y - 1, 0xFFE6F4);
						under(o, x + 1, y + 1, 0xC85A9C);
					}
				}
			}
			case 20 -> { // TNT
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					float d = (float) Math.hypot(x - 7.5, y - 7.5) + (hash(x, y, 3) - 0.5f) * 1.8f, k = p * 12.5f - d;
					if (k < 0) continue;
					set(o, x, y, k < 0.9f ? 0xFFFFFF : k < 1.9f ? 0xFFEE6A : k < 3f ? 0xFFA01E : k < 4.2f ? 0xE0480E : pick(c(0x2A2422, 0x1C1816, 0x38302C, 0x141110), x, y, 4));
				}
			}
			case 21 -> { // Sculk
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					float t = (float) Math.hypot(x - 6, y - 9) * 0.06f + blob(x, y, 4, 44) * 0.42f - 0.14f;
					if (t > p) continue;
					float h = hash(x, y, 12);
					set(o, x, y, p - t < 0.05f ? 0x1C7C8C : h < 0.06f ? 0x7CFCFF : h < 0.14f ? 0x29DFEB : h < 0.24f ? 0x0F6A78 : h < 0.6f ? 0x0C2A34 : 0x081B22);
				}
			}
			case 22 -> { // Moos
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					float t = blob(x, y, 3.4f, 58) * 0.75f + (15 - y) * 0.022f + hash(x, y, 1) * 0.1f - 0.1f;
					if (t > p) continue;
					set(o, x, y, p - t < 0.05f ? 0x46582A : hash(x, y, 7) < 0.1f ? 0x9CB850 : pick(c(0x5E7A2C, 0x6C8A32, 0x78983A, 0x54702A), x, y, 5));
				}
			}
			case 23 -> { // Schnee: legt sich von unten auf, oben liegt eine Decke
				for (int x = 0; x < 16; x++) {
					int up = Math.round(p * 17 - blob(x, 0, 3, 5) * 4), top = Math.round(p * 6 - blob(x, 9, 2.5f, 8) * 3);
					for (int y = 0; y < 16; y++) {
						boolean low = 15 - y < up, hi = y < top;
						if (!low && !hi) {
							if (hash(x, y, 91 + (int) (p * 8)) < 0.07f) set(o, x, y, 0xFFFFFF);
							continue;
						}
						set(o, x, y, low && 15 - y == up - 1 ? 0xFFFFFF : hi && y == top - 1 && !low ? 0xB4C8DC : pick(c(0xF0FAFC, 0xE4F0F6, 0xD8E6F0, 0xF8FFFF), x, y, 2));
					}
				}
			}
			case 25 -> { // Creeper
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					boolean face = CREEPER[y / 2].charAt(x / 2) == '#';
					float t = face ? 0.35f + hash(x / 2, y / 2, 3) * 0.45f : hash(x / 2, y / 2, 5) * 0.55f + hash(x, y, 5) * 0.25f;
					if (p >= t) set(o, x, y, face ? 0x0A120A : pick(c(0x4CB43E, 0x62C850, 0x3E9C34, 0x7ED86C, 0x54BC46), x / 2, y / 2, 6));
				}
			}
			case 26 -> { // Regenbogen
				float[] T = cracks(61, 7, 0.9, 0.2f);
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					if (T[y * 16 + x] > p) continue;
					int i = (int) Math.min(6, Math.hypot(x - 7.5, y - 7.5) * 0.75);
					set(o, x, y, p - T[y * 16 + x] < 0.05f ? 0xFFFFFF : RAINBOW[i]);
				}
				for (int i = 0; i < 256; i++) if (T[i] < p - 0.1f) under(o, i % 16 + 1, i / 16 + 1, 0x303030);
			}
			case 27 -> { // Diamant
				lines(o, cracks(19, 4, 1.0, 0.18f), p, c(0x1C1C1C, 0x2A2A2A, 0x242424), 0x4AEDD9, null, 0);
				for (int i = 0; i < 9; i++) {
					float k = p * 1.1f - 0.1f - i * 0.085f;
					if (k <= 0) continue;
					int x = 1 + (int) (hash(i, 1, 71) * 12), y = 1 + (int) (hash(i, 2, 71) * 12);
					set(o, x + 1, y, 0xE8FFFA);
					set(o, x, y + 1, 0x8CF8E8);
					set(o, x + 1, y + 1, 0x4AEDD9);
					if (k < 0.08f) continue;
					set(o, x + 2, y + 1, 0x2CC8C0);
					set(o, x + 1, y + 2, 0x20A8A8);
					set(o, x + 2, y, 0xA8FCF0);
					set(o, x + 2, y + 2, 0x146C70);
				}
			}
			case 28 -> { // Pixelstaub
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					float t = hash(x, y, 33) * 0.75f + (float) Math.hypot(x - 7.5, y - 7.5) * 0.02f;
					if (t <= p) set(o, x, y, p - t < 0.07f ? 0xC4C4C4 : hash(x, y, 34) < 0.3f ? 0x1A1A1A : 0x0C0C0C);
				}
			}
			case 29 -> { // Spinnennetz
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
					int dx = Math.abs(x - 8), dy = Math.abs(y - 8), m = Math.max(dx, dy), n = Math.min(dx, dy);
					boolean spoke = dx == dy || n == 0, ring = (m + (n + 1) / 2) % 4 == 3;
					float t = spoke ? m * 0.05f : 0.25f + (m + n / 2) * 0.055f + hash(x, y, 4) * 0.08f;
					if ((spoke || ring) && t <= p) set(o, x, y, spoke ? 0xF4F4F4 : 0xD0D0D0);
				}
				if (p > 0.8f) for (int[] q : new int[][]{{11, 4}, {12, 4}, {11, 5}, {12, 5}}) set(o, q[0], q[1], q[1] == 4 ? 0x8E1212 : 0x1A1210);
			}
			default -> {
			}
		}
	}

	/** Von unten verbrannt, an der Kante züngeln Flammen. */
	private static void fire(int[] o, float p, int[] flame, int[] ash, int ember) {
		for (int x = 0; x < 16; x++) {
			float h = p * 20 - 1.5f - blob(x, 3, 2.4f, 7) * 3.5f;
			int f = 2 + (int) (hash(x, (int) (p * 15), 6) * 3.4f);
			for (int y = 0; y < 16; y++) {
				float up = 15 - y - h;
				if (up >= f) continue;
				if (up >= 0) set(o, x, y, flame[Math.max(0, Math.min(3, (int) (up * 4 / f)))]);
				else set(o, x, y, up > -5 && hash(x, y, 9) < 0.22f ? ember : pick(ash, x, y, 10));
			}
		}
	}

	/** Zähe Flüssigkeit läuft in Bahnen herunter. */
	private static void drip(int[] o, float p, int[] pal, int light, int dark, int s) {
		for (int x = 0; x < 16; x++) {
			int len = Math.round(p * (11 + hash(x / 2, 1, s) * 10) - hash(x / 2, 2, s) * 3 - hash(x, 5, s) * 1.2f);
			for (int y = 0; y < Math.min(16, len); y++) {
				boolean tip = y == len - 1, gl = x % 2 == 0 && hash(x / 2, y / 3, s + 1) < 0.35f;
				set(o, x, y, tip ? dark : gl ? light : pick(pal, x, y, s));
			}
		}
	}
}
