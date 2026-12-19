package net.henrysmod.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Vorberechnete, glatte 3D-Vorschauen: einmal im Hintergrund gerendert (mit Kantenglättung),
 * dann als Textur hochgeladen und pro Bild nur noch mit einem einzigen Zeichenaufruf gezeigt.
 */
public final class Previews {
	public static final int CRYSTAL = 0, BLOCK = 1, ITEM = 2;
	private static final int FRAMES = 40;
	private static final double LOOP_SEC = 4.0;

	private record Sheet(Identifier id, int w, int h) {}

	private record Done(String key, int w, int h, int[] data) {}

	private static final Map<String, Object> SHEETS = new HashMap<>();
	private static final Object PENDING = new Object();
	private static final ConcurrentLinkedQueue<Done> DONE = new ConcurrentLinkedQueue<>();
	private static final ExecutorService EX = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "henrys-previews");
		t.setDaemon(true);
		return t;
	});
	private static int counter;

	/** Zeichnet die Vorschau; beim ersten Mal wird sie im Hintergrund erstellt. */
	public static void draw(DrawContext c, String key, int type, Mini3D.Face[] faces, Mini3D.Face[] base, BufferedImage crystal,
							int x, int y, int w, int h) {
		uploadOne();
		Object o = SHEETS.get(key);
		if (o == null) {
			SHEETS.put(key, PENDING);
			EX.submit(() -> {
				try {
					DONE.add(new Done(key, w, h, render(type, faces, base, crystal, w, h)));
				} catch (Throwable ignored) {
				}
			});
			return;
		}
		if (!(o instanceof Sheet s)) return;
		int frame = (int) ((Util.getMeasuringTimeMs() / 1000.0 / LOOP_SEC * FRAMES) % FRAMES);
		c.drawTexture(RenderPipelines.GUI_TEXTURED, s.id(), x, y, 0f, (float) (frame * s.h()), s.w(), s.h(), s.w(), s.h() * FRAMES);
	}

	private static void uploadOne() {
		Done d = DONE.poll();
		if (d == null) return;
		try {
			BufferedImage img = new BufferedImage(d.w(), d.h() * FRAMES, BufferedImage.TYPE_INT_ARGB);
			img.setRGB(0, 0, d.w(), d.h() * FRAMES, d.data(), 0, d.w());
			ByteArrayOutputStream bos = new ByteArrayOutputStream();
			ImageIO.write(img, "png", bos);
			NativeImage ni = NativeImage.read(new ByteArrayInputStream(bos.toByteArray()));
			Identifier id = Identifier.of("henrysmod", "preview/p" + (counter++));
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod_preview", ni));
			SHEETS.put(d.key(), new Sheet(id, d.w(), d.h()));
		} catch (Throwable t) {
			SHEETS.remove(d.key());
		}
	}

	/** Alle Vorschauen freigeben (z.B. beim Wechsel der Kategorie oder nach dem Anwenden). */
	public static void clear() {
		for (Object o : SHEETS.values()) {
			if (o instanceof Sheet s) MinecraftClient.getInstance().getTextureManager().destroyTexture(s.id());
		}
		SHEETS.clear();
		DONE.clear();
	}

	// ---------- Software-Rendering ----------
	private static final double[][] ORIGIN = {{-.5, .5, -.5}, {-.5, -.5, .5}, {-.5, .5, .5}, {.5, .5, -.5}, {.5, .5, .5}, {-.5, .5, -.5}};
	private static final double[][] U = {{1, 0, 0}, {1, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, -1}, {0, 0, 1}};
	private static final double[][] V = {{0, 0, 1}, {0, 0, -1}, {0, -1, 0}, {0, -1, 0}, {0, -1, 0}, {0, -1, 0}};
	private static final double[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};

	private static double[] rot(double x, double y, double z, double yaw, double pitch) {
		double x1 = x * Math.cos(yaw) + z * Math.sin(yaw);
		double z1 = -x * Math.sin(yaw) + z * Math.cos(yaw);
		return new double[]{x1, y * Math.cos(pitch) - z1 * Math.sin(pitch), y * Math.sin(pitch) + z1 * Math.cos(pitch)};
	}

	private static void cube(Raster r, double cx, double cy, double size, double yaw, double pitch, Mini3D.Face[] faces, float alpha) {
		java.util.List<double[]> order = new java.util.ArrayList<>();
		for (int f = 0; f < 6; f++) {
			double[] n = rot(N[f][0], N[f][1], N[f][2], yaw, pitch);
			if (n[2] <= 0.01) continue;
			order.add(new double[]{f, n[2], n[1], n[0]});
		}
		order.sort((a, b) -> Double.compare(a[1], b[1]));
		for (double[] o : order) {
			int f = (int) o[0];
			Mini3D.Face face = faces[f] != null ? faces[f] : faces[0];
			double[][] p = new double[4][];
			double[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
			for (int k = 0; k < 4; k++) {
				double x = ORIGIN[f][0] + U[f][0] * uv[k][0] + V[f][0] * uv[k][1];
				double y = ORIGIN[f][1] + U[f][1] * uv[k][0] + V[f][1] * uv[k][1];
				double z = ORIGIN[f][2] + U[f][2] * uv[k][0] + V[f][2] * uv[k][1];
				double[] q = rot(x, y, z, yaw, pitch);
				p[k] = new double[]{cx + q[0] * size, cy - q[1] * size};
			}
			float shade = (float) (0.62 + 0.3 * Math.max(0, o[2]) + 0.08 * o[3]);
			r.quad(p, face, shade, alpha);
		}
	}

	private static Mini3D.Face[] crystalFaces(BufferedImage t, int u) {
		int k = Math.max(1, t.getWidth() / 64), s = 8 * k, uu = u * k;
		return new Mini3D.Face[]{
			new Mini3D.Face(t, uu + s, 0, s, s), new Mini3D.Face(t, uu + 2 * s, 0, s, s),
			new Mini3D.Face(t, uu + s, s, s, s), new Mini3D.Face(t, uu + 3 * s, s, s, s),
			new Mini3D.Face(t, uu + 2 * s, s, s, s), new Mini3D.Face(t, uu, s, s, s)};
	}

	private static int[] render(int type, Mini3D.Face[] faces, Mini3D.Face[] base, BufferedImage crystal, int w, int h) {
		int[] out = new int[w * h * FRAMES];
		Mini3D.Face[] glass = crystal != null ? crystalFaces(crystal, 0) : null;
		Mini3D.Face[] core = crystal != null ? crystalFaces(crystal, 32) : null;
		for (int fr = 0; fr < FRAMES; fr++) {
			double t = fr / (double) FRAMES;
			double ang = t * Math.PI * 2;
			Raster r = new Raster(w * 2, h * 2);
			double cx = w, floor = h * 2 * 0.80, unit = Math.min(w, h) * 2 * 0.30;
			if (type == CRYSTAL) {
				if (base != null) cube(r, cx, floor - unit * 0.48, unit * 0.95, Math.toRadians(45), Math.toRadians(28), base, 1f);
				if (glass != null) {
					double bob = Math.sin(ang) * unit * 0.12;
					double cyc = floor - unit * 1.75 + bob, tilt = Math.toRadians(54.7);
					cube(r, cx, cyc, unit * 0.45, ang * 2, tilt, core, 1f);
					cube(r, cx, cyc, unit * 0.62, -ang, tilt, glass, 0.7f);
					cube(r, cx, cyc, unit * 0.80, ang, tilt * 0.8, glass, 0.55f);
				}
			} else if (type == BLOCK) {
				cube(r, cx, floor - unit * 0.9, unit * 1.25, ang, Math.toRadians(26), faces, 1f);
			} else if (faces != null && faces[0] != null) {
				// Items drehen sich nicht (nur volle Blöcke), sie schweben nur leicht auf und ab
				double bob = Math.sin(ang) * unit * 0.08;
				double half = unit * 0.85, cy = floor - half - unit * 0.15 + bob;
				Mini3D.Face f0 = faces[0];
				double hw = f0.h() > f0.w() ? half * f0.w() / f0.h() : half, hh = f0.w() > f0.h() ? half * f0.h() / f0.w() : half;
				double[][] p = {{cx - hw, cy - hh}, {cx + hw, cy - hh}, {cx + hw, cy + hh}, {cx - hw, cy + hh}};
				r.quad(p, f0, 1f, 1f);
			}
			int[] small = r.downsample();
			System.arraycopy(small, 0, out, fr * w * h, w * h);
		}
		return out;
	}
}
