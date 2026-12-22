package net.henrysmod;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Block-Break-Animationen: malt jede Bruchart für einen beliebigen Fortschritt (0..1).
 * Minecraft mischt das Bild malnehmend mit dem Block (2 * Bild * Block): 1 = keine Änderung, 0 = schwarz, 2 = doppelt so hell.
 * Reines Java, damit man es auch ohne Spiel testen kann.
 */
public final class BreakArt {
	private BreakArt() {
	}

	/** glow = leuchtet und pulsiert beim Abbauen. */
	public record Style(String name, String info, boolean glow) {}

	public static final Style[] STYLES = {
		new Style("Minecraft", "Die normalen Risse von Minecraft", false),
		new Style("Echter Stein", "Natürliche Risse mit Tiefe und heller Bruchkante", false),
		new Style("Erdspalte", "Eine tiefe Spalte reißt den Block auseinander", false),
		new Style("Magmakern", "Glühende Lava drückt durch die Risse", true),
		new Style("Tiefkühler", "Frost kriecht vom Rand über den ganzen Block", false),
		new Style("Panzerglas", "Einschlag mit Splittern, die das Licht brechen", false),
		new Style("Bröckeln", "Stück für Stück bricht heraus", false),
		new Style("Papierbrand", "Verbrennt mit glühendem Rand zu Asche", true),
		new Style("Sternenstaub", "Löst sich in einen funkelnden Nachthimmel auf", true),
		new Style("Hochspannung", "Blitze schlagen durch den Block", true),
		new Style("Säurebad", "Giftgrüne Säure läuft herunter und frisst Löcher", true),
		new Style("Rostfraß", "Rost breitet sich aus und zerfrisst alles", false),
		new Style("Schaltkreis", "Leuchtende Leiterbahnen übernehmen den Block", true),
		new Style("Hexagon", "Sechsecke klappen nacheinander weg", true),
		new Style("Laserschnitt", "Glühende Schnitte zerlegen ihn in Würfel", true),
		new Style("Schwarzes Loch", "Die Mitte saugt den Block auf", true),
		new Style("Runensiegel", "Ein goldenes Siegel zeichnet sich und bricht", true),
		new Style("Kintsugi", "Feine Risse, gefüllt mit flüssigem Gold", true),
		new Style("Wurzeln", "Wurzeln und Blätter überwuchern den Block", false),
		new Style("Kirschblüte", "Überall gehen kleine Blüten auf", false),
		new Style("Schockwelle", "Druckwellen laufen durch und reißen ihn auf", true),
	};

	/** Bildgröße, Zwischenschritte von heil bis kaputt, Abbau-Stufen von Minecraft. */
	public static final int SIZE = 128, STEPS = 30, STAGES = 10;

	// ------------------------------------------------------------ Rechenhilfen

	private static float cl(float v) {
		return v < 0 ? 0 : Math.min(1, v);
	}

	/** Weicher Übergang von 0 (bei a) nach 1 (bei b). */
	private static float sm(float a, float b, float x) {
		float t = cl((x - a) / (b - a));
		return t * t * (3 - 2 * t);
	}

	private static float hash(int x, int y, int s) {
		int n = x * 374761393 + y * 668265263 + s * 1442695041;
		n = (n ^ (n >>> 13)) * 1274126177;
		return ((n ^ (n >>> 16)) & 0x7fffffff) / (float) 0x7fffffff;
	}

	private static float noise(float x, float y, int s) {
		int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
		float fx = x - xi, fy = y - yi;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		float a = hash(xi, yi, s), b = hash(xi + 1, yi, s), c = hash(xi, yi + 1, s), d = hash(xi + 1, yi + 1, s);
		return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
	}

	private static float fbm(float x, float y, int s) {
		return (noise(x, y, s) * 8 + noise(x * 2.1f, y * 2.1f, s + 1) * 4 + noise(x * 4.3f, y * 4.3f, s + 2) * 2 + noise(x * 8.7f, y * 8.7f, s + 3)) / 15f;
	}

	/** Zellen wie bei getrocknetem Boden: Abstand zur Kante, Zufallszahl der Zelle, Richtung zur Zellmitte. */
	private record Cell(float edge, float id, float cx, float cy) {}

