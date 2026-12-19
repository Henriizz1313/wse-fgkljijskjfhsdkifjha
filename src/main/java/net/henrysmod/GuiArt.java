package net.henrysmod;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Inventar und Hotbar in hoher Auflösung (4-fach): weiche Rundungen, Verläufe, Glas-Slots und
 * Deko wie Schnee, Blüten oder Sterne. Das Layout (wo die Slots sind) wird aus der Minecraft-Textur gelesen.
 * Reines Java, damit man es ohne Spiel testen kann.
 */
public final class GuiArt {
	private GuiArt() {
	}

	/** Malt direkt ein fertiges Bild statt über die 32er-Malfläche. */
	public interface Hd extends Art.Painter {
		BufferedImage render(String path, BufferedImage van);

		@Override
		default void paint(Art.P p, String path) {
		}
	}

	public static final int S = 4;

	/**
	 * Thema: Farben für Fläche oben/unten, Rand, Slot, Akzent, Herz-Farbe, Deko-Art.
	 * deco: snow, frost, xmas, sakura, autumn, ocean, galaxy, neon, gold, lava, moss, clean
	 */
	public record Theme(String name, String tags, int top, int bottom, int rim, int slot, int accent, int heart, String deco) {}

	public static final Theme[] THEMES = {
		new Theme("Schneegestöber", "winter schnee weihnachten", 0xB4C8DC, 0x8AA4BE, 0x5A7A98, 0x7E98B2, 0xFFFFFF, 0xE8364A, "snow"),
		new Theme("Frostglas", "winter eis glas clean", 0x2A3E58, 0x14202E, 0x8FD8FF, 0x0C1622, 0x9FE4FF, 0x6AC8FF, "frost"),
		new Theme("Winterwunder", "weihnachten winter rot", 0xC8323C, 0x861C26, 0xFFE6A0, 0x5A1018, 0x2FA84F, 0xFF3A4A, "xmas"),
		new Theme("Sakura", "rosa blüte kirschblüte frühling", 0xFFE6EF, 0xF6B8CE, 0xC86A92, 0xD890AE, 0xFF7EB6, 0xFF4A8A, "sakura"),
		new Theme("Herbstlaub", "herbst natur blätter", 0xE8B276, 0xB46A36, 0x6A3A1A, 0x8A4E26, 0xFF8A2A, 0xE0402A, "autumn"),
		new Theme("Ozean", "meer wasser blau", 0x58C0EE, 0x1A5E9E, 0xBFF0FF, 0x0F3E6E, 0x7CF0E2, 0x3AE0FF, "ocean"),
		new Theme("Galaxie", "weltraum sterne nacht", 0x2A1A52, 0x0C0820, 0xB06CFF, 0x07051A, 0x4FA8FF, 0xC86CFF, "galaxy"),
		new Theme("Neon", "neon gaming dunkel", 0x15121E, 0x0A0910, 0xFF3AD8, 0x05040A, 0x3AF0FF, 0xFF3AD8, "neon"),
		new Theme("Gold-Luxus", "gold könig luxus", 0x2A2620, 0x15130F, 0xFFC83A, 0x0E0C09, 0xFFE89A, 0xFFC83A, "gold"),
		new Theme("Vulkan", "lava feuer", 0x3A1E16, 0x1A0C08, 0xFF7A1A, 0x120806, 0xFFD23F, 0xFF5A1A, "lava"),
		new Theme("Moos", "natur wald grün", 0x8AB86A, 0x4E7A3A, 0x2E4A22, 0x3E5E2E, 0xC8F07A, 0xE8364A, "moss"),
		new Theme("Clean Dunkel", "clean modern dunkel glas", 0x2A2C34, 0x17181E, 0x5A5E6E, 0x101116, 0xA855F7, 0xF43F5E, "clean"),
		new Theme("Clean Hell", "clean modern hell weiß", 0xFAFAFC, 0xDCDEE6, 0x9A9EAE, 0xB8BCC8, 0x3D7BFF, 0xF43F5E, "clean"),
	};

	public static Art.Design[] designs() {
		Art.Design[] out = new Art.Design[THEMES.length];
		for (int i = 0; i < THEMES.length; i++) {
			Theme th = THEMES[i];
			out[i] = new Art.Design(th.name(), th.tags(), th.top(), (Hd) (path, van) -> render(th, path, van));
		}
		return out;
	}

	// ------------------------------------------------------------------ Hilfen
	private static Color c(int rgb) {
		return new Color(rgb & 0xFFFFFF);
	}

