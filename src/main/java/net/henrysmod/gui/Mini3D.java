package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Kleiner Software-Renderer für Vorschauen: texturierte, drehbare Würfel aus Pixel-Kacheln. */
public final class Mini3D {
	/** Ausschnitt einer Textur für eine Würfelseite. */
	public record Face(BufferedImage img, int u, int v, int w, int h) {
		public static Face full(BufferedImage img) {
			if (img == null) return null;
			// breite Bilder (z.B. Hotbar) ganz, hohe Bilder (Animationen untereinander) nur das erste Bild
			if (img.getWidth() >= img.getHeight()) return new Face(img, 0, 0, img.getWidth(), img.getHeight());
			return new Face(img, 0, 0, img.getWidth(), img.getWidth());
		}
	}

	// Reihenfolge: oben, unten, Süd, Nord, Ost, West
	private static final double[][] ORIGIN = {{-.5, .5, -.5}, {-.5, -.5, .5}, {-.5, .5, .5}, {.5, .5, -.5}, {.5, .5, .5}, {-.5, .5, -.5}};
	private static final double[][] U = {{1, 0, 0}, {1, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, -1}, {0, 0, 1}};
	private static final double[][] V = {{0, 0, 1}, {0, 0, -1}, {0, -1, 0}, {0, -1, 0}, {0, -1, 0}, {0, -1, 0}};
	private static final double[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};

	private static double[] rot(double x, double y, double z, double yaw, double pitch) {
		double x1 = x * Math.cos(yaw) + z * Math.sin(yaw);
		double z1 = -x * Math.sin(yaw) + z * Math.cos(yaw);
		double y2 = y * Math.cos(pitch) - z1 * Math.sin(pitch);
		double z2 = y * Math.sin(pitch) + z1 * Math.cos(pitch);
		return new double[]{x1, y2, z2};
	}

	/**
	 * Zeichnet einen Würfel. faces: 6 Einträge (oben, unten, Süd, Nord, Ost, West), null = gleiche wie oben.
	 * maxN begrenzt die Auflösung pro Seite (Leistung).
	 */
	public static void cube(DrawContext c, float cx, float cy, float size, double yaw, double pitch, Face[] faces, int maxN, float alpha) {
		List<double[]> order = new ArrayList<>();
		for (int f = 0; f < 6; f++) {
			double[] n = rot(N[f][0], N[f][1], N[f][2], yaw, pitch);
			if (n[2] <= 0.02) continue;
			double[] ctr = rot(N[f][0] * .5, N[f][1] * .5, N[f][2] * .5, yaw, pitch);
			order.add(new double[]{f, ctr[2], n[1], n[0]});
		}
		order.sort((a, b) -> Double.compare(a[1], b[1]));
		for (double[] o : order) {
			int f = (int) o[0];
			Face face = faces[f] != null ? faces[f] : faces[0];
			if (face == null) continue;
			float shade = (float) (0.62 + 0.3 * Math.max(0, o[2]) + 0.08 * o[3]);
			int n = Math.max(1, Math.min(maxN, face.w()));
			double step = face.w() / (double) n;
			float splat = size / n * 1.45f + 0.6f;
			for (int j = 0; j < n; j++) {
				for (int i = 0; i < n; i++) {
					int px = face.u() + (int) (i * step), py = face.v() + (int) (j * step * face.h() / (double) face.w());
					if (px >= face.img().getWidth() || py >= face.img().getHeight()) continue;
					int argb = face.img().getRGB(px, py);
					int a = (int) ((argb >>> 24) * alpha);
					if (a < 12) continue;
					double fu = (i + 0.5) / n, fv = (j + 0.5) / n;
					double x = ORIGIN[f][0] + U[f][0] * fu + V[f][0] * fv;
					double y = ORIGIN[f][1] + U[f][1] * fu + V[f][1] * fv;
					double z = ORIGIN[f][2] + U[f][2] * fu + V[f][2] * fv;
					double[] r = rot(x, y, z, yaw, pitch);
					float sx = cx + (float) r[0] * size, sy = cy - (float) r[1] * size;
					int rr = (int) (((argb >> 16) & 255) * shade), gg = (int) (((argb >> 8) & 255) * shade), bb = (int) ((argb & 255) * shade);
					int col = (Math.min(255, a) << 24) | (Math.min(255, rr) << 16) | (Math.min(255, gg) << 8) | Math.min(255, bb);
					int h = Math.max(1, Math.round(splat / 2));
					c.fill(Math.round(sx) - h, Math.round(sy) - h, Math.round(sx) + h, Math.round(sy) + h, col);
				}
			}
		}
	}

	/** End-Crystal: zwei Glaswürfel und Kern aus der Crystal-Textur (64x32-Layout, skaliert). */
	public static void crystal(DrawContext c, float cx, float cy, float size, double t, BufferedImage tex, int maxN) {
		if (tex == null) return;
		int k = Math.max(1, tex.getWidth() / 64);
		Face[] glass = cubeFaces(tex, 0, 0, 8 * k);
		Face[] core = cubeFaces(tex, 32 * k, 0, 8 * k);
		double spin = t * 1.6;
		double tilt = Math.toRadians(54.7);
		cube(c, cx, cy, size * 0.45f, spin * 1.3, tilt + Math.sin(t) * 0.2, core, maxN, 1f);
		cube(c, cx, cy, size * 0.62f, -spin, tilt, glass, maxN, 0.75f);
		cube(c, cx, cy, size * 0.78f, spin, tilt * 0.8, glass, maxN, 0.6f);
	}

	/** Seiten eines Minecraft-Modellwürfels aus dem UV-Layout (u, v = Ursprung, s = Seitenlänge). */
	private static Face[] cubeFaces(BufferedImage t, int u, int v, int s) {
		return new Face[]{
			new Face(t, u + s, v, s, s), new Face(t, u + 2 * s, v, s, s),
			new Face(t, u + s, v + s, s, s), new Face(t, u + 3 * s, v + s, s, s),
			new Face(t, u + 2 * s, v + s, s, s), new Face(t, u, v + s, s, s)};
	}
}