	private static Cell cell(float x, float y, float n, int s) {
		x *= n;
		y *= n;
		int xi = (int) Math.floor(x), yi = (int) Math.floor(y), bi = 0, bj = 0;
		float best = 99, bx = 0, by = 0;
		for (int j = yi - 1; j <= yi + 1; j++) for (int i = xi - 1; i <= xi + 1; i++) {
			float px = i + 0.1f + 0.8f * hash(i, j, s), py = j + 0.1f + 0.8f * hash(i, j, s + 7), d = (px - x) * (px - x) + (py - y) * (py - y);
			if (d < best) {
				best = d;
				bx = px;
				by = py;
				bi = i;
				bj = j;
			}
		}
		float e = 99;
		for (int j = bj - 2; j <= bj + 2; j++) for (int i = bi - 2; i <= bi + 2; i++) {
			if (i == bi && j == bj) continue;
			float px = i + 0.1f + 0.8f * hash(i, j, s), py = j + 0.1f + 0.8f * hash(i, j, s + 7);
			float nx = px - bx, ny = py - by, l = (float) Math.sqrt(nx * nx + ny * ny);
			e = Math.min(e, (((px + bx) / 2 - x) * nx + ((py + by) / 2 - y) * ny) / l);
		}
		return new Cell(e / n, hash(bi, bj, s + 3), bx / n, by / n);
	}

	/** Farbe als Faktor pro Kanal (1 = unverändert). */
	private static float[] m(float r, float g, float b) {
		return new float[]{r, g, b};
	}

	private static float[] rgb(int c, float k) {
		return m((c >> 16 & 255) / 255f * k, (c >> 8 & 255) / 255f * k, (c & 255) / 255f * k);
	}

	private static void mix(float[] o, float[] c, float k) {
		k = cl(k);
		for (int i = 0; i < 3; i++) o[i] += (c[i] - o[i]) * k;
	}

	private static void mul(float[] o, float k) {
		for (int i = 0; i < 3; i++) o[i] *= k;
	}

	/** Linienstück, das ab at (über dt) von Anfang bis Ende wächst. */
	private record Seg(float x0, float y0, float x1, float y1, float at, float dt, float w) {}

	private static void walk(Random r, List<Seg> out, float x, float y, double ang, int steps, float len, float jitter, float branch, float t0, float dt, float w) {
		for (int i = 0; i < steps; i++) {
			ang += (r.nextDouble() - 0.5) * jitter;
			float nx = x + (float) Math.cos(ang) * len, ny = y + (float) Math.sin(ang) * len, ww = w * (1 - 0.7f * i / steps);
			out.add(new Seg(x, y, nx, ny, t0 + i * dt, dt, ww));
			if (r.nextFloat() < branch && steps - i > 2)
				walk(r, out, nx, ny, ang + (r.nextBoolean() ? 1 : -1) * (0.5 + r.nextDouble() * 0.7), (steps - i) * 2 / 3, len * 0.85f, jitter, branch * 0.5f, t0 + (i + 1) * dt, dt, ww * 0.7f);
			x = nx;
			y = ny;
		}
	}

	/** Leiterbahnen: nur gerade und schräge Stücke, am Ende ein Lötpunkt. */
	private static List<Seg> circuit() {
		Random r = new Random(5);
		List<Seg> o = new ArrayList<>();
		for (int k = 0; k < 14; k++) {
			float x = 0.5f + (r.nextInt(5) - 2) * 0.0625f, y = 0.5f + (r.nextInt(5) - 2) * 0.0625f, t = r.nextFloat() * 0.25f;
			int dir = r.nextInt(8);
			for (int i = 0; i < 6; i++) {
				int n = 1 + r.nextInt(3);
				float nx = x + (float) Math.signum(Math.round(Math.cos(dir * Math.PI / 4) * 2)) * n * 0.0625f, ny = y + (float) Math.signum(Math.round(Math.sin(dir * Math.PI / 4) * 2)) * n * 0.0625f;
				o.add(new Seg(x, y, nx, ny, t, 0.1f, 0.009f));
				t += 0.1f;
				x = nx;
				y = ny;
				dir = Math.floorMod(dir + r.nextInt(3) - 1, 8);
			}
			o.add(new Seg(x, y, x, y, t, 0.05f, 0.022f));
		}
		return o;
	}

