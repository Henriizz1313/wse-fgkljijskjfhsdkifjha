package net.henrysmod.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static net.henrysmod.gui.SceneList.*;

/** Eigene Superhelden-Szenen (ohne echte Figuren) und ausgefallene Wallpaper-Welten. */
final class SceneHero {
	private SceneHero() {
	}

	private static Color c(int rgb, float a) {
		return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, Math.max(0, Math.min(255, Math.round(a * 255))));
	}

	private static int m(int a, int b, float t) {
		return ScenePainter.mix(a, b, t);
	}

	/** Lichtkegel von unten nach oben. */
	static void beam(ScenePainter p, float x, float y, float angle, float len, float width, int col, float a) {
		Graphics2D g = p.g;
		var old = g.getTransform();
		g.translate(x, y);
		g.rotate(angle);
		Path2D cone = new Path2D.Float();
		cone.moveTo(-width * 0.08f, 0);
		cone.lineTo(width * 0.08f, 0);
		cone.lineTo(width / 2, -len);
		cone.lineTo(-width / 2, -len);
		cone.closePath();
		g.setPaint(new GradientPaint(0, 0, c(col, a), 0, -len, c(col, 0)));
		g.fill(cone);
		g.setTransform(old);
	}

	/** Helden-Zeichen: Lichtkreis mit dunklem Stern (eigenes Zeichen). */
	static void emblem(ScenePainter p, float x, float y, float r, int col) {
		Graphics2D g = p.g;
		p.glow(x, y, r * 3.2f, col, 0.35f);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(x, y), r, new float[]{0, 0.8f, 1}, new Color[]{c(m(col, 0xFFFFFF, 0.6f), 0.95f), c(col, 0.85f), c(col, 0.2f)}));
		g.fill(new Ellipse2D.Float(x - r, y - r * 0.8f, r * 2, r * 1.6f));
		Path2D star = new Path2D.Float();
		for (int i = 0; i < 10; i++) {
			double a = -Math.PI / 2 + i * Math.PI / 5;
			float rr = i % 2 == 0 ? r * 0.62f : r * 0.26f;
			float px = x + (float) Math.cos(a) * rr, py = y + (float) Math.sin(a) * rr * 0.8f;
			if (i == 0) star.moveTo(px, py);
			else star.lineTo(px, py);
		}
		star.closePath();
		g.setColor(c(0x0A0A12, 0.9f));
		g.fill(star);
	}

	/** Netz aus einer Ecke heraus. */
	static void web(ScenePainter p, float cx, float cy, float size, int col, float a, float startAng, float endAng) {
		Graphics2D g = p.g;
		float u = p.u();
		int n = 9;
		double[] angs = new double[n];
		for (int i = 0; i < n; i++) angs[i] = startAng + (endAng - startAng) * i / (n - 1);
		g.setStroke(new BasicStroke(2.2f * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(c(col, a));
		for (double an : angs) g.draw(new Line2D.Double(cx, cy, cx + Math.cos(an) * size, cy + Math.sin(an) * size));
		g.setStroke(new BasicStroke(1.5f * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int k = 1; k <= 10; k++) {
			double rr = size * k / 10.5;
			Path2D ring = new Path2D.Double();
			for (int i = 0; i < n; i++) {
				double x = cx + Math.cos(angs[i]) * rr, y = cy + Math.sin(angs[i]) * rr;
				if (i == 0) ring.moveTo(x, y);
				else {
					double mid = (angs[i] + angs[i - 1]) / 2, sag = rr * 0.86;
					ring.quadTo(cx + Math.cos(mid) * sag, cy + Math.sin(mid) * sag, x, y);
				}
			}
			g.setColor(c(col, a * (0.6f + 0.4f * (1 - k / 10f))));
			g.draw(ring);
		}
	}

	/** Allgemeine Helden-Silhouette mit wehendem Umhang (stehend). */
	static void hero(ScenePainter p, float x, float base, float hgt, int col, int capeCol) {
		Graphics2D g = p.g;
		float s = hgt / 100f;
		Path2D cape = new Path2D.Float();
		cape.moveTo(x - 9 * s, base - 78 * s);
		cape.curveTo(x - 30 * s, base - 50 * s, x - 48 * s, base - 20 * s, x - 62 * s, base - 4 * s);
		cape.curveTo(x - 40 * s, base - 12 * s, x - 22 * s, base - 2 * s, x - 6 * s, base - 8 * s);
		cape.lineTo(x + 8 * s, base - 78 * s);
		cape.closePath();
		g.setColor(c(capeCol, 1));
		g.fill(cape);
		g.setColor(c(col, 1));
		g.fill(new Ellipse2D.Float(x - 7 * s, base - 100 * s, 14 * s, 16 * s));
		Path2D body = new Path2D.Float();
		body.moveTo(x - 13 * s, base - 82 * s);
		body.lineTo(x + 13 * s, base - 82 * s);
		body.lineTo(x + 10 * s, base - 46 * s);
		body.lineTo(x + 12 * s, base);
		body.lineTo(x + 3 * s, base);
		body.lineTo(x, base - 40 * s);
		body.lineTo(x - 3 * s, base);
		body.lineTo(x - 12 * s, base);
		body.lineTo(x - 10 * s, base - 46 * s);
		body.closePath();
		g.fill(body);
		// Arme in die Hüften
		g.setStroke(new BasicStroke(7 * s, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		Path2D arms = new Path2D.Float();
		arms.moveTo(x - 12 * s, base - 80 * s);
		arms.lineTo(x - 22 * s, base - 62 * s);
		arms.lineTo(x - 10 * s, base - 50 * s);
		arms.moveTo(x + 12 * s, base - 80 * s);
		arms.lineTo(x + 22 * s, base - 62 * s);
		arms.lineTo(x + 10 * s, base - 50 * s);
		g.draw(arms);
	}

	/** Fliegende Silhouette mit Lichtspur. */
	static void flyer(ScenePainter p, float x, float y, float s, int col, int trail) {
		Graphics2D g = p.g;
		for (int i = 0; i < 40; i++) {
			float t = i / 40f;
			p.glow(x - t * 700 * s, y + t * 380 * s, (30 - t * 22) * s, trail, 0.05f * (1 - t));
		}
		p.glow(x, y, 160 * s, trail, 0.35f);
		var old = g.getTransform();
		g.translate(x, y);
		g.rotate(-1.0);
		g.setColor(c(col, 1));
		g.fill(new Ellipse2D.Float(-8 * s, -60 * s, 16 * s, 17 * s));
		g.fill(new Rectangle2D.Float(-9 * s, -44 * s, 18 * s, 50 * s));
		g.fill(new Rectangle2D.Float(-8 * s, 6 * s, 7 * s, 40 * s));
		g.fill(new Rectangle2D.Float(1 * s, 6 * s, 7 * s, 36 * s));
		g.fill(new Rectangle2D.Float(-5 * s, -100 * s, 9 * s, 46 * s));
		Path2D cape = new Path2D.Float();
		cape.moveTo(-9 * s, -42 * s);
		cape.curveTo(-30 * s, 10 * s, -10 * s, 60 * s, -20 * s, 90 * s);
		cape.lineTo(20 * s, 80 * s);
		cape.curveTo(15 * s, 40 * s, 25 * s, 0, 9 * s, -42 * s);
		cape.closePath();
		g.setColor(c(m(col, 0xC02030, 0.6f), 1));
		g.fill(cape);
		g.setTransform(old);
	}

	/** Comic-Punkteraster über eine Fläche. */
	static void halftone(ScenePainter p, float x0, float y0, float x1, float y1, int col, float a, float cell, boolean grow) {
		Graphics2D g = p.g;
		g.setColor(c(col, a));
		for (float y = y0; y < y1; y += cell)
			for (float x = x0 + ((int) ((y - y0) / cell) % 2) * cell / 2; x < x1; x += cell) {
				float f = grow ? (y - y0) / (y1 - y0) : 0.6f;
				float r = cell * 0.42f * (0.2f + 0.8f * f);
				g.fill(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));
			}
	}

	/** Comic-Explosion mit Schriftzug. */
	static void boom(ScenePainter p, float x, float y, float r, String word, int col1, int col2) {
		Graphics2D g = p.g;
		float u = p.u();
		Path2D star = new Path2D.Float();
		int n = 16;
		java.util.Random rnd = new java.util.Random(word.hashCode());
		for (int i = 0; i < n * 2; i++) {
			double a = i * Math.PI / n;
			float rr = i % 2 == 0 ? r * (0.9f + rnd.nextFloat() * 0.25f) : r * 0.6f;
			float px = x + (float) Math.cos(a) * rr * 1.25f, py = y + (float) Math.sin(a) * rr;
			if (i == 0) star.moveTo(px, py);
			else star.lineTo(px, py);
		}
		star.closePath();
		g.setColor(c(0x000000, 1));
		g.setStroke(new BasicStroke(14 * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(star);
		g.setColor(c(col1, 1));
		g.fill(star);
		var inner = java.awt.geom.AffineTransform.getTranslateInstance(x, y);
		inner.scale(0.72, 0.72);
		inner.translate(-x, -y);
		g.setColor(c(col2, 1));
		g.fill(inner.createTransformedShape(star));
		Font f = new Font(Font.SANS_SERIF, Font.BOLD | Font.ITALIC, Math.round(r * 0.62f));
		var gv = f.createGlyphVector(g.getFontRenderContext(), word);
		var bounds = gv.getVisualBounds();
		var at = java.awt.geom.AffineTransform.getTranslateInstance(x - bounds.getCenterX(), y - bounds.getCenterY());
		at.rotate(-0.12, bounds.getCenterX(), bounds.getCenterY());
		var shape = at.createTransformedShape(gv.getOutline());
		g.setStroke(new BasicStroke(10 * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(c(0x000000, 1));
		g.draw(shape);
		g.setColor(c(0xFFFFFF, 1));
		g.fill(shape);
	}

	/** Comic-Stadt: Häuser mit dicken schwarzen Umrissen. */
	static void comicCity(ScenePainter p, float baseY, float hMin, float hMax, int[] cols, int window) {
		Graphics2D g = p.g;
		float u = p.u(), x = -10 * u;
		while (x < p.w()) {
			float bw = p.rnd(90, 190) * u, bh = p.rnd(hMin, hMax);
			int col = cols[(int) p.rnd(0, cols.length - 0.01f)];
			Rectangle2D r = new Rectangle2D.Float(x, baseY - bh, bw, bh + p.h());
			g.setColor(c(col, 1));
			g.fill(r);
			g.setColor(c(m(col, 0x000000, 0.25f), 1));
			g.fill(new Rectangle2D.Float(x + bw * 0.7f, baseY - bh, bw * 0.3f, bh + p.h()));
			for (float wy = baseY - bh + 22 * u; wy < baseY - 20 * u; wy += 34 * u)
				for (float wx = x + 14 * u; wx < x + bw - 26 * u; wx += 28 * u) {
					g.setColor(c(p.rnd(0, 1) < 0.6f ? window : m(col, 0x000000, 0.4f), 1));
					g.fill(new Rectangle2D.Float(wx, wy, 14 * u, 18 * u));
				}
			g.setColor(c(0x000000, 1));
			g.setStroke(new BasicStroke(6 * u));
			g.draw(r);
			x += bw;
		}
	}

	/** Neonschild mit Leuchten. */
	static void neon(ScenePainter p, float x, float y, float w, float h, int col) {
		Graphics2D g = p.g;
		float u = p.u();
		p.glow(x + w / 2, y + h / 2, Math.max(w, h) * 1.2f, col, 0.22f);
		g.setColor(c(0x05040A, 0.95f));
		g.fill(new java.awt.geom.RoundRectangle2D.Float(x, y, w, h, 12 * u, 12 * u));
		for (int k = 3; k >= 0; k--) {
			g.setStroke(new BasicStroke((k * 5 + 3) * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.setColor(c(k == 0 ? m(col, 0xFFFFFF, 0.6f) : col, k == 0 ? 1 : 0.12f));
			g.draw(new java.awt.geom.RoundRectangle2D.Float(x + 8 * u, y + 8 * u, w - 16 * u, h - 16 * u, 10 * u, 10 * u));
		}
	}

	static void lightning(ScenePainter p, float x, float y0, float y1, int col) {
		Graphics2D g = p.g;
		float u = p.u();
		java.util.Random r = new java.util.Random((long) (x * 31));
		Path2D bolt = new Path2D.Float();
		float px = x, py = y0;
		bolt.moveTo(px, py);
		while (py < y1) {
			px += (r.nextFloat() - 0.5f) * 90 * u;
			py += r.nextFloat() * 60 * u + 25 * u;
			bolt.lineTo(px, py);
			if (r.nextFloat() < 0.25f) {
				Path2D br = new Path2D.Float();
				br.moveTo(px, py);
				br.lineTo(px + (r.nextFloat() - 0.3f) * 160 * u, py + 120 * u);
				g.setStroke(new BasicStroke(3 * u));
				g.setColor(c(col, 0.7f));
				g.draw(br);
			}
		}
		for (int k = 4; k >= 0; k--) {
			g.setStroke(new BasicStroke((k * 8 + 4) * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.setColor(c(k == 0 ? 0xFFFFFF : col, k == 0 ? 1 : 0.1f));
			g.draw(bolt);
		}
	}

	static void crystal(ScenePainter p, float x, float base, float hgt, float wid, float tilt, int col) {
		Graphics2D g = p.g;
		var old = g.getTransform();
		g.translate(x, base);
		g.rotate(tilt);
		Path2D cr = new Path2D.Float();
		cr.moveTo(-wid / 2, 0);
		cr.lineTo(-wid / 2, -hgt * 0.75f);
		cr.lineTo(0, -hgt);
		cr.lineTo(wid / 2, -hgt * 0.75f);
		cr.lineTo(wid / 2, 0);
		cr.closePath();
		g.setPaint(new GradientPaint(-wid / 2, 0, c(m(col, 0x000000, 0.3f), 0.95f), wid / 2, -hgt, c(m(col, 0xFFFFFF, 0.5f), 0.95f)));
		g.fill(cr);
		Path2D face = new Path2D.Float();
		face.moveTo(0, 0);
		face.lineTo(0, -hgt);
		face.lineTo(wid / 2, -hgt * 0.75f);
		face.lineTo(wid / 2, 0);
		face.closePath();
		g.setColor(c(0xFFFFFF, 0.18f));
		g.fill(face);
		g.setTransform(old);
		p.glow(x, base - hgt * 0.5f, hgt * 0.9f, col, 0.18f);
	}

	static void mushroom(ScenePainter p, float x, float base, float s, int col) {
		Graphics2D g = p.g;
		p.glow(x, base - s * 0.9f, s * 1.6f, col, 0.25f);
		g.setPaint(new GradientPaint(x, base - s, c(0xE8E0D0, 1), x, base, c(0x8A8070, 1)));
		g.fill(new java.awt.geom.RoundRectangle2D.Float(x - s * 0.12f, base - s * 0.85f, s * 0.24f, s * 0.85f, s * 0.1f, s * 0.1f));
		g.setPaint(new GradientPaint(x, base - s * 1.3f, c(m(col, 0xFFFFFF, 0.4f), 1), x, base - s * 0.75f, c(m(col, 0x000000, 0.3f), 1)));
		g.fill(new java.awt.geom.Arc2D.Float(x - s * 0.6f, base - s * 1.35f, s * 1.2f, s * 1.1f, 0, 180, java.awt.geom.Arc2D.CHORD));
		for (int i = 0; i < 5; i++) {
			float dx = (i - 2) * s * 0.2f, dy = -s * (1.05f + Math.abs(i - 2) * -0.06f);
			g.setColor(c(0xFFFFFF, 0.7f));
			g.fill(new Ellipse2D.Float(x + dx - s * 0.05f, base + dy, s * 0.1f, s * 0.07f));
		}
	}

	static void island(ScenePainter p, float x, float y, float w, int grass, int rock) {
		Graphics2D g = p.g;
		Path2D rk = new Path2D.Float();
		rk.moveTo(x - w / 2, y);
		rk.curveTo(x - w * 0.35f, y + w * 0.35f, x - w * 0.1f, y + w * 0.7f, x, y + w * 0.8f);
		rk.curveTo(x + w * 0.15f, y + w * 0.55f, x + w * 0.4f, y + w * 0.3f, x + w / 2, y);
		rk.closePath();
		g.setPaint(new GradientPaint(x, y, c(rock, 1), x, y + w * 0.8f, c(m(rock, 0x000000, 0.5f), 1)));
		g.fill(rk);
		g.setColor(c(grass, 1));
		g.fill(new Ellipse2D.Float(x - w / 2 - w * 0.02f, y - w * 0.05f, w * 1.04f, w * 0.12f));
		// Wasserfall
		float fx = x + w * 0.22f;
		g.setPaint(new GradientPaint(fx, y, c(0xE8F8FF, 0.85f), fx, y + w * 1.6f, c(0xE8F8FF, 0)));
		g.fill(new Rectangle2D.Float(fx, y, w * 0.05f, w * 1.6f));
		p.tree(x - w * 0.2f, y, w * 0.25f, new int[]{m(grass, 0x000000, 0.2f), grass, m(grass, 0xFFFFFF, 0.2f)}, 0x4A3020);
	}

	static final Scene[] ALL = {
		// ---------- Superhelden (eigene Motive) ----------
		new Scene("Helden-Stadt bei Nacht", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x02040A, 0x0C1430, 0x1A2650);
			p.stars(500, h * 0.6f, 0xFFFFFF);
			p.clouds(14, h * 0.02f, h * 0.35f, 0x5A6A90, 0.4f, 200);
			p.moon(w * 0.15f, h * 0.18f, 50 * u, 0xF0F0E8);
			beam(p, w * 0.3f, h * 0.85f, 0.35f, h * 0.95f, 220 * u, 0xE8F0FF, 0.22f);
			beam(p, w * 0.62f, h * 0.88f, -0.25f, h * 0.9f, 200 * u, 0xE8F0FF, 0.2f);
			beam(p, w * 0.82f, h * 0.86f, -0.05f, h * 0.9f, 180 * u, 0xFFE8B0, 0.18f);
			emblem(p, w * 0.56f, h * 0.2f, 95 * u, 0xFFE07A);
			p.city(h * 0.82f, 220 * u, 520 * u, 0x0A0E1A, new int[]{0xFFD27A, 0xFFF0C8, 0x8AC8FF}, 0.3f);
			p.city(h * 0.95f, 280 * u, 640 * u, 0x04060C, new int[]{0xFFD27A, 0xFFF0C8}, 0.25f);
			p.vignette(0.55f);
		}),
		new Scene("Netz über der Skyline", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x1A0A2A, 0x8A1A3A, 0xE04A2A, 0xFFB050);
			p.sun(w * 0.62f, h * 0.7f, 90 * u, 0xFFC870);
			p.city(h * 0.86f, 260 * u, 620 * u, 0x14060C, new int[]{0xFFC86A, 0xFFE8B0}, 0.25f);
			p.city(h * 0.97f, 340 * u, 760 * u, 0x08030A, new int[]{0xFFC86A}, 0.2f);
			web(p, 0, 0, h * 0.95f, 0xF4F0F8, 0.85f, 0, (float) (Math.PI / 2));
			web(p, w, 0, h * 0.55f, 0xF4F0F8, 0.6f, (float) (Math.PI / 2), (float) Math.PI);
			p.vignette(0.45f);
		}),
		new Scene("Held auf dem Dach", FOG, 0xFFE0C0, (p, w, h, u) -> {
			p.sky(0x2A1A3A, 0xC84A5A, 0xFF9A5A, 0xFFD08A);
			p.sun(w * 0.3f, h * 0.62f, 110 * u, 0xFFE0A0);
			p.city(h * 0.75f, 120 * u, 360 * u, m(0x3A1A3A, 0xFF9A5A, 0.25f), new int[]{0xFFE0A0}, 0.2f);
			p.haze(h * 0.55f, h * 0.8f, 0xFFB08A, 0.35f);
			p.city(h * 0.85f, 160 * u, 420 * u, 0x2A1020, new int[]{0xFFD08A, 0xFFF0C8}, 0.35f);
			Graphics2D g = p.g;
			g.setColor(c(0x0A0408, 1));
			g.fill(new Rectangle2D.Float(w * 0.5f, h * 0.82f, w * 0.5f, h * 0.2f));
			g.fill(new Rectangle2D.Float(w * 0.5f, h * 0.8f, w * 0.5f, h * 0.025f));
			hero(p, w * 0.72f, h * 0.8f, 330 * u, 0x0A0408, 0x1A060E);
			p.vignette(0.5f);
		}),
		new Scene("Comic Pop-Art", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0xFFE04A, 0xFFC02A);
			Graphics2D g = p.g;
			for (int i = 0; i < 24; i++) {
				if (i % 2 == 1) continue;
				double a0 = i * Math.PI / 12, a1 = (i + 1) * Math.PI / 12;
				Path2D ray = new Path2D.Float();
				ray.moveTo(w * 0.5f, h * 0.5f);
				ray.lineTo(w * 0.5f + Math.cos(a0) * w * 1.2, h * 0.5f + Math.sin(a0) * w * 1.2);
				ray.lineTo(w * 0.5f + Math.cos(a1) * w * 1.2, h * 0.5f + Math.sin(a1) * w * 1.2);
				ray.closePath();
				g.setColor(c(0xFF5A2A, 0.85f));
				g.fill(ray);
			}
			halftone(p, 0, 0, w, h, 0xD02A1A, 0.35f, 26 * u, true);
			boom(p, w * 0.5f, h * 0.48f, 300 * u, "BOOM!", 0xFF2A3A, 0xFFF04A);
			p.vignette(0.3f);
		}),
		new Scene("Comic-Stadt", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x2A8AE8, 0x6AC0FF, 0xBFE8FF);
			halftone(p, 0, 0, w, h * 0.7f, 0x1A6AD0, 0.3f, 22 * u, false);
			Graphics2D g = p.g;
			for (int i = 0; i < 3; i++) {
				float cx = w * (0.2f + i * 0.3f), cy = h * (0.15f + i % 2 * 0.08f);
				for (int k = 0; k < 4; k++) {
					var e = new Ellipse2D.Float(cx + (k - 1.5f) * 70 * u - 60 * u, cy - 40 * u + (k % 2) * 15 * u, 140 * u, 90 * u);
					g.setColor(c(0x000000, 1));
					g.setStroke(new BasicStroke(6 * u));
					g.draw(e);
				}
				for (int k = 0; k < 4; k++) {
					g.setColor(c(0xFFFFFF, 1));
					g.fill(new Ellipse2D.Float(cx + (k - 1.5f) * 70 * u - 60 * u, cy - 40 * u + (k % 2) * 15 * u, 140 * u, 90 * u));
				}
			}
			comicCity(p, h * 0.85f, 300 * u, 650 * u, new int[]{0xE84A4A, 0x4A7AE8, 0xFFC83A, 0x5AC85A, 0xB05AE8}, 0xFFF4A0);
			boom(p, w * 0.78f, h * 0.3f, 150 * u, "POW!", 0xFF3A6A, 0xFFE84A);
		}),
		new Scene("Blitz über der Stadt", STORM, 0xC8D8F0, (p, w, h, u) -> {
			p.sky(0x05060A, 0x1A1E2A, 0x2A3040);
			p.clouds(22, -60 * u, h * 0.45f, 0x3A4458, 0.55f, 240);
			lightning(p, w * 0.58f, 0, h * 0.62f, 0x9AD0FF);
			p.glow(w * 0.58f, h * 0.3f, 600 * u, 0x8AC0FF, 0.15f);
			p.city(h * 0.8f, 260 * u, 560 * u, 0x0A0C12, new int[]{0x9AD8FF, 0xFFE0A0}, 0.25f);
			p.city(h * 0.95f, 320 * u, 700 * u, 0x040508, new int[]{0xFFE0A0}, 0.2f);
			p.vignette(0.55f);
		}),
		new Scene("Flug durchs All", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x02020A, 0x0A0A24, 0x050414);
			for (int i = 0; i < 18; i++) p.glow(p.rnd(0, w), p.rnd(0, h), p.rnd(150, 380) * u, i % 2 == 0 ? 0x6A3AF0 : 0x3A8AF0, 0.06f);
			p.stars(1400, h, 0xFFFFFF);
			p.planet(w * 0.2f, h * 0.8f, 380 * u, 0x5AA8FF, 0x1A3A8A, false);
			flyer(p, w * 0.66f, h * 0.36f, 2.4f * u, 0x2A3A6A, 0x8AE0FF);
			p.vignette(0.5f);
		}),
		// ---------- Wallpaper-Welten ----------
		new Scene("Cyberpunk-Gasse", RAIN, 0xC8B8F0, (p, w, h, u) -> {
			p.sky(0x0A0414, 0x2A0A3A, 0x5A1A6A);
			p.city(h * 0.55f, 200 * u, 450 * u, 0x14081E, new int[]{0xFF3AD8, 0x3AF0FF}, 0.4f);
			Graphics2D g = p.g;
			g.setPaint(new GradientPaint(0, 0, c(0x08040E, 1), w * 0.3f, 0, c(0x14081E, 1)));
			g.fill(new Rectangle2D.Float(0, 0, w * 0.3f, h));
			g.setPaint(new GradientPaint(w * 0.7f, 0, c(0x14081E, 1), w, 0, c(0x08040E, 1)));
			g.fill(new Rectangle2D.Float(w * 0.7f, 0, w * 0.3f, h));
			neon(p, w * 0.05f, h * 0.2f, 220 * u, 90 * u, 0xFF3AD8);
			neon(p, w * 0.08f, h * 0.45f, 140 * u, 220 * u, 0x3AF0FF);
			neon(p, w * 0.76f, h * 0.15f, 180 * u, 120 * u, 0xFFD23A);
			neon(p, w * 0.8f, h * 0.42f, 260 * u, 80 * u, 0xFF3A6A);
			g.setPaint(new GradientPaint(0, h * 0.78f, c(0x0A0612, 1), 0, h, c(0x14082A, 1)));
			g.fill(new Rectangle2D.Float(0, h * 0.78f, w, h * 0.22f));
			for (int[] n : new int[][]{{5, 0xFF3AD8}, {8, 0x3AF0FF}, {76, 0xFFD23A}, {80, 0xFF3A6A}})
				p.glow(w * (n[0] / 100f + 0.06f), h * 0.9f, 220 * u, n[1], 0.2f);
			p.vignette(0.6f);
		}),
		new Scene("Anime-Sommerabend", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x3A4AB0, 0x8A7AE0, 0xFF8AB0, 0xFFC08A);
			p.sun(w * 0.7f, h * 0.68f, 80 * u, 0xFFE8B0);
			p.clouds(12, h * 0.1f, h * 0.5f, 0xFFE0E8, 0.75f, 260);
			p.city(h * 0.86f, 60 * u, 160 * u, 0x2A1A3A, new int[]{0xFFE0A0}, 0.35f);
			Graphics2D g = p.g;
			g.setColor(c(0x1A1028, 1));
			for (float px : new float[]{0.12f, 0.48f, 0.86f}) {
				g.fill(new Rectangle2D.Float(w * px, h * 0.25f, 12 * u, h));
				g.fill(new Rectangle2D.Float(w * px - 50 * u, h * 0.28f, 112 * u, 8 * u));
			}
			g.setStroke(new BasicStroke(2.5f * u));
			for (int k = 0; k < 3; k++) {
				Path2D wire = new Path2D.Float();
				wire.moveTo(0, h * 0.27f + k * 18 * u);
				wire.quadTo(w * 0.3f, h * 0.36f + k * 18 * u, w * 0.48f, h * 0.285f + k * 6 * u);
				wire.quadTo(w * 0.67f, h * 0.36f + k * 18 * u, w, h * 0.27f + k * 18 * u);
				g.setColor(c(0x1A1028, 0.9f));
				g.draw(wire);
			}
			p.vignette(0.3f);
		}),
		new Scene("Tempel unter Kirschblüten", PETALS, 0xFFB7D5, (p, w, h, u) -> {
			p.sky(0xFFE0EC, 0xFFC8DC, 0xF0A8C8);
			p.sun(w * 0.5f, h * 0.35f, 140 * u, 0xFFF4F0);
			p.ridge(h * 0.62f, 120 * u, 0.5f, 0xD890B8, 0xC07AA0);
			Graphics2D g = p.g;
			float tx = w * 0.5f, tb = h * 0.78f;
			for (int k = 0; k < 4; k++) {
				float lw = (340 - k * 60) * u, ly = tb - k * 110 * u;
				g.setColor(c(0x3A1A2A, 1));
				g.fill(new Rectangle2D.Float(tx - lw * 0.35f, ly - 70 * u, lw * 0.7f, 70 * u));
				Path2D roof = new Path2D.Float();
				roof.moveTo(tx - lw * 0.62f, ly - 62 * u);
				roof.quadTo(tx - lw * 0.3f, ly - 78 * u, tx, ly - 110 * u);
				roof.quadTo(tx + lw * 0.3f, ly - 78 * u, tx + lw * 0.62f, ly - 62 * u);
				roof.closePath();
				g.setColor(c(0x5A1A2A, 1));
				g.fill(roof);
			}
			for (int i = 0; i < 9; i++) {
				float x = i < 4 ? w * (0.02f + i * 0.08f) : w * (0.66f + (i - 4) * 0.08f);
				p.tree(x, h * (0.9f + (i % 2) * 0.05f), p.rnd(220, 340) * u, new int[]{0xF090B8, 0xFFB7D5, 0xFFD8E8}, 0x3A1A20);
			}
			p.vignette(0.3f);
		}),
		new Scene("Schwebende Inseln", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x3A7AE0, 0x8AC8FF, 0xD8F0FF);
			p.clouds(18, h * 0.4f, h * 1.0f, 0xFFFFFF, 0.8f, 260);
			island(p, w * 0.3f, h * 0.45f, 360 * u, 0x5AC85A, 0x8A6A4A);
			island(p, w * 0.72f, h * 0.3f, 240 * u, 0x6AD86A, 0x9A7A5A);
			island(p, w * 0.86f, h * 0.62f, 140 * u, 0x5AC85A, 0x8A6A4A);
			island(p, w * 0.1f, h * 0.2f, 110 * u, 0x6AD86A, 0x9A7A5A);
			p.vignette(0.25f);
		}),
		new Scene("Kristallhöhle", SPARKLE, 0xC8A0FF, (p, w, h, u) -> {
			p.sky(0x05030C, 0x140A2A, 0x0A0614);
			p.glow(w * 0.5f, h * 0.6f, 700 * u, 0x6A3AF0, 0.15f);
			int[] cols = {0xB06CFF, 0x3AC8FF, 0xFF5AD8};
			for (int i = 0; i < 26; i++) {
				float x = p.rnd(0, w), sz = p.rnd(60, 260) * u;
				crystal(p, x, h * p.rnd(0.85f, 1.05f), sz * 1.6f, sz * 0.45f, p.rnd(-0.4f, 0.4f), cols[i % 3]);
			}
			for (int i = 0; i < 10; i++) {
				float x = p.rnd(0, w), sz = p.rnd(50, 160) * u;
				crystal(p, x, h * p.rnd(-0.05f, 0.05f), -sz * 1.4f, sz * 0.4f, p.rnd(-0.3f, 0.3f), cols[i % 3]);
			}
			p.vignette(0.6f);
		}),
		new Scene("Schwarzes Loch", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x010103, 0x05040C, 0x010103);
			p.stars(1500, h, 0xFFFFFF);
			Graphics2D g = p.g;
			float cx = w * 0.5f, cy = h * 0.5f, r = 160 * u;
			for (int k = 0; k < 30; k++) {
				float rr = r * (1.4f + k * 0.12f);
				g.setStroke(new BasicStroke((10 - k * 0.25f) * u));
				g.setColor(c(m(0xFFE0A0, 0xFF5A1A, k / 30f), 0.25f * (1 - k / 30f)));
				g.draw(new Ellipse2D.Float(cx - rr * 1.9f, cy - rr * 0.32f, rr * 3.8f, rr * 0.64f));
			}
			p.glow(cx, cy, r * 2.6f, 0xFF9A3A, 0.35f);
			g.setColor(c(0x000000, 1));
			g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
			g.setStroke(new BasicStroke(5 * u));
			g.setColor(c(0xFFE8B0, 0.9f));
			g.draw(new Ellipse2D.Float(cx - r * 1.03f, cy - r * 1.03f, r * 2.06f, r * 2.06f));
			p.vignette(0.5f);
		}),
		new Scene("Neon-Berge", STARS, 0xFF6AD8, (p, w, h, u) -> {
			p.sky(0x0A0428, 0x3A1A7A, 0xA04AE0, 0xFF6AC8);
			p.stars(500, h * 0.5f, 0xFFFFFF);
			p.synth(0xFFE05A, 0xFF3AA0, 0xFF3AD8);
			Graphics2D g = p.g;
			java.util.Random r = new java.util.Random(5);
			for (int layer = 0; layer < 2; layer++) {
				Path2D ridge = new Path2D.Float();
				float hor = h * 0.6f;
				ridge.moveTo(0, hor);
				for (float x = 0; x <= w; x += 60 * u) ridge.lineTo(x, hor - (r.nextFloat() * (layer == 0 ? 260 : 150) + 20) * u);
				ridge.lineTo(w, hor);
				ridge.closePath();
				g.setColor(c(layer == 0 ? 0x1A0830 : 0x0A0418, 1));
				g.fill(ridge);
				g.setStroke(new BasicStroke(3 * u));
				g.setColor(c(layer == 0 ? 0x3AF0FF : 0xFF3AD8, 0.9f));
				g.draw(ridge);
			}
			p.vignette(0.4f);
		}),
		new Scene("Riesenmond über dem Meer", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x02040C, 0x0C1A3A, 0x1A2A5A);
			p.stars(900, h * 0.6f, 0xFFFFFF);
			p.moon(w * 0.5f, h * 0.38f, 300 * u, 0xF4F0E0);
			p.water(h * 0.66f, 0x0C1A3A, 0x02040A, 0xF4F0E0, w * 0.5f, w * 0.18f);
			p.vignette(0.5f);
		}),
		new Scene("Leuchtender Pilzwald", FIREFLIES, 0xC8FF6A, (p, w, h, u) -> {
			p.sky(0x020A0E, 0x0A2028, 0x103038);
			p.forest(h * 0.7f, 260 * u, 520 * u, 0x041014, 0x0A2028, 0.4f, 0, 1f);
			p.haze(h * 0.5f, h * 0.85f, 0x2A8A8A, 0.3f);
			int[] cols = {0x3AF0FF, 0xB06CFF, 0x6AFF8A, 0xFF5AD8};
			for (int i = 0; i < 18; i++) mushroom(p, p.rnd(0, w), h * p.rnd(0.82f, 1.02f), p.rnd(50, 170) * u, cols[i % 4]);
			p.vignette(0.55f);
		}),
		new Scene("Lavawelt", EMBERS, 0xFF8A2A, (p, w, h, u) -> {
			p.sky(0x1A0404, 0x5A1008, 0xA02A0A);
			p.clouds(16, -40 * u, h * 0.4f, 0x3A0A06, 0.6f, 220);
			p.volcano(w * 0.5f, h * 0.8f, 520 * u, 900 * u);
			p.glow(w * 0.5f, h * 0.35f, 400 * u, 0xFF7A1A, 0.3f);
			Graphics2D g = p.g;
			g.setPaint(new GradientPaint(0, h * 0.85f, c(0xFF5A1A, 1), 0, h, c(0xFFD23A, 1)));
			g.fill(new Rectangle2D.Float(0, h * 0.88f, w, h * 0.12f));
			p.vignette(0.5f);
		}),
		new Scene("Glitch-Welt", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x05050A, 0x0A1420, 0x101A2A);
			p.city(h * 0.8f, 200 * u, 520 * u, 0x05080E, new int[]{0x2AF0FF, 0xFF2A6A}, 0.3f);
			Graphics2D g = p.g;
			java.util.Random r = new java.util.Random(77);
			for (int i = 0; i < 70; i++) {
				float y = r.nextFloat() * h, bh = (2 + r.nextFloat() * 16) * u, x = r.nextFloat() * w, bw = (60 + r.nextFloat() * 500) * u;
				int col = r.nextInt(3) == 0 ? 0xFF2A6A : r.nextBoolean() ? 0x2AF0FF : 0xF0F0F0;
				g.setColor(c(col, 0.25f + r.nextFloat() * 0.4f));
				g.fill(new Rectangle2D.Float(x, y, bw, bh));
			}
			p.vignette(0.5f);
		}),
	};
}
