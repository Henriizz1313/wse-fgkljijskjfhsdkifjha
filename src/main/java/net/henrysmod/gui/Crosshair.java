package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/** Eigenes Crosshair: Formen aus Linien, Ringen und Punkten, in jeder Größe scharf. Form 0 = Minecraft. */
public final class Crosshair {
	public static final String[] NAMES = {"Minecraft", "Kreuz", "Offen", "Mit Punkt", "Punkt", "Kreis", "Auge", "Kompass", "X", "X-Punkt", "Pfeil",
		"Ecken", "Raute", "Juwel", "T-Form", "Quadrat", "Stern", "Doppelt", "Klammern", "Dreieck", "Sonne", "Sniper", "Pfeile", "4 Punkte",
		"Ziel", "Herz", "Blume", "Flügel"};
	private static final Identifier VANILLA = Identifier.ofVanilla("hud/crosshair");
	private static boolean own;
	private static float red;
	private static long lastMs;

	private Crosshair() {
	}

	/** Schaust du gerade auf jemanden, den du von hier aus schlagen kannst? Unsichtbare Spieler werden nicht verraten. */
	private static boolean inReach() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc.player != null && mc.targetedEntity instanceof LivingEntity le && le.isAlive() && !le.isInvisibleTo(mc.player)
			&& (le instanceof PlayerEntity || Config.get().xhMobs);
	}

	/** Statt des normalen Crosshairs zeichnen; false = Minecraft soll seins selbst zeichnen. */
	public static boolean hud(DrawContext c, Identifier id, int x, int y, int w, int h) {
		if (own || !id.getPath().equals("hud/crosshair") || !Config.on("crosshair")) return false;
		Config cfg = Config.get();
		long now = Util.getMeasuringTimeMs();
		float dt = Math.min(0.1f, (now - lastMs) / 1000f);
		lastMs = now;
		red += ((cfg.xhEnemy && inReach() ? 1f : 0f) - red) * (1f - (float) Math.exp(-dt * 30));
		if (cfg.xhStyle <= 0 || cfg.xhStyle >= NAMES.length) {
			if (red < 0.05f) return false;
			vanilla(c, x, y, w, h, Ui.lerp(0xFFFFFFFF, 0xFF000000 | cfg.xhEnemyColor, red));
			return true;
		}
		draw(c, x + w / 2f, y + h / 2f, cfg.xhStyle, 1f, red);
		return true;
	}

	private static void vanilla(DrawContext c, int x, int y, int w, int h, int col) {
		own = true;
		try {
			c.drawGuiTexture(RenderPipelines.GUI_TEXTURED, VANILLA, x, y, w, h, col);
		} finally {
			own = false;
		}
	}

	/** Mit den eigenen Einstellungen zeichnen; hot = 0..1 Farbe für „Gegner in Reichweite“. */
	static void draw(DrawContext c, float cx, float cy, int style, float zoom, float hot) {
		Config f = Config.get();
		int col = Ui.alpha(Ui.lerp(0xFF000000 | f.xhColor, 0xFF000000 | f.xhEnemyColor, hot), Math.round(255 * f.xhAlpha));
		draw(c, cx, cy, style, zoom * f.xhSize, f.xhGap, f.xhLen, f.xhThick, col, f.xhOutline);
	}

	static void draw(DrawContext c, float cx, float cy, int style, float zoom, float gap, float len, float thick, int col, boolean outline) {
		if (style <= 0) {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, cy);
			c.getMatrices().scale(zoom, zoom);
			vanilla(c, -7, -7, 15, 15, col);
			c.getMatrices().popMatrix();
			return;
		}
		GamePen p = new GamePen(c, cx, cy, zoom);
		if (outline) {
			p.grow = 0.75f;
			p.col = Ui.alpha(0, (col >>> 24) * 3 / 4);
			shape(p, style, gap, len, thick);
		}
		p.grow = 0;
		p.col = col;
		shape(p, style, gap, len, thick);
		p.q.draw();
	}

	private static void shape(Pen p, int s, float g, float l, float t) {
		float e = g + l, r = Math.max(1.5f, g + l * 0.6f), dot = Math.max(0.8f, t * 0.75f), k = 0.7071f;
		switch (s) {
			case 1 -> {
				p.line(-e, 0, e, 0, t);
				p.line(0, -e, 0, -t / 2, t);
				p.line(0, t / 2, 0, e, t);
			}
			case 2 -> cross(p, g, e, t);
			case 3 -> {
				cross(p, g + 1, e + 1, t);
				p.dot(0, 0, dot);
			}
			case 4 -> p.dot(0, 0, Math.max(1, l * 0.3f + t * 0.4f));
			case 5 -> p.arc(0, 0, r, t, 0, 360);
			case 6 -> {
				p.arc(0, 0, r, t, 0, 360);
				p.dot(0, 0, dot);
			}
			case 7 -> {
				p.arc(0, 0, r, t, 0, 360);
				cross(p, r - l * 0.3f, r + l * 0.5f, t);
			}
			case 8, 9 -> {
				for (int a = 45; a < 360; a += 90) p.ray(a, s == 8 ? 0 : g + 0.5f, e, t);
				if (s == 9) p.dot(0, 0, dot);
			}
			case 10 -> {
				p.line(0, 0, -e * 0.8f, e * 0.8f, t);
				p.line(0, 0, e * 0.8f, e * 0.8f, t);
			}
			case 11 -> {
				float m = l * 0.55f;
				for (int a = -1; a < 2; a += 2) for (int b = -1; b < 2; b += 2) {
					p.line(a * r + a * t / 2, b * r, a * (r - m), b * r, t);
					p.line(a * r, b * r + (b > 0 ? -t / 2 : t / 2), a * r, b * (r - m), t);
				}
			}
			case 12, 13 -> {
				for (int a = 0; a < 360; a += 90) p.poly(a, r, a + 90, r, t);
				if (s == 13) p.dot(0, 0, dot);
			}
			case 14 -> {
				p.line(-e, 0, -g, 0, t);
				p.line(g, 0, e, 0, t);
				p.line(0, g, 0, e, t);
			}
			case 15 -> {
				p.line(-r - t / 2, -r, r + t / 2, -r, t);
				p.line(-r - t / 2, r, r + t / 2, r, t);
				p.line(-r, -r + t / 2, -r, r - t / 2, t);
				p.line(r, -r + t / 2, r, r - t / 2, t);
			}
			case 16 -> {
				for (int a = -90; a < 270; a += 120) p.ray(a, g, e, t);
			}
			case 17 -> {
				p.arc(0, 0, r, t, 0, 360);
				p.arc(0, 0, Math.max(1, r * 0.45f), t * 0.8f, 0, 360);
			}
			case 18 -> {
				p.arc(0, 0, r, t, -50, 50);
				p.arc(0, 0, r, t, 130, 230);
				p.dot(0, 0, dot);
			}
			case 19 -> {
				for (int a = -90; a < 270; a += 120) p.poly(a, r * 1.2f, a + 120, r * 1.2f, t);
				p.dot(0, 0, dot);
			}
			case 20 -> {
				for (int a = 0; a < 360; a += 45) p.ray(a, g + 1, a % 90 == 0 ? e + 1 : g + 1 + l * 0.6f, t * 0.8f);
			}
			case 21 -> {
				cross(p, g + 1, e * 1.8f, t * 0.6f);
				for (int a = 0; a < 360; a += 90) {
					float c = (float) Math.cos(Math.toRadians(a)), n = (float) Math.sin(Math.toRadians(a)), q = e * 1.1f;
					p.line(c * q - n * 1.6f, n * q + c * 1.6f, c * q + n * 1.6f, n * q - c * 1.6f, t * 0.6f);
				}
				p.dot(0, 0, dot * 0.7f);
			}
			case 22 -> {
				for (int a = 0; a < 360; a += 90) p.tri(a, g, e, l * 0.38f + t * 0.25f);
			}
			case 23 -> {
				for (int a = 0; a < 360; a += 90) p.dot((float) Math.cos(Math.toRadians(a)) * r, (float) Math.sin(Math.toRadians(a)) * r, dot * 1.2f);
			}
			case 24 -> {
				p.arc(0, 0, r, t, 20, 70);
				p.arc(0, 0, r, t, 110, 160);
				p.arc(0, 0, r, t, 200, 250);
				p.arc(0, 0, r, t, 290, 340);
				p.dot(0, 0, dot);
			}
			case 25 -> {
				float z = r / 11f, px = 0, py = 0;
				for (int i = 0; i <= 40; i++) {
					double a = i * Math.PI / 20;
					float x = (float) (12 * Math.pow(Math.sin(a), 3)) * z, y = -(float) (10 * Math.cos(a) - 4 * Math.cos(2 * a) - 1.6 * Math.cos(3 * a) - 0.6 * Math.cos(4 * a)) * z;
					if (i > 0) p.line(px, py, x, y, t);
					px = x;
					py = y;
				}
			}
			case 26 -> {
				for (int a = 0; a < 360; a += 72) {
					double w = Math.toRadians(a - 90);
					p.arc((float) Math.cos(w) * r * 0.75f, (float) Math.sin(w) * r * 0.75f, r * 0.45f, t * 0.8f, a - 200, a + 20);
				}
				p.dot(0, 0, dot);
			}
			default -> {
				p.line(-e * 1.5f, 0, -g - 1, 0, t);
				p.line(g + 1, 0, e * 1.5f, 0, t);
				p.line(-e * 1.5f, -l * 0.35f, -e * 1.5f, l * 0.35f, t);
				p.line(e * 1.5f, -l * 0.35f, e * 1.5f, l * 0.35f, t);
				p.dot(0, 0, dot);
			}
		}
	}

	private static void cross(Pen p, float a, float b, float t) {
		p.line(-b, 0, -a, 0, t);
		p.line(a, 0, b, 0, t);
		p.line(0, -b, 0, -a, t);
		p.line(0, a, 0, b, t);
	}

	/** Dieselben Formen als Bild für den Mauszeiger, Mitte bei 0, 0. */
	public static void paint(Graphics2D g, int style, Color col) {
		ImagePen p = new ImagePen(g);
		g.scale(style == 21 ? 2.8 : style == 27 ? 3.3 : 4.2, style == 21 ? 2.8 : style == 27 ? 3.3 : 4.2);
		p.grow = 0.5f;
		g.setColor(new Color(12, 12, 18));
		shape(p, style, 2, 4, 1);
		p.grow = 0;
		g.setColor(col);
		shape(p, style, 2, 4, 1);
	}

	private abstract static class Pen {
		/** Um so viel dicker (für den dunklen Rand). */
		float grow;

		abstract void line(float x0, float y0, float x1, float y1, float t);

		abstract void arc(float x, float y, float r, float t, float d0, float d1);

		abstract void dot(float x, float y, float r);

		abstract void tri(float deg, float a, float b, float half);

		void ray(float deg, float a, float b, float t) {
			float c = (float) Math.cos(Math.toRadians(deg)), s = (float) Math.sin(Math.toRadians(deg));
			line(c * a, s * a, c * b, s * b, t);
		}

		void poly(float d0, float r0, float d1, float r1, float t) {
			double a = Math.toRadians(d0), b = Math.toRadians(d1);
			line((float) Math.cos(a) * r0, (float) Math.sin(a) * r0, (float) Math.cos(b) * r1, (float) Math.sin(b) * r1, t);
			if (grow == 0) dot((float) Math.cos(a) * r0, (float) Math.sin(a) * r0, t / 2);
		}
	}

	/** Zeichnet in ein Bild. */
	private static final class ImagePen extends Pen {
		final Graphics2D g;

		ImagePen(Graphics2D g) {
			this.g = g;
		}

		private void stroke(Shape s, float t) {
			g.setStroke(new BasicStroke(t + 2 * grow, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
			g.draw(s);
		}

		@Override
		void line(float x0, float y0, float x1, float y1, float t) {
			float l = (float) Math.hypot(x1 - x0, y1 - y0);
			if (l < 0.001f) return;
			float ux = (x1 - x0) / l * grow, uy = (y1 - y0) / l * grow;
			stroke(new Line2D.Float(x0 - ux, y0 - uy, x1 + ux, y1 + uy), t);
			// kurze Stücke gehören zu einer Kurve: runde Enden schließen die Lücken
			if (l < 1.2f) {
				dot(x0, y0, t / 2);
				dot(x1, y1, t / 2);
			}
		}

		@Override
		void arc(float x, float y, float r, float t, float d0, float d1) {
			float add = d1 - d0 >= 360 ? 0 : (float) Math.toDegrees(grow / r);
			stroke(new Arc2D.Float(x - r, y - r, 2 * r, 2 * r, -d0 + add, d0 - d1 - 2 * add, Arc2D.OPEN), t);
		}

		@Override
		void dot(float x, float y, float r) {
			r += grow;
			g.fill(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r));
		}

		@Override
		void tri(float deg, float a, float b, float half) {
			float c = (float) Math.cos(Math.toRadians(deg)), s = (float) Math.sin(Math.toRadians(deg));
			a -= grow * 1.6f;
			b += grow;
			half += grow * 1.6f;
			Path2D p = new Path2D.Float();
			p.moveTo(c * a, s * a);
			p.lineTo(c * b - s * half, s * b + c * half);
			p.lineTo(c * b + s * half, s * b - c * half);
			p.closePath();
			g.fill(p);
		}
	}

	/** Zeichnet in ein einziges Sammel-Element; schräge Kanten laufen weich aus. */
	private static final class GamePen extends Pen {
		final Quads q;
		final float cx, cy, z, soft;
		int col;

		GamePen(DrawContext c, float cx, float cy, float z) {
			q = new Quads(c, Ui.CIRCLE);
			this.cx = cx;
			this.cy = cy;
			this.z = z;
			var m = c.getMatrices();
			soft = 1f / Math.max(0.5f, MinecraftClient.getInstance().getWindow().getScaleFactor() * (float) Math.hypot(m.m00, m.m01));
		}

		private void quad(float ax, float ay, int ac, float bx, float by, int bc, float dx, float dy, int dc, float ex, float ey, int ec) {
			q.free(ax, ay, .5f, .5f, ac, bx, by, .5f, .5f, bc, dx, dy, .5f, .5f, dc, ex, ey, .5f, .5f, ec);
		}

		@Override
		void line(float x0, float y0, float x1, float y1, float t) {
			float ax = cx + x0 * z, ay = cy + y0 * z, bx = cx + x1 * z, by = cy + y1 * z, len = (float) Math.hypot(bx - ax, by - ay);
			if (len < 0.01f) return;
			float ux = (bx - ax) / len, uy = (by - ay) / len, h = t * z / 2 + grow, nx = -uy, ny = ux;
			ax -= ux * grow;
			ay -= uy * grow;
			bx += ux * grow;
			by += uy * grow;
			boolean straight = Math.abs(ux) < 0.001f || Math.abs(uy) < 0.001f;
			float in = straight ? h : Math.max(0, h - soft / 2);
			quad(ax + nx * in, ay + ny * in, col, bx + nx * in, by + ny * in, col, bx - nx * in, by - ny * in, col, ax - nx * in, ay - ny * in, col);
			if (straight) return;
			float o = in + soft;
			int no = col & 0xFFFFFF;
			for (int s = -1; s < 2; s += 2)
				quad(ax + nx * in * s, ay + ny * in * s, col, bx + nx * in * s, by + ny * in * s, col, bx + nx * o * s, by + ny * o * s, no, ax + nx * o * s, ay + ny * o * s, no);
		}

		@Override
		void arc(float x, float y, float r, float t, float d0, float d1) {
			int n = Math.max(6, Math.round(Math.abs(d1 - d0) / 9));
			float h = t * z / 2 + grow, mid = r * z, i0 = Math.max(0, mid - h), o0 = mid + h, add = d1 - d0 >= 360 ? 0 : (float) Math.toDegrees(grow / Math.max(1, mid));
			float ox = cx + x * z, oy = cy + y * z;
			int no = col & 0xFFFFFF;
			for (int i = 0; i < n; i++) {
				double a = Math.toRadians(d0 - add + (d1 - d0 + 2 * add) * i / n), b = Math.toRadians(d0 - add + (d1 - d0 + 2 * add) * (i + 1) / n);
				float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb = (float) Math.cos(b), sb = (float) Math.sin(b);
				seg(ox, oy, ca, sa, cb, sb, i0, o0, col, col);
				seg(ox, oy, ca, sa, cb, sb, o0, o0 + soft, col, no);
				if (i0 > soft) seg(ox, oy, ca, sa, cb, sb, i0 - soft, i0, no, col);
			}
		}

		private void seg(float ox, float oy, float ca, float sa, float cb, float sb, float r0, float r1, int c0, int c1) {
			quad(ox + ca * r0, oy + sa * r0, c0, ox + cb * r0, oy + sb * r0, c0, ox + cb * r1, oy + sb * r1, c1, ox + ca * r1, oy + sa * r1, c1);
		}

		@Override
		void dot(float x, float y, float r) {
			float R = r * z + grow, ox = cx + x * z, oy = cy + y * z;
			q.rect(ox - R, oy - R, 2 * R, 2 * R, 0, 0, 1, 1, col, col);
		}

		@Override
		void tri(float deg, float a, float b, float half) {
			float c = (float) Math.cos(Math.toRadians(deg)), s = (float) Math.sin(Math.toRadians(deg)), A = a * z - grow * 1.6f, B = b * z + grow, H = half * z + grow * 1.6f;
			quad(cx + c * A, cy + s * A, col, cx + c * B - s * H, cy + s * B + c * H, col, cx + c * B, cy + s * B, col, cx + c * B + s * H, cy + s * B - c * H, col);
		}
	}
}
