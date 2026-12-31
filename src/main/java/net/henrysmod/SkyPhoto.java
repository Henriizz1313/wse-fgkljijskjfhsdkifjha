package net.henrysmod;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Macht aus jedem Bild einen passenden Himmel: erkennt echte 360°-Panoramen und Würfel-Kreuze am Inhalt (nicht nur am Format),
 * alles andere wird als Foto winkeltreu rundherum gelegt, mit Horizont auf Augenhöhe und weichem Übergang nach oben und unten.
 */
public final class SkyPhoto {
	public static final String PANO = "360°-Panorama", CROSS = "Würfel-Kreuz", PHOTO = "Foto";

	private SkyPhoto() {
	}

	private static int diff(int a, int b) {
		return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
	}

	/** Einfarbige Balken am Rand (schwarz oder weiß) abschneiden. */
	public static BufferedImage trim(BufferedImage b) {
		int w = b.getWidth(), h = b.getHeight(), x0 = 0, y0 = 0, x1 = w, y1 = h;
		if (w < 32 || h < 32) return b;
		while (y0 < h / 3 && bar(b, 0, y0, 1, 0, w)) y0++;
		while (h - y1 < h / 3 && bar(b, 0, y1 - 1, 1, 0, w)) y1--;
		while (x0 < w / 3 && bar(b, x0, 0, 0, 1, h)) x0++;
		while (w - x1 < w / 3 && bar(b, x1 - 1, 0, 0, 1, h)) x1--;
		// ist fast nur ein Rand da, gehört die Fläche zum Bild (z. B. schwarzer Weltraum oben)
		boolean tb = y0 > 1 && h - y1 > 1 && Math.abs(y0 - (h - y1)) < h / 25 + 3, lr = x0 > 1 && w - x1 > 1 && Math.abs(x0 - (w - x1)) < w / 25 + 3;
		if (!tb) {
			y0 = 0;
			y1 = h;
		}
		if (!lr) {
			x0 = 0;
			x1 = w;
		}
		return tb || lr ? b.getSubimage(x0, y0, x1 - x0, y1 - y0) : b;
	}

	private static boolean bar(BufferedImage b, int x, int y, int dx, int dy, int n) {
		int first = b.getRGB(x, y), lum = (first >> 16 & 255) + (first >> 8 & 255) + (first & 255);
		if (lum > 40 && lum < 725) return false;
		for (int i = 0, st = Math.max(1, n / 200); i < n; i += st) if (diff(first, b.getRGB(x + dx * i, y + dy * i)) > 30) return false;
		return true;
	}

	/** Ist das wirklich ein Rundum-Panorama? Linker und rechter Rand müssen zusammenpassen. */
	private static boolean pano(int[] px, int w, int h) {
		if (Math.abs(w / (double) h - 2) > 0.06) return false;
		long seam = 0, wide = 0;
		int n = 0, st = Math.max(1, h / 200);
		for (int y = 0; y < h; y += st, n++) {
			seam += diff(px[y * w], px[y * w + w - 1]);
			wide += diff(px[y * w], px[y * w + w / 2]);
		}
		return seam <= n * 24L || seam <= n * 45L && seam * 3 < wide;
	}

	/** Ist das wirklich ein Würfel-Kreuz? Die Ecken sind dann leer. */
	private static boolean cross(int[] px, int w, int h) {
		if (Math.abs(w / (double) h - 4 / 3.0) > 0.03) return false;
		int[][] empty = {{0, 0}, {2, 0}, {3, 0}, {0, 2}, {2, 2}, {3, 2}};
		int cw = w / 4, ch = h / 3, ref = px[ch / 2 * w + cw / 2], odd = 0, n = 0;
		for (int[] e : empty) for (int j = 1; j < 8; j++) for (int i = 1; i < 8; i++, n++) {
			int c = px[(e[1] * ch + ch * j / 8) * w + e[0] * cw + cw * i / 8];
			if (c >>> 24 > 8 && diff(c, ref) > 24) odd++;
		}
		return odd * 50 < n;
	}

