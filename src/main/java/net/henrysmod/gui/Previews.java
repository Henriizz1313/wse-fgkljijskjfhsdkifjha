package net.henrysmod.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Scharfe Vorschauen: die Texturen werden als echte GPU-Texturen gezeichnet (wie im Spiel, Pixel bleiben knackig).
 * Blöcke als Würfel in Inventar-Ansicht, Items flach, End Crystal als stiller Kristall. Nichts dreht oder schwebt.
 */
public final class Previews {
	public static final int CRYSTAL = 0, BLOCK = 1, ITEM = 2;

	private record Tex(Identifier id, int w, int h) {}

	private static final Map<BufferedImage, Tex> TEX = new IdentityHashMap<>();
	private static final Tex NONE = new Tex(null, 0, 0);
	private static int counter;

	private Previews() {
	}

	/** Hochauflösende Vorschau: weich skaliert statt mit Pixel-Flimmern. */
	private static final class Smooth extends NativeImageBackedTexture {
		Smooth(NativeImage ni) {
			super(() -> "henrysmod_preview", ni);
			sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().get(com.mojang.blaze3d.textures.FilterMode.LINEAR);
		}
	}

	/** Rechnet im Hintergrund; das zuletzt Angefragte zuerst (= das, was gerade zu sehen ist). */
	private static final ThreadPoolExecutor WORKER = new ThreadPoolExecutor(2, 2, 1, TimeUnit.MINUTES, new LinkedBlockingDeque<>() {
		@Override
		public boolean offer(Runnable r) {
			return offerFirst(r);
		}
	}, r -> {
		Thread t = new Thread(r, "HENRIIZZ-Styles");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});
	private static final Map<Object, Boolean> PENDING = new ConcurrentHashMap<>();
	private static final Map<BufferedImage, NativeImage> READY = Collections.synchronizedMap(new IdentityHashMap<>());
	private static final Map<BufferedImage, Boolean> ASKED = Collections.synchronizedMap(new IdentityHashMap<>());
	/** So viele neue Texturen dürfen in diesem Bild noch zur Grafikkarte. */
	public static int uploads;

	/** Etwas im Hintergrund erledigen, pro Schlüssel nur einmal gleichzeitig. */
	public static void later(Object key, Runnable r) {
		if (PENDING.putIfAbsent(key, true) != null) return;
		WORKER.execute(() -> {
			try {
				r.run();
			} catch (Throwable t) {
				org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Vorschau {} geht nicht", key, t);
			} finally {
				PENDING.remove(key);
			}
		});
	}

