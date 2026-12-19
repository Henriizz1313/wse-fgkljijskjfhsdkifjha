import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import javax.imageio.ImageIO;

/**
 * Zweiter Cosmetic-Generator (Java, ohne Zusatz-Bibliotheken): neue Capes, Flügel und Overlays in hoher Qualität.
 * Aufruf: java tools/GenCosmetics2.java src/main/resources/assets/henrysmod/textures/cosmetic
 */
public class GenCosmetics2 {
	static File OUT;
	static final int CW = 120, CH = 192, F = 8, WS = 128;

	public static void main(String[] a) throws Exception {
		OUT = new File(a[0]);
		capes();
		wings();
		overlays();
		System.out.println("fertig");
	}

	// ================================================================ Helfer
	static double clamp(double v) {
		return v < 0 ? 0 : v > 1 ? 1 : v;
	}

	static double smooth(double a, double b, double x) {
		double t = clamp((x - a) / (b - a));
		return t * t * (3 - 2 * t);
	}

	static double[] c(int rgb) {
		return new double[]{(rgb >> 16 & 255) / 255.0, (rgb >> 8 & 255) / 255.0, (rgb & 255) / 255.0};
	}

	static double[] mix(double[] a, double[] b, double t) {
		t = clamp(t);
		return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
	}

	static double[] mul(double[] a, double k) {
		return new double[]{a[0] * k, a[1] * k, a[2] * k};
	}

	static void add(double[] o, double[] col, double k) {
		for (int i = 0; i < 3; i++) o[i] += col[i] * k;
	}

	static void set(double[] o, double[] col) {
		System.arraycopy(col, 0, o, 0, 3);
	}

	static double hash(int x, int y, int s) {
		int h = x * 374761393 + y * 668265263 + s * 982451653;
		h = (h ^ (h >>> 13)) * 1274126177;
		h ^= h >>> 16;
		return (h & 0xFFFFFF) / (double) 0xFFFFFF;
	}

	static int mod(int a, int p) {
		return ((a % p) + p) % p;
	}

	/** Kachelbares Wertrauschen mit Periode px, py. */
	static double vnoise(double x, double y, int px, int py, int s) {
		int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
		double fx = x - xi, fy = y - yi;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		double a = hash(mod(xi, px), mod(yi, py), s), b = hash(mod(xi + 1, px), mod(yi, py), s);
		double cc = hash(mod(xi, px), mod(yi + 1, py), s), d = hash(mod(xi + 1, px), mod(yi + 1, py), s);
		return a + (b - a) * fx + (cc - a) * fy + (a - b - cc + d) * fx * fy;
	}

	static double fbm(double x, double y, int px, int py, int oct, int s) {
		double v = 0, amp = 0.5, n = 0;
		for (int o = 0; o < oct; o++) {
			v += amp * vnoise(x, y, px, py, s + o * 31);
			n += amp;
			x *= 2;
			y *= 2;
			px *= 2;
			py *= 2;
			amp *= 0.5;
		}
		return v / n;
	}

	/** Kachelbares Voronoi: {Abstand nächster, Abstand zweiter, Zell-Hash}. */
	static double[] voronoi(double x, double y, int px, int py, int s) {
		int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
		double d1 = 9, d2 = 9, id = 0;
		for (int j = -1; j <= 1; j++)
			for (int i = -1; i <= 1; i++) {
				int cx = xi + i, cy = yi + j;
				double ox = hash(mod(cx, px), mod(cy, py), s), oy = hash(mod(cx, px), mod(cy, py), s + 7);
				double dx = cx + ox - x, dy = cy + oy - y, d = Math.sqrt(dx * dx + dy * dy);
				if (d < d1) {
					d2 = d1;
					d1 = d;
					id = hash(mod(cx, px), mod(cy, py), s + 13);
				} else if (d < d2) d2 = d;
			}
		return new double[]{d1, d2, id};
	}

	static int argb(double[] col, double a) {
		int r = (int) Math.round(clamp(col[0]) * 255), g = (int) Math.round(clamp(col[1]) * 255), b = (int) Math.round(clamp(col[2]) * 255);
		return ((int) Math.round(clamp(a) * 255) << 24) | (r << 16) | (g << 8) | b;
	}

	/** Leucht-Pixel: Farbe auf volle Helligkeit, Helligkeit als Deckkraft. */
	static int glowPx(double[] g) {
		double m = Math.max(g[0], Math.max(g[1], g[2]));
		if (m <= 0.004) return 0;
		return argb(new double[]{g[0] / m, g[1] / m, g[2] / m}, Math.min(1, m));
	}

	static void save(String name, BufferedImage img, boolean blur) throws Exception {
		ImageIO.write(img, "png", new File(OUT, name + ".png"));
		try (FileWriter w = new FileWriter(new File(OUT, name + ".png.mcmeta"))) {
			w.write("{\"texture\":{\"blur\":" + blur + ",\"clamp\":" + (name.startsWith("overlay_") && !name.endsWith("_gui") ? "false" : "true") + "}}");
		}
	}

	// ================================================================ Capes
	interface CapeFn {
		/** u, v: 0..1 über das Cape, t: 0..1 Animations-Phase (läuft im Kreis). */
		void px(double u, double v, double t, double[] base, double[] glow);
	}

	static void cape(String id, int trim, CapeFn fn) throws Exception {
		BufferedImage b = new BufferedImage(CW, CH * F, BufferedImage.TYPE_INT_ARGB), g = new BufferedImage(CW, CH * F, BufferedImage.TYPE_INT_ARGB);
		double[] tr = c(trim);
		for (int f = 0; f < F; f++) {
			double t = f / (double) F;
			for (int y = 0; y < CH; y++)
				for (int x = 0; x < CW; x++) {
					double u = (x + 0.5) / CW, v = (y + 0.5) / CH;
					double[] base = {0, 0, 0}, glow = {0, 0, 0};
					fn.px(u, v, t, base, glow);
					// Stoff: weiche Falten und etwas Schatten nach unten
					double fold = 0.9 + 0.1 * Math.cos(u * Math.PI * 6 + Math.sin(v * 5) * 0.6);
					base = mul(base, fold * (1.04 - 0.14 * v));
					// edler Rand: dunkle Kante, darin eine leuchtende Ziernaht
					double d = Math.min(Math.min(x, CW - 1 - x), Math.min(y, CH - 1 - y));
					if (d < 2) base = mul(base, 0.42);
					else if (d < 4) {
						base = mix(base, tr, 0.75);
						boolean stitch = ((x + y) / 3) % 2 == 0;
						add(glow, tr, stitch ? 0.55 : 0.25);
					}
					b.setRGB(x, f * CH + y, argb(base, 1));
					g.setRGB(x, f * CH + y, glowPx(glow));
				}
		}
		save(id, b, true);
		save(id + "_glow", g, true);
	}

	static double ang(double t) {
		return t * Math.PI * 2;
	}

