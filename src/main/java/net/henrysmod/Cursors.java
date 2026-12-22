package net.henrysmod;

import net.henrysmod.gui.Crosshair;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryUtil;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Eigene Mauszeiger, alle hier gezeichnet (Feld 64 x 64). Sie laufen als echter Zeiger von Windows, also ohne Verzögerung. */
public final class Cursors {
	private interface Art {
		void draw(Graphics2D g, Color a);
	}

	/** Name, Standardfarbe, Spitze (hx, hy) im 64er-Feld. */
	private record Def(String name, int color, int hx, int hy, Art art) {}

	private static final Path2D ARROW = poly(5, 3, 5, 47, 15.5f, 37.5f, 23.5f, 55, 32, 51, 24.5f, 34.5f, 38.5f, 34.5f);
	private static final Path2D SMALL = poly(4, 3, 4, 33, 11.5f, 26.5f, 17, 38, 23, 35, 17.8f, 24, 27, 24);

	private static final Def[] DEFS = {
		new Def("Klassisch", 0xFFFFFF, 5, 3, (g, a) -> arrow(g, a, new Color(20, 20, 28), 3.4f)),
		new Def("Dunkel", 0x24242E, 5, 3, (g, a) -> arrow(g, a, Color.WHITE, 3.2f)),
		new Def("Neon", 0x39F3FF, 5, 3, (g, a) -> {
			for (int i = 5; i > 0; i--) line(g, ARROW, al(a, 34), 2 + i * 2.6f);
			g.setPaint(new Color(10, 12, 24, 215));
			g.fill(ARROW);
			line(g, ARROW, a, 3.4f);
			line(g, ARROW, al(Color.WHITE, 190), 1.2f);
		}),
		new Def("Glas", 0xBFE4FF, 5, 3, (g, a) -> {
			g.setPaint(new GradientPaint(5, 3, al(mix(a, Color.WHITE, .5f), 190), 34, 52, al(a, 80)));
			g.fill(ARROW);
			Shape o = g.getClip();
			g.clip(ARROW);
			g.setPaint(al(Color.WHITE, 120));
			g.fill(poly(5, 3, 5, 26, 24, 22));
			g.setClip(o);
			line(g, ARROW, al(new Color(20, 30, 50), 150), 3.6f);
			line(g, ARROW, al(Color.WHITE, 240), 1.8f);
		}),
		new Def("Verlauf", 0xFF7FBF, 5, 3, (g, a) -> arrow(g, new GradientPaint(5, 3, mix(a, Color.WHITE, .35f), 30, 52, shift(a, -.18f)), Color.WHITE, 3.2f)),
		new Def("Bunt", 0xFFFFFF, 5, 3, (g, a) -> arrow(g, new LinearGradientPaint(5, 3, 26, 56, new float[]{0, .2f, .4f, .6f, .8f, 1},
			new Color[]{c(0xFF4D5E), c(0xFFA53D), c(0xFFE94A), c(0x52E07A), c(0x4AA8FF), c(0xB46BFF)}), Color.WHITE, 3.2f)),
		new Def("Galaxie", 0x7A3DFF, 5, 3, (g, a) -> {
			arrow(g, new LinearGradientPaint(5, 3, 30, 54, new float[]{0, .5f, 1}, new Color[]{c(0x14103A), a, c(0x1B0F3D)}), mix(a, Color.WHITE, .6f), 3f);
			g.clip(ARROW);
			Random r = new Random(5);
			for (int i = 0; i < 26; i++) {
				float s = .7f + r.nextFloat() * 1.3f;
				oval(g, 5 + r.nextFloat() * 32, 6 + r.nextFloat() * 46, s, s, al(Color.WHITE, 140 + r.nextInt(115)));
			}
		}),
		new Def("Lava", 0xFF5A1F, 5, 3, (g, a) -> {
			arrow(g, new GradientPaint(5, 3, c(0xFFE066), 26, 50, a), c(0x3A0D08), 3.6f);
			g.clip(ARROW);
			for (float[] l : new float[][]{{4, 20, 14, 24, 11, 34}, {14, 24, 24, 21, 27, 30}, {16, 38, 24, 40, 29, 50}}) {
				Path2D p = open(l);
				line(g, p, al(c(0x5A1408), 220), 2.2f);
			}
		}),
		new Def("Eis", 0x7FD8FF, 5, 3, (g, a) -> {
			arrow(g, new GradientPaint(5, 3, Color.WHITE, 28, 50, a), c(0x2C6FA8), 3f);
			g.clip(ARROW);
			g.setPaint(al(Color.WHITE, 130));
			g.fill(poly(5, 3, 5, 42, 13, 20));
			g.setPaint(al(c(0x2C8FD0), 90));
			g.fill(poly(13, 20, 38, 33, 24, 33, 30, 54, 20, 40));
		}),
		new Def("Gold", 0xFFC93C, 5, 3, (g, a) -> {
			arrow(g, new LinearGradientPaint(5, 3, 32, 50, new float[]{0, .35f, .55f, 1}, new Color[]{c(0xFFF6C9), a, mix(a, Color.WHITE, .55f), mix(a, c(0x7A4A00), .55f)}), c(0x5C3700), 3f);
		}),
		new Def("Pixel", 0xFFFFFF, 4, 4, (g, a) -> pixel(g, a, "X", "XX", "XXX", "XXXX", "XXXXX", "XXXXXX", "XXXXXXX", "XXXXXXXX", "XXXXX", "XX.XX", "X..XX", "....XX", "....XX")),
		new Def("Rundlich", 0xFF9CCB, 7, 6, (g, a) -> {
			Path2D p = poly(10, 9, 14, 45, 25, 34, 42, 32);
			g.setStroke(new BasicStroke(17, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.setPaint(Color.WHITE);
			g.draw(p);
			g.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.setPaint(a);
			g.draw(p);
			g.fill(p);
			g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.setPaint(al(Color.WHITE, 170));
			g.draw(open(new float[]{11, 13, 13, 30}));
		}),
		new Def("Spitz", 0x6EE7C8, 4, 3, (g, a) -> {
			Path2D p = poly(4, 3, 14, 52, 24, 27, 50, 17);
			g.setPaint(new GradientPaint(4, 3, mix(a, Color.WHITE, .5f), 34, 40, a));
			g.fill(p);
			g.setPaint(al(Color.BLACK, 60));
			g.fill(poly(4, 3, 14, 52, 24, 27));
			line(g, p, c(0x12122A), 3);
		}),
		new Def("Flieger", 0xF2F6FF, 4, 5, (g, a) -> {
			g.setPaint(a);
			g.fill(poly(4, 5, 56, 24, 34, 34));
			g.setPaint(mix(a, c(0x5E77B5), .3f));
			g.fill(poly(4, 5, 34, 34, 25, 56));
			g.setPaint(mix(a, c(0x3A4F8A), .6f));
			g.fill(poly(4, 5, 34, 34, 28, 40, 25, 56));
			line(g, poly(4, 5, 56, 24, 34, 34, 25, 56), c(0x1E2A4A), 2.8f);
			line(g, open(new float[]{4, 5, 34, 34}), c(0x1E2A4A), 1.8f);
		}),
		new Def("Schwert", 0x5CE8E0, 3, 3, Cursors::sword),
		new Def("Hacke", 0x5CE8E0, 7, 7, Cursors::pick),
		new Def("Zauber", 0xFFE27A, 9, 9, (g, a) -> {
			line(g, open(new float[]{16, 16, 54, 54}), c(0x2A1630), 10);
			line(g, open(new float[]{16, 16, 54, 54}), c(0x7A4AA8), 5.5f);
			line(g, open(new float[]{46, 46, 54, 54}), c(0xE8D9FF), 5.5f);
			g.setPaint(al(a, 70));
			g.fill(new Ellipse2D.Float(-4, -4, 32, 32));
			fill(g, star(13, 13, 13, 5.6f, 5, -90), a, c(0x5A3A00), 2.4f);
			for (float[] s : new float[][]{{36, 9, 5}, {8, 38, 4}, {31, 22, 3}}) fill(g, star(s[0], s[1], s[2], s[2] * .3f, 4, 0), a, null, 0);
		}),
		new Def("Blatt", 0x7FDB6A, 3, 4, (g, a) -> {
			Path2D p = new Path2D.Float();
			p.moveTo(3, 4);
			p.curveTo(12, 12, 14, 12, 22, 14);
			p.curveTo(44, 18, 56, 36, 59, 60);
			p.curveTo(40, 58, 20, 50, 15, 26);
			p.curveTo(13, 18, 9, 12, 3, 4);
			fill(g, p, new GradientPaint(8, 8, a, 56, 56, mix(a, c(0x1F6B3A), .6f)), c(0x143A22), 2.8f);
			line(g, open(new float[]{3, 4, 50, 52}), c(0x2C6B3C), 2);
			for (int i = 0; i < 4; i++) line(g, open(new float[]{22 + i * 8, 23 + i * 8, 33 + i * 7, 22 + i * 9}), al(c(0x2C6B3C), 170), 1.4f);
		}),
		new Def("Hand", 0xFFFFFF, 20, 3, (g, a) -> {
			Area h = new Area(new RoundRectangle2D.Float(15, 3, 10, 40, 10, 10));
			h.add(new Area(new RoundRectangle2D.Float(24, 20, 10, 24, 10, 10)));
			h.add(new Area(new RoundRectangle2D.Float(33, 22, 10, 24, 10, 10)));
			h.add(new Area(new RoundRectangle2D.Float(42, 25, 9, 24, 9, 9)));
			h.add(new Area(new RoundRectangle2D.Float(15, 30, 36, 28, 18, 18)));
			h.add(new Area(AffineTransform.getRotateInstance(-.7, 14, 42).createTransformedShape(new RoundRectangle2D.Float(8, 28, 10, 24, 10, 10))));
			fill(g, h, new GradientPaint(16, 4, a, 40, 60, mix(a, c(0x8A93B8), .4f)), c(0x1A1A26), 3.2f);
			for (int i = 0; i < 3; i++) line(g, open(new float[]{24.5f + i * 9, 32 + i, 24.5f + i * 9, 41}), al(c(0x1A1A26), 170), 1.8f);
		}),
		new Def("Kristall", 0xE56BFF, 5, 3, (g, a) -> {
			Path2D p = poly(5, 3, 34, 12, 54, 54, 12, 34);
			g.setPaint(al(a, 60));
			line(g, p, al(a, 70), 10);
			g.setPaint(a);
			g.fill(p);
			g.setPaint(mix(a, Color.WHITE, .6f));
			g.fill(poly(5, 3, 34, 12, 26, 26));
			g.setPaint(mix(a, Color.BLACK, .3f));
			g.fill(poly(12, 34, 26, 26, 54, 54));
			line(g, p, c(0x2C0F40), 2.8f);
			line(g, open(new float[]{5, 3, 26, 26, 54, 54}), al(Color.WHITE, 170), 1.4f);
		}),
		new Def("Rakete", 0xFF5C6C, 5, 5, (g, a) -> {
			AffineTransform o = g.getTransform();
			g.translate(5, 5);
			g.rotate(-Math.PI / 4);
			fill(g, poly(-6, 54, 0, 76, 6, 54), new GradientPaint(0, 54, c(0xFFE45C), 0, 74, c(0xFF5A1F)), null, 0);
			fill(g, poly(-10, 34, -19, 54, -8, 50), a, c(0x22223A), 2.6f);
			fill(g, poly(10, 34, 19, 54, 8, 50), a, c(0x22223A), 2.6f);
			Path2D b = new Path2D.Float();
			b.moveTo(0, 0);
			b.curveTo(14, 14, 13, 36, 9, 53);
			b.lineTo(-9, 53);
			b.curveTo(-13, 36, -14, 14, 0, 0);
			fill(g, b, c(0xF4F6FF), c(0x22223A), 2.8f);
			Shape cl = g.getClip();
			g.clip(b);
			g.setPaint(a);
			g.fill(new Rectangle2D.Float(-20, -2, 40, 18));
			g.setClip(cl);
			line(g, b, c(0x22223A), 2.8f);
			fill(g, new Ellipse2D.Float(-5, 22, 10, 10), c(0x7FD0FF), c(0x22223A), 2.2f);
			g.setTransform(o);
		}),
		new Def("Herz", 0xFF4D7E, 4, 3, (g, a) -> {
			charm(g, a);
			fill(g, heart(43, 44, 1.15f), new GradientPaint(36, 32, mix(a, Color.WHITE, .3f), 44, 60, a), Color.WHITE, 2.8f);
			oval(g, 37, 39, 3.6f, 3, al(Color.WHITE, 200));
		}),
		new Def("Stern", 0xFFD34D, 4, 3, (g, a) -> {
			charm(g, a);
			fill(g, star(43, 44, 18, 8.2f, 5, -90), new GradientPaint(36, 30, mix(a, Color.WHITE, .5f), 46, 60, a), c(0x7A4E00), 2.6f);
		}),
		new Def("Blüte", 0xFFA6CF, 4, 3, (g, a) -> {
			charm(g, a);
			for (int i = 0; i < 5; i++) {
				double w = Math.toRadians(i * 72 - 90);
				Shape b = new Ellipse2D.Double(43 + Math.cos(w) * 9.5 - 7.5, 44 + Math.sin(w) * 9.5 - 7.5, 15, 15);
				fill(g, b, new GradientPaint(43, 30, mix(a, Color.WHITE, .55f), 43, 60, a), mix(a, c(0x7A1F4A), .5f), 1.8f);
			}
			oval(g, 43, 44, 4.5f, 4.5f, c(0xFFE58A));
		}),
		new Def("Pfote", 0xFF9CB8, 4, 3, (g, a) -> {
			charm(g, a);
			Area p = new Area(new Ellipse2D.Float(31, 40, 25, 20));
			for (float[] t : new float[][]{{27, 33, 10, 13}, {36, 26, 10, 13}, {47, 27, 10, 13}, {54, 35, 9, 12}}) p.add(new Area(new Ellipse2D.Float(t[0], t[1], t[2], t[3])));
			fill(g, p, Color.WHITE, c(0x4A3040), 2.4f);
			oval(g, 43.5f, 51, 8, 6, a);
			for (float[] t : new float[][]{{32, 39.5f}, {41, 32.5f}, {52, 33.5f}, {58.5f, 41}}) oval(g, t[0], t[1], 2.7f, 3.8f, a);
		}),
		new Def("Geist", 0xF3F0FF, 4, 3, (g, a) -> {
			charm(g, a);
			Path2D p = new Path2D.Float();
			p.moveTo(29, 60);
			p.lineTo(29, 42);
			p.curveTo(29, 22, 58, 22, 58, 42);
			p.lineTo(58, 60);
			p.lineTo(51, 54);
			p.lineTo(43.5, 60);
			p.lineTo(36, 54);
			p.closePath();
			fill(g, p, new GradientPaint(40, 28, a, 46, 62, mix(a, c(0x8A78D0), .4f)), c(0x35294F), 2.6f);
			oval(g, 38, 41, 3, 4.2f, c(0x2A2040));
			oval(g, 49, 41, 3, 4.2f, c(0x2A2040));
			oval(g, 43.5f, 49, 2.6f, 2.2f, c(0xFF8FB0));
		}),
		new Def("Kürbis", 0xFF9130, 4, 3, (g, a) -> {
			charm(g, a);
			fill(g, new RoundRectangle2D.Float(40, 25, 6, 11, 4, 4), c(0x4F9A3A), c(0x3A1C05), 2);
			fill(g, new Ellipse2D.Float(26, 32, 34, 28), a, c(0x3A1C05), 2.6f);
			for (float w : new float[]{20, 8}) line(g, new Ellipse2D.Float(43 - w / 2, 32, w, 28), al(c(0x7A3305), 130), 1.6f);
			g.setPaint(c(0x2A1003));
			g.fill(poly(33, 45, 37, 38, 41, 45));
			g.fill(poly(45, 45, 49, 38, 53, 45));
			g.fill(poly(33, 50, 53, 50, 48, 56, 45, 53, 41, 56, 38, 53));
		}),
		new Def("Flocke", 0x9BE2FF, 4, 3, (g, a) -> {
			charm(g, a);
			for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 6; i++) {
				double w = Math.toRadians(i * 60 - 90);
				float x = (float) Math.cos(w), y = (float) Math.sin(w);
				Color k = pass == 0 ? c(0x1F5C8C) : mix(a, Color.WHITE, .35f);
				float t = pass == 0 ? 6 : 2.6f;
				line(g, open(new float[]{43, 44, 43 + x * 17, 44 + y * 17}), k, t);
				for (int s = -1; s < 2; s += 2) {
					double v = w + s * .85;
					line(g, open(new float[]{43 + x * 9, 44 + y * 9, 43 + x * 9 + (float) Math.cos(v) * 7, 44 + y * 9 + (float) Math.sin(v) * 7}), k, t);
				}
			}
		}),
		new Def("Zucker", 0xF23B4B, 13, 8, (g, a) -> {
			Path2D p = new Path2D.Float();
			p.moveTo(54, 56);
			p.lineTo(20, 28);
			p.curveTo(4, 10, 32, 0, 42, 20);
			AffineTransform t = AffineTransform.getTranslateInstance(0, 0);
			Shape s = new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(t.createTransformedShape(p));
			fill(g, s, Color.WHITE, c(0x4A0F1A), 3);
			Shape o = g.getClip();
			g.clip(s);
			for (int i = -2; i < 9; i++) line(g, open(new float[]{i * 14, 40, i * 14 + 34, -14}), a, 5.5f);
			for (int i = 0; i < 6; i++) line(g, open(new float[]{18 + i * 9, 44 + i * 5, 36 + i * 9, 22 + i * 8}), a, 4.4f);
			g.setClip(o);
			line(g, s, c(0x4A0F1A), 2);
		}),
		new Def("Punkt", 0xFFFFFF, 32, 32, (g, a) -> fill(g, new Ellipse2D.Float(20, 20, 24, 24), a, c(0x14141E), 4)),
		new Def("Ring", 0x7FF0FF, 32, 32, (g, a) -> {
			line(g, new Ellipse2D.Float(12, 12, 40, 40), c(0x10131E), 9);
			line(g, new Ellipse2D.Float(12, 12, 40, 40), a, 4.6f);
			fill(g, new Ellipse2D.Float(28, 28, 8, 8), a, c(0x10131E), 2.4f);
		}),
		new Def("Ziel", 0xFF5566, 32, 32, (g, a) -> {
			for (int pass = 0; pass < 2; pass++) {
				Color k = pass == 0 ? c(0x10131E) : a;
				float t = pass == 0 ? 8 : 4;
				line(g, new Ellipse2D.Float(15, 15, 34, 34), k, t);
				for (float[] l : new float[][]{{32, 6, 32, 24}, {32, 40, 32, 58}, {6, 32, 24, 32}, {40, 32, 58, 32}}) line(g, open(l), k, t);
			}
			oval(g, 32, 32, 2.6f, 2.6f, a);
		}),
	};

	private Cursors() {
	}

	// ------------------------------------------------------------ Zeichenhilfen

	private static Color c(int rgb) {
		return new Color(rgb);
	}

	private static Color al(Color c, int a) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
	}

