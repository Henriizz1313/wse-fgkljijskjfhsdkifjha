package net.henrysmod.gui;

import net.henrysmod.Models;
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
import java.util.List;
import java.util.Map;

/**
 * Kleine 3D-Vorschau für Menü-Karten: rendert Block-Modelle per Software (mit Tiefenpuffer) aus 16 Blickwinkeln
 * in eine Textur. Im Menü wird dann das passende Bild gezeigt, so dreht sich das Modell.
 */
public final class IsoIcon {
	private static final int S = 64, FRAMES = 16;
	private static final Map<String, Identifier> CACHE = new HashMap<>();
	private static int counter;

	private IsoIcon() {
	}

	/** Zeichnet das Modell gedreht in das Quadrat (x, y, size). */
	public static void draw(DrawContext c, String key, List<Models.Box> boxes, int x, int y, int size) {
		Identifier id = CACHE.computeIfAbsent(key, k -> build(boxes));
		if (id == null) return;
		int frame = (int) ((Util.getMeasuringTimeMs() / 110L) % FRAMES);
		c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, (float) (frame * S), 0f, size, size, S, S, S * FRAMES, S);
	}

	private static Identifier build(List<Models.Box> boxes) {
		try {
			if (boxes == null || boxes.isEmpty()) return null;
			float minX = 1e9f, minY = 1e9f, minZ = 1e9f, maxX = -1e9f, maxY = -1e9f, maxZ = -1e9f;
			for (Models.Box b : boxes) {
				minX = Math.min(minX, b.x0());
				minY = Math.min(minY, b.y0());
				minZ = Math.min(minZ, b.z0());
				maxX = Math.max(maxX, b.x1());
				maxY = Math.max(maxY, b.y1());
				maxZ = Math.max(maxZ, b.z1());
			}
			float cx = (minX + maxX) / 2, cy = (minY + maxY) / 2, cz = (minZ + maxZ) / 2;
			float rad = 0;
			for (Models.Box b : boxes)
				for (float px : new float[]{b.x0(), b.x1()})
					for (float py : new float[]{b.y0(), b.y1()})
						for (float pz : new float[]{b.z0(), b.z1()})
							rad = Math.max(rad, (float) Math.sqrt((px - cx) * (px - cx) + (py - cy) * (py - cy) + (pz - cz) * (pz - cz)));
			float scale = (S * 0.46f) / Math.max(0.5f, rad);
			BufferedImage img = new BufferedImage(S * FRAMES, S, BufferedImage.TYPE_INT_ARGB);
			for (int f = 0; f < FRAMES; f++) {
				float[] zb = new float[S * S];
				java.util.Arrays.fill(zb, Float.MAX_VALUE);
				double yaw = f * Math.PI * 2 / FRAMES + 0.6;
				float cyw = (float) Math.cos(yaw), syw = (float) Math.sin(yaw);
				float cp = (float) Math.cos(Math.toRadians(28)), sp = (float) Math.sin(Math.toRadians(28));
				for (Models.Box b : boxes) {
					float[][] corners = new float[8][];
					int i = 0;
					for (float px : new float[]{b.x0(), b.x1()})
						for (float py : new float[]{b.y0(), b.y1()})
							for (float pz : new float[]{b.z0(), b.z1()}) {
								float x = px - cx, y = py - cy, z = pz - cz;
								float rx = x * cyw - z * syw, rz = x * syw + z * cyw;
								float sx = S / 2f + rx * scale;
								float sy = S / 2f + (y * cp - rz * sp) * scale;
								float depth = rz * cp + y * sp;
								corners[i++] = new float[]{sx, sy, depth};
							}
					// Flächen: Indizes (x, y, z als Bits 4, 2, 1), Helligkeit
					int[][] faces = {{0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}, {0, 1, 3, 2}, {4, 5, 7, 6}};
					float[] shade = {1f, 0.55f, 0.85f, 0.85f, 0.72f, 0.72f};
					for (int k = 0; k < 6; k++) {
						int col = shadeCol(b.color(), shade[k] * (b.glow() ? 1.15f : 1f));
						float[] a = corners[faces[k][0]], bb = corners[faces[k][1]], cc = corners[faces[k][2]], d = corners[faces[k][3]];
						tri(img, zb, f * S, a, bb, cc, col, b.pixel());
						tri(img, zb, f * S, a, cc, d, col, b.pixel());
					}
				}
			}
			ByteArrayOutputStream bos = new ByteArrayOutputStream();
			ImageIO.write(img, "png", bos);
			NativeImage ni = NativeImage.read(new ByteArrayInputStream(bos.toByteArray()));
			Identifier id = Identifier.of("henrysmod", "iso/i" + (counter++));
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod_iso", ni));
			return id;
		} catch (Throwable t) {
			return null;
		}
	}

	private static int shadeCol(int col, float k) {
		int r = Math.min(255, Math.round(((col >> 16) & 255) * k));
		int g = Math.min(255, Math.round(((col >> 8) & 255) * k));
		int b = Math.min(255, Math.round((col & 255) * k));
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	private static void tri(BufferedImage img, float[] zb, int ox, float[] a, float[] b, float[] c, int col, boolean pixel) {
		int x0 = Math.max(0, (int) Math.floor(Math.min(a[0], Math.min(b[0], c[0]))));
		int x1 = Math.min(S - 1, (int) Math.ceil(Math.max(a[0], Math.max(b[0], c[0]))));
		int y0 = Math.max(0, (int) Math.floor(Math.min(a[1], Math.min(b[1], c[1]))));
		int y1 = Math.min(S - 1, (int) Math.ceil(Math.max(a[1], Math.max(b[1], c[1]))));
		float area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
		if (Math.abs(area) < 1e-5f) return;
		for (int y = y0; y <= y1; y++) {
			for (int x = x0; x <= x1; x++) {
				float px = x + 0.5f, py = y + 0.5f;
				float w0 = ((b[0] - px) * (c[1] - py) - (b[1] - py) * (c[0] - px)) / area;
				float w1 = ((c[0] - px) * (a[1] - py) - (c[1] - py) * (a[0] - px)) / area;
				float w2 = 1 - w0 - w1;
				if (w0 < -0.001f || w1 < -0.001f || w2 < -0.001f) continue;
				float z = w0 * a[2] + w1 * b[2] + w2 * c[2];
				int idx = y * S + x;
				if (z >= zb[idx]) continue;
				zb[idx] = z;
				int cc = pixel ? Models.Util.jitter(col, x / 2, y / 2, ox) : col;
				img.setRGB(ox + x, y, cc);
			}
		}
	}
}