	static NativeImage toNative(BufferedImage img) {
		int w = img.getWidth(), h = img.getHeight();
		int[] px = img.getRGB(0, 0, w, h, null, 0, w);
		NativeImage ni = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) ni.setColorArgb(x, y, px[y * w + x]);
		return ni;
	}

	/** Weich skalierte Textur aus einem fertigen Bild. */
	static NativeImageBackedTexture smooth(NativeImage ni) {
		return new Smooth(ni);
	}

	private static Tex tex(BufferedImage img) {
		if (img == null) return NONE;
		Tex t = TEX.get(img);
		if (t != null) return t;
		NativeImage ni = uploads > 0 ? READY.remove(img) : null;
		if (ni == null) {
			if (ASKED.putIfAbsent(img, true) == null) WORKER.execute(() -> READY.put(img, toNative(img)));
			return NONE;
		}
		uploads--;
		Identifier id = Identifier.of("henrysmod", "preview/t" + (counter++));
		MinecraftClient.getInstance().getTextureManager().registerTexture(id, img.getWidth() >= 64 ? new Smooth(ni) : new NativeImageBackedTexture(() -> "henrysmod_preview", ni));
		t = new Tex(id, img.getWidth(), img.getHeight());
		TEX.put(img, t);
		return t;
	}

	/** Alle hochgeladenen Vorschau-Texturen freigeben. */
	public static void clear() {
		for (Tex t : TEX.values()) {
			if (t.id() != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(t.id());
		}
		TEX.clear();
		ASKED.clear();
		synchronized (READY) {
			for (NativeImage n : READY.values()) n.close();
			READY.clear();
		}
	}

	/** Zeichnet einen Texturausschnitt auf ein Parallelogramm (p0 = oben links, p1 = oben rechts, p3 = unten links). */
	private static void face(DrawContext c, Mini3D.Face f, float[] p0, float[] p1, float[] p3, float shade, float alpha) {
		if (f == null) return;
		Tex t = tex(f.img());
		if (t.id() == null) return;
		int sh = Math.round(Math.max(0, Math.min(1, shade)) * 255);
		int col = (Math.round(alpha * 255) << 24) | (sh << 16) | (sh << 8) | sh;
		c.getMatrices().pushMatrix();
		c.getMatrices().mul(new Matrix3x2f(p1[0] - p0[0], p1[1] - p0[1], p3[0] - p0[0], p3[1] - p0[1], p0[0], p0[1]));
		c.drawTexture(RenderPipelines.GUI_TEXTURED, t.id(), 0, 0, f.u(), f.v(), 1, 1, f.w(), f.h(), t.w(), t.h(), col);
		c.getMatrices().popMatrix();
	}

	// Würfelseiten: oben, unten, Süd, Nord, Ost, West
	private static final double[][] ORIGIN = {{-.5, .5, -.5}, {-.5, -.5, .5}, {-.5, .5, .5}, {.5, .5, -.5}, {.5, .5, .5}, {-.5, .5, -.5}};
	private static final double[][] U = {{1, 0, 0}, {1, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, -1}, {0, 0, 1}};
	private static final double[][] V = {{0, 0, 1}, {0, 0, -1}, {0, -1, 0}, {0, -1, 0}, {0, -1, 0}, {0, -1, 0}};
	private static final double[][] N = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};

	private static double[] rot(double x, double y, double z, double yaw, double pitch) {
		double x1 = x * Math.cos(yaw) + z * Math.sin(yaw);
		double z1 = -x * Math.sin(yaw) + z * Math.cos(yaw);
		return new double[]{x1, y * Math.cos(pitch) - z1 * Math.sin(pitch), y * Math.sin(pitch) + z1 * Math.cos(pitch)};
	}

	/** Würfel in Parallelprojektion; Licht wie im Spiel (oben hell, Seiten dunkler). */
	private static void cube(DrawContext c, float cx, float cy, float size, double yaw, double pitch, Mini3D.Face[] faces, float alpha) {
		java.util.List<double[]> order = new java.util.ArrayList<>();
		for (int f = 0; f < 6; f++) {
			double[] n = rot(N[f][0], N[f][1], N[f][2], yaw, pitch);
			if (n[2] <= 0.01) continue;
			order.add(new double[]{f, n[2], N[f][1], N[f][0], N[f][2]});
		}
		order.sort((a, b) -> Double.compare(a[1], b[1]));
		for (double[] o : order) {
			int f = (int) o[0];
			Mini3D.Face face = faces[f] != null ? faces[f] : faces[0];
			float[][] p = new float[3][];
			double[][] uv = {{0, 0}, {1, 0}, {0, 1}};
			for (int k = 0; k < 3; k++) {
				double x = ORIGIN[f][0] + U[f][0] * uv[k][0] + V[f][0] * uv[k][1];
				double y = ORIGIN[f][1] + U[f][1] * uv[k][0] + V[f][1] * uv[k][1];
				double z = ORIGIN[f][2] + U[f][2] * uv[k][0] + V[f][2] * uv[k][1];
				double[] q = rot(x, y, z, yaw, pitch);
				p[k] = new float[]{cx + (float) q[0] * size, cy - (float) q[1] * size};
			}
			float shade = o[2] > 0.5 ? 1f : Math.abs(o[3]) > 0.5 ? 0.6f : 0.8f;
			face(c, face, p[0], p[1], p[2], shade, alpha);
		}
	}

	private static Mini3D.Face[] crystalFaces(BufferedImage t, int u) {
		int k = Math.max(1, t.getWidth() / 64), s = 8 * k, uu = u * k;
		return new Mini3D.Face[]{
			new Mini3D.Face(t, uu + s, 0, s, s), new Mini3D.Face(t, uu + 2 * s, 0, s, s),
			new Mini3D.Face(t, uu + s, s, s, s), new Mini3D.Face(t, uu + 3 * s, s, s, s),
			new Mini3D.Face(t, uu + 2 * s, s, s, s), new Mini3D.Face(t, uu, s, s, s)};
	}

	/** Zeit in Sekunden für eine leichte Drehung (negativ = still). */
	public static double spin = -1;

	/** Zeichnet die Vorschau (still, scharf) in das Feld x, y, w, h. */
	public static void draw(DrawContext c, String key, int type, Mini3D.Face[] faces, Mini3D.Face[] base, BufferedImage crystal,
							int x, int y, int w, int h) {
		float cx = x + w / 2f, cy = y + h / 2f, unit = Math.min(w, h);
		double yaw = Math.toRadians(45), pitch = Math.toRadians(30);
		if (type == CRYSTAL) {
			if (crystal == null) return;
			Mini3D.Face[] glass = crystalFaces(crystal, 0), core = crystalFaces(crystal, 32);
			double tilt = Math.toRadians(54.7);
			double s = spin < 0 ? 0 : spin;
			float bob = spin < 0 ? 0 : (float) Math.sin(s * 1.6) * unit * 0.025f;
			cube(c, cx, cy + bob, unit * 0.28f, Math.toRadians(45) - s * 1.1, tilt, core, 1f);
			cube(c, cx, cy + bob, unit * 0.40f, Math.toRadians(20) + s * 0.7, tilt, glass, 0.75f);
			cube(c, cx, cy + bob, unit * 0.52f, Math.toRadians(70) - s * 0.45, tilt * 0.8, glass, 0.6f);
		} else if (type == BLOCK) {
			if (faces == null) return;
			double sway = spin < 0 ? 0 : Math.sin(spin * 0.8) * 0.35;
			cube(c, cx, cy + unit * 0.02f, unit * 0.5f, yaw + sway, pitch, faces, 1f);
		} else if (faces != null && faces[0] != null) {
			Mini3D.Face f0 = faces[0];
			float half = unit * 0.4f;
			float hw = f0.h() > f0.w() ? half * f0.w() / f0.h() : half, hh = f0.w() > f0.h() ? half * f0.h() / f0.w() : half;
			if (spin >= 0) {
				// leichtes Hin- und Herdrehen um die senkrechte Achse, dazu sanftes Schweben
				double a = Math.sin(spin * 0.9) * 0.5;
				float k = (float) Math.cos(a), sh = (float) Math.sin(a) * hh * 0.12f, bob = (float) Math.sin(spin * 1.7) * unit * 0.02f;
				face(c, f0, new float[]{cx - hw * k, cy - hh + sh + bob}, new float[]{cx + hw * k, cy - hh - sh + bob}, new float[]{cx - hw * k, cy + hh + sh + bob}, 1f, 1f);
			} else
				face(c, f0, new float[]{cx - hw, cy - hh}, new float[]{cx + hw, cy - hh}, new float[]{cx - hw, cy + hh}, 1f, 1f);
		}
	}
}