	private static Color mix(Color a, Color b, float t) {
		return new Color(Math.round(a.getRed() + (b.getRed() - a.getRed()) * t), Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t), Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
	}

	private static Color shift(Color a, float hue) {
		float[] h = Color.RGBtoHSB(a.getRed(), a.getGreen(), a.getBlue(), null);
		return Color.getHSBColor(h[0] + hue + 1, Math.min(1, h[1] + .15f), h[2]);
	}

	private static Path2D poly(float... p) {
		Path2D s = open(p);
		s.closePath();
		return s;
	}

	private static Path2D open(float[] p) {
		Path2D s = new Path2D.Float();
		s.moveTo(p[0], p[1]);
		for (int i = 2; i < p.length; i += 2) s.lineTo(p[i], p[i + 1]);
		return s;
	}

	private static Path2D star(float x, float y, float r, float in, int n, float deg) {
		float[] p = new float[n * 4];
		for (int i = 0; i < n * 2; i++) {
			double a = Math.toRadians(deg + i * 180.0 / n);
			p[i * 2] = x + (float) Math.cos(a) * (i % 2 == 0 ? r : in);
			p[i * 2 + 1] = y + (float) Math.sin(a) * (i % 2 == 0 ? r : in);
		}
		return poly(p);
	}

	private static Path2D heart(float x, float y, float z) {
		float[] p = new float[120];
		for (int i = 0; i < 60; i++) {
			double a = i * Math.PI / 30;
			p[i * 2] = x + z * (float) (14 * Math.pow(Math.sin(a), 3));
			p[i * 2 + 1] = y - z * (float) (11.5 * Math.cos(a) - 4.5 * Math.cos(2 * a) - 1.8 * Math.cos(3 * a) - .8 * Math.cos(4 * a));
		}
		return poly(p);
	}