	private static List<Seg> segs(int style) {
		List<Seg> o = new ArrayList<>();
		Random r = new Random(style * 131L);
		switch (style) {
			case 2 -> {
				walk(r, o, 0.5f, 0.5f, 0.5, 9, 0.085f, 1.1f, 0.35f, 0f, 0.085f, 0.055f);
				walk(r, o, 0.5f, 0.5f, 0.5 + Math.PI, 9, 0.085f, 1.1f, 0.35f, 0f, 0.085f, 0.055f);
			}
			case 5 -> {
				for (int i = 0; i < 13; i++) walk(r, o, 0.46f, 0.44f, i * Math.PI * 2 / 13 + r.nextDouble() * 0.3, 8, 0.1f, 0.25f, 0.12f, 0f, 0.07f, 0.007f);
			}
			case 9 -> {
				for (int i = 0; i < 6; i++) walk(r, o, 0.5f, 0.5f, i * Math.PI / 3 + r.nextDouble() * 0.6, 12, 0.055f, 1.9f, 0.35f, r.nextFloat() * 0.25f, 0.055f, 0.012f);
			}
			case 12 -> o.addAll(circuit());
			case 18 -> {
				for (int i = 0; i < 8; i++) walk(r, o, r.nextFloat(), i % 2 == 0 ? 1.02f : -0.02f, (i % 2 == 0 ? -1 : 1) * Math.PI / 2 + r.nextDouble() - 0.5, 13, 0.07f, 1.3f, 0.35f, r.nextFloat() * 0.2f, 0.055f, 0.026f);
			}
			default -> {
			}
		}
		return o;
	}

	/** Abstand zum Rand der schon gewachsenen Linien (negativ = drin). */
	private static float near(List<Seg> segs, float x, float y, float p) {
		float best = 9;
		for (Seg g : segs) {
			if (g.at >= p) continue;
			float grow = Math.min(1, (p - g.at) / g.dt), dx = (g.x1 - g.x0) * grow, dy = (g.y1 - g.y0) * grow, l = dx * dx + dy * dy;
			float t = l == 0 ? 0 : cl(((x - g.x0) * dx + (y - g.y0) * dy) / l), qx = g.x0 + dx * t - x, qy = g.y0 + dy * t - y;
			best = Math.min(best, (float) Math.sqrt(qx * qx + qy * qy) - g.w * Math.min(1, 0.35f + (p - g.at) * 1.6f));
		}
		return best;
	}

	// ------------------------------------------------------------ Bild

