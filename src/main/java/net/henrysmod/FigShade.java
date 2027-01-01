package net.henrysmod;

/** Licht und Material der 3D-Figuren: Stoff, Leder, Haut, Metall, Glas und so weiter. Ohne Minecraft-Klassen, damit das Modellier-Werkzeug dasselbe Bild zeigt. */
public final class FigShade {
	public static final int CLOTH = 0, LEATHER = 1, SKIN = 2, METAL = 3, CHROME = 4, PLASTIC = 5, GLOW = 6, FUR = 7, BONE = 8, RUBBER = 9, SCALE = 10, CARBON = 11, EYE = 12;
	/** Je Material: matter Anteil, Glanz, Schärfe vom Glanz, Spiegelung, heller Rand, Muster. */
	private static final float[][] MAT = {
		{1, .05f, 8, 0, .22f, 1}, {1, .32f, 20, .03f, .22f, 2}, {1, .16f, 12, 0, .30f, 5}, {.42f, .75f, 34, .70f, .25f, 3}, {.10f, 1.3f, 110, 1.05f, .5f, 0}, {.92f, .55f, 60, .13f, .30f, 0}, {1, 0, 1, 0, 0, 0},
		{1, .07f, 6, 0, .45f, 4}, {1, .14f, 14, 0, .18f, 5}, {1, .22f, 12, .03f, .28f, 0}, {.95f, .45f, 26, .12f, .35f, 6}, {.8f, .6f, 40, .18f, .3f, 7}, {.8f, 1.4f, 160, .35f, .5f, 0}};
	/** Muster-Bild: 4 × 2 Felder, in jedem liegt das Muster doppelt, damit es ohne Naht weiterläuft. */
	public static final int TILE = 64, AW = TILE * 8, AH = TILE * 4;

	private FigShade() {
	}

	/** Vorberechnet, weil das für jeden Punkt in jedem Bild gebraucht wird: Glanz je Material und das weiche Auslaufen heller Stellen. */
	private static final int N = 4096, T = 1024;
	private static final float[][] POW = new float[MAT.length][N + 2];
	private static final byte[] TONE = new byte[T * 3 + 1];

	static {
		for (int k = 0; k < MAT.length; k++) for (int i = 1; i < N + 2; i++) POW[k][i] = (float) Math.pow(Math.min(1, i / (double) N), MAT[k][2]);
		for (int i = 0; i < TONE.length; i++) TONE[i] = (byte) soft(i / (float) T);
	}

	private static float step(float a, float b, float x) {
		float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}

	/** Gedachte Umgebung, die sich in Metall spiegelt: heller Himmel, dunkler Horizont, warmer Boden. */
	private static float env(float up, float side) {
		float sky = .50f + .42f * step(0, .9f, up) + .75f * step(.30f, .55f, up) * (1 - step(.62f, .86f, up)) * step(-.5f, .5f, side), ground = .30f - .18f * step(-.5f, 0, up);
		return ground + (sky - ground) * step(-.07f, .10f, up);
	}

	/**
	 * Farbe eines Punktes. n = Normale, v = Richtung zur Kamera, u = oben (alle Länge 1); ao = Verdeckung 0..1.
	 * Ergebnis 0xAARRGGBB.
	 */
	public static int shade(int rgb, int mat, float ao, float nx, float ny, float nz, float vx, float vy, float vz, float up) {
		float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
		if (mat == GLOW) return 0xFF000000 | rgb;
		float[] m = MAT[mat];
		// Hauptlicht von oben, leicht von der Kamera und von der Seite
		float sx = vz * up, sz = -vx * up, lx = vx * .42f + sx * .45f, ly = up * .80f + vy * .3f, lz = vz * .42f + sz * .45f, ll = (float) (1 / Math.sqrt(lx * lx + ly * ly + lz * lz));
		lx *= ll;
		ly *= ll;
		lz *= ll;
		float nu = ny * up, nl = nx * lx + ny * ly + nz * lz, nv = Math.max(0, nx * vx + ny * vy + nz * vz);
		float wrap = Math.max(0, (nl + .30f) / 1.30f), key = wrap * wrap * .30f + Math.max(0, nl) * .52f, amb = (.33f + .17f * nu) * ao * (.55f + .45f * ao);
		float shadow = .45f + .55f * ao, lr = amb * .96f + key * shadow * 1.04f, lg = amb + key * shadow, lb = amb * 1.10f + key * shadow * .95f;
		float cr = r * lr * m[0], cg = g * lg * m[0], cb = b * lb * m[0];
		float hx = lx + vx, hy = ly + vy, hz = lz + vz, hl = (float) (1 / Math.sqrt(hx * hx + hy * hy + hz * hz + 1e-6));
		float nh = Math.max(0, (nx * hx + ny * hy + nz * hz) * hl), sp = m[1] * POW[mat][Math.min(N, (int) (nh * N + .5f))] * shadow, f = 1 - nv, fr = f * f * f;
		if (m[3] > 0) {
			float k = 2 * (nx * vx + ny * vy + nz * vz), ru = (ny * k - vy) * up, rs = (nx * k - vx) * sx + (nz * k - vz) * sz;
			float e = env(ru, rs) * (.35f + .65f * ao) * m[3];
			// Metall färbt seine Spiegelung, Lack und Glas kaum
			float tint = mat == METAL || mat == CHROME ? 1 : .15f;
			cr += e * (r * tint + 1 - tint) * (.85f + .6f * fr);
			cg += e * (g * tint + 1 - tint) * (.85f + .6f * fr);
			cb += e * (b * tint + 1 - tint) * (.85f + .6f * fr);
			sp *= 1;
		}
		float rim = m[4] * fr * (.35f + .65f * Math.max(0, nu * .5f + .5f)) * ao, soft = mat == METAL ? .55f : .85f;
		cr += sp * (soft + (1 - soft) * r) + rim * (.30f + .7f * r);
		cg += sp * (soft + (1 - soft) * g) + rim * (.32f + .7f * g);
		cb += sp * (soft + (1 - soft) * b) + rim * (.38f + .7f * b);
		return 0xFF000000 | tone(cr) << 16 | tone(cg) << 8 | tone(cb);
	}

