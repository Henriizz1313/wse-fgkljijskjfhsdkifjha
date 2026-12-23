package net.henrysmod;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/** Alle Motive der Schild-Designs, komplett gezeichnet. Die Vorderseite ist 120 breit und 220 hoch; t läuft bei bewegten Motiven von 0 bis 1 im Kreis. */
final class ShieldArt {
	static final int W = 120, H = 220;
	static final float CX = 60, CY = 104;
	private static final double TAU = Math.PI * 2;

	interface Painter {
		void paint(Graphics2D g, float t);
	}

	interface Pixel {
		int at(float x, float y);
	}

	/** cat = Nummer in Shields.CATS, rim = Farbe des Randes, move = bewegt. */
	record Design(String id, String name, int cat, int rim, boolean move, Painter art) {}

	static final Design[] ALL = {
		// ---- Elemente
		new Design("fire", "Feuer", 0, 0xFFB12A, true, ShieldArt::fire),
		new Design("lava", "Lava", 0, 0x5A2A20, true, (g, t) -> img(g, (x, y) -> {
			float n = fbm(x * .035f + 9, y * .035f, t, .5f), v = Math.abs(n - .5f) * 2, k = (float) Math.pow(1 - Math.min(1, v * 2.4f), 2.2);
			return mix(mix(0x1A0D0C, 0x3A1C18, noise(x * .16f, y * .16f)), k > .6f ? mix(0xFF7A12, 0xFFF0A0, (k - .6f) * 2.5f) : mix(0x7A1408, 0xFF7A12, k / .6f), Math.min(1, k * 2.2f));
		})),
		new Design("ice", "Eis", 0, 0xBFEFFF, false, (g, t) -> {
			img(g, (x, y) -> mix(mix(0x2C7FD0, 0xBDEBFF, noise(x * .03f, y * .05f)), 0xF4FDFF, facet(x, y, 34) * .75f));
			snow(g, CX, CY, 44, 5.5f, new Color(0x2C6FB8), 0);
			snow(g, CX, CY, 44, 3f, Color.WHITE, 0);
			rays(g, 24, 28, 0x40FFFFFF);
		}),
		new Design("bolt", "Blitz", 0, 0xFFD93B, true, (g, t) -> {
			float f = (float) Math.max(0, Math.sin(t * TAU)) * .5f + (Math.abs(t - .55f) < .04f ? .5f : 0);
			img(g, (x, y) -> mix(mix(0x100E2C, 0x3C3476, fbm(x * .02f, y * .03f, t, .25f)), 0x9AA8FF, f * .35f * noise(x * .02f + 4, y * .02f)));
			glow(g, CX, CY, 78, al(0xFFE24A, 70 + Math.round(90 * f)));
			emblem(g, poly(72, 26, 28, 112, 56, 112, 44, 184, 94, 88, 65, 88, 86, 26), grad(26, 184, 0xFFFBD0, 0xFFB400), c(0x4A2600));
		}),
		new Design("ocean", "Ozean", 0, 0x2AD0D8, true, (g, t) -> {
			sky(g, 0x0B2A5C, 0x1B7FA8, 0x8FE6E0);
			glow(g, 60, 52, 60, al(0xE8FFF6, 120));
			oval(g, 60, 52, 17, 17, c(0xFDFFE8));
			for (int i = 0; i < 6; i++) wave(g, 92 + i * 23, 9 + i, i % 2 == 0 ? t : -t, i * .31f, mix(0x4FE0DA, 0x07275A, i / 5.5f), i < 4);
		}),
		new Design("galaxy", "Galaxie", 0, 0x8A5CFF, true, (g, t) -> {
			img(g, (x, y) -> {
				float dx = x - CX, dy = (y - CY) * .8f, r = (float) Math.hypot(dx, dy), a = (float) Math.atan2(dy, dx);
				float arm = (float) (.5 + .5 * Math.cos(2 * a - r * .11 + t * TAU)), k = arm * (float) Math.exp(-r / 46) * (.55f + .8f * noise(x * .07f, y * .07f));
				int col = mix(mix(0x0A0620, 0x2A1258, fbm(x * .018f, y * .018f, 0, 0)), r < 26 ? 0xFFE9C8 : arm > .5f ? 0xFF6FD8 : 0x4FA8FF, Math.min(1, k * 1.5f));
				return mix(col, 0xFFF6E4, (float) Math.exp(-r * r / 90));
			});
			stars(g, 70, t, 5);
		}),
		new Design("aurora", "Polarlicht", 0, 0x4FFFC0, true, (g, t) -> {
			img(g, (x, y) -> {
				int col = mix(0x050B24, 0x12305A, y / H);
				for (int i = 0; i < 3; i++) {
					float m = 58 + i * 26 + 16 * (float) Math.sin(x * .05 + i * 1.7 + t * TAU) + 8 * (float) Math.sin(x * .11 - t * TAU + i), d = m - y;
					float k = d > 0 ? (float) Math.exp(-d / 34) : (float) Math.exp(d / 5);
					col = mix(col, i == 0 ? 0xB45CFF : i == 1 ? 0x3DFFB0 : 0x35C8FF, k * (.62f + .3f * noise(x * .2f, i * 9 + 3)));
				}
				return col;
			});
			stars(g, 34, t, 8);
			hills(g, 0x0A1A34, 0x040912);
		}),
		new Design("storm", "Sturm", 0, 0x9FB4C8, true, (g, t) -> {
			img(g, (x, y) -> {
				float dx = x - CX, dy = (y - CY) * .72f, r = (float) Math.hypot(dx, dy), a = (float) Math.atan2(dy, dx);
				float n = (float) (.5 + .5 * Math.sin(3 * a + r * .13 + t * TAU)) * .65f + noise(x * .08f, y * .08f) * .35f;
				return mix(mix(0x18222E, 0xC6D6E4, n * Math.min(1, r / 18)), 0x0A0F16, (float) Math.exp(-r * r / 260));
			});
		}),
		new Design("sunset", "Sonnenuntergang", 0, 0xFF9A5A, false, (g, t) -> {
			sky(g, 0x3A1C71, 0xD7537A, 0xFFB56B);
			for (int i = 0; i < 14; i++) if (i % 2 == 0) ray(g, 60, 128, i * 180f / 13 + 180, 7, 150, 0x24FFF0B0);
			oval(g, 60, 128, 34, 34, grad(94, 162, 0xFFF6B0, 0xFF7A3C));
			g.setPaint(grad(128, 220, 0x7A2A66, 0x1C0F38));
			g.fill(new Rectangle2D.Float(0, 128, W, 92));
			for (int i = 0; i < 9; i++) line(g, open(60 - 30 + i * 2.2f, 134 + i * 8, 60 + 30 - i * 2.2f, 134 + i * 8), al(0xFFD08A, 190 - i * 18), 2.6f);
			for (float[] b : new float[][]{{26, 56, 8}, {44, 44, 6}, {92, 62, 7}}) line(g, curve(b[0] - b[2], b[1] - 3, b[0] - 2, b[1] - 5, b[0], b[1], b[0] + 2, b[1] - 5, b[0] + b[2], b[1] - 3), c(0x2A1040), 1.8f);
		}),
		new Design("blackhole", "Schwarzes Loch", 0, 0xFFA04A, true, (g, t) -> {
			img(g, (x, y) -> {
				float dx = x - CX, dy = y - CY, r = (float) Math.hypot(dx, dy * 2.6), r2 = (float) Math.hypot(dx, dy), a = (float) Math.atan2(dy * 2.6, dx);
				float ring = (float) Math.exp(-Math.pow((r - 44) / 13, 2)) * (.65f + .5f * (float) Math.sin(a * 3 + r * .2 - t * TAU));
				float halo = (float) Math.exp(-Math.pow((r2 - 27) / 4, 2));
				int col = mix(0x05040C, 0x1A1030, noise(x * .03f, y * .03f));
				if (r2 < 25 && !(dy > 0 && ring > .25f)) return 0x000000;
				return mix(mix(col, 0xFF8A2A, Math.min(1, ring)), 0xFFF3D8, Math.min(1, halo * .9f + Math.max(0, ring - .75f) * 2));
			});
			stars(g, 40, t, 21);
		}),
		// ---- Symbole
		new Design("skull", "Totenkopf", 1, 0x9A9AA8, false, (g, t) -> {
			img(g, (x, y) -> mix(0x0E0E14, 0x34343F, fbm(x * .03f, y * .03f, 0, 0)));
			glow(g, CX, 96, 70, al(0xC02030, 110));
			for (int s = -1; s <= 1; s += 2) bone(g, CX - 40 * s, 168, CX + 40 * s, 128, c(0xD8D2C0));
			Area a = new Area(new Ellipse2D.Float(22, 46, 76, 72));
			a.add(new Area(round(36, 96, 48, 44, 12)));
			emblem(g, a, grad(46, 140, 0xFFFDF2, 0xB4AA94), c(0x16120E));
			oval(g, 43, 88, 11.5f, 13, c(0x14060A));
			oval(g, 77, 88, 11.5f, 13, c(0x14060A));
			glow(g, 43, 90, 9, al(0xFF2A3A, 230));
			glow(g, 77, 90, 9, al(0xFF2A3A, 230));
			fill(g, poly(60, 100, 53, 113, 67, 113), c(0x14060A));
			for (int i = 0; i < 4; i++) line(g, open(45 + i * 10, 122, 45 + i * 10, 138), c(0x2A2018), 2.4f);
		}),
		new Design("dragoneye", "Drachenauge", 1, 0x3C6A2A, true, (g, t) -> {
			scales(g, 0x1E4A22, 0x52A040, 0x0C2410, 15);
			float open = t > .82f && t < .94f ? Math.abs(t - .88f) / .06f : 1;
			Path2D lid = lens(CX, CY, 50, 34 * Math.max(.06f, open));
			glow(g, CX, CY, 76, al(0xFFB020, 90));
			g.setPaint(c(0x081206));
			g.fill(scaled(lid, 1.12f, 1.22f));
			Shape old = g.getClip();
			g.clip(lid);
			g.setPaint(radial(CX, CY, 48, 0xFFF36A, 0xFF9A18, 0x9A2406));
			g.fill(new Rectangle2D.Float(0, 0, W, H));
			Random r = new Random(4);
			for (int i = 0; i < 60; i++) {
				double a = r.nextDouble() * TAU, z = 26 + r.nextDouble() * 24;
				line(g, open(CX + (float) Math.cos(a) * 12, CY + (float) Math.sin(a) * 12, CX + (float) (Math.cos(a) * z), CY + (float) (Math.sin(a) * z)), al(r.nextBoolean() ? 0xFFF8B0 : 0xB03A08, 90), 1.1f);
			}
			float look = 7 * (float) Math.sin(t * TAU);
			g.setPaint(c(0x080404));
			g.fill(lens2(CX + look, CY, 6.5f, 33));
			oval(g, CX + look - 12, CY - 13, 5, 6, al(0xFFFFFF, 220));
			g.setClip(old);
		}),
		new Design("crown", "Krone", 1, 0xFFD24A, false, (g, t) -> {
			damask(g, 0x5C0E2A, 0x7E1A3E);
			glow(g, CX, CY, 74, al(0xFFC83D, 100));
			emblem(g, poly(20, 74, 40, 100, 60, 58, 80, 100, 100, 74, 92, 140, 28, 140), grad(58, 140, 0xFFF4B0, 0xE08A10), c(0x4A2400));
			emblem(g, round(27, 134, 66, 13, 5), grad(134, 147, 0xFFE88A, 0xB86A08), c(0x4A2400));
			for (float[] p : new float[][]{{20, 72, 5}, {60, 55, 6}, {100, 72, 5}}) gem(g, p[0], p[1], p[2], 0xFF3A5C);
			gem(g, 60, 116, 8, 0x3DA8FF);
			gem(g, 40, 122, 5, 0x3DE08A);
			gem(g, 80, 122, 5, 0x3DE08A);
		}),
		new Design("swords", "Gekreuzte Schwerter", 1, 0xC8D0DC, false, (g, t) -> {
			quarter(g, 0x7A1420, 0x2A2C38);
			for (int s = -1; s <= 1; s += 2) sword(g, CX, CY, 38 * s);
		}),
		new Design("heart", "Herz", 1, 0xFF7AB8, true, (g, t) -> {
			img(g, (x, y) -> mix(mix(0x4A0A34, 0xC02A78, y / H), 0xFF9AD0, .25f * noise(x * .05f, y * .05f)));
			float k = 1 + .07f * (float) Math.max(0, Math.sin(t * TAU)) + .05f * (float) Math.max(0, Math.sin(t * TAU + 1.6));
			glow(g, CX, CY, 72 * k, al(0xFF8AC8, 150));
			emblem(g, heart(CX, CY, 2.7f * k), grad(60, 150, 0xFF9AB0, 0xE0123C), c(0x4A0418));
			oval(g, CX - 18 * k, CY - 17 * k, 7, 5, al(0xFFFFFF, 190));
		}),
		new Design("star", "Stern", 1, 0xFFE27A, false, (g, t) -> {
			img(g, (x, y) -> mix(0x0E1E5A, 0x2A54C8, 1 - (float) Math.hypot(x - CX, y - CY) / 130));
			for (int i = 0; i < 16; i++) ray(g, CX, CY, i * 22.5f, i % 2 == 0 ? 5 : 2.4f, 160, 0x2CFFFFFF);
			emblem(g, star(CX, CY, 48, 20, 5, -90), grad(56, 150, 0xFFF8C0, 0xFFAA18), c(0x5A2E00));
			g.setPaint(al(0xFFFFFF, 90));
			for (int i = 0; i < 5; i++) {
				double a = Math.toRadians(-90 + i * 72), b = Math.toRadians(-54 + i * 72);
				g.fill(poly(CX, CY, CX + (float) Math.cos(a) * 48, CY + (float) Math.sin(a) * 48, CX + (float) Math.cos(b) * 20, CY + (float) Math.sin(b) * 20));
			}
		}),
		new Design("logo", "Henriizz-H", 1, 0x9B5CFF, true, (g, t) -> {
			img(g, (x, y) -> mix(0x120A2A, 0x3A1C78, fbm(x * .02f, y * .02f, t, .3f)));
			for (int i = 0; i < 3; i++) {
				float k = (t + i / 3f) % 1;
				line(g, new Ellipse2D.Float(CX - 20 - 50 * k, CY - 20 - 50 * k, 40 + 100 * k, 40 + 100 * k), al(0xB48AFF, Math.round(150 * (1 - k))), 2.5f);
			}
			glow(g, CX, CY, 64, al(0x9B5CFF, 170));
			emblem(g, poly(28, 62, 46, 62, 46, 95, 74, 95, 74, 62, 92, 62, 92, 146, 74, 146, 74, 113, 46, 113, 46, 146, 28, 146), new LinearGradientPaint(20, 60, 100, 150, new float[]{0, .5f, 1}, new Color[]{c(0xFFFFFF), c(0xD0A8FF), c(0x6FE0FF)}), c(0x1A0838));
		}),
		new Design("eye", "Allsehendes Auge", 1, 0xE8B84A, false, (g, t) -> {
			img(g, (x, y) -> mix(0x0C2A2A, 0x14585A, noise(x * .04f, y * .04f)));
			for (int i = 0; i < 24; i++) ray(g, CX, 108, i * 15, 2.2f, 150, 0x40FFD36A);
			emblem(g, poly(60, 44, 108, 142, 12, 142), grad(44, 142, 0xFFE9A0, 0xB87A1C), c(0x2A1800));
			g.setPaint(c(0x103A3C));
			g.fill(poly(60, 60, 97, 135, 23, 135));
			Path2D e = lens(60, 111, 25, 14);
			fill(g, e, c(0xFFFBEA));
			line(g, e, c(0x2A1800), 2.5f);
			oval(g, 60, 111, 10, 10, radial(60, 111, 10, 0x7AF0E0, 0x1C9A9A, 0x0A3A44));
			oval(g, 60, 111, 4.4f, 4.4f, c(0x04080A));
			oval(g, 57, 108, 2, 2, Color.WHITE);
		}),
		new Design("anchor", "Anker", 1, 0xE8D8A8, false, (g, t) -> {
			stripesV(g, 0x123A6A, 0x1A4C88, 8);
			for (int i = 0; i < 3; i++) wave(g, 176 + i * 15, 5, 0, i * .4f, mix(0x4AA8E0, 0x0A2A58, i / 2.4f), true);
			Area a = new Area(ring(CX, 58, 13, 6));
			a.add(new Area(new Rectangle2D.Float(55, 68, 10, 80)));
			a.add(new Area(round(36, 80, 48, 9, 4)));
			Area hook = new Area(ring(CX, 112, 42, 31));
			hook.subtract(new Area(new Rectangle2D.Float(0, 60, W, 56)));
			a.add(hook);
			a.add(new Area(poly(10, 120, 32, 112, 28, 134)));
			a.add(new Area(poly(110, 120, 88, 112, 92, 134)));
			emblem(g, a, grad(46, 154, 0xFFFFFF, 0xB8B09A), c(0x0A1A30));
		}),
		new Design("yinyang", "Yin und Yang", 1, 0xD8D8E0, true, (g, t) -> {
			img(g, (x, y) -> mix(0x7A1C1C, 0xB83A2A, noise(x * .03f, y * .05f)));
			AffineTransform o = g.getTransform();
			glow(g, CX, CY, 70, al(0xFFE8C0, 90));
			g.rotate(t * TAU, CX, CY);
			oval(g, CX, CY, 47, 47, c(0x101014));
			Area w = new Area(new Ellipse2D.Float(CX - 44, CY - 44, 88, 88));
			w.intersect(new Area(new Rectangle2D.Float(CX, 0, 60, H)));
			w.add(new Area(new Ellipse2D.Float(CX - 22, CY - 44, 44, 44)));
			w.subtract(new Area(new Ellipse2D.Float(CX - 22, CY, 44, 44)));
			fill(g, w, c(0xFAFAFF));
			oval(g, CX, CY - 22, 7, 7, c(0x101014));
			oval(g, CX, CY + 22, 7, 7, c(0xFAFAFF));
			g.setTransform(o);
		}),
		new Design("wings", "Engelsflügel", 1, 0xFFF0C8, false, (g, t) -> {
			sky(g, 0x6AB4F0, 0xBFE4FF, 0xFFF4DC);
			glow(g, CX, 96, 80, al(0xFFFFFF, 170));
			for (int s = -1; s <= 1; s += 2) for (int i = 6; i >= 0; i--) {
				float a = (float) Math.toRadians(-68 + i * 21), l = 50 - i * 3.4f, bx = CX + s * 8, by = 96 + i * 4;
				float ex = bx + s * (float) Math.cos(a) * l, ey = by + (float) Math.sin(a) * l;
				Path2D f = new Path2D.Float();
				f.moveTo(bx, by - 4);
				f.quadTo((bx + ex) / 2 + s * 2, (by + ey) / 2 - 13, ex, ey);
				f.quadTo((bx + ex) / 2, (by + ey) / 2 + 9, bx, by + 6);
				fill(g, f, grad(50, 160, 0xFFFFFF, 0xC4D8F0));
				line(g, f, al(0x6A8CB8, 170), 1.3f);
			}
			line(g, new Ellipse2D.Float(CX - 17, 40, 34, 11), c(0xFFC93A), 4);
			gem(g, CX, 100, 9, 0xFFC93A);
		}),
		new Design("moon", "Mond", 1, 0xC8D4FF, true, (g, t) -> {
			sky(g, 0x070A24, 0x1C2458, 0x46407E);
			stars(g, 60, t, 3);
			glow(g, CX, 92, 72, al(0xDCE4FF, 120));
			Area m = new Area(new Ellipse2D.Float(24, 54, 76, 76));
			m.subtract(new Area(new Ellipse2D.Float(46, 46, 70, 70)));
			emblem(g, m, grad(50, 130, 0xFFFFFF, 0xB8C0EC), c(0x0A0E2A));
			for (int i = 0; i < 3; i++) cloud(g, 14 + i * 40, 178 + i % 2 * 14, 26, al(0x9AA0D8, 120));
		}),
		new Design("shuriken", "Shuriken", 1, 0x8A8A98, true, (g, t) -> {
			img(g, (x, y) -> mix(0x14141C, 0x5A1018, (float) Math.exp(-Math.hypot(x - CX, y - CY) / 60)));
			for (int i = 0; i < 9; i++) ray(g, CX, CY, i * 40 + 10, 1.5f, 150, 0x22FF5A5A);
			AffineTransform o = g.getTransform();
			g.rotate(t * TAU / 4, CX, CY);
			Area a = new Area(star(CX, CY, 50, 15, 4, -90));
			a.subtract(new Area(new Ellipse2D.Float(CX - 7, CY - 7, 14, 14)));
			emblem(g, a, new LinearGradientPaint(20, 60, 100, 150, new float[]{0, .5f, 1}, new Color[]{c(0xFFFFFF), c(0x8A90A0), c(0x30343E)}), c(0x08080C));
			g.setTransform(o);
		}),
		// ---- Natur
		new Design("sakura", "Kirschblüten", 2, 0xFFB7D9, true, (g, t) -> {
			sky(g, 0x8FD0F4, 0xFBD9EC, 0xFFEFF6);
			line(g, curve(-6, 60, 30, 40, 60, 62, 86, 78, 126, 52), c(0x4A2A26), 7);
			line(g, curve(52, 60, 66, 96, 78, 104, 84, 108, 96, 128), c(0x4A2A26), 4.5f);
			Random r = new Random(11);
			for (int i = 0; i < 26; i++) flower(g, 4 + r.nextInt(112), 28 + r.nextInt(80) * (i % 3 == 0 ? .9f : .6f), 8 + r.nextInt(6), r.nextInt(72), i % 2 == 0 ? 0xFFC2DE : 0xFF9CC6, 0xE8447A);
			for (int i = 0; i < 12; i++) {
				float k = (t + i * .137f) % 1, x = (i * 37 % 120) + 12 * (float) Math.sin(k * TAU + i), y = 100 + k * 130;
				petal(g, x, y, 5, k * 360 + i * 40, al(0xFF9CC6, 230));
			}
		}),
		new Design("rose", "Rose", 2, 0x7A1430, false, (g, t) -> {
			img(g, (x, y) -> mix(0x0C1A12, 0x1E4028, fbm(x * .04f, y * .04f, 0, 0)));
			line(g, curve(60, 120, 56, 150, 62, 180, 62, 196, 58, 218), c(0x2E7A34), 5);
			for (float[] l : new float[][]{{60, 160, 1, 24}, {60, 178, -1, 26}, {60, 146, -1, 18}}) {
				Path2D p = new Path2D.Float();
				p.moveTo(l[0], l[1]);
				p.quadTo(l[0] + l[2] * l[3] * .5f, l[1] - 18, l[0] + l[2] * l[3] * 1.4f, l[1] - 8);
				p.quadTo(l[0] + l[2] * l[3] * .7f, l[1] + 10, l[0], l[1]);
				emblem(g, p, grad(l[1] - 16, l[1] + 8, 0x6CC45A, 0x1E5A2A), c(0x0A1E0E));
			}
			glow(g, CX, 86, 66, al(0xFF3A5A, 90));
			for (int ring = 0; ring < 5; ring++) {
				int n = 7 - ring;
				float rad = 30 - ring * 7.4f, z = 21 - ring * 2.8f;
				for (int i = 0; i < n; i++) {
					double a = TAU * i / n + ring * .5;
					float x = CX + (float) Math.cos(a) * rad, y = 86 + (float) Math.sin(a) * rad * .95f;
					oval(g, x, y + 1.6f, z, z, al(0x3A0410, 200));
					oval(g, x, y, z - .8f, z - .8f, radial(x - z * .3f, y - z * .4f, z * 1.5f, mix(0xFF5A72, 0xFF8AA0, ring / 5f), mix(0xD0142E, 0xE8284A, ring / 5f), 0x7A0418));
				}
			}
			line(g, curve(54, 86, 56, 78, 64, 80, 68, 86, 60, 90), c(0x6A0418), 2.2f);
		}),
		new Design("forest", "Nachtwald", 2, 0x3E7A4A, true, (g, t) -> {
			sky(g, 0x0A1830, 0x1E4A5C, 0x5AA08A);
			stars(g, 30, t, 6);
			oval(g, 84, 46, 14, 14, c(0xFFF8DA));
			glow(g, 84, 46, 44, al(0xFFF8DA, 80));
			for (int row = 0; row < 3; row++) for (int i = 0; i < 7; i++) tree(g, i * 21 - 4 + row * 9, 140 + row * 36 + i * 17 % 13, 34 + row * 10 + i * 7 % 9, mix(0x2A6A5C, 0x06181A, row / 2f));
			for (int i = 0; i < 11; i++) glow(g, (i * 47 % 110) + 5 + 5 * (float) Math.sin(t * TAU + i), 130 + i * 31 % 80 + 4 * (float) Math.cos(t * TAU + i * 2), 6, al(0xF4FF8A, 120 + (int) (110 * Math.sin(t * TAU + i * 1.7))));
		}),
		new Design("mountain", "Berge", 2, 0xB8C8DC, false, (g, t) -> {
			sky(g, 0x4A7AC8, 0xF0A8B0, 0xFFE0B0);
			oval(g, 34, 62, 13, 13, c(0xFFF6D0));
			for (float[] m : new float[][]{{84, 62, 66, 0x8A94C0, 0x5A6498}, {30, 92, 60, 0x5E6CA0, 0x38447A}, {80, 118, 74, 0x3E4C7E, 0x1C2650}}) {
				fill(g, poly(m[0], m[1], m[0] + m[2], 222, m[0] - m[2], 222), c((int) m[3]));
				fill(g, poly(m[0], m[1], m[0] + m[2], 222, m[0] + 6, 222, m[0] - 5, m[1] + 40), c((int) m[4]));
				fill(g, poly(m[0], m[1], m[0] + 15, m[1] + 34, m[0] + 6, m[1] + 27, m[0], m[1] + 36, m[0] - 7, m[1] + 26, m[0] - 15, m[1] + 34), c(0xFFFFFF));
			}
			for (int i = 0; i < 6; i++) tree(g, i * 24 + 2, 216, 28 + i * 5 % 9, 0x10243A);
		}),
		new Design("clover", "Kleeblatt", 2, 0x4ACB5A, false, (g, t) -> {
			img(g, (x, y) -> mix(0x0E4A24, 0x2A8A44, noise(x * .05f, y * .05f)));
			line(g, curve(60, 108, 62, 140, 66, 156, 72, 170, 82, 178), c(0x0A3A18), 9);
			line(g, curve(60, 108, 62, 140, 66, 156, 72, 170, 82, 178), c(0x7AE06A), 5);
			AffineTransform o = g.getTransform();
			for (int i = 0; i < 4; i++) {
				g.rotate(Math.PI / 2 * i + Math.PI / 4, CX, CY);
				emblem(g, heart(CX, CY - 25, 1.55f), radial(CX, CY - 25, 32, 0xC8FF9A, 0x5AD84A, 0x1E8A34), c(0x06280E));
				line(g, open(CX, CY - 4, CX, CY - 24), al(0x1E7A2C, 150), 1.6f);
				g.setTransform(o);
			}
		}),
		new Design("sun", "Sonnenblume", 2, 0xFFC02A, false, (g, t) -> {
			sky(g, 0x2A7AD0, 0x7AC0F0, 0xD8F0FF);
			line(g, curve(60, 120, 58, 150, 62, 180, 60, 200, 60, 222), c(0x2E7A2A), 7);
			for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 16; i++) {
				AffineTransform o = g.getTransform();
				g.rotate(TAU * (i + ring * .5) / 16, CX, 96);
				Path2D p = lens2(CX, 60 + ring * 5, 8, 21);
				fill(g, p, grad(40, 82, 0xFFF08A, ring == 0 ? 0xF08A10 : 0xFFB81E));
				line(g, p, al(0x8A4A00, 150), 1.1f);
				g.setTransform(o);
			}
			oval(g, CX, 96, 24, 24, radial(CX, 96, 24, 0xA0602A, 0x5A300E, 0x2A1404));
			for (int i = 0; i < 90; i++) {
				double a = i * 2.39996, r = 2.35 * Math.sqrt(i);
				oval(g, CX + (float) (Math.cos(a) * r), 96 + (float) (Math.sin(a) * r), 1, 1, c(i % 3 == 0 ? 0xE0A040 : 0x1E0E04));
			}
		}),
		new Design("mushroom", "Leuchtpilze", 2, 0x3AD0C8, true, (g, t) -> {
			sky(g, 0x060A1C, 0x101E3E, 0x16404A);
			for (float[] m : new float[][]{{36, 126, 25, 60}, {84, 96, 30, 100}, {66, 172, 18, 36}, {16, 178, 14, 30}, {104, 182, 13, 26}}) {
				float p = .75f + .25f * (float) Math.sin(t * TAU + m[0]);
				glow(g, m[0], m[1], m[2] * 1.9f, al(0x2AF0D8, Math.round(120 * p)));
				fill(g, poly(m[0] - m[2] * .2f, m[1], m[0] + m[2] * .2f, m[1], m[0] + m[2] * .28f, m[1] + m[3], m[0] - m[2] * .28f, m[1] + m[3]), grad(m[1], m[1] + m[3], 0xE8FFF8, 0x2A7A84));
				Area cap = new Area(new Ellipse2D.Float(m[0] - m[2], m[1] - m[2] * .95f, m[2] * 2, m[2] * 2));
				cap.subtract(new Area(new Rectangle2D.Float(0, m[1] + 3, W, 100)));
				emblem(g, cap, grad(m[1] - m[2], m[1] + 3, 0x9AFFF0, 0x1282A0), c(0x04202C));
				for (int i = 0; i < 4; i++) oval(g, m[0] - m[2] * .55f + i * m[2] * .37f, m[1] - m[2] * (.3f + i % 2 * .3f), m[2] * .1f, m[2] * .1f, c(0xF4FFFE));
			}
		}),
		new Design("koi", "Koi-Teich", 2, 0xF0E8DC, true, (g, t) -> {
			img(g, (x, y) -> mix(mix(0x0E4A5A, 0x1E8A90, y / H), 0xA8F0E8, (float) Math.pow(1 - Math.abs(fbm(x * .045f, y * .045f, t, .4f) - .5f) * 2, 9) * .55f));
			for (int i = 0; i < 2; i++) {
				AffineTransform o = g.getTransform();
				g.rotate(-t * TAU + i * Math.PI, CX, CY);
				koi(g, CX + 30, CY, i, t);
				g.setTransform(o);
			}
			for (float[] l : new float[][]{{20, 28, 17}, {102, 186, 19}, {24, 196, 13}}) {
				oval(g, l[0], l[1], l[2], l[2], c(0x2A7A3A));
				ray(g, l[0], l[1], 40, 9, l[2] + 1, 0xFF14606A);
				line(g, new Ellipse2D.Float(l[0] - l[2] * .7f, l[1] - l[2] * .7f, l[2] * 1.4f, l[2] * 1.4f), al(0x8AE07A, 120), 1.4f);
			}
			flower(g, 102, 184, 9, 0, 0xFFD8EC, 0xFFC020);
		}),
		// ---- Muster
		new Design("rainbow", "Regenbogen", 3, 0xFFFFFF, true, (g, t) -> img(g, (x, y) -> shade(Color.HSBtoRGB(((x * .4f + y) / 230f + 1 - t) % 1, .82f, 1), .86f + .14f * (float) Math.sin((x - y) * .4)))),
		new Design("neon", "Neon-Raster", 3, 0xFF4FD8, true, (g, t) -> {
			sky(g, 0x12062E, 0x4A0E6A, 0xFF4A9A);
			oval(g, CX, 92, 34, 34, grad(58, 126, 0xFFF27A, 0xFF3A8A));
			for (int i = 0; i < 6; i++) {
				g.setPaint(c(mix(0x4A0E6A, 0xD03A90, i / 6f)));
				g.fill(new Rectangle2D.Float(20, 92 + i * 6, 80, 1 + i * .55f));
			}
			g.setPaint(c(0x0A0420));
			g.fill(new Rectangle2D.Float(0, 126, W, 100));
			for (int i = -9; i <= 9; i++) neon(g, open(CX + i * 5, 126, CX + i * 26, 222), 0x35E8FF, 1.2f);
			for (int i = 0; i < 9; i++) {
				float k = (float) Math.pow((i + t) / 9, 2.4), y = 126 + k * 96;
				neon(g, open(0, y, W, y), 0x35E8FF, .8f + k);
			}
		}),
		new Design("matrix", "Digital-Regen", 3, 0x2AFF6A, true, (g, t) -> {
			img(g, (x, y) -> 0x020A04);
			Random r = new Random(7);
			for (int cx = 0; cx < 13; cx++) {
				float off = r.nextFloat();
				int len = 9 + r.nextInt(8);
				for (int k = 0; k < len; k++) {
					float y = (((t + off) % 1) * 26 - k) % 26;
					if (y < 0) y += 26;
					int seed = cx * 91 + (int) y * 17, col = k == 0 ? 0xE8FFF0 : 0x2AFF6A;
					Color q = al(col, Math.round(255 * (1 - k / (float) len)));
					for (int b = 0; b < 12; b++) if ((seed * 7919 >> b & 1) == 1) {
						g.setPaint(q);
						g.fill(new Rectangle2D.Float(3 + cx * 9 + b % 3 * 2.1f, (int) y * 8.6f + b / 3 * 1.8f, 1.8f, 1.5f));
					}
				}
			}
		}),
		new Design("glitch", "Glitch", 3, 0xE0E0F0, true, (g, t) -> {
			img(g, (x, y) -> {
				int band = (int) (y / 9), f = (int) (t * 8), h = hash(band * 31 + f * 977);
				float s = h % 5 == 0 ? (h >> 4) % 26 - 13 : 0;
				int r = in(x + s - 4, y) ? 255 : 14, gr = in(x + s, y) ? 255 : 12, b = in(x + s + 4, y) ? 255 : 26;
				if ((int) y % 3 == 0) return r * 7 / 10 << 16 | gr * 7 / 10 << 8 | b * 7 / 10;
				return r << 16 | gr << 8 | b;
			});
		}),
		new Design("carbon", "Carbon", 3, 0xD02030, false, (g, t) -> {
			img(g, (x, y) -> {
				int cx = (int) (x / 5), cy = (int) (y / 5);
				float u = x / 5 - cx, v = y / 5 - cy, k = (cx + cy) % 2 == 0 ? u : v;
				return mix(mix(0x101014, 0x44444E, (float) Math.sin(k * Math.PI)), 0x8A8A9A, .18f * (float) Math.exp(-Math.pow((x + y * .5f - 100) / 26, 2)));
			});
			fill(g, poly(0, 150, W, 84, W, 100, 0, 166), c(0xE0243A));
			fill(g, poly(0, 172, W, 106, W, 110, 0, 176), c(0xE0243A));
		}),
		new Design("camo", "Tarnmuster", 3, 0x3A4228, false, (g, t) -> img(g, (x, y) -> {
			float n = fbm(x * .03f, y * .03f, 0, 0), m = fbm(x * .035f + 40, y * .035f + 9, 0, 0);
			return n > .56f ? 0x2A3018 : m > .55f ? 0x6A5A36 : n < .43f ? 0x8A8A5A : 0x4E5A30;
		})),
		new Design("checker", "Schachbrett", 3, 0xD8B060, false, (g, t) -> img(g, (x, y) -> {
			boolean a = ((int) (x / 20) + (int) (y / 20)) % 2 == 0;
			return mix(a ? 0xF4EEE0 : 0x1C1A22, a ? 0xCFC4AC : 0x3C3846, noise(x * .12f, y * .03f));
		})),
		new Design("scales", "Drachenschuppen", 3, 0x8A1A20, false, (g, t) -> scales(g, 0x8A1018, 0xFF6A3A, 0x2A0408, 20)),
		new Design("honey", "Honigwaben", 3, 0xC87A10, false, (g, t) -> {
			img(g, (x, y) -> mix(0x6A3404, 0x8A4A08, noise(x * .1f, y * .1f)));
			for (int r = 0; r < 12; r++) for (int i = 0; i < 6; i++) {
				float x = i * 25 + (r % 2) * 12.5f, y = r * 21.6f - 4;
				int h = hash(r * 57 + i * 13);
				Path2D p = star(x, y, 12.6f, 10.9f, 3, -90);
				p = hex(x, y, 12.8f);
				fill(g, p, radial(x - 3, y - 4, 17, h % 4 == 0 ? 0xFFF4B0 : 0xFFE06A, h % 4 == 0 ? 0xFFD24A : 0xFFB01E, 0xD87A08));
				oval(g, x - 4, y - 5, 2.6f, 1.8f, al(0xFFFFFF, 190));
			}
		}),
		new Design("glass", "Buntglas", 3, 0x20202A, false, (g, t) -> {
			int[] cs = {0xE0304A, 0xF08A24, 0xF8D03A, 0x3AB85A, 0x2A9AE0, 0x7A4AD8, 0xE05AB0, 0x3AD0C8};
			Random r = new Random(19);
			for (int i = 0; i < 12; i++) for (int k = 0; k < 4; k++) {
				double a = TAU * i / 12, b = TAU * (i + 1) / 12;
				float r0 = 24 + k * 27, r1 = k == 3 ? 190 : r0 + 27;
				Path2D p = poly(CX + (float) Math.cos(a) * r0, CY + (float) Math.sin(a) * r0, CX + (float) Math.cos(a) * r1, CY + (float) Math.sin(a) * r1, CX + (float) Math.cos(b) * r1, CY + (float) Math.sin(b) * r1, CX + (float) Math.cos(b) * r0, CY + (float) Math.sin(b) * r0);
				int q = cs[(i + k * 3) % 8];
				fill(g, p, radial(CX, CY, 130, mix(q, 0xFFFFFF, .45f), q, mix(q, 0, .35f)));
				line(g, p, c(0x16161E), 3);
			}
			oval(g, CX, CY, 25, 25, c(0x16161E));
			for (int i = 0; i < 6; i++) petal(g, CX + (float) Math.cos(i * TAU / 6) * 11, CY + (float) Math.sin(i * TAU / 6) * 11, 9, i * 60 + 90, c(i % 2 == 0 ? 0xFFF0B0 : 0xFF9AC8));
			oval(g, CX, CY, 6, 6, c(0xF8D03A));
		}),
		new Design("stripes", "Diagonal-Streifen", 3, 0xF0F0F8, false, (g, t) -> img(g, (x, y) -> {
			int k = Math.floorMod((int) ((x + y) / 17), 4);
			return shade(k == 0 ? 0x1E5AE0 : k == 1 ? 0xF4F6FF : k == 2 ? 0xE02A44 : 0xF4F6FF, .93f + .07f * noise(x * .2f, y * .2f));
		})),
		new Design("facets", "Facetten", 3, 0x5AF0E0, false, (g, t) -> {
			Random r = new Random(3);
			float[][] px = new float[63][];
			for (int i = 0; i < 63; i++) px[i] = new float[]{i % 7 * 22 - 6 + r.nextFloat() * 14, i / 7 * 28 - 4 + r.nextFloat() * 18};
			for (int i = 0; i < 56; i++) {
				if (i % 7 == 6) continue;
				float[] a = px[i], b = px[i + 1], d = px[i + 7], e = px[i + 8];
				for (int k = 0; k < 2; k++) {
					int q = mix(mix(0x0A5AA0, 0x2AE8C8, i / 60f), k == 0 ? 0xFFFFFF : 0x001A3A, r.nextFloat() * .42f);
					Path2D p = k == 0 ? poly(a[0], a[1], b[0], b[1], d[0], d[1]) : poly(b[0], b[1], e[0], e[1], d[0], d[1]);
					fill(g, p, c(q));
					line(g, p, c(q), .7f);
				}
			}
		}),
		// ---- Edel
		new Design("gold", "Gold", 4, 0xB8780C, false, (g, t) -> {
			metal(g, 0x8A5A08, 0xFFD84A, 0xFFF8C8);
			ornament(g, 0x7A4A04, 0xFFF4B8);
			gem(g, CX, CY, 16, 0xE0203A);
		}),
		new Design("diamond", "Diamant", 4, 0x2AB8C8, false, (g, t) -> {
			img(g, (x, y) -> mix(mix(0x1A8AA0, 0x8AF4F0, noise(x * .03f, y * .04f)), 0xFFFFFF, facet(x, y, 26) * .6f));
			gem(g, CX, CY, 36, 0x5AF0FF);
		}),
		new Design("obsidian", "Obsidian", 4, 0x6A3AC0, true, (g, t) -> img(g, (x, y) -> {
			float n = fbm(x * .04f, y * .04f, t, .35f), v = (float) Math.pow(1 - Math.abs(n - .5f) * 2, 14);
			return mix(mix(0x0A0614, 0x2A1A48, facet(x, y, 22)), 0xC07AFF, v * .9f);
		})),
		new Design("marble", "Marmor", 4, 0xD0A84A, false, (g, t) -> {
			img(g, (x, y) -> {
				float n = fbm(x * .025f, y * .025f, 0, 0), v = (float) Math.pow(1 - Math.abs(Math.sin((x * .03 + y * .014 + n * 5) * 1.6)), 5);
				return mix(mix(0xFCFAF8, 0xDCD8D8, n), v > .5f ? 0xC89A3A : 0x8A8690, v * .8f);
			});
			ornament(g, 0x8A6414, 0xF0CC6A);
		}),
		new Design("knight", "Ritterwappen", 4, 0xC8C8D4, false, (g, t) -> {
			quarter(g, 0x1E3E9A, 0xE8E4DA);
			for (int i = 0; i < 2; i++) {
				g.setPaint(c(0xD0A030));
				g.fill(i == 0 ? new Rectangle2D.Float(53, 0, 14, H) : new Rectangle2D.Float(0, 97, W, 14));
			}
			lily(g, 27, 50, 1.05f, 0xF4C84A);
			lily(g, 93, 162, 1.05f, 0xF4C84A);
			lily(g, 93, 50, 1.05f, 0x1E3E9A);
			lily(g, 27, 162, 1.05f, 0x1E3E9A);
			gem(g, CX, CY, 13, 0xD02030);
		}),
		new Design("royal", "Königlich", 4, 0xF0C84A, false, (g, t) -> {
			damask(g, 0x2A0E5A, 0x44208A);
			ornament(g, 0x8A5A08, 0xFFE48A);
			lily(g, CX, CY, 2.1f, 0xFFD85A);
		}),
		new Design("steel", "Stahlplatte", 4, 0x5A626E, false, (g, t) -> {
			metal(g, 0x4A525E, 0xA8B2C0, 0xE8F0F8);
			line(g, open(8, 72, 112, 72), c(0x38404A), 2.6f);
			line(g, open(8, 146, 112, 146), c(0x38404A), 2.6f);
			for (int i = 0; i < 12; i++) rivet(g, 16 + i % 4 * 29.3f, i < 4 ? 62 : i < 8 ? 82 : 156, 3.6f);
			fill(g, poly(34, 92, 86, 92, 86, 112, 60, 136, 34, 112), grad(92, 136, 0xF0F6FC, 0x7A8494));
			line(g, poly(34, 92, 86, 92, 86, 112, 60, 136, 34, 112), c(0x38404A), 2.4f);
		}),
		new Design("wood", "Wikinger", 4, 0x6A6E78, false, (g, t) -> {
			img(g, (x, y) -> {
				int p = (int) (x / 20);
				float u = x / 20 - p, n = fbm(x * .22f + p * 9, y * .018f + p * 3, 0, 0);
				int col = mix(p % 2 == 0 ? 0x8A2A22 : 0xE0D4B4, 0x3A2014, n * .55f);
				return u < .06f ? 0x24140C : col;
			});
			oval(g, CX, CY, 33, 33, al(0x000000, 90));
			oval(g, CX, CY, 30, 30, radial(CX - 9, CY - 11, 44, 0xF4F8FC, 0x8E96A4, 0x363C48));
			line(g, new Ellipse2D.Float(CX - 24, CY - 24, 48, 48), al(0x262C36, 160), 2);
			for (int i = 0; i < 8; i++) rivet(g, CX + (float) Math.cos(i * TAU / 8) * 27, CY + (float) Math.sin(i * TAU / 8) * 27, 2.6f);
		}),
		// ---- Flaggen
		new Design("de", "Deutschland", 5, 0x3A3A42, false, (g, t) -> cloth(g, false, 0x141418, 0xD81E28, 0xF8C81E)),
		new Design("at", "Österreich", 5, 0x8A8A94, false, (g, t) -> cloth(g, false, 0xD8202E, 0xF8F8FA, 0xD8202E)),
		new Design("ch", "Schweiz", 5, 0xF0F0F4, false, (g, t) -> {
			cloth(g, false, 0xD8202A);
			fill(g, new Rectangle2D.Float(48, 66, 24, 76), c(0xFAFAFC));
			fill(g, new Rectangle2D.Float(22, 92, 76, 24), c(0xFAFAFC));
		}),
		new Design("fr", "Frankreich", 5, 0x8A8A94, false, (g, t) -> cloth(g, true, 0x1E3A98, 0xF8F8FA, 0xE02838)),
		new Design("it", "Italien", 5, 0x8A8A94, false, (g, t) -> cloth(g, true, 0x10904A, 0xF8F8FA, 0xD02A34)),
		new Design("es", "Spanien", 5, 0x8A5A10, false, (g, t) -> cloth(g, false, 0xC8141E, 0xFFC820, 0xFFC820, 0xC8141E)),
		new Design("tr", "Türkei", 5, 0xF0F0F4, false, (g, t) -> {
			cloth(g, false, 0xE01824);
			Area m = new Area(new Ellipse2D.Float(18, 74, 58, 58));
			m.subtract(new Area(new Ellipse2D.Float(33, 80, 46, 46)));
			fill(g, m, c(0xFAFAFC));
			fill(g, star(84, 103, 15, 6, 5, 180), c(0xFAFAFC));
		}),
		new Design("pl", "Polen", 5, 0x8A8A94, false, (g, t) -> cloth(g, false, 0xF8F8FA, 0xDC1E40)),
	};

	private ShieldArt() {
	}

	// ------------------------------------------------------------ Größere Motive

	private static void fire(Graphics2D g, float t) {
		img(g, (x, y) -> {
			float h = 1 - y / H, up = 0;
			// zwei Rauschfelder ziehen nach oben; ihr Übergang schließt den Kreis
			for (int k = 0; k < 2; k++) {
				float q = (t + k * .5f) % 1, w = 1 - Math.abs(q * 2 - 1);
				up += w * (noise(x * .055f + k * 31, y * .035f + q * 5) * .65f + noise(x * .12f + k * 7, y * .08f + q * 10) * .35f);
			}
			float side = 1 - (float) Math.pow(Math.abs(x - CX) / 74, 2) * .5f, v = Math.max(0, Math.min(1, (up * 1.25f + .42f - h * .95f) * side * 1.35f));
			return v < .3f ? mix(0x1A0608, 0x8A1408, v / .3f) : v < .55f ? mix(0x8A1408, 0xFF5A10, (v - .3f) * 4) : v < .8f ? mix(0xFF5A10, 0xFFC02A, (v - .55f) * 4) : mix(0xFFC02A, 0xFFFBD8, (v - .8f) * 5);
		});
		Random r = new Random(5);
		for (int i = 0; i < 16; i++) {
			float k = (t + r.nextFloat()) % 1, x = r.nextInt(120) + 7 * (float) Math.sin(k * TAU + i);
			glow(g, x, 180 - k * 170, 3 + r.nextFloat() * 3, al(0xFFD86A, Math.round(230 * (1 - k))));
		}
	}

	private static void koi(Graphics2D g, float x, float y, int kind, float t) {
		float w = 3 * (float) Math.sin(t * TAU * 3);
		Path2D p = new Path2D.Float();
		p.moveTo(x, y - 30);
		p.curveTo(x + 13, y - 22, x + 11, y + 6, x + 2 + w, y + 26);
		p.curveTo(x + 10 + w, y + 40, x + 14 + w * 2, y + 44, x + 12 + w * 2, y + 48);
		p.curveTo(x + 4 + w, y + 42, x - 4 + w, y + 42, x - 12 + w * 2, y + 48);
		p.curveTo(x - 13 + w * 2, y + 42, x - 8 + w, y + 38, x - 2 + w, y + 26);
		p.curveTo(x - 11, y + 6, x - 13, y - 22, x, y - 30);
		fill(g, move(p, 4, 6), al(0x00242C, 90));
		for (int s = -1; s <= 1; s += 2) fill(g, poly(x + s * 9, y - 14, x + s * 24, y - 4, x + s * 9, y - 2), al(0xFFE8DC, 220));
		fill(g, p, c(kind == 0 ? 0xFFF8F0 : 0xFF8A2A));
		Shape o = g.getClip();
		g.clip(p);
		int q = kind == 0 ? 0xF04A20 : 0xFFF4E8;
		oval(g, x - 3, y - 17, 9, 8, c(q));
		oval(g, x + 5, y + 4, 9, 10, c(q));
		oval(g, x - 3, y + 24, 7, 7, c(q));
		g.setClip(o);
		line(g, p, al(0x4A1A0A, 150), 1.1f);
		oval(g, x - 5, y - 21, 1.5f, 1.5f, c(0x100808));
		oval(g, x + 5, y - 21, 1.5f, 1.5f, c(0x100808));
	}

	private static void sword(Graphics2D g, float x, float y, float deg) {
		AffineTransform o = g.getTransform();
		g.rotate(Math.toRadians(deg), x, y + 14);
		emblem(g, poly(x - 6.5f, y + 40, x - 6.5f, y - 56, x, y - 72, x + 6.5f, y - 56, x + 6.5f, y + 40), new GradientPaint(x - 7, 0, c(0xFFFFFF), x + 7, 0, c(0x7E8AA0)), c(0x10131E));
		line(g, open(x, y - 60, x, y + 38), al(0x4A566E, 190), 1.6f);
		emblem(g, round(x - 19, y + 38, 38, 8, 4), grad(y + 38, y + 46, 0xFFE88A, 0xB87A14), c(0x3A2200));
		emblem(g, round(x - 4, y + 46, 8, 22, 3), grad(y + 46, y + 68, 0x9A5A34, 0x4A2410), c(0x1A0C04));
		gem(g, x, y + 71, 6, 0xE0203A);
		g.setTransform(o);
	}

	private static void lily(Graphics2D g, float x, float y, float z, int col) {
		Path2D m = new Path2D.Float();
		m.moveTo(x, y - 24 * z);
		m.curveTo(x + 11 * z, y - 11 * z, x + 7 * z, y, x + 4 * z, y + 8 * z);
		m.lineTo(x - 4 * z, y + 8 * z);
		m.curveTo(x - 7 * z, y, x - 11 * z, y - 11 * z, x, y - 24 * z);
		Area a = new Area(m);
		for (int s = -1; s <= 1; s += 2) {
			Path2D p = new Path2D.Float();
			p.moveTo(x + s * 4 * z, y + 8 * z);
			p.curveTo(x + s * 7 * z, y - 6 * z, x + s * 13 * z, y - 16 * z, x + s * 19 * z, y - 8 * z);
			p.curveTo(x + s * 22 * z, y - 2 * z, x + s * 17 * z, y + 4 * z, x + s * 14 * z, y);
			p.curveTo(x + s * 15 * z, y - 5 * z, x + s * 10 * z, y - 2 * z, x + s * 8 * z, y + 8 * z);
			p.closePath();
			a.add(new Area(p));
			Path2D f = new Path2D.Float();
			f.moveTo(x, y + 13 * z);
			f.quadTo(x + s * 5 * z, y + 14 * z, x + s * 10 * z, y + 21 * z);
			f.quadTo(x + s * 4 * z, y + 22 * z, x, y + 26 * z);
			f.closePath();
			a.add(new Area(f));
		}
		a.add(new Area(round(x - 11 * z, y + 8 * z, 22 * z, 5 * z, 2 * z)));
		emblem(g, a, grad(y - 24 * z, y + 26 * z, mix(col, 0xFFFFFF, .5f), mix(col, 0, .22f)), c(mix(col, 0, .8f)));
	}

	private static void quarter(Graphics2D g, int a, int b) {
		img(g, (x, y) -> mix((x < CX) == (y < CY) ? a : b, 0, .28f * noise(x * .05f, y * .05f)));
	}

	private static void ornament(Graphics2D g, int dark, int light) {
		for (int pass = 0; pass < 2; pass++) {
			Color k = c(pass == 0 ? dark : light);
			float w = pass == 0 ? 4.6f : 2f;
			line(g, round(14, 14, 92, 192, 14), k, w);
			for (int i = 0; i < 4; i++) {
				float sx = i % 2 == 0 ? 1 : -1, sy = i < 2 ? 1 : -1, x = i % 2 == 0 ? 14 : 106, y = i < 2 ? 14 : 206;
				line(g, curve(x, y + sy * 44, x + sx * 26, y + sy * 42, x + sx * 30, y + sy * 26, x + sx * 14, y + sy * 18, x + sx * 14, y + sy * 32), k, w);
				line(g, curve(x + sx * 40, y, x + sx * 40, y + sy * 24, x + sx * 26, y + sy * 26, x + sx * 20, y + sy * 14, x + sx * 32, y + sy * 14), k, w);
			}
			line(g, poly(CX, CY - 40, CX + 32, CY, CX, CY + 40, CX - 32, CY), k, w);
		}
	}

	private static void damask(Graphics2D g, int a, int b) {
		img(g, (x, y) -> a);
		for (int r = 0; r < 7; r++) for (int i = 0; i < 4; i++) {
			float x = i * 40 + (r % 2) * 20 - 10, y = r * 36 + 4;
			fill(g, lens2(x, y, 9, 16), c(b));
			fill(g, lens(x, y, 18, 6), c(b));
			oval(g, x, y, 3, 3, c(a));
		}
	}

	private static void metal(Graphics2D g, int dark, int mid, int light) {
		img(g, (x, y) -> {
			float s = (float) (.5 + .5 * Math.sin(x * .045 + y * .022 + 1.1)), b = noise(x * .02f, y * 1.4f) * .16f;
			return s < .5f ? mix(dark, mid, s * 2 - b) : mix(mid, light, Math.max(0, s * 2 - 1 - b));
		});
	}

	private static void cloth(Graphics2D g, boolean vertical, int... cs) {
		img(g, (x, y) -> {
			int i = Math.min(cs.length - 1, (int) ((vertical ? x / W : y / H) * cs.length));
			float f = (float) Math.sin(x * .07 + y * .025) * .5f + (float) Math.sin(x * .031 - y * .05 + 1) * .5f;
			return f > 0 ? mix(cs[i], 0xFFFFFF, f * .16f) : mix(cs[i], 0, -f * .24f);
		});
	}

	private static void scales(Graphics2D g, int a, int b, int dark, float z) {
		g.setPaint(c(dark));
		g.fill(new Rectangle2D.Float(0, 0, W, H));
		for (int r = (int) (H / z * 1.7f) + 2; r >= -1; r--) for (int i = -1; i < W / z + 2; i++) {
			float x = i * z + Math.floorMod(r, 2) * z / 2, y = r * z * .6f;
			int col = mix(a, b, (hash(r * 71 + i * 13) % 100) / 220f + .28f * (1 - Math.abs(x - CX) / CX));
			oval(g, x, y + 1.5f, z * .56f, z * .72f, c(dark));
			oval(g, x, y, z * .52f, z * .68f, new GradientPaint(0, y - z * .3f, c(mix(col, 0, .5f)), 0, y + z * .68f, c(mix(col, 0xFFFFFF, .22f))));
		}
	}

	// ------------------------------------------------------------ Bausteine

	static Color c(int rgb) {
		return new Color(rgb & 0xFFFFFF);
	}

	private static Color al(int rgb, int a) {
		return new Color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, Math.max(0, Math.min(255, a)));
	}

	static int mix(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t), g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t), q = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
		return r << 16 | g << 8 | q;
	}

	private static int shade(int c, float k) {
		return mix(0, c & 0xFFFFFF, k);
	}

	private static int hash(int n) {
		n = (n << 13) ^ n;
		return n * (n * n * 15731 + 789221) + 1376312589 & 0x7FFFFFFF;
	}

	private static float cell(int x, int y) {
		return (hash(x * 7919 + y * 104729) & 0xFFFF) / 65535f;
	}

	/** Weiches Rauschen 0..1. */
	static float noise(float x, float y) {
		int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
		float u = x - ix, v = y - iy;
		u = u * u * (3 - 2 * u);
		v = v * v * (3 - 2 * v);
		float a = cell(ix, iy), b = cell(ix + 1, iy), p = cell(ix, iy + 1), q = cell(ix + 1, iy + 1);
		return a + (b - a) * u + (p + (q - p) * u - a - (b - a) * u) * v;
	}

	/** Mehrere Lagen Rauschen, die im Kreis wandern (move = Weg). */
	private static float fbm(float x, float y, float t, float move) {
		float ox = move * (float) Math.cos(t * TAU), oy = move * (float) Math.sin(t * TAU), s = 0, a = .5f, sum = 0;
		for (int i = 0; i < 4; i++) {
			s += a * noise(x + (i % 2 == 0 ? ox : -oy), y + (i % 2 == 0 ? oy : ox));
			sum += a;
			x = x * 2 + 17;
			y = y * 2 + 5;
			a *= .5f;
		}
		return s / sum;
	}

	/** Kristallflächen: Helligkeit je Bruchstück. */
	private static float facet(float x, float y, float z) {
		int cx = (int) Math.floor(x / z), cy = (int) Math.floor(y / z), best = 0;
		float d = 1e9f, d2 = 1e9f;
		for (int i = -1; i < 2; i++) for (int k = -1; k < 2; k++) {
			float px = (cx + i + cell(cx + i, cy + k)) * z, py = (cy + k + cell(cy + k + 50, cx + i)) * z, q = (px - x) * (px - x) + (py - y) * (py - y);
			if (q < d) {
				d2 = d;
				d = q;
				best = hash((cx + i) * 31 + (cy + k) * 17);
			} else d2 = Math.min(d2, q);
		}
		float edge = (float) (Math.sqrt(d2) - Math.sqrt(d));
		return edge < 1.3f ? 1 : (best % 100) / 170f;
	}

	/** Bild Punkt für Punkt rechnen, in der Auflösung der Zeichenfläche. */
	private static void img(Graphics2D g, Pixel p) {
		double k = g.getTransform().getScaleX();
		int w = Math.max(1, (int) Math.round(W * k)), h = Math.max(1, (int) Math.round(H * k));
		BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		int[] row = new int[w];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) row[x] = p.at((x + .5f) / (float) k, (y + .5f) / (float) k);
			im.setRGB(0, y, w, 1, row, 0, w);
		}
		g.drawImage(im, 0, 0, W, H, null);
	}

	private static Paint grad(float y0, float y1, int a, int b) {
		return new GradientPaint(0, y0, c(a), 0, y1, c(b));
	}

	private static Paint radial(float x, float y, float r, int a, int b, int d) {
		return new RadialGradientPaint(x, y, r, new float[]{0, .5f, 1}, new Color[]{c(a), c(b), c(d)});
	}

	private static void sky(Graphics2D g, int a, int b, int d) {
		g.setPaint(new LinearGradientPaint(0, 0, 0, H, new float[]{0, .5f, 1}, new Color[]{c(a), c(b), c(d)}));
		g.fill(new Rectangle2D.Float(0, 0, W, H));
	}

	private static void glow(Graphics2D g, float x, float y, float r, Color k) {
		Color clear = new Color(k.getRed(), k.getGreen(), k.getBlue(), 0);
		g.setPaint(new RadialGradientPaint(x, y, r, new float[]{0, .4f, 1}, new Color[]{k, new Color(k.getRed(), k.getGreen(), k.getBlue(), k.getAlpha() * 2 / 5), clear}));
		g.fill(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));
	}

	private static void ray(Graphics2D g, float x, float y, float deg, float half, float len, int argb) {
		double a = Math.toRadians(deg - half), b = Math.toRadians(deg + half);
		g.setPaint(new Color(argb, true));
		g.fill(poly(x, y, x + (float) Math.cos(a) * len, y + (float) Math.sin(a) * len, x + (float) Math.cos(b) * len, y + (float) Math.sin(b) * len));
	}

	private static void rays(Graphics2D g, float x, float y, int argb) {
		for (int i = 0; i < 4; i++) {
			g.setPaint(new Color(argb, true));
			g.fill(lens2(x, y, 2.5f - i % 2, 18 - i * 4));
			g.fill(lens(x, y, 18 - i * 4, 2.5f - i % 2));
		}
	}

	private static void stars(Graphics2D g, int n, float t, int seed) {
		Random r = new Random(seed);
		for (int i = 0; i < n; i++) {
			float x = r.nextFloat() * W, y = r.nextFloat() * H * (seed == 5 || seed == 21 ? 1 : .6f), z = .5f + r.nextFloat() * 1.1f;
			int a = 120 + (int) (130 * Math.sin(t * TAU + i * 2.1));
			oval(g, x, y, z, z, al(0xFFFFFF, Math.max(50, a)));
			if (i % 9 == 0) {
				g.setPaint(al(0xFFFFFF, Math.max(30, a - 40)));
				g.fill(lens(x, y, 5, .7f));
				g.fill(lens2(x, y, .7f, 5));
			}
		}
	}

	private static void hills(Graphics2D g, int a, int b) {
		Path2D p = new Path2D.Float();
		p.moveTo(0, 190);
		p.curveTo(20, 150, 34, 170, 52, 176);
		p.curveTo(70, 150, 92, 148, W, 180);
		p.lineTo(W, H);
		p.lineTo(0, H);
		fill(g, p, grad(150, 220, a, b));
		for (int i = 0; i < 8; i++) tree(g, i * 17 + 2, 204 + i * 5 % 9, 20 + i * 7 % 12, b);
	}

	private static void tree(Graphics2D g, float x, float y, float h, int col) {
		g.setPaint(c(col));
		for (int i = 0; i < 4; i++) {
			float top = y - h + i * h * .2f, w = h * (.13f + i * .075f);
			g.fill(poly(x, top, x + w, top + h * .36f, x - w, top + h * .36f));
		}
		g.fill(new Rectangle2D.Float(x - h * .035f, y - h * .1f, h * .07f, h * .3f));
	}

	private static void cloud(Graphics2D g, float x, float y, float r, Color k) {
		Area a = new Area(new Ellipse2D.Float(x - r, y - r * .35f, r * 2, r * .8f));
		a.add(new Area(new Ellipse2D.Float(x - r * .6f, y - r * .75f, r, r)));
		a.add(new Area(new Ellipse2D.Float(x, y - r * .55f, r * .8f, r * .8f)));
		fill(g, a, k);
	}

	private static void wave(Graphics2D g, float y, float amp, float t, float off, int col, boolean foam) {
		Path2D p = new Path2D.Float();
		p.moveTo(0, H + 5);
		Path2D top = new Path2D.Float();
		for (int x = -2; x <= W + 2; x += 2) {
			// zwei ganze Wellen auf der Breite, damit die Bewegung ohne Sprung läuft
			float a = (float) ((x / (double) W * 2 + t + off) * TAU), v = y + amp * (float) (Math.sin(a) + .35 * Math.sin(a * 2 + 1));
			p.lineTo(x, v);
			if (x == -2) top.moveTo(x, v);
			else top.lineTo(x, v);
		}
		p.lineTo(W + 5, H + 5);
		fill(g, p, grad(y - amp, y + 60, mix(col, 0xFFFFFF, .16f), mix(col, 0, .3f)));
		if (foam) line(g, top, al(0xF4FFFF, 210), 2.2f);
	}

	private static void snow(Graphics2D g, float x, float y, float r, float w, Color k, float deg) {
		for (int i = 0; i < 6; i++) {
			double a = Math.toRadians(deg + i * 60 - 90), cx = Math.cos(a), cy = Math.sin(a);
			line(g, open(x, y, x + (float) (cx * r), y + (float) (cy * r)), k, w);
			for (float q : new float[]{.42f, .68f}) for (int s = -1; s <= 1; s += 2) {
				double b = a + s * Math.PI / 3.4;
				float bx = x + (float) (cx * r * q), by = y + (float) (cy * r * q), l = r * (q < .5f ? .3f : .22f);
				line(g, open(bx, by, bx + (float) Math.cos(b) * l, by + (float) Math.sin(b) * l), k, w * .85f);
			}
		}
	}

	private static void bone(Graphics2D g, float x0, float y0, float x1, float y1, Color k) {
		for (int pass = 0; pass < 2; pass++) {
			Color q = pass == 0 ? c(0x16120E) : k;
			float e = pass == 0 ? 2 : 0;
			line(g, open(x0, y0, x1, y1), q, 9 + e * 2);
			for (float[] p : new float[][]{{x0, y0}, {x1, y1}}) for (int s = -1; s <= 1; s += 2) oval(g, p[0] + 3 * s, p[1] + 5 * s, 6 + e, 6 + e, q);
		}
	}

	private static void flower(Graphics2D g, float x, float y, float r, float deg, int col, int mid) {
		for (int i = 0; i < 5; i++) {
			double a = Math.toRadians(deg + i * 72);
			petal(g, x + (float) Math.cos(a) * r * .55f, y + (float) Math.sin(a) * r * .55f, r * .62f, deg + i * 72 + 90, c(i % 2 == 0 ? col : mix(col, 0xFFFFFF, .3f)));
		}
		oval(g, x, y, r * .2f, r * .2f, c(mid));
	}

	private static void petal(Graphics2D g, float x, float y, float r, float deg, Color k) {
		AffineTransform o = g.getTransform();
		g.rotate(Math.toRadians(deg), x, y);
		g.setPaint(k);
		g.fill(new Ellipse2D.Float(x - r * .62f, y - r, r * 1.24f, r * 2));
		g.setTransform(o);
	}

	private static void gem(Graphics2D g, float x, float y, float r, int col) {
		oval(g, x, y, r + 2, r + 2, c(0x2A1A04));
		float[] a = new float[16], b = new float[16];
		for (int i = 0; i < 8; i++) {
			double q = TAU * i / 8 + Math.PI / 8;
			a[i * 2] = x + (float) Math.cos(q) * r;
			a[i * 2 + 1] = y + (float) Math.sin(q) * r;
			b[i * 2] = x + (float) Math.cos(q) * r * .52f;
			b[i * 2 + 1] = y + (float) Math.sin(q) * r * .52f;
		}
		for (int i = 0; i < 8; i++) {
			int k = (i + 1) % 8;
			double q = TAU * (i + .5) / 8 + Math.PI / 8;
			float l = (float) (-Math.sin(q) * .7 - Math.cos(q) * .4);
			fill(g, poly(a[i * 2], a[i * 2 + 1], a[k * 2], a[k * 2 + 1], b[k * 2], b[k * 2 + 1], b[i * 2], b[i * 2 + 1]), c(l > 0 ? mix(col, 0xFFFFFF, l * .7f) : mix(col, 0, -l * .55f)));
		}
		fill(g, poly(b), c(mix(col, 0xFFFFFF, .28f)));
		oval(g, x - r * .2f, y - r * .22f, r * .15f, r * .1f, al(0xFFFFFF, 230));
	}

	private static void rivet(Graphics2D g, float x, float y, float r) {
		oval(g, x + .6f, y + 1.2f, r + .8f, r + .8f, al(0x000000, 120));
		oval(g, x, y, r, r, radial(x - r * .3f, y - r * .4f, r * 1.5f, 0xFFFFFF, 0xA0A8B4, 0x4A505C));
	}

	private static void neon(Graphics2D g, Shape s, int col, float w) {
		line(g, s, al(col, 60), w * 4);
		line(g, s, al(mix(col, 0xFFFFFF, .4f), 230), w);
	}

	/** Zufällige große Pixelschrift „GG“ fürs Glitch-Motiv. */
	private static boolean in(float x, float y) {
		for (int k = 0; k < 2; k++) {
			float u = (x - 34) / 11, v = (y - 38 - k * 74) / 11;
			if (u < 0 || v < 0 || u >= 5 || v >= 6) continue;
			return "01111 10000 10011 10001 10001 01110".split(" ")[(int) v].charAt((int) u) == '1';
		}
		return false;
	}

	/** Motiv mit Schatten, dunklem Rand, Füllung und Glanz oben. */
	private static void emblem(Graphics2D g, Shape s, Paint p, Color edge) {
		fill(g, move(s, 2, 4), al(0, 110));
		line(g, s, edge, 5);
		fill(g, s, p);
		Shape o = g.getClip();
		g.clip(s);
		Rectangle2D b = s.getBounds2D();
		g.setPaint(new GradientPaint(0, (float) b.getY(), al(0xFFFFFF, 110), 0, (float) (b.getY() + b.getHeight() * .5), al(0xFFFFFF, 0)));
		g.fill(b);
		g.setClip(o);
	}

	private static Shape move(Shape s, float x, float y) {
		return AffineTransform.getTranslateInstance(x, y).createTransformedShape(s);
	}

	private static Shape scaled(Shape s, float kx, float ky) {
		AffineTransform a = AffineTransform.getTranslateInstance(CX, CY);
		a.scale(kx, ky);
		a.translate(-CX, -CY);
		return a.createTransformedShape(s);
	}

	private static Path2D poly(float... p) {
		Path2D s = open(p);
		s.closePath();
		return s;
	}

	private static Path2D open(float... p) {
		Path2D s = new Path2D.Float();
		s.moveTo(p[0], p[1]);
		for (int i = 2; i < p.length; i += 2) s.lineTo(p[i], p[i + 1]);
		return s;
	}

	/** Start, dann weiche Bögen durch je zwei Punkte. */
	private static Path2D curve(float... p) {
		Path2D s = new Path2D.Float();
		s.moveTo(p[0], p[1]);
		for (int i = 2; i + 3 < p.length; i += 4) s.quadTo(p[i], p[i + 1], p[i + 2], p[i + 3]);
		return s;
	}

	private static Shape round(float x, float y, float w, float h, float r) {
		return new java.awt.geom.RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2);
	}

	private static Shape ring(float x, float y, float r, float in) {
		Area a = new Area(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));
		a.subtract(new Area(new Ellipse2D.Float(x - in, y - in, in * 2, in * 2)));
		return a;
	}

	private static Path2D lens(float x, float y, float rx, float ry) {
		Path2D p = new Path2D.Float();
		p.moveTo(x - rx, y);
		p.quadTo(x, y - ry * 2, x + rx, y);
		p.quadTo(x, y + ry * 2, x - rx, y);
		return p;
	}

	private static Path2D lens2(float x, float y, float rx, float ry) {
		Path2D p = new Path2D.Float();
		p.moveTo(x, y - ry);
		p.quadTo(x + rx * 2, y, x, y + ry);
		p.quadTo(x - rx * 2, y, x, y - ry);
		return p;
	}

	private static Path2D hex(float x, float y, float r) {
		float[] p = new float[12];
		for (int i = 0; i < 6; i++) {
			double a = Math.toRadians(-90 + i * 60);
			p[i * 2] = x + (float) Math.cos(a) * r;
			p[i * 2 + 1] = y + (float) Math.sin(a) * r;
		}
		return poly(p);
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

	private static void stripesV(Graphics2D g, int a, int b, int n) {
		img(g, (x, y) -> mix((int) (x / W * n) % 2 == 0 ? a : b, 0, .2f * noise(x * .06f, y * .02f)));
	}

	private static void line(Graphics2D g, Shape s, Color k, float w) {
		g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setPaint(k);
		g.draw(s);
	}

	private static void oval(Graphics2D g, float x, float y, float rx, float ry, Paint k) {
		g.setPaint(k);
		g.fill(new Ellipse2D.Float(x - rx, y - ry, rx * 2, ry * 2));
	}

	private static void fill(Graphics2D g, Shape s, Paint p) {
		g.setPaint(p);
		g.fill(s);
	}

	// ------------------------------------------------------------ Rand und Licht

	/** Metallrand mit Nieten, dazu leichte Wölbung, damit das Schild nicht flach aussieht. */
	static void finish(Graphics2D g, int rim, float width) {
		g.setPaint(new LinearGradientPaint(0, 0, W, 0, new float[]{0, .3f, .7f, 1}, new Color[]{al(0xFFFFFF, 46), al(0xFFFFFF, 0), al(0, 0), al(0, 80)}));
		g.fill(new Rectangle2D.Float(0, 0, W, H));
		g.setPaint(new GradientPaint(0, H * .55f, al(0, 0), 0, H, al(0, 70)));
		g.fill(new Rectangle2D.Float(0, 0, W, H));
		if (width <= 0) return;
		float b = 8 * width;
		Area a = new Area(new Rectangle2D.Float(0, 0, W, H));
		a.subtract(new Area(round(b, b, W - 2 * b, H - 2 * b, 5)));
		fill(g, a, new LinearGradientPaint(0, 0, W, H, new float[]{0, .35f, .6f, 1}, new Color[]{c(mix(rim, 0xFFFFFF, .5f)), c(rim), c(mix(rim, 0, .25f)), c(mix(rim, 0, .5f))}));
		line(g, round(b, b, W - 2 * b, H - 2 * b, 5), al(0, 150), 1.6f);
		line(g, new Rectangle2D.Float(.8f, .8f, W - 1.6f, H - 1.6f), al(mix(rim, 0xFFFFFF, .7f), 170), 1.4f);
		if (width > .6f) for (int i = 0; i < 10; i++) rivet(g, i % 2 == 0 ? b / 2 : W - b / 2, b / 2 + i / 2 * (H - b) / 4f, b * .28f);
	}

	static void clear(Graphics2D g, int x, int y, int w, int h) {
		Composite o = g.getComposite();
		g.setComposite(AlphaComposite.Clear);
		g.fillRect(x, y, w, h);
		g.setComposite(o);
	}
}
