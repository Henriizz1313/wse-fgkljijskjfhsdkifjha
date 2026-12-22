package net.henrysmod.gui;

import net.henrysmod.Textures;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Kleiner Skin (Vorderansicht) mit dem laufenden Enchanting-Glint aus einem bestimmten Pack. */
public final class GlintPreview {
	private record Glint(Identifier id, int w, int h) {}

	private static final Map<String, Glint> CACHE = new HashMap<>();
	private static final Glint NONE = new Glint(null, 0, 0);
	private static final Map<String, NativeImage> READY = new java.util.concurrent.ConcurrentHashMap<>();
	private static int counter;

	private GlintPreview() {
	}

	/** Glint-Bild des Packs als Textur: 2x2 gekachelt, Helligkeit wird zu Deckkraft (wirkt wie das additive Leuchten im Spiel). */
	private static Glint glint(String pack, String path) {
		String key = pack + "|" + path;
		Glint g = CACHE.get(key);
		if (g != null) return g;
		NativeImage ready = READY.remove(key);
		if (ready != null) {
			Identifier id = Identifier.of("henrysmod", "glint/g" + (counter++));
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod_glint", ready));
			CACHE.put(key, g = new Glint(id, ready.getWidth() / 2, ready.getHeight() / 2));
			return g;
		}
		Previews.later("glint|" + key, () -> {
			NativeImage ni = make(pack, path);
			if (ni != null) READY.put(key, ni);
		});
		return NONE;
	}

	private static NativeImage make(String pack, String path) {
		try {
			BufferedImage src = Textures.image(pack, path);
			if (src == null) src = Textures.effectiveCached(path);
			if (src != null) {
				int w = src.getWidth(), h = src.getHeight();
				BufferedImage out = new BufferedImage(w * 2, h * 2, BufferedImage.TYPE_INT_ARGB);
				for (int y = 0; y < h; y++) {
					for (int x = 0; x < w; x++) {
						int p = src.getRGB(x, y);
						int a0 = (p >>> 24) & 0xFF, r = (p >> 16) & 0xFF, gr = (p >> 8) & 0xFF, b = p & 0xFF;
						int mx = Math.max(r, Math.max(gr, b));
						int a = mx * a0 / 255;
						int nr = mx > 0 ? r * 255 / mx : 0, ng = mx > 0 ? gr * 255 / mx : 0, nb = mx > 0 ? b * 255 / mx : 0;
						int q = (a << 24) | (nr << 16) | (ng << 8) | nb;
						out.setRGB(x, y, q);
						out.setRGB(x + w, y, q);
						out.setRGB(x, y + h, q);
						out.setRGB(x + w, y + h, q);
					}
				}
				return Previews.toNative(out);
			}
		} catch (Throwable ignored) {
		}
		return null;
	}