	public static String kind(int[] px, int w, int h) {
		return pano(px, w, h) ? PANO : cross(px, w, h) ? CROSS : PHOTO;
	}

	private static BufferedImage size(BufferedImage b, int w, int h) {
		// in Hälften verkleinern, sonst flimmern feine Details
		while (b.getWidth() / 2 > w && b.getHeight() / 2 > h) b = draw(b, b.getWidth() / 2, b.getHeight() / 2);
		return draw(b, w, h);
	}

	private static BufferedImage draw(BufferedImage b, int w, int h) {
		BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		var g = o.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.drawImage(b, 0, 0, w, h, null);
		g.dispose();
		return o;
	}

	/** Zeile, in der Himmel und Boden zusammenstoßen (0 = oben, 1 = unten), oder -1. */
	static double horizon(BufferedImage src) {
		int w = 48, h = 64, best = -1;
		BufferedImage b = size(src, w, h);
		double[][] row = new double[h][3];
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			int c = b.getRGB(x, y);
			row[y][0] += (c >> 16 & 255) / (double) w;
			row[y][1] += (c >> 8 & 255) / (double) w;
			row[y][2] += (c & 255) / (double) w;
		}
		double top = 0;
		for (int y = h * 3 / 10; y < h * 9 / 10; y++) {
			double d = 0, near = 0;
			for (int k = 0; k < 3; k++) {
				double a = 0, u = 0;
				for (int i = 1; i <= 6; i++) {
					a += row[y - i][k] / 6;
					u += row[Math.min(h - 1, y + i - 1)][k] / 6;
				}
				d += a - u;
				near += Math.abs(a - u);
			}
			// Boden ist fast immer dunkler als der Himmel darüber
			if (d > 0 && near > top) {
				top = near;
				best = y;
			}
		}
		return top < 60 ? -1 : best / (double) h;
	}

	/** Foto rundherum: gespiegelte Kopien ohne Naht, winkeltreu (nichts wird gestaucht oder läuft oben spitz zusammen). */
	static SkyPresets.Dir photo(BufferedImage src) {
		int sw = src.getWidth(), sh = src.getHeight();
		double a = sw / (double) sh, hor = horizon(src);
		// sehr breite Bilder reichen einmal herum (mit Spiegelung), hohe Bilder kommen viermal
		int n = a >= 1.15 ? 2 : 4;
		double wide = 2 * Math.PI / n, high = wide / a;
		if (a > 2.6) high = wide / 2.6;
		// Hochformat: nur so viel zeigen, wie an den Himmel passt; unten wird abgeschnitten
		double room = 2.3;
		int cut = high > room ? (int) (sh * room / high) : sh;
		if (cut < sh) {
			src = src.getSubimage(0, 0, sw, cut);
			hor = hor * sh / cut > 0.95 ? -1 : hor * sh / cut;
			high = room;
		}
		// kleine Bilder vorher glatt vergrößern, sonst sieht man Klötzchen
		int tw = Math.max(sw, Math.min(3072, 6144 / n)), th = Math.max(8, (int) Math.round(src.getHeight() * (double) tw / sw));
		if (tw > sw) src = draw(src, tw, th);
		int w = src.getWidth(), h = src.getHeight();
		int[] px = src.getRGB(0, 0, w, h, null, 0, w);
		int bw = 24, bh = Math.max(6, Math.min(48, 24 * h / w));
		BufferedImage small = size(src, bw, bh);
		int[] soft = small.getRGB(0, 0, bw, bh, null, 0, bw);
		int topC = avg(soft, bw, 0, Math.max(1, bh / 12)), botC = SkyPresets.mix(avg(soft, bw, bh - Math.max(1, bh / 5), bh), 0xFF000000, 0.3);
		// Unterkante leicht unter Augenhöhe; ist im Bild ein Horizont, kommt der genau auf Augenhöhe
		double bot = hor > 0 ? -(1 - hor) * high : -Math.min(0.3, high * 0.16), top = bot + high;
		double fade = Math.min(0.45, high * 0.28), lift = high;
		return (x, y, z) -> {
			double lon = Math.atan2(x, -z), lat = Math.asin(Math.max(-0.99999, Math.min(0.99999, y)));
			double v = Math.log(Math.tan(Math.PI / 4 + lat / 2));
			double s = lon / wide + 0.5;
			s = s - 2 * Math.floor(s / 2);
			double fx = s < 1 ? s : 2 - s, fy = (top - v) / lift;
			// außerhalb geht der Bildrand weiter, schnell unscharf und dann einfarbig
			double my = Math.abs(fy) % 2;
			if (my > 1) my = 2 - my;
			if (fy > 1) my = 1;
			if (fy < 0) my = 0;
			double over = v > top - fade ? (v - top + fade) / fade : v < bot + fade * 0.4 ? (bot + fade * 0.4 - v) / fade : 0;
			if (over <= 0) return cubic(px, w, h, fx * w, my * h);
			int far = v > 0 ? topC : botC;
			double k1 = SkyPresets.smooth(0, 0.95, over), k2 = SkyPresets.smooth(0.5, 2.2, over);
			int blur = cubic(soft, bw, bh, fx * bw, my * bh);
			int c = k1 >= 1 ? blur : SkyPresets.mix(cubic(px, w, h, fx * w, my * h), blur, k1);
			return SkyPresets.mix(c, far, k2);
		};
	}

	private static int avg(int[] px, int w, int y0, int y1) {
		long r = 0, g = 0, b = 0, n = 0;
		for (int i = y0 * w; i < y1 * w; i++, n++) {
			r += px[i] >> 16 & 255;
			g += px[i] >> 8 & 255;
			b += px[i] & 255;
		}
		return 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
	}

	private static double kern(int i, double t) {
		// weiche Kurve ohne sichtbare Pixelkanten
		double x = Math.abs(t - (i - 1));
		return x < 1 ? (7 * x * x * x - 12 * x * x + 16 / 3.0) / 6 : x < 2 ? (-7 / 3.0 * x * x * x + 12 * x * x - 20 * x + 32 / 3.0) / 6 : 0;
	}

	/** Bildpunkt weich ablesen, an den Rändern gespiegelt. */
	private static int cubic(int[] px, int w, int h, double fx, double fy) {
		fx -= 0.5;
		fy -= 0.5;
		int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy);
		double tx = fx - x0, ty = fy - y0, r = 0, g = 0, b = 0;
		double k0 = kern(0, tx), k1 = kern(1, tx), k2 = kern(2, tx), k3 = kern(3, tx);
		int a0 = mir(x0 - 1, w), a1 = mir(x0, w), a2 = mir(x0 + 1, w), a3 = mir(x0 + 2, w);
		for (int j = 0; j < 4; j++) {
			double kj = kern(j, ty);
			int o = mir(y0 - 1 + j, h) * w, p0 = px[o + a0], p1 = px[o + a1], p2 = px[o + a2], p3 = px[o + a3];
			r += kj * (k0 * (p0 >> 16 & 255) + k1 * (p1 >> 16 & 255) + k2 * (p2 >> 16 & 255) + k3 * (p3 >> 16 & 255));
			g += kj * (k0 * (p0 >> 8 & 255) + k1 * (p1 >> 8 & 255) + k2 * (p2 >> 8 & 255) + k3 * (p3 >> 8 & 255));
			b += kj * (k0 * (p0 & 255) + k1 * (p1 & 255) + k2 * (p2 & 255) + k3 * (p3 & 255));
		}
		return SkyPresets.rgb(r / 255, g / 255, b / 255);
	}

	private static int mir(int i, int n) {
		i = Math.floorMod(i, 2 * n);
		return i < n ? i : 2 * n - 1 - i;
	}
}