	static void capes() throws Exception {
		// Lava-Strom: dunkler Stein, glühende Risse fließen nach unten
		cape("cape_lava", 0xFF7A1A, (u, v, t, b, g) -> {
			double[] vo = voronoi(u * 5, v * 8 - t * 8, 5, 8, 11);
			double crack = 1 - smooth(0.0, 0.12, vo[1] - vo[0]);
			double heat = fbm(u * 4, v * 6 - t * 6, 4, 6, 4, 3);
			set(b, mix(c(0x1A1210), c(0x3A2620), vo[2] * 0.6 + heat * 0.4));
			double[] hot = mix(c(0xFF3A0A), c(0xFFD84A), heat);
			set(b, mix(b, hot, crack));
			add(g, hot, crack * (0.7 + 0.3 * heat));
		});
		// Sternschnuppen über dunkelblauem Himmel
		cape("cape_shooting_stars", 0x9AC8FF, (u, v, t, b, g) -> {
			set(b, mix(c(0x0A1030), c(0x1E2A60), v));
			double st = hash((int) (u * 60), (int) (v * 96), 5);
			if (st > 0.985) {
				double tw = 0.5 + 0.5 * Math.sin(ang(t) * 2 + st * 40);
				add(b, c(0xFFFFFF), tw);
				add(g, c(0xFFFFFF), tw * 0.7);
			}
			for (int k = 0; k < 3; k++) {
				double ph = (t + k / 3.0) % 1.0;
				double hx = 1.2 - ph * 1.6 + k * 0.15, hy = -0.1 + ph * 1.1 + k * 0.2;
				double dx = u - hx, dy = v - hy;
				double along = (dx * -0.8 + dy * 0.6), across = Math.abs(dx * 0.6 + dy * 0.8);
				if (along > -0.4 && along < 0.01) {
					double k2 = Math.exp(-across * across * 4000) * smooth(-0.4, 0, along);
					add(b, c(0xCFE8FF), k2);
					add(g, c(0xAFD8FF), k2);
				}
			}
		});
		// Kristallhöhle: facettierte Amethyst-Kristalle mit Funkeln
		cape("cape_crystal_cave", 0xD8A8FF, (u, v, t, b, g) -> {
			double[] vo = voronoi(u * 4, v * 6, 4, 6, 21);
			double facet = 0.5 + 0.5 * Math.sin(vo[2] * 30 + (u - v) * 3);
			set(b, mix(c(0x3A1A6A), c(0xB070FF), facet * 0.8));
			double edge = 1 - smooth(0, 0.05, vo[1] - vo[0]);
			set(b, mix(b, c(0xF0D8FF), edge * 0.8));
			double sweep = Math.exp(-Math.pow(((u + v) * 0.7 - t * 1.6 + 0.3) % 1.6 - 0.5, 2) * 60);
			add(b, c(0xFFFFFF), sweep * 0.25 * facet);
			add(g, c(0xC890FF), edge * 0.6 + sweep * 0.3);
		});
		// Drachenschuppen grün-gold mit wanderndem Schimmer
		cape("cape_dragon_scales", 0xFFD04A, (u, v, t, b, g) -> {
			double sx = u * 8, sy = v * 12;
			int row = (int) Math.floor(sy);
			double ox = (row % 2) * 0.5;
			double fx = ((sx + ox) % 1 + 1) % 1 - 0.5, fy = sy - row;
			double d = Math.sqrt(fx * fx * 1.4 + (fy - 0.05) * (fy - 0.05));
			double sh = smooth(0.62, 0.2, d);
			set(b, mix(c(0x0A3A1E), c(0x3AC86A), sh));
			double rim = smooth(0.45, 0.58, d) * (1 - smooth(0.58, 0.66, d));
			set(b, mix(b, c(0xE8C04A), rim * 0.8));
			double sweep = 0.5 + 0.5 * Math.sin(ang(t) - v * 8 + u * 2);
			add(b, c(0x8AFFB0), sh * sweep * 0.2);
			add(g, c(0xFFD04A), rim * sweep * 0.5);
		});
		// Polarlicht in Pink und Violett
		cape("cape_aurora_pink", 0xFF8AD8, (u, v, t, b, g) -> {
			set(b, mix(c(0x05040E), c(0x140A28), v));
			for (int k = 0; k < 3; k++) {
				double cx = 0.25 + k * 0.25 + 0.08 * Math.sin(ang(t) + v * 6 + k * 2);
				double band = Math.exp(-Math.pow((u - cx) * 9, 2)) * smooth(1.0, 0.2, v);
				double rays = 0.6 + 0.4 * Math.sin(u * 80 + k + ang(t) * 2);
				double[] col = mix(c(0xFF4AB0), c(0x8A4AFF), v + k * 0.2);
				add(b, col, band * rays * 0.9);
				add(g, col, band * rays * 0.8);
			}
			if (hash((int) (u * 60), (int) (v * 96), 9) > 0.99) add(b, c(0xFFFFFF), 0.8);
		});
		// Gewittersturm: dunkle Wolken, ab und zu ein Blitz
		cape("cape_thunder", 0x8AC8FF, (u, v, t, b, g) -> {
			double cl = fbm(u * 3 + t * 3, v * 4, 3, 4, 5, 41);
			set(b, mix(c(0x10141E), c(0x4A5468), cl));
			double flash = t > 0.35 && t < 0.55 ? 1 : 0;
			double x = 0.5 + 0.18 * Math.sin(v * 9) + 0.1 * (fbm(v * 6, 0.3, 6, 1, 3, 7) - 0.5) * 2;
			double bolt = Math.exp(-Math.pow((u - x) * 90, 2)) * smooth(0.95, 0.1, v);
			add(b, c(0xCFE8FF), (bolt + cl * 0.25) * flash);
			add(g, c(0xAFD8FF), bolt * flash + bolt * 0.15);
		});
		// Koi-Teich: Koi-Fische schwimmen im Kreis über Wasser
		cape("cape_koi", 0xFF8A3A, (u, v, t, b, g) -> {
			double ca = fbm(u * 5 + t * 5, v * 8, 5, 8, 3, 51);
			set(b, mix(c(0x0A3A5A), c(0x1A7AA0), ca));
			add(b, c(0xA8FFF8), Math.pow(Math.max(0, 1 - Math.abs(ca - 0.55) * 8), 3) * 0.3);
			for (int k = 0; k < 3; k++) {
				double a = ang(t) + k * Math.PI * 2 / 3;
				double fx = 0.5 + Math.cos(a) * 0.28, fy = 0.5 + Math.sin(a) * 0.3;
				double dx = u - fx, dy = (v - fy) * 0.62;
				double hx = -Math.sin(a), hy = Math.cos(a);
				double al = dx * hx + dy * hy, ac = -dx * hy + dy * hx;
				double body = (al * al) / 0.006 + (ac * ac) / 0.0012;
				if (body < 1) {
					double spot = fbm(al * 40 + k, ac * 40, 40, 40, 2, 60 + k) > 0.5 ? 1 : 0;
					set(b, mix(c(0xFFF4EC), c(k == 1 ? 0x1A1A1A : 0xFF6A1A), spot));
				}
				double tail = Math.abs(ac) < 0.03 * (1 + (al + 0.12) * 8) && al < -0.07 && al > -0.13 ? 1 : 0;
				if (tail > 0) set(b, c(0xFFA060));
			}
		});
		// Herbstwald: Blätter fallen
		cape("cape_autumn", 0xFFB04A, (u, v, t, b, g) -> {
			set(b, mix(c(0xE88A2A), c(0x6A2A10), v));
			for (int k = 0; k < 14; k++) {
				double lx = hash(k, 1, 70), sp = 0.6 + hash(k, 2, 70) * 0.6;
				double ly = ((hash(k, 3, 70) + t) % 1.0) * 1.2 - 0.1;
				lx += 0.05 * Math.sin(ang(t) * 2 + k);
				double dx = (u - lx) * 1.6, dy = v - ly, r = Math.atan2(dy, dx) + k + ang(t);
				double d = Math.sqrt(dx * dx + dy * dy);
				double leaf = d < 0.045 * (0.75 + 0.25 * Math.abs(Math.sin(r * 2.5))) ? 1 : 0;
				if (leaf > 0) set(b, mix(c(0xFFD04A), c(0xC8301A), hash(k, 4, 70)));
			}
		});
		// Cyber-Gitter mit laufenden Lichtern
		cape("cape_cyber_grid", 0x3AF0FF, (u, v, t, b, g) -> {
			set(b, mix(c(0x05060E), c(0x120A28), v));
			double gx = Math.abs(((u * 8) % 1) - 0.5), gy = Math.abs(((v * 12) % 1) - 0.5);
			double line = Math.max(smooth(0.44, 0.5, gx), smooth(0.44, 0.5, gy));
			add(b, c(0x1A6AA0), line * 0.6);
			int col = (int) (u * 8);
			double head = (t + hash(col, 0, 80)) % 1.0;
			double run = smooth(0.44, 0.5, gx) == 0 ? 0 : 0;
			double dyy = v - head;
			double pulse = dyy < 0 && dyy > -0.25 ? Math.pow(1 + dyy / 0.25, 3) : 0;
			double onLine = smooth(0.42, 0.5, gx);
			add(b, c(0x3AF0FF), onLine * pulse);
			add(g, c(0x3AF0FF), onLine * pulse + line * 0.15 + run);
			int rr = (int) (v * 12);
			double hx = (t * 2 + hash(rr, 1, 81)) % 1.0, dxx = u - hx;
			double p2 = dxx < 0 && dxx > -0.3 ? Math.pow(1 + dxx / 0.3, 3) : 0;
			add(b, c(0xFF3AD8), smooth(0.42, 0.5, gy) * p2);
			add(g, c(0xFF3AD8), smooth(0.42, 0.5, gy) * p2);
		});
		// Königsmantel: roter Samt, Goldwappen, Hermelin unten
		cape("cape_royal", 0xFFD04A, (u, v, t, b, g) -> {
			double vel = fbm(u * 30, v * 40, 30, 40, 2, 90);
			set(b, mix(c(0x6A0A14), c(0xB01A2A), 0.5 + (vel - 0.5) * 0.8));
			if (v > 0.84) {
				set(b, c(0xF4F0EA));
				if (((int) (u * 10) + (int) ((v - 0.84) * 30)) % 3 == 0 && hash((int) (u * 10), (int) (v * 30), 91) > 0.5) set(b, c(0x1A1A1A));
			}
			double cx = u - 0.5, cy = v - 0.36;
			double crown = 0;
			if (Math.abs(cx) < 0.22 && cy > -0.02 && cy < 0.08) crown = 1;
			if (cy <= -0.02 && cy > -0.12) {
				double sp = Math.abs(((cx + 0.22) / 0.11) % 1 - 0.5);
				if (Math.abs(cx) < 0.22 && (cy + 0.12) / 0.1 > sp * 2) crown = 1;
			}
			double sweep = Math.exp(-Math.pow((u + v - t * 2.4 + 0.2) * 4, 2));
			if (crown > 0) {
				set(b, mix(c(0xC8901A), c(0xFFE07A), 0.5 + 0.5 * Math.sin((u - v) * 30)));
				add(g, c(0xFFD04A), 0.35 + sweep * 0.6);
			}
			double gem = Math.hypot(cx, (cy - 0.03) * 1.2);
			if (gem < 0.03) {
				set(b, c(0x3A8AFF));
				add(g, c(0x5AA8FF), 0.8);
			}
		});
		// Eiskristall: Frostmuster und glitzernde Schneeflocken
		cape("cape_frost", 0xBFEFFF, (u, v, t, b, g) -> {
			set(b, mix(c(0xD8F4FF), c(0x3A8AC8), v * 0.8 + fbm(u * 4, v * 6, 4, 6, 4, 101) * 0.3));
			double[] vo = voronoi(u * 6, v * 9, 6, 9, 102);
			double vein = 1 - smooth(0, 0.04, vo[1] - vo[0]);
			set(b, mix(b, c(0xFFFFFF), vein * 0.6));
			for (int k = 0; k < 8; k++) {
				double fx = hash(k, 1, 103), fy = (hash(k, 2, 103) + t * 0.5) % 1.0;
				double dx = (u - fx) * 1.6, dy = v - fy, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
				double arm = Math.pow(Math.abs(Math.cos(a * 3)), 40) * smooth(0.05, 0.0, r);
				double tw = 0.6 + 0.4 * Math.sin(ang(t) * 2 + k);
				add(b, c(0xFFFFFF), arm * tw);
				add(g, c(0xCFF4FF), arm * tw);
			}
		});
		// Feuerwerk am Nachthimmel
		cape("cape_fireworks", 0xFFD84A, (u, v, t, b, g) -> {
			set(b, mix(c(0x05061A), c(0x1A1438), v));
			int[] cols = {0xFF4A6A, 0x4AD8FF, 0xFFD84A, 0x8AFF6A};
			for (int k = 0; k < 4; k++) {
				double ph = (t + k * 0.25) % 1.0;
				double cx = 0.25 + (k % 2) * 0.5, cy = 0.25 + (k / 2) * 0.35;
				double r = ph * 0.3, dx = u - cx, dy = (v - cy) * 0.62, d = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
				double sparks = Math.pow(Math.max(0, Math.cos(a * 8)), 20);
				double ring = Math.exp(-Math.pow((d - r) * 60, 2)) * (1 - ph) * (0.4 + 0.6 * sparks);
				double tr = d < r ? Math.exp(-Math.pow((d - r) * 12, 2)) * sparks * (1 - ph) * 0.5 : 0;
				add(b, c(cols[k]), ring + tr);
				add(g, c(cols[k]), ring + tr);
			}
		});
		// Karbon mit roten Renn-Streifen
		cape("cape_carbon", 0xFF2A2A, (u, v, t, b, g) -> {
			int cx = (int) (u * 40), cy = (int) (v * 64);
			boolean w = ((cx + cy) / 2) % 2 == 0;
			double fx = (u * 40) % 1, fy = (v * 64) % 1;
			double sh = w ? 0.5 + 0.5 * Math.sin(fx * Math.PI) : 0.5 + 0.5 * Math.sin(fy * Math.PI);
			set(b, mix(c(0x0E0E10), c(0x3A3A40), sh * 0.7));
			double stripe = Math.abs(u - 0.5) > 0.1 && Math.abs(u - 0.5) < 0.16 ? 1 : 0;
			set(b, mix(b, c(0xD81A1A), stripe));
			double sweep = Math.exp(-Math.pow((v - t * 1.4 + 0.2) * 8, 2));
			add(g, c(0xFF2A2A), stripe * (0.25 + sweep * 0.75));
			add(b, c(0xFFFFFF), sweep * 0.06);
		});
		// Bienenwaben mit leuchtendem Honig
		cape("cape_honey", 0xFFC21A, (u, v, t, b, g) -> {
			double x = u * 6, y = v * 9 * 0.866;
			double[] best = {9, 9};
			for (int j = -1; j <= 1; j++)
				for (int i = -1; i <= 1; i++) {
					int r = (int) Math.floor(y / 0.866) + j;
					double hx = Math.floor(x) + i + (r % 2 == 0 ? 0 : 0.5), hy = r * 0.866;
					double d = Math.hypot(x - hx - 0.5, y - hy - 0.43);
					if (d < best[0]) {
						best[1] = best[0];
						best[0] = d;
					} else if (d < best[1]) best[1] = d;
				}
			double edge = 1 - smooth(0, 0.07, best[1] - best[0]);
			double fill = fbm(u * 6, v * 9 - t * 9, 6, 9, 3, 121);
			set(b, mix(c(0xC8780A), c(0xFFC21A), fill));
			set(b, mix(b, c(0x3A2208), edge));
			add(g, c(0xFFB01A), (1 - edge) * fill * 0.45);
		});
		// Ender-Portal: Sterne in Schichten, die durcheinander ziehen
		cape("cape_end_portal", 0x3AF0C8, (u, v, t, b, g) -> {
			set(b, c(0x040A10));
			for (int k = 0; k < 4; k++) {
				double s = 3 + k * 2;
				double ox = t * (k % 2 == 0 ? 1 : -1), oy = t * (k + 1) % 1.0;
				double x = (u + ox) * s, y = (v + oy) * s * 1.6;
				double st = hash(mod((int) Math.floor(x * 4), (int) (s * 4)), mod((int) Math.floor(y * 4), (int) (s * 6.4)), 130 + k);
				if (st > 0.93) {
					double[] col = mix(c(0x1AD8B0), c(0x8A4AFF), hash(k, 0, 131));
					add(b, col, 0.7);
					add(g, col, 0.6);
				}
			}
			add(b, c(0x0A3A48), fbm(u * 3, v * 5 + t * 5, 3, 5, 3, 133) * 0.5);
		});
		// Weihnachtscape: grün mit blinkender Lichterkette
		cape("cape_christmas", 0xFF3A3A, (u, v, t, b, g) -> {
			set(b, mix(c(0x0A4A22), c(0x063018), v));
			int[] lc = {0xFF3A3A, 0xFFD84A, 0x3A8AFF, 0xFF8AD8, 0x5AFF7A};
			for (int k = 0; k < 4; k++) {
				double yy = 0.18 + k * 0.22;
				double wy = yy + 0.05 * Math.sin(u * Math.PI * 2 + k);
				if (Math.abs(v - wy) < 0.006) set(b, c(0x1A1A10));
				for (int i = 0; i < 6; i++) {
					double lx = (i + 0.5) / 6 + (k % 2) * 0.08, ly = yy + 0.05 * Math.sin(lx * Math.PI * 2 + k) + 0.02;
					double d = Math.hypot(u - lx, (v - ly) * 0.62);
					int ci = (i + k * 2) % 5;
					boolean on = ((int) (t * 8) + i + k) % 3 != 0;
					if (d < 0.025) {
						set(b, c(lc[ci]));
						if (on) add(g, c(lc[ci]), 1);
					} else if (on) add(g, c(lc[ci]), Math.exp(-d * 40) * 0.5);
				}
			}
			if (hash((int) (u * 40), (int) ((v - t * 0.25) * 64 + 640) % 64, 140) > 0.975) add(b, c(0xFFFFFF), 0.9);
		});
		// Zuckerstange: rot-weiße Streifen, die wandern
		cape("cape_candy_cane", 0xFFFFFF, (u, v, t, b, g) -> {
			double s = (u * 1.2 + v * 1.4 - t) * 5;
			double f = ((s % 1) + 1) % 1;
			double red = smooth(0.45, 0.5, f) - smooth(0.95, 1.0, f);
			set(b, mix(c(0xFAF6F2), c(0xD81A2A), red));
			add(b, c(0xFFFFFF), Math.pow(Math.max(0, Math.cos((u - 0.3) * 6)), 8) * 0.25);
		});
		// Blutmond mit Fledermäusen
		cape("cape_blood_moon", 0xFF2A2A, (u, v, t, b, g) -> {
			set(b, mix(c(0x2A0408), c(0x060104), v));
			double d = Math.hypot(u - 0.5, (v - 0.3) * 0.62);
			double moon = smooth(0.2, 0.19, d);
			double[] mc = mix(c(0xFF3A2A), c(0x8A0A0A), fbm(u * 6, v * 9, 6, 9, 3, 150));
			set(b, mix(b, mc, moon));
			add(g, c(0xFF2A1A), moon * 0.6 + Math.exp(-Math.max(0, d - 0.19) * 25) * 0.35);
			for (int k = 0; k < 3; k++) {
				double a = ang(t) + k * 2.1, bx = 0.5 + Math.cos(a) * 0.3, by = 0.45 + Math.sin(a) * 0.15;
				double dx = u - bx, dy = (v - by) * 0.62;
				double flap = Math.abs(Math.sin(ang(t) * 4 + k)) * 0.012;
				if (Math.abs(dx) < 0.06 && Math.abs(dy - Math.abs(dx) * 0.3 + flap) < 0.01) set(b, c(0x050203));
			}
		});
		// Smaragd-Runen: pulsierende Runen auf Stein
		cape("cape_runes", 0x4AFF8A, (u, v, t, b, g) -> {
			double st = fbm(u * 6, v * 9, 6, 9, 5, 160);
			set(b, mix(c(0x1E2226), c(0x4A5058), st));
			int cx = (int) (u * 4), cy = (int) (v * 6);
			double fx = (u * 4) % 1, fy = (v * 6) % 1;
			int code = (int) (hash(cx, cy, 161) * 255);
			double rune = 0;
			double[][] seg = {{0.3, 0.2, 0.3, 0.8}, {0.7, 0.2, 0.7, 0.8}, {0.3, 0.2, 0.7, 0.5}, {0.3, 0.8, 0.7, 0.5}, {0.5, 0.15, 0.5, 0.85}, {0.3, 0.5, 0.7, 0.5}, {0.3, 0.2, 0.7, 0.8}, {0.7, 0.2, 0.3, 0.8}};
			for (int i = 0; i < 8; i++) {
				if ((code >> i & 1) == 0) continue;
				double[] s = seg[i];
				double px = s[2] - s[0], py = s[3] - s[1], l = Math.max(1e-6, px * px + py * py);
				double h = clamp(((fx - s[0]) * px + (fy - s[1]) * py) / l);
				double d = Math.hypot(fx - s[0] - px * h, (fy - s[1] - py * h) * 0.62);
				rune = Math.max(rune, smooth(0.05, 0.025, d));
			}
			double pulse = 0.5 + 0.5 * Math.sin(ang(t) + cx * 1.3 + cy * 0.7);
			set(b, mix(b, c(0x2AC86A), rune));
			add(g, c(0x4AFF8A), rune * (0.35 + 0.65 * pulse));
		});
		// Holo-Folie: schillernder Regenbogen-Glanz
		cape("cape_holo", 0xFFFFFF, (u, v, t, b, g) -> {
			double h = (u * 0.6 + v * 0.9 + fbm(u * 3, v * 4, 3, 4, 3, 170) * 0.5 - t) % 1.0;
			if (h < 0) h += 1;
			Color hc = Color.getHSBColor((float) h, 0.45f, 1f);
			set(b, mix(c(0xC8C8D8), c(hc.getRGB() & 0xFFFFFF), 0.7));
			double spark = hash((int) (u * 60), (int) (v * 96), 171) > 0.985 ? 0.5 + 0.5 * Math.sin(ang(t) * 3 + u * 40) : 0;
			add(b, c(0xFFFFFF), spark);
			add(g, c(hc.getRGB() & 0xFFFFFF), 0.15 + spark * 0.6);
		});
	}