	public static void clear() {
		for (Glint g : CACHE.values()) {
			if (g.id() != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(g.id());
		}
		CACHE.clear();
	}

	private static Identifier skin() {
		MinecraftClient mc = MinecraftClient.getInstance();
		net.minecraft.entity.player.SkinTextures st = mc.player != null ? mc.player.getSkin()
			: net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(mc.getSession().getUuidOrNull());
		return st.body().texturePath();
	}

	// Teile der Vorderansicht: {u, v, breite, höhe, x, y} in Skin-Pixeln (Figur ist 16 x 32 groß)
	private static final int[][] PARTS = {
		{8, 8, 8, 8, 4, 0},     // Kopf
		{20, 20, 8, 12, 4, 8},  // Körper
		{44, 20, 4, 12, 0, 8},  // rechter Arm
		{36, 52, 4, 12, 12, 8}, // linker Arm
		{4, 20, 4, 12, 4, 20},  // rechtes Bein
		{20, 52, 4, 12, 8, 20}, // linkes Bein
	};
	private static final int[][] OVERLAY = {
		{40, 8, 8, 8, 4, 0}, {20, 36, 8, 12, 4, 8}, {44, 36, 4, 12, 0, 8}, {52, 52, 4, 12, 12, 8}, {4, 36, 4, 12, 4, 20}, {4, 52, 4, 12, 8, 20},
	};

	/** Zeichnet den Mini-Skin mittig in das Rechteck (x, y, w, h). */
	public static void draw(DrawContext c, String pack, String glintPath, int x, int y, int w, int h) {
		int k = Math.max(1, Math.min(w / 16, h / 32));
		int ox = x + (w - 16 * k) / 2, oy = y + (h - 32 * k) / 2;
		// leichtes Auf und Ab
		oy += (int) Math.round(Math.sin(Util.getMeasuringTimeMs() / 600.0) * k * 0.5);
		Ui.rrad(c, ox + 2 * k, oy + 32 * k - 1, 12 * k, Math.max(2, k), Math.max(1, k / 2), 0x55000000);
		Identifier sk;
		try {
			sk = skin();
		} catch (Throwable t) {
			sk = null;
		}
		if (sk != null) {
			for (int[] p : PARTS) part(c, sk, p, ox, oy, k);
			for (int[] p : OVERLAY) part(c, sk, p, ox, oy, k);
		}
		Glint g = glint(pack, glintPath);
		if (g.id() == null) return;
		double t = Util.getMeasuringTimeMs() / 1000.0;
		float perPx = g.w() / (20f * k);
		float su = (float) ((t * 0.12 % 1.0) * g.w()), sv = (float) ((t * 0.07 % 1.0) * g.h());
		for (int[] p : PARTS) {
			int px = ox + p[4] * k, py = oy + p[5] * k, pw = p[2] * k, ph = p[3] * k;
			float u = (su + p[4] * k * perPx) % g.w(), v = (sv + p[5] * k * perPx) % g.h();
			int rw = Math.max(1, Math.round(pw * perPx)), rh = Math.max(1, Math.round(ph * perPx));
			c.drawTexture(RenderPipelines.GUI_TEXTURED, g.id(), px, py, u, v, pw, ph, rw, rh, g.w() * 2, g.h() * 2, 0xE6FFFFFF);
		}
	}

	/** Nur der Mini-Skin (ohne Glint), z. B. für Mini-Me-Karten. */
	public static void drawSkin(DrawContext c, int x, int y, int w, int h) {
		drawOverlay(c, null, x, y, w, h);
	}

	/** Mini-Skin mit einem eigenen, kachelbaren Overlay-Muster (128x128, 2x2 gekachelt). */
	public static void drawOverlay(DrawContext c, Identifier tex, int x, int y, int w, int h) {
		int k = Math.max(1, Math.min(w / 16, h / 32));
		int ox = x + (w - 16 * k) / 2, oy = y + (h - 32 * k) / 2;
		oy += (int) Math.round(Math.sin(Util.getMeasuringTimeMs() / 600.0) * k * 0.5);
		Ui.rrad(c, ox + 2 * k, oy + 32 * k - 1, 12 * k, Math.max(2, k), Math.max(1, k / 2), 0x55000000);
		Identifier sk;
		try {
			sk = skin();
		} catch (Throwable t) {
			sk = null;
		}
		if (sk != null) {
			for (int[] p : PARTS) part(c, sk, p, ox, oy, k);
			for (int[] p : OVERLAY) part(c, sk, p, ox, oy, k);
		}
		if (tex == null) return;
		double t = Util.getMeasuringTimeMs() / 1000.0;
		float perPx = 64f / (40f * k);
		float su = (float) ((t * 0.08 % 1.0) * 64), sv = (float) ((t * 0.05 % 1.0) * 64);
		float a = 0.75f + 0.25f * (float) Math.sin(t * 1.6);
		int col = (Math.round(a * 255) << 24) | 0xFFFFFF;
		for (int[] p : PARTS) {
			int px = ox + p[4] * k, py = oy + p[5] * k, pw = p[2] * k, ph = p[3] * k;
			float u = (su + p[4] * k * perPx) % 64, v = (sv + p[5] * k * perPx) % 64;
			int rw = Math.max(1, Math.round(pw * perPx)), rh = Math.max(1, Math.round(ph * perPx));
			c.drawTexture(RenderPipelines.GUI_TEXTURED, tex, px, py, u, v, pw, ph, rw, rh, 128, 128, col);
		}
	}

	private static void part(DrawContext c, Identifier sk, int[] p, int ox, int oy, int k) {
		c.drawTexture(RenderPipelines.GUI_TEXTURED, sk, ox + p[4] * k, oy + p[5] * k, p[0], p[1], p[2] * k, p[3] * k, p[2], p[3], 64, 64);
	}
}
