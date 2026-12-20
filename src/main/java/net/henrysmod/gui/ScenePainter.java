package net.henrysmod.gui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Malt die Hintergrund-Szenen in voller Auflösung mit Kantenglättung: Himmel, Berge, Wälder, Städte, Wasser,
 * Licht und Nebel. Alles wird aus weichen Verläufen aufgebaut, damit es nicht pixelig aussieht.
 */
final class ScenePainter {
	final Graphics2D g;
	private final BufferedImage img;
	private final int w, h;
	private final Random r;
	private final float u; // Maßstab: 1 = 1080 Pixel Höhe

	ScenePainter(BufferedImage img, long seed) {
		this.w = img.getWidth();
		this.h = img.getHeight();
		this.img = img;
		this.g = img.createGraphics();
		this.r = new Random(seed);
		this.u = h / 1080f;
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
	}

	void done() {
		g.dispose();
		finish(img, r.nextLong());
	}

	/**
	 * Macht das Bild realistischer: helle Stellen (Sonne, Lampen, Mond, Fenster) bekommen einen weichen Lichtschein
	 * wie bei einer Kamera, und ein feines Filmkorn verhindert Farbstreifen in den Verläufen.
	 */
	static void finish(BufferedImage img, long seed) {
		int w = img.getWidth(), h = img.getHeight();
		int dw = Math.max(8, w / 8), dh = Math.max(8, h / 8);
		BufferedImage small = new BufferedImage(dw, dh, BufferedImage.TYPE_INT_RGB);
		Graphics2D sg = small.createGraphics();
		sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		sg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		sg.drawImage(img, 0, 0, dw, dh, null);
		sg.dispose();
		int[] sp = small.getRGB(0, 0, dw, dh, null, 0, dw);
		float[][] ch = new float[3][dw * dh];
		for (int i = 0; i < sp.length; i++) {
			int c = sp[i];
			float rr = ((c >> 16) & 255) / 255f, gg = ((c >> 8) & 255) / 255f, bb = (c & 255) / 255f;
			float lum = 0.3f * rr + 0.59f * gg + 0.11f * bb;
			float f = Math.max(0, (lum - 0.5f) / 0.5f);
			f = f * f;
			ch[0][i] = rr * f;
			ch[1][i] = gg * f;
			ch[2][i] = bb * f;
		}
		int rad = Math.max(2, dh / 40);
		for (float[] a : ch)
			for (int pass = 0; pass < 3; pass++) {
				boxBlur(a, dw, dh, rad, true);
				boxBlur(a, dw, dh, rad, false);
			}
		for (int i = 0; i < sp.length; i++)
			sp[i] = 0xFF000000 | clamp255(ch[0][i] * 255) << 16 | clamp255(ch[1][i] * 255) << 8 | clamp255(ch[2][i] * 255);
		small.setRGB(0, 0, dw, dh, sp, 0, dw);
		BufferedImage bloom = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		Graphics2D bg = bloom.createGraphics();
		bg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		bg.drawImage(small, 0, 0, w, h, null);
		bg.dispose();
		int[] px = img.getRGB(0, 0, w, h, null, 0, w);
		int[] bl = bloom.getRGB(0, 0, w, h, null, 0, w);
		// leichte Weichzeichnung (wie eine echte Kamera-Linse): harte Kanten werden natürlicher
		int[] soft = softened(px, w, h, Math.max(1, Math.round(h / 900f)));
		// feine Struktur (Wolken/Oberflächen-Rauschen), damit Flächen nicht glatt wie Plastik wirken
		float[] tex = texture(w, h, seed);
		Random rnd = new Random(seed);
		for (int i = 0; i < px.length; i++) {
			int c = px[i], b = bl[i], sf = soft[i];
			float grain = (rnd.nextFloat() + rnd.nextFloat() - 1f) * 2.6f;
			float tx = tex[i];
			int out = c & 0xFF000000;
			float[] v = new float[3];
			for (int k = 0; k < 3; k++) {
				int sh = 16 - k * 8;
				float a = (((c >> sh) & 255) * 0.55f + ((sf >> sh) & 255) * 0.45f) / 255f, l = ((b >> sh) & 255) / 255f * 0.85f;
				float x = 1 - (1 - a) * (1 - l); // Lichtschein „aufhellend“ dazumischen
				x *= 1 + tx;
				v[k] = x;
			}
			// filmischer Look: weiche S-Kurve, Schatten leicht kühl, Lichter leicht warm
			float lum = 0.3f * v[0] + 0.59f * v[1] + 0.11f * v[2];
			for (int k = 0; k < 3; k++) {
				float x = Math.max(0, v[k]);
				x = x * x * (3 - 2 * Math.min(1, x)) * 0.35f + x * 0.65f;
				x = lum + (x - lum) * 1.08f;
				float shadow = (1 - Math.min(1, lum * 2.2f)) * 0.025f, high = Math.max(0, lum - 0.6f) * 0.05f;
				if (k == 2) x += shadow - high * 0.6f;
				if (k == 0) x += high - shadow * 0.4f;
				out |= clamp255(x * 255 + grain) << (16 - k * 8);
			}
			px[i] = out;
		}
		img.setRGB(0, 0, w, h, px, 0, w);
	}