	/** Ganzes Bild für einen Fortschritt 0..1 als ARGB (128 = keine Änderung, durchsichtig = nichts). */
	public static int[] image(int style, float p) {
		int[] px = new int[SIZE * SIZE];
		List<Seg> segs = segs(style);
		for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
			float[] o = {1, 1, 1};
			paint(style, (x + 0.5f) / SIZE, (y + 0.5f) / SIZE, p, segs, o);
			int r = b(o[0]), g = b(o[1]), bl = b(o[2]);
			px[y * SIZE + x] = Math.abs(r - 128) + Math.abs(g - 128) + Math.abs(bl - 128) < 5 ? 0 : 0xFF000000 | r << 16 | g << 8 | bl;
		}
		return px;
	}

	private static int b(float v) {
		return Math.round(Math.max(0, Math.min(2, v)) * 127.5f);
	}

	/** Leuchten pulsieren lassen: alles Hellere schwankt, Dunkles bleibt. */
	public static int pulse(int argb, float k) {
		if (argb == 0) return 0;
		int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255, mx = Math.max(r, Math.max(g, b));
		if (mx <= 140) return argb;
		return 0xFF000000 | Math.min(255, Math.round(r * k)) << 16 | Math.min(255, Math.round(g * k)) << 8 | Math.min(255, Math.round(b * k));
	}

	private static float crack(float x, float y, float n, int s, float p, float w) {
		float wx = x + (fbm(x * 9, y * 9, s) - 0.5f) * 0.05f, wy = y + (fbm(x * 9 + 40, y * 9, s) - 0.5f) * 0.05f;
		float d = (float) Math.hypot(x - 0.5f, y - 0.5f), t = d * 0.95f + (noise(x * 5, y * 5, s + 9) - 0.5f) * 0.35f;
		return cell(wx, wy, n, s).edge() - w * cl((p - t) * 3f);
	}

	private static void paint(int style, float x, float y, float p, List<Seg> segs, float[] o) {
		float dx = x - 0.5f, dy = y - 0.5f, d = (float) Math.sqrt(dx * dx + dy * dy), an = (float) Math.atan2(dy, dx), grain = fbm(x * 26, y * 26, 77);
		switch (style) {
			case 1 -> { // Echter Stein
				float e = Math.min(crack(x, y, 4.2f, 11, p, 0.016f), crack(x, y, 8f, 31, p - 0.35f, 0.008f) + 0.001f);
				float l = Math.min(crack(x - 0.012f, y - 0.012f, 4.2f, 11, p, 0.016f), crack(x - 0.012f, y - 0.012f, 8f, 31, p - 0.35f, 0.008f) + 0.001f);
				boolean open = p > 0.02f;
				if (open) mix(o, m(1.4f, 1.38f, 1.34f), sm(0.004f, -0.003f, l) * 0.8f);
				mul(o, 1 - 0.28f * p * sm(0.045f, 0f, e) * (e < 0.045f ? 1 : 0));
				if (open) mix(o, m(0.1f, 0.09f, 0.09f), sm(0.003f, -0.004f, e));
			}
			case 2 -> { // Erdspalte
				float wob = (fbm(x * 14, y * 14, 5) - 0.5f) * 0.045f, e = near(segs, x + wob, y + wob, p * 1.05f), l = near(segs, x + wob - 0.02f, y + wob - 0.02f, p * 1.05f);
				mix(o, m(1.5f, 1.45f, 1.38f), sm(0.006f, -0.004f, l));
				mul(o, 1 - 0.35f * sm(0.07f, 0f, e));
				mix(o, m(0.05f + 0.25f * grain * sm(-0.03f, 0f, e), 0.05f + 0.22f * grain * sm(-0.03f, 0f, e), 0.05f + 0.2f * grain * sm(-0.03f, 0f, e)), sm(0.004f, -0.004f, e));
			}
			case 3 -> { // Magmakern
				float e = crack(x, y, 4.6f, 71, p * 1.1f, 0.026f), heat = sm(0.09f, 0f, e) * sm(0f, 0.25f, p * 1.1f - d * 0.95f);
				mul(o, 1 - 0.45f * p * sm(0.0f, 0.06f, e));
				mix(o, m(1.6f, 0.55f, 0.2f), heat * 0.75f);
				mix(o, m(2f, 0.85f + 0.5f * grain, 0.15f), sm(0.004f, -0.004f, e) * cl(p * 20));
				mix(o, m(2f, 1.8f, 0.8f), sm(-0.006f, -0.018f, e) * cl(p * 20));
				mix(o, m(2f, 1.2f, 0.4f), sm(0.30f * p, 0f, d) * p * 0.8f);
			}
			case 4 -> { // Tiefkühler
				float edge = Math.min(Math.min(x, 1 - x), Math.min(y, 1 - y)), needle = (float) Math.pow(Math.abs(Math.sin((x * 1.7 + y * 2.3 + fbm(x * 6, y * 6, 3)) * 17)), 3) * 0.10f;
				float f = sm(-0.02f, 0.05f, p * 0.72f - edge - (1 - needle * 6) * 0.10f - fbm(x * 9, y * 9, 8) * 0.12f);
				Cell c = cell(x, y, 7, 23);
				mix(o, m(1.15f + 0.3f * c.id(), 1.45f + 0.25f * c.id(), 1.75f), f * 0.85f);
				mix(o, m(1.95f, 2f, 2f), f * sm(0.010f, 0.002f, c.edge()) * 0.9f);
				mix(o, m(2f, 2f, 2f), 4 * f * (1 - f) * 0.9f);
			}
			case 5 -> { // Panzerglas
				float hx = x - 0.46f, hy = y - 0.44f, r = (float) Math.hypot(hx, hy), e = near(segs, x, y, p * 1.1f);
				float rg = 9;
				for (int k = 1; k <= 5; k++) {
					float R = k * 0.095f + 0.012f * (float) Math.sin(Math.atan2(hy, hx) * 6.5 + k * 2);
					if (p > k * 0.15f + 0.05f) rg = Math.min(rg, Math.abs(r - R) - 0.0035f);
				}
				Cell c = cell(x, y, 6, 90);
				if (r < p * 0.75f) mul(o, 0.82f + 0.42f * c.id());
				float ln = Math.min(e, rg);
				mix(o, m(0.45f, 0.5f, 0.55f), sm(0.016f, 0.004f, ln) * 0.8f);
				mix(o, m(1.9f, 2f, 2f), sm(0.004f, -0.002f, ln));
				mix(o, m(2f, 2f, 2f), sm(0.03f + 0.03f * p, 0.0f, r) * cl(p * 6));
			}
			case 6 -> { // Bröckeln
				float wx = x + (fbm(x * 12, y * 12, 41) - 0.5f) * 0.03f, wy = y + (fbm(x * 12, y * 12, 42) - 0.5f) * 0.03f;
				Cell c = cell(wx, wy, 5.5f, 61);
				float out = c.id() * 0.86f + 0.05f, k = sm(out - 0.02f, out + 0.03f, p);
				mix(o, m(0.45f, 0.45f, 0.45f), sm(0.010f, 0.002f, c.edge()) * cl(p * 5) * (1 - k));
				float side = (wx - c.cx() + wy - c.cy()) * 4;
				mix(o, m(0.24f + 0.22f * grain + 0.20f * side, 0.23f + 0.21f * grain + 0.19f * side, 0.23f + 0.2f * grain + 0.18f * side), k);
				mix(o, m(1.35f, 1.33f, 1.3f), k * sm(0.013f, 0.004f, c.edge()) * (side > 0.1f ? 1 : 0));
				mix(o, m(0.06f, 0.06f, 0.06f), k * sm(0.016f, 0.004f, c.edge()) * (side < -0.1f ? 1 : 0));
			}
			case 7 -> { // Papierbrand
				float v = fbm(x * 5, y * 5, 14) * 0.75f + d * 0.55f, k = p - (v - 0.2f) * 1.25f;
				mix(o, m(0.55f, 0.42f, 0.32f), sm(-0.16f, -0.02f, k));
				mix(o, m(0.10f + 0.16f * grain, 0.10f + 0.15f * grain, 0.10f + 0.15f * grain), sm(-0.01f, 0.03f, k));
				mix(o, m(2f, 0.75f, 0.12f), sm(0.035f, 0.005f, Math.abs(k)));
				mix(o, m(2f, 1.7f, 0.7f), sm(0.012f, 0.002f, Math.abs(k)));
				if (k > 0.05f) mix(o, m(1.8f, 0.5f, 0.1f), sm(0.80f, 0.92f, noise(x * 40, y * 40, 6)) * sm(0.35f, 0.05f, k));
			}
			case 8 -> { // Sternenstaub
				float k = p - (fbm(x * 4.5f, y * 4.5f, 52) * 0.8f + d * 0.45f - 0.17f) * 1.25f, in = sm(-0.01f, 0.04f, k), neb = fbm(x * 5 + 9, y * 5, 58);
				mix(o, m(0.16f + 0.7f * neb * neb, 0.10f + 0.25f * neb, 0.35f + 0.9f * neb), in);
				int gx = (int) (x * 18), gy = (int) (y * 18);
				float sx = (gx + 0.2f + 0.6f * hash(gx, gy, 3)) / 18f - x, sy = (gy + 0.2f + 0.6f * hash(gx, gy, 4)) / 18f - y, sr = (float) Math.hypot(sx, sy);
				if (hash(gx, gy, 5) > 0.55f) mix(o, m(2f, 2f, 2f), in * sm(0.011f, 0.003f, sr));
				mix(o, m(1.5f, 0.9f, 2f), sm(0.04f, 0f, Math.abs(k)) * 0.95f * cl(p * 8));
			}
			case 9 -> { // Hochspannung
				float e = near(segs, x, y, p * 1.1f);
				mul(o, 1 - 0.4f * p);
				mix(o, m(0.35f, 0.75f, 2f), sm(0.10f, 0f, e) * 0.75f);
				mix(o, m(0.8f, 1.7f, 2f), sm(0.022f, 0.002f, e));
				mix(o, m(2f, 2f, 2f), sm(0.004f, -0.004f, e));
			}
			case 10 -> { // Säurebad
				float col = (float) Math.floor(x * 11), run = p * (0.55f + 0.75f * hash((int) col, 0, 91)) * 1.15f, cx = (col + 0.5f) / 11f, wid = 0.046f;
				float body = sm(0.01f, -0.01f, y - run + (float) Math.pow(Math.abs(x - cx) / wid, 2) * 0.05f), film = sm(0.02f, -0.02f, y - p * 0.62f + fbm(x * 8, 2, 4) * 0.2f);
				float k = Math.max(body, film) * cl(p * 12);
				mix(o, m(0.45f + 0.3f * grain, 1.5f + 0.4f * grain, 0.25f), k * 0.9f);
				Cell c = cell(x, y, 8, 44);
				float hole = (float) Math.hypot(x - c.cx(), y - c.cy()) - 0.05f * cl(p * 1.6f - c.id() * 0.9f) * c.id();
				mix(o, m(1.4f, 2f, 0.7f), k * sm(0.012f, 0.002f, hole) * (c.id() > 0.25f ? 1 : 0));
				mix(o, m(0.08f, 0.22f, 0.05f), k * sm(0.002f, -0.005f, hole) * (c.id() > 0.25f ? 1 : 0));
			}
			case 11 -> { // Rostfraß
				float k = p * 1.02f - fbm(x * 6, y * 6, 21) * 1.2f + 0.08f, rust = sm(-0.05f, 0.10f, k), f = fbm(x * 18, y * 18, 25);
				mix(o, m(1.15f + 0.5f * f, 0.5f + 0.35f * f, 0.22f), rust * 0.92f);
				mix(o, m(0.45f, 0.22f, 0.12f), sm(0.10f, 0.20f, k) * sm(0.4f, 0.65f, f));
				float pit = sm(0.22f, 0.27f, k - (1 - f) * 0.10f);
				mix(o, m(0.07f, 0.05f, 0.05f), pit);
			}
			case 12 -> { // Schaltkreis
				float e = near(segs, x, y, p * 1.15f);
				mul(o, 1 - 0.55f * sm(1.0f, 0.2f, d / Math.max(0.05f, p * 0.9f)));
				mix(o, m(0.15f, 0.95f, 1.0f), sm(0.035f, 0f, e) * 0.6f);
				mix(o, m(0.35f, 2f, 1.8f), sm(0.003f, -0.003f, e));
				mix(o, m(1.7f, 2f, 2f), sm(-0.006f, -0.012f, e));
			}
			case 13 -> { // Hexagon
				float n = 7, hx = x * n, hy = y * n / 0.866f;
				int row = (int) Math.floor(hy);
				float best = 9, second = 9, bx = 0, by = 0;
				for (int j = row - 1; j <= row + 1; j++) for (int i = (int) hx - 1; i <= (int) hx + 1; i++) {
					float px = i + (Math.floorMod(j, 2) == 0 ? 0 : 0.5f) + 0.25f, py = (j + 0.5f) * 0.866f, q = (float) Math.hypot(px - x * n, py - y * n);
					if (q < best) {
						second = best;
						best = q;
						bx = px;
						by = py;
					} else second = Math.min(second, q);
				}
				float e = (second - best) / 2, t = (float) Math.hypot(bx / n - 0.5f, by / n - 0.5f) * 0.95f + hash(Math.round(bx * 2), Math.round(by * 2), 6) * 0.25f, k = cl((p - t) * 5);
				float shrink = sm(0.5f * k - 0.03f, 0.5f * k + 0.02f, e);
				if (k > 0) mix(o, m(0.07f, 0.09f, 0.16f), 1 - shrink);
				mix(o, m(0.4f, 1.3f, 2f), k > 0 && k < 1 ? sm(0.09f, 0.01f, Math.abs(e - 0.5f * k)) : 0);
				mix(o, m(0.2f, 0.7f, 1.5f), k > 0 ? sm(0.05f, 0.01f, e) * 0.9f : 0);
			}
			case 14 -> { // Laserschnitt
				float e = 9, head = 9;
				for (int k = 0; k < 6; k++) {
					boolean v = k % 2 == 0;
					float at = (k / 2 + 1) / 4f, run = cl(p * 6.6f - k * 0.95f), a = v ? y : x, q = Math.abs((v ? x : y) - at);
					if (k % 4 > 1) a = 1 - a;
					if (run <= 0) continue;
					if (a < run) e = Math.min(e, q);
					if (run < 1) head = Math.min(head, (float) Math.hypot(q, a - run));
				}
				mix(o, m(0.35f, 0.25f, 0.25f), sm(0.055f, 0.012f, e) * 0.7f);
				mix(o, m(2f, 0.35f, 0.15f), sm(0.022f, 0.004f, e));
				mix(o, m(2f, 1.7f, 1.2f), sm(0.007f, 0.001f, e));
				mix(o, m(2f, 1.2f, 0.8f), sm(0.10f, 0f, head));
				float f = cl(p * 5 - 4);
				mul(o, 1 - 0.5f * f * hash((int) (x * 4), (int) (y * 4), 8));
			}
			case 15 -> { // Schwarzes Loch
				float R = 0.04f + 0.36f * p, sw = (float) Math.sin(an * 3 + 9 * Math.log(d + 0.03) + 2) * 0.5f + 0.5f, pull = sm(R * 2.4f, R * 0.9f, d) * cl(p * 6);
				mix(o, m(0.35f + 0.3f * sw, 0.25f + 0.2f * sw, 0.55f + 0.5f * sw), pull * (0.55f + 0.45f * sw));
				mix(o, m(1.3f, 0.6f, 2f), sm(0.10f, 0f, Math.abs(d - R * 1.08f)) * (0.4f + 0.6f * sw) * cl(p * 6));
				mix(o, m(2f, 1.6f, 1.9f), sm(0.018f, 0.002f, Math.abs(d - R)) * cl(p * 6));
				mix(o, m(0f, 0f, 0f), sm(R + 0.004f, R - 0.008f, d) * cl(p * 6));
			}
			case 16 -> { // Runensiegel
				float turn = (an + (float) Math.PI) / (float) (Math.PI * 2), e = 9;
				float[] rs = {0.44f, 0.405f, 0.30f, 0.12f};
				for (int k = 0; k < 4; k++) if (((turn + k * 0.25f) % 1f) < p * 2.4f - k * 0.3f) e = Math.min(e, Math.abs(d - rs[k]) - 0.004f);
				for (int t = 0; t < 2; t++) {
					// zwei Dreiecke im inneren Ring
					double a = ((an + Math.PI / 2 + t * Math.PI) % (Math.PI * 2 / 3) + Math.PI * 2 / 3) % (Math.PI * 2 / 3) - Math.PI / 3;
					if (p > 0.35f + t * 0.12f) e = Math.min(e, Math.abs(d * (float) Math.cos(a) - 0.15f) - 0.004f + (d > 0.302f ? 9 : 0));
				}
				int g = (int) (turn * 18);
				float gx = (turn * 18 - g - 0.5f) * 0.12f, gy = d - 0.352f;
				if (g < (p * 2 - 0.4f) * 18 && Math.abs(gy) < 0.032f) {
					float h1 = hash(g, 1, 9), h2 = hash(g, 2, 9);
					e = Math.min(e, Math.min(Math.abs(gx - (h1 - 0.5f) * 0.05f), Math.min(Math.abs(gy - (h2 - 0.5f) * 0.05f) + (Math.abs(gx) > 0.028f ? 9 : 0), Math.abs(gx + gy * (h1 > 0.5f ? 1 : -1)))) - 0.003f);
				}
				mul(o, 1 - 0.35f * p);
				mix(o, m(1.4f, 0.9f, 0.25f), sm(0.03f, 0f, e) * 0.6f);
				mix(o, m(2f, 1.65f, 0.6f), sm(0.003f, -0.002f, e));
				if (p > 0.6f) mix(o, m(0.05f, 0.04f, 0.03f), sm(0.003f, -0.004f, crack(x, y, 4, 17, (p - 0.6f) * 2.5f, 0.016f)));
			}
			case 17 -> { // Kintsugi
				float e = crack(x, y, 3.4f, 103, p * 1.15f, 0.020f), l = crack(x - 0.007f, y - 0.007f, 3.4f, 103, p * 1.15f, 0.020f);
				boolean open = p > 0.02f;
				mul(o, 1 - 0.4f * sm(0.03f, 0.004f, e) * cl(p * 4));
				if (open) {
					mix(o, m(1.7f + 0.3f * grain, 1.15f + 0.35f * grain, 0.35f), sm(0.003f, -0.003f, e));
					mix(o, m(2f, 1.95f, 1.4f), sm(0.003f, -0.003f, e) * sm(-0.004f, 0.004f, l));
				}
			}
			case 18 -> { // Wurzeln
				float e = near(segs, x, y, p * 1.1f), sh = near(segs, x - 0.018f, y - 0.022f, p * 1.1f);
				mul(o, 1 - 0.55f * sm(0.012f, -0.006f, sh));
				mix(o, m(0.75f + 0.4f * grain + sm(-0.004f, -0.02f, e) * 0.35f, 0.5f + 0.3f * grain + sm(-0.004f, -0.02f, e) * 0.25f, 0.28f), sm(0.003f, -0.003f, e));
				for (int i = 0; i < segs.size(); i += 3) {
					Seg g = segs.get(i);
					float k = cl((p * 1.1f - g.at - 0.12f) * 5);
					if (k <= 0) continue;
					double a = i * 2.4;
					float lx = x - g.x1, ly = y - g.y1, u = (float) (lx * Math.cos(a) + ly * Math.sin(a)) / (0.065f * k), v = (float) (-lx * Math.sin(a) + ly * Math.cos(a)) / (0.065f * k);
					if (u < 0 || u > 1) continue;
					float half = 0.42f * (float) Math.sin(Math.PI * Math.pow(u, 0.8)), in = sm(0.05f, -0.05f, Math.abs(v) - half);
					mix(o, m(0.35f + 0.35f * u, 1.05f + 0.5f * u - (Math.abs(v) < 0.05f ? 0.4f : 0), 0.3f), in);
				}
			}
			case 19 -> { // Kirschblüte
				for (int i = 0; i < 17; i++) {
					float bx = 0.06f + 0.88f * hash(i, 1, 7), by = 0.06f + 0.88f * hash(i, 2, 7), k = sm(0, 1, cl((p * 1.15f - i / 17f) * 5)), R = (0.10f + 0.06f * hash(i, 3, 7)) * k;
					if (k <= 0) continue;
					float lx = x - bx, ly = y - by, r = (float) Math.hypot(lx, ly) / R;
					if (r > 1.6f) continue;
					double a = Math.atan2(ly, lx) + i + k;
					float pet = 0.55f + 0.45f * (float) Math.abs(Math.cos(a * 2.5)) - 0.12f * (float) Math.pow(Math.abs(Math.cos(a * 2.5)), 30);
					mul(o, 1 - 0.3f * sm(1.45f, 0.9f, (float) Math.hypot(lx - 0.012f, ly - 0.016f) / R));
					mix(o, m(1.95f, 1.15f + 0.6f * r, 1.5f + 0.4f * r), sm(0.05f, -0.05f, r - pet));
					mix(o, m(1.5f, 0.55f, 0.85f), sm(0.05f, -0.05f, r - pet) * sm(0.45f, 0.1f, r));
					mix(o, m(2f, 1.7f, 0.5f), sm(0.2f, 0.12f, r));
				}
			}
			case 20 -> { // Schockwelle
				float w = 0;
				for (int k = 0; k < 4; k++) {
					float R = (p * 1.5f - k * 0.28f) * 0.75f;
					if (R > 0) w += sm(0.055f, 0f, Math.abs(d - R)) * (d < R ? 1 : 0.6f);
				}
				float e = crack(x, y, 5, 57, p * 1.1f, 0.017f);
				mul(o, 1 - 0.3f * sm(p * 0.9f, p * 0.5f, d));
				if (p > 0.02f) mix(o, m(0.08f, 0.10f, 0.13f), sm(0.003f, -0.004f, e));
				mix(o, m(1.2f, 1.85f, 2f), w * 0.8f);
				mix(o, m(2f, 2f, 2f), sm(0.12f * cl(p * 4), 0f, d) * 0.9f);
			}
			default -> {
			}
		}
	}
}
