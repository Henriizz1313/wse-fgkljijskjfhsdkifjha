package net.henrysmod;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.awt.image.BufferedImage;

/** Crystal Glow: End Crystals leuchten auch im Dunkeln und haben einen weichen Schein in ihrer eigenen Farbe. */
public final class CrystalGlow {
	private static final Identifier GLOW = Identifier.of("henrysmod", "textures/gui/glow.png");
	private static int color = 0xC77BFF;
	private static long checked = -100000;

	private CrystalGlow() {
	}

	/** Stärke 0..1 (0 = aus). */
	public static float strength() {
		return Config.on("textures") ? Math.max(0, Math.min(100, Config.get().crystalGlow)) / 100f : 0f;
	}

	/** Blocklicht anheben, damit der Crystal im Dunkeln hell bleibt. */
	public static int light(int light, float k) {
		int block = light >> 4 & 15, sky = light >> 20 & 15;
		return Math.max(block, Math.round(15 * k)) << 4 | sky << 20;
	}

	/** Farbe des Kerns der aktiven Crystal-Textur (kräftige Pixel zählen mehr). */
	private static int color() {
		long now = Util.getMeasuringTimeMs();
		if (now - checked < 10000) return color;
		checked = now;
		BufferedImage t = Textures.effective("entity/end_crystal/end_crystal");
		if (t == null) return color;
		int w = t.getWidth(), h = t.getHeight(), step = Math.max(1, w / 128);
		double r = 0, g = 0, b = 0, n = 0;
		for (int y = 0; y < h / 2; y += step)
			for (int x = w / 2; x < w; x += step) {
				int p = t.getRGB(x, y);
				if (p >>> 24 < 128) continue;
				int pr = p >> 16 & 255, pg = p >> 8 & 255, pb = p & 255, max = Math.max(pr, Math.max(pg, pb));
				double q = 4 + (max - Math.min(pr, Math.min(pg, pb))) * max / 255.0;
				r += pr * q;
				g += pg * q;
				b += pb * q;
				n += q;
			}
		if (n > 0) {
			double max = Math.max(1, Math.max(r, Math.max(g, b)) / n), k = 255 / max / n;
			color = (int) (r * k) << 16 | (int) (g * k) << 8 | (int) (b * k);
		}
		return color;
	}

	/** Schein hinter dem Crystal; y = Höhe der Mitte über dem Entity. */
	public static void halo(MatrixStack m, OrderedRenderCommandQueue q, CameraRenderState cam, float y, float k) {
		int rgb = color();
		m.push();
		m.translate(0f, y, 0f);
		m.multiply(cam.orientation);
		quad(m, q, 1.9f, (int) (150 * k) << 24 | rgb);
		quad(m, q, 1.05f, (int) (120 * k) << 24 | rgb);
		m.pop();
	}

	private static void quad(MatrixStack m, OrderedRenderCommandQueue q, float r, int col) {
		q.getBatchingQueue(1).submitCustom(m, RenderLayers.eyes(GLOW), (e, vc) -> {
			float[][] v = {{-r, r, 0, 0}, {-r, -r, 0, 1}, {r, -r, 1, 1}, {r, r, 1, 0}};
			for (float[] p : v) vc.vertex(e, p[0], p[1], 0).color(col).texture(p[2], p[3]).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(e, 0, 1, 0);
		});
	}
}