	/** Weichgezeichnete Kopie (Box-Blur, 2 Durchgänge). */
	private static int[] softened(int[] px, int w, int h, int rad) {
		float[][] ch = new float[3][w * h];
		for (int i = 0; i < px.length; i++) {
			int c = px[i];
			ch[0][i] = (c >> 16) & 255;
			ch[1][i] = (c >> 8) & 255;
			ch[2][i] = c & 255;
		}
		for (float[] a : ch)
			for (int pass = 0; pass < 2; pass++) {
				boxBlur(a, w, h, rad, true);
				boxBlur(a, w, h, rad, false);
			}
		int[] out = new int[px.length];
		for (int i = 0; i < out.length; i++) out[i] = clamp255(ch[0][i]) << 16 | clamp255(ch[1][i]) << 8 | clamp255(ch[2][i]);
		return out;
	}

	/** Weiches Mehrstufen-Rauschen (±4 %), wie Struktur in Wolken, Wänden und Wasser. */
	private static float[] texture(int w, int h, long seed) {
		float[] out = new float[w * h];
		Random r = new Random(seed ^ 0x5DEECE66DL);
		float amp = 0.022f;
		for (int oct = 0; oct < 4; oct++) {
			int cell = Math.max(2, (int) (h / (12f * (1 << oct) * 1.0f)));
			int gw = w / cell + 2, gh = h / cell + 2;
			float[] g = new float[gw * gh];
			for (int i = 0; i < g.length; i++) g[i] = r.nextFloat() * 2 - 1;
			for (int y = 0; y < h; y++) {
				float fy = y / (float) cell;
				int y0 = (int) fy;
				float ty = fy - y0;
				ty = ty * ty * (3 - 2 * ty);
				for (int x = 0; x < w; x++) {
					float fx = x / (float) cell;
					int x0 = (int) fx;
					float tx = fx - x0;
					tx = tx * tx * (3 - 2 * tx);
					float a = g[y0 * gw + x0], b = g[y0 * gw + x0 + 1], c = g[(y0 + 1) * gw + x0], d = g[(y0 + 1) * gw + x0 + 1];
					out[y * w + x] += ((a + (b - a) * tx) * (1 - ty) + (c + (d - c) * tx) * ty) * amp;
				}
			}
			amp *= 0.6f;
		}
		return out;
	}

	private static int clamp255(float v) {
		return Math.max(0, Math.min(255, Math.round(v)));
	}

	private static void boxBlur(float[] a, int w, int h, int rad, boolean horiz) {
		int n = horiz ? w : h, lines = horiz ? h : w;
		float[] line = new float[n];
		for (int l = 0; l < lines; l++) {
			for (int i = 0; i < n; i++) line[i] = a[horiz ? l * w + i : i * w + l];
			float sum = 0;
			for (int i = -rad; i <= rad; i++) sum += line[Math.max(0, Math.min(n - 1, i))];
			for (int i = 0; i < n; i++) {
				a[horiz ? l * w + i : i * w + l] = sum / (2 * rad + 1);
				sum += line[Math.min(n - 1, i + rad + 1)] - line[Math.max(0, i - rad)];
			}
		}
	}

	// ---------- Farben ----------

	static Color c(int rgb) {
		return new Color(rgb & 0xFFFFFF);
	}

