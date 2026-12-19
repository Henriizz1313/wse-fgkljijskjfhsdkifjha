package net.henrysmod;

import java.util.stream.IntStream;

/**
 * Himmel als Funktion der Blickrichtung: daraus werden die 6 Seiten einer echten Skybox berechnet.
 * Vorgefertigte Himmel werden direkt pro Richtung gemalt (keine Nähte), eigene Bilder werden je nach Format
 * als 360°-Panorama, als Würfel-Kreuz oder als rundherum gelegtes Foto auf die Kugel projiziert.
 */
public final class SkyPresets {
	/** Farbe (ARGB) für die Blickrichtung (x, y, z), Länge 1. y = oben, -z = Norden, +x = Osten. */
	public interface Dir {
		int at(double x, double y, double z);
	}

	public record Preset(String name, boolean night, Dir fn) {}

	// ---------- Würfelseiten: 0 Nord, 1 Ost, 2 Süd, 3 West, 4 oben, 5 unten ----------
	public static final double[][] C = {{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
	public static final double[][] R = {{1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 0, -1}, {1, 0, 0}, {1, 0, 0}};
	public static final double[][] U = {{0, 1, 0}, {0, 1, 0}, {0, 1, 0}, {0, 1, 0}, {0, 0, 1}, {0, 0, -1}};

	private SkyPresets() {
	}

	/** Eine Würfelseite (n×n, ARGB, Zeile 0 = oben) berechnen; ss = Unterabtastung pro Achse. */
	public static int[] face(Dir fn, int f, int n, int ss) {
		int[] out = new int[n * n];
		double[] c = C[f], r = R[f], u = U[f];
		IntStream.range(0, n).parallel().forEach(j -> {
			for (int i = 0; i < n; i++) {
				if (ss <= 1) {
					out[j * n + i] = sample(fn, c, r, u, (i + 0.5) / n, (j + 0.5) / n);
				} else {
					int ra = 0, ga = 0, ba = 0;
					for (int sy = 0; sy < ss; sy++)
						for (int sx = 0; sx < ss; sx++) {
							int col = sample(fn, c, r, u, (i + (sx + 0.5) / ss) / n, (j + (sy + 0.5) / ss) / n);
							ra += (col >> 16) & 255;
							ga += (col >> 8) & 255;
							ba += col & 255;
						}
					int k = ss * ss;
					out[j * n + i] = 0xFF000000 | (ra / k) << 16 | (ga / k) << 8 | (ba / k);
				}
			}
		});
		return out;
	}

	private static int sample(Dir fn, double[] c, double[] r, double[] u, double s, double t) {
		double a = 2 * s - 1, b = 1 - 2 * t;
		double x = c[0] + a * r[0] + b * u[0], y = c[1] + a * r[1] + b * u[1], z = c[2] + a * r[2] + b * u[2];
		double l = Math.sqrt(x * x + y * y + z * z);
		return fn.at(x / l, y / l, z / l) | 0xFF000000;
	}

	/** Vorschau: ganzer Himmel rundherum (360°), Horizont im unteren Viertel. */
	public static int[] thumb(Dir fn, int w, int h) {
		int[] out = new int[w * h];
		double latTop = 1.25, latBot = -0.22;
		IntStream.range(0, h).parallel().forEach(j -> {
			double lat = latTop - (j + 0.5) / h * (latTop - latBot);
			double cy = Math.sin(lat), cl = Math.cos(lat);
			for (int i = 0; i < w; i++) {
				double lon = ((i + 0.5) / w - 0.5) * 2 * Math.PI;
				out[j * w + i] = fn.at(cl * Math.sin(lon), cy, -cl * Math.cos(lon)) | 0xFF000000;
			}
		});
		return out;
	}

	// ================= Eigene Bilder =================

	/** Welches Format hat ein Bild? */
	public static String kind(int w, int h) {
		double a = w / (double) h;
		if (Math.abs(a - 2) < 0.08) return "Panorama 360°";
		if (Math.abs(a - 4 / 3.0) < 0.06) return "Würfel-Kreuz";
		return "Foto rundherum";
	}

	/** Bild (ARGB-Pixel) als Himmel: Panorama, Würfel-Kreuz oder rundherum gelegtes Foto. */
	public static Dir fromImage(int[] px, int w, int h) {
		double a = w / (double) h;
		if (Math.abs(a - 2) < 0.08) return equirect(px, w, h);
		if (Math.abs(a - 4 / 3.0) < 0.06) return cross(px, w, h);
		return wrapped(px, w, h);
	}

	private static int bilinear(int[] px, int w, int h, double fx, double fy, boolean wrapX) {
		fx -= 0.5;
		fy -= 0.5;
		int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy);
		double tx = fx - x0, ty = fy - y0;
		int x1 = x0 + 1, y1 = y0 + 1;
		if (wrapX) {
			x0 = Math.floorMod(x0, w);
			x1 = Math.floorMod(x1, w);
		} else {
			x0 = Math.max(0, Math.min(w - 1, x0));
			x1 = Math.max(0, Math.min(w - 1, x1));
		}
		y0 = Math.max(0, Math.min(h - 1, y0));
		y1 = Math.max(0, Math.min(h - 1, y1));
		int c00 = px[y0 * w + x0], c10 = px[y0 * w + x1], c01 = px[y1 * w + x0], c11 = px[y1 * w + x1];
		int r = 0, out = 0xFF000000;
		for (int sh = 16; sh >= 0; sh -= 8) {
			double v0 = ((c00 >> sh) & 255) * (1 - tx) + ((c10 >> sh) & 255) * tx;
			double v1 = ((c01 >> sh) & 255) * (1 - tx) + ((c11 >> sh) & 255) * tx;
			r = (int) Math.round(v0 * (1 - ty) + v1 * ty);
			out |= Math.max(0, Math.min(255, r)) << sh;
		}
		return out;
	}

	/** 2:1-Panorama (equirektangulär): Mitte des Bildes = Norden. */
	private static Dir equirect(int[] px, int w, int h) {
		return (x, y, z) -> {
			double lon = Math.atan2(x, -z), lat = Math.asin(Math.max(-1, Math.min(1, y)));
			double fx = (lon / (2 * Math.PI) + 0.5) * w, fy = (0.5 - lat / Math.PI) * h;
			return bilinear(px, w, h, fx, fy, true);
		};
	}

	/** Würfel-Kreuz (4×3): mittlere Reihe West, Nord, Ost, Süd; oben/unten über Nord. */
	private static Dir cross(int[] px, int w, int h) {
		double fw = w / 4.0, fh = h / 3.0;
		// Feld-Position im Kreuz für jede Seite (Spalte, Zeile)
		int[][] cell = {{1, 1}, {2, 1}, {3, 1}, {0, 1}, {1, 0}, {1, 2}};
		return (x, y, z) -> {
			double[] d = {x, y, z};
			int best = 0;
			double bd = -2;
			for (int f = 0; f < 6; f++) {
				double v = d[0] * C[f][0] + d[1] * C[f][1] + d[2] * C[f][2];
				if (v > bd) {
					bd = v;
					best = f;
				}
			}
			double[] r = R[best], u = U[best];
			double s = ((d[0] * r[0] + d[1] * r[1] + d[2] * r[2]) / bd + 1) / 2;
			double t = (1 - (d[0] * u[0] + d[1] * u[1] + d[2] * u[2]) / bd) / 2;
			s = Math.max(0.5 / fw, Math.min(1 - 0.5 / fw, s));
			t = Math.max(0.5 / fh, Math.min(1 - 0.5 / fh, t));
			double fx = (cell[best][0] + s) * fw, fy = (cell[best][1] + t) * fh;
			return bilinear(px, w, h, fx, fy, false);
		};
	}

	/**
	 * Normales Foto: zweimal (einmal gespiegelt) rundherum gelegt, damit es keine Naht gibt.
	 * Oben geht es weich in die Farbe der obersten Bildzeile über, unten in die der untersten.
	 */
	private static Dir wrapped(int[] px, int w, int h) {
		double a = w / (double) h;
		double span = Math.min(Math.toRadians(150), Math.PI / a);
		double top = Math.min(1.45, 0.38 + span / 2), bot = top - span;
		int topAvg = rowAvg(px, w, h, 0, Math.max(1, h / 20));
		int botAvg = darken(rowAvg(px, w, h, h - Math.max(1, h / 20), h), 0.55);
		return (x, y, z) -> {
			double lon = Math.atan2(x, -z), lat = Math.asin(Math.max(-1, Math.min(1, y)));
			double s = ((lon + Math.PI / 2) / Math.PI % 2 + 2) % 2; // 0..2, Bildmitte = Norden
			double fx = (s < 1 ? s : 2 - s) * w;
			if (lat > top) {
				int edge = bilinear(px, w, h, fx, 0.5, false);
				return mix(edge, topAvg, smooth(0, 0.55, (lat - top) / Math.max(0.05, Math.PI / 2 - top)));
			}
			if (lat < bot) {
				int edge = bilinear(px, w, h, fx, h - 0.5, false);
				return mix(edge, botAvg, smooth(0, 1, (bot - lat) / 0.35));
			}
			double fy = (top - lat) / span * h;
			return bilinear(px, w, h, fx, fy, false);
		};
	}

	private static int rowAvg(int[] px, int w, int h, int y0, int y1) {
		long r = 0, g = 0, b = 0, n = 0;
		for (int y = y0; y < y1; y++)
			for (int x = 0; x < w; x += Math.max(1, w / 256)) {
				int c = px[y * w + x];
				r += (c >> 16) & 255;
				g += (c >> 8) & 255;
				b += c & 255;
				n++;
			}
		if (n == 0) return 0xFF000000;
		return 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
	}

	private static int darken(int c, double k) {
		return rgb(((c >> 16) & 255) / 255.0 * k, ((c >> 8) & 255) / 255.0 * k, (c & 255) / 255.0 * k);
	}

	// ================= Werkzeuge =================

	static int rgb(double r, double g, double b) {
		int ri = (int) Math.round(Math.max(0, Math.min(1, r)) * 255);
		int gi = (int) Math.round(Math.max(0, Math.min(1, g)) * 255);
		int bi = (int) Math.round(Math.max(0, Math.min(1, b)) * 255);
		return 0xFF000000 | ri << 16 | gi << 8 | bi;
	}

	static int mix(int a, int b, double t) {
		t = Math.max(0, Math.min(1, t));
		int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}

	static double smooth(double e0, double e1, double v) {
		double t = Math.max(0, Math.min(1, (v - e0) / (e1 - e0)));
		return t * t * (3 - 2 * t);
	}

	/** Farbe als double[3] (0..1). */
	static double[] c3(int hex) {
		return new double[]{((hex >> 16) & 255) / 255.0, ((hex >> 8) & 255) / 255.0, (hex & 255) / 255.0};
	}

	/** Farbverlauf nach Höhe: stops = {pos, 0xRRGGBB, pos, 0xRRGGBB, ...} (pos aufsteigend, -1..1). */
	static double[] grad(double y, double... stops) {
		int n = stops.length / 2;
		if (y <= stops[0]) return c3((int) stops[1]);
		for (int i = 0; i < n - 1; i++) {
			double p0 = stops[i * 2], p1 = stops[i * 2 + 2];
			if (y <= p1) {
				double t = (y - p0) / (p1 - p0);
				t = t * t * (3 - 2 * t);
				double[] a = c3((int) stops[i * 2 + 1]), b = c3((int) stops[i * 2 + 3]);
				return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
			}
		}
		return c3((int) stops[n * 2 - 1]);
	}

	static void add(double[] c, int hex, double k) {
		double[] a = c3(hex);
		c[0] += a[0] * k;
		c[1] += a[1] * k;
		c[2] += a[2] * k;
	}

	static void blend(double[] c, int hex, double k) {
		k = Math.max(0, Math.min(1, k));
		double[] a = c3(hex);
		c[0] += (a[0] - c[0]) * k;
		c[1] += (a[1] - c[1]) * k;
		c[2] += (a[2] - c[2]) * k;
	}

	static int out(double[] c) {
		return rgb(c[0], c[1], c[2]);
	}

	static double hash(int x, int y, int z, int s) {
		int h = x * 374761393 + y * 668265263 + z * 1274126177 + s * 982451653;
		h = (h ^ (h >>> 13)) * 1274126177;
		h ^= h >>> 16;
		return (h & 0x7FFFFFFF) / (double) 0x7FFFFFFF;
	}

	static double noise(double x, double y, double z, int s) {
		int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
		double fx = x - ix, fy = y - iy, fz = z - iz;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		fz = fz * fz * (3 - 2 * fz);
		double a = lerp(hash(ix, iy, iz, s), hash(ix + 1, iy, iz, s), fx);
		double b = lerp(hash(ix, iy + 1, iz, s), hash(ix + 1, iy + 1, iz, s), fx);
		double c = lerp(hash(ix, iy, iz + 1, s), hash(ix + 1, iy, iz + 1, s), fx);
		double d = lerp(hash(ix, iy + 1, iz + 1, s), hash(ix + 1, iy + 1, iz + 1, s), fx);
		return lerp(lerp(a, b, fy), lerp(c, d, fy), fz);
	}

	static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	static double fbm(double x, double y, double z, int oct, int s) {
		double sum = 0, amp = 0.5, norm = 0;
		for (int i = 0; i < oct; i++) {
			sum += noise(x, y, z, s + i * 31) * amp;
			norm += amp;
			amp *= 0.5;
			x *= 2.03;
			y *= 2.03;
			z *= 2.03;
		}
		return sum / norm;
	}

	/** Sterne: Punkte auf einem 3D-Gitter, je Zelle höchstens einer. */
	static double stars(double x, double y, double z, double scale, double prob, double sigma, int s) {
		double px = x * scale, py = y * scale, pz = z * scale;
		int ix = (int) Math.floor(px), iy = (int) Math.floor(py), iz = (int) Math.floor(pz);
		int nx = px - ix < 0.5 ? -1 : 1, ny = py - iy < 0.5 ? -1 : 1, nz = pz - iz < 0.5 ? -1 : 1;
		double best = 0, k = 1 / (2 * sigma * sigma);
		for (int a = 0; a < 2; a++)
			for (int b = 0; b < 2; b++)
				for (int c = 0; c < 2; c++) {
					int cx = ix + a * nx, cy = iy + b * ny, cz = iz + c * nz;
					if (hash(cx, cy, cz, s) > prob) continue;
					double ox = cx + 0.15 + 0.7 * hash(cx, cy, cz, s + 1);
					double oy = cy + 0.15 + 0.7 * hash(cx, cy, cz, s + 2);
					double oz = cz + 0.15 + 0.7 * hash(cx, cy, cz, s + 3);
					double d2 = (px - ox) * (px - ox) + (py - oy) * (py - oy) + (pz - oz) * (pz - oz);
					double br = hash(cx, cy, cz, s + 4);
					best = Math.max(best, Math.exp(-d2 * k) * (0.25 + 0.75 * br * br));
				}
		return best;
	}

	static double starField(double x, double y, double z, double density) {
		double v = stars(x, y, z, 260, 0.06 * density, 0.2, 11) * 0.9;
		v += stars(x, y, z, 90, 0.05 * density, 0.11, 23) * 1.4;
		v += stars(x, y, z, 35, 0.025 * density, 0.06, 37) * 1.8;
		return v;
	}

	static double[] norm(double x, double y, double z) {
		double l = Math.sqrt(x * x + y * y + z * z);
		return new double[]{x / l, y / l, z / l};
	}

	static double ang(double x, double y, double z, double[] s) {
		return Math.acos(Math.max(-1, Math.min(1, x * s[0] + y * s[1] + z * s[2])));
	}

	/** Wolken auf einer flachen Ebene über dir (wirken nach hinten kleiner, wie echte Wolken). */
	static double clouds(double x, double y, double z, double scale, double cover, double soft, int s, double stretch) {
		if (y <= 0.01) return 0;
		double k = scale / (y + 0.12);
		double v = fbm(x * k, z * k * stretch, 3.7, 6, s);
		double c = smooth(cover, cover + soft, v);
		return c * smooth(0.01, 0.12, y);
	}

	// ================= Vorgefertigte Himmel =================

	private static final double[] SUN_SET = norm(-1, 0.045, 0.12);
	private static final double[] SUN_GOLD = norm(-0.8, 0.2, -0.45);
	private static final double[] SUN_DAY = norm(0.35, 0.72, -0.6);
	private static final double[] SUN_DAWN = norm(1, 0.06, -0.15);
	private static final double[] SUN_RAINBOW = norm(-0.9, 0.22, 0.3);
	private static final double[] MOON = norm(0.4, 0.38, -0.82);
	private static final double[] MOON2 = norm(-0.3, 0.5, -0.8);
	private static final double[] PLANET = norm(0.55, 0.32, -0.77);
	private static final double[] SYN_SUN = norm(0, 0.13, -1);
	private static final double[] GALAXY = norm(0.35, 0.55, 0.75);

	static double[] below(double y, double[] c, int ground) {
		if (y >= 0) return c;
		double t = smooth(0, -0.25, y);
		double[] g = c3(ground);
		return new double[]{c[0] + (g[0] - c[0]) * t, c[1] + (g[1] - c[1]) * t, c[2] + (g[2] - c[2]) * t};
	}

	private static int starryNight(double x, double y, double z) {
		double[] c = grad(y, -1, 0x05060C, 0, 0x22305A, 0.12, 0x15204A, 0.45, 0x0A1030, 1, 0x04060F);
		double neb = fbm(x * 2.2, y * 2.2, z * 2.2, 5, 5);
		add(c, 0x2A3E8A, smooth(0.55, 0.85, neb) * 0.25 * smooth(-0.05, 0.3, y));
		add(c, 0xFFFFFF, starField(x, y, z, 1) * smooth(-0.02, 0.15, y));
		return out(c);
	}

	private static int milkyWay(double x, double y, double z) {
		double[] c = grad(y, -1, 0x020308, 0, 0x101634, 0.2, 0x070B1E, 1, 0x020309);
		double g = x * GALAXY[0] + y * GALAXY[1] + z * GALAXY[2];
		double dust = fbm(x * 3, y * 3, z * 3, 6, 9);
		double band = Math.exp(-Math.pow(g / (0.2 + 0.08 * dust), 2));
		double core = Math.exp(-Math.pow(g / 0.07, 2)) * smooth(0.35, 0.8, dust);
		double vis = smooth(-0.02, 0.2, y);
		add(c, 0x6C6A9E, band * (0.25 + 0.6 * dust) * vis);
		add(c, 0xE8C9A8, band * smooth(0.45, 0.9, fbm(x * 7, y * 7, z * 7, 5, 3)) * 0.45 * vis);
		double lane = Math.exp(-Math.pow((g - 0.02) / 0.035, 2)) * smooth(0.4, 0.75, fbm(x * 9, y * 9, z * 9, 4, 77));
		c[0] *= 1 - lane * 0.6;
		c[1] *= 1 - lane * 0.6;
		c[2] *= 1 - lane * 0.55;
		add(c, 0xFFFFFF, starField(x, y, z, 1 + band * 3 + core * 2) * vis);
		return out(c);
	}

	private static int aurora(double x, double y, double z) {
		double[] c = grad(y, -1, 0x03060A, 0, 0x0E2236, 0.25, 0x071424, 1, 0x030812);
		double hl = Math.sqrt(x * x + z * z) + 1e-6;
		double qx = x / hl * 2.2, qz = z / hl * 2.2;
		double base = 0.18 + 0.12 * (fbm(qx * 0.8, 0, qz * 0.8, 3, 41) - 0.5) * 2;
		double rib = smooth(0.42, 0.7, fbm(qx * 1.3, 1.7, qz * 1.3, 4, 42));
		double rays = 0.6 + 0.4 * fbm(qx * 9, 0.3, qz * 9, 3, 43);
		double v = y - base;
		double prof = v < 0 ? Math.exp(-Math.pow(v / 0.03, 2)) : Math.exp(-v / 0.22);
		double a = rib * rays * prof * smooth(0, 0.08, y);
		double top = smooth(0, 0.3, v);
		double[] col = {0.15 + 0.5 * top, 1.0 - 0.55 * top, 0.45 + 0.5 * top};
		c[0] += col[0] * a * 1.1;
		c[1] += col[1] * a * 1.1;
		c[2] += col[2] * a * 1.1;
		add(c, 0xFFFFFF, starField(x, y, z, 1) * smooth(0, 0.2, y) * (1 - a));
		return out(below(y, c, 0x05080C));
	}

	private static int sunset(double x, double y, double z) {
		double hl = Math.sqrt(x * x + z * z) + 1e-6;
		double k = ((x / hl) * SUN_SET[0] + (z / hl) * SUN_SET[2] + 1) / 2;
		double[] warm = grad(y, -1, 0x1A0E16, 0, 0xFF9A48, 0.06, 0xF4685E, 0.22, 0x9B4A8C, 0.5, 0x3A2C6A, 1, 0x161A3E);
		double[] cool = grad(y, -1, 0x120C18, 0, 0xC06A8A, 0.08, 0x8A5A9A, 0.3, 0x4A3A7E, 0.6, 0x252656, 1, 0x12153A);
		double[] c = {cool[0] + (warm[0] - cool[0]) * k * k, cool[1] + (warm[1] - cool[1]) * k * k, cool[2] + (warm[2] - cool[2]) * k * k};
		double a = ang(x, y, z, SUN_SET);
		add(c, 0xFFB46A, Math.exp(-a * 4) * 0.55);
		add(c, 0xFFE2B0, Math.exp(-a * 22) * 0.9);
		double cl = clouds(x, y, z, 0.9, 0.5, 0.25, 51, 3.5) * (1 - smooth(0.35, 0.7, y));
		int lit = mix(0x6A3A6E, 0xFF8A5A, k * k);
		blend(c, mix(lit, 0xFFD8A0, Math.exp(-a * 3) * 0.7), cl * 0.85);
		double disc = 1 - smooth(0.028, 0.034, a);
		blend(c, 0xFFF4D8, disc);
		return out(below(y, c, 0x1A0E16));
	}

	private static int golden(double x, double y, double z) {
		double[] c = grad(y, -1, 0x2A1E10, 0, 0xFFD9A0, 0.1, 0xF2C27A, 0.3, 0x9EB8D8, 1, 0x4F7FC0);
		double a = ang(x, y, z, SUN_GOLD);
		add(c, 0xFFC870, Math.exp(-a * 3.5) * 0.5);
		add(c, 0xFFF0C8, Math.exp(-a * 25) * 0.9);
		double cl = clouds(x, y, z, 1.1, 0.55, 0.16, 61, 1.3);
		double sh = fbm(x * 9, y * 9, z * 9, 3, 62);
		int lit = mix(0xFFE0B0, 0xF5A86A, sh);
		blend(c, mix(lit, 0xFFF6E0, Math.exp(-a * 4)), cl * 0.9);
		blend(c, 0xFFFBEA, 1 - smooth(0.03, 0.036, a));
		return out(below(y, c, 0x2A1E10));
	}

	private static int clearDay(double x, double y, double z) {
		double[] c = grad(y, -1, 0x6E8AA6, 0, 0xD6EBFF, 0.12, 0x9ACBFF, 0.45, 0x5E9EF0, 1, 0x2F6FD6);
		double a = ang(x, y, z, SUN_DAY);
		add(c, 0xFFF6DA, Math.exp(-a * 5) * 0.35);
		add(c, 0xFFFFFF, Math.exp(-a * 30) * 0.8);
		double cl = clouds(x, y, z, 1.2, 0.55, 0.13, 71, 1.0);
		if (cl > 0) {
			double k = 1.2 / (y + 0.12);
			double d0 = fbm(x * k, z * k, 3.7, 6, 71);
			double d1 = fbm(x * k + SUN_DAY[0] * 0.08, z * k + SUN_DAY[2] * 0.08, 3.7, 6, 71);
			double shade = Math.max(0, Math.min(1, 0.78 + (d0 - d1) * 6));
			blend(c, mix(0x8E9CB4, 0xFFFFFF, shade), cl * 0.95);
		}
		blend(c, 0xFFFFF4, 1 - smooth(0.03, 0.036, a));
		return out(below(y, c, 0x6E8AA6));
	}

	private static int cloudSea(double x, double y, double z) {
		double[] c = grad(y, -1, 0x30384A, 0, 0xF2C8A0, 0.15, 0x8EA8CC, 0.5, 0x4C6EA8, 1, 0x2A3F70);
		double a = ang(x, y, z, SUN_GOLD);
		add(c, 0xFFC890, Math.exp(-a * 3) * 0.45);
		double cl = clouds(x, y, z, 0.7, 0.4, 0.3, 81, 1.6);
		double sh = fbm(x * 6, y * 6, z * 6, 4, 82);
		int lit = mix(mix(0x3C4258, 0x9A9AB4, sh), 0xFFD0A0, Math.exp(-a * 2.5) * 0.8);
		blend(c, lit, cl);
		blend(c, 0xFFF0D0, (1 - smooth(0.035, 0.045, a)) * (1 - cl * 0.8));
		return out(below(y, c, 0x30384A));
	}

	private static int pastel(double x, double y, double z) {
		double[] c = grad(y, -1, 0xE8C6D8, 0, 0xFFD8EA, 0.2, 0xEACBFF, 0.55, 0xC4D6FF, 1, 0xA8DAFF);
		double cl = clouds(x, y, z, 0.9, 0.5, 0.25, 91, 1.4);
		double t = fbm(x * 4, y * 4, z * 4, 3, 92);
		blend(c, mix(0xFFFFFF, 0xFFE0F0, t), cl * 0.85);
		add(c, 0xFFFFFF, stars(x, y, z, 70, 0.02, 0.1, 93) * 0.6 * smooth(0.3, 0.8, y));
		return out(below(y, c, 0xE8C6D8));
	}

	private static int galaxy(double x, double y, double z) {
		double[] c = grad(y, -1, 0x05020C, 0, 0x1A0B33, 0.5, 0x0B0620, 1, 0x05020F);
		double wx = fbm(x * 1.5, y * 1.5, z * 1.5, 4, 101), wy = fbm(x * 1.5 + 5, y * 1.5, z * 1.5, 4, 102);
		double n1 = fbm(x * 2.2 + wx * 1.8, y * 2.2 + wy * 1.8, z * 2.2, 6, 103);
		double n2 = fbm(x * 3.1 - wy * 1.5, y * 3.1, z * 3.1 + wx * 1.5, 6, 104);
		add(c, 0x9B3CF0, smooth(0.45, 0.8, n1) * 0.8);
		add(c, 0xF04CA8, smooth(0.55, 0.85, n2) * 0.6);
		add(c, 0x3C7CF0, smooth(0.5, 0.8, (n1 + n2) / 2) * 0.35);
		double dark = smooth(0.55, 0.75, fbm(x * 5, y * 5, z * 5, 5, 105));
		c[0] *= 1 - dark * 0.5;
		c[1] *= 1 - dark * 0.5;
		c[2] *= 1 - dark * 0.45;
		add(c, 0xFFFFFF, starField(x, y, z, 1.4));
		return out(c);
	}

	private static int bloodMoon(double x, double y, double z) {
		double[] c = grad(y, -1, 0x0A0204, 0, 0x4A0C12, 0.15, 0x2A0610, 0.6, 0x12030A, 1, 0x070106);
		double a = ang(x, y, z, MOON);
		add(c, 0xC0202A, Math.exp(-a * 5) * 0.45);
		add(c, 0xFF5040, Math.exp(-a * 20) * 0.4);
		double r = 0.085;
		if (a < r + 0.01) {
			double crater = fbm(x * 40, y * 40, z * 40, 4, 111);
			double limb = Math.sqrt(Math.max(0, 1 - (a / r) * (a / r)));
			int moon = mix(0x7A1410, 0xE04830, 0.35 + 0.65 * limb);
			moon = mix(moon, 0x5A0C0C, smooth(0.5, 0.75, crater) * 0.6);
			blend(c, moon, 1 - smooth(r - 0.004, r, a));
		}
		add(c, 0xFFC8C0, starField(x, y, z, 0.6) * smooth(0, 0.2, y) * 0.8);
		double cl = clouds(x, y, z, 0.8, 0.6, 0.2, 112, 3) * (1 - smooth(0.2, 0.5, y));
		blend(c, 0x1A0408, cl * 0.8);
		return out(c);
	}

	private static int storm(double x, double y, double z) {
		double[] c = grad(y, -1, 0x14181E, 0, 0x5A6472, 0.3, 0x3A4250, 1, 0x252B35);
		double cl = clouds(x, y, z, 0.55, 0.3, 0.35, 121, 1.2);
		double sh = fbm(x * 5, y * 5, z * 5, 5, 122);
		blend(c, mix(0x1C2028, 0x6C7484, sh), cl);
		double bolt = fbm(x * 3, y * 3, z * 3, 3, 123);
		add(c, 0x8EA0D0, smooth(0.72, 0.8, bolt) * 0.25 * cl);
		return out(c);
	}

	private static int synthwave(double x, double y, double z) {
		double[] c = grad(y, -1, 0x14051E, 0, 0xFF5FA2, 0.12, 0xB43CD8, 0.4, 0x3C1A70, 1, 0x0E0726);
		double a = ang(x, y, z, SYN_SUN);
		add(c, 0xFF4F9A, Math.exp(-a * 4) * 0.5);
		double r = 0.24;
		if (a < r) {
			double t = (y - (SYN_SUN[1] - r)) / (2 * r);
			int sun = mix(0xFF3C8C, 0xFFE15A, smooth(0.1, 0.9, t));
			boolean gap = y < SYN_SUN[1] && ((int) Math.floor((SYN_SUN[1] - y) / 0.028)) % 2 == 1 && (SYN_SUN[1] - y) > 0.02;
			if (!gap) blend(c, sun, 1 - smooth(r - 0.006, r, a));
		}
		add(c, 0xFFFFFF, starField(x, y, z, 0.8) * smooth(0.25, 0.6, y));
		if (y < 0) {
			double k = 0.08 / (-y + 0.02);
			double gx = Math.abs(((x * k * 4) % 1 + 1) % 1 - 0.5), gz = Math.abs(((z * k * 4) % 1 + 1) % 1 - 0.5);
			double line = Math.max(1 - smooth(0.0, 0.05, gx), 1 - smooth(0.0, 0.05, gz));
			c = grad(y, -1, 0x0A0214, 0, 0x2A0A3A);
			add(c, 0xFF4FD8, line * smooth(-1, -0.02, y) * 0.9);
		}
		return out(c);
	}

	private static int space(double x, double y, double z) {
		double[] c = {0.01, 0.01, 0.025};
		double n = fbm(x * 2, y * 2, z * 2, 5, 131);
		add(c, 0x1E3C78, smooth(0.5, 0.85, n) * 0.35);
		add(c, 0x5A1E6E, smooth(0.6, 0.9, fbm(x * 3, y * 3, z * 3, 5, 132)) * 0.3);
		add(c, 0xFFFFFF, starField(x, y, z, 1.6));
		double dp = x * PLANET[0] + y * PLANET[1] + z * PLANET[2];
		if (dp > 0) {
			// Tangentialebene um den Planeten
			double[] e1 = norm(-PLANET[2], 0, PLANET[0]);
			double[] e2 = {PLANET[1] * e1[2] - PLANET[2] * e1[1], PLANET[2] * e1[0] - PLANET[0] * e1[2], PLANET[0] * e1[1] - PLANET[1] * e1[0]};
			double u = (x * e1[0] + y * e1[1] + z * e1[2]) / dp, v = (x * e2[0] + y * e2[1] + z * e2[2]) / dp;
			double pr = 0.26, rr = Math.sqrt(u * u + v * v) / pr;
			double th = 0.45, ru = u * Math.cos(th) + v * Math.sin(th), rv = (-u * Math.sin(th) + v * Math.cos(th)) / 0.28;
			double ringR = Math.sqrt(ru * ru + rv * rv) / pr;
			boolean ringFront = rv < 0;
			double ring = smooth(1.35, 1.42, ringR) * (1 - smooth(2.05, 2.15, ringR)) * (0.55 + 0.45 * Math.sin(ringR * 40));
			if (!ringFront && rr < 1) ring = 0;
			if (rr < 1) {
				double nz = Math.sqrt(1 - rr * rr);
				double light = Math.max(0, (-u / pr) * 0.55 + (v / pr) * 0.25 + nz * 0.7);
				double bands = fbm(0, (v / pr) * 6, 0.5, 4, 133) + 0.3 * Math.sin(v / pr * 14);
				int pc = mix(0xC48A5A, 0xF0D2A0, bands);
				double[] p = c3(pc);
				double l = 0.08 + 0.95 * light;
				double edge = 1 - smooth(0.97, 1, rr);
				c[0] += (p[0] * l - c[0]) * edge;
				c[1] += (p[1] * l - c[1]) * edge;
				c[2] += (p[2] * l - c[2]) * edge;
			}
			add(c, 0xFFFFFF, Math.exp(-Math.max(0, rr - 1) * 30) * 0.08);
			blend(c, 0xD8C8A8, ring * 0.75);
		}
		return out(c);
	}

	private static int dawn(double x, double y, double z) {
		double hl = Math.sqrt(x * x + z * z) + 1e-6;
		double k = ((x / hl) * SUN_DAWN[0] + (z / hl) * SUN_DAWN[2] + 1) / 2;
		double[] warm = grad(y, -1, 0x30283A, 0, 0xFFC0A0, 0.08, 0xFFA8B8, 0.3, 0xB8C4F0, 1, 0x6A90D8);
		double[] cool = grad(y, -1, 0x2A2A40, 0, 0xD8B8D8, 0.15, 0xA8B4E8, 1, 0x5A78C8);
		double[] c = {cool[0] + (warm[0] - cool[0]) * k, cool[1] + (warm[1] - cool[1]) * k, cool[2] + (warm[2] - cool[2]) * k};
		double a = ang(x, y, z, SUN_DAWN);
		add(c, 0xFFD0A0, Math.exp(-a * 4) * 0.5);
		add(c, 0xFFF4E0, Math.exp(-a * 24) * 0.8);
		double cl = clouds(x, y, z, 1.0, 0.55, 0.2, 141, 2.5) * (1 - smooth(0.3, 0.7, y));
		blend(c, mix(0xD8A8C8, 0xFFC8A8, k), cl * 0.8);
		blend(c, 0xFFFCF0, 1 - smooth(0.03, 0.036, a));
		return out(below(y, c, 0x30283A));
	}

	private static int moonNight(double x, double y, double z) {
		double[] c = grad(y, -1, 0x05080E, 0, 0x203450, 0.3, 0x0E1A30, 1, 0x060C18);
		double a = ang(x, y, z, MOON2);
		add(c, 0x8EA8D8, Math.exp(-a * 6) * 0.35);
		add(c, 0xFFFFFF, starField(x, y, z, 0.8) * smooth(0, 0.2, y) * (1 - Math.exp(-a * 4)));
		double r = 0.06;
		if (a < r + 0.01) {
			double cr = fbm(x * 50, y * 50, z * 50, 4, 151);
			int m = mix(0xF4F4EC, 0xB8BCC4, smooth(0.5, 0.75, cr));
			blend(c, m, 1 - smooth(r - 0.004, r, a));
		}
		double cl = clouds(x, y, z, 0.9, 0.52, 0.22, 152, 1.5);
		double sh = fbm(x * 7, y * 7, z * 7, 3, 153);
		int lit = mix(mix(0x101828, 0x4A5A78, sh), 0xC8D4F0, Math.exp(-a * 3) * 0.8);
		blend(c, lit, cl * 0.9);
		return out(c);
	}

	private static int rainbow(double x, double y, double z) {
		double[] c = grad(y, -1, 0x4A5462, 0, 0xC8D4E0, 0.2, 0x9AB4D4, 1, 0x5C82BC);
		double a = ang(x, y, z, SUN_RAINBOW);
		add(c, 0xFFF0D0, Math.exp(-a * 5) * 0.4);
		double anti = ang(x, y, z, new double[]{-SUN_RAINBOW[0], -SUN_RAINBOW[1], -SUN_RAINBOW[2]});
		double deg = Math.toDegrees(anti);
		double t = (deg - 40.2) / 2.6; // 0 = violett innen, 1 = rot außen
		if (t > -0.3 && t < 1.3 && y > 0) {
			double hue = Math.max(0, Math.min(1, t));
			int[] cols = {0x8A4CE0, 0x3C6CF0, 0x3CC0E0, 0x5CE06C, 0xF0E04C, 0xF0963C, 0xE83C3C};
			double f = hue * (cols.length - 1);
			int i0 = (int) Math.floor(f), i1 = Math.min(cols.length - 1, i0 + 1);
			int rc = mix(cols[i0], cols[i1], f - i0);
			double s = smooth(-0.3, 0.05, t) * (1 - smooth(0.95, 1.3, t)) * 0.45 * smooth(0, 0.1, y);
			blend(c, rc, s);
		}
		double cl = clouds(x, y, z, 1.0, 0.58, 0.18, 161, 1.2);
		double sh = fbm(x * 8, y * 8, z * 8, 3, 162);
		blend(c, mix(0x9AA4B4, 0xFFFFFF, sh), cl * 0.9);
		blend(c, 0xFFFFF0, 1 - smooth(0.03, 0.036, a));
		return out(below(y, c, 0x4A5462));
	}

	private static final Preset[] BASE = {
		new Preset("Sternennacht", true, SkyPresets::starryNight),
		new Preset("Milchstraße", true, SkyPresets::milkyWay),
		new Preset("Polarlicht", true, SkyPresets::aurora),
		new Preset("Sonnenuntergang", false, SkyPresets::sunset),
		new Preset("Goldene Stunde", false, SkyPresets::golden),
		new Preset("Klarer Tag", false, SkyPresets::clearDay),
		new Preset("Wolkenmeer", false, SkyPresets::cloudSea),
		new Preset("Pastell-Traum", false, SkyPresets::pastel),
		new Preset("Lila Galaxie", true, SkyPresets::galaxy),
		new Preset("Blutmond", true, SkyPresets::bloodMoon),
		new Preset("Gewitter", false, SkyPresets::storm),
		new Preset("Synthwave", true, SkyPresets::synthwave),
		new Preset("Weltraum mit Planet", true, SkyPresets::space),
		new Preset("Morgenrot", false, SkyPresets::dawn),
		new Preset("Mondnacht", true, SkyPresets::moonNight),
		new Preset("Regenbogen", false, SkyPresets::rainbow)
	};

	/** 16 + 50 Himmel. */
	public static final Preset[] ALL = merge();

	private static Preset[] merge() {
		Preset[] more = SkyMore.all();
		Preset[] out = java.util.Arrays.copyOf(BASE, BASE.length + more.length);
		System.arraycopy(more, 0, out, BASE.length, more.length);
		return out;
	}

	public static Preset find(String name) {
		for (Preset p : ALL) if (p.name().equals(name)) return p;
		return null;
	}
}