	/** Helle Stellen weich auslaufen lassen statt abzuschneiden. */
	private static int tone(float c) {
		return TONE[Math.max(0, Math.min(T * 3, (int) (c * T + .5f)))] & 255;
	}

	private static int soft(float c) {
		if (c > .72f) c = .72f + .28f * (1 - (float) Math.exp(-(c - .72f) / .28f));
		return Math.round(Math.max(0, Math.min(1, c)) * 255);
	}

	public static int tile(int mat) {
		return (int) MAT[mat][5];
	}

	/** Bildpunkte pro Muster-Wiederholung: wie groß das Muster auf der Figur ist (in Modell-Pixeln). */
	public static float size(int mat) {
		return switch (mat) {
			case CLOTH -> 1.5f;
			case LEATHER -> 2.4f;
			case METAL -> 5;
			case FUR -> 3;
			case SCALE -> 2.2f;
			case CARBON -> 1.2f;
			default -> 4;
		};
	}

	private static float hash(int x, int y, int s) {
		int h = (x & 63) * 374761393 + (y & 63) * 668265263 + s * 1274126177;
		h = (h ^ h >>> 13) * 1274126177;
		return ((h ^ h >>> 16) & 0xFFFF) / 65535f;
	}

	/** Weiches Rauschen, das sich nach 64 Punkten wiederholt. */
	private static float noise(float x, float y, int cells, int s) {
		float fx = x / TILE * cells, fy = y / TILE * cells;
		int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy);
		float u = fx - ix, v = fy - iy;
		u = u * u * (3 - 2 * u);
		v = v * v * (3 - 2 * v);
		int a = Math.floorMod(ix, cells), b = (a + 1) % cells, c = Math.floorMod(iy, cells), d = (c + 1) % cells;
		float p = hash(a, c, s), q = hash(b, c, s), r = hash(a, d, s), t = hash(b, d, s);
		return p + (q - p) * u + (r - p + (p - q - r + t) * u) * v;
	}

	/** Die Muster als Graustufen-Bild (0xFFgggggg). */
	public static int[] atlas() {
		int[] o = new int[AW * AH];
		for (int k = 0; k < 8; k++) for (int y = 0; y < TILE; y++) for (int x = 0; x < TILE; x++) {
			float n = noise(x, y, 16, k) * .5f + noise(x, y, 32, k + 9) * .5f, g;
			double P = Math.PI * 2 / TILE;
			switch (k) {
				case 1 -> {
					boolean over = ((x / 4) + (y / 4)) % 2 == 0;
					g = .90f + .10f * (float) Math.abs(Math.sin((over ? x : y) * P * 8)) - .07f * n;
				}
				case 2 -> g = .88f + .12f * step(.30f, .55f, noise(x, y, 13, 3)) - .08f * n;
				case 3 -> g = .92f + .08f * noise(x * .12f, y, 64, 4) - .05f * step(.80f, .90f, noise(x * .2f + y * .05f, y, 32, 5));
				case 4 -> g = .74f + .26f * noise(x + 4 * (float) Math.sin(y * P * 2), y * .14f, 32, 6) - .05f * n;
				case 5 -> g = .95f + .05f * noise(x, y, 32, 7) - .04f * noise(x, y, 8, 8);
				case 6 -> {
					float ry = y / 8f, rx = x / 8f + ((int) ry % 2) * .5f, dx = rx - (float) Math.floor(rx) - .5f, dy = ry - (float) Math.floor(ry), e = dx * dx * 3.2f + dy * dy;
					g = .72f + .28f * (1 - step(.55f, 1, e)) - .10f * (1 - dy);
				}
				case 7 -> g = ((x / 8) + (y / 8)) % 2 == 0 ? .84f + .16f * (x % 8) / 8f : .84f + .16f * (y % 8) / 8f;
				default -> g = .985f + .015f * n;
			}
			int c = Math.round(Math.max(0, Math.min(1, g)) * 255), px = 0xFF000000 | c << 16 | c << 8 | c;
			for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) o[(k / 4 * 2 + b) * TILE * AW + y * AW + (k % 4 * 2 + a) * TILE + x] = px;
		}
		return o;
	}
}