	private static void line(Graphics2D g, Shape s, Color k, float w) {
		g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setPaint(k);
		g.draw(s);
	}

	private static void oval(Graphics2D g, float x, float y, float rx, float ry, Color k) {
		g.setPaint(k);
		g.fill(new Ellipse2D.Float(x - rx, y - ry, rx * 2, ry * 2));
	}

	private static void fill(Graphics2D g, Shape s, Paint p, Color edge, float w) {
		if (edge != null) line(g, s, edge, w * 2);
		g.setPaint(p);
		g.fill(s);
	}

	private static void arrow(Graphics2D g, Paint p, Color edge, float w) {
		line(g, ARROW, edge, w);
		g.setPaint(p);
		g.fill(ARROW);
		line(g, ARROW, edge, w * .62f);
	}

	/** Kleiner Pfeil oben links, daneben ist Platz für ein Motiv. */
	private static void charm(Graphics2D g, Color a) {
		line(g, SMALL, c(0x1A1A26), 5);
		g.setPaint(new GradientPaint(4, 3, Color.WHITE, 20, 36, mix(a, Color.WHITE, .55f)));
		g.fill(SMALL);
	}

	private static void grid(Graphics2D g, Map<Integer, Color> px, float u) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		g.setPaint(c(0x15151E));
		for (int k : px.keySet()) for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			int x = k % 100 + d[0], y = k / 100 + d[1];
			if (!px.containsKey(y * 100 + x)) g.fill(new Rectangle2D.Float(x * u, y * u, u, u));
		}
		px.forEach((k, v) -> {
			g.setPaint(v);
			g.fill(new Rectangle2D.Float(k % 100 * u, k / 100 * u, u, u));
		});
	}

	private static void pixel(Graphics2D g, Color a, String... rows) {
		Map<Integer, Color> m = new HashMap<>();
		for (int y = 0; y < rows.length; y++) for (int x = 0; x < rows[y].length(); x++)
			if (rows[y].charAt(x) == 'X') m.put((y + 1) * 100 + x + 1, x == 0 || y == x ? a : mix(a, c(0x7884A8), .28f));
		grid(g, m, 4);
	}

	private static void sword(Graphics2D g, Color a) {
		Map<Integer, Color> m = new HashMap<>();
		for (int i = 1; i < 10; i++) {
			m.put(i * 100 + i, mix(a, Color.WHITE, .65f));
			m.put(i * 100 + i + 1, a);
			m.put((i + 1) * 100 + i, mix(a, Color.BLACK, .28f));
		}
		m.put(1010, a);
		Color guard = mix(a, Color.BLACK, .45f), wood = c(0x8A5A2B);
		for (int i = -2; i < 3; i++) m.put((10 - i) * 100 + 10 + i, i == 0 ? mix(a, Color.WHITE, .3f) : guard);
		for (int i = 11; i < 14; i++) m.put(i * 100 + i, i % 2 == 0 ? mix(wood, Color.WHITE, .2f) : wood);
		m.put(1414, guard);
		grid(g, m, 4);
	}

	private static void pick(Graphics2D g, Color a) {
		Map<Integer, Color> m = new HashMap<>();
		for (int i = 4; i < 15; i++) {
			m.put(i * 100 + i, c(0xA87440));
			if (i > 4) m.put(i * 100 + i - 1, c(0x6E4520));
		}
		String[] head = {"...XXXXX.", "..XXXXXXX", ".XXXX..XX", "XXXX.....", "XXX......", "XX.......", "XXX......", ".XX......"};
		for (int y = 0; y < head.length; y++) for (int x = 0; x < head[y].length(); x++)
			if (head[y].charAt(x) == 'X') m.put((y + 1) * 100 + x + 1, x + y < 4 ? mix(a, Color.WHITE, .5f) : (x + y) % 3 == 0 ? mix(a, Color.BLACK, .25f) : a);
		grid(g, m, 4);
	}

	// ------------------------------------------------------------ Bild, Vorschau, Zeiger

	/** Ab hier (plus Form-Nummer) sind es die einfachen Zeiger mit den Formen aus dem Crosshair-Reiter. */
	public static final int SIMPLE = 100;

	private static boolean simple(int i) {
		return i > SIMPLE && i < SIMPLE + Crosshair.NAMES.length;
	}

	public static boolean valid(int i) {
		return i > 0 && i <= DEFS.length || simple(i);
	}

	public static int count() {
		return DEFS.length;
	}

	/** Name; 0 = normaler Zeiger. */
	public static String name(int i) {
		return !valid(i) ? "Normal" : simple(i) ? Crosshair.NAMES[i - SIMPLE] : DEFS[i - 1].name();
	}

	/** Zeiger i (ab 1) in px Bildpunkten, color 0 = Originalfarbe. */
	public static BufferedImage image(int i, int px, int color) {
		BufferedImage im = new BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = im.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.scale(px / 66.0, px / 66.0);
		if (simple(i)) {
			g.translate(33, 33);
			Crosshair.paint(g, i - SIMPLE, c(color == 0 ? 0xFFFFFF : color & 0xFFFFFF));
		} else {
			Def d = DEFS[i - 1];
			d.art().draw(g, c(color == 0 ? d.color() : color & 0xFFFFFF));
		}
		g.dispose();
		// weicher Schatten dahinter, damit der Zeiger auf jedem Hintergrund zu sehen ist
		BufferedImage out = new BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB), sh = new BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB);
		Graphics2D s = sh.createGraphics();
		s.drawImage(im, 0, 0, null);
		s.setComposite(AlphaComposite.SrcIn);
		s.setPaint(Color.BLACK);
		s.fillRect(0, 0, px, px);
		s.dispose();
		Graphics2D o = out.createGraphics();
		o.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		o.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.12f));
		for (int k = 1; k < 4; k++) o.drawImage(sh, AffineTransform.getTranslateInstance(px * .011 * k, px * .015 * k), null);
		o.setComposite(AlphaComposite.SrcOver);
		o.drawImage(im, 0, 0, null);
		o.dispose();
		return out;
	}

	private static final Map<Integer, Integer> SHOWN = new HashMap<>();

	/** Vorschaubild fürs Menü. */
	public static Identifier texture(int i, int color) {
		Identifier id = Identifier.of("henrysmod", "cursor/" + i);
		Integer have = SHOWN.get(i);
		if (have == null || have != color) {
			BufferedImage b = image(Math.max(1, i), 128, color);
			NativeImage n = new NativeImage(128, 128, false);
			for (int y = 0; y < 128; y++) for (int x = 0; x < 128; x++) n.setColorArgb(x, y, b.getRGB(x, y));
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> id.toString(), n));
			SHOWN.put(i, color);
		}
		return id;
	}

	private static long handle;
	private static String state = "";

	/** Mauszeiger der Mod, 0 = Minecraft soll seinen eigenen setzen. */
	public static long handle() {
		return handle;
	}

	/** Zeiger neu erzeugen, wenn sich die Auswahl geändert hat. */
	public static void tick(MinecraftClient mc) {
		Config c = Config.get();
		boolean on = Config.on("crosshair") && valid(c.curStyle);
		int px = Math.max(16, Math.min(128, c.curSize));
		String want = on ? c.curStyle + ":" + px + ":" + c.curColor : "";
		if (want.equals(state)) return;
		state = want;
		long old = handle;
		handle = on ? create(c.curStyle, px, c.curColor) : 0;
		GLFW.glfwSetCursor(mc.getWindow().getHandle(), handle);
		if (old != 0) GLFW.glfwDestroyCursor(old);
	}

	private static long create(int i, int px, int color) {
		BufferedImage b = image(i, px, color);
		ByteBuffer buf = MemoryUtil.memAlloc(px * px * 4);
		try (GLFWImage im = GLFWImage.malloc()) {
			for (int y = 0; y < px; y++) for (int x = 0; x < px; x++) {
				int p = b.getRGB(x, y);
				buf.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
			}
			buf.flip();
			im.set(px, px, buf);
			int hx = simple(i) ? 33 : DEFS[i - 1].hx(), hy = simple(i) ? 33 : DEFS[i - 1].hy();
			return GLFW.glfwCreateCursor(im, hx * px / 66, hy * px / 66);
		} finally {
			MemoryUtil.memFree(buf);
		}
	}
}