	// ================================================================ Flügel
	static BufferedImage wb, wg;
	static Graphics2D gb, gg;

	static void wBegin() {
		wb = new BufferedImage(WS, WS, BufferedImage.TYPE_INT_ARGB);
		wg = new BufferedImage(WS, WS, BufferedImage.TYPE_INT_ARGB);
		gb = wb.createGraphics();
		gg = wg.createGraphics();
		for (Graphics2D g : new Graphics2D[]{gb, gg}) {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		}
	}

	static void wEnd(String id) throws Exception {
		gb.dispose();
		gg.dispose();
		// Leucht-Ebene ins übliche Format bringen (Farbe normiert, Helligkeit = Deckkraft)
		for (int y = 0; y < WS; y++)
			for (int x = 0; x < WS; x++) {
				int p = wg.getRGB(x, y);
				double a = (p >>> 24) / 255.0;
				double[] col = mul(c(p & 0xFFFFFF), a);
				wg.setRGB(x, y, glowPx(col));
			}
		save("wings_" + id, wb, true);
		save("wings_" + id + "_glow", wg, true);
	}

	static Color col(int rgb) {
		return new Color(rgb);
	}

	static Color col(int rgb, double a) {
		return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, (int) Math.round(clamp(a) * 255));
	}

	static int lerp(int a, int b, double t) {
		double[] m = mix(c(a), c(b), t);
		return argb(m, 1) & 0xFFFFFF;
	}

	/** Punkt auf dem Flügelarm (Vorderkante), s = 0 am Rücken, 1 an der Spitze. */
	static double[] arm(double s) {
		double x0 = 4, y0 = 78, x1 = 62, y1 = 24, x2 = 124, y2 = 14;
		double u = 1 - s;
		return new double[]{u * u * x0 + 2 * u * s * x1 + s * s * x2, u * u * y0 + 2 * u * s * y1 + s * s * y2};
	}

	static Shape feather(double bx, double by, double ang, double len, double w) {
		double dx = Math.cos(ang), dy = Math.sin(ang), nx = -dy, ny = dx;
		Path2D p = new Path2D.Double();
		p.moveTo(bx + nx * w * 0.35, by + ny * w * 0.35);
		p.quadTo(bx + dx * len * 0.55 + nx * w * 0.6, by + dy * len * 0.55 + ny * w * 0.6, bx + dx * len, by + dy * len);
		p.quadTo(bx + dx * len * 0.55 - nx * w * 0.6, by + dy * len * 0.55 - ny * w * 0.6, bx - nx * w * 0.35, by - ny * w * 0.35);
		p.closePath();
		return p;
	}

	interface FeatherDeco {
		void deco(Shape f, double bx, double by, double ang, double len, double w, int row, double s);
	}

	/**
	 * Gefiederter Flügel: drei Reihen (lange Schwungfedern, mittlere, kurze Deckfedern).
	 * cRoot/cTip = Farben am Federansatz und an der Spitze, edgeGlow = leuchtende Federkanten (0 = keine).
	 */
	static void feathered(String id, int cRoot, int cTip, int line, int edgeGlow, double glowAmt, FeatherDeco deco) throws Exception {
		wBegin();
		int[] counts = {15, 13, 11};
		double[] lenK = {1.0, 0.62, 0.34};
		for (int row = 0; row < 3; row++) {
			int n = counts[row];
			for (int i = n - 1; i >= 0; i--) {
				double s = 0.08 + 0.92 * i / (n - 1.0);
				double[] p = arm(s * (row == 0 ? 1 : row == 1 ? 0.93 : 0.85));
				double angle = Math.toRadians(105 - 80 * Math.pow(s, 1.4));
				double len = (34 + 44 * Math.sin(Math.min(1, s * 1.15) * Math.PI * 0.62)) * lenK[row];
				if (row == 0 && s > 0.8) len *= 1 - (s - 0.8) * 1.2;
				double w = (8 + 4 * (1 - s)) * (row == 0 ? 1 : 1.2);
				Shape f = feather(p[0], p[1] + row * 2, angle, len, w);
				double dx = Math.cos(angle), dy = Math.sin(angle);
				int a = lerp(cRoot, cTip, row == 0 ? 0.6 + 0.4 * s : row == 1 ? 0.3 + 0.3 * s : 0.1 * s);
				int bcol = lerp(cRoot, a, 0.5);
				gb.setPaint(new GradientPaint((float) p[0], (float) p[1], col(bcol), (float) (p[0] + dx * len), (float) (p[1] + dy * len), col(a)));
				gb.fill(f);
				if (deco != null) {
					Shape old = gb.getClip();
					gb.setClip(f);
					deco.deco(f, p[0], p[1], angle, len, w, row, s);
					gb.setClip(old);
				}
				gb.setStroke(new BasicStroke(0.9f));
				gb.setColor(col(line, 0.85));
				gb.draw(f);
				gb.setStroke(new BasicStroke(0.6f));
				gb.setColor(col(lerp(a, 0xFFFFFF, 0.4), 0.7));
				gb.draw(new Line2D.Double(p[0], p[1], p[0] + dx * len * 0.85, p[1] + dy * len * 0.85));
				if (edgeGlow != 0) {
					gg.setStroke(new BasicStroke(1.3f));
					gg.setColor(col(edgeGlow, glowAmt * (0.5 + 0.5 * s)));
					gg.draw(f);
				}
			}
		}
		// Armknochen / Vorderkante
		Path2D a = new Path2D.Double();
		for (int i = 0; i <= 30; i++) {
			double[] p = arm(i / 30.0);
			if (i == 0) a.moveTo(p[0], p[1]);
			else a.lineTo(p[0], p[1]);
		}
		gb.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		gb.setColor(col(lerp(cRoot, line, 0.3)));
		gb.draw(a);
		gb.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		gb.setColor(col(lerp(cRoot, 0xFFFFFF, 0.35)));
		gb.draw(a);
		if (edgeGlow != 0) {
			gg.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			gg.setColor(col(edgeGlow, glowAmt));
			gg.draw(a);
		}
		wEnd(id);
	}

	/** Hautflügel (Drache/Fledermaus): Fingerknochen und gewölbte Haut dazwischen. */
	static void membrane(String id, int skin1, int skin2, int bone, int vein, double veinGlow, int edgeGlow) throws Exception {
		wBegin();
		double[] root = {4, 78}, wrist = {58, 30};
		double[][] tips = {{124, 20}, {122, 62}, {100, 102}, {66, 116}, {22, 104}};
		Path2D mem = new Path2D.Double();
		mem.moveTo(wrist[0], wrist[1]);
		mem.lineTo(tips[0][0], tips[0][1]);
		for (int i = 1; i < tips.length; i++) {
			double[] a = tips[i - 1], b = tips[i];
			double mx = (a[0] + b[0]) / 2, my = (a[1] + b[1]) / 2;
			double cx = mx + (wrist[0] - mx) * 0.28, cy = my + (wrist[1] - my) * 0.28;
			mem.quadTo(cx, cy, b[0], b[1]);
		}
		mem.quadTo(10, 96, root[0], root[1]);
		mem.closePath();
		gb.setPaint(new RadialGradientPaint(new Point2D.Double(wrist[0], wrist[1]), 100f, new float[]{0f, 1f}, new Color[]{col(skin1), col(skin2)}));
		gb.fill(mem);
		// Adern
		Shape old = gb.getClip();
		gb.setClip(mem);
		java.util.Random r = new java.util.Random(id.hashCode());
		for (int i = 0; i < 26; i++) {
			double a = r.nextDouble() * 1.6 + 0.1, l = 30 + r.nextDouble() * 60;
			double x = wrist[0], y = wrist[1];
			Path2D v = new Path2D.Double();
			v.moveTo(x, y);
			for (int k = 0; k < 6; k++) {
				a += (r.nextDouble() - 0.5) * 0.5;
				x += Math.cos(a) * l / 6;
				y += Math.sin(a) * l / 6;
				v.lineTo(x, y);
			}
			gb.setStroke(new BasicStroke(0.7f));
			gb.setColor(col(vein, 0.55));
			gb.draw(v);
			if (veinGlow > 0) {
				gg.setStroke(new BasicStroke(1f));
				gg.setColor(col(vein, veinGlow));
				gg.draw(v);
			}
		}
		gb.setClip(old);
		if (edgeGlow != 0) {
			gg.setStroke(new BasicStroke(1.6f));
			gg.setColor(col(edgeGlow, 0.8));
			gg.draw(mem);
		}
		gb.setStroke(new BasicStroke(0.9f));
		gb.setColor(col(bone, 0.9));
		gb.draw(mem);
		// Knochen
		gb.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		gb.setColor(col(bone));
		gb.draw(new Line2D.Double(root[0], root[1], wrist[0], wrist[1]));
		for (double[] t : tips) {
			gb.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			gb.setColor(col(bone));
			gb.draw(new Line2D.Double(wrist[0], wrist[1], t[0], t[1]));
			gb.setStroke(new BasicStroke(1f));
			gb.setColor(col(lerp(bone, 0xFFFFFF, 0.35)));
			gb.draw(new Line2D.Double(wrist[0], wrist[1] - 0.6, t[0], t[1] - 0.6));
		}
		// Kralle
		gb.setColor(col(lerp(bone, 0x000000, 0.4)));
		gb.fill(new Polygon(new int[]{56, 66, 60}, new int[]{28, 22, 34}, 3));
		wEnd(id);
	}

	/** Schmetterlingsflügel mit Muster. */
	static void butterfly(String id, int c1, int c2, int edge, int spot, int glow, boolean veins) throws Exception {
		wBegin();
		Shape up = new Ellipse2D.Double(-6, -4, 1, 1);
		AffineTransform tf = new AffineTransform();
		Path2D upper = new Path2D.Double();
		upper.moveTo(4, 76);
		upper.curveTo(20, 10, 90, -2, 122, 18);
		upper.curveTo(128, 40, 100, 66, 60, 74);
		upper.closePath();
		Path2D lower = new Path2D.Double();
		lower.moveTo(4, 80);
		lower.curveTo(50, 74, 98, 88, 94, 112);
		lower.curveTo(86, 128, 40, 122, 4, 84);
		lower.closePath();
		for (Shape s : new Shape[]{lower, upper}) {
			gb.setPaint(new RadialGradientPaint(new Point2D.Double(6, 78), 120f, new float[]{0f, 0.65f, 1f}, new Color[]{col(c1), col(c2), col(edge)}));
			gb.fill(s);
			Shape old = gb.getClip();
			gb.setClip(s);
			if (veins) {
				gb.setStroke(new BasicStroke(1.1f));
				gb.setColor(col(edge, 0.85));
				for (int i = 0; i < 9; i++) {
					double a = Math.toRadians(-70 + i * 17);
					gb.draw(new Line2D.Double(4, 78, 4 + Math.cos(a) * 150, 78 + Math.sin(a) * 150));
				}
			}
			// Randband mit Punkten
			gb.setStroke(new BasicStroke(7f));
			gb.setColor(col(edge));
			gb.draw(s);
			gb.setClip(old);
			gb.setColor(col(spot));
			java.util.Random r = new java.util.Random(id.hashCode() + s.hashCode() % 7);
			PathIterator it = s.getPathIterator(null, 0.5);
			double[] q = new double[6];
			int k = 0;
			while (!it.isDone()) {
				int tp = it.currentSegment(q);
				if (tp != PathIterator.SEG_CLOSE && k++ % 5 == 0 && q[0] > 30) gb.fill(new Ellipse2D.Double(q[0] - 1.4 - (q[0] - 6) * 0.03, q[1] - 1.4, 2.8, 2.8));
				it.next();
			}
			if (glow != 0) {
				gg.setStroke(new BasicStroke(1.4f));
				gg.setColor(col(glow, 0.85));
				gg.draw(s);
			}
		}
		// Augenflecken
		for (double[] e : new double[][]{{84, 30, 9}, {62, 98, 6}}) {
			gb.setColor(col(edge));
			gb.fill(new Ellipse2D.Double(e[0] - e[2], e[1] - e[2], e[2] * 2, e[2] * 2));
			gb.setColor(col(spot));
			gb.fill(new Ellipse2D.Double(e[0] - e[2] * 0.7, e[1] - e[2] * 0.7, e[2] * 1.4, e[2] * 1.4));
			gb.setColor(col(c2));
			gb.fill(new Ellipse2D.Double(e[0] - e[2] * 0.4, e[1] - e[2] * 0.4, e[2] * 0.8, e[2] * 0.8));
			if (glow != 0) {
				gg.setColor(col(glow, 0.9));
				gg.fill(new Ellipse2D.Double(e[0] - e[2] * 0.4, e[1] - e[2] * 0.4, e[2] * 0.8, e[2] * 0.8));
			}
		}
		wEnd(id);
	}

	/** Kristall-/Energie-Flügel: Splitter, die vom Rücken ausstrahlen. */
	static void shards(String id, int c1, int c2, int glow, boolean wire) throws Exception {
		wBegin();
		java.util.Random r = new java.util.Random(id.hashCode());
		for (int i = 0; i < 11; i++) {
			double s = i / 10.0;
			double a = Math.toRadians(-62 + s * 112);
			double len = 115 - Math.abs(s - 0.25) * 70 + r.nextDouble() * 8;
			double w = 9 + r.nextDouble() * 5;
			double bx = 6 + s * 8, by = 76 + s * 4;
			double dx = Math.cos(a), dy = Math.sin(a), nx = -dy, ny = dx;
			Path2D p = new Path2D.Double();
			p.moveTo(bx, by);
			p.lineTo(bx + dx * len * 0.55 + nx * w, by + dy * len * 0.55 + ny * w);
			p.lineTo(bx + dx * len, by + dy * len);
			p.lineTo(bx + dx * len * 0.6 - nx * w * 0.6, by + dy * len * 0.6 - ny * w * 0.6);
			p.closePath();
			if (!wire) {
				gb.setPaint(new GradientPaint((float) bx, (float) by, col(c1, 0.95), (float) (bx + dx * len), (float) (by + dy * len), col(c2, 0.75)));
				gb.fill(p);
				gb.setColor(col(0xFFFFFF, 0.45));
				gb.draw(new Line2D.Double(bx, by, bx + dx * len, by + dy * len));
			} else {
				gb.setColor(col(c1, 0.35));
				gb.fill(p);
			}
			gb.setStroke(new BasicStroke(1f));
			gb.setColor(col(c2));
			gb.draw(p);
			gg.setStroke(new BasicStroke(wire ? 1.8f : 1.2f));
			gg.setColor(col(glow, wire ? 1 : 0.7));
			gg.draw(p);
			if (wire) {
				for (int k = 1; k < 4; k++) {
					double f = k / 4.0;
					gg.draw(new Line2D.Double(bx + dx * len * f + nx * w * f * 0.8, by + dy * len * f + ny * w * f * 0.8,
						bx + dx * len * f - nx * w * f * 0.5, by + dy * len * f - ny * w * f * 0.5));
				}
			}
		}
		wEnd(id);
	}

	/** Flammen- oder Blütenblatt-Flügel: viele geschwungene Zungen. */
	static void tongues(String id, int c1, int c2, int c3, int glow, boolean petals) throws Exception {
		wBegin();
		java.util.Random r = new java.util.Random(id.hashCode());
		for (int layer = 0; layer < 3; layer++)
			for (int i = 0; i < 16; i++) {
				double s = i / 15.0;
				double a = Math.toRadians(-60 + s * 115 + r.nextDouble() * 6);
				double len = (100 - Math.abs(s - 0.3) * 55) * (1 - layer * 0.25);
				double w = petals ? 16 - layer * 3 : 10 - layer * 2;
				double bx = 6, by = 78;
				double dx = Math.cos(a), dy = Math.sin(a), nx = -dy, ny = dx;
				double curl = petals ? 0 : (r.nextDouble() - 0.3) * 18;
				Path2D p = new Path2D.Double();
				p.moveTo(bx + nx * 2, by + ny * 2);
				p.curveTo(bx + dx * len * 0.4 + nx * w, by + dy * len * 0.4 + ny * w, bx + dx * len * 0.8 + nx * (w * 0.4 + curl),
					by + dy * len * 0.8 + ny * (w * 0.4 + curl), bx + dx * len + nx * curl, by + dy * len + ny * curl);
				p.curveTo(bx + dx * len * 0.7 - nx * (w * 0.3 - curl), by + dy * len * 0.7 - ny * (w * 0.3 - curl), bx + dx * len * 0.35 - nx * w * 0.8,
					by + dy * len * 0.35 - ny * w * 0.8, bx - nx * 2, by - ny * 2);
				p.closePath();
				int cc = layer == 0 ? c1 : layer == 1 ? c2 : c3;
				gb.setPaint(new GradientPaint((float) bx, (float) by, col(c3), (float) (bx + dx * len), (float) (by + dy * len), col(cc, petals ? 1 : 0.85)));
				gb.fill(p);
				gb.setStroke(new BasicStroke(0.7f));
				gb.setColor(col(lerp(cc, 0x000000, 0.35), 0.7));
				gb.draw(p);
				gg.setPaint(new GradientPaint((float) bx, (float) by, col(glow, petals ? 0.15 : 0.8), (float) (bx + dx * len), (float) (by + dy * len), col(glow, petals ? 0.5 : 0.1)));
				gg.fill(p);
			}
		wEnd(id);
	}

	static void wings() throws Exception {
		// Gefiederte Flügel
		feathered("gold_angel", 0xFFF4D8, 0xE8B83A, 0x8A6A1A, 0xFFD86A, 0.75, null);
		feathered("swan", 0xFFFFFF, 0xE8EEF4, 0x9AA4B4, 0, 0, null);
		feathered("dark_angel", 0x2A2A34, 0x0A0A10, 0x000000, 0xB04AFF, 0.6, null);
		feathered("owl", 0xE8D4B0, 0x8A5A2A, 0x3A2410, 0, 0, (f, bx, by, a, len, w, row, s) -> {
			gb.setStroke(new BasicStroke(2f));
			gb.setColor(col(0x4A2E14, 0.75));
			double dx = Math.cos(a), dy = Math.sin(a), nx = -dy, ny = dx;
			for (int k = 1; k < 5; k++) {
				double f2 = k / 5.0;
				gb.draw(new Line2D.Double(bx + dx * len * f2 + nx * w, by + dy * len * f2 + ny * w, bx + dx * len * f2 - nx * w, by + dy * len * f2 - ny * w));
			}
		});
		feathered("peacock", 0x1A5A8A, 0x1AC88A, 0x0A2A3A, 0x3AFFC8, 0.35, (f, bx, by, a, len, w, row, s) -> {
			if (row != 0) return;
			double ex = bx + Math.cos(a) * len * 0.78, ey = by + Math.sin(a) * len * 0.78;
			gb.setColor(col(0xE8B83A));
			gb.fill(new Ellipse2D.Double(ex - 5, ey - 5, 10, 10));
			gb.setColor(col(0x1AC8B0));
			gb.fill(new Ellipse2D.Double(ex - 3.6, ey - 3.6, 7.2, 7.2));
			gb.setColor(col(0x0A1A5A));
			gb.fill(new Ellipse2D.Double(ex - 2, ey - 2, 4, 4));
			gg.setColor(col(0x3AE8FF, 0.8));
			gg.fill(new Ellipse2D.Double(ex - 2, ey - 2, 4, 4));
		});
		feathered("hummingbird", 0x2AC86A, 0x1A6AA0, 0x0A2A1A, 0x6AFFC8, 0.4, null);
		feathered("galaxy_feathers", 0x2A1A5A, 0x0A0A2A, 0x05051A, 0xB070FF, 0.55, (f, bx, by, a, len, w, row, s) -> {
			java.util.Random r = new java.util.Random((long) (bx * 31 + by * 17 + row));
			for (int k = 0; k < 6; k++) {
				double t = r.nextDouble(), o = (r.nextDouble() - 0.5) * w;
				double x = bx + Math.cos(a) * len * t - Math.sin(a) * o, y = by + Math.sin(a) * len * t + Math.cos(a) * o;
				gb.setColor(col(0xFFFFFF, 0.9));
				gb.fill(new Ellipse2D.Double(x - 0.6, y - 0.6, 1.2, 1.2));
				gg.setColor(col(0xE0D0FF, 1));
				gg.fill(new Ellipse2D.Double(x - 0.8, y - 0.8, 1.6, 1.6));
			}
		});
		feathered("ice_feathers", 0xEAF8FF, 0x6AC8FF, 0x2A6A9A, 0xAFEFFF, 0.7, null);
		feathered("rainbow_feathers", 0xFFFFFF, 0xFFFFFF, 0x4A4A5A, 0xFFFFFF, 0.3, (f, bx, by, a, len, w, row, s) -> {
			Color hc = Color.getHSBColor((float) s * 0.85f, 0.75f, 1f);
			gb.setColor(new Color(hc.getRed(), hc.getGreen(), hc.getBlue(), 200));
			gb.fill(f);
		});
		// Hautflügel
		membrane("bat", 0x2A2026, 0x120C10, 0x3A2E34, 0x4A3A44, 0, 0);
		membrane("lava_dragon", 0x6A1A0A, 0x2A0804, 0x2A1A14, 0xFF6A1A, 0.9, 0xFF8A2A);
		membrane("ice_dragon", 0x8AD8FF, 0x2A6AA0, 0xE8F8FF, 0xCFF4FF, 0.5, 0x8AE8FF);
		membrane("shadow_dragon", 0x2A1440, 0x0A0414, 0x1A1022, 0xB04AFF, 0.7, 0xC060FF);
		membrane("emerald_dragon", 0x2AA85A, 0x0A3A1A, 0xD8C890, 0x8AFFB0, 0.35, 0);
		// Schmetterlinge
		butterfly("monarch", 0xFFB03A, 0xE86A10, 0x1A1008, 0xFFFFFF, 0, true);
		butterfly("luna_moth", 0xD8FFE0, 0x8AE0A8, 0x5A8A6A, 0xFFE8A0, 0xC8FFD8, false);
		butterfly("purple_emperor", 0x8A4AE0, 0x3A1A8A, 0x0A0614, 0xE8D8FF, 0xB07AFF, true);
		// Kristall & Energie
		shards("crystal", 0xC8F4FF, 0x3AB8FF, 0x8AE8FF, false);
		shards("amethyst_shards", 0xE8C8FF, 0x8A4AE0, 0xC890FF, false);
		shards("neon_wire", 0x3AF0FF, 0x3AF0FF, 0x3AF0FF, true);
		shards("pink_wire", 0xFF4AC8, 0xFF4AC8, 0xFF4AC8, true);
		// Flammen & Blüten
		tongues("blue_flames", 0x2A6AFF, 0x3AC8FF, 0xE8FAFF, 0x6AD8FF, false);
		tongues("green_flames", 0x1A8A2A, 0x5AE04A, 0xE8FFD8, 0x8AFF6A, false);
		tongues("petals", 0xFF8AB8, 0xFFB8D8, 0xFFF0F6, 0xFFC8E0, true);
		tongues("sunflower", 0xFFC21A, 0xFFD84A, 0x8A5A1A, 0xFFE07A, true);
	}

	// ================================================================ Overlays
	interface OvFn {
		/** x, y: 0..1, kachelbar. Gibt Farbe zurück (schwarz = nichts, wird additiv gezeichnet). */
		double[] px(double x, double y);
	}

	static void overlay(String id, OvFn fn) throws Exception {
		BufferedImage a = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB), b = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 64; y++)
			for (int x = 0; x < 64; x++) a.setRGB(x, y, argb(fn.px((x + 0.5) / 64, (y + 0.5) / 64), 1));
		for (int y = 0; y < 128; y++)
			for (int x = 0; x < 128; x++) b.setRGB(x, y, argb(fn.px(((x + 0.5) / 64) % 1, ((y + 0.5) / 64) % 1), 1));
		save("overlay_" + id, a, false);
		save("overlay_" + id + "_gui", b, false);
	}

	static double heartD(double x, double y) {
		y = -y + 0.15;
		double a = x * x + y * y - 0.1;
		return a * a * a - x * x * y * y * y;
	}

	static void overlays() throws Exception {
		overlay("neon_grid", (x, y) -> {
			double gx = Math.abs((x * 4) % 1 - 0.5), gy = Math.abs((y * 4) % 1 - 0.5);
			double l = Math.max(smooth(0.42, 0.5, gx), smooth(0.42, 0.5, gy));
			return mix(c(0x000000), mix(c(0x3AF0FF), c(0xFF3AD8), y), l);
		});
		overlay("honeycomb", (x, y) -> {
			double[] v = voronoi(x * 4, y * 4, 4, 4, 300);
			double e = 1 - smooth(0.02, 0.09, v[1] - v[0]);
			return mul(c(0xFFC21A), e + 0.08 * v[2]);
		});
		overlay("hearts", (x, y) -> {
			double fx = (x * 4) % 1 - 0.5, fy = (y * 4) % 1 - 0.5;
			int cx = (int) (x * 4), cy = (int) (y * 4);
			if ((cx + cy) % 2 == 1) {
				fx = ((x * 4 + 0.5) % 1) - 0.5;
			}
			double h = heartD(fx * 1.6, fy * 1.6);
			return h < 0 ? c(0xFF3A8A) : mul(c(0xFF3A8A), Math.max(0, 0.25 - h * 40) * 0.6);
		});
		overlay("snowflakes", (x, y) -> {
			double fx = (x * 3) % 1 - 0.5, fy = (y * 3) % 1 - 0.5, r = Math.hypot(fx, fy), a = Math.atan2(fy, fx);
			double arm = Math.pow(Math.abs(Math.cos(a * 3)), 60) * smooth(0.42, 0.3, r);
			double br = Math.pow(Math.abs(Math.cos((a + 0.5) * 3)), 60) * smooth(0.25, 0.18, r) * smooth(0.1, 0.16, r);
			return mul(c(0xCFF4FF), Math.min(1, arm + br + smooth(0.06, 0.03, r)));
		});
		overlay("flames", (x, y) -> {
			double n = fbm(x * 4, y * 4, 4, 4, 5, 310);
			double f = smooth(0.45, 0.75, n);
			return mix(mul(c(0xC8200A), f), c(0xFFE07A), smooth(0.65, 0.85, n));
		});
		overlay("water", (x, y) -> {
			double n = Math.abs(fbm(x * 4, y * 4, 4, 4, 4, 320) - 0.5) * 2;
			return mul(c(0x3AC8FF), Math.pow(1 - n, 6) + 0.12);
		});
		overlay("matrix", (x, y) -> {
			int col = (int) (x * 16), row = (int) (y * 16);
			double head = hash(col, 0, 330);
			double d = ((y - head) % 1 + 1) % 1;
			double on = hash(col, row, 331) > 0.35 ? 1 : 0;
			double fx = (x * 16) % 1, fy = (y * 16) % 1;
			double glyph = fx > 0.2 && fx < 0.8 && fy > 0.15 && fy < 0.85 && hash((int) (fx * 3) + col * 3, (int) (fy * 4) + row * 4, 332) > 0.4 ? 1 : 0;
			return mul(mix(c(0x1AFF5A), c(0xD8FFE0), smooth(0.1, 0, d)), on * glyph * (1 - d));
		});
		overlay("zebra", (x, y) -> {
			double w = Math.sin((x * 4 + Math.sin(y * Math.PI * 2 * 2) * 0.35 + fbm(x * 2, y * 2, 2, 2, 3, 340) * 0.5) * Math.PI * 2);
			return mul(c(0xFFFFFF), smooth(0.1, 0.3, w) * 0.9);
		});
		overlay("leopard", (x, y) -> {
			double[] v = voronoi(x * 5, y * 5, 5, 5, 350);
			double ring = smooth(0.38, 0.3, v[0]) * smooth(0.12, 0.2, v[0]);
			return mix(mul(c(0xE8A03A), 0.35), c(0xFFD06A), ring);
		});
		overlay("diamonds", (x, y) -> {
			double fx = Math.abs((x * 4) % 1 - 0.5), fy = Math.abs((y * 4) % 1 - 0.5);
			double d = fx + fy;
			Color h = Color.getHSBColor((float) ((x + y) * 0.5), 0.7f, 1f);
			return mul(c(h.getRGB() & 0xFFFFFF), smooth(0.4, 0.5, d) * (1 - smooth(0.5, 0.55, d)) + smooth(0.15, 0.0, d) * 0.6);
		});
		overlay("stardust", (x, y) -> {
			double[] o = {0, 0, 0};
			for (int k = 0; k < 3; k++) {
				double[] v = voronoi(x * (6 + k * 3), y * (6 + k * 3), 6 + k * 3, 6 + k * 3, 360 + k);
				double s = smooth(0.12, 0.0, v[0]) * (v[2] > 0.5 ? 1 : 0.3);
				Color h = Color.getHSBColor((float) v[2], 0.5f, 1f);
				add(o, c(h.getRGB() & 0xFFFFFF), s);
			}
			return o;
		});
		overlay("waves", (x, y) -> {
			double w = Math.abs(Math.sin((y * 6 + Math.sin(x * Math.PI * 4) * 0.25) * Math.PI));
			return mul(mix(c(0x1A6AFF), c(0x3AF0E0), x), Math.pow(1 - w, 10) + 0.05);
		});
		overlay("lava_cracks", (x, y) -> {
			double[] v = voronoi(x * 4, y * 4, 4, 4, 370);
			double e = 1 - smooth(0.0, 0.08, v[1] - v[0]);
			return mix(mul(c(0x3A0A04), 0.6), c(0xFF6A1A), e);
		});
		overlay("checker", (x, y) -> {
			int cx = (int) (x * 8), cy = (int) (y * 8);
			double fx = Math.abs((x * 8) % 1 - 0.5), fy = Math.abs((y * 8) % 1 - 0.5);
			double edge = Math.max(smooth(0.4, 0.5, fx), smooth(0.4, 0.5, fy));
			return (cx + cy) % 2 == 0 ? mix(mul(c(0x8A3AFF), 0.45), c(0xD8A8FF), edge) : mul(c(0x8A3AFF), edge * 0.6);
		});
		overlay("plasma", (x, y) -> {
			double v = Math.sin(x * Math.PI * 4) + Math.sin(y * Math.PI * 4) + Math.sin((x + y) * Math.PI * 2) + Math.sin(Math.hypot(x - 0.5, y - 0.5) * Math.PI * 4);
			Color h = Color.getHSBColor((float) (v * 0.12 + 0.5), 0.7f, 1f);
			return mul(c(h.getRGB() & 0xFFFFFF), 0.25 + 0.45 * Math.pow(Math.abs(Math.sin(v * 2)), 3));
		});
		overlay("blossoms", (x, y) -> {
			double fx = (x * 4) % 1 - 0.5, fy = (y * 4) % 1 - 0.5;
			if (((int) (y * 4)) % 2 == 1) fx = ((x * 4 + 0.5) % 1) - 0.5;
			double r = Math.hypot(fx, fy), a = Math.atan2(fy, fx);
			double petal = r < 0.22 + 0.13 * Math.cos(a * 5) ? 1 : 0;
			return r < 0.07 ? c(0xFFE04A) : mul(c(0xFF8AC8), petal);
		});
		overlay("circuit", (x, y) -> {
			double fx = (x * 8) % 1, fy = (y * 8) % 1;
			int cx = (int) (x * 8), cy = (int) (y * 8);
			double h = hash(cx, cy, 380);
			double l = h < 0.5 ? smooth(0.08, 0.02, Math.abs(fy - 0.5)) : smooth(0.08, 0.02, Math.abs(fx - 0.5));
			double node = smooth(0.14, 0.08, Math.hypot(fx - 0.5, fy - 0.5)) * (hash(cx, cy, 381) > 0.6 ? 1 : 0);
			return mul(c(0x3AFF8A), Math.max(l * 0.8, node));
		});
	}
}
