package net.henrysmod;

import java.awt.image.BufferedImage;

/**
 * Politur für alle eingebauten Styles: gleiche Motive, aber glatte Kanten statt Pixel-Treppen, weiche Farbübergänge,
 * plastisches Licht von oben links, Glanzkante und feiner Schatten. Reines Java, damit man es ohne Spiel testen kann.
 */
public final class Polish {
	private Polish() {
	}

	private static int target(String path, int w, int h) {
		if (path.startsWith("gui/") || path.startsWith("misc/")) return 0;
		if (path.startsWith("particle/")) return 64;
		if (path.contains("fire_")) return 64;
		if (path.startsWith("entity/")) return Math.min(256, w * 4);
		return 128;
	}

	public static BufferedImage apply(BufferedImage img, String path) {
		if (img == null) return null;
		int w = img.getWidth(), h = img.getHeight(), goal = target(path, w, h);
		if (goal == 0 || w > 256 || (long) w * h > 512 * 512) return img;
		int[] s = img.getRGB(0, 0, w, h, null, 0, w);
		boolean solid = true;
		for (int p : s)
			if ((p >>> 24) < 8) {
				solid = false;
				break;
			}
		boolean entity = path.startsWith("entity/");
		int px0 = w;
		while (w * 2 <= goal && (long) w * h * 4 <= 512 * 512) {
			s = ArtReal.scale2x(s, w, h);
			w *= 2;
			h *= 2;
		}
		int n = w * h, up = w / px0;
		// Wie grob ist das Motiv? (durchschnittliche Länge gleicher Farbe) → so stark wird geglättet
		int trans = 0, cov = 0;
		for (int y = 0; y < h; y++)
			for (int x = 1; x < w; x++) {
				int a = s[y * w + x - 1], b = s[y * w + x];
				if ((a >>> 24) < 8 || (b >>> 24) < 8) continue;
				cov++;
				if (dist(a, b) > 14) trans++;
			}
		float run = Math.max(up, Math.min(w / 16f, cov / (float) Math.max(1, trans)));
		if (px0 == 32 && !entity) run = Math.min(run, up * 1.15f); // feine Motive (Gesichter) scharf lassen
		float sig = Math.max(0.7f, run * (entity ? 0.26f : 0.36f));
		float[] r = new float[n], g = new float[n], b = new float[n], a = new float[n], c = new float[n];
		for (int i = 0; i < n; i++) {
			int p = s[i];
			if ((p >>> 24) < 8) continue;
			r[i] = (p >> 16) & 255;
			g[i] = (p >> 8) & 255;
			b[i] = p & 255;
			a[i] = p >>> 24;
			c[i] = 1;
		}
		boolean wrap = solid && !entity && w == h;
		float[] cb = blur(c, w, h, sig, wrap), ab = blur(a, w, h, sig, wrap);
		float[] rb = blur(r, w, h, sig, wrap), gb = blur(g, w, h, sig, wrap), bb = blur(b, w, h, sig, wrap);
		float[] lum = new float[n];
		float[] R = new float[n], G = new float[n], B = new float[n];
		for (int i = 0; i < n; i++) {
			if (cb[i] < 0.004f) continue;
			float q = 1 / cb[i];
			float br = rb[i] * q, bg = gb[i] * q, bl = bb[i] * q;
			// starke Kontraste (Umrisse, Edelsteine) behalten mehr vom Original, damit nichts verwaschen aussieht
			float k = 0;
			if (c[i] > 0) {
				float d = (Math.abs(br - r[i]) + Math.abs(bg - g[i]) + Math.abs(bl - b[i])) / 3f;
				k = Math.min(0.42f, d / 110f);
			}
			R[i] = br + (r[i] - br) * k;
			G[i] = bg + (g[i] - bg) * k;
			B[i] = bl + (b[i] - bl) * k;
			lum[i] = (0.3f * R[i] + 0.59f * G[i] + 0.11f * B[i]) / 255f;
		}
		float lsig = Math.max(1f, w / 90f);
		float[] hl = blur(lum, w, h, lsig, wrap), e1 = blur(c, w, h, w / 46f, wrap);
		int[] out = new int[n];
		float unit = w / 64f, rel = (entity ? 1.6f : solid ? 2.4f : 1.9f) * unit, bev = solid || entity ? 0 : 3.4f * unit;
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) {
				int i = y * w + x;
				float cover;
				if (solid || entity) cover = c[i];
				else cover = clamp((cb[i] - 0.5f) * Math.max(1.3f, sig * 1.5f) + 0.5f);
				if (cover <= 0.03f) continue;
				int l = at(x - 1, w, wrap), rr = at(x + 1, w, wrap), u = at(y - 1, h, wrap), dn = at(y + 1, h, wrap);
				float hx = (hl[y * w + rr] - hl[y * w + l]) * rel + (e1[y * w + rr] - e1[y * w + l]) * bev;
				float hy = (hl[dn * w + x] - hl[u * w + x]) * rel + (e1[dn * w + x] - e1[u * w + x]) * bev;
				double nx = -hx, ny = -hy, nl = Math.sqrt(nx * nx + ny * ny + 1);
				nx /= nl;
				ny /= nl;
				double nz = 1 / nl;
				// Licht von oben links, auf ebener Fläche genau 1
				double diff = (nx * -0.50 + ny * -0.62 + nz * 0.60) / 0.60;
				double shade = 1 + (diff - 1) * (diff > 1 ? 0.34 : 0.46);
				shade = Math.max(0.42, Math.min(1.5, shade));
				double hxn = nx * -0.28 + ny * -0.347 + nz * 0.895;
				double spec = Math.pow(Math.max(0, hxn), 60);
				double flat = Math.pow(0.895, 60);
				spec = Math.max(0, spec - flat) * (0.10 + 0.55 * lum[i]);
				float lr = R[i], lg = G[i], lb = B[i], L = lum[i] * 255;
				// etwas satter und kontrastreicher
				float sat = 1.10f;
				lr = L + (lr - L) * sat;
				lg = L + (lg - L) * sat;
				lb = L + (lb - L) * sat;
				double con = 1 + 0.10 * (lum[i] - 0.42);
				double v = shade * con, add = spec * 255 * 0.75;
				double wr = lr * v + add, wg = lg * v + add, wb = lb * v + add, wt = Math.max(0, Math.min(1, (Math.min(wr, Math.min(wg, wb)) - 110) / 80));
				int ir = ci(wr + (knee(wr) - wr) * wt), ig = ci(wg + (knee(wg) - wg) * wt), ib = ci(wb + (knee(wb) - wb) * wt);
				float al = cb[i] > 0.004f ? ab[i] / cb[i] : 0;
				if (solid || entity) al = a[i];
				int ia = ci(al * cover);
				if (ia < 10) continue;
				out[i] = ia << 24 | ir << 16 | ig << 8 | ib;
			}
		BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		o.setRGB(0, 0, w, h, out, 0, w);
		return o;
	}

	private static int at(int v, int n, boolean wrap) {
		return wrap ? Math.floorMod(v, n) : Math.max(0, Math.min(n - 1, v));
	}

	private static float clamp(float v) {
		return Math.max(0, Math.min(1, v));
	}

	/** Helle Stellen sanft abfangen, damit weiße Styles ihre Schattierung behalten. */
	private static double knee(double v) {
		return v <= 190 ? v : 190 + 65 * (1 - Math.exp(-(v - 190) / 62));
	}

	private static int ci(double v) {
		return v < 0 ? 0 : v > 255 ? 255 : (int) (v + 0.5);
	}

	private static int dist(int a, int b) {
		return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
	}

	/** Gauß-Weichzeichner in zwei Durchgängen; wrap = Kachel-Textur (Rand geht auf der anderen Seite weiter). */
	static float[] blur(float[] s, int w, int h, float sig, boolean wrap) {
		int rad = Math.max(1, (int) Math.ceil(sig * 2.4f));
		float[] k = new float[rad + 1];
		float sum = 0;
		for (int i = 0; i <= rad; i++) {
			k[i] = (float) Math.exp(-i * i / (2f * sig * sig));
			sum += i == 0 ? k[i] : 2 * k[i];
		}
		for (int i = 0; i <= rad; i++) k[i] /= sum;
		float[] t = new float[s.length], o = new float[s.length];
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) {
				float v = s[y * w + x] * k[0];
				for (int i = 1; i <= rad; i++) v += (s[y * w + at(x - i, w, wrap)] + s[y * w + at(x + i, w, wrap)]) * k[i];
				t[y * w + x] = v;
			}
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) {
				float v = t[y * w + x] * k[0];
				for (int i = 1; i <= rad; i++) v += (t[at(y - i, h, wrap) * w + x] + t[at(y + i, h, wrap) * w + x]) * k[i];
				o[y * w + x] = v;
			}
		return o;
	}
}