	static Color c(int rgb, float a) {
		return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, Math.max(0, Math.min(255, Math.round(a * 255))));
	}

	static int mix(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int rr = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int gg = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bb = Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return (rr << 16) | (gg << 8) | bb;
	}

	float rnd(float a, float b) {
		return a + r.nextFloat() * (b - a);
	}

	// ---------- Grundformen ----------

	/** Senkrechter Verlauf über den ganzen Himmel (Farben gleichmäßig verteilt). */
	void sky(int... cols) {
		float[] f = new float[cols.length];
		Color[] cs = new Color[cols.length];
		for (int i = 0; i < cols.length; i++) {
			f[i] = i / (float) (cols.length - 1);
			cs[i] = c(cols[i]);
		}
		g.setPaint(new LinearGradientPaint(0, 0, 0, h, f, cs));
		g.fill(new Rectangle2D.Float(0, 0, w, h));
	}

	/** Weiches Leuchten (Mond, Sonne, Laterne, Stadtlicht). */
	void glow(float x, float y, float rad, int col, float a) {
		if (rad <= 1) return;
		g.setPaint(new RadialGradientPaint(new Point2D.Float(x, y), rad, new float[]{0f, 0.25f, 1f},
			new Color[]{c(col, a), c(col, a * 0.45f), c(col, 0)}));
		g.fill(new Ellipse2D.Float(x - rad, y - rad, rad * 2, rad * 2));
	}

	void ellipse(float x, float y, float rx, float ry, Color col) {
		g.setColor(col);
		g.fill(new Ellipse2D.Float(x - rx, y - ry, rx * 2, ry * 2));
	}

	/** Waagrechtes Band (Nebel, Dunst) mit weichem Rand oben und unten. */
	void haze(float y0, float y1, int col, float a) {
		float mid = (y0 + y1) / 2;
		g.setPaint(new LinearGradientPaint(0, y0, 0, y1, new float[]{0f, 0.5f, 1f}, new Color[]{c(col, 0), c(col, a), c(col, 0)}));
		g.fill(new Rectangle2D.Float(0, y0, w, y1 - y0));
		if (mid < 0) return;
	}

	/** Dunkler Rand ums Bild. */
	void vignette(float a) {
		float rad = (float) Math.hypot(w, h) * 0.62f;
		g.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h / 2f), rad, new float[]{0.55f, 1f},
			new Color[]{c(0, 0), c(0, a)}));
		g.fill(new Rectangle2D.Float(0, 0, w, h));
	}

	void stars(int n, float maxY, int col) {
		for (int i = 0; i < n; i++) {
			float x = rnd(0, w), y = rnd(0, maxY);
			float s = r.nextFloat() < 0.08f ? rnd(1.6f, 2.6f) * u : rnd(0.6f, 1.4f) * u;
			float a = rnd(0.35f, 1f) * (1 - y / maxY * 0.6f);
			ellipse(x, y, s, s, c(col, a));
			if (s > 1.8f * u) glow(x, y, s * 6, col, 0.25f);
		}
	}

	void moon(float x, float y, float rad, int col) {
		glow(x, y, rad * 7, col, 0.22f);
		glow(x, y, rad * 2.6f, col, 0.35f);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(x - rad * 0.3f, y - rad * 0.3f), rad * 1.3f,
			new float[]{0f, 1f}, new Color[]{c(0xFFFFFF), c(mix(col, 0x9AA0B0, 0.35f))}));
		g.fill(new Ellipse2D.Float(x - rad, y - rad, rad * 2, rad * 2));
		for (int i = 0; i < 6; i++) {
			float cx = x + rnd(-0.6f, 0.5f) * rad, cy = y + rnd(-0.5f, 0.6f) * rad, cr = rnd(0.08f, 0.22f) * rad;
			ellipse(cx, cy, cr, cr, c(0x8A90A0, 0.18f));
		}
	}

	void sun(float x, float y, float rad, int col) {
		glow(x, y, rad * 12, col, 0.35f);
		glow(x, y, rad * 4, col, 0.55f);
		glow(x, y, rad * 1.6f, 0xFFFFF0, 0.9f);
		ellipse(x, y, rad, rad, c(mix(col, 0xFFFFFF, 0.6f)));
	}

	/** Bergkette (Mittelpunkt-Verschiebung), mit Verlauf gefüllt. */
	Path2D ridge(float baseY, float amp, float rough, int top, int bottom) {
		int n = 256;
		float[] ys = new float[n + 1];
		ys[0] = rnd(-1, 1);
		ys[n] = rnd(-1, 1);
		float a = 1f;
		for (int step = n; step > 1; step /= 2) {
			for (int i = 0; i < n; i += step) {
				int m = i + step / 2;
				ys[m] = (ys[i] + ys[i + step]) / 2 + rnd(-a, a);
			}
			a *= rough;
		}
		Path2D.Float p = new Path2D.Float();
		p.moveTo(0, h);
		for (int i = 0; i <= n; i++) p.lineTo(i * w / (float) n, baseY - ys[i] * amp);
		p.lineTo(w, h);
		p.closePath();
		g.setPaint(new LinearGradientPaint(0, baseY - amp, 0, h, new float[]{0f, 1f}, new Color[]{c(top), c(bottom)}));
		g.fill(p);
		return p;
	}

	/** Schnee auf Berggipfeln: helle Kappe über einer Höhe. */
	void snowCaps(Path2D ridge, float aboveY, int col) {
		java.awt.Shape old = g.getClip();
		g.clip(ridge);
		g.setPaint(new LinearGradientPaint(0, aboveY - 120 * u, 0, aboveY + 40 * u, new float[]{0f, 1f}, new Color[]{c(col, 0.85f), c(col, 0)}));
		g.fill(new Rectangle2D.Float(0, 0, w, aboveY + 40 * u));
		g.setClip(old);
	}

	/** Tanne aus gezackten Ästen; snow != 0: verschneit. */
	void pine(float x, float base, float hgt, int col, int snow) {
		g.setColor(c(mix(col, 0x000000, 0.3f)));
		g.fill(new Rectangle2D.Float(x - hgt * 0.016f, base - hgt * 0.14f, hgt * 0.032f, hgt * 0.15f));
		int layers = 6 + r.nextInt(3);
		for (int i = 0; i < layers; i++) {
			float t = (i + 1) / (float) layers;
			float yTop = base - hgt + i * hgt * 0.78f / layers;
			float yBot = yTop + hgt * 0.24f + t * hgt * 0.06f;
			float half = hgt * (0.05f + 0.25f * t) * rnd(0.85f, 1.1f);
			Path2D.Float p = new Path2D.Float();
			p.moveTo(x, yTop);
			int pts = 7;
			for (int k = 0; k <= pts; k++) {
				float f = k / (float) pts;
				float px = x - half + f * half * 2;
				float droop = (float) Math.sin(f * Math.PI) * -hgt * 0.03f;
				float py = yBot + droop + (k % 2 == 0 ? hgt * 0.015f : -hgt * 0.02f) + rnd(-1, 1) * hgt * 0.006f;
				if (k == 0) p.lineTo(px, py);
				else p.lineTo(px, py);
			}
			p.closePath();
			g.setColor(c(mix(col, 0x000000, 0.12f * (1 - t))));
			g.fill(p);
			if (snow != 0) {
				Path2D.Float s = new Path2D.Float();
				s.moveTo(x, yTop);
				s.lineTo(x - half * 0.78f, yTop + (yBot - yTop) * 0.72f);
				s.quadTo(x, yTop + (yBot - yTop) * 0.45f, x + half * 0.78f, yTop + (yBot - yTop) * 0.72f);
				s.closePath();
				g.setColor(c(snow, 0.92f));
				g.fill(s);
			}
		}
	}

	/** Viele Tannen in einer Reihe, nach hinten heller durch Dunst. */
	void forest(float baseY, float hMin, float hMax, int col, int fog, float fogAmt, int snow, float density) {
		int n = Math.round(w / (hMax * 0.22f) * density);
		int cc = mix(col, fog, fogAmt);
		int sn = snow == 0 ? 0 : mix(snow, fog, fogAmt * 0.7f);
		for (int i = 0; i < n; i++) {
			float x = rnd(-hMax * 0.2f, w + hMax * 0.2f);
			pine(x, baseY + rnd(0, hMax * 0.08f), rnd(hMin, hMax), cc, sn);
		}
		g.setColor(c(cc));
		g.fill(new Rectangle2D.Float(0, baseY + hMax * 0.05f, w, h));
	}

	/** Laubbaum aus vielen Blätterwolken. */
	void tree(float x, float base, float size, int[] leaves, int trunk) {
		g.setColor(c(trunk));
		Path2D.Float t = new Path2D.Float();
		t.moveTo(x - size * 0.05f, base);
		t.quadTo(x - size * 0.02f, base - size * 0.4f, x - size * 0.03f, base - size * 0.6f);
		t.lineTo(x + size * 0.03f, base - size * 0.6f);
		t.quadTo(x + size * 0.02f, base - size * 0.4f, x + size * 0.06f, base);
		t.closePath();
		g.fill(t);
		g.setStroke(new BasicStroke(size * 0.02f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new Line2D.Float(x, base - size * 0.45f, x - size * 0.22f, base - size * 0.7f));
		g.draw(new Line2D.Float(x, base - size * 0.5f, x + size * 0.25f, base - size * 0.72f));
		for (int i = 0; i < 70; i++) {
			float a = rnd(0, (float) Math.PI * 2), d = (float) Math.sqrt(r.nextFloat());
			float cx = x + (float) Math.cos(a) * d * size * 0.42f, cy = base - size * 0.78f + (float) Math.sin(a) * d * size * 0.3f;
			float rr = size * rnd(0.06f, 0.12f);
			float light = (float) ((Math.sin(a) * -0.5 + 0.5) * 0.5 + (1 - d) * 0.3);
			int col = leaves[r.nextInt(leaves.length)];
			ellipse(cx, cy, rr, rr * 0.85f, c(mix(mix(col, 0x000000, 0.35f), col, light + 0.3f), 0.9f));
		}
	}

	/** Grashalme am unteren Rand. */
	void grass(float baseY, int col, int n, float hgt) {
		g.setStroke(new BasicStroke(1.6f * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int i = 0; i < n; i++) {
			float x = rnd(0, w), hh = rnd(0.4f, 1f) * hgt, lean = rnd(-0.35f, 0.35f) * hh;
			Path2D.Float p = new Path2D.Float();
			p.moveTo(x, baseY + rnd(0, 20 * u));
			p.quadTo(x + lean * 0.3f, baseY - hh * 0.6f, x + lean, baseY - hh);
			g.setColor(c(mix(col, 0x000000, rnd(0, 0.4f))));
			g.draw(p);
		}
	}

	/** Weg nach hinten (Perspektive), nass glänzend. */
	void path(float horizonY, float topW, int col, int shine) {
		Path2D.Float p = new Path2D.Float();
		p.moveTo(w / 2f - topW / 2, horizonY);
		p.lineTo(w / 2f + topW / 2, horizonY);
		p.lineTo(w * 0.95f, h);
		p.lineTo(w * 0.05f, h);
		p.closePath();
		g.setPaint(new LinearGradientPaint(0, horizonY, 0, h, new float[]{0f, 1f}, new Color[]{c(mix(col, shine, 0.25f)), c(col)}));
		g.fill(p);
		java.awt.Shape old = g.getClip();
		g.clip(p);
		for (int i = 0; i < 14; i++) {
			float y = rnd(horizonY + (h - horizonY) * 0.2f, h);
			float t = (y - horizonY) / (h - horizonY);
			float pw = w * (0.05f + t * 0.25f);
			float ex = rnd(w * 0.35f, w * 0.65f), rx = pw * rnd(0.3f, 0.7f), ry = pw * 0.05f;
			java.awt.geom.AffineTransform at = g.getTransform();
			g.translate(ex, y);
			g.scale(1, ry / rx);
			g.setPaint(new RadialGradientPaint(new Point2D.Float(0, 0), rx, new float[]{0f, 1f}, new Color[]{c(shine, 0.14f + t * 0.1f), c(shine, 0)}));
			g.fill(new Ellipse2D.Float(-rx, -rx, rx * 2, rx * 2));
			g.setTransform(at);
		}
		g.setClip(old);
	}

	/** Straßenlaterne mit Lichtkegel und Lichtfleck. */
	void lamp(float x, float base, float hgt, int light) {
		glow(x + hgt * 0.06f, base - hgt * 0.97f, hgt * 0.9f, light, 0.35f);
		Path2D.Float cone = new Path2D.Float();
		cone.moveTo(x + hgt * 0.04f, base - hgt * 0.95f);
		cone.lineTo(x + hgt * 0.08f, base - hgt * 0.95f);
		cone.lineTo(x + hgt * 0.45f, base);
		cone.lineTo(x - hgt * 0.3f, base);
		cone.closePath();
		g.setPaint(new LinearGradientPaint(0, base - hgt, 0, base, new float[]{0f, 1f}, new Color[]{c(light, 0.22f), c(light, 0.02f)}));
		g.fill(cone);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(x + hgt * 0.06f, base), hgt * 0.5f, new float[]{0f, 1f},
			new Color[]{c(light, 0.35f), c(light, 0)}));
		g.fill(new Ellipse2D.Float(x + hgt * 0.06f - hgt * 0.5f, base - hgt * 0.08f, hgt, hgt * 0.16f));
		g.setColor(c(0x15181E));
		g.fill(new Rectangle2D.Float(x - hgt * 0.012f, base - hgt, hgt * 0.024f, hgt));
		g.setStroke(new BasicStroke(hgt * 0.012f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new Line2D.Float(x, base - hgt * 0.98f, x + hgt * 0.07f, base - hgt * 0.98f));
		g.fill(new Rectangle2D.Float(x + hgt * 0.03f, base - hgt * 0.985f, hgt * 0.07f, hgt * 0.035f));
		ellipse(x + hgt * 0.065f, base - hgt * 0.945f, hgt * 0.024f, hgt * 0.014f, c(mix(light, 0xFFFFFF, 0.6f)));
		glow(x + hgt * 0.065f, base - hgt * 0.945f, hgt * 0.12f, 0xFFFFFF, 0.6f);
	}

	/** Stadtsilhouette mit beleuchteten Fenstern. */
	void city(float baseY, float hMin, float hMax, int col, int[] lights, float lit) {
		float x = -20 * u;
		while (x < w) {
			float bw = rnd(40, 120) * u, bh = rnd(hMin, hMax);
			// Fassade mit Licht von oben, einer helleren Kante und Dunst unten
			float top = baseY - bh;
			g.setPaint(new LinearGradientPaint(0, top, 0, baseY + 40 * u, new float[]{0f, 1f}, new Color[]{c(mix(col, 0xFFFFFF, 0.07f)), c(mix(col, 0x000000, 0.25f))}));
			g.fill(new Rectangle2D.Float(x, top, bw - 4 * u, bh + h));
			g.setColor(c(mix(col, 0x000000, 0.35f)));
			g.fill(new Rectangle2D.Float(x + (bw - 4 * u) * 0.72f, top, (bw - 4 * u) * 0.28f, bh + h));
			g.setColor(c(0xFFFFFF, 0.06f));
			g.fill(new Rectangle2D.Float(x, top, 1.5f * u, bh + h));
			g.fill(new Rectangle2D.Float(x, top, bw - 4 * u, 1.5f * u));
			if (r.nextFloat() < 0.3f) {
				g.setColor(c(mix(col, 0xFFFFFF, 0.05f)));
				g.fill(new Rectangle2D.Float(x + bw * 0.15f, top - 8 * u, bw * 0.4f, 8 * u));
			}
			g.setColor(c(col));
			if (r.nextFloat() < 0.25f) {
				g.fill(new Rectangle2D.Float(x + bw * 0.4f, top - 30 * u, 3 * u, 30 * u));
				glow(x + bw * 0.4f + 1.5f * u, top - 30 * u, 7 * u, 0xFF3030, 0.8f);
			}
			float ww = 5 * u, wh = 7 * u;
			for (float wy = baseY - bh + 10 * u; wy < baseY - 6 * u; wy += 14 * u)
				for (float wx = x + 6 * u; wx < x + bw - 12 * u; wx += 11 * u)
					if (r.nextFloat() < lit) {
						int lc = lights[r.nextInt(lights.length)];
						float wa = rnd(0.55f, 0.95f);
						g.setColor(c(lc, wa * 0.18f));
						g.fill(new Rectangle2D.Float(wx - 1.5f * u, wy - 1.5f * u, ww + 3 * u, wh + 3 * u));
						g.setPaint(new LinearGradientPaint(0, wy, 0, wy + wh, new float[]{0f, 1f}, new Color[]{c(mix(lc, 0xFFFFFF, 0.25f), wa), c(mix(lc, 0x000000, 0.2f), wa)}));
						g.fill(new Rectangle2D.Float(wx, wy, ww, wh));
					}
			x += bw;
		}
	}

	/** Unscharfe Lichtkreise (Bokeh). */
	void bokeh(int n, float y0, float y1, int[] cols) {
		for (int i = 0; i < n; i++) {
			float x = rnd(0, w), y = rnd(y0, y1), rr = rnd(8, 34) * u;
			int col = cols[r.nextInt(cols.length)];
			g.setPaint(new RadialGradientPaint(new Point2D.Float(x, y), rr, new float[]{0f, 0.75f, 1f},
				new Color[]{c(col, 0.28f), c(col, 0.18f), c(col, 0)}));
			g.fill(new Ellipse2D.Float(x - rr, y - rr, rr * 2, rr * 2));
		}
	}

	/** Spiegelndes Wasser unterhalb von y0: Verlauf und waagrechte Glanzlinien. */
	void water(float y0, int top, int bottom, int shine, float shineX, float shineW) {
		g.setPaint(new LinearGradientPaint(0, y0, 0, h, new float[]{0f, 1f}, new Color[]{c(top), c(bottom)}));
		g.fill(new Rectangle2D.Float(0, y0, w, h - y0));
		for (int i = 0; i < 140; i++) {
			float y = rnd(y0, h), t = (y - y0) / (h - y0);
			float sw = rnd(10, 90) * u * (0.4f + t);
			float x = shineX + rnd(-1, 1) * shineW * (0.3f + t * 0.8f);
			g.setColor(c(shine, rnd(0.08f, 0.35f) * (1 - t * 0.5f)));
			g.fill(new Rectangle2D.Float(x - sw / 2, y, sw, Math.max(1, 2 * u)));
		}
		for (int i = 0; i < 90; i++) {
			float y = rnd(y0, h), sw = rnd(20, 160) * u;
			g.setColor(c(0xFFFFFF, rnd(0.02f, 0.06f)));
			g.fill(new Rectangle2D.Float(rnd(-sw, w), y, sw, Math.max(1, 1.5f * u)));
		}
	}

	/** Weiche Wolken aus vielen Verläufen. */
	void clouds(int n, float y0, float y1, int col, float a, float size) {
		for (int i = 0; i < n; i++) {
			float x = rnd(-100 * u, w + 100 * u), y = rnd(y0, y1), s = rnd(0.6f, 1.4f) * size * u;
			for (int k = 0; k < 7; k++) {
				float ox = rnd(-1.2f, 1.2f) * s, oy = rnd(-0.3f, 0.3f) * s, rr = s * rnd(0.5f, 0.9f);
				g.setPaint(new RadialGradientPaint(new Point2D.Float(x + ox, y + oy), rr, new float[]{0f, 1f},
					new Color[]{c(col, a), c(col, 0)}));
				g.fill(new Ellipse2D.Float(x + ox - rr, y + oy - rr, rr * 2, rr * 2));
			}
		}
	}

	/** Polarlicht: viele senkrechte Lichtstreifen entlang einer Welle. */
	void aurora(float y, float amp, int c1, int c2, float strength) {
		Object old = g.getComposite();
		for (int band = 0; band < 3; band++) {
			float ph = rnd(0, 6), fr = rnd(0.002f, 0.004f) / u, yy = y + band * 70 * u;
			for (float x = 0; x < w; x += 2.2f * u) {
				float cy = yy + (float) Math.sin(x * fr + ph) * amp + (float) Math.sin(x * fr * 2.7 + ph * 2) * amp * 0.3f;
				float len = (140 + (float) Math.sin(x * fr * 1.7 + band) * 80) * u;
				float a = strength * (0.35f + 0.65f * (float) Math.abs(Math.sin(x * fr * 3.1 + band * 2)));
				int col = mix(c1, c2, (float) (0.5 + 0.5 * Math.sin(x * fr * 0.8 + band)));
				g.setPaint(new LinearGradientPaint(0, cy - len, 0, cy, new float[]{0f, 0.85f, 1f},
					new Color[]{c(col, 0), c(col, a * 0.5f), c(mix(col, 0xFFFFFF, 0.3f), a)}));
				g.fill(new Rectangle2D.Float(x, cy - len, 2.6f * u, len));
			}
		}
		g.setComposite((java.awt.Composite) old);
	}

	/** Milchstraße: diagonales Band aus Glanz und dichten Sternen. */
	void milkyWay(int col) {
		float ang = rnd(-0.6f, -0.3f);
		float cx = w * 0.5f, cy = h * 0.35f;
		for (int i = 0; i < 70; i++) {
			float t = rnd(-0.7f, 0.7f) * w;
			float x = cx + (float) Math.cos(ang) * t, y = cy + (float) Math.sin(ang) * t + rnd(-60, 60) * u;
			glow(x, y, rnd(80, 200) * u, i % 3 == 0 ? 0xFFD8F0 : col, 0.06f);
		}
		for (int i = 0; i < 2600; i++) {
			float t = rnd(-0.75f, 0.75f) * w;
			float off = (float) (r.nextGaussian() * 55 * u);
			float x = cx + (float) Math.cos(ang) * t - (float) Math.sin(ang) * off, y = cy + (float) Math.sin(ang) * t + (float) Math.cos(ang) * off;
			float s = rnd(0.4f, 1.1f) * u;
			ellipse(x, y, s, s, c(0xFFFFFF, rnd(0.2f, 0.8f)));
		}
		for (int i = 0; i < 30; i++) {
			float t = rnd(-0.6f, 0.6f) * w;
			float x = cx + (float) Math.cos(ang) * t, y = cy + (float) Math.sin(ang) * t + (float) (r.nextGaussian() * 10 * u);
			ellipse(x, y, rnd(10, 40) * u, rnd(3, 8) * u, c(0x0A0814, 0.35f));
		}
	}

	void planet(float x, float y, float rad, int c1, int c2, boolean ring) {
		glow(x, y, rad * 2.2f, c1, 0.25f);
		if (ring) {
			g.setStroke(new BasicStroke(rad * 0.09f));
			g.setColor(c(mix(c2, 0xFFFFFF, 0.3f), 0.55f));
			g.draw(new java.awt.geom.Arc2D.Float(x - rad * 2, y - rad * 0.45f, rad * 4, rad * 0.9f, 0, 180, java.awt.geom.Arc2D.OPEN));
		}
		g.setPaint(new RadialGradientPaint(new Point2D.Float(x - rad * 0.4f, y - rad * 0.4f), rad * 1.6f, new float[]{0f, 0.6f, 1f},
			new Color[]{c(mix(c1, 0xFFFFFF, 0.3f)), c(c1), c(mix(c2, 0x000000, 0.6f))}));
		g.fill(new Ellipse2D.Float(x - rad, y - rad, rad * 2, rad * 2));
		java.awt.Shape old = g.getClip();
		g.clip(new Ellipse2D.Float(x - rad, y - rad, rad * 2, rad * 2));
		for (int i = 0; i < 9; i++) {
			float yy = y - rad + rnd(0, rad * 2);
			g.setColor(c(c2, rnd(0.08f, 0.2f)));
			g.fill(new Rectangle2D.Float(x - rad, yy, rad * 2, rnd(4, 18) * u));
		}
		g.setClip(old);
		if (ring) {
			g.setStroke(new BasicStroke(rad * 0.09f));
			g.setColor(c(mix(c2, 0xFFFFFF, 0.4f), 0.75f));
			g.draw(new java.awt.geom.Arc2D.Float(x - rad * 2, y - rad * 0.45f, rad * 4, rad * 0.9f, 180, 180, java.awt.geom.Arc2D.OPEN));
		}
	}

	/** Lichtstrahlen von oben (Wald am Morgen, Unterwasser). */
	void rays(float x, float y, int n, int col, float a, float spread) {
		for (int i = 0; i < n; i++) {
			float ang = (float) Math.toRadians(90 + rnd(-spread, spread));
			float len = h * rnd(0.8f, 1.4f), wd = rnd(20, 90) * u;
			float ex = x + (float) Math.cos(ang) * len, ey = y + (float) Math.sin(ang) * len;
			Path2D.Float p = new Path2D.Float();
			p.moveTo(x - wd * 0.15f, y);
			p.lineTo(x + wd * 0.15f, y);
			p.lineTo(ex + wd, ey);
			p.lineTo(ex - wd, ey);
			p.closePath();
			g.setPaint(new LinearGradientPaint(x, y, ex, ey, new float[]{0f, 1f}, new Color[]{c(col, a * rnd(0.5f, 1f)), c(col, 0)}));
			g.fill(p);
		}
	}

	/** Dünen aus weichen Kurven. */
	void dunes(float baseY, int light, int dark, int layers) {
		for (int l = 0; l < layers; l++) {
			float y = baseY + l * (h - baseY) / layers * 0.8f;
			Path2D.Float p = new Path2D.Float();
			p.moveTo(0, h);
			p.lineTo(0, y);
			float x = 0;
			while (x < w) {
				float nx = x + rnd(250, 520) * u, peak = y - rnd(20, 90) * u;
				p.quadTo(x + (nx - x) * rnd(0.3f, 0.7f), peak, nx, y + rnd(-20, 20) * u);
				x = nx;
			}
			p.lineTo(w, h);
			p.closePath();
			float t = l / (float) Math.max(1, layers - 1);
			g.setPaint(new LinearGradientPaint(0, y - 90 * u, 0, h, new float[]{0f, 1f},
				new Color[]{c(mix(light, dark, t * 0.4f)), c(mix(dark, 0x000000, t * 0.3f))}));
			g.fill(p);
		}
	}

	/** Seetang / Pflanzen unter Wasser. */
	void kelp(int n, int col) {
		for (int i = 0; i < n; i++) {
			float x = rnd(0, w), hh = rnd(0.25f, 0.6f) * h;
			Path2D.Float p = new Path2D.Float();
			p.moveTo(x, h);
			float ph = rnd(0, 6);
			for (int k = 1; k <= 12; k++) {
				float t = k / 12f;
				p.lineTo(x + (float) Math.sin(t * 5 + ph) * 18 * u * t, h - hh * t);
			}
			g.setStroke(new BasicStroke(rnd(6, 14) * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.setColor(c(mix(col, 0x000000, rnd(0, 0.5f)), 0.9f));
			g.draw(p);
		}
	}

	/** Haus mit warm leuchtenden Fenstern (Weihnachtsdorf, Hütte). */
	void cabin(float x, float base, float s, int wall, int roofSnow, int light) {
		g.setColor(c(wall));
		g.fill(new Rectangle2D.Float(x - s * 0.5f, base - s * 0.55f, s, s * 0.55f));
		Path2D.Float roof = new Path2D.Float();
		roof.moveTo(x - s * 0.62f, base - s * 0.52f);
		roof.lineTo(x, base - s * 0.95f);
		roof.lineTo(x + s * 0.62f, base - s * 0.52f);
		roof.closePath();
		g.setColor(c(roofSnow));
		g.fill(roof);
		for (float wx : new float[]{-0.28f, 0.12f}) {
			glow(x + s * (wx + 0.08f), base - s * 0.3f, s * 0.35f, light, 0.35f);
			g.setColor(c(light));
			g.fill(new Rectangle2D.Float(x + s * wx, base - s * 0.4f, s * 0.16f, s * 0.16f));
		}
		g.setColor(c(mix(wall, 0x000000, 0.4f)));
		g.fill(new Rectangle2D.Float(x + s * 0.32f, base - s * 0.92f, s * 0.1f, s * 0.25f));
	}

	/** Gitter-Boden und Sonne im Retro-Stil. */
	void synth(int sunTop, int sunBottom, int grid) {
		float hor = h * 0.6f, sr = h * 0.22f, sx = w / 2f, sy = hor - sr * 0.35f;
		glow(sx, sy, sr * 2.6f, sunBottom, 0.35f);
		java.awt.Shape old = g.getClip();
		Path2D.Float clip = new Path2D.Float();
		clip.append(new Ellipse2D.Float(sx - sr, sy - sr, sr * 2, sr * 2), false);
		g.clip(clip);
		g.setPaint(new LinearGradientPaint(0, sy - sr, 0, sy + sr, new float[]{0f, 1f}, new Color[]{c(sunTop), c(sunBottom)}));
		g.fill(new Rectangle2D.Float(sx - sr, sy - sr, sr * 2, sr * 2));
		g.setColor(c(0, 0));
		g.setComposite(AlphaComposite.Clear);
		for (int i = 0; i < 7; i++) {
			float yy = sy + i * sr * 0.14f, th = (i + 1) * 2.2f * u;
			g.fill(new Rectangle2D.Float(sx - sr, yy, sr * 2, th));
		}
		g.setComposite(AlphaComposite.SrcOver);
		g.setClip(old);
		g.setPaint(new LinearGradientPaint(0, hor, 0, h, new float[]{0f, 1f}, new Color[]{c(0x12041E), c(0x05010A)}));
		g.fill(new Rectangle2D.Float(0, hor, w, h - hor));
		g.setStroke(new BasicStroke(2f * u));
		for (int i = 1; i < 18; i++) {
			float f = i / 18f, y = hor + f * f * (h - hor);
			g.setColor(c(grid, 0.25f + f * 0.7f));
			g.draw(new Line2D.Float(0, y, w, y));
		}
		for (int i = -16; i <= 16; i++) {
			g.setColor(c(grid, 0.6f));
			g.draw(new Line2D.Float(sx + i * w * 0.012f, hor, sx + i * w * 0.11f, h));
		}
		glow(sx, hor, w * 0.5f, grid, 0.18f);
	}

	int w() {
		return w;
	}

	int h() {
		return h;
	}

	float u() {
		return u;
	}

	/** Palme mit gebogenem Stamm und Wedeln. */
	void palm(float x, float base, float hgt, int col) {
		float lean = rnd(-0.25f, 0.25f) * hgt;
		Path2D.Float t = new Path2D.Float();
		t.moveTo(x - hgt * 0.03f, base);
		t.quadTo(x + lean * 0.2f, base - hgt * 0.5f, x + lean, base - hgt);
		t.lineTo(x + lean + hgt * 0.02f, base - hgt);
		t.quadTo(x + lean * 0.2f + hgt * 0.04f, base - hgt * 0.5f, x + hgt * 0.03f, base);
		t.closePath();
		g.setColor(c(mix(col, 0x3A2A1A, 0.5f)));
		g.fill(t);
		float tx = x + lean, ty = base - hgt;
		g.setStroke(new BasicStroke(hgt * 0.035f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * (1.05 + i / 7.0 * 0.9) + rnd(-0.1f, 0.1f);
			float len = hgt * rnd(0.35f, 0.5f);
			Path2D.Float f = new Path2D.Float();
			f.moveTo(tx, ty);
			f.quadTo(tx + (float) Math.cos(a) * len * 0.6f, ty + (float) Math.sin(a) * len * 0.6f - hgt * 0.08f,
				tx + (float) Math.cos(a) * len, ty + (float) Math.sin(a) * len * 0.5f + hgt * 0.12f);
			g.setColor(c(mix(col, 0x000000, rnd(0, 0.3f))));
			g.draw(f);
		}
	}

	/** Koralle aus Ästen und Kugeln. */
	void coral(float x, float base, float s, int col) {
		g.setStroke(new BasicStroke(s * 0.08f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(c(col));
		for (int i = 0; i < 6; i++) {
			float a = (float) Math.toRadians(-90 + rnd(-50, 50)), len = s * rnd(0.4f, 1f);
			float ex = x + (float) Math.cos(a) * len, ey = base + (float) Math.sin(a) * len;
			g.draw(new Line2D.Float(x, base, ex, ey));
			ellipse(ex, ey, s * 0.07f, s * 0.07f, c(mix(col, 0xFFFFFF, 0.3f)));
		}
	}

	/** Papierlaterne mit warmem Licht. */
	void lantern(float x, float y, float s, int col) {
		glow(x, y, s * 3, col, 0.4f);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(x - s * 0.2f, y - s * 0.2f), s * 1.2f, new float[]{0f, 1f},
			new Color[]{c(mix(col, 0xFFFFFF, 0.5f)), c(mix(col, 0x000000, 0.2f))}));
		g.fill(new Ellipse2D.Float(x - s * 0.6f, y - s * 0.75f, s * 1.2f, s * 1.5f));
		g.setColor(c(0x1A1010));
		g.fill(new Rectangle2D.Float(x - s * 0.35f, y - s * 0.85f, s * 0.7f, s * 0.15f));
	}

	/** Vulkan-Kegel mit glühendem Krater und Lavaströmen. */
	void volcano(float cx, float base, float hgt, float wid) {
		Path2D.Float p = new Path2D.Float();
		p.moveTo(cx - wid / 2, base);
		p.quadTo(cx - wid * 0.18f, base - hgt * 0.6f, cx - wid * 0.07f, base - hgt);
		p.lineTo(cx + wid * 0.07f, base - hgt);
		p.quadTo(cx + wid * 0.18f, base - hgt * 0.6f, cx + wid / 2, base);
		p.closePath();
		g.setPaint(new LinearGradientPaint(0, base - hgt, 0, base, new float[]{0f, 1f}, new Color[]{c(0x3A1A14), c(0x0E0606)}));
		g.fill(p);
		glow(cx, base - hgt, wid * 0.25f, 0xFF7A1A, 0.6f);
		g.setStroke(new BasicStroke(6 * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int i = 0; i < 4; i++) {
			Path2D.Float l = new Path2D.Float();
			float sx = cx + rnd(-0.05f, 0.05f) * wid;
			l.moveTo(sx, base - hgt);
			l.quadTo(sx + rnd(-0.15f, 0.15f) * wid, base - hgt * 0.5f, sx + rnd(-0.3f, 0.3f) * wid, base - hgt * rnd(0.05f, 0.3f));
			g.setColor(c(0xFF6A1A, 0.85f));
			g.draw(l);
		}
	}
}