	private static Color c(int rgb, int a) {
		return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, Math.max(0, Math.min(255, a)));
	}

	private static int mix(int a, int b, float t) {
		int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (g << 8) | bl;
	}

	private static float lum(int rgb) {
		return (((rgb >> 16) & 255) * 0.3f + ((rgb >> 8) & 255) * 0.59f + (rgb & 255) * 0.11f) / 255f;
	}

	private static Graphics2D g(BufferedImage img) {
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		return g;
	}

	private static RoundRectangle2D rr(double x, double y, double w, double h, double r) {
		return new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2);
	}

	public static BufferedImage render(Theme th, String path, BufferedImage van) {
		if (path.contains("container/inventory")) return inventory(th, van);
		if (path.endsWith("hotbar_selection")) return selection(th);
		if (path.endsWith("hud/hotbar")) return hotbar(th);
		if (path.contains("heart")) return heart(th, path.contains("container"));
		if (path.contains("food")) return food(th, path.contains("empty"));
		return null;
	}

	// ------------------------------------------------------------------ Fläche
	/** Grundfläche mit Verlauf, feiner Struktur, Glas-Glanz und weichem Rand. */
	private static void panel(Graphics2D g, Theme th, double x, double y, double w, double h, double r, long seed) {
		Shape body = rr(x, y, w, h, r);
		// Außenrand
		g.setColor(c(mix(th.rim(), 0x000000, 0.45f)));
		g.fill(rr(x, y, w, h, r));
		Shape inner = rr(x + S * 0.75, y + S * 0.75, w - S * 1.5, h - S * 1.5, r - S * 0.6);
		g.setPaint(new GradientPaint((float) x, (float) y, c(th.top()), (float) x, (float) (y + h), c(th.bottom())));
		g.fill(inner);
		var old = g.getClip();
		g.clip(inner);
		texture(g, th, x, y, w, h, seed);
		// Glanz oben (Glas)
		g.setPaint(new GradientPaint((float) x, (float) y, c(0xFFFFFF, lum(th.top()) > 0.6f ? 70 : 34), (float) x, (float) (y + Math.min(h * 0.45, 40 * S)), c(0xFFFFFF, 0)));
		g.fill(new java.awt.Rectangle((int) x, (int) y, (int) w, (int) (h * 0.5)));
		g.setClip(old);
		// feine helle Innenkante oben-links, dunkle unten-rechts
		g.setStroke(new BasicStroke(S * 0.5f));
		g.setColor(c(0xFFFFFF, 90));
		g.draw(rr(x + S * 1.1, y + S * 1.1, w - S * 2.2, h - S * 2.2, r - S));
		g.setColor(c(th.rim(), 170));
		g.setStroke(new BasicStroke(S * 0.45f));
		g.draw(rr(x + S * 0.4, y + S * 0.4, w - S * 0.8, h - S * 0.8, r - S * 0.2));
		if (th.deco().equals("neon")) glowStroke(g, rr(x + S * 0.6, y + S * 0.6, w - S * 1.2, h - S * 1.2, r - S * 0.4), th.rim(), th.accent());
		if (th.deco().equals("gold")) goldCorners(g, th, x, y, w, h);
	}

	private static void glowStroke(Graphics2D g, Shape s, int c1, int c2) {
		for (int k = 4; k >= 1; k--) {
			g.setStroke(new BasicStroke(S * k * 0.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.setColor(c(c1, 26));
			g.draw(s);
		}
		g.setStroke(new BasicStroke(S * 0.45f));
		g.setColor(c(c2, 230));
		g.draw(s);
	}

	private static void goldCorners(Graphics2D g, Theme th, double x, double y, double w, double h) {
		g.setStroke(new BasicStroke(S * 0.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int k = 0; k < 4; k++) {
			double cx = k % 2 == 0 ? x + S * 3 : x + w - S * 3, cy = k < 2 ? y + S * 3 : y + h - S * 3;
			int sx = k % 2 == 0 ? 1 : -1, sy = k < 2 ? 1 : -1;
			Path2D p = new Path2D.Double();
			p.moveTo(cx, cy + sy * S * 9);
			p.quadTo(cx, cy, cx + sx * S * 9, cy);
			g.setPaint(new GradientPaint((float) cx, (float) cy, c(0xFFF0B0), (float) (cx + sx * S * 9), (float) (cy + sy * S * 9), c(0xB8861A)));
			g.draw(p);
			g.fill(new Ellipse2D.Double(cx + sx * S * 1.6 - S, cy + sy * S * 1.6 - S, S * 2, S * 2));
		}
	}

	/** Struktur der Fläche je nach Thema (dezent). */
	private static void texture(Graphics2D g, Theme th, double x, double y, double w, double h, long seed) {
		Random r = new Random(seed);
		switch (th.deco()) {
			case "galaxy" -> {
				for (int i = 0; i < 4; i++) {
					double cx = x + r.nextDouble() * w, cy = y + r.nextDouble() * h, rad = (20 + r.nextDouble() * 40) * S;
					var rg = new java.awt.RadialGradientPaint((float) cx, (float) cy, (float) rad, new float[]{0, 1}, new Color[]{c(i % 2 == 0 ? th.rim() : th.accent(), 60), c(0, 0)});
					g.setPaint(rg);
					g.fill(new Ellipse2D.Double(cx - rad, cy - rad, rad * 2, rad * 2));
				}
				for (int i = 0; i < w * h / (S * S * 60); i++) {
					double sx = x + r.nextDouble() * w, sy = y + r.nextDouble() * h, s = (0.3 + r.nextDouble() * 0.7) * S * 0.6;
					g.setColor(c(0xFFFFFF, 90 + r.nextInt(160)));
					g.fill(new Ellipse2D.Double(sx, sy, s, s));
				}
			}
			case "ocean" -> {
				for (int i = 0; i < 6; i++) {
					double yy = y + h * (0.55 + i * 0.08);
					Path2D p = new Path2D.Double();
					p.moveTo(x, yy);
					for (double xx = x; xx <= x + w; xx += S * 2) p.lineTo(xx, yy + Math.sin(xx / (S * 9) + i) * S * 1.4);
					p.lineTo(x + w, y + h);
					p.lineTo(x, y + h);
					p.closePath();
					g.setColor(c(th.bottom(), 40));
					g.fill(p);
				}
				for (int i = 0; i < 14; i++) {
					double bx = x + r.nextDouble() * w, by = y + h * 0.3 + r.nextDouble() * h * 0.7, br = (1 + r.nextDouble() * 2.2) * S;
					g.setStroke(new BasicStroke(S * 0.35f));
					g.setColor(c(0xFFFFFF, 80));
					g.draw(new Ellipse2D.Double(bx, by, br, br));
				}
			}
			case "lava" -> {
				g.setStroke(new BasicStroke(S * 0.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				for (int i = 0; i < 7; i++) {
					double px = x + r.nextDouble() * w, py = y + h * (0.6 + r.nextDouble() * 0.4);
					Path2D p = new Path2D.Double();
					p.moveTo(px, py);
					for (int k = 0; k < 6; k++) {
						px += (r.nextDouble() - 0.5) * S * 10;
						py += (r.nextDouble() - 0.7) * S * 5;
						p.lineTo(px, py);
					}
					for (int k = 3; k >= 1; k--) {
						g.setStroke(new BasicStroke(S * k * 0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
						g.setColor(c(th.rim(), 40));
						g.draw(p);
					}
					g.setStroke(new BasicStroke(S * 0.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					g.setColor(c(th.accent(), 220));
					g.draw(p);
				}
			}
			case "frost" -> {
				g.setStroke(new BasicStroke(S * 0.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				for (int k = 0; k < 4; k++) {
					double cx = k % 2 == 0 ? x : x + w, cy = k < 2 ? y : y + h;
					for (int i = 0; i < 10; i++) {
						double a = Math.atan2(y + h / 2 - cy, x + w / 2 - cx) + (r.nextDouble() - 0.5) * 1.4;
						double len = (10 + r.nextDouble() * 22) * S;
						double ex = cx + Math.cos(a) * len, ey = cy + Math.sin(a) * len;
						g.setColor(c(th.accent(), 70 + r.nextInt(60)));
						g.draw(new java.awt.geom.Line2D.Double(cx, cy, ex, ey));
						for (int b = 1; b < 4; b++) {
							double mx = cx + (ex - cx) * b / 4, my = cy + (ey - cy) * b / 4, bl = len * 0.18;
							for (int sd = -1; sd <= 1; sd += 2)
								g.draw(new java.awt.geom.Line2D.Double(mx, my, mx + Math.cos(a + sd * 0.7) * bl, my + Math.sin(a + sd * 0.7) * bl));
						}
					}
				}
			}
			case "xmas", "snow", "sakura", "autumn", "moss" -> {
				// feine Stoff-/Papierstruktur
				for (int i = 0; i < w * h / (S * S * 6); i++) {
					double sx = x + r.nextDouble() * w, sy = y + r.nextDouble() * h;
					g.setColor(r.nextBoolean() ? c(0xFFFFFF, 14) : c(0x000000, 12));
					g.fill(new Ellipse2D.Double(sx, sy, S * 0.8, S * 0.8));
				}
				if (th.deco().equals("xmas")) {
					// feines Rautenmuster
					g.setStroke(new BasicStroke(S * 0.25f));
					g.setColor(c(0xFFFFFF, 16));
					for (double k = -h; k < w; k += S * 8) {
						g.draw(new java.awt.geom.Line2D.Double(x + k, y, x + k + h, y + h));
						g.draw(new java.awt.geom.Line2D.Double(x + k + h, y, x + k, y + h));
					}
				}
			}
			default -> {
			}
		}
	}

	/** Deko hinter den Slots (Blüten, Blätter ...). */
	private static void decoBack(Graphics2D g, Theme th, double x, double y, double w, double h, long seed) {
		Random r = new Random(seed * 7 + 3);
		switch (th.deco()) {
			case "sakura" -> {
				for (int i = 0; i < Math.max(4, w * h / (S * S * 500)); i++) blossom(g, x + r.nextDouble() * w, y + r.nextDouble() * h, (2 + r.nextDouble() * 2.5) * S, r.nextDouble() * 6, 60 + r.nextInt(90));
				for (int i = 0; i < Math.max(4, w * h / (S * S * 300)); i++) petal(g, x + r.nextDouble() * w, y + r.nextDouble() * h, (1.2 + r.nextDouble()) * S, r.nextDouble() * 6, 0xFFB7D5, 120);
			}
			case "autumn" -> {
				int[] cols = {0xE8802A, 0xD8402A, 0xE8B03A, 0x9A5A2A};
				for (int i = 0; i < Math.max(5, w * h / (S * S * 260)); i++) leaf(g, x + r.nextDouble() * w, y + r.nextDouble() * h, (2 + r.nextDouble() * 2) * S, r.nextDouble() * 6, cols[i % 4], 110);
			}
			case "snow", "xmas", "frost" -> {
				for (int i = 0; i < Math.max(5, w * h / (S * S * 220)); i++) {
					double sx = x + r.nextDouble() * w, sy = y + r.nextDouble() * h, s = (0.5 + r.nextDouble()) * S;
					g.setColor(c(0xFFFFFF, th.deco().equals("snow") ? 150 : 110));
					g.fill(new Ellipse2D.Double(sx, sy, s, s));
				}
				for (int i = 0; i < 3; i++) flake(g, x + r.nextDouble() * w, y + h * 0.2 + r.nextDouble() * h * 0.8, (2.5 + r.nextDouble() * 1.5) * S, c(0xFFFFFF, 90));
			}
			default -> {
			}
		}
	}

	/** Deko über der Fläche: Schnee-Kappe oben, Eiszapfen, Moos, Lichterkette. */
	private static void decoFront(Graphics2D g, Theme th, double x, double y, double w, double h, double r, long seed, boolean icicles) {
		Random rnd = new Random(seed * 13 + 5);
		switch (th.deco()) {
			case "snow", "xmas", "frost" -> {
				double band = icicles ? S * 5.2 : S * 2.6;
				Area snow = new Area(rr(x + S * 0.2, y - S * 0.2, w - S * 0.4, band, Math.min(r, S * 3)));
				for (double xx = x + S * 2; xx < x + w - S * 2; xx += S * (3 + rnd.nextDouble() * 4)) {
					double bw = S * (4 + rnd.nextDouble() * 7), bh = band * (0.35 + rnd.nextDouble() * 0.45);
					snow.add(new Area(new Ellipse2D.Double(xx - bw / 2, y + band - bh / 2, bw, bh)));
				}
				snow.intersect(new Area(rr(x, y, w, h, r)));
				g.setColor(c(0x3A5A7A, 90));
				var at = java.awt.geom.AffineTransform.getTranslateInstance(0, S * 1.0);
				g.fill(snow.createTransformedArea(at));
				g.setPaint(new GradientPaint((float) x, (float) y, c(0xFFFFFF), (float) x, (float) (y + S * 4), c(0xDDEBF6)));
				g.fill(snow);
				g.setStroke(new BasicStroke(S * 0.35f));
				g.setColor(c(0x6A8AAE, 150));
				g.draw(snow);
				g.setColor(c(0xFFFFFF, 220));
				g.setStroke(new BasicStroke(S * 0.4f));
				g.draw(new java.awt.geom.Line2D.Double(x + r, y + S * 0.5, x + w - r, y + S * 0.5));
				// Glitzer im Schnee
				for (int i = 0; i < w / (S * 6); i++) {
					double sx = x + S * 2 + rnd.nextDouble() * (w - S * 4), sy = y + S * (0.6 + rnd.nextDouble() * 2);
					g.setColor(c(0xBFE8FF, 200));
					g.fill(new Ellipse2D.Double(sx, sy, S * 0.45, S * 0.45));
				}
				if (icicles) {
					for (double xx = x + r + S * 2; xx < x + w - r - S; xx += S * (6 + rnd.nextDouble() * 9)) {
						double len = S * (0.8 + rnd.nextDouble() * 1.2), wd = S * (1 + rnd.nextDouble() * 0.6), top = y + S * 5.6;
						Path2D p = new Path2D.Double();
						p.moveTo(xx - wd / 2, top);
						p.lineTo(xx + wd / 2, top);
						p.lineTo(xx + wd * 0.1, top + len);
						p.closePath();
						g.setPaint(new GradientPaint((float) xx, (float) top, c(0xEAF8FF, 245), (float) xx, (float) (top + len), c(0x9FD8FF, 190)));
						g.fill(p);
					}
				}
				if (th.deco().equals("xmas")) {
					// Lichterkette unten
					int[] cols = {0xFF4040, 0x40D060, 0xFFD040, 0x40A0FF};
					double ly = y + h - S * 3.2;
					Path2D wire = new Path2D.Double();
					wire.moveTo(x + r, ly);
					int n = (int) ((w - 2 * r) / (S * 9));
					for (int i = 0; i <= n; i++) wire.quadTo(x + r + (i - 0.5) * S * 9, ly + S * 1.4, x + r + i * S * 9, ly);
					g.setStroke(new BasicStroke(S * 0.35f));
					g.setColor(c(0x1A3A1A, 220));
					g.draw(wire);
					for (int i = 0; i < n; i++) {
						double bx = x + r + (i + 0.5) * S * 9, by = ly + S * 0.9;
						var rg = new java.awt.RadialGradientPaint((float) bx, (float) by, S * 3.2f, new float[]{0, 1}, new Color[]{c(cols[i % 4], 150), c(cols[i % 4], 0)});
						g.setPaint(rg);
						g.fill(new Ellipse2D.Double(bx - S * 3.2, by - S * 3.2, S * 6.4, S * 6.4));
						g.setColor(c(cols[i % 4]));
						g.fill(new Ellipse2D.Double(bx - S * 0.8, by - S * 0.4, S * 1.6, S * 2));
						g.setColor(c(0xFFFFFF, 200));
						g.fill(new Ellipse2D.Double(bx - S * 0.4, by, S * 0.5, S * 0.6));
					}
				}
			}
			case "moss" -> {
				Area moss = new Area();
				for (double xx = x + S; xx < x + w - S; xx += S * (2 + rnd.nextDouble() * 3)) {
					double bw = S * (3 + rnd.nextDouble() * 5), bh = S * (2 + rnd.nextDouble() * 2.4);
					moss.add(new Area(new Ellipse2D.Double(xx - bw / 2, y + S * 0.5 - bh / 3, bw, bh)));
				}
				moss.intersect(new Area(rr(x, y, w, h, r)));
				g.setPaint(new GradientPaint((float) x, (float) y, c(0x8AD04A), (float) x, (float) (y + S * 3), c(0x3E7A2A)));
				g.fill(moss);
				for (int i = 0; i < w / (S * 3); i++) {
					g.setColor(c(rnd.nextBoolean() ? 0xB8F07A : 0x2E5A1E, 160));
					g.fill(new Ellipse2D.Double(x + S + rnd.nextDouble() * (w - S * 2), y + S * (0.5 + rnd.nextDouble() * 1.6), S * 0.7, S * 0.7));
				}
			}
			case "sakura" -> {
				blossom(g, x + S * 3, y + S * 3, S * 3.2, 0.3, 255);
				blossom(g, x + w - S * 4, y + h - S * 4, S * 2.6, 1.1, 255);
			}
			case "autumn" -> {
				leaf(g, x + S * 3, y + S * 3, S * 3, 0.8, 0xE8802A, 255);
				leaf(g, x + w - S * 4, y + S * 3.5, S * 2.6, 2.2, 0xD8402A, 255);
			}
			default -> {
			}
		}
	}

	private static void flake(Graphics2D g, double x, double y, double r, Color col) {
		g.setColor(col);
		g.setStroke(new BasicStroke((float) (r * 0.16), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int k = 0; k < 3; k++) {
			double a = k * Math.PI / 3;
			g.draw(new java.awt.geom.Line2D.Double(x - Math.cos(a) * r, y - Math.sin(a) * r, x + Math.cos(a) * r, y + Math.sin(a) * r));
		}
	}

	private static void petal(Graphics2D g, double x, double y, double s, double rot, int col, int a) {
		var old = g.getTransform();
		g.translate(x, y);
		g.rotate(rot);
		g.setColor(c(col, a));
		g.fill(new Ellipse2D.Double(-s, -s * 0.6, s * 2, s * 1.2));
		g.setColor(c(0xFFFFFF, a / 2));
		g.fill(new Ellipse2D.Double(-s * 0.8, -s * 0.5, s, s * 0.5));
		g.setTransform(old);
	}

	private static void blossom(Graphics2D g, double x, double y, double s, double rot, int a) {
		for (int k = 0; k < 5; k++) {
			double an = rot + k * Math.PI * 2 / 5;
			var old = g.getTransform();
			g.translate(x + Math.cos(an) * s * 0.85, y + Math.sin(an) * s * 0.85);
			g.rotate(an);
			g.setPaint(new GradientPaint((float) -s, 0, c(0xFF9CC6, a), (float) s, 0, c(0xFFE4EF, a)));
			Path2D p = new Path2D.Double();
			p.moveTo(-s * 0.9, 0);
			p.curveTo(-s * 0.4, -s * 0.9, s * 0.8, -s * 0.8, s, -s * 0.15);
			p.lineTo(s * 0.75, 0);
			p.lineTo(s, s * 0.15);
			p.curveTo(s * 0.8, s * 0.8, -s * 0.4, s * 0.9, -s * 0.9, 0);
			g.fill(p);
			g.setTransform(old);
		}
		g.setColor(c(0xFFD84A, a));
		g.fill(new Ellipse2D.Double(x - s * 0.35, y - s * 0.35, s * 0.7, s * 0.7));
	}

	private static void leaf(Graphics2D g, double x, double y, double s, double rot, int col, int a) {
		var old = g.getTransform();
		g.translate(x, y);
		g.rotate(rot);
		Path2D p = new Path2D.Double();
		p.moveTo(-s, 0);
		p.curveTo(-s * 0.3, -s * 0.9, s * 0.6, -s * 0.7, s, 0);
		p.curveTo(s * 0.6, s * 0.7, -s * 0.3, s * 0.9, -s, 0);
		g.setPaint(new GradientPaint((float) -s, (float) -s, c(mix(col, 0xFFFFFF, 0.3f), a), (float) s, (float) s, c(mix(col, 0x000000, 0.25f), a)));
		g.fill(p);
		g.setStroke(new BasicStroke((float) (s * 0.08)));
		g.setColor(c(mix(col, 0x000000, 0.4f), a));
		g.draw(new java.awt.geom.Line2D.Double(-s * 1.3, 0, s * 0.9, 0));
		g.setTransform(old);
	}

	/** Slot: eingelassene Glasfläche mit innerem Schatten und heller Unterkante. */
	private static void slot(Graphics2D g, Theme th, double x, double y, double w, double h) {
		double r = Math.min(w, h) * 0.16;
		boolean dark = lum(th.slot()) < 0.25f;
		g.setColor(c(0x000000, dark ? 110 : 70));
		g.fill(rr(x - S * 0.4, y - S * 0.4, w + S * 0.8, h + S * 0.8, r + S * 0.3));
		g.setPaint(new GradientPaint((float) x, (float) y, c(mix(th.slot(), 0x000000, 0.25f)), (float) x, (float) (y + h), c(mix(th.slot(), 0xFFFFFF, dark ? 0.08f : 0.18f))));
		g.fill(rr(x, y, w, h, r));
		// innerer Schatten oben
		var old = g.getClip();
		g.clip(rr(x, y, w, h, r));
		g.setPaint(new GradientPaint((float) x, (float) y, c(0x000000, 70), (float) x, (float) (y + h * 0.3), c(0x000000, 0)));
		g.fill(new java.awt.Rectangle((int) x, (int) y, (int) w + 1, (int) (h * 0.3) + 1));
		g.setClip(old);
		g.setStroke(new BasicStroke(S * 0.35f));
		g.setColor(c(0xFFFFFF, dark ? 40 : 110));
		g.draw(new java.awt.geom.Line2D.Double(x + r, y + h + S * 0.2, x + w - r, y + h + S * 0.2));
		if (th.deco().equals("neon")) {
			g.setStroke(new BasicStroke(S * 0.3f));
			g.setColor(c(th.accent(), 110));
			g.draw(rr(x, y, w, h, r));
		}
		if (th.deco().equals("gold")) {
			g.setStroke(new BasicStroke(S * 0.3f));
			g.setColor(c(0xC8961E, 170));
			g.draw(rr(x, y, w, h, r));
		}
	}

	// ------------------------------------------------------------------ Inventar
	public static BufferedImage inventory(Theme th, BufferedImage van) {
		int vw = van.getWidth(), vh = van.getHeight();
		int k = Math.max(1, 256 / vw);
		BufferedImage out = new BufferedImage(vw * S, vh * S, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = g(out);
		// Umriss der Fläche aus der Vorlage
		int minX = vw, minY = vh, maxX = 0, maxY = 0;
		for (int y = 0; y < vh; y++)
			for (int x = 0; x < vw; x++)
				if ((van.getRGB(x, y) >>> 24) > 0) {
					minX = Math.min(minX, x);
					minY = Math.min(minY, y);
					maxX = Math.max(maxX, x);
					maxY = Math.max(maxY, y);
				}
		if (maxX <= minX) return null;
		double px = minX * S, py = minY * S, pw = (maxX - minX + 1) * S, ph = (maxY - minY + 1) * S, r = 5 * S;
		long seed = th.name().hashCode();
		panel(g, th, px, py, pw, ph, r, seed);
		var clip = g.getClip();
		g.clip(rr(px + S, py + S, pw - 2 * S, ph - 2 * S, r - S));
		decoBack(g, th, px, py, pw, ph, seed);
		g.setClip(clip);
		boolean[] used = new boolean[vw * vh];
		// Slots: grauer Innenbereich mit dunkler Kante links und oben
		for (int y = 1; y < vh; y++)
			for (int x = 1; x < vw; x++) {
				if (used[y * vw + x]) continue;
				int p = van.getRGB(x, y) & 0xFFFFFF, l = van.getRGB(x - 1, y) & 0xFFFFFF, t = van.getRGB(x, y - 1) & 0xFFFFFF;
				if (p == 0x8B8B8B && l == 0x373737 && t == 0x373737) {
					int w = 0, h = 0;
					while (x + w < vw && (van.getRGB(x + w, y) & 0xFFFFFF) == 0x8B8B8B) w++;
					while (y + h < vh && (van.getRGB(x, y + h) & 0xFFFFFF) == 0x8B8B8B) h++;
					if (w >= 8 && h >= 8) {
						for (int yy = y - 1; yy <= y + h; yy++) for (int xx = x - 1; xx <= x + w; xx++) if (xx >= 0 && yy >= 0 && xx < vw && yy < vh) used[yy * vw + xx] = true;
						slot(g, th, x * S, y * S, w * S, h * S);
					}
				}
			}
		// Spielerfenster: großes schwarzes Feld
		int bx0 = vw, by0 = vh, bx1 = -1, by1 = -1;
		for (int y = minY + 2; y < maxY - 1; y++)
			for (int x = minX + 2; x < maxX - 1; x++) {
				if ((van.getRGB(x, y) & 0xFFFFFF) != 0 || (van.getRGB(x, y) >>> 24) < 200) continue;
				if ((van.getRGB(x + 1, y) & 0xFFFFFF) == 0 && (van.getRGB(x, y + 1) & 0xFFFFFF) == 0 && (van.getRGB(x - 1, y) & 0xFFFFFF) == 0 && (van.getRGB(x, y - 1) & 0xFFFFFF) == 0) {
					bx0 = Math.min(bx0, x);
					by0 = Math.min(by0, y);
					bx1 = Math.max(bx1, x);
					by1 = Math.max(by1, y);
				}
			}
		if (bx1 > bx0) {
			double x = (bx0 - 1) * S, y = (by0 - 1) * S, w = (bx1 - bx0 + 3) * S, h = (by1 - by0 + 3) * S;
			for (int yy = by0 - 2; yy <= by1 + 2; yy++) for (int xx = bx0 - 2; xx <= bx1 + 2; xx++) used[yy * vw + xx] = true;
			g.setColor(c(0x000000, 90));
			g.fill(rr(x - S * 0.5, y - S * 0.5, w + S, h + S, S * 3));
			g.setPaint(new GradientPaint((float) x, (float) y, c(mix(th.slot(), 0x000000, 0.55f)), (float) x, (float) (y + h), c(mix(th.slot(), 0x000000, 0.25f))));
			g.fill(rr(x, y, w, h, S * 2.6));
			var rg = new java.awt.RadialGradientPaint((float) (x + w / 2), (float) (y + h * 0.85), (float) (w * 0.6), new float[]{0, 1}, new Color[]{c(th.accent(), 70), c(th.accent(), 0)});
			g.setPaint(rg);
			g.fill(rr(x, y, w, h, S * 2.6));
			g.setStroke(new BasicStroke(S * 0.4f));
			g.setColor(c(th.accent(), 120));
			g.draw(rr(x, y, w, h, S * 2.6));
		}
		// übrige graue Details (Pfeil): als glatte Form neu zeichnen
		int ax0 = vw, ay0 = vh, ax1 = -1, ay1 = -1;
		for (int y = minY + 2; y < maxY - 1; y++)
			for (int x = minX + 2; x < maxX - 1; x++)
				if (!used[y * vw + x] && (van.getRGB(x, y) & 0xFFFFFF) == 0x8B8B8B) {
					ax0 = Math.min(ax0, x);
					ay0 = Math.min(ay0, y);
					ax1 = Math.max(ax1, x);
					ay1 = Math.max(ay1, y);
				}
		if (ax1 > ax0 && ax1 - ax0 < 40 && ay1 - ay0 < 30) {
			double x = ax0 * S, y = ay0 * S, w = (ax1 - ax0 + 1) * S, h = (ay1 - ay0 + 1) * S;
			Path2D a = new Path2D.Double();
			double my = y + h / 2, sh = h * 0.22;
			a.moveTo(x, my - sh);
			a.lineTo(x + w * 0.58, my - sh);
			a.lineTo(x + w * 0.58, y);
			a.lineTo(x + w, my);
			a.lineTo(x + w * 0.58, y + h);
			a.lineTo(x + w * 0.58, my + sh);
			a.lineTo(x, my + sh);
			a.closePath();
			g.setColor(c(0x000000, 60));
			g.fill(java.awt.geom.AffineTransform.getTranslateInstance(0, S * 0.5).createTransformedShape(a));
			g.setPaint(new GradientPaint((float) x, (float) y, c(mix(th.slot(), 0xFFFFFF, 0.25f)), (float) x, (float) (y + h), c(th.slot())));
			g.fill(a);
		}
		decoFront(g, th, px, py, pw, ph, r, seed, true);
		g.dispose();
		return out;
	}

	// ------------------------------------------------------------------ Hotbar
	public static BufferedImage hotbar(Theme th) {
		int w = 182 * S, h = 22 * S;
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = g(out);
		long seed = th.name().hashCode() + 11;
		panel(g, th, 0, 0, w, h, 4 * S, seed);
		var clip = g.getClip();
		g.clip(rr(S, S, w - 2 * S, h - 2 * S, 3 * S));
		decoBack(g, th, 0, 0, w, h, seed);
		g.setClip(clip);
		for (int i = 0; i < 9; i++) slot(g, th, (1 + 20 * i + 2.2) * S, 3.2 * S, 15.6 * S, 15.6 * S);
		decoFront(g, th, 0, 0, w, h, 4 * S, seed, false);
		g.dispose();
		return out;
	}

	public static BufferedImage selection(Theme th) {
		int w = 24 * S, h = 23 * S;
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = g(out);
		Shape ring = rr(S * 1.1, S * 1.1, w - S * 2.2, h - S * 2.2, S * 4);
		for (int k = 4; k >= 1; k--) {
			g.setStroke(new BasicStroke(S * k * 0.55f));
			g.setColor(c(th.accent(), 35));
			g.draw(ring);
		}
		g.setStroke(new BasicStroke(S * 1.5f));
		g.setPaint(new GradientPaint(0, 0, c(mix(th.accent(), 0xFFFFFF, 0.5f)), 0, h, c(th.accent())));
		g.draw(ring);
		g.setStroke(new BasicStroke(S * 0.4f));
		g.setColor(c(0xFFFFFF, 200));
		g.draw(rr(S * 1.9, S * 1.9, w - S * 3.8, h - S * 3.8, S * 3.4));
		if (th.deco().equals("snow") || th.deco().equals("xmas") || th.deco().equals("frost")) {
			Area snow = new Area(new Ellipse2D.Double(S * 3, -S * 0.6, S * 9, S * 3.4));
			snow.add(new Area(new Ellipse2D.Double(S * 9, -S * 0.2, S * 11, S * 3)));
			snow.intersect(new Area(new java.awt.Rectangle(0, 0, w, (int) (S * 2.8))));
			g.setColor(c(0xFFFFFF));
			g.fill(snow);
		}
		g.dispose();
		return out;
	}

	// ------------------------------------------------------------------ Herzen & Hunger
	private static Shape heartShape(double s) {
		GeneralPath p = new GeneralPath();
		p.moveTo(s * 0.5, s * 0.92);
		p.curveTo(s * 0.12, s * 0.66, -s * 0.02, s * 0.42, s * 0.08, s * 0.24);
		p.curveTo(s * 0.18, s * 0.04, s * 0.44, s * 0.04, s * 0.5, s * 0.26);
		p.curveTo(s * 0.56, s * 0.04, s * 0.82, s * 0.04, s * 0.92, s * 0.24);
		p.curveTo(s * 1.02, s * 0.42, s * 0.88, s * 0.66, s * 0.5, s * 0.92);
		p.closePath();
		return p;
	}

	public static BufferedImage heart(Theme th, boolean empty) {
		int s = 9 * S;
		BufferedImage out = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = g(out);
		Shape hs = heartShape(s);
		if (empty) {
			g.setColor(c(0x000000, 150));
			g.fill(hs);
			g.setStroke(new BasicStroke(S * 0.6f));
			g.setColor(c(0x1A1A1E, 230));
			g.draw(hs);
		} else {
			g.setColor(c(mix(th.heart(), 0x000000, 0.55f)));
			g.fill(hs);
			Shape in = java.awt.geom.AffineTransform.getTranslateInstance(s * 0.08, s * 0.07).createTransformedShape(
				java.awt.geom.AffineTransform.getScaleInstance(0.84, 0.84).createTransformedShape(hs));
			g.setPaint(new GradientPaint(0, 0, c(mix(th.heart(), 0xFFFFFF, 0.25f)), 0, s, c(mix(th.heart(), 0x000000, 0.2f))));
			g.fill(in);
			g.setColor(c(0xFFFFFF, 200));
			g.fill(new Ellipse2D.Double(s * 0.2, s * 0.2, s * 0.2, s * 0.15));
			if (th.deco().equals("snow") || th.deco().equals("xmas")) {
				Area cap = new Area(new Ellipse2D.Double(s * 0.06, s * 0.08, s * 0.4, s * 0.22));
				cap.add(new Area(new Ellipse2D.Double(s * 0.54, s * 0.08, s * 0.4, s * 0.22)));
				g.setColor(c(0xFFFFFF, 235));
				g.fill(cap);
			}
		}
		g.dispose();
		return out;
	}

	public static BufferedImage food(Theme th, boolean empty) {
		int s = 9 * S;
		BufferedImage out = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = g(out);
		var old = g.getTransform();
		g.rotate(Math.toRadians(-40), s / 2.0, s / 2.0);
		Shape meat = new Ellipse2D.Double(s * 0.16, s * 0.2, s * 0.56, s * 0.5);
		Shape bone = rr(s * 0.62, s * 0.4, s * 0.3, s * 0.1, s * 0.05);
		Area knob = new Area(new Ellipse2D.Double(s * 0.84, s * 0.32, s * 0.13, s * 0.13));
		knob.add(new Area(new Ellipse2D.Double(s * 0.84, s * 0.45, s * 0.13, s * 0.13)));
		if (empty) {
			g.setColor(c(0x000000, 140));
			g.fill(meat);
			g.fill(bone);
			g.fill(knob);
		} else {
			g.setColor(c(0xF4EEE0));
			g.fill(bone);
			g.fill(knob);
			g.setPaint(new GradientPaint(0, (float) (s * 0.2), c(0xD8843A), 0, (float) (s * 0.7), c(0x8A4A1A)));
			g.fill(meat);
			g.setColor(c(0xFFFFFF, 120));
			g.fill(new Ellipse2D.Double(s * 0.26, s * 0.27, s * 0.18, s * 0.11));
		}
		g.setTransform(old);
		g.dispose();
		return out;
	}
}
